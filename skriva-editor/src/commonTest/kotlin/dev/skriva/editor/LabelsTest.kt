package dev.skriva.editor

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LabelsTest {

    @Test
    fun GIVEN_one_label_is_set_WHEN_the_labels_resolve_THEN_the_others_stay_as_they_were() = runComposeUiTest {
        lateinit var defaults: ResolvedSkrivaLabels
        lateinit var custom: ResolvedSkrivaLabels
        setContent {
            defaults = SkrivaLabels().resolve()
            custom = SkrivaLabels(bold = "Gras").resolve()
        }

        runOnIdle {
            assertEquals("Gras", custom.bold)
            assertEquals(defaults.copy(bold = "Gras", heading = custom.heading), custom)
        }
    }

    @Test
    fun GIVEN_no_labels_are_set_WHEN_they_resolve_THEN_each_one_has_words() = runComposeUiTest {
        lateinit var labels: ResolvedSkrivaLabels
        setContent { labels = SkrivaLabels().resolve() }

        runOnIdle {
            val words = listOf(labels.undo, labels.bold, labels.checklist, labels.codeBlock, labels.moveBlocks, labels.cancel)
            assertTrue(words.all { it.isNotBlank() }, words.toString())
            assertTrue("2" in labels.heading(2), labels.heading(2))
        }
    }

    @Test
    fun GIVEN_the_editor_only_needs_the_drag_label_WHEN_it_resolves_THEN_it_matches_the_full_set() = runComposeUiTest {
        lateinit var full: ResolvedSkrivaLabels
        lateinit var defaultDrag: String
        lateinit var customDrag: String
        setContent {
            full = SkrivaLabels().resolve()
            defaultDrag = SkrivaLabels().moveBlockLabel()
            customDrag = SkrivaLabels(moveBlock = "Hold to move").moveBlockLabel()
        }

        runOnIdle {
            assertEquals(full.moveBlock, defaultDrag)
            assertEquals("Hold to move", customDrag)
        }
    }
}
