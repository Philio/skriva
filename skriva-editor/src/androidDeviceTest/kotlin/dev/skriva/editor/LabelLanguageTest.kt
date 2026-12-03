package dev.skriva.editor

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LabelLanguageTest {

    @Test
    fun GIVEN_a_German_device_WHEN_the_labels_resolve_THEN_undo_redo_and_cancel_use_Androids_own_words() = labelsIn(Locale.GERMANY) { labels ->
        assertEquals("Rückgängig machen", labels.undo)
        assertEquals("Wiederholen", labels.redo)
        assertEquals("Abbrechen", labels.cancel)
    }

    @Test
    fun GIVEN_a_German_device_WHEN_the_labels_resolve_THEN_Skrivas_own_labels_are_German() = labelsIn(Locale.GERMANY) { labels ->
        assertEquals("Fett", labels.bold)
        assertEquals("Überschrift 2", labels.heading(2))
    }

    @Test
    fun GIVEN_a_German_device_WHEN_the_default_fonts_are_named_THEN_their_names_are_German() = labelsIn(Locale.GERMANY) { labels ->
        assertEquals("Schreibmaschine", labels.fontName(SkrivaFonts.Defaults.single { it.key == "typewriter" }))
    }

    @Test
    fun GIVEN_an_app_font_with_its_own_name_WHEN_it_is_named_THEN_its_name_is_kept() = labelsIn(Locale.GERMANY) { labels ->
        val renamed = SkrivaFonts.Defaults.single { it.key == "typewriter" }.copy(label = "Courier")
        assertEquals("Courier", labels.fontName(renamed))
    }

    @Test
    fun GIVEN_a_British_device_WHEN_the_labels_resolve_THEN_centre_has_British_spelling()= labelsIn(Locale.UK) { labels ->
        assertEquals("Centre", labels.alignCentre)
        assertEquals("Text colour", labels.textColour)
    }

    @Test
    fun GIVEN_a_Canadian_device_WHEN_the_labels_resolve_THEN_centre_and_colour_have_Canadian_spelling() = labelsIn(Locale.CANADA) { labels ->
        assertEquals("Centre", labels.alignCentre)
        assertEquals("Text colour", labels.textColour)
    }

    @Test
    fun GIVEN_an_American_device_WHEN_the_labels_resolve_THEN_center_has_American_spelling() = labelsIn(Locale.US) { labels ->
        assertEquals("Center", labels.alignCentre)
        assertEquals("Text color", labels.textColour)
    }

    @Test
    fun GIVEN_Chinese_with_no_script_or_region_WHEN_the_labels_resolve_THEN_they_are_Simplified() = labelsIn(Locale.forLanguageTag("zh")) { labels ->
        assertEquals("撤消", labels.undo)
        assertEquals("粗体", labels.bold)
    }

    @Test
    fun GIVEN_Chinese_in_Singapore_with_no_script_WHEN_the_labels_resolve_THEN_they_are_Simplified() = labelsIn(Locale.forLanguageTag("zh-SG")) { labels ->
        assertEquals("粗体", labels.bold)
    }

    @Test
    fun GIVEN_Cantonese_WHEN_the_labels_resolve_THEN_they_use_Hong_Kong_words() = labelsIn(Locale.forLanguageTag("yue")) { labels ->
        assertEquals("取消復原", labels.redo)
        assertEquals("字體", labels.font)
    }

    private fun labelsIn(locale: Locale, check: (ResolvedSkrivaLabels) -> Unit) = runComposeUiTest {
        val before = Locale.getDefault()
        Locale.setDefault(locale)
        try {
            lateinit var labels: ResolvedSkrivaLabels
            setContent { labels = SkrivaLabels().resolve() }
            runOnIdle { check(labels) }
        } finally {
            Locale.setDefault(before)
        }
    }
}
