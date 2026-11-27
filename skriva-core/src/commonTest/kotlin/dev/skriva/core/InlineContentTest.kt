package dev.skriva.core

import kotlin.test.Test
import kotlin.test.assertEquals

class InlineContentTest {

    @Test
    fun `GIVEN bold text WHEN text is inserted at its end THEN the new text is bold`() {
        val content = inline("<b>bold</b>")

        val result = content.replace(4, 4, " more")

        assertEquals("<b>bold more</b>", result.render())
    }

    @Test
    fun `GIVEN a link WHEN text is inserted at its end THEN the new text is not part of the link`() {
        val content = inline("<a>link</a>")

        val result = content.replace(4, 4, "s")

        assertEquals("<a>link</a>s", result.render())
    }

    @Test
    fun `GIVEN a link WHEN text is inserted inside it THEN the link grows`() {
        val content = inline("<a>link</a>")

        val result = content.replace(2, 2, "n")

        assertEquals("<a>linnk</a>", result.render())
    }

    @Test
    fun `GIVEN bold text at the start WHEN text is inserted before it THEN the new text is bold`() {
        val content = inline("<b>bold</b> text")

        val result = content.replace(0, 0, "so ")

        assertEquals("<b>so bold</b> text", result.render())
    }

    @Test
    fun `GIVEN plain text before bold text WHEN text is inserted between them THEN the new text is plain`() {
        val content = inline("a<b>bold</b>")

        val result = content.replace(1, 1, "x")

        assertEquals("ax<b>bold</b>", result.render())
    }

    @Test
    fun `GIVEN a bold word WHEN all of it is replaced THEN the replacement is bold`() {
        val content = inline("<b>bold</b> text")

        val result = content.replace(0, 4, "new")

        assertEquals("<b>new</b> text", result.render())
    }

    @Test
    fun `GIVEN bold text WHEN part of it is deleted THEN the mark shrinks`() {
        val content = inline("<b>bold</b>")

        val result = content.replace(1, 3, "")

        assertEquals("<b>bd</b>", result.render())
    }

    @Test
    fun `GIVEN a marked character WHEN it is deleted THEN no empty mark remains`() {
        val content = inline("a<b>b</b>c")

        val result = content.replace(1, 2, "")

        assertEquals("ac", result.render())
        assertEquals(emptyList(), result.marks)
    }

    @Test
    fun `GIVEN marked text WHEN a slice is taken THEN marks are clipped to it`() {
        val content = inline("<b>bold</b> text")

        val result = content.slice(2, 7)

        assertEquals("<b>ld</b> te", result.render())
    }

    @Test
    fun `GIVEN two pieces ending and starting bold WHEN they are joined THEN one bold mark covers both`() {
        val head = inline("<b>bo</b>")
        val tail = inline("<b>ld</b>")

        val result = head + tail

        assertEquals("<b>bold</b>", result.render())
        assertEquals(1, result.marks.size)
    }

    @Test
    fun `GIVEN a bold word mid text WHEN all of it is replaced THEN the replacement is bold`() {
        val content = inline("a <b>bold</b> b")

        val result = content.replace(2, 6, "new")

        assertEquals("a <b>new</b> b", result.render())
    }

    @Test
    fun `GIVEN bold text WHEN text is inserted inside it with no marks THEN the bold is split around it`() {
        val content = inline("<b>bold</b>")

        val result = content.replace(2, 2, "x", marks = emptySet())

        assertEquals("<b>bo</b>x<b>ld</b>", result.render())
    }

    @Test
    fun `GIVEN plain text WHEN text is inserted with bold THEN only the new text is bold`() {
        val content = inline("ab")

        val result = content.replace(1, 1, "x", marks = setOf(Mark.Bold))

        assertEquals("a<b>x</b>b", result.render())
    }

    @Test
    fun `GIVEN bold text WHEN bold is added over an overlapping range THEN one mark covers both`() {
        val content = inline("a<b>bc</b>d")

        val result = content.addMark(0, 2, Mark.Bold)

        assertEquals("<b>abc</b>d", result.render())
        assertEquals(1, result.marks.size)
    }

    @Test
    fun `GIVEN bold text WHEN bold is removed from its middle THEN bold remains either side`() {
        val content = inline("<b>bold</b>")

        val result = content.removeMark(1, 3, Mark.Bold)

        assertEquals("<b>b</b>ol<b>d</b>", result.render())
    }

    @Test
    fun `GIVEN overlapping marks WHEN text is inserted inside both THEN both grow`() {
        val content = inline("<b>bo<i>ld</i></b>")

        val result = content.replace(3, 3, "x")

        assertEquals("<b>bo<i>lxd</i></b>", result.render())
    }
}
