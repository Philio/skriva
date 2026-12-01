package dev.skriva.image

import dev.skriva.editor.sfSymbol
import platform.UIKit.UIImage
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageIconsTest {

    @Test
    fun GIVEN_the_image_icons_WHEN_iOS_draws_them_THEN_they_name_SF_Symbols_that_exist() {
        val missing = listOf(ImageIcons.Image, ImageIcons.Close).filter { icon -> icon.sfSymbol?.let { UIImage.systemImageNamed(it) } == null }

        assertEquals(emptyList(), missing.map { it.name })
    }
}
