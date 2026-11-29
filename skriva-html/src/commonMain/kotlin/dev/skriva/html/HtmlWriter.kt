package dev.skriva.html

import dev.skriva.core.Block
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign

internal class HtmlWriter(rules: List<HtmlBlockRule>) {
    private val rules = rules.associateBy { it.type }
    private val out = StringBuilder()

    fun write(blocks: List<Block>): String {
        blocks.forEach(::block)
        return out.toString()
    }

    private fun block(block: Block) {
        when (block) {
            is Paragraph -> textBlock("p", block.content, block.align, block.style)
            is Heading -> textBlock("h${block.level.coerceIn(1, 6)}", block.content, block.align)
            is CodeBlock -> {
                out.append("<pre><code")
                block.language?.let { attribute("class", "language-$it") }
                out.append('>').append(escape(block.content.text)).append("</code></pre>")
            }
            is HorizontalRule -> out.append("<hr>")
            is CustomBlock -> custom(block)
            is Blockquote -> wrapped("blockquote", block.children)
            is BulletList -> {
                out.append("<ul>")
                block.children.forEach(::block)
                out.append("</ul>")
            }
            is OrderedList -> {
                out.append("<ol")
                if (block.start != 1) attribute("start", block.start.toString())
                block.type?.takeIf { it != "1" }?.let { attribute("type", it) }
                out.append('>')
                block.children.forEach(::block)
                out.append("</ol>")
            }
            is TaskList -> {
                out.append("""<ul data-type="taskList">""")
                block.children.forEach(::block)
                out.append("</ul>")
            }
            is ListItem -> wrapped("li", block.children)
            is TaskItem -> {
                out.append("""<li data-checked="${block.checked}" data-type="taskItem"><label><input type="checkbox"""")
                if (block.checked) out.append(""" checked="checked"""")
                out.append("><span></span></label><div>")
                block.children.forEach(::block)
                out.append("</div></li>")
            }
        }
    }

    private fun custom(block: CustomBlock) {
        val element = rules[block.type]?.write(block.attrs)
            ?: HtmlElement("div", mapOf("data-type" to block.type) + block.attrs.mapKeys { (key, _) -> key.toDataAttribute() })
        out.append('<').append(element.tag)
        element.attributes.forEach { (name, value) -> attribute(name, value) }
        out.append('>')
        if (element.tag !in voidTags) out.append("</").append(element.tag).append('>')
    }

    private fun wrapped(tag: String, children: List<Block>) {
        out.append('<').append(tag).append('>')
        children.forEach(::block)
        out.append("</").append(tag).append('>')
    }

    private fun textBlock(tag: String, content: InlineContent, align: TextAlign?, style: String? = null) {
        out.append('<').append(tag)
        style?.let { attribute("data-style", it) }
        align?.css?.let { attribute("style", "text-align: $it") }
        out.append('>')
        inline(content)
        out.append("</").append(tag).append('>')
    }

    private fun inline(content: InlineContent) {
        val text = content.text
        val bounds = (content.marks.flatMap { listOf(it.start, it.end) } + 0 + text.length)
            .map { it.coerceIn(0, text.length) }
            .distinct()
            .sorted()
        val open = mutableListOf<Mark>()
        bounds.zipWithNext().forEach { (start, end) ->
            val wanted = content.marks
                .filter { it.start <= start && it.end >= end }
                .map { it.mark }
                .filter { it !is Mark.Link || SkrivaHtml.isSafeLink(it.href) }
                .distinct()
                .sortedBy { it.rank }
            val kept = open.zip(wanted).takeWhile { (a, b) -> a == b }.size
            while (open.size > kept) close(open.removeAt(open.lastIndex))
            wanted.drop(kept).forEach {
                open(it)
                open += it
            }
            out.append(escape(text.substring(start, end)).replace("\n", "<br>"))
        }
        while (open.isNotEmpty()) close(open.removeAt(open.lastIndex))
    }

    private fun open(mark: Mark) {
        when (mark) {
            is Mark.Link -> {
                out.append("<a")
                attribute("href", mark.href)
                mark.target?.let { attribute("target", it) }
                mark.rel?.let { attribute("rel", it) }
                out.append('>')
            }
            is Mark.TextStyle -> {
                out.append("<span")
                val styles = listOfNotNull(
                    mark.color?.let { "color: $it" },
                    mark.backgroundColor?.let { "background-color: $it" },
                    mark.font?.let { "font-family: $it" },
                )
                if (styles.isNotEmpty()) attribute("style", styles.joinToString("; "))
                out.append('>')
            }
            else -> out.append('<').append(mark.tag).append('>')
        }
    }

    private fun close(mark: Mark) {
        out.append("</").append(mark.tag).append('>')
    }

    private fun attribute(name: String, value: String) {
        if (!AttributeName.matches(name)) return
        out.append(' ').append(name).append("=\"").append(escape(value).replace("\"", "&quot;")).append('"')
    }
}

private val AttributeName = Regex("^[A-Za-z_:][A-Za-z0-9_.:-]*$")

private val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "source", "track", "wbr")

private val Mark.tag: String
    get() = when (this) {
        is Mark.Link -> "a"
        is Mark.TextStyle -> "span"
        Mark.Bold -> "strong"
        Mark.Italic -> "em"
        Mark.Underline -> "u"
        Mark.Strike -> "s"
        Mark.Code -> "code"
    }

private val Mark.rank: Int
    get() = when (this) {
        is Mark.Link -> 0
        is Mark.TextStyle -> 1
        Mark.Bold -> 2
        Mark.Italic -> 3
        Mark.Underline -> 4
        Mark.Strike -> 5
        Mark.Code -> 6
    }

private val TextAlign.css: String?
    get() = when (this) {
        TextAlign.Left -> null
        TextAlign.Center -> "center"
        TextAlign.Right -> "right"
        TextAlign.Justify -> "justify"
    }

private fun escape(text: String): String = buildString(text.length) {
    text.forEach { char ->
        when (char) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            else -> append(char)
        }
    }
}
