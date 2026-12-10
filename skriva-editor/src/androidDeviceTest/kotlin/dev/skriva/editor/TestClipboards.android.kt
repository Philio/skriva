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
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

actual fun clipboardHolding(text: String?, html: String?, image: TestImage?): Clipboard {
    val types = listOfNotNull(
        text?.let { if (html == null) ClipDescription.MIMETYPE_TEXT_PLAIN else ClipDescription.MIMETYPE_TEXT_HTML },
        image?.mimeType,
    )
    val item = ClipData.Item(text, html, null, image?.let { TestImageProvider.add(it) })
    return InMemoryClipboard().apply { runBlocking { setClipEntry(ClipEntry(ClipData(ClipDescription("test", types.toTypedArray()), item))) } }
}

actual fun newTestFile(): String = File(System.getProperty("java.io.tmpdir"), "skriva-test-${UUID.randomUUID()}").path

actual fun testFileBytes(path: String): ByteArray? = File(path).takeIf { it.exists() }?.readBytes()

actual fun writeTestFile(path: String, bytes: ByteArray) = File(path).writeBytes(bytes)

class TestImageProvider : ContentProvider() {

    override fun onCreate() = true

    override fun getType(uri: Uri): String? = images[uri.lastPathSegment]?.mimeType

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val image = images[uri.lastPathSegment] ?: throw FileNotFoundException(uri.toString())
        if (uri.lastPathSegment in brokenOff) return brokenOffAfter(image.bytes)
        val file = File(requireNotNull(context).cacheDir, "test-image-${uri.lastPathSegment}").apply { writeBytes(image.bytes) }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun brokenOffAfter(bytes: ByteArray): ParcelFileDescriptor {
        val (reader, writer) = ParcelFileDescriptor.createReliablePipe()
        thread {
            FileOutputStream(writer.fileDescriptor).write(bytes)
            writer.closeWithError("Broken off")
        }
        return reader
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        private const val AUTHORITY = "dev.skriva.editor.test.images"
        private val images = ConcurrentHashMap<String, TestImage>()
        private val brokenOff = ConcurrentHashMap.newKeySet<String>()

        fun add(image: TestImage): Uri {
            val name = UUID.randomUUID().toString()
            images[name] = image
            return Uri.parse("content://$AUTHORITY/$name")
        }

        fun addBrokenOff(image: TestImage): Uri = add(image).also { brokenOff += it.lastPathSegment }
    }
}
