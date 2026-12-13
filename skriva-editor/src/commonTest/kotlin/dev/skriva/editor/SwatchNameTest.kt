package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.TextRegion
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SwatchNameTest {

    @Test
    fun GIVEN_the_default_palette_WHEN_the_text_colour_menu_opens_THEN_screen_readers_read_the_swatches_as_colour_names() = runComposeUiTest {
        colourMenuOpen(TestConfig)

        onNode(isSwatch("#e60000")).assertContentDescriptionEquals("Red")
        onNode(isSwatch("#5c0000")).assertContentDescriptionEquals("Very dark red")
        onNode(isSwatch("#ffebcc")).assertContentDescriptionEquals("Very light orange")
        onNode(isSwatch("#66a3e0")).assertContentDescriptionEquals("Light blue")
        onNode(isSwatch("#ffffff")).assertContentDescriptionEquals("White")
    }

    @Test
    fun GIVEN_a_palette_of_the_apps_own_WHEN_the_menu_opens_THEN_each_swatch_takes_the_name_of_the_closest_colour() = runComposeUiTest {
        colourMenuOpen(SkrivaConfig(palette = listOf("#ff0000", "#00ff00", "#0000ff", "#fafafa", "rgb(20, 20, 20)"), labels = TestLabels))

        onNode(isSwatch("#ff0000")).assertContentDescriptionEquals("Red")
        onNode(isSwatch("#00ff00")).assertContentDescriptionEquals("Green")
        onNode(isSwatch("#0000ff")).assertContentDescriptionEquals("Blue")
        onNode(isSwatch("#fafafa")).assertContentDescriptionEquals("White")
        onNode(isSwatch("rgb(20, 20, 20)")).assertContentDescriptionEquals("Black")
    }

    @Test
    fun GIVEN_the_default_palette_WHEN_each_colour_is_named_THEN_no_two_share_a_name() {
        val names = SkrivaConfig.DefaultPalette.map { colourNameOf(parseColour(it)!!).key }

        assertEquals(names.size, names.toSet().size, names.toString())
    }

    @Test
    fun GIVEN_a_see_through_colour_WHEN_named_THEN_it_takes_the_name_of_the_solid_colour() {
        assertEquals(colourNameOf(Color(0xFFE60000)).key, colourNameOf(Color(0x80E60000)).key)
    }

    private fun ComposeUiTest.colourMenuOpen(config: SkrivaConfig) {
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")).copy(selection = TextRegion(0, 5)))
        setContent {
            Column {
                SkrivaToolbar(state = state, colors = TestToolbarColors, config = config)
                SkrivaEditor(state = state, colors = TestEditorColors, config = config)
            }
        }
        onNodeWithContentDescription("Text colour").performScrollTo().performClick()
    }
}
