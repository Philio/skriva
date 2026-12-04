package dev.skriva.editor

import androidx.compose.ui.platform.Clipboard

class TestImage(val mimeType: String, val bytes: ByteArray)

expect fun clipboardHolding(text: String? = null, html: String? = null, image: TestImage? = null): Clipboard

fun takingImages(vararg mimeTypes: String = arrayOf("image/*"), onPaste: suspend (SkrivaPastedContent) -> Unit): SkrivaExtension =
    object : SkrivaExtension {
        override val pastes: List<SkrivaPaste> = listOf(SkrivaPaste(mimeTypes = mimeTypes.toSet()) { onPaste })
    }
