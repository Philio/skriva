package dev.skriva.editor

import android.os.Build
import android.text.InputType
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.PlatformTextInputSessionScope
import androidx.compose.ui.text.AnnotatedString
import dev.skriva.core.EditorValue
import dev.skriva.core.CodeBlock
import dev.skriva.core.TextRegion
import dev.skriva.core.focusedBlock
import dev.skriva.core.hasBlockBefore
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

internal actual suspend fun PlatformTextInputSessionScope.startEditorInput(state: SkrivaEditorState): Nothing {
    val inputMethodManager = view.context.getSystemService(InputMethodManager::class.java)
    launch(start = CoroutineStart.UNDISPATCHED) {
        val keyboard = KeyboardView(state)
        var switchSettings: Job? = null
        snapshotFlow { state.value to state.externalEdits }.drop(1).collect {
            switchSettings?.cancel()
            if (keyboard.needsRestart()) {
                inputMethodManager.restartInput(view)
                return@collect
            }
            val value = state.value
            inputMethodManager.updateSelection(
                view,
                value.keyboardSelection.min,
                value.keyboardSelection.max,
                value.keyboardComposition?.min ?: -1,
                value.keyboardComposition?.max ?: -1,
            )
            if (keyboard.settingsOutdated) {
                switchSettings = launch {
                    delay(ViewConfiguration.getKeyRepeatTimeout().toLong())
                    keyboard.restarted()
                    inputMethodManager.restartInput(view)
                }
            }
        }
    }
    startInputMethod { info ->
        info.configureFor(state.value)
        info.acceptContent(state.clipboard?.mimeTypes.orEmpty())
        EditorInputConnection(state, view.context.contentResolver)
    }
}

internal class KeyboardView(private val state: SkrivaEditorState) {
    private var shown = state.value
    private var externalEdits = state.externalEdits
    private var forCode = state.value.inCode

    val settingsOutdated: Boolean get() = state.value.inCode != forCode

    fun needsRestart(): Boolean {
        val next = state.value
        val restart = state.externalEdits != externalEdits && (next.focus != shown.focus || next.document !== shown.document)
        shown = next
        externalEdits = state.externalEdits
        if (restart) restarted()
        return restart
    }

    fun restarted() {
        forCode = state.value.inCode
    }
}

private val EditorValue.inCode: Boolean get() = focusedBlock is CodeBlock

internal val EditorValue.lineBreakBefore: Int
    get() = if (hasBlockBefore) 1 else 0

internal val EditorValue.keyboardText: String
    get() = "\n".repeat(lineBreakBefore) + focusedBlock.content.text

internal val EditorValue.keyboardSelection: TextRegion
    get() = (if (anchor != null) TextRegion.caret(selection.end) else selection).shiftedBy(lineBreakBefore)

internal val EditorValue.keyboardComposition: TextRegion?
    get() = composition?.shiftedBy(lineBreakBefore)

private fun TextRegion.shiftedBy(amount: Int): TextRegion = TextRegion(start + amount, end + amount)

private fun EditorInfo.configureFor(value: EditorValue) {
    val block = value.focusedBlock
    val textFlags = if (block is CodeBlock) {
        InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
    } else {
        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
    }
    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or textFlags
    imeOptions = EditorInfo.IME_ACTION_NONE or EditorInfo.IME_FLAG_NO_ENTER_ACTION or EditorInfo.IME_FLAG_NO_FULLSCREEN
    initialSelStart = value.keyboardSelection.min
    initialSelEnd = value.keyboardSelection.max
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        setInitialSurroundingText(value.keyboardText)
    }
}

private fun EditorInfo.acceptContent(mimeTypes: Set<String>) {
    if (mimeTypes.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) contentMimeTypes = mimeTypes.toTypedArray()
}

internal actual val KeyEvent.isTypedEvent: Boolean
    get() = nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN && !Character.isISOControl(nativeKeyEvent.unicodeChar)

internal actual fun Modifier.editingText(text: AnnotatedString): Modifier = this
