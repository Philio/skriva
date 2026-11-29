package dev.skriva.image

import dev.skriva.core.BlockId
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.core.textBlocks
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.html.SkrivaHtml
import kotlin.test.Test
import kotlin.test.assertEquals

class SkrivaImageTest {

    private val rules = SkrivaImages().blocks.mapNotNull { it.html }

    @Test
    fun GIVEN_an_image_WHEN_written_as_HTML_THEN_it_is_the_img_tag_TipTap_reads() {
        val image = SkrivaImage("https://example.com/a.png", alt = "A desk", width = 1200, height = 900)

        val html = SkrivaHtml.write(Document(listOf(CustomBlock(BlockId(1), SkrivaImage.Type, image.attrs))), rules)

        assertEquals("""<img src="https://example.com/a.png" alt="A desk" width="1200" height="900">""", html)
    }

    @Test
    fun GIVEN_an_image_carrying_an_event_handler_WHEN_written_as_HTML_THEN_only_image_attributes_are_written() {
        val image = SkrivaImage("https://example.com/a.png", alt = "A desk")

        val html = SkrivaHtml.write(Document(listOf(CustomBlock(BlockId(1), SkrivaImage.Type, image.attrs + ("onerror" to "alert(1)")))), rules)

        assertEquals("""<img src="https://example.com/a.png" alt="A desk">""", html)
    }

    @Test
    fun GIVEN_an_img_tag_from_a_web_page_WHEN_read_THEN_it_becomes_an_image() {
        val html = """<p>Look<img class="hero" src="https://example.com/a.png" alt="A desk" title="Desk" width="10" height="5">here</p>"""

        val document = SkrivaHtml.read(html, rules = rules)

        assertEquals(listOf(SkrivaImage("https://example.com/a.png", "A desk", "Desk", 10, 5)), document.images())
        assertEquals(listOf("Look", "here"), document.textBlocks().map { it.content.text })
    }

    @Test
    fun GIVEN_img_tags_without_a_web_address_WHEN_read_THEN_they_are_skipped() {
        val html = """<img src="javascript:alert(1)"><img src="data:image/png;base64,AAAA"><img alt="none"><p>Text</p>"""

        assertEquals(emptyList(), SkrivaHtml.read(html, rules = rules).images())
    }

    @Test
    fun GIVEN_images_Skriva_picked_on_each_platform_WHEN_written_and_read_back_THEN_they_keep_their_files() {
        val picked = listOf(
            SkrivaImage("file:///data/user/0/dev.skriva.demo/cache/skriva-images/0b6f1c2e-5d4a-4f7b-9a51-3c2d1e0f9a8b.jpg", width = 4, height = 3),
            SkrivaImage("file:///Users/me/Library/Developer/tmp/skriva-images/0B6F1C2E-5D4A-4F7B-9A51-3C2D1E0F9A8B.jpg", width = 4, height = 3),
        )
        val document = Document(picked.mapIndexed { index, image -> CustomBlock(BlockId(index + 1L), SkrivaImage.Type, image.attrs) })

        val read = SkrivaHtml.read(SkrivaHtml.write(document, rules), rules = rules)

        assertEquals(picked, read.images())
    }

    @Test
    fun GIVEN_local_files_Skriva_did_not_pick_WHEN_read_THEN_they_are_skipped() {
        val html = """<img src="file:///etc/secret.png">""" +
            """<img src="file:///data/skriva-images/../secret/a.jpg">""" +
            """<img src="file:///data/skriva-images/a.jpg?x=1">"""

        assertEquals(emptyList(), SkrivaHtml.read(html, rules = rules).images())
    }

    @Test
    fun GIVEN_an_img_tag_with_odd_sizes_WHEN_read_THEN_only_whole_numbers_are_kept() {
        val document = SkrivaHtml.read("""<img src="https://example.com/a.png" width="50%" height="20">""", rules = rules)

        assertEquals(listOf(SkrivaImage("https://example.com/a.png", height = 20)), document.images())
    }

    @Test
    fun GIVEN_a_document_with_other_custom_blocks_WHEN_its_images_are_listed_THEN_only_images_come_back() {
        val document = Document(
            listOf(
                CustomBlock(BlockId(1), "poll", mapOf("src" to "x")),
                CustomBlock(BlockId(2), SkrivaImage.Type, mapOf("src" to "a.png")),
            ),
        )

        assertEquals(listOf(SkrivaImage("a.png")), document.images())
    }

    @Test
    fun GIVEN_a_caret_inside_a_paragraph_WHEN_an_image_is_inserted_THEN_the_paragraph_splits_around_it() {
        val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("AB")))), BlockId(1), TextRegion.caret(1)))

        state.insertImage(SkrivaImage("a.png", alt = "A"))

        assertEquals(listOf(SkrivaImage("a.png", alt = "A")), state.value.document.images())
        assertEquals(listOf("A", "B"), state.value.document.textBlocks().map { it.content.text })
    }
}
