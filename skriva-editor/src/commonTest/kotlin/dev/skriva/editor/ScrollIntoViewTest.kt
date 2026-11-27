package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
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
            Column(Modifier.height(200.dp).verticalScroll(rememberScrollState())) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR))
            }
        }
        onNodeWithTag(EDITOR).requestFocus()
        onNodeWithText("Paragraph 30").assertIsNotDisplayed()

        runOnIdle { state.edit { it.focusAt(BlockId(30), 0) } }

        waitUntil(timeoutMillis = 3_000) { onNodeWithText("Paragraph 30").isDisplayed() }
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
            Column(Modifier.height(300.dp).verticalScroll(rememberScrollState())) {
                SkrivaEditor(state, TestEditorColors, Modifier.testTag(EDITOR), config = SkrivaConfig(extensions = listOf(tall)))
            }
        }
        onNodeWithTag(EDITOR).requestFocus()
        waitUntil(timeoutMillis = 3_000) { onNodeWithText("Caret here").isDisplayed() }

        runOnIdle { state.edit { it.deleteSurroundingText(1, 0) } }

        waitUntil(timeoutMillis = 3_000) { onNodeWithText("Caret here").isDisplayed() }
    }
}
