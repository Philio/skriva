package dev.skriva.json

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

class SkrivaJsonTest {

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

        assertEquals(document, SkrivaJson.read(SkrivaJson.write(document)))
    }

    @Test
    fun `GIVEN links with any scheme WHEN written and read back THEN every link is kept`() {
        val links = listOf("javascript:alert(1)", "notes://1", "ftp://skriva.dev").map { Mark.Link(it) }
        val content = InlineContent("abc", links.mapIndexed { index, link -> MarkRange(index, index + 1, link) })
        val document = Document(listOf(Paragraph(BlockId(1), content)))

        assertEquals(document, SkrivaJson.read(SkrivaJson.write(document)))
    }

    @Test
    fun `GIVEN paragraphs WHEN written THEN only what they use is written`() {
        val content = InlineContent("Hi there", listOf(MarkRange(0, 2, Mark.Bold), MarkRange(3, 8, Mark.Link("https://skriva.dev"))))
        val document = Document(listOf(Paragraph(BlockId(1), content), Paragraph(BlockId(2))))

        assertEquals(
            """{"blocks":[{"type":"paragraph","text":"Hi there","marks":[{"type":"bold","start":0,"end":2},""" +
                """{"type":"link","start":3,"end":8,"href":"https://skriva.dev"}]},{"type":"paragraph"}]}""",
            SkrivaJson.write(document),
        )
    }

    @Test
    fun `GIVEN a checklist and a custom block WHEN written THEN items nest under blocks and the custom block keeps its own type`() {
        val document = Document(
            listOf(
                TaskList(BlockId(1), listOf(TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("A"))), checked = true))),
                CustomBlock(BlockId(4), "image", mapOf("src" to "a.png")),
            ),
        )

        assertEquals(
            """{"blocks":[{"type":"taskList","blocks":[{"type":"taskItem","checked":true,"blocks":[{"type":"paragraph","text":"A"}]}]},""" +
                """{"type":"image","attrs":{"src":"a.png"}}]}""",
            SkrivaJson.write(document),
        )
    }

    @Test
    fun `GIVEN JSON from a newer Skriva WHEN read THEN unknown fields and marks are skipped and unknown containers keep their content`() {
        val json = """{"version":2,"blocks":[{"type":"paragraph","text":"Hi","indent":1,"marks":[{"type":"bold","start":0,"end":2},""" +
            """{"type":"superscript","start":0,"end":1}]},{"type":"callout","icon":"!","blocks":[{"type":"paragraph","text":"Inside"}]}]}"""

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("Hi", listOf(MarkRange(0, 2, Mark.Bold)))),
                Paragraph(BlockId(2), InlineContent("Inside")),
            ),
        )
        assertEquals(expected, SkrivaJson.read(json))
    }

    @Test
    fun `GIVEN damaged JSON WHEN read THEN marks stay inside their text headings stay in range and lists and quotes stay well formed`() {
        val json = """{"blocks":[{"type":"paragraph","text":"Hi","marks":[{"type":"italic","start":1,"end":9}]},""" +
            """{"type":"heading","level":9,"text":"H"},""" +
            """{"type":"bulletList","blocks":[{"type":"listItem","blocks":[{"type":"horizontalRule"}]}]},""" +
            """{"type":"blockquote"},{"type":"taskList"}]}"""

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("Hi", listOf(MarkRange(1, 2, Mark.Italic)))),
                Heading(BlockId(2), 6, InlineContent("H")),
                BulletList(BlockId(3), listOf(ListItem(BlockId(4), listOf(Paragraph(BlockId(6)), HorizontalRule(BlockId(5)))))),
            ),
        )
        assertEquals(expected, SkrivaJson.read(json))
    }

    @Test
    fun `GIVEN text that is not a Skriva document WHEN read THEN it fails with a serialization error`() {
        assertFailsWith<SerializationException> { SkrivaJson.read("not json") }
        assertFailsWith<SerializationException> { SkrivaJson.read("""{"blocks":[{"text":"no type"}]}""") }
    }

    @Test
    fun `GIVEN a document inside an app model WHEN encoded with any Json settings THEN it nests as the same object and decodes back`() {
        val note = Note("Hello", Document(listOf(Paragraph(BlockId(1), InlineContent("Hi")))))

        listOf(Json, Json { encodeDefaults = true }, Json { encodeDefaults = true; explicitNulls = false }).forEach { format ->
            val json = format.encodeToString(Note.serializer(), note)

            assertEquals("""{"title":"Hello","content":{"blocks":[{"type":"paragraph","text":"Hi"}]}}""", json)
            assertEquals(note, format.decodeFromString(Note.serializer(), json))
        }
    }

    @Serializable
    private data class Note(val title: String, @Serializable(with = DocumentSerializer::class) val content: Document)
}
