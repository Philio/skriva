@file:OptIn(ExperimentalForeignApi::class)

package dev.skriva.image

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.runBlocking
import platform.CoreFoundation.CFDataCreateMutable
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.kCFNumberIntType
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.CFBridgingRelease
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.ImageIO.CGImageDestinationAddImage
import platform.ImageIO.CGImageDestinationCreateWithData
import platform.ImageIO.CGImageDestinationFinalize
import platform.ImageIO.kCGImagePropertyOrientation
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIRectFill
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageConversionTest {

    @Test
    fun GIVEN_a_JPEG_stored_sideways_WHEN_picked_THEN_the_file_is_kept_with_its_sides_swapped() = runBlocking {
        val photo = encoded(type = "public.jpeg", frames = listOf(drawn(width = 40.0, height = 20.0)), orientation = 6)

        val picked = pickedImage(fileOf(photo))!!

        assertEquals("image/jpeg", picked.mimeType)
        assertEquals(20 to 40, picked.width to picked.height)
        assertContentEquals(photo.toByteArray(), picked.bytes())
    }

    @Test
    fun GIVEN_a_transparent_PNG_WHEN_picked_THEN_the_file_is_kept_as_a_PNG() = runBlocking {
        val image = encoded(type = "public.png", frames = listOf(drawn(width = 40.0, height = 20.0, filled = 0.5)))

        val picked = pickedImage(fileOf(image))!!

        assertEquals("image/png", picked.mimeType)
        assertEquals(40 to 20, picked.width to picked.height)
        assertTrue(picked.uri.endsWith(".png"))
        assertContentEquals(image.toByteArray(), picked.bytes())
    }

    @Test
    fun GIVEN_an_animated_GIF_WHEN_picked_THEN_the_file_is_kept_with_both_frames() = runBlocking {
        val frames = listOf(drawn(width = 40.0, height = 20.0), drawn(width = 40.0, height = 20.0, colour = UIColor.blueColor))
        val animation = encoded(type = "com.compuserve.gif", frames = frames)

        val picked = pickedImage(fileOf(animation))!!

        assertEquals("image/gif", picked.mimeType)
        assertEquals(40 to 20, picked.width to picked.height)
        assertContentEquals(animation.toByteArray(), picked.bytes())
    }

    @Test
    fun GIVEN_a_WebP_image_WHEN_picked_THEN_the_file_is_kept() = runBlocking {
        val picked = pickedImage(fileOf(redWebp.toNSData()))!!

        assertEquals("image/webp", picked.mimeType)
        assertEquals(4 to 2, picked.width to picked.height)
        assertContentEquals(redWebp, picked.bytes())
    }

    @Test
    fun GIVEN_a_kept_PNG_WHEN_picked_THEN_its_file_is_moved_into_place_rather_than_copied() {
        val file = fileOf(encoded(type = "public.png", frames = listOf(drawn(width = 40.0, height = 20.0))))

        val picked = pickedImage(file)!!

        assertFalse(testFileExists(file.path!!))
        assertTrue(testFileExists(NSURL.URLWithString(picked.uri)!!.path!!))
    }

    @Test
    fun GIVEN_a_PNG_cut_in_half_WHEN_picked_THEN_nothing_is_picked_and_its_file_is_removed() {
        val image = encoded(type = "public.png", frames = listOf(drawn(width = 40.0, height = 20.0, filled = 0.5))).toByteArray()
        val file = fileOf(image.copyOf(image.size / 2).toNSData())

        val picked = pickedImage(file)

        assertNull(picked)
        assertFalse(testFileExists(file.path!!))
    }

    @Test
    fun GIVEN_a_HEIC_photo_stored_sideways_WHEN_picked_THEN_it_becomes_an_upright_JPEG_with_its_sides_swapped() = runBlocking {
        val photo = encoded(type = "public.heic", frames = listOf(drawn(width = 40.0, height = 20.0)), orientation = 6)

        val picked = pickedImage(fileOf(photo))!!

        assertEquals("image/jpeg", picked.mimeType)
        assertEquals(20 to 40, picked.width to picked.height)
        assertTrue(picked.uri.startsWith("file://"))
        assertEquals(listOf(0xFF.toByte(), 0xD8.toByte()), picked.bytes().take(2))
    }

    @Test
    fun GIVEN_a_HEIC_photo_larger_than_the_limit_WHEN_picked_THEN_its_longest_side_shrinks_to_the_limit() = runBlocking {
        val photo = encoded(type = "public.heic", frames = listOf(drawn(width = 400.0, height = 200.0)))

        val picked = pickedImage(file = fileOf(photo), maxSide = 100)!!

        assertEquals(100 to 50, picked.width to picked.height)
    }

    @Test
    fun GIVEN_a_HEIC_photo_WHEN_converted_THEN_the_HEIC_file_is_removed() {
        val file = fileOf(encoded(type = "public.heic", frames = listOf(drawn(width = 40.0, height = 20.0))))

        pickedImage(file)!!

        assertFalse(testFileExists(file.path!!))
    }

    private fun drawn(width: Double, height: Double, colour: UIColor = UIColor.redColor, filled: Double = 1.0): UIImage {
        val format = UIGraphicsImageRendererFormat.defaultFormat()
        format.scale = 1.0
        return UIGraphicsImageRenderer(CGSizeMake(width, height), format).imageWithActions {
            colour.setFill()
            UIRectFill(CGRectMake(0.0, 0.0, width * filled, height))
        }
    }

    private fun encoded(type: String, frames: List<UIImage>, orientation: Int = 1): NSData {
        val data = CFDataCreateMutable(null, 0)
        val identifier = CFStringCreateWithCString(null, type, kCFStringEncodingUTF8)
        val destination = CGImageDestinationCreateWithData(data, identifier, frames.size.toULong(), null)!!
        val number = memScoped { CFNumberCreate(null, kCFNumberIntType, alloc<IntVar>().apply { value = orientation }.ptr) }
        val properties = CFDictionaryCreateMutable(null, 1, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        CFDictionarySetValue(properties, kCGImagePropertyOrientation, number)
        frames.forEach { CGImageDestinationAddImage(destination, it.CGImage, properties) }
        val finished = CGImageDestinationFinalize(destination)
        CFRelease(properties)
        CFRelease(number)
        CFRelease(destination)
        CFRelease(identifier)
        assertTrue(finished)
        return CFBridgingRelease(data) as NSData
    }

    private val redWebp = byteArrayOf(
        82, 73, 70, 70, 28, 0, 0, 0, 87, 69, 66, 80, 86, 80, 56, 76, 15, 0, 0, 0, 47, 3, 64, 0,
        0, 7, 16, -27, -113, -2, 7, 34, -94, -1, 1, 0,
    )
}
