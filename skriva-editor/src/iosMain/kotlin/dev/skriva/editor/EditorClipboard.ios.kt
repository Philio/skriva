package dev.skriva.editor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSPropertyListSerialization
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.UIKit.UIPasteboard

@OptIn(ExperimentalComposeUiApi::class)
internal actual suspend fun Clipboard.writeContents(contents: ClipContents): ClipContents {
    val pasteboard = pasteboard()
    val text = contents.text.orEmpty()
    if (pasteboard == null) {
        setClipEntry(ClipEntry.withPlainText(text))
        return ClipContents(text, null)
    }
    val item = buildMap<Any?, Any?> {
        put(PlainTextType, text)
        contents.html?.let { put(HtmlType, it) }
    }
    pasteboard.setItems(listOf(item), options = emptyMap<Any?, Any?>())
    return ClipContents(text, contents.html)
}

@OptIn(ExperimentalComposeUiApi::class)
internal actual suspend fun Clipboard.readContents(): ClipContents? {
    val pasteboard = pasteboard() ?: return getClipEntry()?.let { ClipContents(it.getPlainText(), null) }
    if (pasteboard.numberOfItems == 0L) return null
    return ClipContents(pasteboard.string, pasteboard.html())
}

@Suppress("DEPRECATION")
private fun Clipboard.pasteboard(): UIPasteboard? = runCatching { nativeClipboard }.getOrNull()

private fun UIPasteboard.html(): String? {
    when (val value = valueForPasteboardType(HtmlType)) {
        is String -> return value
        is NSData -> return value.utf8()
    }
    dataForPasteboardType(HtmlType)?.utf8()?.let { return it }
    return WebArchiveTypes.firstNotNullOfOrNull { type -> dataForPasteboardType(type)?.webArchiveHtml() }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.webArchiveHtml(): String? {
    val archive = NSPropertyListSerialization.propertyListWithData(this, 0u, null, null) as? Map<*, *> ?: return null
    val main = archive["WebMainResource"] as? Map<*, *> ?: return null
    return (main["WebResourceData"] as? NSData)?.utf8()
}

@OptIn(BetaInteropApi::class)
private fun NSData.utf8(): String? = NSString.create(data = this, encoding = NSUTF8StringEncoding)?.toString()

private const val PlainTextType = "public.utf8-plain-text"
private const val HtmlType = "public.html"
private val WebArchiveTypes = listOf("com.apple.webarchive", "Apple Web Archive pasteboard type")
