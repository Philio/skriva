package dev.skriva.editor

import android.content.ClipData
import android.content.ClipDescription
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

actual fun clipboardHolding(text: String?, html: String?, image: TestImage?): Clipboard {
    val types = listOfNotNull(
        text?.let { if (html == null) ClipDescription.MIMETYPE_TEXT_PLAIN else ClipDescription.MIMETYPE_TEXT_HTML },
        image?.mimeType,
    )
    val item = ClipData.Item(text, html, null, image?.let { TestImageProvider.add(it) })
    return InMemoryClipboard().apply { runBlocking { setClipEntry(ClipEntry(ClipData(ClipDescription("test", types.toTypedArray()), item))) } }
}

class TestImageProvider : ContentProvider() {

    override fun onCreate() = true

    override fun getType(uri: Uri): String? = images[uri.lastPathSegment]?.mimeType

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val image = images[uri.lastPathSegment] ?: throw FileNotFoundException(uri.toString())
        val file = File(requireNotNull(context).cacheDir, "test-image-${uri.lastPathSegment}").apply { writeBytes(image.bytes) }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        private const val AUTHORITY = "dev.skriva.editor.test.images"
        private val images = ConcurrentHashMap<String, TestImage>()

        fun add(image: TestImage): Uri {
            val name = UUID.randomUUID().toString()
            images[name] = image
            return Uri.parse("content://$AUTHORITY/$name")
        }
    }
}
