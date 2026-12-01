package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale

@Composable
internal actual fun rememberSystemImageLabels(): Map<ImageLabel, String> {
    val locale = Locale.current
    return remember(locale) { systemImageLabels(locale) }
}

internal fun systemImageLabels(locale: Locale): Map<ImageLabel, String> =
    if (locale.language == "en") EnglishTitleCase else emptyMap()

private val EnglishTitleCase = mapOf(
    ImageLabel.AddImage to "Add Image",
    ImageLabel.RemoveImage to "Remove Image",
    ImageLabel.UploadFailed to "Upload Failed",
)
