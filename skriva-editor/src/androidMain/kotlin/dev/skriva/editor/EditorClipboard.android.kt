package dev.skriva.editor

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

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
