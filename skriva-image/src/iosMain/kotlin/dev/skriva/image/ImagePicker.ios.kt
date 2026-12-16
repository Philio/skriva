@file:OptIn(ExperimentalForeignApi::class)

package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dev.skriva.editor.SkrivaPastedContent
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryGetValue
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFNumberGetValue
import platform.CoreFoundation.CFNumberRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFRetain
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFURLRef
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberIntType
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithURL
import platform.ImageIO.CGImageSourceGetType
import platform.ImageIO.CGImageSourceRef
import platform.ImageIO.kCGImagePropertyOrientation
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume

@Composable
internal actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit, onCancelled: () -> Unit, onFailed: () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val picked by rememberUpdatedState(onPicked)
    val cancelled by rememberUpdatedState(onCancelled)
    val failed by rememberUpdatedState(onFailed)
    val delegate = remember {
        PickerDelegate { provider -> scope.launch { finishPick(provider = provider, onPicked = { picked(it) }, onCancelled = { cancelled() }, onFailed = { failed() }) } }
    }
    return remember(delegate) { { present(delegate) } }
}

internal suspend fun finishPick(provider: NSItemProvider?, onPicked: (PickedImage) -> Unit, onCancelled: () -> Unit, onFailed: () -> Unit) {
    if (provider == null) return onCancelled()
    converted(provider)?.let(onPicked) ?: onFailed()
}

private class PickerDelegate(private val onFinished: (NSItemProvider?) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        onFinished((didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider)
    }
}

private fun present(delegate: PickerDelegate) {
    val configuration = PHPickerConfiguration()
    configuration.filter = PHPickerFilter.imagesFilter
    configuration.selectionLimit = 1
    val picker = PHPickerViewController(configuration)
    picker.delegate = delegate
    topController()?.presentViewController(picker, animated = true, completion = null)
}

private fun topController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }
    var controller = window?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}

private suspend fun converted(provider: NSItemProvider): PickedImage? = withIncomingFile { file ->
    val copied = suspendCancellableCoroutine { continuation ->
        val progress = provider.loadFileRepresentationForTypeIdentifier(typeIdentifier = "public.image") { loaded, _ ->
            val done = loaded != null && continuation.isActive && NSFileManager.defaultManager.copyItemAtURL(srcURL = loaded, toURL = file, error = null)
            if (done && !continuation.isActive) NSFileManager.defaultManager.removeItemAtURL(URL = file, error = null)
            continuation.resume(done)
        }
        continuation.invokeOnCancellation { progress.cancel() }
    }
    if (copied) withContext(Dispatchers.Default) { pickedImage(file) } else null
}

@Composable
internal actual fun rememberPastedImageConverter(): suspend (SkrivaPastedContent) -> PickedImage? = remember {
    { content ->
        withIncomingFile { file ->
            file.path?.takeIf { path -> content.copyTo(path = path) }?.let { withContext(Dispatchers.Default) { pickedImage(file) } }
        }
    }
}

private suspend fun withIncomingFile(use: suspend (NSURL) -> PickedImage?): PickedImage? {
    val file = incomingFile() ?: return null
    try {
        return use(file)
    } finally {
        NSFileManager.defaultManager.removeItemAtURL(URL = file, error = null)
    }
}

internal fun pickedImage(file: NSURL, maxSide: Int = 4096): PickedImage? {
    val source = imageSource(file)
    val format = source?.let { keptFormats[it.typeIdentifier()] }
    val size = if (source != null && format != null) uprightSize(source) else null
    val upright = if (source != null && format == null) uprightImage(source, maxSide) else null
    source?.let { CFRelease(it) }
    val picked = when {
        format != null -> size?.let { (width, height) -> moved(file, format.extension)?.let { picked(it, format.mimeType, width, height) } }
        upright != null -> uprightJpeg(upright)
        else -> null
    }
    NSFileManager.defaultManager.removeItemAtURL(URL = file, error = null)
    return picked
}

private fun imageSource(file: NSURL): CGImageSourceRef? {
    val url: CFURLRef = CFBridgingRetain(file)?.reinterpret() ?: return null
    val source = CGImageSourceCreateWithURL(url, null)
    CFRelease(url)
    return source
}

