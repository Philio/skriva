package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.skriva.core.EditorValue
import dev.skriva.core.ListKind
import dev.skriva.core.Mark
import dev.skriva.core.TextAlign
import dev.skriva.core.TextType
import dev.skriva.core.activeMarks
import dev.skriva.core.align
import dev.skriva.core.backgroundColor
import dev.skriva.core.clearFormatting
import dev.skriva.core.color
import dev.skriva.core.font
import dev.skriva.core.indentListItem
import dev.skriva.core.listKind
import dev.skriva.core.outdentListItem
import dev.skriva.core.setAlign
import dev.skriva.core.setBackgroundColor
import dev.skriva.core.setColor
import dev.skriva.core.setFont
import dev.skriva.core.setTextType
import dev.skriva.core.textType
import dev.skriva.core.toggleList
import dev.skriva.core.toggleMark

@Composable
fun SkrivaToolbar(
    state: SkrivaEditorState,
    colors: SkrivaToolbarColors,
    modifier: Modifier = Modifier,
    config: SkrivaConfig = SkrivaConfig.Default,
    typography: SkrivaTypography = SkrivaTypography.Default,
    extra: (@Composable SkrivaToolbarScope.() -> Unit)? = null,
) {
    val resolved = remember(colors, typography) { toolbarStyle(colors, typography) }
    val labels = config.labels.resolve()
    val marks by remember(state) { derivedStateOf { state.value.activeMarks } }
    val listKind by remember(state) { derivedStateOf { state.value.listKind } }
    CompositionLocalProvider(LocalToolbarStyle provides resolved) {
        with(ToolbarScope) {
            Row(
                modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextTypeMenu(state, labels, config.headingLevels, typography, config.textStyles)
                FontMenu(state, labels, config.fonts)
                ToolbarSeparator()
                markButtons(labels).forEach { (mark, icon, label) ->
                    ToolbarButton(icon, label, onClick = { state.edit { it.toggleMark(mark) } }, active = mark in marks)
                }
                ToolbarSeparator()
                ColourMenu(state, labels.textColour, SkrivaIcons.TextColour, labels.clearColour, config.palette, EditorValue::color) { value, colour ->
                    value.setColor(colour)
                }
                ColourMenu(state, labels.highlight, SkrivaIcons.Highlight, labels.clearColour, config.palette, EditorValue::backgroundColor) { value, colour ->
                    value.setBackgroundColor(colour)
                }
                ToolbarSeparator()
                AlignMenu(state, labels)
                listButtons(labels).forEach { (kind, icon, label) ->
                    ToolbarButton(icon, label, onClick = { state.edit { it.toggleList(kind) } }, active = listKind == kind)
                }
                ToolbarButton(
                    SkrivaIcons.IndentDecrease,
                    labels.decreaseIndent,
                    onClick = { state.edit { it.outdentListItem() } },
                    enabled = listKind != null,
                )
                ToolbarButton(
                    SkrivaIcons.IndentIncrease,
                    labels.increaseIndent,
                    onClick = { state.edit { it.indentListItem() } },
                    enabled = listKind != null,
                )
                ToolbarSeparator()
                ToolbarButton(SkrivaIcons.ClearFormatting, labels.clearFormatting, onClick = { state.edit { it.clearFormatting() } })
                if (extra != null) {
                    ToolbarSeparator()
                    extra()
                }
            }
        }
    }
}

@Composable
private fun SkrivaToolbarScope.TextTypeMenu(
    state: SkrivaEditorState,
    labels: ResolvedSkrivaLabels,
    headingLevels: List<Int>,
    typography: SkrivaTypography,
    textStyles: List<SkrivaTextStyle>,
) {
    val current by remember(state) { derivedStateOf { state.value.textType } }
    val options = remember(labels, headingLevels, typography, textStyles) { textTypes(labels, headingLevels, typography, textStyles) }
    val currentLabel = options.firstOrNull { it.type == current }?.label ?: if (current == TextType.Code) labels.codeBlock else labels.paragraph
    ToolbarMenu(
        label = labels.textStyle,
        stateDescription = currentLabel,
        face = { tint -> ToolbarIcon(SkrivaIcons.TextStyle, tint) },
    ) {
        options.forEach { option ->
            val value = state.value
            ToolbarMenuItem(
                text = option.label,
                onClick = { state.edit { it.setTextType(option.type) } },
                selected = option.type == current,
                enabled = option.type == current || value.setTextType(option.type) !== value,
                textStyle = option.style,
            )
        }
    }
}

