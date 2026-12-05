package dev.skriva.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.skriva.core.TextType
import dev.skriva.core.inBlockquote
import dev.skriva.core.insertHorizontalRule
import dev.skriva.core.setTextType
import dev.skriva.core.textType
import dev.skriva.core.toggleBlockquote

@Composable
fun SkrivaActions(
    state: SkrivaEditorState,
    colors: SkrivaToolbarColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
) {
    val resolved = remember(colors, typography) { toolbarStyle(colors, typography) }
    val labels = config.labels.resolve()
    val inserts = remember(config.extensions) { config.extensions.flatMap { it.inserts } }
    val insertActions = inserts.map { insert -> key(insert.key ?: insert) { insert.rememberAction(state) } }
    var linking by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalToolbarStyle provides resolved) {
        with(ToolbarScope) {
            Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ToolbarButton(SkrivaIcons.Undo, labels.undo, onClick = state::undo, enabled = state.canUndo)
                ToolbarButton(SkrivaIcons.Redo, labels.redo, onClick = state::redo, enabled = state.canRedo)
                ToolbarMenu(label = labels.insert, showArrow = false, face = { tint -> ToolbarIcon(SkrivaIcons.Add, tint) }) {
                    val value = state.value
                    val codeBlock = value.textType == TextType.Code
                    inserts.forEachIndexed { index, insert ->
                        ToolbarMenuItem(text = insert.label(), onClick = insertActions[index], icon = insert.icon, role = Role.Button)
                    }
                    ToolbarMenuItem(labels.link, onClick = { linking = true }, enabled = !codeBlock, icon = SkrivaIcons.Link, role = Role.Button)
                    ToolbarMenuItem(
                        labels.codeBlock,
                        onClick = { state.edit { it.setTextType(if (codeBlock) TextType.Paragraph else TextType.Code) } },
                        selected = codeBlock,
                        enabled = codeBlock || value.setTextType(TextType.Code) !== value,
                        icon = SkrivaIcons.CodeBlock,
                        role = Role.Checkbox,
                    )
                    ToolbarMenuItem(
                        labels.quote,
                        onClick = { state.edit { it.toggleBlockquote() } },
                        selected = value.inBlockquote,
                        icon = SkrivaIcons.Quote,
                        role = Role.Checkbox,
                    )
                    ToolbarMenuItem(labels.divider, onClick = { state.edit { it.insertHorizontalRule() } }, icon = SkrivaIcons.HorizontalRule, role = Role.Button)
                }
                ToolbarButton(
                    SkrivaIcons.Reorder,
                    labels.moveBlocks,
                    onClick = { state.reorderMode = !state.reorderMode },
                    active = state.reorderMode,
                )
            }
        }
        if (linking) LinkDialog(state = state, labels = labels, linkSchemes = config.linkSchemes, onDismiss = { linking = false })
    }
}
