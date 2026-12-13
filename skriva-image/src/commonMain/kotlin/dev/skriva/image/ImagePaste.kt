package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaPastedContent

@Composable
internal fun rememberPasteImage(state: SkrivaEditorState, images: SkrivaImages): suspend (SkrivaPastedContent) -> Unit {
    val convert = rememberPastedImageConverter()
    val latest by rememberUpdatedState(images)
    return remember(state, convert) { { content -> convert(content)?.let { latest.add(state, it) } ?: latest.onPickFailed?.invoke() } }
}

@Composable
internal expect fun rememberPastedImageConverter(): suspend (SkrivaPastedContent) -> PickedImage?
