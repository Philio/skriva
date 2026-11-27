package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ListEditingTest {

    @Test
    fun `GIVEN a caret inside a list item WHEN a newline is committed THEN the rest moves to a new item`() {
        val value = editor { bullets { item { paragraph("One| two") } } }

        val result = value.commitText("\n")

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "| two"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a checked task WHEN a newline is committed at its end THEN an unchecked task follows`() {
        val value = editor { tasks { task(checked = true) { paragraph("Done|") } } }

        val result = value.commitText("\n")

        assertEquals(
            """
            taskList
              taskItem checked
                paragraph "Done"
              taskItem
                paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty last item WHEN a newline is committed THEN it leaves the list as a paragraph`() {
        val value = editor {
            bullets {
                item { paragraph("One") }
                item { paragraph("|") }
            }
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty middle item WHEN a newline is committed THEN the list splits around a paragraph`() {
        val value = editor {
            numbers {
                item { paragraph("One") }
                item { paragraph("|") }
                item { paragraph("Three") }
            }
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            orderedList
              listItem
                paragraph "One"
            paragraph "|"
            orderedList
              listItem
                paragraph "Three"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an empty nested item WHEN a newline is committed THEN it moves out one level`() {
        val value = editor {
            bullets {
                item {
                    paragraph("One")
                    bullets { item { paragraph("|") } }
                }
            }
        }

        val result = value.commitText("\n")

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of the first item WHEN the character before is deleted THEN the item leaves the list`() {
        val value = editor {
            bullets {
                item { paragraph("|One") }
                item { paragraph("Two") }
            }
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            paragraph "|One"
            bulletList
              listItem
                paragraph "Two"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of a nested item WHEN the character before is deleted THEN it moves out one level taking later siblings with it`() {
        val value = editor {
            bullets {
                item {
                    paragraph("One")
                    bullets {
                        item { paragraph("|A") }
                        item { paragraph("B") }
                    }
                }
            }
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "|A"
                bulletList
                  listItem
                    paragraph "B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a second paragraph in an item WHEN the character before its start is deleted THEN it joins the first paragraph`() {
        val value = editor {
            bullets {
                item {
                    paragraph("One")
                    paragraph("|more")
                }
            }
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One|more"
            """.trimIndent(),
            result.render(),
        )
    }
}
