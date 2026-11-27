package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import dev.skriva.core.BlockId
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SkrivaColoursTest {

    private val ink = Color(0xFF102030)
    private val brand = Color(0xFF3D4FD0)
    private val paper = Color(0xFFFBF8FF)
    private val rule = Color(0xFFC6C5D0)
    private val editorColors = SkrivaEditorDefaults.colors(content = ink, accent = brand, container = paper, outline = rule)
    private val toolbarColors = SkrivaToolbarDefaults.colors(content = ink, accent = brand, container = paper, outline = rule)
    private val linked = Paragraph(BlockId(1), InlineContent("Go here", listOf(MarkRange(3, 7, Mark.Link("https://skriva.dev")))))

    @Test
    fun GIVEN_base_colours_WHEN_editor_colours_are_built_THEN_each_role_derives_from_them() {
        assertEquals(ink, editorColors.textColor)
        assertEquals(brand, editorColors.cursorColor)
        assertEquals(brand, editorColors.selectionColors.handleColor)
        assertEquals(brand, editorColors.linkColor)
        assertEquals(brand, editorColors.checkboxColor)
        assertEquals(paper, editorColors.checkmarkColor)
        assertEquals(rule, editorColors.quoteBarColor)
        assertEquals(rule, editorColors.dividerColor)
        assertEquals(paper, editorColors.loupeContainerColor)
        assertEquals(ink.copy(alpha = 0.06f), editorColors.codeBlockContainerColor)
    }

    @Test
    fun GIVEN_base_colours_WHEN_toolbar_colours_are_built_THEN_each_role_derives_from_them() {
        assertEquals(ink, toolbarColors.contentColor)
        assertEquals(brand, toolbarColors.activeContentColor)
        assertEquals(brand.copy(alpha = 0.14f), toolbarColors.activeContainerColor)
        assertEquals(brand, toolbarColors.accentColor)
        assertEquals(rule, toolbarColors.separatorColor)
        assertEquals(paper, toolbarColors.menuContainerColor)
        assertEquals(ink, toolbarColors.menuContentColor)
    }

    @Test
    fun GIVEN_base_colours_WHEN_the_editor_shows_text_THEN_it_takes_the_content_colour() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Inked")))

        setContent { SkrivaEditor(state, editorColors) }

        assertEquals(ink, onNodeWithText("Inked").layout().layoutInput.style.color)
    }

    @Test
    fun GIVEN_base_colours_WHEN_the_editor_shows_a_link_THEN_it_takes_the_accent_colour() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(linked))

        setContent { SkrivaEditor(state, editorColors) }

        assertEquals(brand, linkColour())
    }

    @Test
    fun GIVEN_an_overridden_link_colour_WHEN_the_editor_shows_a_link_THEN_it_takes_the_override() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(linked))

        setContent { SkrivaEditor(state, SkrivaEditorDefaults.colors(ink, brand, paper, rule, linkColor = Color.Red)) }

        assertEquals(Color.Red, linkColour())
    }

    @Test
    fun GIVEN_an_overridden_menu_colour_WHEN_the_text_style_menu_opens_THEN_its_items_take_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        setContent {
            Column {
                SkrivaToolbar(state, SkrivaToolbarDefaults.colors(ink, brand, paper, rule, menuContentColor = Color.Red))
                SkrivaEditor(state, editorColors)
            }
        }

        onNodeWithContentDescription("Text style").performClick()

        assertEquals(Color.Red, onNodeWithText("Heading 2", useUnmergedTree = true).layout().layoutInput.style.color)
    }

    @Test
    fun GIVEN_an_overridden_menu_colour_WHEN_the_insert_menu_opens_THEN_its_items_take_it() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        setContent {
            Column {
                SkrivaActions(state, SkrivaToolbarDefaults.colors(ink, brand, paper, rule, menuContentColor = Color.Red))
                SkrivaEditor(state, editorColors)
            }
        }

        onNodeWithContentDescription("Insert").performClick()

        assertEquals(Color.Red, onNodeWithText("Divider", useUnmergedTree = true).layout().layoutInput.style.color)
    }

    @Test
    fun GIVEN_a_menu_built_outside_the_toolbar_WHEN_given_a_toolbar_style_THEN_its_items_take_its_colours() = runComposeUiTest {
        setContent {
            ProvideToolbarStyle(SkrivaToolbarDefaults.colors(Color.Red, brand, paper, rule)) {
                ToolbarMenu(label = "Things", face = { tint -> ToolbarIcon(SkrivaIcons.Add, tint) }) {
                    ToolbarMenuItem("Thing", onClick = {})
                }
            }
        }

        onNodeWithContentDescription("Things").performClick()

        assertEquals(Color.Red, onNodeWithText("Thing", useUnmergedTree = true).layout().layoutInput.style.color)
    }

    @Test
    fun GIVEN_a_checkmark_colour_WHEN_a_ticked_task_shows_THEN_its_tick_is_drawn_in_it() = runComposeUiTest {
        val colours = SkrivaEditorDefaults.colors(ink, Color.Black, paper, rule, checkmarkColor = Color.Red)
        val state = SkrivaEditorState(valueOf(tasks(1, task(2, paragraph(3, "Done"), checked = true)), focus = 3))
        setContent { SkrivaEditor(state, colours) }

        val pixels = onNode(isToggleable()).captureToImage().toPixelMap()

        val red = (0 until pixels.width).sumOf { x -> (0 until pixels.height).count { y -> pixels[x, y].let { it.red > 0.7f && it.green < 0.3f && it.blue < 0.3f } } }
        assertTrue(red > 0, "the tick should be drawn in the checkmark colour")
    }

    private fun ComposeUiTest.linkColour(): Color =
        onNodeWithText("Go here").layout().layoutInput.text.spanStyles.single { it.start == 3 }.item.color

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }
}
