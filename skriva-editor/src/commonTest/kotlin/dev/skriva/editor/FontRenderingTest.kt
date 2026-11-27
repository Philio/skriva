package dev.skriva.editor

import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.graphics.Color
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FontRenderingTest {

    private val colors = SkrivaEditorColors(
        textColor = Color.Black,
        cursorColor = Color.Blue,
        selectionColors = TextSelectionColors(handleColor = Color.Blue, backgroundColor = Color.Blue),
        linkColor = Color.Blue,
        quoteBarColor = Color.Gray,
        codeBlockContainerColor = Color.LightGray,
        inlineCodeContainerColor = Color.LightGray,
        dividerColor = Color.Gray,
        checkboxColor = Color.Blue,
        checkmarkColor = Color.White,
        loupeContainerColor = Color.White,
        loupeBorderColor = Color.Gray,
    )

    @Test
    fun GIVEN_text_in_a_known_font_WHEN_it_is_styled_THEN_it_uses_that_fonts_family() {
        val style = SkrivaConfig().editorStyle(colors, SkrivaTypography.Default)
        val content = InlineContent("Hi", listOf(MarkRange(0, 2, Mark.TextStyle(font = "serif"))))

        val span = content.annotated(style, null).spanStyles.single().item

        assertEquals(style.fonts.first { it.key == "serif" }.family, span.fontFamily)
    }

    @Test
    fun GIVEN_text_in_an_unknown_font_WHEN_it_is_styled_THEN_it_falls_back_to_the_system_font() {
        val content = InlineContent("Hi", listOf(MarkRange(0, 2, Mark.TextStyle(font = "comic-sans"))))

        val span = content.annotated(SkrivaConfig().editorStyle(colors, SkrivaTypography.Default), null).spanStyles.single().item

        assertNull(span.fontFamily)
    }
}
