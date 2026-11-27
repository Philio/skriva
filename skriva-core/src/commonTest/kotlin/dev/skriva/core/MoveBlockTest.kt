package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class MoveBlockTest {

    @Test
    fun `GIVEN three paragraphs WHEN the first moves to the end THEN the caret goes with it`() {
        val value = editor {
            paragraph("One|")
            paragraph("Two")
            paragraph("Three")
        }

        val result = value.moveBlock(value.idOf("One"), parent = null, index = 3)

        assertEquals(
            """
            paragraph "Two"
            paragraph "Three"
            paragraph "One|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN three paragraphs WHEN the last moves to the top THEN it comes first`() {
        val value = editor {
            paragraph("One")
            paragraph("Two")
            paragraph("Three|")
        }

        val result = value.moveBlock(value.idOf("Three"), parent = null, index = 0)

        assertEquals(listOf("Three", "One", "Two"), result.texts())
    }

    @Test
    fun `GIVEN a paragraph and a bullet list WHEN the paragraph moves into the list THEN it becomes an item`() {
        val value = editor {
            paragraph("Loose|")
            bullets { item { paragraph("One") } }
        }
        val list = value.document.blocks[1].id

        val result = value.moveBlock(value.idOf("Loose"), parent = list, index = 1)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "Loose|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a paragraph and a task list WHEN the paragraph moves into the list THEN it becomes an unchecked task`() {
        val value = editor {
            paragraph("Loose|")
            tasks { task(checked = true) { paragraph("Done") } }
        }
        val list = value.document.blocks[1].id

        val result = value.moveBlock(value.idOf("Loose"), parent = list, index = 0)

        assertEquals(
            """
            taskList
              taskItem
                paragraph "Loose|"
              taskItem checked
                paragraph "Done"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a list item with a nested list WHEN it moves out of the list THEN it becomes its content with the nested list`() {
        val value = editor {
            paragraph("Top")
            bullets {
                item {
                    paragraph("Parent|")
                    bullets { item { paragraph("Child") } }
                }
                item { paragraph("Other") }
            }
        }
        val item = value.itemOf("Parent")

        val result = value.moveBlock(item, parent = null, index = 0)

        assertEquals(
            """
            paragraph "Parent|"
            bulletList
              listItem
                paragraph "Child"
            paragraph "Top"
            bulletList
              listItem
                paragraph "Other"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN the only item of a list WHEN it moves out THEN the empty list disappears`() {
        val value = editor {
            paragraph("Top")
            bullets { item { paragraph("Only|") } }
        }

        val result = value.moveBlock(value.itemOf("Only"), parent = null, index = 0)

        assertEquals(
            """
            paragraph "Only|"
            paragraph "Top"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a task item WHEN it moves into a bullet list THEN it becomes a bullet item`() {
        val value = editor {
            tasks { task { paragraph("Task|") } }
            bullets { item { paragraph("Bullet") } }
        }
        val bullets = value.document.blocks[1].id

        val result = value.moveBlock(value.itemOf("Task"), parent = bullets, index = 1)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "Bullet"
              listItem
                paragraph "Task|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a list WHEN it is moved into its own item THEN nothing changes`() {
        val value = editor { bullets { item { paragraph("One|") } } }
        val list = value.document.blocks[0].id

        val result = value.moveBlock(list, parent = value.itemOf("One"), index = 1)

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a paragraph WHEN it is dropped where it already is THEN nothing changes`() {
        val value = editor {
            paragraph("One|")
            paragraph("Two")
        }

        assertSame(value, value.moveBlock(value.idOf("One"), parent = null, index = 1))
    }

    private fun EditorValue.idOf(text: String): BlockId = document.textBlocks().first { it.content.text == text }.id

    private fun EditorValue.itemOf(text: String): BlockId {
        val path = document.pathOf(idOf(text))!!
        return document.blockAt(path.dropLast(1)).id
    }

    private fun EditorValue.texts(): List<String> = document.textBlocks().map { it.content.text }
}
