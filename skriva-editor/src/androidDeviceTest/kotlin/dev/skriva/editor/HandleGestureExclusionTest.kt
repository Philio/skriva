package dev.skriva.editor

import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.selectRange
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Assume.assumeTrue

@OptIn(ExperimentalTestApi::class)
class HandleGestureExclusionTest {

    @Test
    fun GIVEN_a_selected_word_WHEN_its_handles_show_THEN_the_system_back_gesture_is_kept_off_them() = runComposeUiTest {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")).selectRange(Position(BlockId(1), 0), Position(BlockId(1), 5)))
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithTag(EDITOR).requestFocus()

        for (tag in listOf(SelectionStartHandleTag, SelectionEndHandleTag)) assertKeptOffBackGesture(tag)
    }

    @Test
    fun GIVEN_a_tapped_paragraph_WHEN_the_caret_handle_shows_THEN_the_system_back_gesture_is_kept_off_it() = runComposeUiTest {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        setContent { AndroidLook { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) } }
        onNodeWithText("Hello world").performTouchInput { click(Offset(10f, centerY)) }

        assertKeptOffBackGesture(CaretHandleTag)
    }

    private fun ComposeUiTest.assertKeptOffBackGesture(tag: String) {
        val centre = onNodeWithTag(tag).boundsOnScreen().center
        val excluded = runOnIdle { WindowInspector.getGlobalWindowViews().flatMap { it.exclusionsOnScreen() } }
        assertTrue(excluded.any { it.contains(centre.x.toInt(), centre.y.toInt()) }, "$tag at $centre is not kept off the back gesture: $excluded")
    }

    private fun View.exclusionsOnScreen(): List<Rect> {
        val location = IntArray(2).also { getLocationOnScreen(it) }
        val own = systemGestureExclusionRects.map { Rect(it).apply { offset(location[0], location[1]) } }
        val children = (this as? ViewGroup)?.let { group -> (0 until group.childCount).flatMap { group.getChildAt(it).exclusionsOnScreen() } }.orEmpty()
        return own + children
    }
}
