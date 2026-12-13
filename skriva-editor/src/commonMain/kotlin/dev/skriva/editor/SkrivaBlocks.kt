package dev.skriva.editor

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.TextRegion
import dev.skriva.core.textBlocks

@SkrivaInternalApi
@Composable
fun SkrivaBlocks(
    document: Document,
    colors: SkrivaEditorColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    scrollState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    selectable: Boolean = false,
    checkbox: @Composable (checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) -> Unit = { checked, onCheckedChange -> SkrivaEditorDefaults.Checkbox(checked, onCheckedChange, colors) },
) {
    val state = remember(document) { SkrivaEditorState(document.readOnlyValue()) }
    EditorSurface(state, colors, modifier, config, typography, scrollState, contentPadding, checkbox, editable = false, selectable = selectable)
}

private fun Document.readOnlyValue(): EditorValue =
    EditorValue(this, textBlocks().firstOrNull()?.id ?: blocks.firstOrNull()?.id ?: BlockId(0), TextRegion.caret(0))
