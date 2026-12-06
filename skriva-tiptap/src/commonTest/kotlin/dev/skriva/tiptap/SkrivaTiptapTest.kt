package dev.skriva.tiptap

import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SkrivaTiptapTest {

    @Test
    fun `GIVEN a document with every kind of block and mark WHEN written and read back THEN it is unchanged`() {
        val styled = InlineContent(
            "Bold italic under strike code link colour",
            listOf(
                MarkRange(0, 4, Mark.Bold),
                MarkRange(0, 11, Mark.Italic),
                MarkRange(12, 17, Mark.Underline),
                MarkRange(18, 24, Mark.Strike),
                MarkRange(25, 29, Mark.Code),
                MarkRange(30, 34, Mark.Link("https://skriva.dev", target = null, rel = "nofollow")),
                MarkRange(35, 41, Mark.TextStyle("#000000", "#ffff00", "serif")),
            ),
        )
        val document = Document(
            listOf(
                Heading(BlockId(1), 2, InlineContent("Title"), TextAlign.Center),
                Paragraph(BlockId(2), styled, TextAlign.Justify, style = "caption"),
                CodeBlock(BlockId(3), InlineContent("val x = 1\nprintln(x)"), "kotlin"),
                HorizontalRule(BlockId(4)),
                CustomBlock(BlockId(5), "image", mapOf("src" to "https://example.com/a.png", "alt" to "A")),
                Blockquote(BlockId(6), listOf(Paragraph(BlockId(7), InlineContent("Quoted")))),
                BulletList(
                    BlockId(8),
                    listOf(
                        ListItem(
                            BlockId(9),
                            listOf(
                                Paragraph(BlockId(10), InlineContent("One")),
                                BulletList(BlockId(11), listOf(ListItem(BlockId(12), listOf(Paragraph(BlockId(13), InlineContent("Nested")))))),
                            ),
                        ),
                    ),
                ),
                OrderedList(BlockId(14), listOf(ListItem(BlockId(15), listOf(Paragraph(BlockId(16), InlineContent("First"))))), start = 3, type = "a"),
                TaskList(
                    BlockId(17),
                    listOf(
                        TaskItem(BlockId(18), listOf(Paragraph(BlockId(19), InlineContent("Done"))), checked = true),
                        TaskItem(BlockId(20), listOf(Paragraph(BlockId(21), InlineContent("To do")))),
                    ),
                ),
                Paragraph(BlockId(22)),
                Paragraph(BlockId(23), InlineContent("Plain link", listOf(MarkRange(6, 10, Mark.Link("https://example.com"))))),
            ),
        )

        assertEquals(document, SkrivaTiptap.read(SkrivaTiptap.write(document)))
    }

    @Test
    fun `GIVEN a paragraph with overlapping marks WHEN written THEN it splits into text nodes the way TipTap does`() {
        val content = InlineContent("Hi bold link", listOf(MarkRange(3, 12, Mark.Bold), MarkRange(8, 12, Mark.Link("https://skriva.dev"))))
        val document = Document(listOf(Paragraph(BlockId(1), content, TextAlign.Center, style = "caption")))

        assertEquals(
            """{"type":"doc","content":[{"type":"paragraph","attrs":{"textAlign":"center","style":"caption"},"content":[""" +
                """{"type":"text","text":"Hi "},{"type":"text","marks":[{"type":"bold"}],"text":"bold "},""" +
                """{"type":"text","marks":[{"type":"link","attrs":{"href":"https://skriva.dev","target":"_blank","rel":"noopener noreferrer nofollow"}},""" +
                """{"type":"bold"}],"text":"link"}]}]}""",
            SkrivaTiptap.write(document),
        )
    }

    @Test
    fun `GIVEN headings lists code and custom blocks WHEN written THEN they use the TipTap node names and attributes`() {
        val document = Document(
            listOf(
                Heading(BlockId(1), 2, InlineContent("Title")),
                TaskList(BlockId(2), listOf(TaskItem(BlockId(3), listOf(Paragraph(BlockId(4), InlineContent("A"))), checked = true))),
                OrderedList(BlockId(5), listOf(ListItem(BlockId(6), listOf(Paragraph(BlockId(7), InlineContent("One"))))), start = 3),
                CodeBlock(BlockId(8), InlineContent("x = 1"), "kotlin"),
                HorizontalRule(BlockId(9)),
                CustomBlock(BlockId(10), "image", mapOf("src" to "a.png")),
                Paragraph(BlockId(11)),
            ),
        )

        assertEquals(
            """{"type":"doc","content":[""" +
                """{"type":"heading","attrs":{"level":2},"content":[{"type":"text","text":"Title"}]},""" +
                """{"type":"taskList","content":[{"type":"taskItem","attrs":{"checked":true},"content":[{"type":"paragraph","content":[{"type":"text","text":"A"}]}]}]},""" +
                """{"type":"orderedList","attrs":{"start":3},"content":[{"type":"listItem","content":[{"type":"paragraph","content":[{"type":"text","text":"One"}]}]}]},""" +
                """{"type":"codeBlock","attrs":{"language":"kotlin"},"content":[{"type":"text","text":"x = 1"}]},""" +
                """{"type":"horizontalRule"},""" +
                """{"type":"image","attrs":{"src":"a.png"}},""" +
                """{"type":"paragraph"}]}""",
            SkrivaTiptap.write(document),
        )
    }

    @Test
    fun `GIVEN an empty document WHEN written THEN it holds one empty paragraph like an empty TipTap editor`() {
        assertEquals("""{"type":"doc","content":[{"type":"paragraph"}]}""", SkrivaTiptap.write(Document(emptyList())))
    }

    @Test
    fun `GIVEN JSON from TipTap with null attributes highlights and numbers WHEN read THEN it becomes the matching document`() {
        val json = """{"type":"doc","content":[""" +
            """{"type":"heading","attrs":{"textAlign":null,"level":1},"content":[{"type":"text","text":"Title"}]},""" +
            """{"type":"paragraph","attrs":{"textAlign":"left"},"content":[""" +
            """{"type":"text","marks":[{"type":"textStyle","attrs":{"color":"rgb(230, 0, 0)","backgroundColor":null,"fontFamily":"serif","fontSize":null}}],"text":"red"},""" +
            """{"type":"text","text":" and "},""" +
            """{"type":"text","marks":[{"type":"highlight","attrs":{"color":"#ffc266"}},{"type":"textStyle","attrs":{"color":"#000000","fontFamily":null}}],"text":"marked"},""" +
            """{"type":"text","marks":[{"type":"highlight"}],"text":"!"},""" +
            """{"type":"text","marks":[{"type":"link","attrs":{"href":"https://skriva.dev","target":null,"rel":"noopener noreferrer nofollow","class":null}}],"text":"x"}]},""" +
            """{"type":"orderedList","attrs":{"start":1,"type":null},"content":[{"type":"listItem","content":[""" +
            """{"type":"paragraph","attrs":{"textAlign":null},"content":[{"type":"text","text":"One"}]}]}]},""" +
            """{"type":"image","attrs":{"src":"https://example.com/a.png","alt":null,"title":null,"width":1200,"height":900}}]}"""

        val expected = Document(
            listOf(
                Heading(BlockId(1), 1, InlineContent("Title")),
                Paragraph(
                    BlockId(2),
                    InlineContent(
                        "red and marked!x",
                        listOf(
                            MarkRange(0, 3, Mark.TextStyle(color = "rgb(230, 0, 0)", font = "serif")),
                            MarkRange(8, 14, Mark.TextStyle(color = "#000000", backgroundColor = "#ffc266")),
                            MarkRange(14, 15, Mark.TextStyle(backgroundColor = "#ffff00")),
                            MarkRange(15, 16, Mark.Link("https://skriva.dev", target = null)),
                        ),
                    ),
                    TextAlign.Left,
                ),
                OrderedList(BlockId(3), listOf(ListItem(BlockId(4), listOf(Paragraph(BlockId(5), InlineContent("One")))))),
                CustomBlock(BlockId(6), "image", mapOf("src" to "https://example.com/a.png", "width" to "1200", "height" to "900")),
            ),
        )
        assertEquals(expected, SkrivaTiptap.read(json))
    }

    @Test
    fun `GIVEN hard breaks and inline images WHEN read THEN each line becomes its own block and images sit between them`() {
        val json = """{"type":"doc","content":[""" +
            """{"type":"paragraph","content":[{"type":"text","text":"a"},{"type":"hardBreak"},{"type":"hardBreak"},{"type":"text","text":"b"},{"type":"hardBreak"}]},""" +
            """{"type":"heading","attrs":{"level":2},"content":[{"type":"text","text":"c"},{"type":"hardBreak"},{"type":"text","text":"d"}]},""" +
            """{"type":"paragraph","content":[{"type":"text","text":"Before"},{"type":"image","attrs":{"src":"a.png"}},{"type":"text","text":"After"}]},""" +
            """{"type":"codeBlock","content":[{"type":"text","text":"x"},{"type":"hardBreak"},{"type":"text","text":"y"}]}]}"""

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("a")),
                Paragraph(BlockId(2)),
                Paragraph(BlockId(3), InlineContent("b")),
                Heading(BlockId(4), 2, InlineContent("c")),
                Heading(BlockId(5), 2, InlineContent("d")),
                Paragraph(BlockId(6), InlineContent("Before")),
                CustomBlock(BlockId(7), "image", mapOf("src" to "a.png")),
                Paragraph(BlockId(8), InlineContent("After")),
                CodeBlock(BlockId(9), InlineContent("x\ny")),
            ),
        )
        assertEquals(expected, SkrivaTiptap.read(json))
    }

    @Test
    fun `GIVEN mentions and emoji in a paragraph WHEN read THEN they become their text in that paragraph`() {
        val json = """{"type":"doc","content":[""" +
            """{"type":"paragraph","content":[{"type":"text","text":"Hi "},""" +
            """{"type":"mention","attrs":{"id":"ann-1","label":"Ann","mentionSuggestionChar":"@"}},""" +
            """{"type":"text","text":", see you "},{"type":"emoji","attrs":{"name":"wave"}}]},""" +
            """{"type":"heading","attrs":{"level":2},"content":[""" +
            """{"type":"mention","marks":[{"type":"bold"}],"attrs":{"id":"release","label":null,"mentionSuggestionChar":"#"}},""" +
            """{"type":"text","text":" notes"}]},""" +
            """{"type":"paragraph","content":[{"type":"mention","attrs":{"id":null,"label":null}},{"type":"emoji","attrs":{"name":null}},""" +
            """{"type":"text","text":"!"}]},""" +
            """{"type":"callout","content":[{"type":"mention","attrs":{"id":"ann-1","label":"Ann"}}]}]}"""

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("Hi @Ann, see you :wave:")),
                Heading(BlockId(2), 2, InlineContent("#release notes", listOf(MarkRange(0, 8, Mark.Bold)))),
                Paragraph(BlockId(3), InlineContent("!")),
                Paragraph(BlockId(4), InlineContent("@Ann")),
            ),
        )
        assertEquals(expected, SkrivaTiptap.read(json))
    }

    @Test
    fun `GIVEN nodes and marks Skriva does not know or damaged ones WHEN read THEN their content is kept and the document stays well formed`() {
        val json = """{"type":"doc","content":[""" +
            """{"type":"paragraph","content":[{"type":"text","marks":[{"type":"subscript"},{"type":"bold"}],"text":"x"}]},""" +
            """{"type":"table","content":[{"type":"tableRow","content":[{"type":"tableCell","attrs":{"colspan":1},"content":[""" +
            """{"type":"paragraph","content":[{"type":"text","text":"cell"}]}]}]}]},""" +
            """{"type":"callout","content":[{"type":"text","text":"note"}]},""" +
            """{"type":"heading","attrs":{"level":9},"content":[{"type":"text","text":"H"}]},""" +
            """{"type":"bulletList","content":[{"type":"listItem","content":[{"type":"horizontalRule"}]}]},""" +
            """{"type":"blockquote","content":[]},{"type":"taskList"}]}"""

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("x", listOf(MarkRange(0, 1, Mark.Bold)))),
                Paragraph(BlockId(2), InlineContent("cell")),
                Paragraph(BlockId(3), InlineContent("note")),
                Heading(BlockId(4), 6, InlineContent("H")),
                BulletList(BlockId(5), listOf(ListItem(BlockId(6), listOf(Paragraph(BlockId(8)), HorizontalRule(BlockId(7)))))),
            ),
        )
        assertEquals(expected, SkrivaTiptap.read(json))
    }

    @Test
    fun `GIVEN links with any scheme WHEN written and read back THEN every link is kept`() {
        val links = listOf("javascript:alert(1)", "notes://1", "ftp://skriva.dev").map { Mark.Link(it) }
        val content = InlineContent("abc", links.mapIndexed { index, link -> MarkRange(index, index + 1, link) })
        val document = Document(listOf(Paragraph(BlockId(1), content)))

        assertEquals(document, SkrivaTiptap.read(SkrivaTiptap.write(document)))
    }

    @Test
    fun `GIVEN text that is not TipTap JSON WHEN read THEN it fails with a serialization error`() {
        assertFailsWith<SerializationException> { SkrivaTiptap.read("not json") }
        assertFailsWith<SerializationException> { SkrivaTiptap.read("""{"content":[]}""") }
    }

    @Test
    fun `GIVEN a document inside an app model WHEN encoded with any Json settings THEN it nests as TipTap JSON and decodes back`() {
        val page = Page("Hello", Document(listOf(Paragraph(BlockId(1), InlineContent("Hi")))))

        listOf(Json, Json { encodeDefaults = true }, Json { encodeDefaults = true; explicitNulls = false }).forEach { format ->
            val json = format.encodeToString(Page.serializer(), page)

            assertEquals("""{"title":"Hello","content":{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Hi"}]}]}}""", json)
            assertEquals(page, format.decodeFromString(Page.serializer(), json))
        }
    }

    @Serializable
    private data class Page(val title: String, @Serializable(with = TiptapDocumentSerializer::class) val content: Document)
}
