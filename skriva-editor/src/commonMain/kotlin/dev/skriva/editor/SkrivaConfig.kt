package dev.skriva.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.skriva.core.LinkSchemes

@Immutable
data class SkrivaConfig(
    val fonts: List<SkrivaFont> = SkrivaFonts.Defaults,
    val headingLevels: List<Int> = listOf(1, 2, 3),
    val palette: List<String> = DefaultPalette,
    val labels: SkrivaLabels = SkrivaLabels(),
    val spacing: SkrivaSpacing = SkrivaSpacing(),
    val textStyles: List<SkrivaTextStyle> = emptyList(),
    val extensions: List<SkrivaExtension> = emptyList(),
    val linkSchemes: Set<String>? = LinkSchemes.Default,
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
    val undo: String? = null,
    val moveBlock: String? = null,
    val redo: String? = null,
    val textStyle: String? = null,
    val paragraph: String? = null,
    val heading: ((level: Int) -> String)? = null,
    val font: String? = null,
    val defaultFont: String? = null,
    val bold: String? = null,
    val italic: String? = null,
    val underline: String? = null,
    val strikethrough: String? = null,
    val textColour: String? = null,
    val highlight: String? = null,
    val clearColour: String? = null,
    val numberedList: String? = null,
    val bulletedList: String? = null,
    val checklist: String? = null,
    val decreaseIndent: String? = null,
    val increaseIndent: String? = null,
    val quote: String? = null,
    val alignment: String? = null,
    val alignLeft: String? = null,
    val alignCentre: String? = null,
    val alignRight: String? = null,
    val justify: String? = null,
    val codeBlock: String? = null,
    val inlineCode: String? = null,
    val clearFormatting: String? = null,
    val insert: String? = null,
    val link: String? = null,
    val divider: String? = null,
    val moveBlocks: String? = null,
    val addLink: String? = null,
    val editLink: String? = null,
    val linkText: String? = null,
    val removeLink: String? = null,
    val apply: String? = null,
    val cancel: String? = null,
)
