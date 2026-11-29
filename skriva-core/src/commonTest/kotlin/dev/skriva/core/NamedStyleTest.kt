package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class NamedStyleTest {

    @Test
    fun `GIVEN a paragraph WHEN a named style is set THEN it gains the style and keeps its alignment`() {
        val value = editor { paragraph("Cap|tion", align = TextAlign.Center) }

        val result = value.setTextType(TextType.Styled("caption"))

        assertEquals("""paragraph (caption) center "Cap|tion"""", result.render())
    }

    @Test
    fun `GIVEN a styled paragraph WHEN its text type is read THEN it is the named style`() {
        val value = editor { paragraph("Cap|tion", style = "caption") }

        assertEquals(TextType.Styled("caption"), value.textType)
    }

    @Test
    fun `GIVEN a styled paragraph WHEN it is set back to Text THEN the style is cleared`() {
        val value = editor { paragraph("Cap|tion", style = "caption") }

        val result = value.setTextType(TextType.Paragraph)

        assertEquals("""paragraph "Cap|tion"""", result.render())
    }

    @Test
    fun `GIVEN a styled paragraph WHEN it becomes a heading THEN the style is dropped`() {
        val value = editor { paragraph("Cap|tion", style = "caption") }

        val result = value.setTextType(TextType.Heading(2)).setTextType(TextType.Paragraph)

        assertEquals("""paragraph "Cap|tion"""", result.render())
    }

    @Test
    fun `GIVEN a heading WHEN a named style is set THEN it becomes a styled paragraph`() {
        val value = editor { heading(1, "Ti|tle", align = TextAlign.Right) }

        val result = value.setTextType(TextType.Styled("caption"))

        assertEquals("""paragraph (caption) right "Ti|tle"""", result.render())
    }

    @Test
    fun `GIVEN the first paragraph of a list item WHEN a named style is set THEN it takes the style`() {
        val value = editor { bullets { item { paragraph("One|") } } }

        val result = value.setTextType(TextType.Styled("caption"))

        assertEquals("caption", (result.focusedBlock as Paragraph).style)
    }

    @Test
    fun `GIVEN a caret at the end of a styled paragraph WHEN Return is pressed THEN the new line is plain text`() {
        val value = editor { paragraph("Caption|", style = "caption") }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph (caption) "Caption"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }
}
