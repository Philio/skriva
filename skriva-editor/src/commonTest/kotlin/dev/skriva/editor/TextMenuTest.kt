package dev.skriva.editor

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import dev.skriva.core.BlockId
import dev.skriva.core.Position
import dev.skriva.core.selectRange
import dev.skriva.core.setSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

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

    @Test
    fun GIVEN_a_document_taller_than_the_editor_WHEN_select_all_is_chosen_THEN_the_menu_shows() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        val state = SkrivaEditorState(valueOf(*Array(200) { paragraph(it + 1L, "Paragraph ${it + 1}") }))
        setContent {
            CompositionLocalProvider(LocalTextToolbar provides menu, LocalClipboard provides InMemoryClipboard()) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        onNodeWithTag(EDITOR).requestFocus()

        runOnIdle {
            state.selectAll()
            state.showMenu()
        }

        runOnIdle { assertEquals(TextToolbarStatus.Shown, menu.status) }
    }

    @Test
    fun GIVEN_the_menu_for_a_selected_word_WHEN_the_editor_is_scrolling_THEN_the_menu_hides() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        val scroll = LazyListState()
        val scope = menuOverAWord(menu, scroll)
        val held = CompletableDeferred<Unit>()

        runOnIdle { scope().launch { scroll.scroll { scrollBy(40f); held.await() } } }

        runOnIdle { assertEquals(TextToolbarStatus.Hidden, menu.status) }
        held.complete(Unit)
    }

    @Test
    fun GIVEN_the_menu_for_a_selected_word_WHEN_the_editor_has_scrolled_THEN_the_menu_shows_over_the_word_again() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        val scroll = LazyListState()
        val scope = menuOverAWord(menu, scroll)
        val before = runOnIdle { assertNotNull(menu.rect) }

        runOnIdle { scope().launch { scroll.scrollBy(40f) } }

        runOnIdle {
            assertEquals(TextToolbarStatus.Shown, menu.status)
            assertEquals(before.top - 40f, assertNotNull(menu.rect).top, 1f)
        }
    }

    @Test
    fun GIVEN_a_double_tapped_word_on_android_WHEN_the_menu_shows_THEN_it_leaves_room_for_the_handles_below_the_line() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Android)
        val text = onNodeWithText("Hello world")

        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        val line = text.getBoundsInRoot()
        val below = with(density) { (line.bottom + 22.dp).toPx() }
        runOnIdle { assertTrue(menu.rect!!.bottom >= below - 1f, "the menu rect ${menu.rect} stops above the handles at $below") }
    }

    @Test
    fun GIVEN_a_double_tapped_word_on_apple_WHEN_the_menu_shows_THEN_it_leaves_room_for_the_knobs_and_their_reach_above_and_below_the_line() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        editorShowing("Hello world", menu, SelectionLook.Apple)
        val text = onNodeWithText("Hello world")

        text.performTouchInput { doubleClick(text.layout().inside(8)) }

        val line = text.getBoundsInRoot()
        val above = with(density) { (line.top - 31.dp).toPx() }
        val below = with(density) { (line.bottom + 31.dp).toPx() }
        runOnIdle {
            assertTrue(menu.rect!!.top <= above + 1f, "the menu rect ${menu.rect} starts below the start knob at $above")
            assertTrue(menu.rect!!.bottom >= below - 1f, "the menu rect ${menu.rect} stops above the end knob at $below")
        }
    }

    private fun ComposeUiTest.menuOverAWord(menu: TextToolbar, scroll: LazyListState): () -> CoroutineScope {
        var scope: CoroutineScope? = null
        val state = SkrivaEditorState(valueOf(*Array(200) { paragraph(it + 1L, "Paragraph ${it + 1}") }))
        setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalTextToolbar provides menu, LocalClipboard provides InMemoryClipboard()) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR), scrollState = scroll)
            }
        }
        onNodeWithTag(EDITOR).requestFocus()
        runOnIdle {
            state.edit { it.selectRange(Position(BlockId(5), 0), Position(BlockId(5), 9)) }
            state.showMenu()
        }
        runOnIdle { assertEquals(TextToolbarStatus.Shown, menu.status) }
        return { assertNotNull(scope) }
    }

    private class RecordingTextToolbar : TextToolbar {
        var copy: (() -> Unit)? = null
        var paste: (() -> Unit)? = null
        var cut: (() -> Unit)? = null
        var selectAll: (() -> Unit)? = null
        var rect: Rect? = null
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
            this.rect = rect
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
