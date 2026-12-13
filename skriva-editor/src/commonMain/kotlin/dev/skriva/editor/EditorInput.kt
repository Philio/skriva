package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.PlatformTextInputModifierNode
import androidx.compose.ui.platform.PlatformTextInputSessionScope
import androidx.compose.ui.platform.establishTextInputSession
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal expect suspend fun PlatformTextInputSessionScope.startEditorInput(state: SkrivaEditorState): Nothing

internal expect val KeyEvent.isTypedEvent: Boolean

internal expect fun Modifier.editingText(text: AnnotatedString): Modifier

internal fun Modifier.editorInput(state: SkrivaEditorState): Modifier = this then EditorInputElement(state)

private data class EditorInputElement(val state: SkrivaEditorState) : ModifierNodeElement<EditorInputNode>() {
    override fun create() = EditorInputNode(state)

    override fun update(node: EditorInputNode) {
        node.update(state)
    }
}

private class EditorInputNode(
    private var state: SkrivaEditorState,
) : Modifier.Node(), PlatformTextInputModifierNode, FocusEventModifierNode {

    private var session: Job? = null
    private var focused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (focusState.isFocused == focused) return
        focused = focusState.isFocused
        restartSession()
    }

    fun update(state: SkrivaEditorState) {
        if (state === this.state) return
        this.state = state
        restartSession()
    }

    private fun restartSession() {
        session?.cancel()
        session = null
        if (focused && isAttached) {
            session = coroutineScope.launch {
                establishTextInputSession { startEditorInput(state) }
            }
        }
    }

    override fun onDetach() {
        session = null
        focused = false
    }
}
