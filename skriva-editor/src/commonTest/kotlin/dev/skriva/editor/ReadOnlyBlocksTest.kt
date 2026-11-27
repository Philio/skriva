package dev.skriva.editor

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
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
