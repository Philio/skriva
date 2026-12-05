package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.platform.Clipboard
import dev.skriva.core.Document
import dev.skriva.core.Fragment
import dev.skriva.core.LinkSchemes
import dev.skriva.core.customBlocks
import dev.skriva.core.filterLinks
import dev.skriva.core.textBlocks
import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.SkrivaHtml
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class EditorClipboard(
    private val clipboard: Clipboard,
    private val scope: CoroutineScope,
    private val fonts: Set<String>,
    private val rules: List<HtmlBlockRule>,
    private val linkSchemes: Set<String>?,
    private val reader: PastedContentReader,
    private val pastes: () -> List<PasteAction>,
) {

    val mimeTypes: Set<String> get() = pastes().flatMapTo(LinkedHashSet()) { it.mimeTypes }

    fun accepts(mimeType: String): Boolean = pastes().any { it.accepts(mimeType) }

    fun write(fragment: Fragment) {
        val contents = ClipContents(fragment.text, SkrivaHtml.write(document = Document(fragment.blocks), rules = rules, linkSchemes = linkSchemes))
        scope.launch { lastCopied = clipboard.writeContents(contents) to fragment }
    }

    fun read(onFragment: (Fragment) -> Unit) {
        scope.launch {
            val contents = clipboard.readContents()
            val rich = contents?.let { pastedFragment(contents = it, remembered = lastCopied, fonts = fonts, rules = rules, linkSchemes = linkSchemes, plainText = false) }
            val pasted = if (rich == null && pastes().isNotEmpty()) reader.read(clipboard, ::accepts) else emptyList()
            when {
                rich != null -> onFragment(rich)
                pasted.isNotEmpty() -> pasted.forEach { deliver(it) }
                else -> contents?.text?.let { onFragment(Fragment.plainText(it)) }
            }
        }
    }

    fun receive(content: SkrivaPastedContent, onDone: () -> Unit): Boolean {
        if (!scope.isActive || !accepts(content.mimeType)) return false
        scope.launch { deliver(content) }.invokeOnCompletion { onDone() }
        return true
    }

    private suspend fun deliver(content: SkrivaPastedContent) {
        pastes().firstOrNull { it.accepts(content.mimeType) }?.action?.invoke(content)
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
    linkSchemes: Set<String>? = LinkSchemes.Default,
    plainText: Boolean = true,
): Fragment? {
    val text = contents.text
    if (remembered != null && remembered.first == contents) return Fragment(Document(remembered.second.blocks).filterLinks(linkSchemes).blocks)
    val fromHtml = contents.html
        ?.takeIf { it.isNotBlank() }
        ?.let { SkrivaHtml.read(html = it, fonts = fonts, rules = rules, pasted = true, linkSchemes = linkSchemes) }
        ?.takeIf { document -> document.textBlocks().any { it.content.text.isNotEmpty() } || document.customBlocks().isNotEmpty() }
        ?.let { Fragment(it.blocks) }
    return fromHtml ?: text?.takeIf { plainText }?.let(Fragment::plainText)
}

internal class PasteAction(val mimeTypes: Set<String>, val action: suspend (SkrivaPastedContent) -> Unit) {
    fun accepts(mimeType: String): Boolean = mimeTypes.any { it.matchesMimeType(mimeType) }
}

@Composable
internal fun rememberPasteActions(state: SkrivaEditorState, extensions: List<SkrivaExtension>): List<PasteAction> =
    extensions.flatMap { it.pastes }.map { paste -> key(paste.mimeTypes) { PasteAction(paste.mimeTypes, paste.rememberAction(state)) } }

private fun String.matchesMimeType(mimeType: String): Boolean {
    val wanted = split('/').takeIf { it.size == 2 } ?: return false
    val actual = mimeType.substringBefore(';').trim().split('/').takeIf { it.size == 2 } ?: return false
    return wanted.zip(actual).all { (want, have) -> want == "*" || want.equals(have, ignoreCase = true) }
}

internal fun interface PastedContentReader {
    suspend fun read(clipboard: Clipboard, accepts: (String) -> Boolean): List<SkrivaPastedContent>
}

@Composable
internal expect fun rememberPastedContentReader(): PastedContentReader

internal expect suspend fun Clipboard.writeContents(contents: ClipContents): ClipContents

internal expect suspend fun Clipboard.readContents(): ClipContents?
