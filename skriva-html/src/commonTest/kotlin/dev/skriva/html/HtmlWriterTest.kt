package dev.skriva.html

import dev.skriva.core.Mark
import dev.skriva.core.TextAlign
import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlWriterTest {

    @Test
    fun `GIVEN headings and paragraphs WHEN written THEN they use TipTap tags and alignment styles`() {
        val document = document(
            heading(1, "Title"),
            paragraph("Middle", align = TextAlign.Center),
            paragraph("Left", align = TextAlign.Left),
            paragraph(),
        )

        assertEquals(
            """<h1>Title</h1><p style="text-align: center">Middle</p><p>Left</p><p></p>""",
            SkrivaHtml.write(document),
        )
    }

    @Test
    fun `GIVEN a paragraph with a named style WHEN written THEN the style is kept in a data attribute`() {
        val document = document(paragraph("Small print", style = "caption", align = TextAlign.Center), paragraph("Plain"))

        assertEquals(
            """<p data-style="caption" style="text-align: center">Small print</p><p>Plain</p>""",
            SkrivaHtml.write(document),
        )
    }

    @Test
    fun `GIVEN nested marks WHEN written THEN inner marks open inside outer ones`() {
        val document = document(paragraph("Bold and both", Mark.Bold.over(0, 13), Mark.Italic.over(9, 13)))

        assertEquals("<p><strong>Bold and <em>both</em></strong></p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN marks that overlap WHEN written THEN the tags still nest properly`() {
        val document = document(paragraph("abcdefghi", Mark.Bold.over(0, 6), Mark.Italic.over(3, 9)))

        assertEquals("<p><strong>abc<em>def</em></strong><em>ghi</em></p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN every simple mark WHEN written THEN each gets its TipTap tag`() {
        val document = document(
            paragraph(
                "u s c",
                Mark.Underline.over(0, 1),
                Mark.Strike.over(2, 3),
                Mark.Code.over(4, 5),
            ),
        )

        assertEquals("<p><u>u</u> <s>s</s> <code>c</code></p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN a link and a text style WHEN written THEN the link is outermost and the styles share one span`() {
        val document = document(
            paragraph(
                "site",
                Mark.Link("https://example.com/?a=1&b=\"2\"").over(0, 4),
                Mark.TextStyle(color = "#e60000", backgroundColor = "#ffff00", font = "serif").over(0, 4),
                Mark.Bold.over(0, 4),
            ),
        )

        assertEquals(
            """<p><a href="https://example.com/?a=1&amp;b=&quot;2&quot;" target="_blank" rel="noopener noreferrer nofollow">""" +
                """<span style="color: #e60000; background-color: #ffff00; font-family: serif"><strong>site</strong></span></a></p>""",
            SkrivaHtml.write(document),
        )
    }

    @Test
    fun `GIVEN links with unsafe schemes WHEN written THEN only their text is written`() {
        val document = document(
            paragraph("a", Mark.Link("javascript:alert(1)").over(0, 1)),
            paragraph("b", Mark.Link(" JavaScript:alert(1)").over(0, 1)),
            paragraph("c", Mark.Link("java\tscript:alert(1)").over(0, 1)),
            paragraph("d", Mark.Link("data:text/html,<script>alert(1)</script>").over(0, 1)),
        )

        assertEquals("<p>a</p><p>b</p><p>c</p><p>d</p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN an FTP link WHEN written with the default schemes THEN only its text is written`() {
        val document = document(paragraph("a", Mark.Link("ftp://skriva.dev").over(0, 1)))

        assertEquals("<p>a</p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN link schemes WHEN links are written THEN only links with those schemes or none keep their link`() {
        val document = document(
            paragraph("a", Mark.Link(href = "notes://1", target = null, rel = null).over(0, 1)),
            paragraph("b", Mark.Link(href = "https://skriva.dev", target = null, rel = null).over(0, 1)),
            paragraph("c", Mark.Link(href = "/docs", target = null, rel = null).over(0, 1)),
        )

        assertEquals(
            """<p><a href="notes://1">a</a></p><p>b</p><p><a href="/docs">c</a></p>""",
            SkrivaHtml.write(document = document, linkSchemes = setOf("notes")),
        )
    }

    @Test
    fun `GIVEN link schemes turned off WHEN a link with any scheme is written THEN it keeps its link`() {
        val document = document(paragraph("a", Mark.Link(href = "notes://1", target = null, rel = null).over(0, 1)))

        assertEquals("""<p><a href="notes://1">a</a></p>""", SkrivaHtml.write(document = document, linkSchemes = null))
    }

    @Test
    fun `GIVEN text with HTML characters WHEN written THEN they are escaped`() {
        val document = document(paragraph("a < b & \"c\" > d"))

        assertEquals("<p>a &lt; b &amp; \"c\" &gt; d</p>", SkrivaHtml.write(document))
    }

    @Test
    fun `GIVEN nested lists WHEN written THEN items hold paragraphs and numbered lists keep their start`() {
        val document = document(
            bullets(item(paragraph("One"), numbered(item(paragraph("Two")), start = 3))),
        )

        assertEquals(
            """<ul><li><p>One</p><ol start="3"><li><p>Two</p></li></ol></li></ul>""",
            SkrivaHtml.write(document),
        )
    }

    @Test
    fun `GIVEN a task list WHEN written THEN it uses TipTap's task markup`() {
        val document = document(tasks(task(true, paragraph("Done")), task(false, paragraph("Todo"))))

        assertEquals(
            """<ul data-type="taskList">""" +
                """<li data-checked="true" data-type="taskItem"><label><input type="checkbox" checked="checked"><span></span></label><div><p>Done</p></div></li>""" +
                """<li data-checked="false" data-type="taskItem"><label><input type="checkbox"><span></span></label><div><p>Todo</p></div></li>""" +
                "</ul>",
            SkrivaHtml.write(document),
        )
    }

    @Test
    fun `GIVEN a quote code and a divider WHEN written THEN code keeps its language and escapes its text`() {
        val document = document(
            quote(paragraph("Quote")),
            code("if (a < b) {\n  go()\n}", language = "kotlin"),
            divider(),
        )

        assertEquals(
            """<blockquote><p>Quote</p></blockquote><pre><code class="language-kotlin">if (a &lt; b) {""" + "\n  go()\n}" +
                "</code></pre><hr>",
            SkrivaHtml.write(document),
        )
    }
}
