package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FormatCommandsTest {

    @Test
    fun `GIVEN a focused paragraph WHEN its type is set to a heading THEN it becomes a heading keeping the caret`() {
        val value = editor { paragraph("Ti|tle") }

        val result = value.setTextType(TextType.Heading(1))

        assertEquals("""heading 1 "Ti|tle"""", result.render())
    }

    @Test
    fun `GIVEN marked text WHEN its type is set to code THEN the marks are dropped`() {
        val value = editor { paragraph("<b>val|</b> a") }

        val result = value.setTextType(TextType.Code)

        assertEquals("""codeBlock "val| a"""", result.render())
    }

    @Test
    fun `GIVEN the first paragraph of a list item WHEN its type is set to a heading THEN nothing changes`() {
        val value = editor { bullets { item { paragraph("One|") } } }

        val result = value.setTextType(TextType.Heading(2))

        assertSame(value, result)
    }

    @Test
    fun `GIVEN a paragraph WHEN the quote is toggled THEN it is wrapped in a quote`() {
        val value = editor { paragraph("Wise| words") }

        val result = value.toggleBlockquote()

        assertEquals(
            """
            blockquote
              paragraph "Wise| words"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a quoted paragraph WHEN the quote is toggled THEN it leaves the quote`() {
        val value = editor {
            quote {
                paragraph("First")
                paragraph("Sec|ond")
            }
        }

        val result = value.toggleBlockquote()

        assertEquals(
            """
            blockquote
              paragraph "First"
            paragraph "Sec|ond"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a paragraph WHEN a bullet list is toggled THEN it becomes the only item of a new list`() {
        val value = editor { paragraph("One|") }

        val result = value.toggleList(ListKind.Bullet)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "One|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a paragraph after a bullet list WHEN a bullet list is toggled THEN it joins that list`() {
        val value = editor {
            bullets { item { paragraph("One") } }
            paragraph("Two|")
        }

        val result = value.toggleList(ListKind.Bullet)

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
    fun `GIVEN a heading WHEN a bullet list is toggled THEN it becomes a paragraph in the list`() {
        val value = editor { heading(2, "Title|") }

        val result = value.toggleList(ListKind.Bullet)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "Title|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an item of a bullet list WHEN a bullet list is toggled THEN the item leaves the list`() {
        val value = editor { bullets { item { paragraph("One|") } } }

        val result = value.toggleList(ListKind.Bullet)

        assertEquals("""paragraph "One|"""", result.render())
    }

    @Test
    fun `GIVEN an item of a bullet list WHEN an ordered list is toggled THEN the list becomes ordered`() {
        val value = editor {
            bullets {
                item { paragraph("One|") }
                item { paragraph("Two") }
            }
        }

        val result = value.toggleList(ListKind.Ordered)

        assertEquals(
            """
            orderedList
              listItem
                paragraph "One|"
              listItem
                paragraph "Two"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an item of a bullet list WHEN a task list is toggled THEN its items become unchecked tasks`() {
        val value = editor { bullets { item { paragraph("One|") } } }

        val result = value.toggleList(ListKind.Task)

        assertEquals(
            """
            taskList
              taskItem
                paragraph "One|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN an unchecked task WHEN it is toggled THEN it is checked`() {
        val value = editor { tasks { task { paragraph("To do|") } } }

        val result = value.toggleTask(BlockId(2))

        assertEquals(
            """
            taskList
              taskItem checked
                paragraph "To do|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret inside a paragraph WHEN a rule is inserted THEN the paragraph splits around the rule`() {
        val value = editor { paragraph("Ab|ove") }

        val result = value.insertHorizontalRule()

        assertEquals(
            """
            paragraph "Ab"
            horizontalRule
            paragraph "|ove"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret in a task inside a quote WHEN the format is read THEN it reports the paragraph the task list and the quote`() {
        val value = editor { quote { tasks { task { paragraph("Do|") } } } }

        val format = Triple(value.textType, value.listKind, value.inBlockquote)

        assertEquals(TextType.Paragraph, format.first)
        assertEquals(ListKind.Task, format.second)
        assertTrue(format.third)
    }
}
