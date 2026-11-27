package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class AlignTest {

    @Test
    fun `GIVEN a focused paragraph WHEN it is centred THEN it is centre aligned keeping the caret`() {
        val value = editor { paragraph("Mid|dle") }

        val result = value.setAlign(TextAlign.Center)

        assertEquals("""paragraph center "Mid|dle"""", result.render())
    }

    @Test
    fun `GIVEN a centred paragraph WHEN it is aligned left THEN it stores no alignment`() {
        val value = editor { paragraph("Mid|dle", align = TextAlign.Center) }

        val result = value.setAlign(TextAlign.Left)

        assertEquals("""paragraph "Mid|dle"""", result.render())
    }

    @Test
    fun `GIVEN a heading WHEN it is aligned right THEN it keeps its level`() {
        val value = editor { heading(2, "Ti|tle") }

        val result = value.setAlign(TextAlign.Right)

        assertEquals("""heading 2 right "Ti|tle"""", result.render())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN they are justified THEN both are justified`() {
        val value = editor {
            paragraph("On^e")
            paragraph("Tw|o")
            paragraph("Three")
        }

        val result = value.setAlign(TextAlign.Justify)

        assertEquals(
            """
            paragraph justify "On^e"
            paragraph justify "Tw|o"
            paragraph "Three"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a focused code block WHEN it is centred THEN nothing changes`() {
        val value = editor { code("val| a") }

        val result = value.setAlign(TextAlign.Center)

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a right aligned paragraph WHEN its alignment is read THEN it is right`() {
        val value = editor { paragraph("Ri|ght", align = TextAlign.Right) }

        assertEquals(TextAlign.Right, value.align)
    }

    @Test
    fun `GIVEN a paragraph with no alignment WHEN its alignment is read THEN it is left`() {
        val value = editor { paragraph("Pla|in") }

        assertEquals(TextAlign.Left, value.align)
    }
}
