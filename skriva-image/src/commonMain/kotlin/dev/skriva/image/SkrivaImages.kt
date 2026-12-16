package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import dev.skriva.core.Block
import dev.skriva.core.CustomBlock
import dev.skriva.editor.SkrivaBlockType
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaExtension
import dev.skriva.editor.SkrivaInsert
import dev.skriva.editor.SkrivaPaste

class SkrivaImages(
    val onImagePicked: ((PickedImage) -> Unit)? = null,
    val onPickCancelled: (() -> Unit)? = null,
    val onPickFailed: (() -> Unit)? = null,
    val uploads: Map<String, ImageUpload> = emptyMap(),
    val onRetry: ((uri: String) -> Unit)? = null,
    val labels: SkrivaImageLabels = SkrivaImageLabels(),
) : SkrivaExtension {
    override val blocks: List<SkrivaBlockType> = listOf(
        SkrivaBlockType(SkrivaImage.Type, ImageHtml) { ImageBlock(this@SkrivaImages) },
    )

    override val inserts: List<SkrivaInsert> = listOf(
        SkrivaInsert(label = { labels.resolve().image }, icon = ImageIcons.Image, key = SkrivaImage.Type) { state -> rememberAddImage(state = state, images = this@SkrivaImages) },
    )

    override val pastes: List<SkrivaPaste> = listOf(
        SkrivaPaste(mimeTypes = setOf("image/*")) { state -> rememberPasteImage(state = state, images = this@SkrivaImages) },
    )

    fun add(state: SkrivaEditorState, image: PickedImage) {
        state.insertImage(SkrivaImage(image.uri, width = image.width, height = image.height))
        onImagePicked?.invoke(image)
    }

    @Composable
    override fun Effects(state: SkrivaEditorState) {
        val uploaded = remember(uploads) { uploads.mapNotNull { (uri, upload) -> (upload as? ImageUpload.Uploaded)?.let { uri to it.url } } }
        LaunchedEffect(state, uploaded) {
            uploaded.forEach { (uri, url) -> state.rewriteBlocks { block -> block.withSource(uri, url) } }
        }
    }

    internal fun uploadOf(src: String): ImageUpload? = uploads[src]
}

private fun Block.withSource(from: String, to: String): Block =
    if (this is CustomBlock && type == SkrivaImage.Type && attrs["src"] == from) copy(attrs = attrs + ("src" to to)) else this

sealed interface ImageUpload {
    data object Uploading : ImageUpload
    data object Failed : ImageUpload
    data class Uploaded(val url: String) : ImageUpload
}

class PickedImage(
    val uri: String,
    val mimeType: String,
    val width: Int?,
    val height: Int?,
    private val read: suspend () -> ByteArray,
) {
    suspend fun bytes(): ByteArray = read()
}

@Immutable
data class SkrivaImageLabels(
    val addImage: String? = null,
    val image: String? = null,
    val removeImage: String? = null,
    val uploading: String? = null,
    val uploadFailed: String? = null,
    val retry: String? = null,
    val remove: String? = null,
)
