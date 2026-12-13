package dev.skriva.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.TextRegion
import dev.skriva.core.parseCssColour

internal fun InlineContent.annotated(style: SkrivaEditorStyle, composition: TextRegion?, links: Boolean = false): AnnotatedString =
    buildAnnotatedString {
        append(text)
        val shown = if (links) marks.filter { range -> (range.mark as? Mark.Link)?.let { style.opens(it.href) } != false } else marks
        if (links) {
            shown.forEach { range ->
                val mark = range.mark
                if (mark is Mark.Link) addLink(LinkAnnotation.Url(mark.href), range.start, range.end)
            }
        }
        val cuts = (shown.flatMap { listOf(it.start, it.end) } + listOfNotNull(composition?.min, composition?.max) + 0 + text.length)
            .distinct()
            .sorted()
        cuts.zipWithNext().forEach { (start, end) ->
            val active = shown.filter { it.start <= start && it.end >= end }.map { it.mark }
            val composing = composition != null && composition.min <= start && composition.max >= end
            spanStyleOf(active, composing, style)?.let { addStyle(it, start, end) }
        }
    }

private fun spanStyleOf(marks: List<Mark>, composing: Boolean, style: SkrivaEditorStyle): SpanStyle? {
    if (marks.isEmpty() && !composing) return null
    val link = marks.any { it is Mark.Link }
    val decorations = listOfNotNull(
        TextDecoration.Underline.takeIf { Mark.Underline in marks || link || composing },
        TextDecoration.LineThrough.takeIf { Mark.Strike in marks },
    )
    val textStyle = marks.filterIsInstance<Mark.TextStyle>().lastOrNull()
    return SpanStyle(
        color = textStyle?.color?.let(::parseColour) ?: if (link) style.linkColor else Color.Unspecified,
        fontWeight = FontWeight.Bold.takeIf { Mark.Bold in marks },
        fontStyle = FontStyle.Italic.takeIf { Mark.Italic in marks },
        fontFamily = if (Mark.Code in marks) {
            FontFamily.Monospace
        } else {
            textStyle?.font?.let { key -> style.fonts.firstOrNull { it.key == key }?.family }
        },
        background = textStyle?.backgroundColor?.let(::parseColour)
            ?: if (Mark.Code in marks) style.codeSpanBackground else Color.Unspecified,
        textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
    )
}

@OptIn(SkrivaInternalApi::class)
internal fun parseColour(value: String): Color? =
    parseCssColour(value)?.let { Color(red = it.red, green = it.green, blue = it.blue, alpha = (it.alpha * 255 + 0.5f).toInt().coerceIn(0, 255)) }
