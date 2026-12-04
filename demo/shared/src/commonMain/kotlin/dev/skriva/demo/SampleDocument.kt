package dev.skriva.demo

import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import dev.skriva.core.TextRegion
import dev.skriva.core.textBlocks
import dev.skriva.demo.resources.Res
import dev.skriva.image.SkrivaImage

internal fun emptyValue(): EditorValue = EditorValue(document = Document(blocks = listOf(Paragraph(id = BlockId(1)))))

internal fun sampleValue(): EditorValue {
    var next = 0L
    fun id() = BlockId(++next)
    fun text(value: String, vararg marks: Pair<String, Mark>): InlineContent = InlineContent(
        value,
        marks.map { (words, mark) ->
            val start = value.indexOf(words)
            MarkRange(start, start + words.length, mark)
        },
    )
    fun paragraph(value: String, vararg marks: Pair<String, Mark>, align: TextAlign? = null, style: String? = null) =
        Paragraph(id(), text(value, *marks), align, style)
    fun heading(level: Int, value: String) = Heading(id(), level, text(value))
    fun item(vararg children: Block) = ListItem(id(), children.toList())
    fun task(value: String, checked: Boolean = false) = TaskItem(id(), listOf(paragraph(value)), checked)

    val blocks = listOf(
        heading(1, "A quick tour"),
        paragraph(
            "Skriva is a rich text editor for Compose and Compose Multiplatform, currently targeting Android and iOS. " +
                "Its documents are built from blocks, but you edit them seamlessly as one continuous piece of text.",
        ),
        paragraph(
            "It works like a text editor and a block editor in one: selection runs across the whole document, " +
                "copy and paste keeps formatting to and from other apps, " +
                "and you can drag and drop blocks to reorder the document quickly.",
        ),
        paragraph(
            "Documents convert to and from JSON, protobuf and HTML, " +
                "and a Tiptap module offers seamless interop with the popular web editor.",
        ),
        paragraph("Everything on this page is editable, so tap anywhere and give it a go."),
        heading(2, "Customisation"),
        paragraph(
            "The actions and the toolbar are separate from the editor. " +
                "They can be modified, extended or replaced with your own, built from the same components. " +
                "Extensions add new kinds of block, such as images. " +
                "Fonts, colours, text styles and labels can all be changed too, and the labels already come in over 80 languages.",
        ),
        heading(2, "Styling and fonts"),
        paragraph(
            "Bold, italic, underline, strikethrough, inline code, links, text colour and highlight.",
            "Bold" to Mark.Bold,
            "italic" to Mark.Italic,
            "underline" to Mark.Underline,
            "strikethrough" to Mark.Strike,
            "inline code" to Mark.Code,
            "links" to Mark.Link(href = "https://skriva.dev"),
            "text colour" to Mark.TextStyle(color = "#e60000"),
            "highlight" to Mark.TextStyle(color = "#000000", backgroundColor = "#ffff66"),
        ),
        paragraph(
            "Serif, monospace, typewriter, condensed, script and casual are system fonts included by default, or you can add your own.",
            "Serif" to Mark.TextStyle(font = "serif"),
            "monospace" to Mark.TextStyle(font = "monospace"),
            "typewriter" to Mark.TextStyle(font = "typewriter"),
            "condensed" to Mark.TextStyle(font = "condensed"),
            "script" to Mark.TextStyle(font = "script"),
            "casual" to Mark.TextStyle(font = "casual"),
        ),
        heading(2, "Nested lists"),
        BulletList(id(), listOf(item(paragraph("Bulleted list"), BulletList(id(), listOf(item(paragraph("Nested item"))))))),
        OrderedList(id(), listOf(item(paragraph("Numbered list"), OrderedList(id(), listOf(item(paragraph("Nested item"))))))),
        TaskList(id(), listOf(TaskItem(id(), listOf(paragraph("Checklist"), TaskList(id(), listOf(task("Nested task", checked = true))))))),
        heading(2, "Quotes and code"),
        Blockquote(id(), listOf(paragraph("A quoted paragraph"))),
        CodeBlock(
            id(),
            text("val state = rememberSaveable(\n    saver = SkrivaEditorState.Saver\n) {\n    SkrivaEditorState(document = document)\n}\nSkrivaEditor(\n    state = state,\n    colors = editorColors\n)\nSkrivaToolbar(\n    state = state,\n    colors = toolbarColors\n)"),
            language = "kotlin",
        ),
        paragraph("An editor and toolbar sharing one state", style = "caption"),
        heading(2, "Images"),
        CustomBlock(
            id(),
            SkrivaImage.Type,
            SkrivaImage(
                Res.getUri("files/aurora.jpg"),
                alt = "Aurora and city lights over northern Europe, seen from the International Space Station",
                width = 1200,
                height = 799,
            ).attrs,
        ),
        paragraph("An aurora photographed from the ISS, courtesy of NASA", style = "caption"),
    )
    val document = Document(blocks)
    val last = document.textBlocks().last()
    return EditorValue(document, last.id, TextRegion.caret(last.content.length))
}
