package dev.skriva.viewer

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.skriva.core.Block
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.Paragraph
import dev.skriva.editor.SkrivaBlocks
import dev.skriva.editor.SkrivaConfig
import dev.skriva.editor.SkrivaEditorColors
import dev.skriva.editor.SkrivaEditorDefaults
import dev.skriva.editor.SkrivaInternalApi
import dev.skriva.editor.SkrivaTypography

@OptIn(SkrivaInternalApi::class)
@Composable
fun SkrivaViewer(
    document: Document,
    colors: SkrivaEditorColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    selectable: Boolean = true,
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit = { checked, onCheckedChange -> SkrivaEditorDefaults.Checkbox(checked, onCheckedChange, colors) },
) {
    val shown = remember(document) { Document(document.blocks.dropLastWhile(Block::isEmptyLine)) }
    if (!selectable) {
        SkrivaBlocks(shown, colors, modifier, config, typography, checkbox)
        return
    }
    CompositionLocalProvider(LocalTextSelectionColors provides colors.selectionColors) {
        SelectionContainer(modifier) {
            SkrivaBlocks(shown, colors, config = config, typography = typography, checkbox = checkbox)
        }
    }
}

private fun Block.isEmptyLine(): Boolean = when (this) {
    is Paragraph -> content.text.isBlank()
    is Heading -> content.text.isBlank()
    else -> false
}
