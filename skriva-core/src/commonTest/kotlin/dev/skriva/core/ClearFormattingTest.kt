package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ClearFormattingTest {

    @Test
    fun `GIVEN a selection with bold colour and a link WHEN formatting is cleared THEN only the link stays`() {
        val value = editor { paragraph("[<b>bo</b><c:#e60000>re</c:#e60000><a>ln</a>]x") }

        val result = value.clearFormatting()

        assertEquals("""paragraph "[bore<a>ln</a>]x"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the end of bold text WHEN formatting is cleared THEN typing carries on plain`() {
        val value = editor { paragraph("<b>bold|</b>") }

        val result = value.clearFormatting().commitText("x")

        assertEquals("""paragraph "<b>bold</b>x|"""", result.render())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN formatting is cleared THEN only the selected parts lose their marks`() {
        val value = editor {
            paragraph("<i>on^e</i>")
            paragraph("<u>tw|o</u>")
        }

        val result = value.clearFormatting()

        assertEquals(
            """
            paragraph "<i>on</i>^e"
            paragraph "tw|<u>o</u>"
            """.trimIndent(),
            result.render(),
        )
    }
}
