package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class FontTest {

    @Test
    fun `GIVEN a selected word WHEN its font is set THEN the word takes the font`() {
        val value = editor { paragraph("Say [hello] there") }

        val result = value.setFont("serif")

        assertEquals("""paragraph "Say [<f:serif>hello</f:serif>] there"""", result.render())
    }

    @Test
    fun `GIVEN text in a font WHEN the font is set to the default THEN the font is removed`() {
        val value = editor { paragraph("[<f:serif>Hello</f:serif>]") }

        val result = value.setFont(null)

        assertEquals("""paragraph "[Hello]"""", result.render())
    }

    @Test
    fun `GIVEN text in one font WHEN part of it gets another font THEN only that part changes`() {
        val value = editor { paragraph("<f:serif>He[ll]o</f:serif>") }

        val result = value.setFont("casual")

        assertEquals("""paragraph "<f:serif>He</f:serif>[<f:casual>ll</f:casual>]<f:serif>o</f:serif>"""", result.render())
    }

    @Test
    fun `GIVEN coloured text WHEN part of it gets a font THEN the colour is kept throughout`() {
        val red = Mark.TextStyle(color = "#e60000")
        val content = InlineContent("Hello", listOf(MarkRange(0, 5, red)))

        val result = content.updateTextStyle(1, 3) { it.copy(font = "serif") }

        assertEquals(
            listOf(MarkRange(0, 1, red), MarkRange(1, 3, red.copy(font = "serif")), MarkRange(3, 5, red)),
            result.marks,
        )
    }

    @Test
    fun `GIVEN a caret WHEN a font is set and text is typed THEN the typed text takes the font`() {
        val value = editor { paragraph("Hi |") }

        val result = value.setFont("serif").commitText("x")

        assertEquals("""paragraph "Hi <f:serif>x</f:serif>|"""", result.render())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN a font is set THEN both parts take it`() {
        val value = editor {
            paragraph("On^e")
            paragraph("Tw|o")
        }

        val result = value.setFont("serif")

        assertEquals(
            """
            paragraph "On^<f:serif>e</f:serif>"
            paragraph "<f:serif>Tw</f:serif>|o"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a focused code block WHEN a font is set THEN nothing changes`() {
        val value = editor { code("val| a") }

        val result = value.setFont("serif")

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a caret inside text in a font WHEN the font is read THEN it is that font`() {
        val value = editor { paragraph("<f:serif>He|llo</f:serif>") }

        assertEquals("serif", value.font)
    }

    @Test
    fun `GIVEN a selection over two fonts WHEN the font is read THEN there is none`() {
        val value = editor { paragraph("[<f:serif>He</f:serif>llo]") }

        assertNull(value.font)
    }
}
