package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.core.backgroundColor
import dev.skriva.core.color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class ColourMenuTest {

    private val selectedHello = valueOf(paragraph(1, "Hello world")).copy(selection = TextRegion(0, 5))

    @Test
    fun GIVEN_a_selected_word_WHEN_the_text_colour_menu_picks_red_THEN_the_word_is_red_and_the_menu_closes() = runComposeUiTest {
        val state = toolbarShowing(selectedHello)

        onNodeWithContentDescription("Text colour").performScrollTo().performClick()
        onNodeWithContentDescription("#e60000").performClick()

        runOnIdle { assertEquals("#e60000", state.value.color) }
        onNodeWithContentDescription("#e60000").assertDoesNotExist()
    }

    @Test
    fun GIVEN_red_text_WHEN_clear_colour_is_chosen_THEN_the_colour_is_removed() = runComposeUiTest {
        val red = Paragraph(BlockId(1), InlineContent("Hello", listOf(MarkRange(0, 5, Mark.TextStyle(color = "#e60000")))))
        val state = toolbarShowing(valueOf(red).copy(selection = TextRegion(0, 5)))

        onNodeWithContentDescription("Text colour").performScrollTo().performClick()
        onNodeWithText("Clear colour").performClick()

        runOnIdle { assertNull(state.value.color) }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_the_highlight_menu_picks_yellow_THEN_it_is_highlighted() = runComposeUiTest {
        val state = toolbarShowing(selectedHello)

        onNodeWithContentDescription("Highlight").performScrollTo().performClick()
        onNodeWithContentDescription("#ffff00").performClick()

        runOnIdle { assertEquals("#ffff00", state.value.backgroundColor) }
    }

    @Test
    fun GIVEN_a_palette_of_two_colours_WHEN_the_menu_opens_THEN_it_offers_just_those() = runComposeUiTest {
        toolbarShowing(selectedHello, SkrivaConfig(palette = listOf("#111111", "#222222"), labels = TestLabels))

        onNodeWithContentDescription("Text colour").performScrollTo().performClick()

        onNodeWithContentDescription("#111111").assertExists()
        onNodeWithContentDescription("#222222").assertExists()
        onNodeWithContentDescription("#e60000").assertDoesNotExist()
    }

    @Test
    fun GIVEN_coloured_and_highlighted_text_WHEN_the_highlight_menu_clears_THEN_only_the_highlight_goes() = runComposeUiTest {
        val marked = Mark.TextStyle(color = "#e60000", backgroundColor = "#ffff00")
        val state = toolbarShowing(valueOf(Paragraph(BlockId(1), InlineContent("Hello", listOf(MarkRange(0, 5, marked))))).copy(selection = TextRegion(0, 5)))

        onNodeWithContentDescription("Highlight").performScrollTo().performClick()
        onNodeWithText("Clear colour").performClick()

        runOnIdle {
            assertNull(state.value.backgroundColor)
            assertEquals("#e60000", state.value.color)
        }
    }

    private fun ComposeUiTest.toolbarShowing(value: EditorValue, config: SkrivaConfig = TestConfig): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, config = config)
                SkrivaEditor(state, TestEditorColors, config = config)
            }
        }
        return state
    }
}
