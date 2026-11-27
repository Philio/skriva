package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class SplitBlockTest {

    @Test
    fun `GIVEN a caret inside a paragraph WHEN a newline is committed THEN the rest moves to a new paragraph with the caret at its start`() {
        val value = editor { paragraph("Hello| world") }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph "Hello"
            paragraph "| world"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the end of a heading WHEN a newline is committed THEN a paragraph follows it`() {
        val value = editor { heading(1, "Title|") }

        val result = value.commitText("\n")

        assertEquals(
            """
            heading 1 "Title"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a centred paragraph WHEN it is split THEN both halves stay centred`() {
        val value = editor { paragraph("Left| right", align = TextAlign.Center) }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph center "Left"
            paragraph center "| right"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret in a code block WHEN a newline is committed THEN the newline stays inside the block`() {
        val value = editor { code("val a = 1|") }

        val result = value.commitText("\n")

        assertEquals("""codeBlock "val a = 1\n|"""", result.render())
    }

    @Test
    fun `GIVEN a selection WHEN a newline is committed THEN the selection is removed before splitting`() {
        val value = editor { paragraph("Hel[lo wo]rld") }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph "Hel"
            paragraph "|rld"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret inside bold text WHEN it is split THEN both halves keep the bold`() {
        val value = editor { paragraph("<b>bo|ld</b>") }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph "<b>bo</b>"
            paragraph "|<b>ld</b>"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret WHEN text with several lines is committed THEN each line becomes a block and the caret ends after the last line`() {
        val value = editor { paragraph("a|b") }

        val result = value.commitText("1\n2\n3")

        assertEquals(
            """
            paragraph "a1"
            paragraph "2"
            paragraph "3|b"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a block followed by another WHEN it is split THEN the original keeps its id and the new block gets an unused one`() {
        val value = editor {
            paragraph("First|")
            paragraph("Second")
        }

        val result = value.commitText("\n")

        assertEquals(listOf(BlockId(1), BlockId(3), BlockId(2)), result.document.blocks.map { it.id })
        assertEquals(BlockId(3), result.focus)
    }
}
