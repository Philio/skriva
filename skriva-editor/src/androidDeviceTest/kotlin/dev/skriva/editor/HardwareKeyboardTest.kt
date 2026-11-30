package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class HardwareKeyboardTest {

    @Test
    fun GIVEN_a_paragraph_WHEN_a_character_key_is_pressed_THEN_it_is_inserted_at_the_caret() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "ab"), caret = 2))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        onNodeWithTag(EDITOR).requestFocus()

        onNodeWithTag(EDITOR).performKeyInput { pressKey(Key.C) }

        onNodeWithText("abc").assertIsDisplayed()
    }

    @Test
    fun GIVEN_a_word_typed_on_a_hardware_keyboard_WHEN_undone_THEN_the_whole_word_goes() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, " world")))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        val editor = onNodeWithTag(EDITOR)
        editor.requestFocus()

        editor.performKeyInput { listOf(Key.H, Key.E, Key.Y).forEach { pressKey(it) } }
        val typed = runOnIdle { state.value.texts }
        runOnIdle { state.undo() }

        assertEquals(listOf("hey world"), typed)
        runOnIdle { assertEquals(listOf(" world"), state.value.texts) }
    }
}
