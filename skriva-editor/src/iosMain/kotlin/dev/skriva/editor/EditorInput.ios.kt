@file:OptIn(ExperimentalComposeUiApi::class)

package dev.skriva.editor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSessionScope
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.EditCommand
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.ImeOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextEditingScope
import androidx.compose.ui.text.input.TextEditorState
import androidx.compose.ui.text.input.TextFieldValue
import dev.skriva.core.EditorValue
import dev.skriva.core.CodeBlock
import dev.skriva.core.TextRegion
import dev.skriva.core.commitText
import dev.skriva.core.deleteSurroundingTextInCodePoints
import dev.skriva.core.finishComposingText
import dev.skriva.core.focusedBlock
import dev.skriva.core.setComposingRegion
import dev.skriva.core.setComposingText
import dev.skriva.core.setSelection

internal actual suspend fun PlatformTextInputSessionScope.startEditorInput(state: SkrivaEditorState): Nothing =
    startInputMethod(EditorInputRequest(state))

internal actual val KeyEvent.isTypedEvent: Boolean get() = false

internal actual fun Modifier.editingText(text: AnnotatedString): Modifier = semantics {
    editableText = text
    focused = true
}

internal class EditorInputRequest(private val editor: SkrivaEditorState) : PlatformTextInputMethodRequest {
    override val value: () -> TextFieldValue = {
        val current = editor.value
        TextFieldValue(current.focusedBlock.content.text, current.selection.toTextRange(), current.composition?.toTextRange())
    }
    override val state: TextEditorState = FocusedBlockState(editor)
    override val imeOptions: ImeOptions
        get() = ImeOptions(
            singleLine = false,
            capitalization = KeyboardCapitalization.Sentences,
            autoCorrect = editor.value.focusedBlock !is CodeBlock,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Default,
        )
    override val onEditCommand: (List<EditCommand>) -> Unit = { commands -> editor.editFromInput { it.apply(commands) } }
    override val onImeAction: ((ImeAction) -> Unit)? = null
    override val textLayoutResult: () -> TextLayoutResult? = { editor.focusedLayout }
    override val focusedRectInRoot: () -> Rect? = { editor.caretRectInRoot() }
    override val textFieldRectInRoot: () -> Rect? = { editor.focusedBoundsInRoot() }
    override val textClippingRectInRoot: () -> Rect? = { editor.focusedBoundsInRoot() }
    override val unclippedTextOffsetInRoot: () -> Offset? = { editor.focusedTextOffsetInRoot() }
    override val editText: (block: TextEditingScope.() -> Unit) -> Unit = { block ->
        val before = editor.value
        val menuOverCaret = editor.menuFor === before && before.anchor == null && before.selection.collapsed
        editor.editFromInput { EditorEditingScope(it).apply(block).value }
        val after = editor.value
        if (menuOverCaret && after.document === before.document && !after.selection.collapsed) editor.showMenu()
    }
}

private class EditorEditingScope(var value: EditorValue) : TextEditingScope {
    override fun deleteSurroundingTextInCodePoints(lengthBeforeCursor: Int, lengthAfterCursor: Int) {
        value = value.deleteSurroundingTextInCodePoints(lengthBeforeCursor, lengthAfterCursor)
    }

    override fun setSelection(start: Int, end: Int) {
        value = value.setSelection(start, end)
    }

    override fun commitText(text: CharSequence, newCursorPosition: Int) {
        value = value.commitText(text.toString(), newCursorPosition)
    }

    override fun setComposingRegion(start: Int, end: Int) {
        value = value.setComposingRegion(start, end)
    }

    override fun setComposingText(text: CharSequence, newCursorPosition: Int) {
        value = value.setComposingText(text.toString(), newCursorPosition)
    }

    override fun finishComposingText() {
        value = value.finishComposingText()
    }
}

private class FocusedBlockState(private val editor: SkrivaEditorState) : TextEditorState {
    override val text: String get() = editor.value.focusedBlock.content.text
    override val selection: TextRange get() = editor.value.selection.toTextRange()
    override val composition: TextRange? get() = editor.value.composition?.toTextRange()
    override val length: Int get() = text.length
    override fun get(index: Int): Char = text[index]
    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = text.subSequence(startIndex, endIndex)
}

private fun TextRegion.toTextRange() = TextRange(min, max)
