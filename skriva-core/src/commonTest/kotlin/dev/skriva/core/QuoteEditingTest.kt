package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class QuoteEditingTest {

    @Test
    fun `GIVEN a caret in a quoted paragraph WHEN a newline is committed THEN the paragraph splits inside the quote`() {
        val value = editor { quote { paragraph("Quoted| text") } }

        val result = value.commitText("\n")

        assertEquals(
            """
            blockquote
              paragraph "Quoted"
              paragraph "| text"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty last paragraph in a quote WHEN a newline is committed THEN it leaves the quote`() {
        val value = editor {
            quote {
                paragraph("Quoted")
                paragraph("|")
            }
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            blockquote
              paragraph "Quoted"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty middle paragraph in a quote WHEN a newline is committed THEN the quote splits around it`() {
        val value = editor {
            quote {
                paragraph("First")
                paragraph("|")
                paragraph("Last")
            }
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            blockquote
              paragraph "First"
            paragraph "|"
            blockquote
              paragraph "Last"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of a quote WHEN the character before is deleted THEN the paragraph leaves the quote`() {
        val value = editor { quote { paragraph("|Quoted") } }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "|Quoted"""", result.render())
    }

    @Test
    fun `GIVEN a second quoted paragraph WHEN the character before its start is deleted THEN it joins the first`() {
        val value = editor {
            quote {
                paragraph("First")
                paragraph("|second")
            }
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            blockquote
              paragraph "First|second"
            """.trimIndent(),
            result.render(),
        )
    }
}
