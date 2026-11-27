package dev.skriva.editor

import android.os.Build
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.PlatformTextInputSessionScope
import dev.skriva.core.EditorValue
import dev.skriva.core.CodeBlock
import dev.skriva.core.focusedBlock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

internal actual suspend fun PlatformTextInputSessionScope.startEditorInput(state: SkrivaEditorState): Nothing {
    val inputMethodManager = view.context.getSystemService(InputMethodManager::class.java)
    launch(start = CoroutineStart.UNDISPATCHED) {
        var focus = state.value.focus
        var document = state.value.document
        var externalEdits = state.externalEdits
        snapshotFlow { state.value to state.externalEdits }.drop(1).collect { (value, edits) ->
            val changedOutsideKeyboard = edits != externalEdits && value.document !== document
            if (value.focus != focus || changedOutsideKeyboard) {
                inputMethodManager.restartInput(view)
            } else {
                inputMethodManager.updateSelection(
                    view,
                    value.selection.min,
                    value.selection.max,
                    value.composition?.min ?: -1,
                    value.composition?.max ?: -1,
                )
            }
            focus = value.focus
            document = value.document
            externalEdits = edits
        }
    }
    startInputMethod { info ->
        info.configureFor(state.value)
        EditorInputConnection(state)
    }
}

private fun EditorInfo.configureFor(value: EditorValue) {
    val block = value.focusedBlock
    val textFlags = if (block is CodeBlock) {
        InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
    } else {
        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
    }
    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or textFlags
    imeOptions = EditorInfo.IME_ACTION_NONE or EditorInfo.IME_FLAG_NO_ENTER_ACTION or EditorInfo.IME_FLAG_NO_FULLSCREEN
    initialSelStart = value.selection.min
    initialSelEnd = value.selection.max
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        setInitialSurroundingText(block.content.text)
    }
}
