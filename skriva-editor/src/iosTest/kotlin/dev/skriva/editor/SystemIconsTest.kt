package dev.skriva.editor

import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import platform.UIKit.UIImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class SystemIconsTest {

    @Test
    fun GIVEN_each_of_Skrivas_icons_WHEN_iOS_draws_it_THEN_it_names_an_SF_Symbol_that_exists() {
        val icons = with(SkrivaIcons) {
            listOf(
                Undo, Redo, Bold, Italic, Underline, Strikethrough, Code, CodeBlock, NumberedList, BulletedList, Checklist,
                IndentDecrease, IndentIncrease, Quote, AlignLeft, AlignCenter, AlignRight, AlignJustify, TextColour, Highlight,
                ClearColour, DragHandle, Reorder, HorizontalRule, TextStyle, Font, Link, ClearFormatting, Add, ArrowDropDown,
            )
        }

        val missing = icons.filter { icon -> icon.sfSymbol?.let { UIImage.systemImageNamed(it) } == null }

        assertEquals(emptyList(), missing.map { it.name })
    }

    @Test
    fun GIVEN_an_app_icon_with_an_SF_Symbol_WHEN_iOS_draws_it_THEN_it_draws_the_symbol() = runComposeUiTest {
        val icon = SkrivaIcons.symbol(name = "Watch", pathData = "M0-960h960v960H0Z", sfSymbol = "eye")
        var painter: Painter? = null
        setContent { painter = rememberSystemIcon(icon) }

        runOnIdle { assertNotNull(painter) }
    }

    @Test
    fun GIVEN_a_symbol_already_drawn_WHEN_it_is_drawn_again_THEN_the_same_image_is_reused() {
        val first = symbolBitmap(name = "bold", small = false, scale = 3.0)

        assertSame(first, symbolBitmap(name = "bold", small = false, scale = 3.0))
    }

    @Test
    fun GIVEN_an_icon_without_an_SF_Symbol_WHEN_iOS_draws_it_THEN_it_draws_the_vector() = runComposeUiTest {
        val icon = SkrivaIcons.symbol(name = "Square", pathData = "M0-960h960v960H0Z")
        var painter: Painter? = null
        setContent { painter = rememberSystemIcon(icon) }

        runOnIdle { assertNull(painter) }
    }
}
