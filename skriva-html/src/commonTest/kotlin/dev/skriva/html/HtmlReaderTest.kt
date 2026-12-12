package dev.skriva.html

import dev.skriva.core.Mark
import dev.skriva.core.Paragraph
import dev.skriva.core.TextAlign
import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlReaderTest {

    @Test
    fun `GIVEN simple formatted HTML WHEN read THEN headings paragraphs and marks come through`() {
        assertReads(
            "<h2>Title</h2><p>Hello <strong>bold</strong> and <em>it</em></p>",
            "<h2>Title</h2><p>Hello <b>bold</b> and <i>it</i></p>",
        )
    }

    @Test
    fun `GIVEN a document Skriva wrote WHEN read back THEN it is unchanged`() {
        val document = document(
            heading(1, "Title", align = TextAlign.Center),
            paragraph(
                "Bold link red",
                Mark.Bold.over(0, 4),
                Mark.Link("https://example.com").over(5, 9),
                Mark.TextStyle(color = "#e60000", backgroundColor = "#ffff00", font = "serif").over(10, 13),
            ),
            paragraph(),
            bullets(item(paragraph("One"), numbered(item(paragraph("Two")), start = 3))),
            tasks(task(true, paragraph("Done")), task(false, paragraph("Todo"))),
            quote(paragraph("Quote")),
            code("if (a < b) {\n  go()\n}\n", language = "kotlin"),
            divider(),
        )
        val html = SkrivaHtml.write(document)

        assertEquals(html, SkrivaHtml.write(SkrivaHtml.read(html, fonts = setOf("serif"))))
    }

    @Test
    fun `GIVEN a paragraph with a named style WHEN read THEN it keeps the style`() {
        assertReads(
            """<p data-style="caption" style="text-align: center">Small print</p>""",
            """<p style="text-align:center" data-style="caption">Small print</p>""",
        )
    }

    @Test
    fun `GIVEN loose whitespace WHEN read THEN it collapses like a browser`() {
        assertReads(
            "<p>Hello <strong>world</strong></p>",
            "<p>  Hello\n   <b> world </b>  </p>",
        )
    }

    @Test
    fun `GIVEN Google Docs HTML WHEN pasted THEN styles become marks and its default colours are dropped`() {
        val span = "font-size:11pt;font-family:Arial,sans-serif;color:#000000;background-color:transparent;" +
            "font-variant:normal;vertical-align:baseline;white-space:pre-wrap;"
        val html = """<meta charset="utf-8"><b style="font-weight:normal;" id="docs-internal-guid-1">""" +
            """<p dir="ltr" style="line-height:1.38;margin-top:0pt;margin-bottom:0pt;">""" +
            """<span style="${span}font-weight:700;font-style:normal;text-decoration:none;">Bold</span>""" +
            """<span style="${span}font-weight:400;font-style:italic;text-decoration:none;"> italic</span></p><br>""" +
            """<p dir="ltr" style="line-height:1.38;text-align:center;margin-top:0pt;margin-bottom:0pt;">""" +
            """<span style="${span.replace("#000000", "#e60000")}font-weight:400;text-decoration:underline;">Red</span></p></b>"""

        assertReads(
            """<p><strong>Bold</strong><em> italic</em></p><p></p><p style="text-align: center"><span style="color: #e60000"><u>Red</u></span></p>""",
            html,
            pasted = true,
        )
    }

    @Test
    fun `GIVEN scripts styles and unsafe links WHEN read THEN only their safe text survives`() {
        assertReads(
            "<p>ok click</p>",
            """<script>bad()</script><style>p { color: red }</style><p>ok <a href="javascript:alert(1)">click</a></p>""",
        )
    }

    @Test
    fun `GIVEN link schemes WHEN links are read THEN only links with those schemes or none keep their link`() {
        val html = """<p><a href="notes://1">a</a> <a href="https://skriva.dev">b</a> <a href="/docs">c</a></p>"""

        val paragraph = SkrivaHtml.read(html = html, linkSchemes = setOf("notes")).blocks.single() as Paragraph

        assertEquals(listOf("notes://1", "/docs"), paragraph.content.marks.map { (it.mark as Mark.Link).href })
    }

    @Test
    fun `GIVEN link schemes turned off WHEN a link with any scheme is read THEN it keeps its link`() {
        val paragraph = SkrivaHtml.read(html = """<p><a href="notes://1">a</a></p>""", linkSchemes = null).blocks.single() as Paragraph

        assertEquals(listOf("notes://1"), paragraph.content.marks.map { (it.mark as Mark.Link).href })
    }

    @Test
    fun `GIVEN a link whose scheme is split by a tab WHEN read THEN the link is dropped`() {
        val paragraph = SkrivaHtml.read("""<p><a href="java&#9;script:alert(1)">click</a></p>""").blocks.single() as Paragraph

        assertEquals(emptyList(), paragraph.content.marks)
    }

    @Test
    fun `GIVEN font families WHEN read THEN the first one Skriva knows is kept and others are dropped`() {
        val html = """<p><span style="font-family: 'Courier New', monospace">a</span>""" +
            """<span style="font-family: typewriter">b</span><span style="font-family: Arial">c</span></p>"""

        assertEquals(
            """<p><span style="font-family: monospace">a</span><span style="font-family: typewriter">b</span>c</p>""",
            SkrivaHtml.write(SkrivaHtml.read(html, fonts = setOf("monospace", "typewriter"))),
        )
    }

    @Test
    fun `GIVEN line breaks WHEN read THEN each line becomes its own paragraph and a trailing break adds nothing`() {
        assertReads("<p>One</p><p>Two</p><p>Three</p>", "<p>One<br>Two</p><p>Three<br></p>")
    }

    @Test
    fun `GIVEN bare text and divs WHEN read THEN they become paragraphs`() {
        assertReads("<p>Hello</p><p>World</p>", "Hello<div>World</div>")
    }

    @Test
    fun `GIVEN list items without paragraphs WHEN read THEN each item starts with a paragraph`() {
        assertReads(
            "<ul><li><p>One</p><ul><li><p>Nested</p></li></ul></li><li><p></p><ol><li><p>Orphan</p></li></ol></li></ul>",
            "<ul><li>One<ul><li>Nested</li></ul></li><li><ol><li>Orphan</li></ol></li></ul>",
        )
    }

    @Test
    fun `GIVEN checkbox list items WHEN read THEN they become a task list`() {
        assertReads(
            """<ul data-type="taskList">""" +
                """<li data-checked="true" data-type="taskItem"><label><input type="checkbox" checked="checked"><span></span></label><div><p>Done</p></div></li>""" +
                """<li data-checked="false" data-type="taskItem"><label><input type="checkbox"><span></span></label><div><p>Todo</p></div></li>""" +
                "</ul>",
            """<ul><li><input type="checkbox" checked> Done</li><li><input type="checkbox"> Todo</li></ul>""",
        )
    }

    @Test
    fun `GIVEN colours in other notations WHEN read THEN they become hex`() {
        assertReads(
            """<p><span style="color: #e60000; background-color: #ffff00">x</span><span style="color: #000000">y</span></p>""",
            """<p><span style="color: rgb(230, 0, 0); background-color: #FF0">x</span><span style="color: black">y</span></p>""",
        )
    }

    @Test
    fun `GIVEN hex colours with characters that are not hex digits WHEN read THEN they are dropped`() {
        assertReads(
            "<p>xyz</p>",
            """<p><span style="color: #-1ffff">x</span><span style="color: #+1ffff">y</span><span style="color: #١٢٣٤٥٦">z</span></p>""",
        )
    }

    @Test
    fun `GIVEN preformatted code with markup inside WHEN read THEN its text and spacing are kept exactly`() {
        assertReads(
            """<pre><code class="language-kotlin">fun a() {""" + "\n  b()\n}</code></pre>",
            """<pre><code class="language-kotlin"><span class="k">fun</span> a() {""" + "\n  b()<br>}</code></pre>",
        )
    }

    @Test
    fun `GIVEN entities and non-breaking spaces WHEN read THEN they become plain characters`() {
        assertReads("<p>a &amp; b &lt; c  d</p>", "<p>a &amp; b &lt; c&nbsp; d</p>")
    }

    @Test
    fun `GIVEN a table WHEN read THEN each cell becomes a paragraph`() {
        assertReads("<p>A</p><p>B</p>", "<table><tr><td>A</td><td>B</td></tr></table>")
    }

    @Test
    fun `GIVEN old-style formatting tags WHEN read THEN they map to marks`() {
        assertReads(
            """<p><u>u</u><s>s</s><code>k</code><span style="color: #0000ff">f</span><span style="background-color: #ffff00">m</span></p>""",
            """<p><ins>u</ins><del>s</del><kbd>k</kbd><font color="blue">f</font><mark>m</mark></p>""",
        )
    }

    @Test
    fun `GIVEN black text and a white highlight WHEN read THEN both colours are kept`() {
        val html = """<p><span style="color: #000000; background-color: #ffff00">a</span><span style="background-color: #ffffff">b</span></p>"""

        assertReads(html, html)
    }

    @Test
    fun `GIVEN black text and white backgrounds WHEN pasted THEN they are dropped unless the black sits on a highlight`() {
        assertReads(
            """<p>a<span style="color: #000000; background-color: #ffff00">b</span>c<span style="color: #000000; background-color: #ffff00">d</span></p>""",
            """<p><span style="color: black">a</span><span style="color: #000; background-color: #ff0">b</span>""" +
                """<span style="color: #000000; background-color: rgb(255, 255, 255)">c</span><mark><span style="color: #000000">d</span></mark></p>""",
            pasted = true,
        )
    }

    private fun assertReads(expected: String, html: String, pasted: Boolean = false) {
        assertEquals(expected, SkrivaHtml.write(SkrivaHtml.read(html, pasted = pasted)))
    }
}
