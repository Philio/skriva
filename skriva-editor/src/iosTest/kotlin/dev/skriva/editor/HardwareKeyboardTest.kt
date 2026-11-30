package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class HardwareKeyboardTest {

    @Test
    fun GIVEN_a_focused_editor_WHEN_a_letter_key_is_pressed_THEN_the_letter_is_left_for_the_iOS_text_input_to_type() = runComposeUiTest {
        val state = SkrivaEditorState(valueOf(paragraph(1, "ello"), caret = 0))
        setContent { SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR)) }
        val editor = onNodeWithTag(EDITOR)
        editor.requestFocus()

        editor.performKeyInput { pressKey(Key.H) }

        runOnIdle { assertEquals(listOf("ello"), state.value.texts) }
    }
}
