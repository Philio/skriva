package dev.skriva.image

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.FileNotFoundException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

class TestImageProvider : ContentProvider() {

    override fun onCreate() = true

    override fun getType(uri: Uri): String = "image/png"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val write = streams[uri.lastPathSegment] ?: throw FileNotFoundException(uri.toString())
        val (reader, writer) = ParcelFileDescriptor.createReliablePipe()
        thread { write(writer) }
        return reader
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        private const val AUTHORITY = "dev.skriva.image.test.images"
        private val streams = ConcurrentHashMap<String, (ParcelFileDescriptor) -> Unit>()

        fun add(write: (ParcelFileDescriptor) -> Unit): Uri {
            val name = UUID.randomUUID().toString()
            streams[name] = write
            return Uri.parse("content://$AUTHORITY/$name")
        }
    }
}
