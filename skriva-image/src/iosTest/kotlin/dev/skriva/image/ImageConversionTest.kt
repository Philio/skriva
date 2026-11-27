@file:OptIn(ExperimentalForeignApi::class)

package dev.skriva.image

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIRectFill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImageConversionTest {

    @Test
    fun GIVEN_a_photo_stored_sideways_WHEN_converted_THEN_it_becomes_an_upright_JPEG_with_its_sides_swapped() = runBlocking {
        val format = UIGraphicsImageRendererFormat.defaultFormat()
        format.scale = 1.0
        val stored = UIGraphicsImageRenderer(CGSizeMake(40.0, 20.0), format).imageWithActions {
            UIColor.redColor.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, 40.0, 20.0))
        }
        val sideways = UIImage.imageWithCGImage(stored.CGImage, 1.0, UIImageOrientation.UIImageOrientationRight)
        val photo = UIImageJPEGRepresentation(sideways, 0.9)!!

        val picked = uprightJpeg(photo)!!

        assertEquals(20 to 40, picked.width to picked.height)
        assertEquals("image/jpeg", picked.mimeType)
        assertTrue(picked.uri.startsWith("file://"))
        assertEquals(listOf(0xFF.toByte(), 0xD8.toByte()), picked.bytes().take(2))
    }

    @Test
    fun GIVEN_a_photo_larger_than_the_limit_WHEN_converted_THEN_its_longest_side_shrinks_to_the_limit() = runBlocking {
        val format = UIGraphicsImageRendererFormat.defaultFormat()
        format.scale = 1.0
        val large = UIGraphicsImageRenderer(CGSizeMake(400.0, 200.0), format).imageWithActions {
            UIColor.blueColor.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, 400.0, 200.0))
        }

        val picked = uprightJpeg(UIImageJPEGRepresentation(large, 0.9)!!, maxSide = 100)!!

        assertEquals(100 to 50, picked.width to picked.height)
    }
}
