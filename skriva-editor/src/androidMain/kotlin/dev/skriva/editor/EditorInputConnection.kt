package dev.skriva.editor

import android.os.Bundle
import android.os.Handler
import android.text.TextUtils
import android.view.KeyEvent
import android.view.inputmethod.CompletionInfo
import android.view.inputmethod.CorrectionInfo
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import dev.skriva.core.EditorValue
import dev.skriva.core.commitText
import dev.skriva.core.deleteSurroundingText
import dev.skriva.core.deleteSurroundingTextInCodePoints
import dev.skriva.core.finishComposingText
import dev.skriva.core.focusedBlock
import dev.skriva.core.moveCaretLeft
import dev.skriva.core.moveCaretRight
import dev.skriva.core.setComposingRegion
import dev.skriva.core.setComposingText
import dev.skriva.core.setSelection

internal class EditorInputConnection(private val state: SkrivaEditorState) : InputConnection {

    private var batchDepth = 0

    private val value: EditorValue get() = state.value
    private val text: String get() = value.focusedBlock.content.text

    private fun edit(transform: (EditorValue) -> EditorValue): Boolean {
        state.editFromInput(transform)
        return true
    }

    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence {
        val end = value.selection.min.coerceIn(0, text.length)
        return text.substring((end - n).coerceAtLeast(0), end)
    }

    override fun getTextAfterCursor(n: Int, flags: Int): CharSequence {
        val start = value.selection.max.coerceIn(0, text.length)
        return text.substring(start, (start + n).coerceAtMost(text.length))
    }

    override fun getSelectedText(flags: Int): CharSequence? =
        value.selection.takeUnless { it.collapsed }?.let { text.substring(it.min, it.max) }

    override fun getCursorCapsMode(reqModes: Int): Int = TextUtils.getCapsMode(text, value.selection.min, reqModes)

    override fun getExtractedText(request: ExtractedTextRequest?, flags: Int): ExtractedText =
        ExtractedText().also {
            it.text = text
            it.startOffset = 0
            it.partialStartOffset = -1
            it.partialEndOffset = -1
            it.selectionStart = value.selection.start
            it.selectionEnd = value.selection.end
        }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) =
        edit { it.deleteSurroundingText(beforeLength, afterLength) }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) =
        edit { it.deleteSurroundingTextInCodePoints(beforeLength, afterLength) }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int) =
        edit { it.setComposingText(text?.toString().orEmpty(), newCursorPosition) }

    override fun setComposingRegion(start: Int, end: Int) = edit { it.setComposingRegion(start, end) }

    override fun finishComposingText() = edit { it.finishComposingText() }

    override fun commitText(text: CharSequence?, newCursorPosition: Int) =
        edit { it.commitText(text?.toString().orEmpty(), newCursorPosition) }

    override fun commitCompletion(text: CompletionInfo?): Boolean =
        text?.text?.let { commitText(it, 1) } ?: false

    override fun commitCorrection(correctionInfo: CorrectionInfo?) = true

    override fun setSelection(start: Int, end: Int) = edit { it.setSelection(start, end) }

    override fun performEditorAction(editorAction: Int) = edit { it.commitText("\n") }

    override fun performContextMenuAction(id: Int): Boolean {
        when (id) {
            android.R.id.selectAll -> state.selectAll()
            android.R.id.copy -> state.copy()
            android.R.id.cut -> state.cut()
            android.R.id.paste, android.R.id.pasteAsPlainText -> state.paste()
            else -> return false
        }
        return true
    }

    override fun beginBatchEdit(): Boolean {
        batchDepth++
        return true
    }

    override fun endBatchEdit(): Boolean {
        batchDepth = (batchDepth - 1).coerceAtLeast(0)
        return batchDepth > 0
    }

    override fun sendKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DEL -> edit { it.backspace() }
            KeyEvent.KEYCODE_FORWARD_DEL -> edit { it.forwardDelete() }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> edit { it.commitText("\n") }
            KeyEvent.KEYCODE_DPAD_LEFT -> edit { it.moveCaretLeft() }
            KeyEvent.KEYCODE_DPAD_RIGHT -> edit { it.moveCaretRight() }
            else -> {
                val char = event.unicodeChar
                if (char == 0) false else edit { it.commitText(String(Character.toChars(char))) }
            }
        }
    }

    override fun clearMetaKeyStates(states: Int) = false

    override fun reportFullscreenMode(enabled: Boolean) = false

    override fun performPrivateCommand(action: String?, data: Bundle?) = false

    override fun requestCursorUpdates(cursorUpdateMode: Int) = false

    override fun getHandler(): Handler? = null

    override fun closeConnection() = Unit

    override fun commitContent(inputContentInfo: InputContentInfo, flags: Int, opts: Bundle?) = false
}
