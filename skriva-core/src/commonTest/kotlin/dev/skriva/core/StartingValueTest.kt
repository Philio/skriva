package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class StartingValueTest {

    @Test
    fun `GIVEN a document starting with a heading WHEN a value is made from it THEN the caret is at the start of the heading`() {
        val value = EditorValue(
            documentOf {
                heading(1, "Title")
                paragraph("Body")
            },
        )

        assertEquals(
            """
            heading 1 "|Title"
            paragraph "Body"
            """.trimIndent(),
            value.render(),
        )
    }

    @Test
    fun `GIVEN a document starting with an image and a list WHEN a value is made from it THEN the caret is at the start of the first item`() {
        val value = EditorValue(
            documentOf {
                custom("image", "src" to "a.png")
                bullets { item { paragraph("First") } }
            },
        )

        assertEquals(
            """
            custom image src="a.png"
            bulletList
              listItem
                paragraph "|First"
            """.trimIndent(),
            value.render(),
        )
    }

    @Test
    fun `GIVEN an empty document WHEN a value is made from it THEN it gets an empty paragraph holding the caret`() {
        val value = EditorValue(Document(emptyList()))

        assertEquals("paragraph \"|\"", value.render())
    }

    @Test
    fun `GIVEN a document with only an image WHEN a value is made from it THEN an empty paragraph with its own id follows it holding the caret`() {
        val value = EditorValue(documentOf { custom("image", "src" to "a.png") })

        assertEquals(
            """
            custom image src="a.png"
            paragraph "|"
            """.trimIndent(),
            value.render(),
        )
        assertEquals(BlockId(2), value.focus)
    }
}
