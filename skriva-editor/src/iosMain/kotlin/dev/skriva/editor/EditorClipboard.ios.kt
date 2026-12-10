package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSPropertyListSerialization
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.UIKit.UIPasteboard
import platform.UniformTypeIdentifiers.UTType
import platform.posix.memcpy
import platform.posix.rename
import kotlin.coroutines.resume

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

@Composable
internal actual fun rememberPastedContentReader(): PastedContentReader = remember {
    PastedContentReader { clipboard, accepts -> clipboard.pasteboard()?.pastedContent(accepts).orEmpty() }
}

internal var pasteboardMimeType: (String) -> String? = { type -> UTType.typeWithIdentifier(type)?.preferredMIMEType }

private fun UIPasteboard.pastedContent(accepts: (String) -> Boolean): List<SkrivaPastedContent> =
    itemProviders.filterIsInstance<NSItemProvider>().mapNotNull { provider ->
        val (type, mimeType) = provider.registeredTypeIdentifiers.filterIsInstance<String>().firstNotNullOfOrNull { type ->
            pasteboardMimeType(type)?.takeIf { !it.startsWith("text/") && accepts(it) }?.let { type to it }
        } ?: return@mapNotNull null
        SkrivaPastedContent(
            mimeType = mimeType,
            read = { provider.loadedData(type = type)?.toByteArray() },
            copy = { path -> provider.copied(type = type, path = path) },
        )
    }

private suspend fun NSItemProvider.loadedData(type: String): NSData? = suspendCancellableCoroutine { continuation ->
    loadDataRepresentationForTypeIdentifier(typeIdentifier = type) { data, _ -> continuation.resume(data) }
}

@OptIn(ExperimentalForeignApi::class)
internal suspend fun NSItemProvider.copied(type: String, path: String): Boolean = suspendCancellableCoroutine { continuation ->
    val progress = loadFileRepresentationForTypeIdentifier(typeIdentifier = type) { file, _ ->
        val copy = file?.takeIf { continuation.isActive }?.copiedBeside(path = path)
        val replaced = copy != null && continuation.isActive && rename(copy, path) == 0
        if (copy != null && !replaced) NSFileManager.defaultManager.removeItemAtPath(path = copy, error = null)
        continuation.resume(replaced)
    }
    continuation.invokeOnCancellation { progress.cancel() }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSURL.copiedBeside(path: String): String? {
    val copy = "$path-${NSUUID().UUIDString}"
    if (NSFileManager.defaultManager.copyItemAtURL(srcURL = this, toURL = NSURL.fileURLWithPath(copy), error = null)) return copy
    NSFileManager.defaultManager.removeItemAtPath(path = copy, error = null)
    return null
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val array = ByteArray(length.toInt())
    if (array.isNotEmpty()) array.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return array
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
