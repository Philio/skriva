package dev.skriva.image

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateMapOf
import dev.skriva.core.Block
import dev.skriva.core.CustomBlock
import dev.skriva.editor.SkrivaBlockType
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaExtension
import dev.skriva.editor.SkrivaInsert
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SkrivaImages(
    val upload: (suspend (PickedImage) -> String)? = null,
    val labels: SkrivaImageLabels = SkrivaImageLabels(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) : SkrivaExtension {
    private val uploads = mutableStateMapOf<String, ImageUpload>()
    private val pending = mutableMapOf<String, PickedImage>()

    override val blocks: List<SkrivaBlockType> = listOf(
        SkrivaBlockType(SkrivaImage.Type, ImageHtml) { ImageBlock(this@SkrivaImages) },
    )

    override val inserts: List<SkrivaInsert> = listOf(
        SkrivaInsert(labels.image, ImageIcons.Image) { state -> rememberAddImage(state, this@SkrivaImages) },
    )

    val isUploading: Boolean get() = uploads.values.any { it == ImageUpload.Uploading }

    fun uploadOf(src: String): ImageUpload? = uploads[src]

    fun add(state: SkrivaEditorState, image: PickedImage) {
        state.insertImage(SkrivaImage(image.uri, width = image.width, height = image.height))
        if (upload == null) return
        pending[image.uri] = image
        start(state, image)
    }

    fun retry(state: SkrivaEditorState, src: String) {
        pending[src]?.let { start(state, it) }
    }

    private fun start(state: SkrivaEditorState, image: PickedImage) {
        val upload = upload ?: return
        uploads[image.uri] = ImageUpload.Uploading
        scope.launch {
            val uploaded = try {
                upload(image)
            } catch (cancelled: CancellationException) {
                uploads[image.uri] = ImageUpload.Failed
                throw cancelled
            } catch (failure: Exception) {
                uploads[image.uri] = ImageUpload.Failed
                return@launch
            }
            state.rewriteBlocks { block -> block.withSource(image.uri, uploaded) }
            uploads.remove(image.uri)
            pending.remove(image.uri)
        }
    }
}

private fun Block.withSource(from: String, to: String): Block =
    if (this is CustomBlock && type == SkrivaImage.Type && attrs["src"] == from) copy(attrs = attrs + ("src" to to)) else this

enum class ImageUpload { Uploading, Failed }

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
    val addImage: String = "Add image",
    val image: String = "Image",
    val removeImage: String = "Remove image",
    val uploading: String = "Uploading",
    val uploadFailed: String = "Upload failed",
    val retry: String = "Retry",
    val remove: String = "Remove",
)
