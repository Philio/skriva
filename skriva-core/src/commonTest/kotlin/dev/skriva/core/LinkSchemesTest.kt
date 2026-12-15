package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LinkSchemesTest {

    @Test
    fun `GIVEN the default schemes WHEN links are checked THEN only web email and phone links are allowed`() {
        val allowed = listOf("https://skriva.dev", "HTTP://skriva.dev", "mailto:hello@skriva.dev", "tel:+441234567890")
        val blocked = listOf("ftp://skriva.dev", "javascript:alert(1)", "intent://scan#Intent;end", "file:///etc/hosts", "data:text/html,hi")

        allowed.forEach { assertTrue(LinkSchemes.allows(schemes = LinkSchemes.Default, href = it), it) }
        blocked.forEach { assertFalse(LinkSchemes.allows(schemes = LinkSchemes.Default, href = it), it) }
    }

    @Test
    fun `GIVEN links written in different ways WHEN their scheme is read THEN it is lower case and missing when there is none`() {
        assertEquals("notes", LinkSchemes.schemeOf(" Notes://1"))
        assertEquals("javascript", LinkSchemes.schemeOf("java\tscript:alert(1)"))
        assertNull(LinkSchemes.schemeOf("skriva.dev/docs"))
    }

    @Test
    fun `GIVEN a scheme in another case WHEN links are checked THEN it still matches`() {
        val schemes = setOf("Notes")

        assertTrue(LinkSchemes.allows(schemes = schemes, href = "notes://1"))
        assertFalse(LinkSchemes.allows(schemes = schemes, href = "https://skriva.dev"))
    }

    @Test
    fun `GIVEN schemes written with a colon or spaces WHEN links are checked THEN they do not match`() {
        assertFalse(LinkSchemes.allows(schemes = setOf("notes:"), href = "notes://1"))
        assertFalse(LinkSchemes.allows(schemes = setOf(" notes "), href = "notes://1"))
    }

    @Test
    fun `GIVEN no schemes WHEN links are checked THEN every link is allowed`() {
        assertTrue(LinkSchemes.allows(schemes = null, href = "javascript:alert(1)"))
    }

    @Test
    fun `GIVEN an empty set of schemes WHEN links are checked THEN only links without a scheme are allowed`() {
        assertFalse(LinkSchemes.allows(schemes = emptySet(), href = "https://skriva.dev"))
        assertTrue(LinkSchemes.allows(schemes = emptySet(), href = "/docs"))
    }

    @Test
    fun `GIVEN links without a scheme WHEN checked against the default schemes THEN they are allowed`() {
        assertTrue(LinkSchemes.allows(schemes = LinkSchemes.Default, href = "/docs"))
        assertTrue(LinkSchemes.allows(schemes = LinkSchemes.Default, href = "#top"))
    }

    @Test
    fun `GIVEN a document with links at every depth WHEN its links are filtered THEN only links with other schemes are removed`() {
        val script = Mark.Link("javascript:alert(1)")
        val web = Mark.Link("https://skriva.dev")
        val document = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("bad good", listOf(MarkRange(0, 3, script), MarkRange(4, 8, web), MarkRange(0, 8, Mark.Bold)))),
                BulletList(BlockId(2), listOf(ListItem(BlockId(3), listOf(Paragraph(BlockId(4), InlineContent("bad", listOf(MarkRange(0, 3, script)))))))),
            ),
        )

        val filtered = document.filterLinks(LinkSchemes.Default)

        assertEquals(
            Document(
                listOf(
                    Paragraph(BlockId(1), InlineContent("bad good", listOf(MarkRange(4, 8, web), MarkRange(0, 8, Mark.Bold)))),
                    BulletList(BlockId(2), listOf(ListItem(BlockId(3), listOf(Paragraph(BlockId(4), InlineContent("bad")))))),
                ),
            ),
            filtered,
        )
        assertSame(document, document.filterLinks(null))
    }
}
