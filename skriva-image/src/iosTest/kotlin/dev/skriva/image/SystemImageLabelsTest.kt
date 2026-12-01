package dev.skriva.image

import androidx.compose.ui.text.intl.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemImageLabelsTest {

    @Test
    fun GIVEN_English_WHEN_the_image_labels_resolve_THEN_they_use_title_case() {
        val labels = systemImageLabels(Locale("en-US"))

        assertEquals("Add Image", labels[ImageLabel.AddImage])
        assertEquals("Remove Image", labels[ImageLabel.RemoveImage])
        assertEquals("Upload Failed", labels[ImageLabel.UploadFailed])
    }

    @Test
    fun GIVEN_German_WHEN_the_image_labels_resolve_THEN_Skrivas_own_translations_are_used() {
        assertTrue(systemImageLabels(Locale("de-DE")).isEmpty())
    }
}
