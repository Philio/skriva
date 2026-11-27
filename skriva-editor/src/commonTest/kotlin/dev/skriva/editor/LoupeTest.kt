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
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LoupeTest {

    @Test
    fun GIVEN_a_loupe_centre_WHEN_the_content_is_drawn_THEN_a_loupe_appears_above_it_and_nowhere_below() = runComposeUiTest {
        var centre by mutableStateOf(Offset.Unspecified)
        setContent {
            Box(
                Modifier
                    .size(300.dp, 200.dp)
                    .background(Color.White)
                    .drawnLoupe({ centre }, background = Color.White, border = Color.Black)
                    .testTag(AREA),
            ) {
                BasicText("Hello world", Modifier.align(Alignment.BottomStart))
            }
        }
        val before = onNodeWithTag(AREA).captureToImage().toPixelMap()
        val target = Offset(before.width / 3f, before.height - 10f)

        runOnIdle { centre = target }
        val after = onNodeWithTag(AREA).captureToImage().toPixelMap()

        val changedAbove = (0 until target.y.toInt() - 4).sumOf { y -> (0 until before.width).count { x -> before[x, y] != after[x, y] } }
        val changedBelow = (target.y.toInt() + 4 until before.height).sumOf { y -> (0 until before.width).count { x -> before[x, y] != after[x, y] } }
        assertTrue(changedAbove > 0, "the loupe should draw above the centre")
        assertEquals(0, changedBelow, "nothing should change below the centre")
    }

    @Test
    fun GIVEN_no_loupe_centre_WHEN_the_content_is_drawn_THEN_nothing_extra_is_drawn() = runComposeUiTest {
        var loupe by mutableStateOf(false)
        setContent {
            Box(
                Modifier
                    .size(300.dp, 200.dp)
                    .background(Color.White)
                    .then(if (loupe) Modifier.drawnLoupe({ Offset.Unspecified }, Color.White, Color.Black) else Modifier)
                    .testTag(AREA),
            ) {
                BasicText("Hello world", Modifier.align(Alignment.BottomStart))
            }
        }
        val plain = onNodeWithTag(AREA).captureToImage().toPixelMap()

        runOnIdle { loupe = true }
        val withModifier = onNodeWithTag(AREA).captureToImage().toPixelMap()

        val changed = (0 until plain.height).sumOf { y -> (0 until plain.width).count { x -> plain[x, y] != withModifier[x, y] } }
        assertEquals(0, changed)
    }

    private companion object {
        const val AREA = "area"
    }
}
