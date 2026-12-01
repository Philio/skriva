package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIImageSymbolConfiguration
import platform.UIKit.UIImageSymbolScaleLarge
import platform.UIKit.UIImageSymbolWeightMedium
import platform.posix.memcpy

@Composable
internal actual fun rememberSystemIcon(icon: ImageVector): Painter? {
    val name = icon.sfSymbol ?: return null
    val scale = LocalDensity.current.density.toDouble()
    val small = icon == SkrivaIcons.ArrowDropDown
    return remember(name, scale, small) { symbolBitmap(name = name, small = small, scale = scale)?.let(::BitmapPainter) }
}

internal fun symbolBitmap(name: String, small: Boolean, scale: Double): ImageBitmap? =
    RenderedSymbols.getOrPut(Triple(name, small, scale)) { renderSymbol(name = name, small = small, scale = scale) }

private val RenderedSymbols = mutableMapOf<Triple<String, Boolean, Double>, ImageBitmap?>()

@OptIn(ExperimentalForeignApi::class)
private fun renderSymbol(name: String, small: Boolean, scale: Double): ImageBitmap? {
    val configuration = if (small) {
        UIImageSymbolConfiguration.configurationWithPointSize(pointSize = SmallSymbolSize, weight = UIImageSymbolWeightMedium)
    } else {
        UIImageSymbolConfiguration.configurationWithPointSize(pointSize = BarSymbolSize, weight = UIImageSymbolWeightMedium, scale = UIImageSymbolScaleLarge)
    }
    val symbol = UIImage.systemImageNamed(name = name, withConfiguration = configuration)?.imageWithTintColor(UIColor.blackColor) ?: return null
    val format = UIGraphicsImageRendererFormat.preferredFormat().apply {
        setScale(scale)
        setOpaque(false)
    }
    val drawn = UIGraphicsImageRenderer(size = symbol.size, format = format).imageWithActions { _ ->
        symbol.size.useContents { symbol.drawInRect(CGRectMake(0.0, 0.0, width, height)) }
    }
    val png = UIImagePNGRepresentation(drawn) ?: return null
    val bytes = ByteArray(png.length.toInt()).apply { usePinned { memcpy(it.addressOf(0), png.bytes, png.length) } }
    return Image.makeFromEncoded(bytes).toComposeImageBitmap()
}

private const val BarSymbolSize = 17.0
private const val SmallSymbolSize = 10.0
