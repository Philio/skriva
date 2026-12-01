package dev.skriva.image

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.editor.SkrivaConfig
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaBlocks
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaInternalApi
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ImageBlockTest {

    private val desk = SkrivaImage("https://example.com/desk.png", alt = "A desk", width = 4, height = 3)
    private val local = "file:///tmp/a.jpg"

    @Test
    fun GIVEN_an_image_WHEN_shown_THEN_it_reads_as_its_alt_text() = runComposeUiTest {
        show(SkrivaImages(labels = TestImageLabels), editorWith(desk))

        onNodeWithContentDescription("A desk").assertExists()
    }

    @Test
    fun GIVEN_an_image_without_alt_text_WHEN_shown_THEN_it_reads_as_an_image() = runComposeUiTest {
        show(SkrivaImages(labels = TestImageLabels), editorWith(SkrivaImage("https://example.com/desk.png")))

        onNodeWithContentDescription("Image").assertExists()
    }

    @Test
    fun GIVEN_an_image_WHEN_tapped_THEN_it_offers_to_remove_itself() = runComposeUiTest {
        val state = editorWith(desk)
        show(SkrivaImages(labels = TestImageLabels), state)

        onNodeWithContentDescription("A desk").performClick()
        onNodeWithContentDescription("Remove image").performClick()

        runOnIdle { assertEquals(emptyList(), state.value.document.images()) }
    }

    @Test
    fun GIVEN_an_image_that_is_uploading_WHEN_shown_THEN_it_says_so() = runComposeUiTest {
        val state = editorWith(SkrivaImage(local))

        show(SkrivaImages(uploads = mapOf(local to ImageUpload.Uploading), labels = TestImageLabels), state)

        onNodeWithContentDescription("Uploading").assertExists()
    }

    @Test
    fun GIVEN_an_image_whose_upload_failed_WHEN_retry_is_tapped_THEN_the_app_is_asked_to_retry_it() = runComposeUiTest {
        val retried = mutableListOf<String>()
        val state = editorWith(SkrivaImage(local))
        show(SkrivaImages(uploads = mapOf(local to ImageUpload.Failed), onRetry = { retried += it }, labels = TestImageLabels), state)

        onNodeWithText("Upload failed").assertExists()
        onNodeWithText("Retry").performClick()

        runOnIdle { assertEquals(listOf(local), retried) }
    }

    @Test
    fun GIVEN_an_image_whose_upload_failed_and_no_retry_handler_WHEN_shown_THEN_only_remove_is_offered() = runComposeUiTest {
        val state = editorWith(SkrivaImage(local))

        show(SkrivaImages(uploads = mapOf(local to ImageUpload.Failed), labels = TestImageLabels), state)

        onNodeWithText("Remove").assertExists()
        onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun GIVEN_an_image_whose_upload_failed_WHEN_remove_is_tapped_THEN_the_image_goes() = runComposeUiTest {
        val state = editorWith(SkrivaImage(local))
        show(SkrivaImages(uploads = mapOf(local to ImageUpload.Failed), labels = TestImageLabels), state)

        onNodeWithText("Remove").performClick()

        runOnIdle { assertEquals(emptyList(), state.value.document.images()) }
    }

    @OptIn(SkrivaInternalApi::class)
    @Test
    fun GIVEN_an_image_WHEN_shown_read_only_THEN_tapping_it_offers_no_remove_button() = runComposeUiTest {
        val document = Document(listOf(CustomBlock(BlockId(10), SkrivaImage.Type, desk.attrs)))
        setContent {
            SkrivaBlocks(document, TestEditorColors, config = SkrivaConfig(extensions = listOf(SkrivaImages(labels = TestImageLabels))))
        }

        onNodeWithContentDescription("A desk").performClick()

        onNodeWithContentDescription("Remove image").assertDoesNotExist()
    }

    private fun editorWith(vararg images: SkrivaImage): SkrivaEditorState {
        val blocks = images.mapIndexed { index, image -> CustomBlock(BlockId(index + 10L), SkrivaImage.Type, image.attrs) } +
            Paragraph(BlockId(1), InlineContent("After"))
        return SkrivaEditorState(EditorValue(Document(blocks), BlockId(1), TextRegion.caret(0)))
    }

    private fun ComposeUiTest.show(images: SkrivaImages, state: SkrivaEditorState) {
        setContent {
            SkrivaEditor(state, TestEditorColors, config = SkrivaConfig(extensions = listOf(images)))
        }
    }
}
