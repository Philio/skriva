package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class SystemLoupeTest {

    @Test
    fun GIVEN_UIKit_has_a_loupe_WHEN_a_centre_is_set_THEN_its_loupe_starts_there_in_points() = runComposeUiTest {
        val host = FakeLoupeHost()
        var centre by mutableStateOf(Offset.Unspecified)
        setContent { Area(host) { centre } }

        runOnIdle { centre = Offset(60f, 90f) }

        runOnIdle { assertEquals(listOf("start ${Offset(60f, 90f) / density.density}"), host.events) }
    }

    @Test
    fun GIVEN_the_editor_is_given_a_new_centre_source_WHEN_that_centre_is_set_THEN_the_loupe_follows_it() = runComposeUiTest {
        val host = FakeLoupeHost()
        var first by mutableStateOf(Offset.Unspecified)
        var second by mutableStateOf(Offset.Unspecified)
        var useSecond by mutableStateOf(false)
        val readFirst = { first }
        val readSecond = { second }
        setContent { Area(host = host, centre = if (useSecond) readSecond else readFirst) }

        runOnIdle { useSecond = true }
        runOnIdle { second = Offset(60f, 90f) }

        runOnIdle { assertEquals(listOf("start ${Offset(60f, 90f) / density.density}"), host.events) }
    }

    @Test
    fun GIVEN_UIKits_loupe_is_showing_WHEN_the_centre_moves_THEN_the_loupe_follows() = runComposeUiTest {
        val host = FakeLoupeHost()
        var centre by mutableStateOf(Offset(60f, 90f))
        setContent { Area(host) { centre } }

        runOnIdle { centre = Offset(80f, 90f) }

        runOnIdle { assertEquals("move ${Offset(80f, 90f) / density.density}", host.events.last()) }
    }

    @Test
    fun GIVEN_UIKits_loupe_is_showing_WHEN_the_centre_clears_THEN_the_loupe_ends() = runComposeUiTest {
        val host = FakeLoupeHost()
        var centre by mutableStateOf(Offset(60f, 90f))
        setContent { Area(host) { centre } }

        runOnIdle { centre = Offset.Unspecified }

        runOnIdle { assertEquals("end", host.events.last()) }
    }

    @Test
    fun GIVEN_UIKits_loupe_is_showing_WHEN_the_editor_goes_away_THEN_the_loupe_ends() = runComposeUiTest {
        val host = FakeLoupeHost()
        var shown by mutableStateOf(true)
        setContent { if (shown) Area(host) { Offset(60f, 90f) } }
        waitForIdle()

        runOnIdle { shown = false }

        runOnIdle { assertEquals("end", host.events.last()) }
    }

    @Test
    fun GIVEN_UIKit_has_a_loupe_WHEN_a_centre_is_set_THEN_Skriva_draws_none_of_its_own() = runComposeUiTest {
        var centre by mutableStateOf(Offset.Unspecified)
        setContent { Area(FakeLoupeHost()) { centre } }
        val before = onNodeWithTag(AREA).captureToImage().toPixelMap()

        runOnIdle { centre = Offset(before.width / 3f, before.height - 10f) }
        val after = onNodeWithTag(AREA).captureToImage().toPixelMap()

        val changed = (0 until before.height).sumOf { y -> (0 until before.width).count { x -> before[x, y] != after[x, y] } }
        assertEquals(0, changed)
    }

    @Test
    fun GIVEN_UIKits_loupe_cannot_be_used_WHEN_a_centre_is_set_THEN_no_loupe_is_drawn() = runComposeUiTest {
        var centre by mutableStateOf(Offset.Unspecified)
        setContent { Area(FakeLoupeHost(available = false)) { centre } }
        val before = onNodeWithTag(AREA).captureToImage().toPixelMap()

        runOnIdle { centre = Offset(before.width / 3f, before.height - 10f) }
        val after = onNodeWithTag(AREA).captureToImage().toPixelMap()

        val changed = (0 until before.height).sumOf { y -> (0 until before.width).count { x -> before[x, y] != after[x, y] } }
        assertEquals(0, changed)
    }

    @Test
    fun GIVEN_no_app_is_running_WHEN_UIKits_loupe_is_checked_THEN_it_is_not_used() {
        assertFalse(UIKitLoupeHost.available)
    }

    @androidx.compose.runtime.Composable
    private fun Area(host: LoupeHost, centre: () -> Offset) {
        Box(
            Modifier
                .size(300.dp, 200.dp)
                .background(Color.White)
                .hostedLoupe(center = centre, host = host)
                .testTag(AREA),
        ) {
            BasicText("Hello world", Modifier.align(Alignment.BottomStart))
        }
    }

    private class FakeLoupeHost(override val available: Boolean = true) : LoupeHost {
        val events = mutableListOf<String>()

        override fun start(pointOnScreen: Offset): LoupeSession {
            events += "start $pointOnScreen"
            return object : LoupeSession {
                override fun move(pointOnScreen: Offset) {
                    events += "move $pointOnScreen"
                }

                override fun end() {
                    events += "end"
                }
            }
        }
    }

    private companion object {
        const val AREA = "area"
    }
}
