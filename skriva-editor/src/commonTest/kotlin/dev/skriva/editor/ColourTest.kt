package dev.skriva.editor

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColourTest {

    @Test
    fun GIVEN_a_colour_with_transparency_in_eight_hex_digits_WHEN_parsed_THEN_it_keeps_its_transparency() {
        assertEquals(Color(red = 255, green = 0, blue = 0, alpha = 128), parseColour("#ff000080"))
        assertEquals(Color(red = 255, green = 0, blue = 0, alpha = 128), parseColour("#FF000080"))
    }

    @Test
    fun GIVEN_a_colour_with_transparency_in_four_hex_digits_WHEN_parsed_THEN_it_keeps_its_transparency() {
        assertEquals(Color(red = 255, green = 0, blue = 0, alpha = 136), parseColour("#f008"))
    }

    @Test
    fun GIVEN_hex_colours_with_characters_that_are_not_hex_digits_WHEN_parsed_THEN_they_are_ignored() {
        listOf("#-12345", "#+12345", "#١٢٣٤٥٦").forEach { colour ->
            assertNull(parseColour(colour), colour)
        }
    }

    @Test
    fun GIVEN_an_rgba_colour_whose_transparency_is_not_a_number_WHEN_parsed_THEN_it_is_ignored() {
        assertNull(parseColour("rgba(255, 0, 0, 0.5.)"))
    }

    @Test
    fun GIVEN_colours_written_as_css_names_WHEN_parsed_THEN_they_give_those_colours() {
        assertEquals(Color(red = 255, green = 0, blue = 0), parseColour("red"))
        assertEquals(Color(red = 0, green = 0, blue = 128), parseColour(" Navy "))
        assertEquals(Color(red = 128, green = 128, blue = 128), parseColour("grey"))
    }

    @Test
    fun GIVEN_rgb_colours_with_percentages_or_spaces_WHEN_parsed_THEN_they_give_those_colours() {
        assertEquals(Color(red = 255, green = 0, blue = 0, alpha = 128), parseColour("rgb(100% 0% 0% / 50%)"))
    }
}
