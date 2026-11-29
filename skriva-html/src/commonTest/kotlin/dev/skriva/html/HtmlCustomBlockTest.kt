package dev.skriva.html

import dev.skriva.core.CustomBlock
import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlCustomBlockTest {

    private val imageRule = object : HtmlBlockRule {
        override val type = "image"
        override val tags = setOf("img")
        override fun write(attrs: Map<String, String>) = HtmlElement("img", attrs)
        override fun read(element: HtmlElement) = element.attributes.filterKeys { it == "src" || it == "alt" }.takeIf { "src" in it }
    }

    @Test
    fun `GIVEN a custom block without a rule WHEN written THEN it becomes an empty div carrying its type and attributes`() {
        val html = SkrivaHtml.write(document(custom("embed", "videoId" to "a\"b")))

        assertEquals("""<div data-type="embed" data-video-id="a&quot;b"></div>""", html)
    }

    @Test
    fun `GIVEN a custom block whose attribute name holds markup WHEN written THEN that attribute is left out`() {
        val html = SkrivaHtml.write(document(custom("embed", "x onmouseover=alert(1) y" to "v", "videoId" to "a")))

        assertEquals("""<div data-type="embed" data-video-id="a"></div>""", html)
    }

    @Test
    fun `GIVEN a rule that writes an attribute name holding markup WHEN written THEN that attribute is left out`() {
        val html = SkrivaHtml.write(document(custom("image", "src" to "a.png", "x onerror=alert(1) y" to "v")), listOf(imageRule))

        assertEquals("""<img src="a.png">""", html)
    }

    @Test
    fun `GIVEN the div written for a custom block WHEN read THEN the custom block comes back`() {
        val html = """<div data-type="embed" data-video-id="a&quot;b"></div>"""

        val block = SkrivaHtml.read(html).blocks.single()

        assertEquals(CustomBlock(block.id, "embed", mapOf("videoId" to "a\"b")), block)
    }

    @Test
    fun `GIVEN a div with a data type and content WHEN read THEN the content is kept as text`() {
        assertEquals("<p>Hi</p>", SkrivaHtml.write(SkrivaHtml.read("""<div data-type="section"><p>Hi</p></div>""")))
    }

    @Test
    fun `GIVEN a rule for a custom block WHEN written THEN the rule's element is used`() {
        val html = SkrivaHtml.write(document(paragraph("A"), custom("image", "src" to "a.png", "alt" to "A")), listOf(imageRule))

        assertEquals("""<p>A</p><img src="a.png" alt="A">""", html)
    }

    @Test
    fun `GIVEN an element a rule reads WHEN it sits inside a paragraph THEN the paragraph splits around the custom block`() {
        val read = SkrivaHtml.read("""<p>Before<img src="a.png">After</p>""", rules = listOf(imageRule))

        assertEquals("""<p>Before</p><img src="a.png"><p>After</p>""", SkrivaHtml.write(read, listOf(imageRule)))
    }

    @Test
    fun `GIVEN an element a rule declines WHEN read THEN it is skipped`() {
        val read = SkrivaHtml.read("""<p>Before<img alt="x">After</p>""", rules = listOf(imageRule))

        assertEquals("<p>BeforeAfter</p>", SkrivaHtml.write(read, listOf(imageRule)))
    }
}
