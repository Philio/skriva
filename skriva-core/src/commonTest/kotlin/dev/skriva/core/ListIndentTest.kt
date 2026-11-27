package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ListIndentTest {

    @Test
    fun `GIVEN a second item WHEN it is indented THEN it nests under the first`() {
        val value = editor {
            bullets {
                item { paragraph("One") }
                item { paragraph("|Two") }
            }
        }

        val result = value.indentListItem()

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
                bulletList
                  listItem
                    paragraph "|Two"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN the first item WHEN it is indented THEN nothing changes`() {
        val value = editor { bullets { item { paragraph("One|") } } }

        val result = value.indentListItem()

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a previous item with a nested list WHEN an item is indented THEN it joins that nested list`() {
        val value = editor {
            bullets {
                item {
                    paragraph("One")
                    bullets { item { paragraph("A") } }
                }
                item { paragraph("B|") }
            }
        }

        val result = value.indentListItem()

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
                bulletList
                  listItem
                    paragraph "A"
                  listItem
                    paragraph "B|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a second task WHEN it is indented THEN it nests in a task list`() {
        val value = editor {
            tasks {
                task { paragraph("A") }
                task(checked = true) { paragraph("B|") }
            }
        }

        val result = value.indentListItem()

        assertEquals(
            """
            taskList
              taskItem
                paragraph "A"
                taskList
                  taskItem checked
                    paragraph "B|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a nested item WHEN it is outdented THEN it moves out one level`() {
        val value = editor {
            bullets {
                item {
                    paragraph("One")
                    bullets { item { paragraph("Two|") } }
                }
            }
        }

        val result = value.outdentListItem()

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One"
              listItem
                paragraph "Two|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a top level item WHEN it is outdented THEN it leaves the list`() {
        val value = editor { numbers { item { paragraph("One|") } } }

        val result = value.outdentListItem()

        assertEquals("""paragraph "One|"""", result.render())
    }

    @Test
    fun `GIVEN a paragraph outside any list WHEN it is indented or outdented THEN nothing changes`() {
        val value = editor { paragraph("Plain|") }

        val results = listOf(value.indentListItem(), value.outdentListItem())

        results.forEach { assertSame(value, it) }
    }
}
