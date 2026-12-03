package dev.skriva.editor

import android.content.ContentResolver
import android.os.Build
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
import dev.skriva.core.hasBlockBefore
import dev.skriva.core.moveCaretLeft
import dev.skriva.core.moveCaretRight
import dev.skriva.core.setComposingRegion
import dev.skriva.core.setComposingText
import dev.skriva.core.setSelection

internal class EditorInputConnection(
    private val state: SkrivaEditorState,
    private val resolver: ContentResolver,
) : InputConnection {

    private var batchDepth = 0

    private val value: EditorValue get() = state.value

    private fun edit(transform: (EditorValue) -> EditorValue): Boolean {
        state.editFromInput(transform)
        return true
    }

    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence {
        val value = value
        val text = value.keyboardText
        val end = value.keyboardSelection.min.coerceIn(0, text.length)
        return text.substring((end - n).coerceAtLeast(0), end)
    }

    override fun getTextAfterCursor(n: Int, flags: Int): CharSequence {
        val value = value
        val text = value.keyboardText
        val start = value.keyboardSelection.max.coerceIn(0, text.length)
        return text.substring(start, (start + n).coerceAtMost(text.length))
    }

    override fun getSelectedText(flags: Int): CharSequence? {
        val value = value
        return value.keyboardSelection.takeUnless { it.collapsed }?.let { value.keyboardText.substring(it.min, it.max) }
    }

    override fun getCursorCapsMode(reqModes: Int): Int {
        val value = value
        return TextUtils.getCapsMode(value.keyboardText, value.keyboardSelection.min, reqModes)
    }

    override fun getExtractedText(request: ExtractedTextRequest?, flags: Int): ExtractedText {
        val value = value
        return ExtractedText().also {
            it.text = value.keyboardText
            it.startOffset = 0
            it.partialStartOffset = -1
            it.partialEndOffset = -1
            it.selectionStart = value.keyboardSelection.start
            it.selectionEnd = value.keyboardSelection.end
        }
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) = edit {
        it.deleteAcrossLineBreak(beforeLength, it.selection.min) { before -> deleteSurroundingText(before, afterLength) }
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) = edit {
        val inBlock = it.focusedBlock.content.text.codePointCount(0, it.selection.min)
        it.deleteAcrossLineBreak(beforeLength, inBlock) { before -> deleteSurroundingTextInCodePoints(before, afterLength) }
    }

    private fun EditorValue.deleteAcrossLineBreak(before: Int, inBlock: Int, delete: EditorValue.(Int) -> EditorValue): EditorValue =
        if (anchor == null && before > inBlock && hasBlockBefore) delete(inBlock).deleteSurroundingText(1, 0) else delete(before)

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int) =
        edit { it.setComposingText(text?.toString().orEmpty(), newCursorPosition) }

    override fun setComposingRegion(start: Int, end: Int) = edit { it.setComposingRegion(start - it.lineBreakBefore, end - it.lineBreakBefore) }

    override fun finishComposingText() = edit { it.finishComposingText() }

    override fun commitText(text: CharSequence?, newCursorPosition: Int) =
        edit { it.commitText(text?.toString().orEmpty(), newCursorPosition) }

    override fun commitCompletion(text: CompletionInfo?): Boolean =
        text?.text?.let { commitText(it, 1) } ?: false

    override fun commitCorrection(correctionInfo: CorrectionInfo?) = true

    override fun setSelection(start: Int, end: Int) = edit { it.setSelection(start - it.lineBreakBefore, end - it.lineBreakBefore) }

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

    override fun commitContent(inputContentInfo: InputContentInfo, flags: Int, opts: Bundle?): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val clipboard = state.clipboard ?: return false
        val description = inputContentInfo.description
        val mimeType = (0 until description.mimeTypeCount).map(description::getMimeType).firstOrNull(clipboard::accepts) ?: return false
        val granted = flags and InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION != 0
        if (granted) {
            try {
                inputContentInfo.requestPermission()
            } catch (e: Exception) {
                return false
            }
        }
        val release = { if (granted) inputContentInfo.releasePermission() }
        val accepted = clipboard.receive(content = resolver.pastedContent(uri = inputContentInfo.contentUri, mimeType = mimeType), onDone = release)
        if (!accepted) release()
        return accepted
    }
}
