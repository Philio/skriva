package dev.skriva.image

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.core.customBlocks
import dev.skriva.core.removeCustomBlock
import dev.skriva.editor.SkrivaConfig
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaEditorState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ImageUploadTest {

    private val local = "file:///tmp/a.jpg"
    private val remote = "https://cdn.example.com/a.jpg"
    private val picked = PickedImage(local, "image/jpeg", 4, 3) { byteArrayOf(1) }
    private val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("AB")))), BlockId(1), TextRegion.caret(1)))

    private val sources: List<String> get() = state.value.document.images().map { it.src }

    @Test
    fun GIVEN_a_picked_image_WHEN_added_THEN_it_shows_at_the_caret_and_the_app_is_asked_to_upload_it() {
        val asked = mutableListOf<PickedImage>()
        val images = SkrivaImages(onImagePicked = { asked += it })

        images.add(state, picked)

        assertEquals(listOf(SkrivaImage(local, width = 4, height = 3)), state.value.document.images())
        assertEquals(listOf(picked), asked)
    }

    @Test
    fun GIVEN_no_upload_handler_WHEN_an_image_is_added_THEN_it_keeps_the_local_file() {
        SkrivaImages().add(state, picked)

        assertEquals(listOf(local), sources)
    }

    @Test
    fun GIVEN_the_app_says_an_upload_finished_WHEN_the_editor_shows_THEN_the_image_uses_the_uploaded_address_and_one_undo_removes_it() = runComposeUiTest {
        SkrivaImages().add(state, picked)
        var uploads by mutableStateOf<Map<String, ImageUpload>>(mapOf(local to ImageUpload.Uploading))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors, config = SkrivaConfig(extensions = listOf(SkrivaImages(uploads = uploads, labels = TestImageLabels)))) }

        runOnIdle { uploads = mapOf(local to ImageUpload.Uploaded(remote)) }

        runOnIdle {
            assertEquals(listOf(remote), sources)
            state.undo()
            assertEquals(emptyList(), sources)
            state.redo()
            assertEquals(listOf(remote), sources)
        }
    }

    @Test
    fun GIVEN_an_image_removed_while_uploading_WHEN_the_upload_finishes_THEN_undo_brings_it_back_uploaded() = runComposeUiTest {
        SkrivaImages().add(state, picked)
        state.edit { it.removeCustomBlock(it.document.customBlocks().single().id) }
        var uploads by mutableStateOf<Map<String, ImageUpload>>(mapOf(local to ImageUpload.Uploading))
        setContent { SkrivaEditor(state = state, colors = TestEditorColors, config = SkrivaConfig(extensions = listOf(SkrivaImages(uploads = uploads, labels = TestImageLabels)))) }

        runOnIdle { uploads = mapOf(local to ImageUpload.Uploaded(remote)) }
        runOnIdle { state.undo() }

        runOnIdle { assertEquals(listOf(remote), sources) }
    }
}
