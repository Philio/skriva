package dev.skriva.image

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import dev.skriva.editor.SkrivaPastedContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

@Composable
internal actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit, onCancelled: () -> Unit, onFailed: () -> Unit): () -> Unit {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val picked by rememberUpdatedState(onPicked)
    val cancelled by rememberUpdatedState(onCancelled)
    val failed by rememberUpdatedState(onFailed)
    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        scope.launch { finishPick(context = context, uri = uri, onPicked = { picked(it) }, onCancelled = { cancelled() }, onFailed = { failed() }) }
    }
    return { launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
}

internal suspend fun finishPick(context: Context, uri: Uri?, onPicked: (PickedImage) -> Unit, onCancelled: () -> Unit, onFailed: () -> Unit) {
    if (uri == null) return onCancelled()
    pickedPhoto(context, uri)?.let(onPicked) ?: onFailed()
}

@Composable
internal actual fun rememberPastedImageConverter(): suspend (SkrivaPastedContent) -> PickedImage? {
    val context = LocalContext.current.applicationContext
    return remember(context) { { content -> pasted(context, content) } }
}

internal suspend fun pickedPhoto(context: Context, uri: Uri): PickedImage? {
    val resolver = context.contentResolver
    val mimeType = withContext(Dispatchers.IO) { resolver.getType(uri) } ?: "image/jpeg"
    return withNewImageFile(context, mimeType) { file ->
        withContext(Dispatchers.IO) { file.takeIf { resolver.copied(uri = uri, file = it) }?.picked(mimeType) }?.takeIf { it.width != null && it.height != null }
    }
}

private suspend fun pasted(context: Context, content: SkrivaPastedContent): PickedImage? = withNewImageFile(context, content.mimeType) { file ->
    if (content.copyTo(path = file.path)) {
        withContext(Dispatchers.IO) { file.picked(content.mimeType) }.takeIf { it.width != null && it.height != null }
    } else {
        null
    }
}

private suspend fun withNewImageFile(context: Context, mimeType: String, use: suspend (File) -> PickedImage?): PickedImage? {
    val file = withContext(Dispatchers.IO) { newImageFile(context, mimeType) }
    var picked: PickedImage? = null
    try {
        picked = use(file)
    } finally {
        if (picked == null) withContext(NonCancellable + Dispatchers.IO) { file.delete() }
    }
    return picked
}

private fun ContentResolver.copied(uri: Uri, file: File): Boolean =
    try {
        openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } != null
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    }

private fun newImageFile(context: Context, mimeType: String): File {
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "jpg"
    val folder = File(context.cacheDir, "skriva-images").apply { mkdirs() }
    return File(folder, "${UUID.randomUUID()}.$extension")
}

private fun File.picked(mimeType: String): PickedImage {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val width = bounds.outWidth.takeIf { it > 0 }
    val height = bounds.outHeight.takeIf { it > 0 }
    val turned = isTurned()
    return PickedImage(Uri.fromFile(this).toString(), mimeType, if (turned) height else width, if (turned) width else height) {
        withContext(Dispatchers.IO) { readBytes() }
    }
}

private fun File.isTurned(): Boolean = runCatching {
    ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) in turnedOrientations
}.getOrDefault(false)

private val turnedOrientations = setOf(
    ExifInterface.ORIENTATION_TRANSPOSE,
    ExifInterface.ORIENTATION_ROTATE_90,
    ExifInterface.ORIENTATION_TRANSVERSE,
    ExifInterface.ORIENTATION_ROTATE_270,
)
