package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale
import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSBundle
import platform.UIKit.UIView

@Composable
internal actual fun rememberSystemLabels(): Map<Label, String> {
    val locale = Locale.current
    return remember(locale) { systemLabels(locale) }
}

internal fun systemLabels(locale: Locale, word: (key: String, lproj: String) -> String? = ::uikitWord): Map<Label, String> {
    val lproj = uikitLproj(locale)
    val words = if (lproj == null) emptyMap() else UIKitKeys.mapNotNull { (label, key) -> word(key, lproj)?.let { label to it } }.toMap()
    val titleCase = if (locale.language == "en") englishTitleCase(british = lproj in BritishLprojs) else emptyMap()
    return titleCase + words
}

internal fun uikitWord(key: String, lproj: String): String? {
    val path = uikitBundle().pathForResource(name = lproj, ofType = "lproj") ?: return null
    val word = NSBundle.bundleWithPath(path)?.localizedStringForKey(key = key, value = Missing, table = null)
    return word?.takeIf { it != Missing }
}

private fun uikitLproj(locale: Locale): String? {
    val uikit = uikitBundle()
    return lprojCandidates(locale).firstOrNull { uikit.pathForResource(name = it, ofType = "lproj") != null }
}

private fun lprojCandidates(locale: Locale): List<String> {
    val language = when (locale.language) {
        "iw" -> "he"
        "in" -> "id"
        "nb", "nn" -> "no"
        "yue" -> "zh"
        else -> locale.language
    }
    val region = locale.region
    val special = when (language) {
        "zh" -> when {
            locale.script == "Hans" -> "zh_CN"
            locale.language == "yue" || region == "HK" || region == "MO" -> "zh_HK"
            locale.script == "Hant" || region == "TW" -> "zh_TW"
            else -> "zh_CN"
        }
        "es" -> "es_419".takeIf { region.isNotEmpty() && region != "ES" }
        else -> null
    }
    return listOfNotNull(special, region.takeIf { it.isNotEmpty() }?.let { "${language}_$it" }, language)
}

@OptIn(BetaInteropApi::class)
private fun uikitBundle(): NSBundle = NSBundle.bundleForClass(UIView.`class`()!!)

private fun englishTitleCase(british: Boolean): Map<Label, String> = mapOf(
    Label.TextStyle to "Text Style",
    Label.DefaultFont to "Default Font",
    Label.ClearColour to if (british) "Remove colour" else "Remove color",
    Label.NumberedList to "Numbered List",
    Label.BulletedList to "Bulleted List",
    Label.DecreaseIndent to "Outdent Text",
    Label.IncreaseIndent to "Indent Text",
    Label.Quote to "Blockquote",
    Label.AlignLeft to "Align Left",
    Label.AlignCentre to if (british) "Centre" else "Center",
    Label.AlignRight to "Align Right",
    Label.MoveBlock to "Drag to Move",
    Label.TextColour to if (british) "Text Colour" else "Text Color",
    Label.CodeBlock to "Code Block",
    Label.InlineCode to "Inline Code",
    Label.ClearFormatting to "Clear Formatting",
    Label.MoveBlocks to "Move Blocks",
    Label.AddLink to "Add Link",
    Label.EditLink to "Edit Link",
)

private val UIKitKeys = mapOf(
    Label.Undo to "Undo",
    Label.Redo to "Redo",
    Label.Cancel to "Cancel",
    Label.Bold to "Bold",
    Label.Italic to "Italic",
    Label.Underline to "Underline",
    Label.TextStyle to "KEYSHORTCUTHUDITEM_FORMAT_TEXT_STYLE",
    Label.Font to "MACMENUITEM_FORMAT_FONT",
    Label.DefaultFont to "FONT_PICKER_DEFAULT_FONT_NAME",
    Label.ClearColour to "Remove color",
    Label.NumberedList to "TEXT_FORMATTING_LIST_STYLE_DECIMAL",
    Label.BulletedList to "TEXT_FORMATTING_LIST_STYLE_DISC",
    Label.DecreaseIndent to "TEXT_FORMATTING_OUTDENT",
    Label.IncreaseIndent to "TEXT_FORMATTING_INDENT",
    Label.Quote to "TEXT_FORMATTING_BLOCKQUOTE_HINT",
    Label.AlignLeft to "UIMENU_FORMAT_MENU_TEXT_ALIGN_LEFT",
    Label.AlignCentre to "UIMENU_FORMAT_MENU_TEXT_CENTER",
    Label.AlignRight to "UIMENU_FORMAT_MENU_TEXT_ALIGN_RIGHT",
    Label.Justify to "UIMENU_FORMAT_MENU_TEXT_JUSTIFY",
)

private val BritishLprojs = setOf("en_GB", "en_AU", "en_CA")

private const val Missing = "\u0000"
