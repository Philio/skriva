package dev.skriva.image

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PickedPhotoTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun GIVEN_a_photo_that_breaks_off_part_way_WHEN_it_is_picked_THEN_nothing_is_picked_and_no_file_is_left() = runBlocking {
        val uri = TestImageProvider.add { writer ->
            FileOutputStream(writer.fileDescriptor).write(byteArrayOf(1, 2, 3))
            writer.closeWithError("Broken off")
        }
        val before = imageFiles()

        val picked = pickedPhoto(context = context, uri = uri)

        assertNull(picked)
        assertEquals(before, imageFiles())
    }

    @Test
    fun GIVEN_a_photo_being_picked_WHEN_the_pick_is_cancelled_while_it_is_copied_THEN_no_file_is_left() = runBlocking {
        val opened = CountDownLatch(1)
        val finish = CountDownLatch(1)
        val uri = TestImageProvider.add { writer ->
            FileOutputStream(writer.fileDescriptor).write(byteArrayOf(1, 2, 3))
            opened.countDown()
            finish.await(5, TimeUnit.SECONDS)
            writer.close()
        }
        val before = imageFiles()

        val pick = launch(Dispatchers.Default) { pickedPhoto(context = context, uri = uri) }
        assertTrue(opened.await(5, TimeUnit.SECONDS))
        pick.cancel()
        finish.countDown()
        pick.join()

        assertEquals(before, imageFiles())
    }

    @Test
    fun GIVEN_the_photo_picker_WHEN_it_closes_without_a_photo_THEN_the_app_is_told_the_pick_was_cancelled() = runBlocking {
        val outcomes = mutableListOf<String>()

        finishPick(context = context, uri = null, onPicked = { outcomes += "picked" }, onCancelled = { outcomes += "cancelled" }, onFailed = { outcomes += "failed" })

        assertEquals(listOf("cancelled"), outcomes)
    }

    @Test
    fun GIVEN_a_photo_that_breaks_off_part_way_WHEN_it_is_picked_THEN_the_app_is_told_the_pick_failed() = runBlocking {
        val uri = TestImageProvider.add { writer ->
            FileOutputStream(writer.fileDescriptor).write(byteArrayOf(1, 2, 3))
            writer.closeWithError("Broken off")
        }
        val outcomes = mutableListOf<String>()

        finishPick(context = context, uri = uri, onPicked = { outcomes += "picked" }, onCancelled = { outcomes += "cancelled" }, onFailed = { outcomes += "failed" })

        assertEquals(listOf("failed"), outcomes)
    }

    @Test
    fun GIVEN_a_photo_that_copies_but_is_not_an_image_WHEN_it_is_picked_THEN_the_app_is_told_the_pick_failed_and_no_file_is_left() = runBlocking {
        val uri = TestImageProvider.add { writer ->
            FileOutputStream(writer.fileDescriptor).use { it.write("not a picture".encodeToByteArray()) }
            writer.close()
        }
        val before = imageFiles()
        val outcomes = mutableListOf<String>()

        finishPick(context = context, uri = uri, onPicked = { outcomes += "picked" }, onCancelled = { outcomes += "cancelled" }, onFailed = { outcomes += "failed" })

        assertEquals(listOf("failed"), outcomes)
        assertEquals(before, imageFiles())
    }

    private fun imageFiles(): Set<String> = File(context.cacheDir, "skriva-images").list()?.toSet().orEmpty()
}
