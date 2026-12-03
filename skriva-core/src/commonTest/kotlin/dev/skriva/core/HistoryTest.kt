package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class HistoryTest {

    @Test
    fun `GIVEN a command WHEN it is undone THEN the document and caret return to before`() {
        val before = editor { paragraph("Wise| words") }
        val after = before.toggleBlockquote()

        val (_, undone) = History().record(before, after, at = 0, typing = false).undo(after)!!

        assertEquals("""paragraph "Wise| words"""", undone.render())
    }

    @Test
    fun `GIVEN an undone command WHEN it is redone THEN it is applied again`() {
        val before = editor { paragraph("Wise| words") }
        val after = before.toggleBlockquote()
        val (history, undone) = History().record(before, after, at = 0, typing = false).undo(after)!!

        val (_, redone) = history.redo(undone)!!

        assertEquals(after.render(), redone.render())
    }

    @Test
    fun `GIVEN typing in quick succession WHEN it is undone THEN the whole burst goes at once`() {
        val start = editor { paragraph("|") }
        val a = start.commitText("a")
        val b = a.commitText("b")
        val c = b.commitText("c")
        val history = History()
            .record(start, a, at = 0, typing = true)
            .record(a, b, at = 300, typing = true)
            .record(b, c, at = 600, typing = true)

        val (rest, undone) = history.undo(c)!!

        assertEquals("""paragraph "|"""", undone.render())
        assertFalse(rest.canUndo)
    }

    @Test
    fun `GIVEN a pause in typing WHEN it is undone THEN only the text after the pause goes`() {
        val start = editor { paragraph("|") }
        val a = start.commitText("a")
        val b = a.commitText("b")
        val history = History()
            .record(start, a, at = 0, typing = true)
            .record(a, b, at = 2000, typing = true)

        val (_, undone) = history.undo(b)!!

        assertEquals("""paragraph "a|"""", undone.render())
    }

    @Test
    fun `GIVEN typing then a command WHEN undone twice THEN the command goes first then the typing`() {
        val start = editor { paragraph("|") }
        val typed = start.commitText("a")
        val quoted = typed.toggleBlockquote()
        val history = History()
            .record(start, typed, at = 0, typing = true)
            .record(typed, quoted, at = 100, typing = false)

        val (afterFirst, first) = history.undo(quoted)!!
        val (_, second) = afterFirst.undo(first)!!

        assertEquals(typed.render(), first.render())
        assertEquals(start.render(), second.render())
    }

    @Test
    fun `GIVEN typing straight after a command WHEN it is undone THEN only the typing goes`() {
        val start = editor { paragraph("|") }
        val quoted = start.toggleBlockquote()
        val typed = quoted.commitText("a")
        val history = History()
            .record(start, quoted, at = 0, typing = false)
            .record(quoted, typed, at = 100, typing = true)

        val (_, undone) = history.undo(typed)!!

        assertEquals(quoted.render(), undone.render())
    }

    @Test
    fun `GIVEN only the caret moves WHEN it is recorded THEN there is nothing to undo`() {
        val before = editor { paragraph("He|llo") }

        val history = History().record(before, before.setSelection(4, 4), at = 0, typing = false)

        assertFalse(history.canUndo)
    }

    @Test
    fun `GIVEN an undo WHEN a new edit is recorded THEN there is nothing to redo`() {
        val start = editor { paragraph("Wise| words") }
        val quoted = start.toggleBlockquote()
        val (history, undone) = History().record(start, quoted, at = 0, typing = false).undo(quoted)!!

        val afterEdit = history.record(undone, undone.commitText("x"), at = 100, typing = true)

        assertFalse(afterEdit.canRedo)
    }

    @Test
    fun `GIVEN text still composing WHEN it is undone and redone THEN the redone text is not composing`() {
        val start = editor { paragraph("|") }
        val composing = start.setComposingText("hi")
        val (history, undone) = History().record(start, composing, at = 0, typing = true).undo(composing)!!

        val (_, redone) = history.redo(undone)!!

        assertNull(redone.composition)
        assertEquals("""paragraph "hi|"""", redone.render())
    }

    @Test
    fun `GIVEN more edits than the history keeps WHEN everything is undone THEN the oldest edits stay`() {
        var value = editor { paragraph("|") }
        var history = History()
        repeat(150) { index ->
            val next = value.commitText("x")
            history = history.record(value, next, at = index * 10_000L, typing = true)
            value = next
        }

        var undos = 0
        while (true) {
            val (rest, previous) = history.undo(value) ?: break
            history = rest
            value = previous
            undos++
        }

        assertEquals(100, undos)
        assertEquals(50, value.focusedBlock.content.length)
    }

    @Test
    fun `GIVEN two words typed without a pause WHEN undone THEN the words go one at a time`() {
        val typist = Typist(editor { paragraph("|") })
        typist.keys("Hello world")

        assertEquals("""paragraph "Hello |"""", typist.undo().render())
        assertEquals("""paragraph "|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN a line typed then Enter and another line WHEN undone THEN the first line stays`() {
        val typist = Typist(editor { paragraph("|") })
        typist.keys("Hello")
        typist.type { it.commitText("\n") }
        typist.keys("there")

        assertEquals("""paragraph "Hello|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN Enter at the start of a heading WHEN undone THEN the heading is back as it was`() {
        val typist = Typist(editor { heading(1, "|Title") })
        typist.type { it.commitText("\n") }

        assertEquals("""heading 1 "|Title"""", typist.undo().render())
        assertFalse(typist.canUndo)
    }

    @Test
    fun `GIVEN typing then backspaces WHEN undone THEN only the deleted text comes back`() {
        val typist = Typist(editor { paragraph("|") })
        typist.keys("abc")
        repeat(2) { typist.type { it.deleteSurroundingText(1, 0) } }

        assertEquals("""paragraph "abc|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN backspaces that select the letter before the caret and then delete it WHEN undone THEN the letters come back together`() {
        val typist = Typist(editor { paragraph("abc|") })
        repeat(2) { typist.selectingBackspace() }

        assertEquals("""paragraph "abc|"""", typist.undo().render())
        assertFalse(typist.canUndo)
    }

    @Test
    fun `GIVEN a backspace that selects the letter before the caret and then deletes it WHEN undone THEN the caret comes back after the letter`() {
        val typist = Typist(editor { paragraph("abc|") })
        typist.selectingBackspace()

        assertEquals("""paragraph "abc|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN the caret moved between keystrokes WHEN undone THEN only the text typed at the new spot goes`() {
        val typist = Typist(editor { paragraph("|") })
        typist.keys("ab")
        typist.type { it.setSelection(0, 0) }
        typist.keys("x")

        assertEquals("""paragraph "|ab"""", typist.undo().render())
    }

    @Test
    fun `GIVEN swiped words that arrive with their leading space WHEN undone THEN only the last word goes`() {
        val typist = Typist(editor { paragraph("|") })
        typist.type { it.commitText("Hello") }
        typist.type { it.commitText(" world") }

        assertEquals("""paragraph "Hello|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN a word being composed WHEN undone THEN the whole word goes and earlier words stay`() {
        val typist = Typist(editor { paragraph("|") })
        typist.keys("Hi ")
        listOf("w", "wo", "word").forEach { composing -> typist.type { it.setComposingText(composing) } }
        typist.type { it.finishComposingText() }

        assertEquals("""paragraph "Hi |"""", typist.undo().render())
    }

    @Test
    fun `GIVEN a heading deleted letter by letter WHEN one more delete makes it a paragraph and that is undone THEN the heading comes back with its text`() {
        val typist = Typist(editor { heading(1, "Title|") })
        repeat(6) { typist.type { it.deleteSurroundingText(1, 0) } }

        assertEquals("""heading 1 "Title|"""", typist.undo().render())
    }

    @Test
    fun `GIVEN a paragraph deleted into the one before WHEN undone THEN the merge comes back first`() {
        val typist = Typist(editor {
            paragraph("One")
            paragraph("Tw|")
        })
        repeat(3) { typist.type { it.deleteSurroundingText(1, 0) } }

        assertEquals(
            """
            paragraph "One"
            paragraph "|"
            """.trimIndent(),
            typist.undo().render(),
        )
    }

    @Test
    fun `GIVEN a caption deleted and then the image above it WHEN undone THEN the image comes back on its own`() {
        val typist = Typist(editor {
            custom("image", "src" to "aurora.jpg")
            paragraph("Hi|")
        })
        repeat(3) { typist.type { it.deleteSurroundingText(1, 0) } }

        assertEquals(
            """
            custom image src="aurora.jpg"
            paragraph "|"
            """.trimIndent(),
            typist.undo().render(),
        )
    }

    private class Typist(var value: EditorValue) {
        private var history = History()
        private var clock = 0L

        fun type(edit: (EditorValue) -> EditorValue) {
            val next = edit(value)
            clock += 50
            history = history.record(value, next, clock, typing = true)
            value = next
        }

        fun keys(text: String) = text.forEach { char -> type { it.commitText(char.toString()) } }

        fun selectingBackspace() {
            type { it.setSelection(it.selection.start - 1, it.selection.start) }
            type { it.commitText("") }
        }

        val canUndo: Boolean get() = history.canUndo

        fun undo(): EditorValue {
            val (rest, previous) = history.undo(value)!!
            history = rest
            value = previous
            return previous
        }
    }
}
