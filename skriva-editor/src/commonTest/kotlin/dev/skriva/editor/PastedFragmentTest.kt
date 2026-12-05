package dev.skriva.editor

import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.Fragment
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.LinkSchemes
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.HtmlElement
import dev.skriva.html.SkrivaHtml
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PastedFragmentTest {

    @Test
    fun GIVEN_HTML_from_another_app_WHEN_pasted_THEN_its_formatting_is_used() {
        val fragment = pastedFragment(ClipContents("Hello world", "<p>Hello <b>world</b></p>"), remembered = null, fonts = emptySet())

        assertEquals("<p>Hello <strong>world</strong></p>", fragment?.html())
    }

    @Test
    fun GIVEN_link_schemes_WHEN_HTML_with_links_is_pasted_THEN_only_links_with_those_schemes_keep_their_link() {
        val html = """<p><a href="notes://1">a</a> <a href="intent://scan">b</a></p>"""

        val fragment = pastedFragment(contents = ClipContents("a b", html), remembered = null, fonts = emptySet(), linkSchemes = setOf("notes"))

        val paragraph = fragment?.blocks?.single() as Paragraph
        assertEquals(listOf("notes://1"), paragraph.content.marks.map { (it.mark as Mark.Link).href })
    }

    @Test
    fun GIVEN_the_clipboard_still_holding_the_last_copy_WHEN_pasted_THEN_the_copied_blocks_are_used() {
        val copied = Fragment(listOf(Heading(BlockId(1), 1, InlineContent("Title"))))

        val fragment = pastedFragment(ClipContents("Title", "<h1>Title</h1>"), remembered = ClipContents("Title", "<h1>Title</h1>") to copied, fonts = emptySet())

        assertEquals(copied, fragment)
    }

    @Test
    fun GIVEN_the_last_copy_holds_a_link_with_another_scheme_WHEN_pasted_THEN_the_link_is_dropped() {
        val linked = Paragraph(BlockId(1), InlineContent("Run", listOf(MarkRange(0, 3, Mark.Link(href = "javascript:alert(1)")))))
        val copied = ClipContents("Run", "<p>Run</p>")

        val fragment = pastedFragment(contents = copied, remembered = copied to Fragment(listOf(linked)), fonts = emptySet(), linkSchemes = LinkSchemes.Default)

        assertEquals(Fragment(listOf(Paragraph(BlockId(1), InlineContent("Run")))), fragment)
    }

    @Test
    fun GIVEN_the_same_text_copied_from_another_app_WHEN_pasted_THEN_the_other_apps_text_is_used() {
        val copied = Fragment(listOf(Heading(BlockId(1), 1, InlineContent("Title"))))

        val fragment = pastedFragment(ClipContents("Title", null), remembered = ClipContents("Title", "<h1>Title</h1>") to copied, fonts = emptySet())

        assertEquals("<p>Title</p>", fragment?.html())
    }

    @Test
    fun GIVEN_only_plain_text_WHEN_pasted_THEN_each_line_is_a_paragraph() {
        val fragment = pastedFragment(ClipContents("One\nTwo", null), remembered = null, fonts = emptySet())

        assertEquals("<p>One</p><p>Two</p>", fragment?.html())
    }

    @Test
    fun GIVEN_HTML_without_any_text_WHEN_pasted_THEN_the_plain_text_is_used() {
        val fragment = pastedFragment(ClipContents("caption", """<img src="x.png">"""), remembered = null, fonts = emptySet())

        assertEquals("<p>caption</p>", fragment?.html())
    }

    @Test
    fun GIVEN_black_text_from_another_app_WHEN_pasted_THEN_it_takes_the_editors_text_colour() {
        val fragment = pastedFragment(ClipContents("ab", """<p><span style="color: #000000">a</span>b</p>"""), remembered = null, fonts = emptySet())

        assertEquals("<p>ab</p>", fragment?.html())
    }

    @Test
    fun GIVEN_the_editor_fonts_WHEN_HTML_is_pasted_THEN_fonts_the_editor_knows_are_kept() {
        val html = """<p><span style="font-family: typewriter">a</span><span style="font-family: Arial">b</span></p>"""

        val fragment = pastedFragment(ClipContents("ab", html), remembered = null, fonts = setOf("typewriter"))

        assertEquals("""<p><span style="font-family: typewriter">a</span>b</p>""", fragment?.html())
    }

    @Test
    fun GIVEN_HTML_holding_only_a_custom_block_WHEN_pasted_THEN_the_custom_block_is_used() {
        val html = """<div data-type="poll" data-id="7"></div>"""

        val fragment = pastedFragment(ClipContents(null, html), remembered = null, fonts = emptySet())

        assertEquals(html, fragment?.html())
    }

    @Test
    fun GIVEN_an_image_an_extension_reads_WHEN_pasted_THEN_it_arrives_as_the_extension_block() {
        val fragment = pastedFragment(ClipContents("caption", """<img src="x.png">"""), remembered = null, fonts = emptySet(), rules = listOf(imageRule))

        assertEquals("""<img src="x.png">""", fragment?.html(listOf(imageRule)))
    }

    @Test
    fun GIVEN_an_empty_clipboard_WHEN_pasted_THEN_there_is_nothing_to_paste() {
        assertNull(pastedFragment(ClipContents(null, null), remembered = null, fonts = emptySet()))
    }

    private val imageRule = object : HtmlBlockRule {
        override val type = "image"
        override val tags = setOf("img")
        override fun write(attrs: Map<String, String>) = HtmlElement("img", attrs)
        override fun read(element: HtmlElement) = element.attributes.takeIf { "src" in it }
    }

    private fun Fragment.html(rules: List<HtmlBlockRule> = emptyList()) = SkrivaHtml.write(Document(blocks), rules)
}
