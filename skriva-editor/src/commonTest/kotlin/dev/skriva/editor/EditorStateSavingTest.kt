package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.Position
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import dev.skriva.core.TextRegion
import dev.skriva.core.commitText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EditorStateSavingTest {

    @Test
    fun GIVEN_a_document_with_every_kind_of_block_and_mark_WHEN_the_screen_is_recreated_THEN_the_document_and_selection_come_back() = runComposeUiTest {
        val edited = EditorValue(
            document = everything,
            focus = BlockId(11),
            selection = TextRegion(1, 4),
            composition = TextRegion(1, 4),
            storedMarks = setOf(Mark.Bold, Mark.TextStyle(color = "#ff0000")),
            anchor = Position(BlockId(2), 2),
        )

        val (before, after) = recreated(valueOf(paragraph(1, "Hello"))) { edit { edited } }

        assertNotSame(before, after)
        assertEquals(edited.copy(composition = null), after.value)
    }

    @Test
    fun GIVEN_an_empty_paragraph_opened_below_an_image_WHEN_the_screen_is_recreated_THEN_it_is_not_kept() = runComposeUiTest {
        val image = CustomBlock(BlockId(2), "image")

        val (_, after) = recreated(valueOf(paragraph(1, "Hi"), image, caret = 2)) {
            edit { it.commitText(" there") }
            openEndSlot()
        }

        assertEquals(Document(listOf(paragraph(1, "Hi there"), image)), after.value.document)
    }

    @Test
    fun GIVEN_reorder_mode_WHEN_the_screen_is_recreated_THEN_it_is_still_on() = runComposeUiTest {
        val (_, after) = recreated(valueOf(paragraph(1, "Hi"), paragraph(2, "there"))) { reorderMode = true }

        assertTrue(after.reorderMode)
    }

    private fun ComposeUiTest.recreated(
        initialValue: EditorValue,
        change: SkrivaEditorState.() -> Unit,
    ): Pair<SkrivaEditorState, SkrivaEditorState> {
        var registry = SaveableStateRegistry(restoredValues = null, canBeSaved = ::plain)
        var shown by mutableStateOf(true)
        val states = mutableListOf<SkrivaEditorState>()
        setContent {
            if (shown) {
                CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                    val state = rememberSaveable(saver = SkrivaEditorState.Saver) { SkrivaEditorState(initialValue) }
                    SideEffect { if (states.lastOrNull() !== state) states += state }
                }
            }
        }
        runOnIdle { states.last().change() }
        val saved = runOnIdle { registry.performSave() }
        shown = false
        waitForIdle()
        registry = SaveableStateRegistry(restoredValues = saved, canBeSaved = ::plain)
        shown = true
        return runOnIdle { states.first() to states.last() }
    }

    private fun plain(value: Any?): Boolean = when (value) {
        null, is String, is Boolean, is Int, is Long -> true
        is List<*> -> value.all(::plain)
        else -> false
    }

    private val everything = Document(
        listOf(
            Heading(BlockId(1), level = 2, content = InlineContent("Title"), align = TextAlign.Center),
            Paragraph(
                BlockId(2),
                InlineContent(
                    "Bold italic underline strike code link colour",
                    listOf(
                        MarkRange(0, 4, Mark.Bold),
                        MarkRange(5, 11, Mark.Italic),
                        MarkRange(12, 21, Mark.Underline),
                        MarkRange(22, 28, Mark.Strike),
                        MarkRange(29, 33, Mark.Code),
                        MarkRange(34, 38, Mark.Link("https://skriva.dev", target = null, rel = null)),
                        MarkRange(39, 45, Mark.TextStyle(color = "#ff0000", backgroundColor = "#00ff00", font = "serif")),
                    ),
                ),
                align = TextAlign.Justify,
                style = "lead",
            ),
            CodeBlock(BlockId(3), InlineContent("val x = 1"), language = "kotlin"),
            HorizontalRule(BlockId(4)),
            CustomBlock(BlockId(5), "image", mapOf("src" to "aurora.jpg", "alt" to "Northern lights")),
            Blockquote(BlockId(6), listOf(Paragraph(BlockId(7), InlineContent("Quoted")))),
            BulletList(BlockId(8), listOf(ListItem(BlockId(9), listOf(Paragraph(BlockId(10), InlineContent("Bullet")))))),
            OrderedList(BlockId(12), listOf(ListItem(BlockId(13), listOf(Paragraph(BlockId(11), InlineContent("Third"))))), start = 3, type = "a"),
            TaskList(BlockId(14), listOf(TaskItem(BlockId(15), listOf(Paragraph(BlockId(16), InlineContent("Done"))), checked = true))),
        ),
    )
}
