package dev.skriva.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.focusAt
import dev.skriva.core.insertCustomBlock
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class InsertInPlaceTest {

    private val photo = object : SkrivaExtension {
        override val blocks = listOf(SkrivaBlockType(type = "photo") { Spacer(modifier = Modifier.height(120.dp)) })
    }

    @Test
    fun GIVEN_the_caret_at_the_start_of_the_first_paragraph_WHEN_a_block_is_inserted_THEN_it_shows_at_the_top_and_the_paragraph_moves_down() = runComposeUiTest {
        val (state, list) = showParagraphs(focus = 1)
        val before = offsetOf(list = list, key = 1L)

        runOnIdle { state.edit { it.insertCustomBlock(type = "photo", attrs = emptyMap()) } }
        waitForIdle()

        val inserted = state.value.document.blocks.first { it is CustomBlock }.id.value
        assertEquals(expected = before, actual = offsetOf(list = list, key = inserted))
        assertEquals(expected = before + sizeOf(list = list, key = inserted), actual = offsetOf(list = list, key = 1L))
    }

    @Test
    fun GIVEN_the_caret_at_the_start_of_a_paragraph_further_down_WHEN_a_block_is_inserted_THEN_it_shows_where_the_paragraph_was_and_the_paragraph_moves_down() = runComposeUiTest {
        val (state, list) = showParagraphs(focus = 15)
        runOnIdle { list.requestScrollToItem(index = 13) }
        waitForIdle()
        val before = offsetOf(list = list, key = 15L)

        runOnIdle { state.edit { it.insertCustomBlock(type = "photo", attrs = emptyMap()) } }
        waitForIdle()

        val inserted = state.value.document.blocks.first { it is CustomBlock }.id.value
        assertEquals(expected = before, actual = offsetOf(list = list, key = inserted))
        assertEquals(expected = before + sizeOf(list = list, key = inserted), actual = offsetOf(list = list, key = 15L))
    }

    @Test
    fun GIVEN_the_editor_scrolled_away_from_the_start_WHEN_the_app_inserts_a_block_at_the_start_THEN_the_visible_paragraphs_stay_put() = runComposeUiTest {
        val (state, list) = showParagraphs(focus = 20)
        runOnIdle { list.requestScrollToItem(index = 18) }
        waitForIdle()
        val before = offsetOf(list = list, key = 20L)

        runOnIdle { state.edit { it.focusAt(BlockId(1), 0).insertCustomBlock(type = "photo", attrs = emptyMap()).focusAt(BlockId(20), 0) } }
        waitForIdle()

        assertEquals(expected = before, actual = offsetOf(list = list, key = 20L))
    }

    private fun ComposeUiTest.showParagraphs(focus: Long): Pair<SkrivaEditorState, LazyListState> {
        val paragraphs = (1L..30L).map { paragraph(id = it, text = "Paragraph $it") }
        val state = SkrivaEditorState(initialValue = valueOf(blocks = paragraphs.toTypedArray(), focus = focus))
        lateinit var list: LazyListState
        setContent {
            list = rememberLazyListState()
            SkrivaEditor(
                state = state,
                colors = TestEditorColors,
                modifier = Modifier.height(300.dp).testTag(EDITOR),
                config = SkrivaConfig(extensions = listOf(photo)),
                scrollState = list,
            )
        }
        onNodeWithTag(EDITOR).requestFocus()
        waitForIdle()
        return state to list
    }

    private fun offsetOf(list: LazyListState, key: Long): Int = list.layoutInfo.visibleItemsInfo.first { it.key == key }.offset

    private fun sizeOf(list: LazyListState, key: Long): Int = list.layoutInfo.visibleItemsInfo.first { it.key == key }.size
}
