package dev.skriva.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import dev.skriva.core.LinkSchemes
import dev.skriva.core.TextAlign as BlockAlign

@Immutable
internal data class SkrivaEditorStyle(
    val typography: SkrivaTypography,
    val text: TextStyle,
    val caretColor: Color,
    val selectionColor: Color,
    val handleColor: Color,
    val quoteBarColor: Color,
    val codeBackground: Color,
    val codeSpanBackground: Color,
    val linkColor: Color,
    val dividerColor: Color,
    val fonts: List<SkrivaFont>,
    val spacing: SkrivaSpacing,
    val textStyles: Map<String, TextStyle>,
    val linkSchemes: Set<String>?,
) {
    fun opens(href: String): Boolean = LinkSchemes.allows(schemes = linkSchemes, href = href)

    fun heading(level: Int): TextStyle = typography.heading(level).merge(TextStyle(color = text.color))

    fun paragraph(style: String?): TextStyle = style?.let(textStyles::get)?.let(text::merge) ?: text

    val code: TextStyle get() = text.merge(typography.code)
}

internal fun SkrivaConfig.editorStyle(colors: SkrivaEditorColors, typography: SkrivaTypography): SkrivaEditorStyle = SkrivaEditorStyle(
    typography = typography,
    text = typography.body.merge(TextStyle(color = colors.textColor)),
    caretColor = colors.cursorColor,
    selectionColor = colors.selectionColors.backgroundColor,
    handleColor = colors.selectionColors.handleColor,
    quoteBarColor = colors.quoteBarColor,
    codeBackground = colors.codeBlockContainerColor,
    codeSpanBackground = colors.inlineCodeContainerColor,
    linkColor = colors.linkColor,
    dividerColor = colors.dividerColor,
    fonts = fonts,
    spacing = spacing,
    textStyles = textStyles.associate { it.key to it.style },
    linkSchemes = linkSchemes,
)

internal fun TextStyle.aligned(align: BlockAlign?): TextStyle = when (align) {
    null -> this
    BlockAlign.Left -> copy(textAlign = TextAlign.Left)
    BlockAlign.Center -> copy(textAlign = TextAlign.Center)
    BlockAlign.Right -> copy(textAlign = TextAlign.Right)
    BlockAlign.Justify -> copy(textAlign = TextAlign.Justify)
}
