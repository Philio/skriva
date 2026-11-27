package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.skriva.core.Document

@RequiresOptIn(message = "Skriva's own modules share this. Apps use SkrivaEditor or SkrivaViewer.", level = RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
annotation class SkrivaInternalApi

@SkrivaInternalApi
@Composable
fun SkrivaBlocks(
    document: Document,
    colors: SkrivaEditorColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit = { checked, onCheckedChange -> SkrivaEditorDefaults.Checkbox(checked, onCheckedChange, colors) },
) {
    val style = remember(config, colors, typography) { config.editorStyle(colors, typography) }
    val blockTypes = remember(config.extensions) { config.blockTypes }
    val context = remember(style, config.labels, blockTypes, checkbox) {
        BlockContext(
            state = null,
            editorFocused = false,
            style = style,
            caretAlpha = mutableFloatStateOf(0f),
            onTap = { _, _ -> },
            onSelect = { _, _, _ -> },
            labels = config.labels,
            blockTypes = blockTypes,
            checkbox = checkbox,
        )
    }
    Column(modifier.fillMaxWidth()) {
        Blocks(document.blocks, context, depth = 0, parent = null, ancestors = emptyList(), movable = false, gap = style.spacing.blocks)
    }
}
