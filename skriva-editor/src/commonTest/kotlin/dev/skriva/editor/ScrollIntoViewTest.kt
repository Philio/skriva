package dev.skriva.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.deleteSurroundingText
import dev.skriva.core.focusAt
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScrollIntoViewTest {

    @Test
    fun GIVEN_a_long_document_in_a_short_scrolling_area_WHEN_the_caret_moves_to_the_last_paragraph_THEN_it_scrolls_into_view() = runComposeUiTest {
        val paragraphs = (1L..30L).map { paragraph(it, "Paragraph $it") }
        val state = SkrivaEditorState(valueOf(*paragraphs.toTypedArray()))
        setContent {
            SkrivaEditor(state, TestEditorColors, Modifier.height(200.dp).testTag(EDITOR))
        }
        onNodeWithTag(EDITOR).requestFocus()
        onNodeWithText("Paragraph 30").assertDoesNotExist()

        runOnIdle { state.edit { it.focusAt(BlockId(30), 0) } }

        waitUntil(timeoutMillis = 3_000) { showsInsideEditor(text = "Paragraph 30") }
    }

    @Test
    fun GIVEN_a_tall_block_above_the_caret_WHEN_it_is_deleted_THEN_the_caret_stays_in_view() = runComposeUiTest {
        val tall = object : SkrivaExtension {
            override val blocks = listOf(SkrivaBlockType("tall") { Spacer(Modifier.height(1000.dp)) })
        }
        val state = SkrivaEditorState(
            valueOf(CustomBlock(BlockId(1), "tall"), paragraph(2, "Caret here"), CustomBlock(BlockId(3), "tall"), focus = 2),
        )
        setContent {
            SkrivaEditor(state, TestEditorColors, Modifier.height(300.dp).testTag(EDITOR), config = SkrivaConfig(extensions = listOf(tall)))
        }
        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 3_000) { showsInsideEditor(text = "Caret here") }

        runOnIdle { state.edit { it.deleteSurroundingText(1, 0) } }

        waitUntil(timeoutMillis = 3_000) { showsInsideEditor(text = "Caret here") }
    }

    private fun ComposeUiTest.showsInsideEditor(text: String): Boolean {
        val node = onAllNodesWithText(text).fetchSemanticsNodes().firstOrNull() ?: return false
        val bounds = Rect(offset = node.positionInRoot, size = node.size.toSize())
        val editor = onNodeWithTag(EDITOR).fetchSemanticsNode().boundsInRoot
        return bounds.top >= editor.top && bounds.bottom <= editor.bottom
    }
}
