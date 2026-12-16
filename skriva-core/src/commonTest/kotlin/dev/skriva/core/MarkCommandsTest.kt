package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkCommandsTest {

    @Test
    fun `GIVEN a selection WHEN bold is toggled THEN the selection becomes bold`() {
        val value = editor { paragraph("a[bc]d") }

        val result = value.toggleMark(Mark.Bold)

        assertEquals("""paragraph "a[<b>bc</b>]d"""", result.render())
    }

    @Test
    fun `GIVEN a bold selection WHEN bold is toggled THEN the bold is removed`() {
        val value = editor { paragraph("a[<b>bc</b>]d") }

        val result = value.toggleMark(Mark.Bold)

        assertEquals("""paragraph "a[bc]d"""", result.render())
    }

    @Test
    fun `GIVEN a partly bold selection WHEN bold is toggled THEN all of it becomes bold`() {
        val value = editor { paragraph("[a<b>b</b>]") }

        val result = value.toggleMark(Mark.Bold)

        assertEquals("""paragraph "[<b>ab</b>]"""", result.render())
    }

    @Test
    fun `GIVEN a caret WHEN bold is toggled and text is typed THEN the typed text is bold`() {
        val value = editor { paragraph("ab|") }

        val result = value.toggleMark(Mark.Bold).commitText("c")

        assertEquals("""paragraph "ab<b>c</b>|"""", result.render())
    }

    @Test
    fun `GIVEN a caret inside bold text WHEN bold is toggled and text is typed THEN the typed text is plain`() {
        val value = editor { paragraph("<b>bo|ld</b>") }

        val result = value.toggleMark(Mark.Bold).commitText("x")

        assertEquals("""paragraph "<b>bo</b>x|<b>ld</b>"""", result.render())
    }

    @Test
    fun `GIVEN bold toggled at the caret WHEN the caret moves before typing THEN the typed text is plain`() {
        val value = editor { paragraph("ab|") }

        val result = value.toggleMark(Mark.Bold).moveCaretLeft().commitText("x")

        assertEquals("""paragraph "ax|b"""", result.render())
    }

    @Test
    fun `GIVEN bold toggled at the caret WHEN a word is composed over two updates THEN the composed word is bold`() {
        val value = editor { paragraph("ab |") }

        val result = value.toggleMark(Mark.Bold).setComposingText("H").setComposingText("He")

        assertEquals("""paragraph "ab {<b>He</b>|}"""", result.render())
    }

    @Test
    fun `GIVEN bold text at the end of a paragraph WHEN return is pressed and text typed THEN the new paragraph continues bold`() {
        val value = editor { paragraph("<b>bold|</b>") }

        val result = value.commitText("\n").commitText("x")

        assertEquals(
            """
            paragraph "<b>bold</b>"
            paragraph "<b>x</b>|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN bold toggled off at the end of bold text WHEN return is pressed and text typed THEN the new paragraph is not bold`() {
        val value = editor { paragraph("<b>bold|</b>") }

        val result = value.toggleMark(Mark.Bold).commitText("\n").commitText("x")

        assertEquals(
            """
            paragraph "<b>bold</b>"
            paragraph "x|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret inside bold italic text WHEN the active marks are read THEN they are bold and italic`() {
        val value = editor { paragraph("<b><i>a|b</i></b>") }

        val active = value.activeMarks

        assertEquals(setOf(Mark.Bold, Mark.Italic), active)
    }

    @Test
    fun `GIVEN bold toggled off at the caret inside bold WHEN the active marks are read THEN bold is not active`() {
        val value = editor { paragraph("<b>bo|ld</b>") }

        val active = value.toggleMark(Mark.Bold).activeMarks

        assertEquals(emptySet(), active)
    }
}
