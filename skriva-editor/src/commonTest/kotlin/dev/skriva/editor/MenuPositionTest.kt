package dev.skriva.editor

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class MenuPositionTest {

    private val window = IntSize(1000, 2000)
    private val menu = IntSize(300, 600)

    @Test
    fun GIVEN_a_toolbar_at_the_bottom_WHEN_a_menu_opens_THEN_it_opens_above() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 0)

        val offset = position.calculatePosition(IntRect(0, 1800, 200, 1900), window, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 1200), offset)
    }

    @Test
    fun GIVEN_a_toolbar_at_the_top_WHEN_a_menu_opens_THEN_it_opens_below() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 0)

        val offset = position.calculatePosition(IntRect(0, 100, 200, 200), window, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 200), offset)
    }

    @Test
    fun GIVEN_a_toolbar_just_above_the_middle_with_the_keyboard_below_WHEN_a_menu_opens_THEN_it_opens_above() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 900)

        val offset = position.calculatePosition(IntRect(0, 900, 200, 1000), window, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 300), offset)
    }

    @Test
    fun GIVEN_a_window_that_already_stops_at_the_keyboard_WHEN_a_menu_opens_from_a_toolbar_above_it_THEN_it_sits_right_above_the_toolbar() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 900, windowExcludesKeyboard = true)
        val windowAboveKeyboard = IntSize(1000, 1100)

        val offset = position.calculatePosition(IntRect(0, 1000, 200, 1100), windowAboveKeyboard, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 400), offset)
    }

    @Test
    fun GIVEN_an_android_window_measured_from_below_the_status_bar_WHEN_a_menu_opens_above_a_bottom_toolbar_THEN_it_sits_right_above_the_toolbar() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 900, windowExcludesKeyboard = true)
        val visibleFrame = IntSize(1000, 1700)

        val offset = position.calculatePosition(IntRect(0, 1732, 200, 1852), visibleFrame, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 1132), offset)
    }

    @Test
    fun GIVEN_a_top_toolbar_with_the_keyboard_up_on_android_WHEN_a_menu_opens_THEN_it_opens_below() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 900, windowExcludesKeyboard = true)

        val offset = position.calculatePosition(IntRect(0, 100, 200, 200), IntSize(1000, 1100), LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 200), offset)
    }

    @Test
    fun GIVEN_a_top_toolbar_with_the_keyboard_up_on_ios_WHEN_a_menu_opens_THEN_it_opens_below() {
        val position = MenuPosition(margin = 0, gap = 0, keyboard = 900, windowExcludesKeyboard = false)

        val offset = position.calculatePosition(IntRect(0, 100, 200, 200), window, LayoutDirection.Ltr, menu)

        assertEquals(IntOffset(0, 200), offset)
    }
}
