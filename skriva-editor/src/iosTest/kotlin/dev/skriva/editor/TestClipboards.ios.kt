@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package dev.skriva.editor

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.NativeClipboard
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIPasteboard

private val PasteboardTypes = mapOf(
    "public.utf8-plain-text" to "text/plain",
    "public.html" to "text/html",
    "public.png" to "image/png",
    "public.jpeg" to "image/jpeg",
    "com.compuserve.gif" to "image/gif",
)

actual fun clipboardHolding(text: String?, html: String?, image: TestImage?): Clipboard {
    pasteboardMimeType = PasteboardTypes::get
    val pasteboard = requireNotNull(UIPasteboard.pasteboardWithUniqueName())
    val item = buildMap<Any?, Any?> {
        text?.let { put("public.utf8-plain-text", it) }
        html?.let { put("public.html", it) }
        image?.let { put(PasteboardTypes.entries.single { (_, mimeType) -> mimeType == it.mimeType }.key, it.bytes.toNSData()) }
    }
    pasteboard.setItems(items = listOf(item), options = emptyMap<Any?, Any?>())
    return PasteboardClipboard(pasteboard)
}

private class PasteboardClipboard(private val pasteboard: UIPasteboard) : Clipboard {
    override suspend fun getClipEntry(): ClipEntry? = null

    override suspend fun setClipEntry(clipEntry: ClipEntry?) = Unit

    @Deprecated("Skriva reads the test pasteboard directly")
    override val nativeClipboard: NativeClipboard
        get() = pasteboard
}

private fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
