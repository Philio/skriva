package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.skriva.image.resources.Res
import dev.skriva.image.resources.add_image
import dev.skriva.image.resources.image
import dev.skriva.image.resources.remove
import dev.skriva.image.resources.remove_image
import dev.skriva.image.resources.retry
import dev.skriva.image.resources.upload_failed
import dev.skriva.image.resources.uploading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class ImageLabel {
    AddImage,
    Image,
    RemoveImage,
    Uploading,
    UploadFailed,
    Retry,
    Remove,
}

@Immutable
@ConsistentCopyVisibility
data class ResolvedSkrivaImageLabels internal constructor(
    val addImage: String,
    val image: String,
    val removeImage: String,
    val uploading: String,
    val uploadFailed: String,
    val retry: String,
    val remove: String,
)

@Composable
fun SkrivaImageLabels.resolve(): ResolvedSkrivaImageLabels {
    val system = rememberSystemImageLabels()

    @Composable
    fun pick(override: String?, label: ImageLabel, resource: StringResource): String = override ?: system[label] ?: stringResource(resource)

    return ResolvedSkrivaImageLabels(
        addImage = pick(addImage, ImageLabel.AddImage, Res.string.add_image),
        image = pick(image, ImageLabel.Image, Res.string.image),
        removeImage = pick(removeImage, ImageLabel.RemoveImage, Res.string.remove_image),
        uploading = pick(uploading, ImageLabel.Uploading, Res.string.uploading),
        uploadFailed = pick(uploadFailed, ImageLabel.UploadFailed, Res.string.upload_failed),
        retry = pick(retry, ImageLabel.Retry, Res.string.retry),
        remove = pick(remove, ImageLabel.Remove, Res.string.remove),
    )
}

@Composable
internal expect fun rememberSystemImageLabels(): Map<ImageLabel, String>
