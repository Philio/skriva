package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeleteTest {

    @Test
    fun `GIVEN a caret WHEN one character before it is deleted THEN that character is removed`() {
        val value = editor { paragraph("Hello|") }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "Hell|"""", result.render())
    }

    @Test
    fun `GIVEN a caret WHEN one character after it is deleted THEN that character is removed`() {
        val value = editor { paragraph("|Hello") }

        val result = value.deleteSurroundingText(0, 1)

        assertEquals("""paragraph "|ello"""", result.render())
    }

    @Test
    fun `GIVEN a selection WHEN surrounding text is deleted THEN the text either side goes and the selection stays`() {
        val value = editor { paragraph("ab[cd]ef") }

        val result = value.deleteSurroundingText(1, 1)

        assertEquals("""paragraph "a[cd]f"""", result.render())
    }

    @Test
    fun `GIVEN a composition WHEN text before the caret is deleted THEN the composition ends`() {
        val value = editor { paragraph("ab{cd|}") }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "abc|"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the start of a paragraph WHEN the character before is deleted THEN it joins the previous paragraph`() {
        val value = editor {
            paragraph("Hello")
            paragraph("|world")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "Hello|world"""", result.render())
    }

    @Test
    fun `GIVEN marked paragraphs WHEN they are joined THEN each keeps its marks`() {
        val value = editor {
            paragraph("<b>Hello</b>")
            paragraph("|<i>world</i>")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "<b>Hello</b>|<i>world</i>"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the start of a heading WHEN the character before is deleted THEN it becomes a paragraph`() {
        val value = editor {
            paragraph("Intro")
            heading(2, "|Title")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            paragraph "Intro"
            paragraph "|Title"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty paragraph above a heading WHEN the character before the heading is deleted THEN the empty paragraph goes and the heading stays`() {
        val value = editor {
            paragraph("")
            heading(1, "|Title")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""heading 1 "|Title"""", result.render())
    }

    @Test
    fun `GIVEN an empty paragraph above a styled paragraph WHEN the character before it is deleted THEN the empty paragraph goes and the style stays`() {
        val value = editor {
            paragraph("")
            paragraph("|Photo of Gamla stan", style = "caption")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph (caption) "|Photo of Gamla stan"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the start of a code block WHEN the character before is deleted THEN it becomes a paragraph`() {
        val value = editor { code("|val a") }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "|val a"""", result.render())
    }

    @Test
    fun `GIVEN a rule before the paragraph WHEN the character before its start is deleted THEN the rule is removed`() {
        val value = editor {
            paragraph("Above")
            rule()
            paragraph("|Below")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            paragraph "Above"
            paragraph "|Below"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of the first block WHEN the character before is deleted THEN nothing changes`() {
        val value = editor { paragraph("|Hello") }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "|Hello"""", result.render())
    }

    @Test
    fun `GIVEN a paragraph after a list WHEN the character before its start is deleted THEN it joins the last item`() {
        val value = editor {
            bullets {
                item { paragraph("One") }
                item { paragraph("Two") }
            }
            paragraph("|after")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "Two|after"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an emoji before the caret WHEN one code point is deleted THEN the whole emoji is removed`() {
        val value = editor { paragraph("a😀|") }

        val result = value.deleteSurroundingTextInCodePoints(1, 0)

        assertEquals("""paragraph "a|"""", result.render())
    }

    @Test
    fun `GIVEN an emoji after the caret WHEN one code point after it is deleted THEN the whole emoji is removed`() {
        val value = editor { paragraph("|😀b") }

        val result = value.deleteSurroundingTextInCodePoints(0, 1)

        assertEquals("""paragraph "|b"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the start of a paragraph WHEN one code point before is deleted THEN it joins the previous paragraph`() {
        val value = editor {
            paragraph("Hello")
            paragraph("|world")
        }

        val result = value.deleteSurroundingTextInCodePoints(1, 0)

        assertEquals("""paragraph "Hello|world"""", result.render())
    }

    @Test
    fun `GIVEN a caret in the first paragraph WHEN asked what comes before it THEN nothing does`() {
        val value = editor {
            paragraph("|Hello")
            paragraph("world")
        }

        assertFalse(value.hasBlockBefore)
    }

    @Test
    fun `GIVEN a caret in the second paragraph WHEN asked what comes before it THEN a block does`() {
        val value = editor {
            paragraph("Hello")
            paragraph("|world")
        }

        assertTrue(value.hasBlockBefore)
    }

    @Test
    fun `GIVEN a caption under an image at the top WHEN asked what comes before it THEN the image does`() {
        val value = editor {
            custom("image", "src" to "aurora.jpg")
            paragraph("|Caption")
        }

        assertTrue(value.hasBlockBefore)
    }
}
