package dev.skriva.image

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaPastedContent
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ImagePasteTest {

    private val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("AB")))), BlockId(1), TextRegion.caret(1)))
    private val asked = mutableListOf<PickedImage>()
    private val images = SkrivaImages(onImagePicked = { asked += it })

    @Test
    fun GIVEN_image_blocks_WHEN_asked_what_they_take_from_the_clipboard_THEN_it_is_images_of_any_type() {
        assertEquals(listOf(setOf("image/*")), images.pastes.map { it.mimeTypes })
    }

    @Test
    fun GIVEN_a_photo_stored_sideways_WHEN_pasted_THEN_it_shows_upright_at_the_caret_and_the_app_is_asked_to_upload_it() = runComposeUiTest {
        lateinit var paste: suspend (SkrivaPastedContent) -> Unit
        setContent { paste = images.pastes.single().rememberAction(state) }

        paste(SkrivaPastedContent(mimeType = "image/jpeg") { SidewaysPhoto })

        val image = state.value.document.images().single()
        assertEquals(2 to 4, image.width to image.height)
        assertTrue(image.src.startsWith("file://"))
        assertEquals(listOf(image.src), asked.map { it.uri })
        assertTrue(asked.single().bytes().isNotEmpty())
    }

    @Test
    fun GIVEN_content_that_is_not_an_image_WHEN_pasted_THEN_nothing_is_added_or_uploaded() = runComposeUiTest {
        lateinit var paste: suspend (SkrivaPastedContent) -> Unit
        setContent { paste = images.pastes.single().rememberAction(state) }

        paste(SkrivaPastedContent(mimeType = "image/png") { "not a picture".encodeToByteArray() })

        assertEquals(emptyList(), state.value.document.images())
        assertEquals(emptyList(), asked)
    }

    @Test
    fun GIVEN_content_that_cannot_be_read_WHEN_pasted_THEN_nothing_is_added_or_uploaded() = runComposeUiTest {
        lateinit var paste: suspend (SkrivaPastedContent) -> Unit
        setContent { paste = images.pastes.single().rememberAction(state) }

        paste(SkrivaPastedContent(mimeType = "image/png") { null })

        assertEquals(emptyList(), state.value.document.images())
        assertEquals(emptyList(), asked)
    }

    private companion object {
        val SidewaysPhoto = Base64.decode(
            "/9j/4AAQSkZJRgABAQAAAQABAAD/4QAiRXhpZgAATU0AKgAAAAgAAQESAAMAAAABAAYAAAAAAAD/2wBDABALDA4MChAODQ4SERATGCgaGBYWGDEjJR0oOjM9PDkzODdASFxOQERXRTc4" +
                "UG1RV19iZ2hnPk1xeXBkeFxlZ2P/2wBDARESEhgVGC8aGi9jQjhCY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2P/wAARCAACAAQDASIAAhEB" +
                "AxEB/8QAFQABAQAAAAAAAAAAAAAAAAAAAAX/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/8QAFQEBAQAAAAAAAAAAAAAAAAAABQb/xAAUEQEAAAAAAAAAAAAAAAAAAAAA/9oADAMBAAIRAxEA" +
                "PwCKALXj/9k=",
        )
    }
}
