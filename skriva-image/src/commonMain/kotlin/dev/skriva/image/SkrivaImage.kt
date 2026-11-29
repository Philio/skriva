package dev.skriva.image

import androidx.compose.runtime.Immutable
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.customBlocks
import dev.skriva.core.insertCustomBlock
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.HtmlElement

@Immutable
data class SkrivaImage(
    val src: String,
    val alt: String? = null,
    val title: String? = null,
    val width: Int? = null,
    val height: Int? = null,
) {
    val attrs: Map<String, String>
        get() = buildMap {
            put("src", src)
            alt?.let { put("alt", it) }
            title?.let { put("title", it) }
            width?.let { put("width", it.toString()) }
            height?.let { put("height", it.toString()) }
        }

    companion object {
        const val Type = "image"

        fun from(block: CustomBlock): SkrivaImage? {
            if (block.type != Type) return null
            val src = block.attrs["src"] ?: return null
            return SkrivaImage(src, block.attrs["alt"], block.attrs["title"], block.attrs["width"]?.toIntOrNull(), block.attrs["height"]?.toIntOrNull())
        }
    }
}

fun Document.images(): List<SkrivaImage> = customBlocks().mapNotNull(SkrivaImage::from)

fun SkrivaEditorState.insertImage(image: SkrivaImage) = edit { it.insertCustomBlock(SkrivaImage.Type, image.attrs) }

internal object ImageHtml : HtmlBlockRule {
    override val type = SkrivaImage.Type
    override val tags = setOf("img")

    override fun write(attrs: Map<String, String>) = HtmlElement("img", attrs.filterKeys { it in ImageAttributes })

    override fun read(element: HtmlElement): Map<String, String>? {
        val attributes = element.attributes
        val src = attributes["src"]?.trim()?.takeIf { it.isWebAddress() || it.isPickedFile() } ?: return null
        fun size(name: String) = attributes[name]?.trim()?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.toIntOrNull()
        return SkrivaImage(
            src = src,
            alt = attributes["alt"]?.takeIf { it.isNotEmpty() },
            title = attributes["title"]?.takeIf { it.isNotEmpty() },
            width = size("width"),
            height = size("height"),
        ).attrs
    }
}

private val ImageAttributes = setOf("src", "alt", "title", "width", "height")

private fun String.isWebAddress(): Boolean = startsWith("https://", ignoreCase = true) || startsWith("http://", ignoreCase = true)

private fun String.isPickedFile(): Boolean =
    PickedFile.matches(this) && !contains("..") && !contains("%2e", ignoreCase = true)

private val PickedFile = Regex("^file:///[^?#]*/skriva-images/[A-Za-z0-9-]+\\.[A-Za-z0-9]+$", RegexOption.IGNORE_CASE)
