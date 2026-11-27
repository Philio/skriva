package dev.skriva.editor

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MenuToggleTest {

    private var now = 10_000L
    private val toggle = MenuToggle { now }

    @Test
    fun GIVEN_a_closed_menu_WHEN_its_button_is_tapped_THEN_it_opens() {
        toggle.tap()

        assertTrue(toggle.open)
    }

    @Test
    fun GIVEN_an_open_menu_WHEN_its_button_is_tapped_THEN_it_closes() {
        toggle.tap()

        toggle.tap()

        assertFalse(toggle.open)
    }

    @Test
    fun GIVEN_an_open_menu_WHEN_the_press_on_its_button_first_dismisses_it_as_an_outside_touch_THEN_the_tap_leaves_it_closed() {
        toggle.tap()

        toggle.dismiss()
        now += 120
        toggle.tap()

        assertFalse(toggle.open)
    }

    @Test
    fun GIVEN_a_menu_dismissed_a_while_ago_WHEN_its_button_is_tapped_THEN_it_opens() {
        toggle.tap()
        toggle.dismiss()

        now += 5_000
        toggle.tap()

        assertTrue(toggle.open)
    }

    @Test
    fun GIVEN_a_menu_closed_by_picking_an_item_WHEN_its_button_is_tapped_straight_away_THEN_it_opens() {
        toggle.tap()

        toggle.close()
        now += 120
        toggle.tap()

        assertTrue(toggle.open)
    }
}
