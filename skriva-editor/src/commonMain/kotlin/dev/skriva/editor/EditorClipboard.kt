package dev.skriva.editor

import androidx.compose.ui.platform.Clipboard
import dev.skriva.core.Document
import dev.skriva.core.Fragment
import dev.skriva.core.customBlocks
import dev.skriva.core.textBlocks
import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.SkrivaHtml
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class EditorClipboard(
    private val clipboard: Clipboard,
    private val scope: CoroutineScope,
    private val fonts: Set<String>,
    private val rules: List<HtmlBlockRule>,
) {

    fun write(fragment: Fragment) {
        val contents = ClipContents(fragment.text, SkrivaHtml.write(Document(fragment.blocks), rules))
        scope.launch { lastCopied = clipboard.writeContents(contents) to fragment }
    }

    fun read(onFragment: (Fragment) -> Unit) {
        scope.launch {
            val contents = clipboard.readContents() ?: return@launch
            pastedFragment(contents, lastCopied, fonts, rules)?.let(onFragment)
        }
    }

    private companion object {
        var lastCopied: Pair<ClipContents, Fragment>? = null
    }
}

internal data class ClipContents(val text: String?, val html: String?)

internal fun pastedFragment(
    contents: ClipContents,
    remembered: Pair<ClipContents, Fragment>?,
    fonts: Set<String>,
    rules: List<HtmlBlockRule> = emptyList(),
): Fragment? {
    val text = contents.text
    if (remembered != null && remembered.first == contents) return remembered.second
    val fromHtml = contents.html
        ?.takeIf { it.isNotBlank() }
        ?.let { SkrivaHtml.read(it, fonts, rules, pasted = true) }
        ?.takeIf { document -> document.textBlocks().any { it.content.text.isNotEmpty() } || document.customBlocks().isNotEmpty() }
        ?.let { Fragment(it.blocks) }
    return fromHtml ?: text?.let(Fragment::plainText)
}

internal expect suspend fun Clipboard.writeContents(contents: ClipContents): ClipContents

internal expect suspend fun Clipboard.readContents(): ClipContents?
