package dev.skriva.editor

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalLayoutApi::class)
class KeyboardRevealTest {

    @Test
    fun GIVEN_the_app_has_scrolled_away_from_the_caret_WHEN_the_keyboard_closes_THEN_the_editor_stays_where_the_app_put_it() = runComposeUiTest {
        val scroll = LazyListState()
        val state = SkrivaEditorState(valueOf(blocks = (1L..300L).map { paragraph(it, "Paragraph $it") }.toTypedArray(), focus = 3))
        var keyboard = 0
        var keyboardTarget = 0
        var controller: SoftwareKeyboardController? = null
        setContent {
            val density = LocalDensity.current
            keyboard = WindowInsets.ime.getBottom(density)
            keyboardTarget = WindowInsets.imeAnimationTarget.getBottom(density)
            controller = LocalSoftwareKeyboardController.current
            SkrivaEditor(
                state = state,
                colors = TestEditorColors,
                modifier = Modifier.fillMaxSize().testTag(EDITOR),
                scrollState = scroll,
            )
        }
        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 5_000) { keyboard > 0 && keyboard == keyboardTarget }

        runOnIdle { scroll.requestScrollToItem(150) }
        runOnIdle { controller?.hide() }
        waitUntil(timeoutMillis = 5_000) { keyboard == 0 && keyboardTarget == 0 }

        runOnIdle { assertEquals(150, scroll.firstVisibleItemIndex) }
    }

    @Test
    fun GIVEN_the_caret_is_in_view_near_the_bottom_WHEN_the_keyboard_opens_over_it_THEN_the_editor_keeps_it_in_view() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(blocks = (1L..300L).map { paragraph(it, "Paragraph $it") }.toTypedArray(), focus = 35))
        var keyboard = 0
        var keyboardTarget = 0
        setContent {
            val density = LocalDensity.current
            keyboard = WindowInsets.ime.getBottom(density)
            keyboardTarget = WindowInsets.imeAnimationTarget.getBottom(density)
            SkrivaEditor(
                state = state,
                colors = TestEditorColors,
                modifier = Modifier.fillMaxSize().imePadding().testTag(EDITOR),
            )
        }
        val editor = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
        val caretLine = onNodeWithText("Paragraph 35").fetchSemanticsNode()
        assertTrue(caretLine.positionInRoot.y + caretLine.size.height <= editor.bottom)

        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 5_000) { keyboard > 0 && keyboard == keyboardTarget }

        waitUntil(timeoutMillis = 3_000) {
            val shrunk = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
            val line = onNodeWithText("Paragraph 35").fetchSemanticsNode()
            shrunk.bottom < editor.bottom && line.positionInRoot.y >= shrunk.top && line.positionInRoot.y + line.size.height <= shrunk.bottom
        }
    }

    @Test
    fun GIVEN_the_caret_is_at_the_end_of_the_document_WHEN_the_keyboard_opens_over_it_THEN_the_editor_keeps_it_in_view() = runComposeUiTest {
        val scroll = LazyListState()
        val state = SkrivaEditorState(valueOf(blocks = (1L..60L).map { paragraph(it, "Paragraph $it") }.toTypedArray(), focus = 60, caret = 12))
        var keyboard = 0
        var keyboardTarget = 0
        setContent {
            val density = LocalDensity.current
            keyboard = WindowInsets.ime.getBottom(density)
            keyboardTarget = WindowInsets.imeAnimationTarget.getBottom(density)
            SkrivaEditor(
                state = state,
                colors = TestEditorColors,
                modifier = Modifier.fillMaxSize().imePadding().testTag(EDITOR),
                scrollState = scroll,
            )
        }
        runOnIdle { scroll.requestScrollToItem(59) }
        val editor = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
        val caretLine = onNodeWithText("Paragraph 60").fetchSemanticsNode()
        assertTrue(caretLine.positionInRoot.y + caretLine.size.height <= editor.bottom)
        runOnIdle { assertTrue(scroll.canScrollBackward && !scroll.canScrollForward) }

        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 5_000) { keyboard > 0 && keyboard == keyboardTarget }

        waitUntil(timeoutMillis = 3_000) {
            val shrunk = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
            val line = onAllNodesWithText("Paragraph 60").fetchSemanticsNodes().singleOrNull() ?: return@waitUntil false
            shrunk.bottom < editor.bottom && line.positionInRoot.y >= shrunk.top && line.positionInRoot.y + line.size.height <= shrunk.bottom
        }
    }

    @Test
    fun GIVEN_the_keyboard_closed_after_a_scroll_hid_the_caret_behind_it_WHEN_the_caret_is_tapped_THEN_the_editor_keeps_it_in_view() = runComposeUiTest {
        val scroll = LazyListState()
        val state = SkrivaEditorState(valueOf(blocks = (1L..300L).map { paragraph(it, "Paragraph $it") }.toTypedArray(), focus = 35, caret = 12))
        var keyboard = 0
        var keyboardTarget = 0
        var controller: SoftwareKeyboardController? = null
        setContent {
            val density = LocalDensity.current
            keyboard = WindowInsets.ime.getBottom(density)
            keyboardTarget = WindowInsets.imeAnimationTarget.getBottom(density)
            controller = LocalSoftwareKeyboardController.current
            SkrivaEditor(
                state = state,
                colors = TestEditorColors,
                modifier = Modifier.fillMaxSize().imePadding().testTag(EDITOR),
                scrollState = scroll,
            )
        }
        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 5_000) { keyboard > 0 && keyboard == keyboardTarget }
        waitUntil(timeoutMillis = 3_000) { showsInsideEditor(text = "Paragraph 35") }

        val opened = keyboard
        runOnIdle { scroll.dispatchRawDelta(-opened / 2f) }
        assertFalse(showsInsideEditor(text = "Paragraph 35"))
        runOnIdle { controller?.hide() }
        waitUntil(timeoutMillis = 5_000) { keyboard == 0 && keyboardTarget == 0 }
        assertTrue(showsInsideEditor(text = "Paragraph 35"))

        onNodeWithText("Paragraph 35").performTouchInput { click(position = centerRight - Offset(x = 1f, y = 0f)) }
        waitUntil(timeoutMillis = 5_000) { keyboard > 0 && keyboard == keyboardTarget }

        waitUntil(timeoutMillis = 3_000) { showsInsideEditor(text = "Paragraph 35") }
        runOnIdle { assertEquals(12, state.value.selection.end) }
    }

    private fun ComposeUiTest.showsInsideEditor(text: String): Boolean {
        val line = onAllNodesWithText(text).fetchSemanticsNodes().singleOrNull { it.layoutInfo.isPlaced } ?: return false
        val editor = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
        return line.positionInRoot.y >= editor.top && line.positionInRoot.y + line.size.height <= editor.bottom
    }
}
