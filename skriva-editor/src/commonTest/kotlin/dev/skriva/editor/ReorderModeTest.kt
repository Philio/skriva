package dev.skriva.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ReorderModeTest {

    private val threeParagraphs = valueOf(paragraph(1, "One"), paragraph(2, "Two"), paragraph(3, "Three"))

    @Test
    fun GIVEN_reorder_mode_is_off_WHEN_the_editor_shows_THEN_there_are_no_grips() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = false)

        onAllNodesWithContentDescription("Drag to move").assertCountEquals(0)
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_the_editor_shows_THEN_each_paragraph_and_list_item_has_a_grip() = runComposeUiTest {
        val list: Block = bullets(10, item(11, paragraph(12, "A")), item(13, paragraph(14, "B")))
        editorShowing(valueOf(paragraph(1, "One"), list, paragraph(2, "Two")), reorder = true)

        onAllNodesWithContentDescription("Drag to move").assertCountEquals(4)
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_the_first_paragraph_is_dragged_below_the_last_THEN_it_moves_to_the_end() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)

        dragGrip(0, below = "Three")

        runOnIdle { assertEquals(listOf("Two", "Three", "One"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_block_moved_by_dragging_WHEN_it_is_undone_THEN_the_order_is_restored() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        dragGrip(0, below = "Three")

        runOnIdle { state.undo() }

        runOnIdle { assertEquals(listOf("One", "Two", "Three"), state.value.texts) }
    }

    @Test
    fun GIVEN_reorder_mode_is_on_WHEN_a_paragraph_is_tapped_THEN_the_caret_does_not_move() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)

        onNodeWithText("Three").performTouchInput { click(center) }

        runOnIdle { assertEquals(BlockId(1), state.value.focus) }
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_it_hovers_over_its_own_place_THEN_no_drop_point_shows() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        val own = onNodeWithText("Two").getBoundsInRoot()

        val targets = targetsWhileDragging(state, grip = 1, (-2..2).map { own.height * it / 6f })

        assertEquals(listOf<DropSlot?>(null), targets.distinct())
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_it_crosses_the_gap_between_two_others_THEN_the_drop_point_stays_put() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        val lifted = onNodeWithText("One").getBoundsInRoot()
        val above = onNodeWithText("Two").getBoundsInRoot()
        val below = onNodeWithText("Three").getBoundsInRoot()

        val targets = targetsWhileDragging(state, grip = 0, (0..6).map { above.bottom - lifted.bottom - 2.dp + (below.top - above.bottom + 4.dp) * it / 6f })

        assertEquals(listOf(2), targets.distinct().map { it?.index })
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_it_covers_more_than_half_of_the_next_THEN_the_next_slides_into_its_place() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = true)
        val one = onNodeWithText("One").getBoundsInRoot()
        val two = onNodeWithText("Two").getBoundsInRoot()

        lift(grip = 0, by = (two.top - one.top) * 0.75f)

        assertAbout(one.top, onNodeWithText("Two").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_it_covers_less_than_half_of_the_next_THEN_the_next_stays_put() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = true)
        val one = onNodeWithText("One").getBoundsInRoot()
        val two = onNodeWithText("Two").getBoundsInRoot()

        lift(grip = 0, by = (two.top - one.top) * 0.4f)

        assertAbout(two.top, onNodeWithText("Two").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_the_next_slides_up_THEN_a_gap_its_size_stays_open_above_the_rest() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = true)
        val one = onNodeWithText("One").getBoundsInRoot()
        val two = onNodeWithText("Two").getBoundsInRoot()
        val three = onNodeWithText("Three").getBoundsInRoot()

        lift(grip = 0, by = (two.top - one.top) * 0.75f)

        assertAbout(three.top, onNodeWithText("Three").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_WHEN_it_covers_more_than_half_of_the_one_above_THEN_that_one_slides_down() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = true)
        val two = onNodeWithText("Two").getBoundsInRoot()
        val three = onNodeWithText("Three").getBoundsInRoot()

        lift(grip = 2, by = (two.top - three.top) * 0.75f)

        assertAbout(three.top, onNodeWithText("Two").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_paragraph_is_lifted_over_a_gap_WHEN_it_is_let_go_THEN_it_glides_into_the_gap() = runComposeUiTest {
        editorShowing(threeParagraphs, reorder = true)
        val one = onNodeWithText("One").getBoundsInRoot()
        val two = onNodeWithText("Two").getBoundsInRoot()
        lift(grip = 0, by = (two.top - one.top) * 0.75f)
        val released = onNodeWithText("One").getBoundsInRoot().top

        mainClock.autoAdvance = false
        onAllNodesWithContentDescription("Drag to move")[0].performTouchInput { up() }
        mainClock.advanceTimeBy(48)

        val gliding = onNodeWithText("One").getBoundsInRoot().top
        mainClock.autoAdvance = true
        waitForIdle()
        assertTrue(gliding > released + 0.5.dp && gliding < two.top - 0.5.dp, "$gliding should be between $released and ${two.top}")
    }

    @Test
    fun GIVEN_a_list_item_with_sub_items_is_lifted_WHEN_it_covers_more_than_half_of_the_next_THEN_the_next_takes_its_place() = runComposeUiTest {
        editorShowing(nestedList, reorder = true)
        val a = onNodeWithText("A").getBoundsInRoot()
        val subItem = onNodeWithText("A1").getBoundsInRoot()
        val b = onNodeWithText("B").getBoundsInRoot()

        lift(grip = 0, by = b.bottom - subItem.bottom)

        assertAbout(a.top, onNodeWithText("B").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_checklist_after_a_paragraph_WHEN_its_last_item_is_dragged_straight_up_to_just_under_the_paragraph_THEN_it_becomes_the_first_item() = runComposeUiTest {
        val state = editorShowing(
            value = valueOf(
                paragraph(1, "Fika"),
                tasks(10, task(11, paragraph(12, "Vasa")), task(13, paragraph(14, "Gamla")), task(15, paragraph(16, "Cafe"))),
            ),
            reorder = true,
        )
        val fika = onNodeWithText("Fika").getBoundsInRoot()
        val cafe = onNodeWithText("Cafe").getBoundsInRoot()

        lift(grip = 3, by = fika.bottom + 1.dp - cafe.top)
        onAllNodesWithContentDescription("Drag to move")[3].performTouchInput { up() }

        runOnIdle {
            val blocks = state.value.document.blocks
            assertEquals(2, blocks.size, "$blocks")
            assertEquals(listOf("Fika", "Cafe", "Vasa", "Gamla"), state.value.texts)
        }
    }

    @Test
    fun GIVEN_two_checklists_under_headings_WHEN_an_item_is_dragged_straight_down_to_just_under_the_second_heading_THEN_it_becomes_the_first_item_of_that_list() = runComposeUiTest {
        val state = editorShowing(
            value = valueOf(
                Heading(BlockId(1), level = 2, content = InlineContent("Morning")),
                tasks(10, task(11, paragraph(12, "Walk")), task(13, paragraph(14, "Call"))),
                Heading(BlockId(2), level = 2, content = InlineContent("Afternoon")),
                tasks(20, task(21, paragraph(22, "Emails")), task(23, paragraph(24, "Train"))),
            ),
            reorder = true,
        )
        val call = onNodeWithText("Call").getBoundsInRoot()
        val afternoon = onNodeWithText("Afternoon").getBoundsInRoot()

        lift(grip = 2, by = afternoon.bottom + 1.dp - call.bottom)
        onAllNodesWithContentDescription("Drag to move")[2].performTouchInput { up() }

        runOnIdle {
            val blocks = state.value.document.blocks
            assertEquals(4, blocks.size, "$blocks")
            assertEquals(listOf("Morning", "Walk", "Afternoon", "Call", "Emails", "Train"), state.value.texts)
        }
    }

    @Test
    fun GIVEN_a_list_item_is_lifted_WHEN_it_is_pulled_right_under_a_sub_item_THEN_it_lines_up_with_the_sub_items() = runComposeUiTest {
        editorShowing(nestedList, reorder = true)
        val subItem = onNodeWithText("A1").getBoundsInRoot()

        lift(grip = 2, by = (-4).dp, sideways = 40.dp)

        assertAbout(subItem.left, onNodeWithText("B").getBoundsInRoot().left)
    }

    @Test
    fun GIVEN_a_paragraph_runs_over_several_lines_WHEN_reorder_mode_is_on_THEN_its_handle_is_centred_beside_it() = runComposeUiTest {
        editorShowing(valueOf(paragraph(1, List(40) { "word" }.joinToString(" "))), reorder = true)

        val text = onNodeWithText("word", substring = true).getBoundsInRoot()
        val grip = onAllNodesWithContentDescription("Drag to move")[0].getBoundsInRoot()
        assertAbout((text.top + text.bottom) / 2f, (grip.top + grip.bottom) / 2f)
    }

    @Test
    fun GIVEN_a_heading_WHEN_reorder_mode_is_on_THEN_its_handle_is_centred_on_the_heading_text() = runComposeUiTest {
        editorShowing(valueOf(Heading(BlockId(1), 1, InlineContent("Title"))), reorder = true)

        val text = onNodeWithText("Title").getBoundsInRoot()
        val grip = onAllNodesWithContentDescription("Drag to move")[0].getBoundsInRoot()
        assertAbout((text.top + text.bottom) / 2f, (grip.top + grip.bottom) / 2f)
    }

    @Test
    fun GIVEN_a_list_item_with_sub_items_WHEN_reorder_mode_is_on_THEN_its_handle_lines_up_with_its_bullet() = runComposeUiTest {
        editorShowing(nestedList, reorder = true)

        val text = onNodeWithText("A").getBoundsInRoot()
        val grip = onAllNodesWithContentDescription("Drag to move")[0].fetchSemanticsNode()
        val gripCentre = with(density) { (grip.positionInRoot.y + grip.size.height / 2f).toDp() }
        assertAbout((text.top + text.bottom) / 2f, gripCentre)
    }

    @Test
    fun GIVEN_a_quote_WHEN_reorder_mode_is_switched_on_THEN_the_text_after_it_stays_put() = runComposeUiTest {
        val state = editorShowing(valueOf(Blockquote(BlockId(1), listOf(paragraph(2, "Quoted"))), paragraph(3, "After")), reorder = false)
        val before = onNodeWithText("After").getBoundsInRoot().top

        runOnIdle { state.reorderMode = true }

        assertAbout(before, onNodeWithText("After").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_list_inside_a_quote_WHEN_reorder_mode_is_switched_on_THEN_the_text_after_it_stays_put() = runComposeUiTest {
        val quote = Blockquote(BlockId(1), listOf(bullets(2, item(3, paragraph(4, "A")), item(5, paragraph(6, "B")))))
        val state = editorShowing(valueOf(quote, paragraph(7, "After")), reorder = false)
        val before = onNodeWithText("After").getBoundsInRoot().top

        runOnIdle { state.reorderMode = true }

        assertAbout(before, onNodeWithText("After").getBoundsInRoot().top)
    }

    @Test
    fun GIVEN_a_list_WHEN_reorder_mode_is_switched_on_THEN_its_items_stay_put() = runComposeUiTest {
        val state = editorShowing(nestedList, reorder = false)
        val before = listOf("A", "A1", "B").map { onNodeWithText(it).getBoundsInRoot().top }

        runOnIdle { state.reorderMode = true }

        val after = listOf("A", "A1", "B").map { onNodeWithText(it).getBoundsInRoot().top }
        before.zip(after).forEach { (expected, actual) -> assertAbout(expected, actual) }
    }

    @Test
    fun GIVEN_the_editor_is_scrolled_part_way_down_WHEN_reorder_mode_is_switched_on_THEN_the_paragraph_at_the_top_stays_put() = runComposeUiTest {
        val state = scrolledEditor(reorder = false)
        val before = topOf("Paragraph 6")

        runOnIdle { state.reorderMode = true }

        assertAbout(before, topOf("Paragraph 6"))
    }

    @Test
    fun GIVEN_the_editor_is_scrolled_part_way_down_WHEN_reorder_mode_is_switched_off_THEN_the_paragraph_at_the_top_stays_put() = runComposeUiTest {
        val state = scrolledEditor(reorder = true)
        val before = topOf("Paragraph 6")

        runOnIdle { state.reorderMode = false }

        assertAbout(before, topOf("Paragraph 6"))
    }

    @Test
    fun GIVEN_the_editor_is_scrolled_down_WHEN_the_top_paragraph_is_dragged_below_the_next_two_THEN_the_next_one_takes_its_place() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(*Array(20) { paragraph(it + 1L, "Paragraph ${it + 1}") }))
        state.reorderMode = true
        val scroll = LazyListState()
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.height(200.dp), config = TestConfig, scrollState = scroll) }
        runOnIdle { scroll.requestScrollToItem(5) }
        val top = topOf("Paragraph 6")

        dragGrip(0, below = "Paragraph 8")

        runOnIdle { assertEquals(listOf(7L, 8L, 6L), state.value.document.blocks.drop(5).take(3).map { it.id.value }) }
        assertAbout(top, topOf("Paragraph 7"))
    }

    @Test
    fun GIVEN_a_dropped_paragraph_is_still_settling_WHEN_reorder_mode_is_switched_off_THEN_it_still_moves() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        mainClock.autoAdvance = false
        dragGrip(0, below = "Three")

        runOnUiThread { state.reorderMode = false }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        mainClock.autoAdvance = true

        runOnIdle { assertEquals(listOf("Two", "Three", "One"), state.value.texts) }
    }

    @Test
    fun GIVEN_a_paragraph_is_being_dragged_WHEN_reorder_mode_is_switched_off_and_on_again_THEN_paragraphs_can_be_dragged() = runComposeUiTest {
        val state = editorShowing(threeParagraphs, reorder = true)
        lift(grip = 0, by = 12.dp)
        runOnIdle { state.reorderMode = false }
        onNodeWithTag(EDITOR).performTouchInput { up() }
        runOnIdle { state.reorderMode = true }

        dragGrip(0, below = "Three")

        runOnIdle { assertEquals(listOf("Two", "Three", "One"), state.value.texts) }
    }

    private fun ComposeUiTest.scrolledEditor(reorder: Boolean): SkrivaEditorState {
        val words = listOf("alpha", "be", "gamma", "delta", "epsilon", "zeta", "eta")
        val text = { n: Int -> "Paragraph $n " + List(20 + n * 7) { words[(it * n) % words.size] }.joinToString(" ") }
        val state = SkrivaEditorState(valueOf(*Array(12) { paragraph(it + 1L, text(it + 1)) }))
        state.reorderMode = reorder
        val scroll = LazyListState()
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.height(400.dp), config = TestConfig, scrollState = scroll) }
        runOnIdle { scroll.requestScrollToItem(5, with(density) { 10.dp.roundToPx() }) }
        return state
    }

    private fun ComposeUiTest.topOf(text: String): Dp =
        with(density) { onNodeWithText(text, substring = true).fetchSemanticsNode().positionInRoot.y.toDp() }

    private val nestedList = valueOf(
        bullets(
            10,
            item(11, paragraph(12, "A"), bullets(13, item(14, paragraph(15, "A1")))),
            item(16, paragraph(17, "B")),
        ),
    )

    @Test
    fun GIVEN_a_heading_between_paragraphs_WHEN_it_is_lifted_past_the_next_THEN_that_paragraph_slides_up_to_where_it_lands() = runComposeUiTest {
        editorShowing(valueOf(paragraph(1, "One"), Heading(BlockId(2), level = 2, content = InlineContent("Two")), paragraph(3, "Three")), reorder = true)
        val one = onNodeWithText("One").getBoundsInRoot()
        val two = onNodeWithText("Two").getBoundsInRoot()
        val three = onNodeWithText("Three").getBoundsInRoot()

        lift(grip = 1, by = three.bottom - two.bottom)

        assertAbout(one.bottom + SkrivaSpacing().blocks, onNodeWithText("Three").getBoundsInRoot().top)
    }

    private fun assertAbout(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.5f)

    private fun ComposeUiTest.lift(grip: Int, by: Dp, sideways: Dp = 0.dp) {
        onAllNodesWithContentDescription("Drag to move")[grip].performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(sideways.toPx() / 8f, by.toPx() / 8f)) }
        }
    }

    private fun ComposeUiTest.targetsWhileDragging(state: SkrivaEditorState, grip: Int, offsets: List<Dp>): List<DropSlot?> {
        val node = onAllNodesWithContentDescription("Drag to move")[grip]
        var moved = 0.dp
        node.performTouchInput {
            down(center)
            moveBy(Offset(0f, 16.dp.toPx()))
            moveBy(Offset(0f, (-16).dp.toPx()))
        }
        val targets = offsets.map { offset ->
            node.performTouchInput { moveBy(Offset(0f, (offset - moved).toPx())) }
            moved = offset
            runOnIdle { state.reorder.target }
        }
        node.performTouchInput { up() }
        waitForIdle()
        return targets
    }

    private fun ComposeUiTest.editorShowing(value: EditorValue, reorder: Boolean): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        state.reorderMode = reorder
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR), config = TestConfig) }
        return state
    }

    private fun ComposeUiTest.dragGrip(index: Int, below: String) {
        val grip = onAllNodesWithContentDescription("Drag to move")[index]
        val start = grip.getBoundsInRoot()
        val target = onNodeWithText(below).getBoundsInRoot()
        val distance = target.bottom - (start.top + start.bottom) / 2f + 8.dp
        grip.performTouchInput {
            val step = distance.toPx() / 8f
            down(center)
            repeat(8) { moveBy(Offset(0f, step)) }
            up()
        }
    }
}
