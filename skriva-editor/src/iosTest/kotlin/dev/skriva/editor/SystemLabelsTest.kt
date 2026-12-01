package dev.skriva.editor

import androidx.compose.ui.text.intl.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SystemLabelsTest {

    @Test
    fun GIVEN_German_WHEN_UIKit_has_the_label_THEN_its_own_word_is_used() {
        val labels = systemLabels(Locale("de-DE"))

        assertEquals("Fett", labels[Label.Bold])
        assertEquals("Widerrufen", labels[Label.Undo])
        assertEquals("Linksbündig", labels[Label.AlignLeft])
        assertEquals("Aufzählungsliste", labels[Label.BulletedList])
    }

    @Test
    fun GIVEN_German_WHEN_UIKit_has_no_such_label_THEN_Skriva_uses_its_own() {
        assertNull(systemLabels(Locale("de-DE"))[Label.CodeBlock])
    }

    @Test
    fun GIVEN_British_English_WHEN_the_labels_resolve_THEN_UIKit_spells_centre_the_British_way() {
        assertEquals("Centre", systemLabels(Locale("en-GB"))[Label.AlignCentre])
    }

    @Test
    fun GIVEN_American_English_WHEN_the_labels_resolve_THEN_Skrivas_own_labels_use_title_case() {
        val labels = systemLabels(Locale("en-US"))

        assertEquals("Center", labels[Label.AlignCentre])
        assertEquals("Code Block", labels[Label.CodeBlock])
        assertEquals("Text Color", labels[Label.TextColour])
    }

    @Test
    fun GIVEN_Australian_English_WHEN_the_labels_resolve_THEN_Skrivas_own_labels_use_British_spelling() {
        assertEquals("Text Colour", systemLabels(Locale("en-AU"))[Label.TextColour])
    }

    @Test
    fun GIVEN_Traditional_Chinese_in_Hong_Kong_WHEN_the_labels_resolve_THEN_UIKits_Hong_Kong_words_are_used() {
        assertEquals(uikitWord(key = "Bold", lproj = "zh_HK"), systemLabels(Locale("zh-Hant-HK"))[Label.Bold])
    }

    @Test
    fun GIVEN_Simplified_Chinese_in_Hong_Kong_or_Taiwan_WHEN_the_labels_resolve_THEN_UIKits_Simplified_words_are_used() {
        val simplified = assertNotNull(uikitWord(key = "Bold", lproj = "zh_CN"))

        assertEquals(simplified, systemLabels(Locale("zh-Hans-HK"))[Label.Bold])
        assertEquals(simplified, systemLabels(Locale("zh-Hans-TW"))[Label.Bold])
    }

    @Test
    fun GIVEN_Cantonese_WHEN_the_labels_resolve_THEN_UIKits_Hong_Kong_words_are_used() {
        val hongKong = assertNotNull(uikitWord(key = "UIMENU_FORMAT_MENU_TEXT_ALIGN_LEFT", lproj = "zh_HK"))

        assertEquals(hongKong, systemLabels(Locale("yue-Hant-HK"))[Label.AlignLeft])
        assertEquals(hongKong, systemLabels(Locale("yue"))[Label.AlignLeft])
    }

    @Test
    fun GIVEN_American_English_WHEN_UIKit_lacks_its_words_THEN_the_labels_still_use_UIKits_title_case() {
        val labels = systemLabels(locale = Locale("en-US"), word = { _, _ -> null })

        assertEquals("Numbered List", labels[Label.NumberedList])
        assertEquals("Outdent Text", labels[Label.DecreaseIndent])
        assertEquals("Blockquote", labels[Label.Quote])
        assertEquals("Remove color", labels[Label.ClearColour])
        assertEquals("Center", labels[Label.AlignCentre])
    }

    @Test
    fun GIVEN_British_English_WHEN_UIKit_lacks_its_words_THEN_the_labels_still_use_British_spelling() {
        val labels = systemLabels(locale = Locale("en-GB"), word = { _, _ -> null })

        assertEquals("Remove colour", labels[Label.ClearColour])
        assertEquals("Centre", labels[Label.AlignCentre])
    }
}
