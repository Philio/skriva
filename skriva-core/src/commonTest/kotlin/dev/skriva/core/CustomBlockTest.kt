package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CustomBlockTest {

    private val image = CustomBlock(BlockId(0), "image", mapOf("src" to "a.png"))

    @Test
    fun `GIVEN a caret inside a paragraph WHEN a custom block is inserted THEN the paragraph splits around it`() {
        val value = editor { paragraph("Ab|ove") }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            paragraph "Ab"
            custom image src="a.png"
            paragraph "|ove"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of a paragraph WHEN a custom block is inserted THEN it goes before the paragraph without an empty line`() {
        val value = editor { paragraph("|Below") }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            custom image src="a.png"
            paragraph "|Below"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret on an empty line above a heading WHEN a custom block is inserted THEN it takes the line's place and the caret moves to the heading`() {
        val value = editor {
            paragraph("|")
            heading(1, "Title")
        }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            custom image src="a.png"
            heading 1 "|Title"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret on an empty last line WHEN a custom block is inserted THEN the line stays below it to type on`() {
        val value = editor {
            paragraph("Above")
            paragraph("|")
        }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            paragraph "Above"
            custom image src="a.png"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the end of the last paragraph WHEN a custom block is inserted THEN an empty line follows it to type on`() {
        val value = editor { paragraph("Above|") }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            paragraph "Above"
            custom image src="a.png"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret on an empty last line of a quote WHEN a custom block is inserted THEN the line stays in the quote to type on`() {
        val value = editor {
            quote {
                paragraph("Quoted")
                paragraph("|")
            }
            paragraph("After")
        }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            blockquote
              paragraph "Quoted"
              custom image src="a.png"
              paragraph "|"
            paragraph "After"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret on an empty line above another custom block WHEN a custom block is inserted THEN the line stays between them to type on`() {
        val value = editor {
            paragraph("|")
            custom("image", "src" to "b.png")
        }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            custom image src="a.png"
            paragraph "|"
            custom image src="b.png"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of a heading WHEN a custom block is inserted THEN the heading keeps its level below it`() {
        val value = editor { heading(2, "|Title") }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            custom image src="a.png"
            heading 2 "|Title"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret inside a code block WHEN a rule is inserted THEN the code block splits around it`() {
        val value = editor { code("val a|\nval b", "kotlin") }

        val result = value.insertHorizontalRule()

        assertEquals(
            """
            codeBlock kotlin "val a"
            horizontalRule
            codeBlock kotlin "|\nval b"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a caret at the start of a list item WHEN a custom block is inserted THEN the item still starts with a paragraph`() {
        val value = editor { bullets { item { paragraph("|Item") } } }

        val result = value.insertCustomBlock("image", mapOf("src" to "a.png"))

        assertEquals(
            """
            bulletList
              listItem
                paragraph ""
                custom image src="a.png"
                paragraph "|Item"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a custom block before the paragraph WHEN the character before its start is deleted THEN the custom block is removed`() {
        val value = editor {
            paragraph("Above")
            custom("image", "src" to "a.png")
            paragraph("|Below")
        }

        val result = value.deleteSurroundingText(1, 0)

        assertEquals(
            """
            paragraph "Above"
            paragraph "|Below"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a selection across a custom block WHEN it is copied and pasted mid paragraph THEN the custom block comes too`() {
        val source = editor {
            paragraph("On^e")
            custom("image", "src" to "a.png")
            paragraph("Tw|o")
        }
        val target = editor { paragraph("A|B") }

        val result = target.paste(source.copySelection()!!)

        assertEquals(
            """
            paragraph "Ae"
            custom image src="a.png"
            paragraph "Tw|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a fragment holding only a custom block WHEN it is pasted mid paragraph THEN the paragraph splits around it`() {
        val target = editor { paragraph("A|B") }

        val result = target.paste(Fragment(listOf(image)))

        assertEquals(
            """
            paragraph "A"
            custom image src="a.png"
            paragraph "|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a fragment starting with a custom block WHEN it is pasted mid paragraph THEN the custom block stays before the pasted text`() {
        val target = editor { paragraph("A|B") }

        val result = target.paste(Fragment(listOf(image, Paragraph(BlockId(0), InlineContent("x")))))

        assertEquals(
            """
            paragraph "A"
            custom image src="a.png"
            paragraph "x|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a fragment ending with a custom block WHEN it is pasted mid paragraph THEN the text after the caret moves below it`() {
        val target = editor { paragraph("A|B") }

        val result = target.paste(Fragment(listOf(Paragraph(BlockId(0), InlineContent("x")), image)))

        assertEquals(
            """
            paragraph "Ax"
            custom image src="a.png"
            paragraph "|B"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN custom blocks inside containers WHEN the document is mapped THEN every block is reached`() {
        val document = editor {
            custom("image", "src" to "a.png")
            quote { custom("image", "src" to "a.png") }
            paragraph("|")
        }.document

        val mapped = document.mapBlocks { block ->
            if (block is CustomBlock) block.copy(attrs = mapOf("src" to "b.png")) else block
        }

        assertEquals(
            listOf("b.png", "b.png"),
            mapped.leaves().filterIsInstance<CustomBlock>().map { it.attrs.getValue("src") },
        )
    }

    @Test
    fun `GIVEN an edit after a custom block WHEN the history is rewritten and the edit undone THEN the earlier value comes back rewritten`() {
        val before = editor {
            custom("image", "src" to "local.png")
            paragraph("|")
        }
        val after = before.commitText("x")
        val history = History().record(before, after, at = 0, typing = false)
        val remote: (EditorValue) -> EditorValue = { value ->
            value.copy(
                document = value.document.mapBlocks { block ->
                    if (block is CustomBlock) block.copy(attrs = mapOf("src" to "remote.png")) else block
                },
            )
        }

        val (_, undone) = history.rewrite(remote).undo(remote(after))!!

        assertEquals(
            """
            custom image src="remote.png"
            paragraph "|"
            """.trimIndent(),
            undone.render(),
        )
    }

    @Test
    fun `GIVEN a custom block after a list WHEN it is removed THEN the list and the caret are untouched`() {
        val value = editor {
            bullets { item { paragraph("It|em") } }
            custom("image", "src" to "a.png")
        }

        val result = value.removeCustomBlock(value.document.customBlocks().single().id)

        assertEquals(
            """
            bulletList
              listItem
                paragraph "It|em"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN a custom block WHEN its attributes are updated THEN only that block changes`() {
        val value = editor {
            custom("image", "src" to "a.png")
            custom("image", "src" to "b.png")
            paragraph("|")
        }

        val result = value.updateCustomBlock(value.document.customBlocks().first().id, mapOf("src" to "c.png"))

        assertEquals(
            """
            custom image src="c.png"
            custom image src="b.png"
            paragraph "|"
            """.trimIndent(),
            result.render(),
        )
    }

    @Test
    fun `GIVEN custom blocks at any depth WHEN listed THEN they come back in document order`() {
        val document = editor {
            custom("image", "src" to "a.png")
            quote { bullets { item { paragraph("|") } } }
            tasks { task { paragraph(""); custom("embed", "id" to "b") } }
        }.document

        assertEquals(listOf("image", "embed"), document.customBlocks().map { it.type })
    }
}
