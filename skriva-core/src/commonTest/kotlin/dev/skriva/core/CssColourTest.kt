package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(SkrivaInternalApi::class)
class CssColourTest {

    @Test
    fun `GIVEN a named colour in any case and spacing WHEN parsed THEN it gives that colour`() {
        assertEquals(CssColour(red = 0, green = 0, blue = 128, alpha = 1f), parseCssColour(" Navy "))
    }

    @Test
    fun `GIVEN names beyond the basic sixteen WHEN parsed THEN they give their CSS colours`() {
        assertEquals(CssColour(red = 139, green = 0, blue = 0, alpha = 1f), parseCssColour("darkred"))
        assertEquals(CssColour(red = 102, green = 51, blue = 153, alpha = 1f), parseCssColour("rebeccapurple"))
        assertEquals(CssColour(red = 255, green = 250, blue = 250, alpha = 1f), parseCssColour("snow"))
    }

    @Test
    fun `GIVEN rgb with percentages and a slash WHEN parsed THEN it keeps its transparency`() {
        assertEquals(CssColour(red = 255, green = 0, blue = 0, alpha = 0.5f), parseCssColour("rgb(100% 0% 0% / 50%)"))
    }

    @Test
    fun `GIVEN channels or transparency that are not finite numbers WHEN parsed THEN they are ignored`() {
        listOf("rgba(0, 0, 0, NaN)", "rgb(NaN, 0, 0)", "rgb(Infinity 0 0)", "rgba(0, 0, 0, -Infinity%)").forEach { colour ->
            assertNull(parseCssColour(colour), colour)
        }
    }

    @Test
    fun `GIVEN rgb split over lines WHEN parsed THEN it gives that colour`() {
        assertEquals(CssColour(red = 255, green = 0, blue = 0, alpha = 1f), parseCssColour("rgb(255,\n0,\n0)"))
        assertEquals(CssColour(red = 255, green = 0, blue = 0, alpha = 0.5f), parseCssColour("rgb(255\n0\n0\n/\n0.5)"))
    }

    @Test
    fun `GIVEN rgb that is not written in either CSS form WHEN parsed THEN it is ignored`() {
        listOf("rgb(255,,0,0)", "rgb(255 0, 0)", "rgb(255, 0, 0 / 0.5)", "rgb(255 0 0, 0.5)", "rgb(,255,0,0)", "rgb(255 0 0 /)").forEach { colour ->
            assertNull(parseCssColour(colour), colour)
        }
    }
}
