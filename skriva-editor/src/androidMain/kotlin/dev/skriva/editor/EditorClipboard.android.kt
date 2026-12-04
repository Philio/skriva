package dev.skriva.editor

import android.content.ClipData
import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal actual suspend fun Clipboard.writeContents(contents: ClipContents): ClipContents {
    val text = contents.text.orEmpty()
    val data = contents.html?.let { ClipData.newHtmlText("Skriva", text, it) } ?: ClipData.newPlainText("Skriva", text)
    setClipEntry(ClipEntry(data))
    return ClipContents(text, contents.html)
}

internal actual suspend fun Clipboard.readContents(): ClipContents? {
    val item = getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return null
    return ClipContents(item.text?.toString(), item.htmlText)
}

@Composable
internal actual fun rememberPastedContentReader(): PastedContentReader {
    val resolver = LocalContext.current.applicationContext.contentResolver
    return remember(resolver) {
        PastedContentReader { clipboard, accepts ->
            val clip = clipboard.getClipEntry()?.clipData ?: return@PastedContentReader emptyList()
            val described = (0 until clip.description.mimeTypeCount).map(clip.description::getMimeType)
            (0 until clip.itemCount).mapNotNull { index ->
                val uri = clip.getItemAt(index).uri?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT } ?: return@mapNotNull null
                val mimeType = (resolver.getType(uri)?.let(::listOf) ?: described).firstOrNull(accepts) ?: return@mapNotNull null
                resolver.pastedContent(uri = uri, mimeType = mimeType)
            }
        }
    }
}

internal fun ContentResolver.pastedContent(uri: Uri, mimeType: String) = SkrivaPastedContent(mimeType = mimeType) {
    withContext(Dispatchers.IO) {
        try {
            openInputStream(uri)?.use { it.readBytes() }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }
}
