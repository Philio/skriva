package dev.skriva.image

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class ImageBlockTest {

    private val desk = SkrivaImage("https://example.com/desk.png", alt = "A desk", width = 4, height = 3)
    private val picked = PickedImage("file:///tmp/a.jpg", "image/jpeg", 4, 3) { byteArrayOf(1) }
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    @Test
    fun GIVEN_an_image_WHEN_shown_THEN_it_reads_as_its_alt_text() = runComposeUiTest {
        show(SkrivaImages(), editorWith(desk))

        onNodeWithContentDescription("A desk").assertExists()
    }

    @Test
    fun GIVEN_an_image_without_alt_text_WHEN_shown_THEN_it_reads_as_an_image() = runComposeUiTest {
        show(SkrivaImages(), editorWith(SkrivaImage("https://example.com/desk.png")))

        onNodeWithContentDescription("Image").assertExists()
    }

    @Test
    fun GIVEN_an_image_WHEN_tapped_THEN_it_offers_to_remove_itself() = runComposeUiTest {
        val state = editorWith(desk)
        show(SkrivaImages(), state)

        onNodeWithContentDescription("A desk").performClick()
        onNodeWithContentDescription("Remove image").performClick()

        runOnIdle { assertEquals(emptyList(), state.value.document.images()) }
    }

    @Test
    fun GIVEN_an_image_that_is_uploading_WHEN_shown_THEN_it_says_so() = runComposeUiTest {
        val server = CompletableDeferred<String>()
        val images = SkrivaImages(upload = { server.await() }, scope = scope)
        val state = editorWith()
        images.add(state, picked)

        show(images, state)

        onNodeWithContentDescription("Uploading").assertExists()
    }

    @Test
    fun GIVEN_an_image_whose_upload_failed_WHEN_retry_is_tapped_THEN_it_uploads_again() = runComposeUiTest {
        var attempts = 0
        val images = SkrivaImages(upload = { if (attempts++ == 0) error("offline") else "https://cdn.example.com/a.jpg" }, scope = scope)
        val state = editorWith()
        images.add(state, picked)
        show(images, state)

        onNodeWithText("Upload failed").assertExists()
        onNodeWithText("Retry").performClick()

        waitUntil { state.value.document.images().map { it.src } == listOf("https://cdn.example.com/a.jpg") }
        onNodeWithText("Upload failed").assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_retried_upload_WHEN_the_editor_leaves_the_screen_THEN_the_upload_still_finishes() = runComposeUiTest {
        var attempts = 0
        val server = CompletableDeferred<String>()
        val images = SkrivaImages(upload = { if (attempts++ == 0) error("offline") else server.await() }, scope = scope)
        val state = editorWith()
        images.add(state, picked)
        var showing by mutableStateOf(true)
        setContent {
            if (showing) SkrivaEditor(state, TestEditorColors, config = SkrivaConfig(extensions = listOf(images)))
        }
        onNodeWithText("Retry").performClick()

        showing = false
        waitForIdle()
        server.complete("https://cdn.example.com/a.jpg")

        runOnIdle {
            assertEquals(listOf("https://cdn.example.com/a.jpg"), state.value.document.images().map { it.src })
            assertNull(images.uploadOf("https://cdn.example.com/a.jpg"))
        }
    }

    @Test
    fun GIVEN_an_image_whose_upload_failed_WHEN_remove_is_tapped_THEN_the_image_goes() = runComposeUiTest {
        val images = SkrivaImages(upload = { error("offline") }, scope = scope)
        val state = editorWith()
        images.add(state, picked)
        show(images, state)

        onNodeWithText("Remove").performClick()

        runOnIdle { assertEquals(emptyList(), state.value.document.images()) }
    }

    @OptIn(SkrivaInternalApi::class)
    @Test
    fun GIVEN_an_image_WHEN_shown_read_only_THEN_tapping_it_offers_no_remove_button() = runComposeUiTest {
        val document = Document(listOf(CustomBlock(BlockId(10), SkrivaImage.Type, desk.attrs)))
        setContent {
            SkrivaBlocks(document, TestEditorColors, config = SkrivaConfig(extensions = listOf(SkrivaImages())))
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
