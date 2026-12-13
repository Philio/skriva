package dev.skriva.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.commitText
import dev.skriva.core.customBlocks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CustomBlockViewTest {

    private val embeds = object : SkrivaExtension {
        override val blocks = listOf(
            SkrivaBlockType("embed") {
                Column {
                    BasicText("Embed ${block.attrs["id"]}")
                    BasicText("Remove", Modifier.clickable { remove() })
                    BasicText("Next", Modifier.clickable { update(mapOf("id" to "2")) })
                }
            },
        )
    }

    @Test
    fun GIVEN_an_extension_for_a_custom_block_WHEN_the_editor_shows_it_THEN_the_extension_draws_it() = runComposeUiTest {
        show(embed("1"), paragraph(2, "After"))

        onNodeWithText("Embed 1").assertExists()
    }

    @Test
    fun GIVEN_a_custom_block_no_extension_knows_WHEN_shown_THEN_a_placeholder_names_its_type() = runComposeUiTest {
        show(CustomBlock(BlockId(1), "poll"), paragraph(2, "After"))

        onNodeWithText("poll").assertExists()
    }

    @Test
    fun GIVEN_a_custom_block_view_WHEN_it_removes_its_block_THEN_the_block_goes_and_undo_brings_it_back() = runComposeUiTest {
        val state = show(embed("1"), paragraph(2, "After"))

        onNodeWithText("Remove").performClick()
        runOnIdle { assertEquals(emptyList(), state.value.document.customBlocks()) }
        runOnIdle { state.undo() }

        onNodeWithText("Embed 1").assertExists()
    }

    @Test
    fun GIVEN_a_custom_block_view_WHEN_it_updates_its_attributes_THEN_it_redraws_with_them() = runComposeUiTest {
        show(embed("1"), paragraph(2, "After"))

        onNodeWithText("Next").performClick()

        onNodeWithText("Embed 2").assertExists()
    }

    @Test
    fun GIVEN_an_edit_after_a_custom_block_WHEN_blocks_are_rewritten_and_the_edit_undone_THEN_the_rewrite_stays() {
        val state = SkrivaEditorState(valueOf(embed("local"), paragraph(2, ""), focus = 2))
        state.edit { it.commitText("x") }

        state.rewriteBlocks { block -> if (block is CustomBlock) block.copy(attrs = mapOf("id" to "remote")) else block }
        state.undo()

        assertEquals(listOf(mapOf("id" to "remote")), state.value.document.customBlocks().map { it.attrs })
        assertEquals(listOf(""), state.value.texts)
    }

    @Test
    fun GIVEN_a_fresh_editor_WHEN_blocks_are_rewritten_THEN_there_is_nothing_to_undo() {
        val state = SkrivaEditorState(valueOf(embed("local"), paragraph(2, ""), focus = 2))

        state.rewriteBlocks { block -> if (block is CustomBlock) block.copy(attrs = mapOf("id" to "remote")) else block }

        assertFalse(state.canUndo)
    }

    @Test
    fun GIVEN_a_custom_block_view_with_two_root_composables_WHEN_the_editor_shows_it_THEN_the_second_sits_below_the_first() = runComposeUiTest {
        setContent {
            SkrivaEditor(SkrivaEditorState(valueOf(CustomBlock(BlockId(1), "pair"), paragraph(2, "After"))), TestEditorColors, config = SkrivaConfig(extensions = listOf(pairs), labels = TestLabels))
        }

        assertStacked()
    }

    @OptIn(SkrivaInternalApi::class)
    @Test
    fun GIVEN_a_custom_block_view_with_two_root_composables_WHEN_shown_read_only_THEN_the_second_sits_below_the_first() = runComposeUiTest {
        setContent {
            SkrivaBlocks(Document(listOf(CustomBlock(BlockId(1), "pair"), paragraph(2, "After"))), TestEditorColors, config = SkrivaConfig(extensions = listOf(pairs), labels = TestLabels))
        }

        assertStacked()
    }

    private val pairs = object : SkrivaExtension {
        override val blocks = listOf(
            SkrivaBlockType("pair") {
                BasicText("Upper")
                BasicText("Lower")
            },
        )
    }

    private fun ComposeUiTest.assertStacked() {
        val upper = onNodeWithText("Upper").getBoundsInRoot()
        val lower = onNodeWithText("Lower").getBoundsInRoot()
        assertTrue(lower.top >= upper.bottom, "Lower starts at ${lower.top}, inside Upper, which ends at ${upper.bottom}")
    }

    private fun embed(id: String) = CustomBlock(BlockId(1), "embed", mapOf("id" to id))

    private fun ComposeUiTest.show(vararg blocks: Block): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(*blocks, focus = blocks.last().id.value))
        setContent {
            SkrivaEditor(state, TestEditorColors, config = SkrivaConfig(extensions = listOf(embeds), labels = TestLabels))
        }
        return state
    }
}
