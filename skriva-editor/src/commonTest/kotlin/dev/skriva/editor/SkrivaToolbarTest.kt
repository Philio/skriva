package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.ListKind
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.TextAlign
import dev.skriva.core.TextRegion
import dev.skriva.core.TextType
import dev.skriva.core.activeMarks
import dev.skriva.core.align
import dev.skriva.core.font
import dev.skriva.core.listKind
import dev.skriva.core.textType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SkrivaToolbarTest {

    private val selectedHello = valueOf(paragraph(1, "Hello world")).copy(selection = TextRegion(0, 5))

    @Test
    fun GIVEN_a_caret_in_a_paragraph_WHEN_bold_is_tapped_THEN_bold_is_stored_and_the_button_is_on() = runComposeUiTest {
        val state = toolbarShowing()
        onNodeWithContentDescription("Bold").assertIsOff()

        onNodeWithContentDescription("Bold").performClick()

        runOnIdle { assertTrue(Mark.Bold in state.value.activeMarks) }
        onNodeWithContentDescription("Bold").assertIsOn()
    }

    @Test
    fun GIVEN_the_toolbar_WHEN_it_shows_THEN_its_controls_run_in_order_with_no_overflow_menu() = runComposeUiTest {
        toolbarShowing()

        val controls = onAllNodes(hasAnyAncestor(hasTestTag(TOOLBAR)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ContentDescription].joinToString() }
        assertEquals(
            listOf(
                "Text style", "Font", "Bold", "Italic", "Underline", "Strikethrough", "Inline code", "Text colour", "Highlight", "Alignment",
                "Bulleted list", "Numbered list", "Checklist", "Decrease indent", "Increase indent", "Clear formatting",
            ),
            controls,
        )
    }

    @Test
    fun GIVEN_a_paragraph_outside_a_list_WHEN_the_toolbar_shows_THEN_the_indent_buttons_are_disabled() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Increase indent").assertIsNotEnabled()
        onNodeWithContentDescription("Decrease indent").assertIsNotEnabled()
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_bullets_are_tapped_THEN_it_becomes_a_bullet_list_and_the_button_is_on() = runComposeUiTest {
        val state = toolbarShowing()

        onNodeWithContentDescription("Bulleted list").performScrollTo().performClick()

        runOnIdle { assertEquals(ListKind.Bullet, state.value.listKind) }
        onNodeWithContentDescription("Bulleted list").assertIsOn()
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_strikethrough_is_tapped_THEN_it_is_struck_through() = runComposeUiTest {
        val state = toolbarShowing(value = selectedHello)

        onNodeWithContentDescription("Strikethrough").performScrollTo().performClick()

        runOnIdle { assertTrue(Mark.Strike in state.value.activeMarks) }
    }

    @Test
    fun GIVEN_a_bold_selected_word_WHEN_clear_formatting_is_tapped_THEN_the_bold_goes() = runComposeUiTest {
        val bold = Paragraph(BlockId(1), InlineContent("Hello world", listOf(MarkRange(0, 5, Mark.Bold))))
        val state = toolbarShowing(value = valueOf(bold).copy(selection = TextRegion(0, 5)))

        onNodeWithContentDescription("Clear formatting").performScrollTo().performClick()

        runOnIdle { assertTrue(state.value.activeMarks.isEmpty()) }
    }

    @Test
    fun GIVEN_the_toolbar_WHEN_it_shows_THEN_undo_and_redo_are_left_to_the_app() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Undo").assertDoesNotExist()
        onNodeWithContentDescription("Redo").assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_toolbar_shows_THEN_the_text_style_button_reports_text() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Text style").assert(stateIs("Text"))
    }

    @Test
    fun GIVEN_the_text_style_menu_WHEN_it_opens_THEN_the_styles_run_from_biggest_to_smallest() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Text style").performClick()

        assertEquals(listOf("Heading 1", "Heading 2", "Heading 3", "Text"), menuItems())
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_inline_code_is_tapped_THEN_it_becomes_code_and_the_button_is_on() = runComposeUiTest {
        val state = toolbarShowing(value = selectedHello)

        onNodeWithContentDescription("Inline code").performScrollTo().performClick()

        runOnIdle { assertTrue(Mark.Code in state.value.activeMarks) }
        onNodeWithContentDescription("Inline code").assertIsOn()
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_text_style_menu_picks_heading_2_THEN_it_becomes_a_heading_and_the_menu_closes() = runComposeUiTest {
        val state = toolbarShowing()

        onNodeWithContentDescription("Text style").performClick()
        onNodeWithText("Heading 2").performClick()

        runOnIdle { assertEquals(TextType.Heading(2), state.value.textType) }
        onAllNodesWithText("Heading 2").assertCountEquals(0)
        onNodeWithContentDescription("Text style").assert(stateIs("Heading 2"))
    }

    @Test
    fun GIVEN_a_caret_in_plain_text_WHEN_the_toolbar_shows_THEN_the_font_button_reports_default() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Font").assert(stateIs("Default"))
    }

    @Test
    fun GIVEN_the_font_menu_WHEN_it_opens_THEN_default_comes_first_then_the_built_in_fonts() = runComposeUiTest {
        toolbarShowing()

        onNodeWithContentDescription("Font").performScrollTo().performClick()

        assertEquals(listOf("Default", "Serif", "Monospace", "Typewriter", "Condensed", "Script", "Casual"), menuItems())
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_the_font_menu_picks_serif_THEN_the_word_is_serif_and_the_button_reports_it() = runComposeUiTest {
        val state = toolbarShowing(value = selectedHello)

        onNodeWithContentDescription("Font").performScrollTo().performClick()
        onNodeWithText("Serif").performClick()

        runOnIdle { assertEquals("serif", state.value.font) }
        onNodeWithContentDescription("Font").assert(stateIs("Serif"))
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_the_alignment_menu_picks_centre_THEN_it_is_centred() = runComposeUiTest {
        val state = toolbarShowing()

        onNodeWithContentDescription("Alignment").performScrollTo().performClick()
        onNodeWithText("Centre").performClick()

        runOnIdle { assertEquals(TextAlign.Center, state.value.align) }
    }

    @Test
    fun GIVEN_an_extra_button_WHEN_it_is_tapped_THEN_the_app_hears_about_it() = runComposeUiTest {
        var taps = 0
        toolbarShowing(extra = { ToolbarButton(SkrivaIcons.HorizontalRule, "Video", onClick = { taps++ }) })

        onNodeWithContentDescription("Video").performScrollTo().performClick()

        runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun GIVEN_translated_labels_WHEN_the_toolbar_shows_THEN_the_buttons_use_them() = runComposeUiTest {
        toolbarShowing(config = SkrivaConfig(labels = SkrivaLabels(bold = "Gras")))

        onNodeWithContentDescription("Gras").assertIsOff()
    }

    @Test
    fun GIVEN_a_button_that_is_on_WHEN_it_shows_THEN_its_highlight_is_a_circle() = runComposeUiTest {
        controlShowing { ToolbarButton(icon = SkrivaIcons.Add, label = "Add", onClick = {}, active = true) }

        assertHighlightIsFullyRounded(onNodeWithContentDescription("Add"))
    }

    @Test
    fun GIVEN_a_menu_WHEN_it_opens_THEN_its_button_highlight_is_fully_rounded() = runComposeUiTest {
        controlShowing {
            ToolbarMenu(label = "Things", face = { tint -> ToolbarIcon(icon = SkrivaIcons.Add, tint = tint) }) {
                ToolbarMenuItem(text = "Thing", onClick = {})
            }
        }

        onNodeWithContentDescription("Things").performClick()

        assertHighlightIsFullyRounded(onNodeWithContentDescription("Things"))
    }

    private val TOOLBAR = "toolbar"

    private fun ComposeUiTest.controlShowing(control: @Composable SkrivaToolbarScope.() -> Unit) {
        setContent {
            Box(Modifier.background(Color.White)) {
                ProvideToolbarStyle(colors = TestToolbarColors, content = control)
            }
        }
    }

    private fun assertHighlightIsFullyRounded(control: SemanticsNodeInteraction) {
        val pixels = control.captureToImage().toPixelMap()
        assertEquals(Color.White, pixels[pixels.height / 10, pixels.height / 10], "the corner should be left clear")
        assertNotEquals(Color.White, pixels[pixels.height / 20, pixels.height / 2], "the side should be highlighted")
    }

    private fun stateIs(description: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private fun ComposeUiTest.menuItems(): List<String> =
        onAllNodes(hasAnyAncestor(isPopup()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))
            .fetchSemanticsNodes()
            .filter { it.config[SemanticsProperties.Role] in setOf(Role.RadioButton, Role.Checkbox) }
            .map { it.config[SemanticsProperties.Text].joinToString() }

    private fun ComposeUiTest.toolbarShowing(
        config: SkrivaConfig = TestConfig,
        extra: (@Composable SkrivaToolbarScope.() -> Unit)? = null,
        value: EditorValue = valueOf(paragraph(1, "Hello world")),
    ): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        setContent {
            Column {
                SkrivaToolbar(state, TestToolbarColors, Modifier.testTag(TOOLBAR), config = config, extra = extra)
                SkrivaEditor(state, TestEditorColors)
            }
        }
        return state
    }
}
