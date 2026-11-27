package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class InlineEditingTest {

    @Test
    fun `GIVEN a caret WHEN text is committed THEN it is inserted and the caret follows it`() {
        val value = editor { paragraph("Hel|") }

        val result = value.commitText("lo")

        assertEquals("""paragraph "Hello|"""", result.render())
    }

    @Test
    fun `GIVEN a selection WHEN text is committed THEN it replaces the selection`() {
        val value = editor { paragraph("Hello [there] world") }

        val result = value.commitText("big")

        assertEquals("""paragraph "Hello big| world"""", result.render())
    }

    @Test
    fun `GIVEN a composition WHEN text is committed THEN it replaces the composition and ends it`() {
        val value = editor { paragraph("Hello {wor|}") }

        val result = value.commitText("world")

        assertEquals("""paragraph "Hello world|"""", result.render())
    }

    @Test
    fun `GIVEN a new cursor position before the text WHEN text is committed THEN the caret is placed relative to its start`() {
        val value = editor { paragraph("ab|") }

        val result = value.commitText("cd", newCursorPosition = 0)

        assertEquals("""paragraph "ab|cd"""", result.render())
    }

    @Test
    fun `GIVEN a caret WHEN composing text is set THEN it is inserted as a composition`() {
        val value = editor { paragraph("Hello |") }

        val result = value.setComposingText("wo")

        assertEquals("""paragraph "Hello {wo|}"""", result.render())
    }

    @Test
    fun `GIVEN a composition WHEN composing text is set again THEN it replaces the composition`() {
        val value = editor { paragraph("Hello {wo|}") }

        val result = value.setComposingText("wor")

        assertEquals("""paragraph "Hello {wor|}"""", result.render())
    }

    @Test
    fun `GIVEN a composition WHEN empty composing text is set THEN the composed text is removed and no composition remains`() {
        val value = editor { paragraph("Hello {w|}") }

        val result = value.setComposingText("")

        assertEquals("""paragraph "Hello |"""", result.render())
    }

    @Test
    fun `GIVEN a composition WHEN composing is finished THEN the text stays and the composition ends`() {
        val value = editor { paragraph("Hello {wor|}") }

        val result = value.finishComposingText()

        assertEquals("""paragraph "Hello wor|"""", result.render())
    }

    @Test
    fun `GIVEN existing text WHEN a reversed composing region is set THEN that text becomes the composition`() {
        val value = editor { paragraph("Hello world|") }

        val result = value.setComposingRegion(11, 6)

        assertEquals("""paragraph "Hello {world|}"""", result.render())
    }

    @Test
    fun `GIVEN existing text WHEN an empty composing region is set THEN no composition is made`() {
        val value = editor { paragraph("Hello|") }

        val result = value.setComposingRegion(2, 2)

        assertEquals("""paragraph "Hello|"""", result.render())
    }

    @Test
    fun `GIVEN a block WHEN a selection past its end is set THEN it is clamped to the text`() {
        val value = editor { paragraph("Hello|") }

        val result = value.setSelection(1, 40)

        assertEquals("""paragraph "H[ello]"""", result.render())
    }

    @Test
    fun `GIVEN a caret after bold text WHEN text is committed THEN it continues the bold`() {
        val value = editor { paragraph("<b>bold|</b> text") }

        val result = value.commitText("er")

        assertEquals("""paragraph "<b>bolder</b>| text"""", result.render())
    }

    @Test
    fun `GIVEN a caret in a nested list item WHEN text is committed THEN only that item changes`() {
        val value = editor {
            paragraph("First")
            bullets { item { paragraph("Sec|") } }
        }

        val result = value.commitText("ond")

        assertEquals(
            """
            paragraph "First"
            bulletList
              listItem
                paragraph "Second|"
            """.trimIndent(),
            result.render(),
        )
    }
}
