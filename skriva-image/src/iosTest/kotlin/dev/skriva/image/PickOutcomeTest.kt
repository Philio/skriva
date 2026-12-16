package dev.skriva.image

import kotlinx.coroutines.runBlocking
import platform.Foundation.NSItemProvider
import kotlin.test.Test
import kotlin.test.assertEquals

class PickOutcomeTest {

    @Test
    fun GIVEN_the_photo_picker_WHEN_it_closes_without_a_photo_THEN_the_app_is_told_the_pick_was_cancelled() = runBlocking {
        val outcomes = mutableListOf<String>()

        finishPick(provider = null, onPicked = { outcomes += "picked" }, onCancelled = { outcomes += "cancelled" }, onFailed = { outcomes += "failed" })

        assertEquals(listOf("cancelled"), outcomes)
    }

    @Test
    fun GIVEN_a_picked_item_with_no_image_WHEN_it_is_loaded_THEN_the_app_is_told_the_pick_failed() = runBlocking {
        val outcomes = mutableListOf<String>()

        finishPick(provider = NSItemProvider(), onPicked = { outcomes += "picked" }, onCancelled = { outcomes += "cancelled" }, onFailed = { outcomes += "failed" })

        assertEquals(listOf("failed"), outcomes)
    }
}
