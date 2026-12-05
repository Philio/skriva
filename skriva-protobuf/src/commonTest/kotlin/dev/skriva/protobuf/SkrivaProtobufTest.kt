@file:OptIn(ExperimentalSerializationApi::class)

package dev.skriva.protobuf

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
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SkrivaProtobufTest {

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
        val links = InlineContent(
            "Plain own none",
            listOf(
                MarkRange(0, 5, Mark.Link("https://example.com")),
                MarkRange(6, 9, Mark.Link("https://example.com", target = "_self", rel = "")),
                MarkRange(10, 14, Mark.Link("https://example.com", target = null, rel = null)),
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
                OrderedList(BlockId(14), listOf(ListItem(BlockId(15), listOf(Paragraph(BlockId(16), InlineContent("First"))))), start = 0, type = "a"),
                TaskList(
                    BlockId(17),
                    listOf(
                        TaskItem(BlockId(18), listOf(Paragraph(BlockId(19), InlineContent("Done"))), checked = true),
                        TaskItem(BlockId(20), listOf(Paragraph(BlockId(21), InlineContent("To do")))),
                    ),
                ),
                Paragraph(BlockId(22)),
                Paragraph(BlockId(23), links, TextAlign.Right),
                Heading(BlockId(24), 1, InlineContent("Left"), TextAlign.Left),
                CustomBlock(BlockId(25), "video", emptyMap()),
            ),
        )

        assertEquals(document, SkrivaProtobuf.read(SkrivaProtobuf.write(document)))
    }

    @Test
    fun `GIVEN an empty document WHEN written THEN it takes no bytes and reads back empty`() {
        val bytes = SkrivaProtobuf.write(Document(emptyList()))

        assertEquals(0, bytes.size)
        assertEquals(Document(emptyList()), SkrivaProtobuf.read(bytes))
    }

    @Test
    fun `GIVEN a bold word WHEN written THEN only the text and where the bold ends are written`() {
        val document = Document(listOf(Paragraph(BlockId(1), InlineContent("Hi", listOf(MarkRange(0, 2, Mark.Bold))))))

        assertEquals("0a 08 12 02 48 69 1a 02 18 02", SkrivaProtobuf.write(document).hex())
    }

    @Test
    fun `GIVEN links with any scheme WHEN written and read back THEN every link is kept`() {
        val links = listOf("javascript:alert(1)", "notes://1", "ftp://skriva.dev").map { Mark.Link(it) }
        val content = InlineContent("abc", links.mapIndexed { index, link -> MarkRange(index, index + 1, link) })
        val document = Document(listOf(Paragraph(BlockId(1), content)))

        assertEquals(document, SkrivaProtobuf.read(SkrivaProtobuf.write(document)))
    }

    @Test
    fun `GIVEN a link with no rel WHEN written THEN its default target is left out and the missing rel is kept`() {
        val link = Mark.Link("u", rel = null)
        val document = Document(listOf(Paragraph(BlockId(1), InlineContent("a", listOf(MarkRange(0, 1, link))))))

        assertEquals("0a 0e 12 01 61 1a 09 08 05 18 01 22 01 75 32 00", SkrivaProtobuf.write(document).hex())
    }

    @Test
    fun `GIVEN data from a newer version WHEN read THEN unknown fields kinds and marks are skipped`() {
        val bytes = proto {
            message(DocumentBlocks) {
                number(Kind, 42)
                text(Text, "x")
                number(20, 1)
            }
            message(DocumentBlocks) {
                text(Text, "y")
                message(Marks) {
                    number(MarkKind, 99)
                    number(MarkEnd, 1)
                }
            }
            message(DocumentBlocks) {
                number(Kind, 43)
                message(Children) { text(Text, "z") }
            }
            message(DocumentBlocks) { number(Kind, 44) }
            number(7, 3)
        }

        val expected = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("x")),
                Paragraph(BlockId(2), InlineContent("y")),
                Paragraph(BlockId(3), InlineContent("z")),
            ),
        )
        assertEquals(expected, SkrivaProtobuf.read(bytes))
    }

    @Test
    fun `GIVEN damaged data WHEN read THEN it is repaired the way the other formats repair it`() {
        val bytes = proto {
            message(DocumentBlocks) {
                number(Kind, HeadingKind)
                number(Level, 9)
                text(Text, "Big")
            }
            message(DocumentBlocks) {
                text(Text, "ab")
                message(Marks) {
                    number(MarkStart, 1)
                    number(MarkEnd, 9)
                }
            }
            message(DocumentBlocks) { number(Kind, BulletListKind) }
            message(DocumentBlocks) {
                number(Kind, OrderedListKind)
                message(Children) {
                    number(Kind, ListItemKind)
                    message(Children) {
                        number(Kind, CodeBlockKind)
                        text(Text, "c")
                    }
                }
            }
            message(DocumentBlocks) { number(Kind, CustomKind) }
            message(DocumentBlocks) { number(Kind, BlockquoteKind) }
        }

        val expected = Document(
            listOf(
                Heading(BlockId(1), 6, InlineContent("Big")),
                Paragraph(BlockId(2), InlineContent("ab", listOf(MarkRange(1, 2, Mark.Bold)))),
                OrderedList(BlockId(3), listOf(ListItem(BlockId(4), listOf(Paragraph(BlockId(6)), CodeBlock(BlockId(5), InlineContent("c")))))),
            ),
        )
        assertEquals(expected, SkrivaProtobuf.read(bytes))
    }

    @Test
    fun `GIVEN bytes that are not a document WHEN read THEN it fails with a serialization error`() {
        val broken = listOf(
            byteArrayOf(0x0a, 0x05, 0x12),
            byteArrayOf(0x08),
            byteArrayOf(0x0a, 0x02, 0x10),
            byteArrayOf(-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1),
            byteArrayOf(0x0a, -1, -1, -1, -1, 0x0f),
            byteArrayOf(0x0a, 0x02, 0x08, -1),
            byteArrayOf(0x0a, 0x02, 0x10, 0x01),
            byteArrayOf(0x0a, 0x03, 0x1a, 0x01, 0x08),
            "Hello".encodeToByteArray(),
            "{\"blocks\":[]}".encodeToByteArray(),
        )

        for (bytes in broken) {
            assertFailsWith<SerializationException>(bytes.hex()) { SkrivaProtobuf.read(bytes) }
        }
    }

    @Test
    fun `GIVEN a document inside an app model WHEN encoded with either defaults setting THEN it nests as the same bytes and decodes back`() {
        val document = Document(listOf(Paragraph(BlockId(1), InlineContent("Hi", listOf(MarkRange(0, 2, Mark.Bold))))))
        val page = Page("Home", document)

        for (protoBuf in listOf(ProtoBuf, ProtoBuf { encodeDefaults = true })) {
            val bytes = protoBuf.encodeToByteArray(page)

            assertEquals("0a 04 48 6f 6d 65 12 0a " + SkrivaProtobuf.write(document).hex(), bytes.hex())
            assertEquals(page, protoBuf.decodeFromByteArray<Page>(bytes))
        }
    }

    @Serializable
    private data class Page(
        @ProtoNumber(1) val title: String,
        @ProtoNumber(2) @Serializable(with = ProtobufDocumentSerializer::class) val content: Document,
    )

    private fun ByteArray.hex(): String = joinToString(" ") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    private companion object {
        const val DocumentBlocks = 1
        const val Kind = 1
        const val Text = 2
        const val Marks = 3
        const val Children = 4
        const val Level = 5
        const val MarkKind = 1
        const val MarkStart = 2
        const val MarkEnd = 3
        const val HeadingKind = 1
        const val CodeBlockKind = 2
        const val BlockquoteKind = 4
        const val BulletListKind = 5
        const val OrderedListKind = 6
        const val ListItemKind = 8
        const val CustomKind = 10
    }
}

private class Proto {
    private val bytes = mutableListOf<Byte>()

    fun number(field: Int, value: Int) {
        varint(field shl 3)
        varint(value)
    }

    fun text(field: Int, value: String) = bytes(field, value.encodeToByteArray())

    fun message(field: Int, build: Proto.() -> Unit) = bytes(field, proto(build))

    fun toByteArray(): ByteArray = bytes.toByteArray()

    private fun bytes(field: Int, value: ByteArray) {
        varint(field shl 3 or 2)
        varint(value.size)
        bytes += value.toList()
    }

    private fun varint(value: Int) {
        var rest = value
        while (rest >= 0x80) {
            bytes += (rest and 0x7f or 0x80).toByte()
            rest = rest ushr 7
        }
        bytes += rest.toByte()
    }
}

private fun proto(build: Proto.() -> Unit): ByteArray = Proto().apply(build).toByteArray()
