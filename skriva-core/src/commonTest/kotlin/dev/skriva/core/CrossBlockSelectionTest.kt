package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CrossBlockSelectionTest {

    @Test
    fun `GIVEN one block WHEN a range inside it is selected THEN it is an ordinary selection`() {
        val value = editor { paragraph("|Hello") }

        val result = value.selectRange(Position(BlockId(1), 1), Position(BlockId(1), 4))

        assertEquals("""paragraph "H[ell]o"""", result.render())
        assertNull(result.anchor)
    }

    @Test
    fun `GIVEN two paragraphs WHEN a range across them is selected THEN the anchor stays in the first and the head is in the second`() {
        val value = editor {
            paragraph("|Hello")
            paragraph("world")
        }

        val result = value.selectRange(Position(BlockId(1), 2), Position(BlockId(2), 3))

        assertEquals(
            """
            paragraph "He^llo"
            paragraph "[wor]ld"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN two paragraphs WHEN a range is selected backwards across them THEN the head is in the first`() {
        val value = editor {
            paragraph("|Hello")
            paragraph("world")
        }

        val result = value.selectRange(Position(BlockId(2), 3), Position(BlockId(1), 2))

        assertEquals(
            """
            paragraph "He]llo["
            paragraph "wor^ld"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN it is deleted THEN the ends join`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val result = value.deleteSelection()

        assertEquals("""paragraph "He|ld"""", result.render())
    }

    @Test
    fun `GIVEN a backward selection across paragraphs WHEN it is deleted THEN the ends join`() {
        val value = editor {
            paragraph("He]llo[")
            paragraph("wor^ld")
        }

        val result = value.deleteSelection()

        assertEquals("""paragraph "He|ld"""", result.render())
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN text is typed THEN it replaces the selection`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val result = value.commitText("y")

        assertEquals("""paragraph "Hey|ld"""", result.render())
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN backspace is sent THEN the selection is deleted`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals("""paragraph "He|ld"""", result.render())
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN return is pressed THEN the selection is deleted then the block splits`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            paragraph "He"
            paragraph "|ld"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection from a paragraph into a list WHEN it is deleted THEN emptied items go and the rest of the list stays`() {
        val value = editor {
            paragraph("A^bc")
            bullets {
                item { paragraph("One") }
                item { paragraph("[Tw]o") }
                item { paragraph("Three") }
            }
        }

        val result = value.deleteSelection()

        assertEquals(
            """
            paragraph "A|o"
            bulletList
              listItem
                paragraph "Three"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection ending in an item's only paragraph before its nested list WHEN it is deleted THEN the item keeps an empty first paragraph`() {
        val value = editor {
            paragraph("A^bc")
            bullets {
                item {
                    paragraph("[One]")
                    bullets { item { paragraph("Nested") } }
                }
            }
        }

        val result = value.deleteSelection()

        assertEquals(
            """
            paragraph "A|"
            bulletList
              listItem
                paragraph ""
                bulletList
                  listItem
                    paragraph "Nested"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a rule inside the selection WHEN it is deleted THEN the rule goes too`() {
        val value = editor {
            paragraph("a^b")
            rule()
            paragraph("[c]d")
        }

        val result = value.deleteSelection()

        assertEquals("""paragraph "a|d"""", result.render())
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN bold is toggled THEN every selected part is bold`() {
        val value = editor {
            paragraph("a^b")
            paragraph("[c]d")
        }

        val result = value.toggleMark(Mark.Bold)

        assertEquals(
            """
            paragraph "a^<b>b</b>"
            paragraph "[<b>c</b>]d"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN three paragraphs with a selection across them WHEN each block's part is read THEN the middle one is whole`() {
        val value = editor {
            paragraph("a^b")
            paragraph("middle")
            paragraph("[c]d")
        }

        val parts = listOf(1L, 2L, 3L).map { value.selectionIn(BlockId(it)) }

        assertEquals(listOf(TextRegion(1, 2), TextRegion(0, 6), TextRegion(0, 1)), parts)
    }

    @Test
    fun `GIVEN a backward selection across paragraphs WHEN its ends are read THEN they come in document order`() {
        val value = editor {
            paragraph("He]llo[")
            paragraph("wor^ld")
        }

        val ends = value.selectionEnds()

        assertEquals(Position(BlockId(1), 2) to Position(BlockId(2), 3), ends)
    }

    @Test
    fun `GIVEN a backward selection inside one block WHEN its ends are read THEN they come in text order`() {
        val value = editor { paragraph("H]ell[o") }

        val ends = value.selectionEnds()

        assertEquals(Position(BlockId(1), 1) to Position(BlockId(1), 4), ends)
    }

    @Test
    fun `GIVEN positions in different blocks WHEN they are compared THEN document order decides`() {
        val value = editor {
            paragraph("abc|")
            bullets { item { paragraph("def") } }
        }

        val before = value.document.isBefore(Position(BlockId(1), 3), Position(BlockId(4), 0))
        val after = value.document.isBefore(Position(BlockId(4), 0), Position(BlockId(1), 3))

        assertEquals(true to false, before to after)
    }

    @Test
    fun `GIVEN positions in one block WHEN they are compared THEN the offset decides`() {
        val value = editor { paragraph("abc|") }

        val before = value.document.isBefore(Position(BlockId(1), 1), Position(BlockId(1), 2))
        val same = value.document.isBefore(Position(BlockId(1), 2), Position(BlockId(1), 2))

        assertEquals(true to false, before to same)
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN the selected text is read THEN the parts are joined by newlines`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val text = value.selectedText

        assertEquals("llo\nwor", text)
    }

    @Test
    fun `GIVEN a selection across paragraphs WHEN the caret moves right THEN the selection collapses to its end`() {
        val value = editor {
            paragraph("He^llo")
            paragraph("[wor]ld")
        }

        val result = value.moveCaretRight()

        assertEquals(
            """
            paragraph "Hello"
            paragraph "wor|ld"
            """.trimIndent(),
            result.render(),
        )
        assertNull(result.anchor)
    }

    @Test
    fun `GIVEN a caret in a document WHEN everything is selected THEN the selection runs from the first block to the last`() {
        val value = editor {
            paragraph("One")
            bullets { item { paragraph("Tw|o") } }
            paragraph("Three")
        }

        val result = value.selectAll()

        assertEquals(
            """
            paragraph "^One"
            bulletList
              listItem
                paragraph "Two"
            paragraph "[Three]"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a single paragraph WHEN everything is selected THEN the whole paragraph is selected`() {
        val value = editor { paragraph("He|llo") }

        assertEquals("""paragraph "[Hello]"""", value.selectAll().render())
    }
}