@Composable
private fun SkrivaToolbarScope.FontMenu(state: SkrivaEditorState, labels: ResolvedSkrivaLabels, fonts: List<SkrivaFont>) {
    val current by remember(state) { derivedStateOf { state.value.font } }
    val inCode by remember(state) { derivedStateOf { state.value.textType == TextType.Code } }
    ToolbarMenu(
        label = labels.font,
        enabled = !inCode,
        stateDescription = fonts.firstOrNull { it.key == current }?.let(labels::fontName) ?: current ?: labels.defaultFont,
        face = { tint -> ToolbarIcon(SkrivaIcons.Font, tint) },
    ) {
        ToolbarMenuItem(labels.defaultFont, onClick = { state.edit { it.setFont(null) } }, selected = current == null)
        fonts.forEach { font ->
            ToolbarMenuItem(
                text = labels.fontName(font),
                onClick = { state.edit { it.setFont(font.key) } },
                selected = current == font.key,
                textStyle = TextStyle(fontFamily = font.family),
            )
        }
    }
}

@Composable
private fun SkrivaToolbarScope.ColourMenu(
    state: SkrivaEditorState,
    label: String,
    icon: ImageVector,
    clearLabel: String,
    palette: List<String>,
    read: (EditorValue) -> String?,
    apply: (EditorValue, String?) -> EditorValue,
) {
    val current by remember(state) { derivedStateOf { read(state.value) } }
    val inCode by remember(state) { derivedStateOf { state.value.textType == TextType.Code } }
    ToolbarMenu(
        label = label,
        enabled = !inCode,
        showArrow = false,
        face = { tint ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ToolbarIcon(icon, tint)
                Box(
                    Modifier
                        .padding(top = 1.dp)
                        .size(width = 16.dp, height = 3.dp)
                        .background(current?.let(::parseColour) ?: tint, RoundedCornerShape(1.dp)),
                )
            }
        },
    ) {
        ToolbarSwatches(palette, current, onPick = { colour -> state.edit { apply(it, colour) } })
        ToolbarMenuItem(clearLabel, onClick = { state.edit { apply(it, null) } }, icon = SkrivaIcons.ClearColour, role = Role.Button)
    }
}

@Composable
private fun SkrivaToolbarScope.AlignMenu(state: SkrivaEditorState, labels: ResolvedSkrivaLabels) {
    val current by remember(state) { derivedStateOf { state.value.align } }
    val options = alignments(labels)
    ToolbarMenu(
        label = labels.alignment,
        face = { tint -> ToolbarIcon(options.first { it.align == current }.icon, tint) },
    ) {
        options.forEach { option ->
            ToolbarMenuItem(
                text = option.label,
                onClick = { state.edit { it.setAlign(option.align) } },
                selected = option.align == current,
                icon = option.icon,
            )
        }
    }
}

private data class MarkButton(val mark: Mark, val icon: ImageVector, val label: String)

private fun markButtons(labels: ResolvedSkrivaLabels) = listOf(
    MarkButton(Mark.Bold, SkrivaIcons.Bold, labels.bold),
    MarkButton(Mark.Italic, SkrivaIcons.Italic, labels.italic),
    MarkButton(Mark.Underline, SkrivaIcons.Underline, labels.underline),
    MarkButton(Mark.Strike, SkrivaIcons.Strikethrough, labels.strikethrough),
    MarkButton(Mark.Code, SkrivaIcons.Code, labels.inlineCode),
)

private data class ListButton(val kind: ListKind, val icon: ImageVector, val label: String)

private fun listButtons(labels: ResolvedSkrivaLabels) = listOf(
    ListButton(ListKind.Bullet, SkrivaIcons.BulletedList, labels.bulletedList),
    ListButton(ListKind.Ordered, SkrivaIcons.NumberedList, labels.numberedList),
    ListButton(ListKind.Task, SkrivaIcons.Checklist, labels.checklist),
)

private data class TextTypeOption(val type: TextType, val label: String, val style: TextStyle, val size: TextUnit)

private fun textTypes(
    labels: ResolvedSkrivaLabels,
    headingLevels: List<Int>,
    typography: SkrivaTypography,
    textStyles: List<SkrivaTextStyle>,
): List<TextTypeOption> {
    val headings = headingLevels.map { level ->
        val style = typography.heading(level)
        TextTypeOption(TextType.Heading(level), labels.heading(level), style.copy(lineHeight = TextUnit.Unspecified), style.fontSize)
    }
    val text = TextTypeOption(TextType.Paragraph, labels.paragraph, TextStyle.Default, typography.body.fontSize)
    val named = textStyles.map { named ->
        val style = typography.body.merge(named.style)
        TextTypeOption(TextType.Styled(named.key), named.label, named.style.copy(lineHeight = TextUnit.Unspecified), style.fontSize)
    }
    return (headings + text + named).sortedByDescending { if (it.size.isSp) it.size.value else 0f }
}

private data class AlignOption(val align: TextAlign, val icon: ImageVector, val label: String)

private fun alignments(labels: ResolvedSkrivaLabels) = listOf(
    AlignOption(TextAlign.Left, SkrivaIcons.AlignLeft, labels.alignLeft),
    AlignOption(TextAlign.Center, SkrivaIcons.AlignCenter, labels.alignCentre),
    AlignOption(TextAlign.Right, SkrivaIcons.AlignRight, labels.alignRight),
    AlignOption(TextAlign.Justify, SkrivaIcons.AlignJustify, labels.justify),
)
