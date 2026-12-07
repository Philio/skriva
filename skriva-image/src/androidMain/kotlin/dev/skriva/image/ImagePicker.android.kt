package dev.skriva.image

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
import java.util.UUID

@Composable
internal actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { copied(context, uri)?.let { latest(it) } }
    }
    return { launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
}

@Composable
internal actual fun rememberPastedImageConverter(): suspend (SkrivaPastedContent) -> PickedImage? {
    val context = LocalContext.current.applicationContext
    return remember(context) { { content -> pasted(context, content) } }
}

private suspend fun copied(context: Context, uri: Uri): PickedImage? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri) ?: "image/jpeg"
    val input = resolver.openInputStream(uri) ?: return@withContext null
    val file = newImageFile(context, mimeType)
    input.use { source -> file.outputStream().use { source.copyTo(it) } }
    file.picked(mimeType)
}

private suspend fun pasted(context: Context, content: SkrivaPastedContent): PickedImage? {
    val file = withContext(Dispatchers.IO) { newImageFile(context, content.mimeType) }
    var picked: PickedImage? = null
    try {
        if (content.copyTo(path = file.path)) {
            picked = withContext(Dispatchers.IO) { file.picked(content.mimeType) }.takeIf { it.width != null && it.height != null }
        }
    } finally {
        if (picked == null) withContext(NonCancellable + Dispatchers.IO) { file.delete() }
    }
    return picked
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
