package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ToolbarIconTest {

    @Test
    fun GIVEN_an_icon_asked_to_be_smaller_than_usual_WHEN_it_is_drawn_THEN_it_stays_inside_its_size() = runComposeUiTest {
        setContent {
            Box(modifier = Modifier.size(48.dp).background(Color.White).testTag("frame"), contentAlignment = Alignment.Center) {
                ToolbarIcon(icon = SkrivaIcons.Bold, tint = Color.Black, modifier = Modifier.size(8.dp))
            }
        }

        val pixels = onNodeWithTag("frame").captureToImage().toPixelMap()
        val box = with(density) { 8.dp.toPx() }.roundToInt() + 2
        val left = (pixels.width - box) / 2
        val top = (pixels.height - box) / 2
        val inked = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> x to y } }.filter { (x, y) -> pixels[x, y].red < 0.5f }
        val outside = inked.filterNot { (x, y) -> x in left until left + box && y in top until top + box }

        assertTrue(inked.isNotEmpty(), "the icon should be drawn")
        assertEquals(0, outside.size, "ink outside the icon's ${box}px box")
    }
}