private fun CGImageSourceRef.typeIdentifier(): String? = CGImageSourceGetType(this)?.let { CFBridgingRelease(CFRetain(it)) as? String }

private class KeptFormat(val mimeType: String, val extension: String)

private val keptFormats = mapOf(
    "public.jpeg" to KeptFormat("image/jpeg", "jpg"),
    "public.png" to KeptFormat("image/png", "png"),
    "com.compuserve.gif" to KeptFormat("image/gif", "gif"),
    "org.webmproject.webp" to KeptFormat("image/webp", "webp"),
)

private fun uprightSize(source: CGImageSourceRef): Pair<Int, Int>? {
    val properties = CGImageSourceCopyPropertiesAtIndex(source, 0u, null) ?: return null
    val width = properties.int(kCGImagePropertyPixelWidth)
    val height = properties.int(kCGImagePropertyPixelHeight)
    val turned = properties.int(kCGImagePropertyOrientation)?.let { it in turnedOrientations } == true
    CFRelease(properties)
    if (width == null || height == null) return null
    return if (turned) height to width else width to height
}

private val turnedOrientations = 5..8

private fun CFDictionaryRef.int(key: CFStringRef?): Int? {
    val number: CFNumberRef = CFDictionaryGetValue(this, key)?.reinterpret() ?: return null
    return memScoped { alloc<IntVar>().also { CFNumberGetValue(number, kCFNumberIntType, it.ptr) }.value }
}

private fun uprightJpeg(upright: CGImageRef): PickedImage? {
    val width = CGImageGetWidth(upright).toInt()
    val height = CGImageGetHeight(upright).toInt()
    val jpeg = UIImageJPEGRepresentation(UIImage.imageWithCGImage(upright), 0.9)
    CGImageRelease(upright)
    val file = jpeg?.let { saved(it, "jpg") } ?: return null
    return picked(file, "image/jpeg", width, height)
}

private fun uprightImage(source: CGImageSourceRef, maxSide: Int): CGImageRef? {
    val size = memScoped { CFNumberCreate(null, kCFNumberIntType, alloc<IntVar>().apply { value = maxSide }.ptr) }
    val options = CFDictionaryCreateMutable(null, 3, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
    CFDictionarySetValue(options, kCGImageSourceCreateThumbnailFromImageAlways, kCFBooleanTrue)
    CFDictionarySetValue(options, kCGImageSourceCreateThumbnailWithTransform, kCFBooleanTrue)
    CFDictionarySetValue(options, kCGImageSourceThumbnailMaxPixelSize, size)
    val image = CGImageSourceCreateThumbnailAtIndex(source, 0u, options)
    CFRelease(size)
    CFRelease(options)
    return image
}

private fun incomingFile(): NSURL? = imagesFolder()?.URLByAppendingPathComponent(pathComponent = NSUUID().UUIDString)

private fun imagesFolder(): NSURL? {
    val folder = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(pathComponent = "skriva-images", isDirectory = true) ?: return null
    NSFileManager.defaultManager.createDirectoryAtURL(url = folder, withIntermediateDirectories = true, attributes = null, error = null)
    return folder
}

private fun moved(file: NSURL, extension: String): NSURL? {
    val target = file.URLByAppendingPathExtension(pathExtension = extension) ?: return null
    return target.takeIf { NSFileManager.defaultManager.moveItemAtURL(srcURL = file, toURL = it, error = null) }
}

private fun saved(data: NSData, extension: String): NSURL? {
    val file = imagesFolder()?.URLByAppendingPathComponent(pathComponent = "${NSUUID().UUIDString}.$extension") ?: return null
    return file.takeIf { data.writeToURL(it, atomically = true) }
}

private fun picked(file: NSURL, mimeType: String, width: Int, height: Int): PickedImage? {
    val uri = file.absoluteString ?: return null
    return PickedImage(uri, mimeType, width, height) {
        withContext(Dispatchers.Default) { NSData.dataWithContentsOfURL(file)?.toByteArray() ?: ByteArray(0) }
    }
}

internal fun NSData.toByteArray(): ByteArray {
    val array = ByteArray(length.toInt())
    if (array.isNotEmpty()) array.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return array
}
