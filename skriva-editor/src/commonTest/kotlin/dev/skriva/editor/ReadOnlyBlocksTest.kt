package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.BulletList
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, SkrivaInternalApi::class)
class ReadOnlyBlocksTest {

    @Test
    fun GIVEN_a_document_WHEN_shown_read_only_THEN_its_text_shows_and_nothing_takes_focus() = runComposeUiTest {
        show(Document(listOf(Heading(BlockId(1), 1, InlineContent("Title")), Paragraph(BlockId(2), InlineContent("Body")))))

        onNodeWithText("Title").assertExists()
        onNodeWithText("Body").assertExists()
        onAllNodes(isFocusable()).assertCountEquals(0)
    }

    @Test
    fun GIVEN_a_link_WHEN_tapped_read_only_THEN_it_opens() = runComposeUiTest {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        val linked = Paragraph(BlockId(1), InlineContent("Skriva", listOf(MarkRange(0, 6, Mark.Link("https://skriva.dev")))))
        show(Document(listOf(linked)), uriHandler = handler)

        onAllNodesWithText("Skriva").onFirst().performTouchInput { click(centerLeft + Offset(20f, 0f)) }

        runOnIdle { assertEquals(listOf("https://skriva.dev"), opened) }
    }

    @Test
    fun GIVEN_a_ticked_task_WHEN_shown_read_only_THEN_it_shows_ticked_and_cannot_be_toggled() = runComposeUiTest {
        val task = TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("Done"))), checked = true)
        show(Document(listOf(TaskList(BlockId(1), listOf(task)))))

        onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).assertIsOn().assertHasNoClickAction()
    }

    @Test
    fun GIVEN_a_custom_checkbox_WHEN_a_ticked_task_shows_read_only_THEN_it_draws_it_with_no_way_to_tick() = runComposeUiTest {
        val task = TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("Done"))), checked = true)
        setContent {
            SkrivaBlocks(Document(listOf(TaskList(BlockId(1), listOf(task)))), TestEditorColors, checkbox = { checked, onCheckedChange ->
                BasicText(if (onCheckedChange == null) "Locked $checked" else "Tickable")
            })
        }

        onNodeWithText("Locked true").assertExists()
    }

    @Test
    fun GIVEN_a_custom_block_WHEN_shown_read_only_THEN_its_view_is_told_it_cannot_edit() = runComposeUiTest {
        val embeds = object : SkrivaExtension {
            override val blocks = listOf(SkrivaBlockType("embed") { BasicText(if (editable) "Editable" else "Read only") })
        }
        show(Document(listOf(CustomBlock(BlockId(1), "embed"))), SkrivaConfig(extensions = listOf(embeds)))

        onNodeWithText("Read only").assertExists()
    }

    @Test
    fun GIVEN_lists_WHEN_shown_read_only_THEN_their_markers_show() = runComposeUiTest {
        val numbered = OrderedList(
            BlockId(1),
            listOf(ListItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("One")))), ListItem(BlockId(4), listOf(Paragraph(BlockId(5), InlineContent("Two"))))),
        )
        val bullets = BulletList(BlockId(6), listOf(ListItem(BlockId(7), listOf(Paragraph(BlockId(8), InlineContent("Dot"))))))
        show(Document(listOf(numbered, bullets)))

        onNodeWithText("1.").assertExists()
        onNodeWithText("2.").assertExists()
        onNodeWithText("•").assertExists()
    }

    @Test
    fun GIVEN_selectable_blocks_WHEN_a_word_is_long_pressed_THEN_the_menu_offers_copy_and_select_all_only() = runComposeUiTest {
        val menu = RecordingMenu()
        setContent {
            CompositionLocalProvider(LocalTextToolbar provides menu, LocalClipboard provides InMemoryClipboard()) {
                AndroidLook { SkrivaBlocks(Document(listOf(paragraph(1, "Hello world"))), TestEditorColors, selectable = true) }
            }
        }

        onNodeWithText("Hello world").performTouchInput { longClick(Offset(10f, centerY)) }

        runOnIdle {
            assertEquals(TextToolbarStatus.Shown, menu.status)
            assertNotNull(menu.copy)
            assertNotNull(menu.selectAll)
            assertNull(menu.paste)
            assertNull(menu.cut)
        }
    }

    @Test
    fun GIVEN_long_selectable_blocks_WHEN_a_selection_handle_is_held_past_the_bottom_THEN_they_scroll() = runComposeUiTest {
        val scroll = LazyListState()
        setContent {
            CompositionLocalProvider(LocalTextToolbar provides RecordingMenu(), LocalClipboard provides InMemoryClipboard()) {
                AndroidLook {
                    Column(Modifier.fillMaxSize()) {
                        SkrivaBlocks(
                            Document((1L..300L).map { paragraph(it, "Paragraph $it") }),
                            TestEditorColors,
                            Modifier.weight(1f).fillMaxWidth().testTag(EDITOR),
                            scrollState = scroll,
                            selectable = true,
                        )
                        Spacer(Modifier.fillMaxWidth().height(60.dp))
                    }
                }
            }
        }
        onNodeWithText("Paragraph 3").performTouchInput { longClick(Offset(10f, centerY)) }
        val handle = onNodeWithTag(SelectionEndHandleTag).getBoundsInRoot()
        val past = onNodeWithTag(EDITOR).getBoundsInRoot().bottom + 20.dp
        mainClock.autoAdvance = false
        onRoot().performTouchInput {
            val from = Offset(((handle.left + handle.right) / 2).toPx(), ((handle.top + handle.bottom) / 2).toPx())
            down(from)
            repeat(10) { moveTo(Offset(from.x, from.y + (past.toPx() - from.y) * (it + 1) / 10)) }
        }
        val before = runOnIdle { scroll.firstVisibleItemIndex }

        mainClock.advanceTimeBy(1_000)

        val after = runOnIdle { scroll.firstVisibleItemIndex }
        onRoot().performTouchInput { up() }
        assertTrue(after > before, "the blocks stayed at item $after")
    }

    private class RecordingMenu : TextToolbar {
        var copy: (() -> Unit)? = null
        var paste: (() -> Unit)? = null
        var cut: (() -> Unit)? = null
        var selectAll: (() -> Unit)? = null
        override var status: TextToolbarStatus = TextToolbarStatus.Hidden
            private set

        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {
            copy = onCopyRequested
            paste = onPasteRequested
            cut = onCutRequested
            selectAll = onSelectAllRequested
            status = TextToolbarStatus.Shown
        }

        override fun hide() {
            status = TextToolbarStatus.Hidden
        }
    }

    private fun ComposeUiTest.show(document: Document, config: SkrivaConfig = SkrivaConfig(), uriHandler: UriHandler? = null) {
        setContent {
            if (uriHandler == null) {
                SkrivaBlocks(document, TestEditorColors, config = config)
            } else {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) { SkrivaBlocks(document, TestEditorColors, config = config) }
            }
        }
    }
}
