package dev.skriva.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class SkrivaConfig(
    val fonts: List<SkrivaFont> = SkrivaFonts.Defaults,
    val headingLevels: List<Int> = listOf(1, 2, 3),
    val palette: List<String> = DefaultPalette,
    val labels: SkrivaLabels = SkrivaLabels(),
    val spacing: SkrivaSpacing = SkrivaSpacing(),
    val textStyles: List<SkrivaTextStyle> = emptyList(),
    val extensions: List<SkrivaExtension> = emptyList(),
) {
    companion object {
        val DefaultPalette: List<String> = listOf(
            "#000000", "#5c0000", "#663d00", "#666600", "#003700", "#002966", "#3d1466",
            "#444444", "#a10000", "#b26b00", "#b2b200", "#006100", "#0047b2", "#6b24b2",
            "#888888", "#e60000", "#ff9900", "#ffff00", "#008a00", "#0066cc", "#9933ff",
            "#bbbbbb", "#f06666", "#ffc266", "#ffff66", "#66b966", "#66a3e0", "#c285ff",
            "#ffffff", "#facccc", "#ffebcc", "#ffffcc", "#cce8cc", "#cce0f5", "#ebd6ff",
        )

        val Default: SkrivaConfig = SkrivaConfig()
    }
}

@Immutable
data class SkrivaTextStyle(val key: String, val label: String, val style: TextStyle)

@Immutable
data class SkrivaSpacing(
    val blocks: Dp = 8.dp,
    val listItems: Dp = 2.dp,
)

@Immutable
data class SkrivaHeadingStyle(
    val text: TextStyle,
    val spaceAbove: Dp = 0.dp,
    val spaceBelow: Dp = 0.dp,
)

@Immutable
data class SkrivaTypography(
    val body: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp),
    val headings: List<SkrivaHeadingStyle> = listOf(
        SkrivaHeadingStyle(TextStyle(fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal), spaceAbove = 8.dp, spaceBelow = 8.dp),
        SkrivaHeadingStyle(TextStyle(fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal), spaceAbove = 8.dp, spaceBelow = 8.dp),
        SkrivaHeadingStyle(TextStyle(fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal), spaceAbove = 8.dp, spaceBelow = 8.dp),
        SkrivaHeadingStyle(TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.2.sp, fontWeight = FontWeight.Medium), spaceAbove = 8.dp, spaceBelow = 8.dp),
    ),
    val code: TextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 20.sp),
    val toolbarLabel: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, fontWeight = FontWeight.Medium),
    val menuItem: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, fontWeight = FontWeight.Medium),
) {
    fun heading(level: Int): TextStyle = headingStyle(level)?.let { body.merge(it.text) } ?: body

    internal fun headingStyle(level: Int): SkrivaHeadingStyle? =
        if (headings.isEmpty()) null else headings[(level - 1).coerceIn(0, headings.lastIndex)]

    companion object {
        val Default: SkrivaTypography = SkrivaTypography()
    }
}

@Immutable
data class SkrivaLabels(
    val undo: String = "Undo",
    val moveBlock: String = "Drag to move",
    val redo: String = "Redo",
    val textStyle: String = "Text style",
    val paragraph: String = "Text",
    val heading: (level: Int) -> String = { "Heading $it" },
    val font: String = "Font",
    val defaultFont: String = "Default",
    val bold: String = "Bold",
    val italic: String = "Italic",
    val underline: String = "Underline",
    val strikethrough: String = "Strikethrough",
    val textColour: String = "Text colour",
    val highlight: String = "Highlight",
    val clearColour: String = "Clear colour",
    val numberedList: String = "Numbered list",
    val bulletedList: String = "Bulleted list",
    val checklist: String = "Checklist",
    val decreaseIndent: String = "Decrease indent",
    val increaseIndent: String = "Increase indent",
    val quote: String = "Quote",
    val alignment: String = "Alignment",
    val alignLeft: String = "Left",
    val alignCentre: String = "Centre",
    val alignRight: String = "Right",
    val justify: String = "Justify",
    val codeBlock: String = "Code block",
    val inlineCode: String = "Inline code",
    val clearFormatting: String = "Clear formatting",
    val insert: String = "Insert",
    val link: String = "Link",
    val divider: String = "Divider",
    val moveBlocks: String = "Move blocks",
    val addLink: String = "Add link",
    val editLink: String = "Edit link",
    val linkText: String = "Text",
    val removeLink: String = "Remove",
    val apply: String = "Apply",
    val cancel: String = "Cancel",
)
