package dev.skriva.image

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.editor.ResolvedSkrivaLabels
import dev.skriva.editor.SkrivaLabels
import dev.skriva.editor.resolve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CustomToolbarLabelsTest {

    @Test
    fun GIVEN_a_toolbar_built_outside_Skriva_WHEN_it_asks_for_Skrivas_labels_THEN_it_gets_the_apps_words_and_Skrivas_for_the_rest() = runComposeUiTest {
        lateinit var labels: ResolvedSkrivaLabels
        setContent { labels = SkrivaLabels(bold = "Gras").resolve() }

        runOnIdle {
            assertEquals("Gras", labels.bold)
            assertTrue(labels.undo.isNotBlank(), labels.undo)
        }
    }

    @Test
    fun GIVEN_an_image_button_of_the_apps_own_WHEN_it_asks_for_the_image_labels_THEN_it_gets_the_apps_words_and_Skrivas_for_the_rest() = runComposeUiTest {
        lateinit var labels: ResolvedSkrivaImageLabels
        setContent { labels = SkrivaImageLabels(addImage = "Add photo").resolve() }

        runOnIdle {
            assertEquals("Add photo", labels.addImage)
            assertTrue(labels.removeImage.isNotBlank(), labels.removeImage)
        }
    }
}
