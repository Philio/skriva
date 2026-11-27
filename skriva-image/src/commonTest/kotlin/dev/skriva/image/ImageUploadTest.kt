package dev.skriva.image

import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.core.customBlocks
import dev.skriva.core.removeCustomBlock
import dev.skriva.editor.SkrivaEditorState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageUploadTest {

    private val local = "file:///tmp/a.jpg"
    private val remote = "https://cdn.example.com/a.jpg"
    private val picked = PickedImage(local, "image/jpeg", 4, 3) { byteArrayOf(1) }
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("AB")))), BlockId(1), TextRegion.caret(1)))

    private val sources: List<String> get() = state.value.document.images().map { it.src }

    @Test
    fun GIVEN_a_picked_image_WHEN_added_THEN_it_shows_at_the_caret_while_it_uploads() {
        val server = CompletableDeferred<String>()
        val images = SkrivaImages(upload = { server.await() }, scope = scope)

        images.add(state, picked)

        assertEquals(listOf(SkrivaImage(local, width = 4, height = 3)), state.value.document.images())
        assertEquals(ImageUpload.Uploading, images.uploadOf(local))
        assertTrue(images.isUploading)
    }

    @Test
    fun GIVEN_an_upload_in_progress_WHEN_it_finishes_THEN_the_image_uses_the_uploaded_address_and_one_undo_removes_it() {
        val server = CompletableDeferred<String>()
        val images = SkrivaImages(upload = { server.await() }, scope = scope)
        images.add(state, picked)

        server.complete(remote)

        assertEquals(listOf(remote), sources)
        assertNull(images.uploadOf(local))
        assertFalse(images.isUploading)
        state.undo()
        assertEquals(emptyList(), sources)
        state.redo()
        assertEquals(listOf(remote), sources)
    }

    @Test
    fun GIVEN_an_upload_that_fails_WHEN_retried_THEN_the_image_uploads() {
        var attempts = 0
        val images = SkrivaImages(upload = { if (attempts++ == 0) error("offline") else remote }, scope = scope)
        images.add(state, picked)
        assertEquals(ImageUpload.Failed, images.uploadOf(local))

        images.retry(state, local)

        assertEquals(listOf(remote), sources)
        assertNull(images.uploadOf(local))
    }

    @Test
    fun GIVEN_no_upload_function_WHEN_an_image_is_added_THEN_it_keeps_the_local_file() {
        val images = SkrivaImages(scope = scope)

        images.add(state, picked)

        assertEquals(listOf(local), sources)
        assertNull(images.uploadOf(local))
    }

    @Test
    fun GIVEN_an_image_removed_while_uploading_WHEN_the_upload_finishes_THEN_undo_brings_it_back_uploaded() {
        val server = CompletableDeferred<String>()
        val images = SkrivaImages(upload = { server.await() }, scope = scope)
        images.add(state, picked)
        state.edit { it.removeCustomBlock(it.document.customBlocks().single().id) }

        server.complete(remote)
        state.undo()

        assertEquals(listOf(remote), sources)
    }
}
