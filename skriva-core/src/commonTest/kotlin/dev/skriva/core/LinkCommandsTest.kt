package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinkCommandsTest {

    private val example = "https://example.com"

    @Test
    fun `GIVEN a selection WHEN a link is set THEN the selection links there`() {
        val value = editor { paragraph("a[bc]d") }

        val result = value.setLink(example)

        assertEquals("""paragraph "a[<a>bc</a>]d"""", result.render())
    }

    @Test
    fun `GIVEN a linked selection WHEN a different link is set THEN only the new link covers it`() {
        val value = editor { paragraph("[<a>link</a>]") }

        val result = value.setLink("https://skriva.dev")

        assertEquals(listOf(MarkRange(0, 4, Mark.Link("https://skriva.dev"))), result.focusedBlock.content.marks)
    }

    @Test
    fun `GIVEN a linked selection WHEN the link is removed THEN the text stays without it`() {
        val value = editor { paragraph("[<b><a>bc</a></b>]") }

        val result = value.setLink(null)

        assertEquals("""paragraph "[<b>bc</b>]"""", result.render())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN a link is set THEN both selected parts link`() {
        val value = editor {
            paragraph("on^e")
            paragraph("tw|o")
        }

        val result = value.setLink(example)

        assertEquals(listOf(example, example), result.document.textBlocks().map { block -> block.content.marks.single().mark.let { (it as Mark.Link).href } })
        assertEquals(listOf(MarkRange(2, 3, Mark.Link(example)), MarkRange(0, 2, Mark.Link(example))), result.document.textBlocks().map { it.content.marks.single() })
    }

    @Test
    fun `GIVEN a caret WHEN a link is inserted THEN the linked text lands at the caret and typing after it is plain`() {
        val value = editor { paragraph("A|B") }

        val result = value.insertLink("site", example).commitText("x")

        assertEquals("""paragraph "A<a>site</a>x|B"""", result.render())
    }

    @Test
    fun `GIVEN a caret inside a link WHEN a different link is inserted THEN the new text carries only the new link`() {
        val old = Mark.Link(example)
        val new = Mark.Link("https://skriva.dev")
        val value = EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("link", listOf(MarkRange(0, 4, old)))))), BlockId(1), TextRegion.caret(2))

        val result = value.insertLink("here", new.href)

        assertEquals("liherenk", result.focusedBlock.content.text)
        assertEquals(listOf(MarkRange(0, 2, old), MarkRange(2, 6, new), MarkRange(6, 8, old)), result.focusedBlock.content.marks.sortedBy { it.start })
    }

    @Test
    fun `GIVEN a caret inside a link WHEN the link is read THEN its address comes back`() {
        assertEquals(example, editor { paragraph("<a>li|nk</a>") }.link)
        assertNull(editor { paragraph("plain|") }.link)
    }
}
