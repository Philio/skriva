package dev.skriva.editor

import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals

class PaletteTest {

    private val palette = SkrivaConfig.DefaultPalette

    @Test
    fun GIVEN_the_default_palette_WHEN_shown_in_rows_of_seven_THEN_each_column_runs_from_dark_to_light() {
        repeat(7) { column ->
            val shades = palette.filterIndexed { index, _ -> index % 7 == column }.map { parseColour(it)!!.luminance() }

            assertEquals(shades.sorted(), shades, "column ${column + 1}")
        }
    }

    @Test
    fun GIVEN_the_default_palette_WHEN_reordered_THEN_it_still_holds_the_web_palette() {
        val web = setOf(
            "#000000", "#e60000", "#ff9900", "#ffff00", "#008a00", "#0066cc", "#9933ff",
            "#ffffff", "#facccc", "#ffebcc", "#ffffcc", "#cce8cc", "#cce0f5", "#ebd6ff",
            "#bbbbbb", "#f06666", "#ffc266", "#ffff66", "#66b966", "#66a3e0", "#c285ff",
            "#888888", "#a10000", "#b26b00", "#b2b200", "#006100", "#0047b2", "#6b24b2",
            "#444444", "#5c0000", "#663d00", "#666600", "#003700", "#002966", "#3d1466",
        )

        assertEquals(35, palette.size)
        assertEquals(web, palette.toSet())
    }
}
