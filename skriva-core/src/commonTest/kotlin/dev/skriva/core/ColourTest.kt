package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class ColourTest {

    @Test
    fun `GIVEN a selected word WHEN its colour is set THEN the word takes the colour`() {
        val value = editor { paragraph("Say [hello] there") }

        val result = value.setColor("#e60000")

        assertEquals("""paragraph "Say [<c:#e60000>hello</c:#e60000>] there"""", result.render())
    }

    @Test
    fun `GIVEN text in a font WHEN it is coloured THEN it keeps the font`() {
        val value = editor { paragraph("[<f:serif>hello</f:serif>]") }

        val result = value.setColor("#e60000")

        assertEquals("""paragraph "[<c:#e60000+f:serif>hello</c:#e60000+f:serif>]"""", result.render())
    }

    @Test
    fun `GIVEN coloured text WHEN the colour is cleared THEN the colour is removed`() {
        val value = editor { paragraph("[<c:#e60000>hello</c:#e60000>]") }

        val result = value.setColor(null)

        assertEquals("""paragraph "[hello]"""", result.render())
    }

    @Test
    fun `GIVEN a caret WHEN a highlight is set and text is typed THEN the typed text is highlighted`() {
        val value = editor { paragraph("Hi |") }

        val result = value.setBackgroundColor("#ffff00").commitText("x")

        assertEquals("""paragraph "Hi <bg:#ffff00>x</bg:#ffff00>|"""", result.render())
    }

    @Test
    fun `GIVEN a caret inside red text WHEN the colour is read THEN it is red`() {
        val value = editor { paragraph("<c:#e60000>re|d</c:#e60000>") }

        assertEquals("#e60000", value.color)
    }

    @Test
    fun `GIVEN a selection over red and plain text WHEN the colour is read THEN there is none`() {
        val value = editor { paragraph("[<c:#e60000>red</c:#e60000> plain]") }

        assertNull(value.color)
    }

    @Test
    fun `GIVEN highlighted text WHEN the highlight is read THEN it is that highlight`() {
        val value = editor { paragraph("[<bg:#ffff00>marked</bg:#ffff00>]") }

        assertEquals("#ffff00", value.backgroundColor)
    }

    @Test
    fun `GIVEN a focused code block WHEN a colour is set THEN nothing changes`() {
        val value = editor { code("val| a") }

        assertSame(value, value.setColor("#e60000"))
    }
}
