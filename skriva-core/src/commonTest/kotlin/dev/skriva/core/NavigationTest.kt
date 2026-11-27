package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NavigationTest {

    @Test
    fun `GIVEN a composition in one block WHEN another block is focused THEN the caret moves there and the composition ends`() {
        val value = editor {
            paragraph("{ab|}")
            paragraph("cd")
        }

        val result = value.focusAt(BlockId(2), 1)

        assertEquals(
            """
            paragraph "ab"
            paragraph "c|d"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a short block WHEN it is focused past its end THEN the caret is clamped to the end`() {
        val value = editor {
            paragraph("|ab")
            paragraph("cd")
        }

        val result = value.focusAt(BlockId(2), 9)

        assertEquals(
            """
            paragraph "ab"
            paragraph "cd|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a rule WHEN it is focused THEN nothing changes`() {
        val value = editor {
            paragraph("|ab")
            rule()
        }

        val result = value.focusAt(BlockId(2), 0)

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a caret at the start of a block WHEN it moves left THEN it lands at the end of the previous text block skipping rules and leaving containers`() {
        val value = editor {
            bullets { item { paragraph("ab") } }
            rule()
            paragraph("|cd")
        }

        val result = value.moveCaretLeft()

        assertEquals(
            """
            bulletList
              listItem
                paragraph "ab|"
            horizontalRule
            paragraph "cd"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret inside a block WHEN it moves left THEN it moves one character`() {
        val value = editor { paragraph("ab|") }

        val result = value.moveCaretLeft()

        assertEquals("""paragraph "a|b"""", result.render())
    }

    @Test
    fun `GIVEN a selection WHEN the caret moves left THEN it collapses to the selection start`() {
        val value = editor { paragraph("a[bc]d") }

        val result = value.moveCaretLeft()

        assertEquals("""paragraph "a|bcd"""", result.render())
    }

    @Test
    fun `GIVEN a caret at the end of a block WHEN it moves right THEN it lands at the start of the next text block inside a quote`() {
        val value = editor {
            paragraph("ab|")
            quote { paragraph("cd") }
        }

        val result = value.moveCaretRight()

        assertEquals(
            """
            paragraph "ab"
            blockquote
              paragraph "|cd"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an emoji after the caret WHEN it moves right THEN it steps over the whole emoji`() {
        val value = editor { paragraph("|😀b") }

        val result = value.moveCaretRight()

        assertEquals("""paragraph "😀|b"""", result.render())
    }
}
