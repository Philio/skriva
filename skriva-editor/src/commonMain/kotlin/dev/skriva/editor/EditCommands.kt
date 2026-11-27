package dev.skriva.editor

import androidx.compose.ui.text.input.BackspaceCommand
import androidx.compose.ui.text.input.CommitTextCommand
import androidx.compose.ui.text.input.DeleteAllCommand
import androidx.compose.ui.text.input.DeleteSurroundingTextCommand
import androidx.compose.ui.text.input.DeleteSurroundingTextInCodePointsCommand
import androidx.compose.ui.text.input.EditCommand
import androidx.compose.ui.text.input.FinishComposingTextCommand
import androidx.compose.ui.text.input.MoveCursorCommand
import androidx.compose.ui.text.input.SetComposingRegionCommand
import androidx.compose.ui.text.input.SetComposingTextCommand
import androidx.compose.ui.text.input.SetSelectionCommand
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
import kotlin.math.absoluteValue

internal fun EditorValue.apply(commands: List<EditCommand>): EditorValue =
    commands.fold(this) { value, command -> value.apply(command) }

internal fun EditorValue.backspace(): EditorValue = when {
    composition != null || !selection.collapsed -> commitText("")
    else -> deleteSurroundingTextInCodePoints(1, 0)
}

internal fun EditorValue.forwardDelete(): EditorValue = when {
    !selection.collapsed -> commitText("")
    else -> deleteSurroundingTextInCodePoints(0, 1)
}

private fun EditorValue.apply(command: EditCommand): EditorValue = when (command) {
    is CommitTextCommand -> commitText(command.text, command.newCursorPosition)
    is SetComposingTextCommand -> setComposingText(command.text, command.newCursorPosition)
    is SetComposingRegionCommand -> setComposingRegion(command.start, command.end)
    is FinishComposingTextCommand -> finishComposingText()
    is DeleteSurroundingTextCommand -> deleteSurroundingText(command.lengthBeforeCursor, command.lengthAfterCursor)
    is DeleteSurroundingTextInCodePointsCommand ->
        deleteSurroundingTextInCodePoints(command.lengthBeforeCursor, command.lengthAfterCursor)
    is SetSelectionCommand -> setSelection(command.start, command.end)
    is BackspaceCommand -> backspace()
    is MoveCursorCommand -> moveCursor(command.amount)
    is DeleteAllCommand -> setSelection(0, focusedBlock.content.length).commitText("")
    else -> this
}

private fun EditorValue.moveCursor(amount: Int): EditorValue =
    (1..amount.absoluteValue).fold(this) { value, _ ->
        if (amount < 0) value.moveCaretLeft() else value.moveCaretRight()
    }
