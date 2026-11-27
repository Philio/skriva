package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import dev.skriva.core.setSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class TextMenuTest {

    @Test
    fun GIVEN_a_double_tapped_word_WHEN_the_finger_lifts_THEN_the_menu_offers_cut_copy_paste_and_select_all() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Android)
        val text = onNodeWithText("Hello world")

        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        runOnIdle {
            assertEquals(TextToolbarStatus.Shown, menu.status)
            assertNotNull(menu.cut)
            assertNotNull(menu.copy)
            assertNotNull(menu.paste)
            assertNotNull(menu.selectAll)
        }
    }

    @Test
    fun GIVEN_a_long_pressed_word_on_android_WHEN_the_finger_lifts_THEN_the_menu_shows() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Android)
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(8))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            up()
        }

        runOnIdle { assertEquals(TextToolbarStatus.Shown, menu.status) }
    }

    @Test
    fun GIVEN_the_apple_look_WHEN_a_long_press_places_the_caret_THEN_the_menu_offers_paste_and_select_all_only() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Apple)
        val text = onNodeWithText("Hello world")
        val layout = text.layout()

        text.performTouchInput {
            down(layout.inside(8))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            up()
        }

        runOnIdle {
            assertEquals(TextToolbarStatus.Shown, menu.status)
            assertNull(menu.copy)
            assertNull(menu.cut)
            assertNotNull(menu.paste)
            assertNotNull(menu.selectAll)
        }
    }

    @Test
    fun GIVEN_the_menu_for_a_word_WHEN_text_is_typed_THEN_it_hides() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Android)
        val text = onNodeWithText("Hello world")
        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        onNodeWithTag(EDITOR).performTextInput("x")

        runOnIdle { assertEquals(TextToolbarStatus.Hidden, menu.status) }
    }

    @Test
    fun GIVEN_the_menu_for_a_word_WHEN_copy_is_chosen_THEN_the_menu_hides_and_the_word_can_be_pasted() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        val state = editorShowing("Hello world", menu, SelectionLook.Android)
        val text = onNodeWithText("Hello world")
        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        runOnIdle { menu.copy!!.invoke() }

        runOnIdle {
            assertEquals(TextToolbarStatus.Hidden, menu.status)
            state.edit { it.setSelection(11, 11) }
        }
        onNodeWithTag(EDITOR).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.V) } }
        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hello worldworld") }
    }

    private class RecordingTextToolbar : TextToolbar {
        var copy: (() -> Unit)? = null
        var paste: (() -> Unit)? = null
        var cut: (() -> Unit)? = null
        var selectAll: (() -> Unit)? = null
        override var status: TextToolbarStatus = TextToolbarStatus.Hidden
            private set

        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {
            copy = onCopyRequested
            paste = onPasteRequested
            cut = onCutRequested
            selectAll = onSelectAllRequested
            status = TextToolbarStatus.Shown
        }

        override fun hide() {
            copy = null
            paste = null
            cut = null
            selectAll = null
            status = TextToolbarStatus.Hidden
        }
    }

    private fun ComposeUiTest.editorShowing(text: String, menu: TextToolbar, look: SelectionLook): SkrivaEditorState {
        val state = SkrivaEditorState(valueOf(paragraph(1, text)))
        setContent {
            CompositionLocalProvider(
                LocalTextToolbar provides menu,
                LocalSelectionLook provides look,
                LocalClipboard provides InMemoryClipboard(),
            ) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        return state
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }

    private fun TextLayoutResult.inside(offset: Int): Offset {
        val box = getBoundingBox(offset)
        return Offset(box.left + 1f, box.center.y)
    }
}
