package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClipboardTest {

    @Test
    fun `GIVEN a marked selection in a paragraph WHEN it is copied and pasted elsewhere THEN it arrives with its marks`() {
        val source = editor { paragraph("Say [<b>hello</b> there]") }
        val target = editor { paragraph("A|B") }

        val result = target.paste(source.copySelection()!!)

        assertEquals("""paragraph "A<b>hello</b> there|B"""", result.render())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN it is pasted mid paragraph THEN its ends join the text either side of the caret`() {
        val source = editor {
            paragraph("One t^wo")
            paragraph("thr|ee")
        }
        val target = editor { paragraph("A|B") }

        val result = target.paste(source.copySelection()!!)

        assertEquals(
            """
            paragraph "Awo"
            paragraph "thr|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection across list items WHEN it is pasted into a paragraph THEN the later items arrive as a list`() {
        val source = editor {
            bullets {
                item { paragraph("^one") }
                item { paragraph("two|") }
            }
        }
        val target = editor { paragraph("X|Y") }

        val result = target.paste(source.copySelection()!!)

        assertEquals(
            """
            paragraph "Xone"
            bulletList
              listItem
                paragraph "two|Y"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN whole checklist items WHEN they are pasted into an empty paragraph THEN every item arrives in the checklist`() {
        val source = editor {
            tasks {
                task { paragraph("^Skansen") }
                task { paragraph("Cafe|") }
            }
        }
        val target = editor {
            heading(2, "Day two")
            paragraph("|")
        }

        val result = target.paste(source.copySelection()!!)

        assertEquals(
            """
            heading 2 "Day two"
            taskList
              taskItem
                paragraph "Skansen"
              taskItem
                paragraph "Cafe|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection WHEN it is cut THEN it is removed and can be pasted back`() {
        val value = editor { paragraph("Say [hello] there") }

        val (afterCut, fragment) = value.cutSelection()!!

        assertEquals("""paragraph "Say | there"""", afterCut.render())
        assertEquals("""paragraph "Say hello| there"""", afterCut.paste(fragment).render())
    }

    @Test
    fun `GIVEN plain text over two lines WHEN it is pasted into a paragraph THEN each line becomes a paragraph`() {
        val target = editor { paragraph("A|B") }

        val result = target.paste(Fragment.plainText("one\ntwo"))

        assertEquals(
            """
            paragraph "Aone"
            paragraph "two|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN plain text over two lines WHEN it is pasted into a code block THEN the lines stay inside it`() {
        val target = editor { code("a|b") }

        val result = target.paste(Fragment.plainText("x\ny"))

        assertEquals("""codeBlock "ax\ny|b"""", result.render())
    }

    @Test
    fun `GIVEN a selection WHEN something is pasted THEN it replaces the selection`() {
        val target = editor { paragraph("A[xx]B") }

        val result = target.paste(Fragment.plainText("y"))

        assertEquals("""paragraph "Ay|B"""", result.render())
    }

    @Test
    fun `GIVEN only a caret WHEN it is copied THEN there is nothing to copy`() {
        assertNull(editor { paragraph("A|B") }.copySelection())
    }

    @Test
    fun `GIVEN a selection across two paragraphs WHEN its text is read THEN the parts are on separate lines`() {
        val source = editor {
            paragraph("One t^wo")
            paragraph("thr|ee")
        }

        assertEquals("wo\nthr", source.copySelection()!!.text)
    }

    @Test
    fun `GIVEN blocks pasted twice WHEN the document is read THEN every block has its own id`() {
        val fragment = Fragment.plainText("one\ntwo\nthree")
        val target = editor { paragraph("|") }

        val result = target.paste(fragment).paste(fragment)

        val ids = result.document.textBlocks().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `GIVEN windows line endings WHEN plain text is pasted THEN they split lines like new lines`() {
        val target = editor { paragraph("|") }

        val result = target.paste(Fragment.plainText("one\r\ntwo"))

        assertEquals(listOf("one", "two"), result.document.textBlocks().map { it.content.text })
    }
}
