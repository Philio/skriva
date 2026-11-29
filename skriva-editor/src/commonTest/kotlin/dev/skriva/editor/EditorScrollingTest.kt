package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.EditorValue
import dev.skriva.core.Position
import dev.skriva.core.focusAt
import dev.skriva.core.selectRange
import dev.skriva.core.selectionEnds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EditorScrollingTest {

    private val paragraphs: Array<Block> = (1L..300L).map { paragraph(it, "Paragraph $it") }.toTypedArray()
    private val long = valueOf(*paragraphs)

    @Test
    fun GIVEN_a_document_far_taller_than_the_editor_WHEN_it_shows_THEN_it_builds_only_what_is_near_the_screen_and_scrolls_to_the_rest() = runComposeUiTest {
        editorShowing(long)

        onNodeWithText("Paragraph 1").assertIsDisplayed()
        onNodeWithText("Paragraph 300").assertDoesNotExist()

        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Paragraph 300"))

        onNodeWithText("Paragraph 300").assertIsDisplayed()
    }

    @Test
    fun GIVEN_content_padding_WHEN_the_editor_shows_THEN_the_first_block_starts_inside_it() = runComposeUiTest {
        editorShowing(long, padding = PaddingValues(start = 24.dp, top = 40.dp))

        val editor = onNodeWithTag(EDITOR).getBoundsInRoot()
        val first = onNodeWithText("Paragraph 1").getBoundsInRoot()
        assertEquals((editor.left + 24.dp).value, first.left.value, 0.5f)
        assertEquals((editor.top + 40.dp).value, first.top.value, 0.5f)
    }

    @Test
    fun GIVEN_the_editor_was_scrolled_far_down_WHEN_it_comes_back_after_leaving_the_screen_THEN_it_keeps_its_scroll_position() = runComposeUiTest {
        val state = SkrivaEditorState(long)
        var shown by mutableStateOf(true)
        setContent {
            val holder = rememberSaveableStateHolder()
            if (shown) {
                holder.SaveableStateProvider("editor") {
                    SkrivaEditor(state, TestEditorColors, Modifier.fillMaxSize().testTag(EDITOR))
                }
            }
        }
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Paragraph 250"))
        shown = false
        waitForIdle()

        shown = true

        onNodeWithText("Paragraph 250").assertIsDisplayed()
    }

    @Test
    fun GIVEN_the_caret_is_in_a_paragraph_far_below_WHEN_the_editor_is_focused_THEN_it_scrolls_there() = runComposeUiTest {
        editorShowing(valueOf(*paragraphs, focus = 300))

        onNodeWithTag(EDITOR).requestFocus()

        waitUntil(timeoutMillis = 3_000) { onNodeWithText("Paragraph 300").isDisplayed() }
    }

    @Test
    fun GIVEN_a_word_is_selected_WHEN_the_editor_scrolls_THEN_the_handles_move_with_the_text() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorShowing(long, scroll = scroll, android = true)
        onNodeWithTag(EDITOR).requestFocus()
        runOnIdle { state.edit { it.selectRange(Position(BlockId(5), 0), Position(BlockId(5), 9)) } }
        val textBefore = onNodeWithText("Paragraph 5").boundsOnScreen()
        val handleBefore = onNodeWithTag(SelectionEndHandleTag).boundsOnScreen()
        val dp = with(density) { 1.dp.toPx() }

        runOnIdle { scroll.dispatchRawDelta(60 * dp) }

        val moved = onNodeWithText("Paragraph 5").boundsOnScreen().top - textBefore.top
        assertEquals(-60 * dp, moved, dp)
        assertEquals(moved, onNodeWithTag(SelectionEndHandleTag).boundsOnScreen().top - handleBefore.top, dp)
    }

    @Test
    fun GIVEN_a_long_pressed_word_WHEN_the_finger_drags_down_THEN_the_selection_grows_and_the_editor_does_not_scroll() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorShowing(long, scroll = scroll, android = true)
        val three = onNodeWithText("Paragraph 3").getBoundsInRoot()
        val six = onNodeWithText("Paragraph 6").getBoundsInRoot()

        onNodeWithText("Paragraph 3").performTouchInput {
            down(Offset(10f, centerY))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(0f, (six.top - three.top).toPx() / 10)) }
            up()
        }

        runOnIdle {
            assertEquals(0 to 0, scroll.firstVisibleItemIndex to scroll.firstVisibleItemScrollOffset)
            assertNotNull(state.value.anchor)
            assertEquals(BlockId(6), state.value.focus)
        }
    }

    @Test
    fun GIVEN_a_long_document_WHEN_the_mouse_drags_down_THEN_the_selection_grows_and_the_editor_does_not_scroll() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorShowing(long, scroll = scroll)
        val three = onNodeWithText("Paragraph 3").getBoundsInRoot()
        val six = onNodeWithText("Paragraph 6").getBoundsInRoot()

        onNodeWithText("Paragraph 3").performMouseInput {
            moveTo(Offset(10f, centerY))
            press()
            repeat(10) { moveBy(Offset(0f, (six.top - three.top).toPx() / 10)) }
            release()
        }

        runOnIdle {
            assertEquals(0 to 0, scroll.firstVisibleItemIndex to scroll.firstVisibleItemScrollOffset)
            assertEquals(BlockId(6), state.value.focus)
        }
    }

    @Test
    fun GIVEN_the_last_paragraph_is_far_below_WHEN_the_gap_below_a_paragraph_is_tapped_THEN_the_caret_goes_into_that_paragraph() = runComposeUiTest {
        val state = editorShowing(valueOf(*(1L..300L).map { paragraph(it, threeLines(it)) }.toTypedArray()))
        val two = onNodeWithText(threeLines(2)).getBoundsInRoot()
        val three = onNodeWithText(threeLines(3)).getBoundsInRoot()

        onRoot().performTouchInput { click(Offset(two.left.toPx() + 2f, ((two.bottom * 2 + three.top) / 3).toPx())) }

        runOnIdle { assertEquals(BlockId(2), state.value.focus) }
    }

    @Test
    fun GIVEN_a_document_ending_in_a_custom_block_far_below_WHEN_the_bottom_of_the_editor_is_tapped_THEN_no_line_is_added() = runComposeUiTest {
        val endsInVideo = valueOf(*paragraphs, CustomBlock(BlockId(301), "video"))
        val state = editorShowing(endsInVideo)

        onNodeWithTag(EDITOR).performTouchInput { click(Offset(centerX, bottom - 4f)) }

        runOnIdle { assertEquals(endsInVideo.document, state.value.document) }
    }

    @Test
    fun GIVEN_the_caret_is_near_the_top_WHEN_the_app_scrolls_the_editor_far_down_THEN_it_stays_there() = runComposeUiTest {
        val scroll = LazyListState()
        editorShowing(valueOf(*paragraphs, focus = 3), scroll = scroll)
        onNodeWithTag(EDITOR).requestFocus()
        waitForIdle()

        runOnIdle { scroll.requestScrollToItem(150) }

        runOnIdle { assertEquals(150, scroll.firstVisibleItemIndex) }
    }

    @Test
    fun GIVEN_a_word_is_selected_in_a_tall_paragraph_WHEN_the_editor_scrolls_a_few_pixels_THEN_the_handles_move_with_the_text() = runComposeUiTest {
        val scroll = LazyListState()
        val tall = valueOf(*(1L..40L).map { paragraph(it, eightLines(it)) }.toTypedArray())
        val state = editorShowing(tall, scroll = scroll, padding = PaddingValues(top = 40.dp), android = true)
        onNodeWithTag(EDITOR).requestFocus()
        runOnIdle { state.edit { it.selectRange(Position(BlockId(2), 0), Position(BlockId(2), 9)) } }
        val step = with(density) { 4.dp.toPx() }
        scrollEditor(scroll, step)
        val textBefore = onNodeWithText(eightLines(2)).boundsOnScreen()
        val handleBefore = onNodeWithTag(SelectionEndHandleTag).boundsOnScreen()

        scrollEditor(scroll, step)

        val moved = onNodeWithText(eightLines(2)).boundsOnScreen().top - textBefore.top
        assertEquals(-step, moved, step / 8)
        assertEquals(moved, onNodeWithTag(SelectionEndHandleTag).boundsOnScreen().top - handleBefore.top, step / 8)
    }

    @Test
    fun GIVEN_only_dividers_are_on_screen_WHEN_one_is_tapped_THEN_the_caret_and_the_scroll_stay_put() = runComposeUiTest {
        val scroll = LazyListState()
        val dividers = (2L..201L).map { divider(it) }.toTypedArray()
        val state = editorShowing(valueOf(paragraph(1, "Top"), *dividers, paragraph(202, "Bottom")), scroll = scroll)
        runOnIdle { scroll.requestScrollToItem(100) }
        onNodeWithText("Top").assertDoesNotExist()
        onNodeWithText("Bottom").assertDoesNotExist()

        onNodeWithTag(EDITOR).performTouchInput { click(center) }

        runOnIdle {
            assertEquals(BlockId(1), state.value.focus)
            assertEquals(100, scroll.firstVisibleItemIndex)
        }
    }

    @Test
    fun GIVEN_the_start_handle_is_dragged_past_the_end_WHEN_the_fixed_end_scrolls_out_of_view_THEN_the_drag_carries_on_and_the_loupe_closes_on_release() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorShowing(long, scroll = scroll, android = true)
        onNodeWithTag(EDITOR).requestFocus()
        runOnIdle { state.edit { it.selectRange(Position(BlockId(3), 0), Position(BlockId(4), 9)) } }
        val pitch = (onNodeWithText("Paragraph 6").getBoundsInRoot().top - onNodeWithText("Paragraph 3").getBoundsInRoot().top) / 3
        val step = with(density) { pitch.toPx() }
        var finger = onNodeWithTag(SelectionStartHandleTag).boundsOnScreen().center
        onNodeWithTag(SelectionStartHandleTag).performTouchInput { down(center) }
        repeat(3) {
            finger += Offset(0f, step)
            moveHandleTo(SelectionStartHandleTag, finger)
        }
        runOnIdle { assertEquals(BlockId(6), state.value.focus) }

        scrollEditor(scroll, step * 6)
        runOnIdle { assertTrue(scroll.firstVisibleItemIndex > 3) }
        repeat(3) {
            finger += Offset(0f, step)
            moveHandleTo(SelectionStartHandleTag, finger)
        }
        onNodeWithTag(SelectionStartHandleTag).performTouchInput { up() }

        runOnIdle {
            assertEquals(Position(BlockId(4), 9), state.value.anchor)
            assertTrue(state.value.focus.value >= 12, "the selection stopped at ${state.value.focus}")
            assertFalse(state.magnifierCenter.isSpecified)
        }
    }

    @Test
    fun GIVEN_bottom_content_padding_WHEN_the_caret_goes_into_a_paragraph_drawn_behind_it_THEN_the_editor_scrolls_it_above_the_padding() = runComposeUiTest {
        val padding = 300.dp
        val state = editorShowing(long, padding = PaddingValues(bottom = padding))
        val visibleBottom = onNodeWithTag(EDITOR).getBoundsInRoot().bottom - padding
        val behind = (1L..60L).first { onNodeWithText("Paragraph $it").getBoundsInRoot().top > visibleBottom }
        runOnIdle { state.edit { it.focusAt(BlockId(behind), 0) } }

        onNodeWithTag(EDITOR).requestFocus()

        waitForIdle()
        val bottom = onNodeWithText("Paragraph $behind").getBoundsInRoot().bottom
        assertTrue(bottom <= visibleBottom, "Paragraph $behind ends at $bottom, below $visibleBottom")
    }

    @Test
    fun GIVEN_top_content_padding_WHEN_the_caret_goes_into_a_paragraph_drawn_behind_it_THEN_the_editor_scrolls_it_below_the_padding() = runComposeUiTest {
        val padding = 300.dp
        val scroll = LazyListState()
        val state = editorShowing(long, scroll = scroll, padding = PaddingValues(top = padding))
        runOnIdle { scroll.requestScrollToItem(100) }
        val visibleTop = onNodeWithTag(EDITOR).getBoundsInRoot().top + padding
        val behind = (101L downTo 1L).first { onNodeWithText("Paragraph $it").getBoundsInRoot().bottom < visibleTop }
        runOnIdle { state.edit { it.focusAt(BlockId(behind), 0) } }

        onNodeWithTag(EDITOR).requestFocus()

        waitForIdle()
        val top = onNodeWithText("Paragraph $behind").getBoundsInRoot().top
        assertTrue(top >= visibleTop, "Paragraph $behind starts at $top, above $visibleTop")
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_end_handle_jiggles_just_past_the_bottom_of_the_editor_THEN_the_selection_end_stays_near_the_edge() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorBetweenBars(scroll)
        runOnIdle { state.edit { it.selectRange(Position(BlockId(3), 0), Position(BlockId(3), 9)) } }
        val lastShown = runOnIdle { scroll.layoutInfo.visibleItemsInfo.last().index + 1 }
        val editor = onNodeWithTag(EDITOR).getBoundsInRoot()
        mainClock.autoAdvance = false

        val held = pullHandle(SelectionEndHandleTag, to = editor.bottom + 20.dp, release = false)
        repeat(20) {
            moveHandleTo(SelectionEndHandleTag, held + Offset(0f, if (it % 2 == 0) 2f else 0f))
            mainClock.advanceTimeByFrame()
        }

        onNodeWithTag(SelectionEndHandleTag).performTouchInput { up() }
        runOnIdle { assertTrue(state.value.focus.value <= lastShown + 10, "the selection ran on to ${state.value.focus}, with paragraph $lastShown last on screen") }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_its_end_handle_is_held_past_the_bottom_of_the_editor_THEN_the_editor_scrolls_and_the_selection_follows() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorBetweenBars(scroll)
        runOnIdle { state.edit { it.selectRange(Position(BlockId(3), 0), Position(BlockId(3), 9)) } }
        val editor = onNodeWithTag(EDITOR).getBoundsInRoot()
        mainClock.autoAdvance = false
        pullHandle(SelectionEndHandleTag, to = editor.bottom + 20.dp, release = false)
        val before = runOnIdle { scroll.firstVisibleItemIndex to state.value.focus.value }

        mainClock.advanceTimeBy(1_000)

        val after = runOnIdle { scroll.firstVisibleItemIndex to state.value.focus.value }
        onNodeWithTag(SelectionEndHandleTag).performTouchInput { up() }
        assertTrue(after.first > before.first, "the editor stayed at item ${after.first}")
        assertTrue(after.second > before.second, "the selection stayed at paragraph ${after.second}")
    }

    @Test
    fun GIVEN_a_selected_word_in_a_scrolled_editor_WHEN_its_start_handle_is_held_past_the_top_THEN_the_editor_scrolls_back_and_the_selection_follows() = runComposeUiTest {
        val scroll = LazyListState()
        val state = editorBetweenBars(scroll)
        runOnIdle { scroll.requestScrollToItem(50) }
        runOnIdle { state.edit { it.selectRange(Position(BlockId(53), 0), Position(BlockId(53), 9)) } }
        val editor = onNodeWithTag(EDITOR).getBoundsInRoot()
        mainClock.autoAdvance = false
        pullHandle(SelectionStartHandleTag, to = editor.top - 20.dp, release = false)
        val before = runOnIdle { scroll.firstVisibleItemIndex to state.value.selectionEnds().first.block.value }

        mainClock.advanceTimeBy(1_000)

        val after = runOnIdle { scroll.firstVisibleItemIndex to state.value.selectionEnds().first.block.value }
        onNodeWithTag(SelectionStartHandleTag).performTouchInput { up() }
        assertTrue(after.first < before.first, "the editor stayed at item ${after.first}")
        assertTrue(after.second < before.second, "the selection stayed at paragraph ${after.second}")
    }

    private fun ComposeUiTest.editorBetweenBars(scroll: LazyListState): SkrivaEditorState {
        val state = SkrivaEditorState(long)
        setContent {
            AndroidLook {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.fillMaxWidth().height(56.dp))
                    SkrivaEditor(
                        state,
                        TestEditorColors,
                        Modifier.weight(1f).fillMaxWidth().testTag(EDITOR),
                        scrollState = scroll,
                        contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp),
                    )
                    Spacer(Modifier.fillMaxWidth().height(60.dp))
                }
            }
        }
        onNodeWithTag(EDITOR).requestFocus()
        return state
    }

    private fun ComposeUiTest.pullHandle(tag: String, to: Dp, release: Boolean): Offset {
        val editor = onNodeWithTag(EDITOR)
        val target = editor.boundsOnScreen().top + with(density) { (to - editor.getBoundsInRoot().top).toPx() }
        val from = onNodeWithTag(tag).boundsOnScreen().center
        onNodeWithTag(tag).performTouchInput { down(center) }
        var finger = from
        repeat(10) {
            finger = Offset(from.x, from.y + (target - from.y) * (it + 1) / 10)
            moveHandleTo(tag, finger)
        }
        if (release) onNodeWithTag(tag).performTouchInput { up() }
        waitForIdle()
        return finger
    }

    private fun ComposeUiTest.moveHandleTo(tag: String, onScreen: Offset) {
        val handle = onNodeWithTag(tag).boundsOnScreen()
        onNodeWithTag(tag).performTouchInput { moveTo(onScreen - handle.topLeft) }
    }

    private fun ComposeUiTest.scrollEditor(scroll: LazyListState, by: Float) {
        runOnIdle { scroll.dispatchRawDelta(by) }
        mainClock.advanceTimeByFrame()
        waitForIdle()
    }

    private fun eightLines(n: Long) = "Paragraph $n" + (2..8).joinToString("") { "\nline $it" }

    private fun threeLines(n: Long) = "Paragraph $n\nwith a second line\nand a third"

    private fun ComposeUiTest.editorShowing(
        value: EditorValue,
        scroll: LazyListState? = null,
        padding: PaddingValues = PaddingValues(),
        android: Boolean = false,
    ): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        setContent {
            val editor = @androidx.compose.runtime.Composable {
                SkrivaEditor(
                    state,
                    TestEditorColors,
                    Modifier.fillMaxSize().testTag(EDITOR),
                    scrollState = scroll ?: rememberLazyListState(),
                    contentPadding = padding,
                )
            }
            if (android) AndroidLook(editor) else editor()
        }
        return state
    }
}
