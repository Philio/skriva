package dev.skriva.editor

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIApplication
import platform.UIKit.UITextLoupeSession
import platform.UIKit.UIView
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

internal actual fun Modifier.textMagnifier(center: () -> Offset): Modifier =
    hostedLoupe(center = center, host = UIKitLoupeHost)

internal interface LoupeHost {
    val available: Boolean
    fun start(pointOnScreen: Offset): LoupeSession?
}

internal interface LoupeSession {
    fun move(pointOnScreen: Offset)
    fun end()
}

internal fun Modifier.hostedLoupe(center: () -> Offset, host: LoupeHost): Modifier = composed {
    val available = remember(host) { host.available }
    if (!available) return@composed Modifier
    val density = LocalDensity.current.density
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentCenter by rememberUpdatedState(center)
    LaunchedEffect(host, density) {
        var session: LoupeSession? = null
        try {
            snapshotFlow { currentCenter() to coordinates }.collect { (point, placed) ->
                val onScreen = placed?.takeIf { point.isSpecified && it.isAttached }?.localToScreen(point)?.div(density)
                val current = session
                session = when {
                    onScreen == null -> {
                        current?.end()
                        null
                    }
                    current == null -> host.start(onScreen)
                    else -> {
                        current.move(onScreen)
                        current
                    }
                }
            }
        } finally {
            session?.end()
        }
    }
    onGloballyPositioned { coordinates = it }
}

internal object UIKitLoupeHost : LoupeHost {
    override val available: Boolean
        get() = application() != null

    @OptIn(ExperimentalForeignApi::class)
    override fun start(pointOnScreen: Offset): LoupeSession? {
        val view = keyWindow()?.rootViewController?.view ?: return null
        val session = UITextLoupeSession.beginLoupeSessionAtPoint(
            point = view.pointFromScreen(pointOnScreen),
            fromSelectionWidgetView = null,
            inView = view,
        ) ?: return null
        return UIKitLoupe(session = session, view = view).also { it.move(pointOnScreen) }
    }
}

private class UIKitLoupe(private val session: UITextLoupeSession, private val view: UIView) : LoupeSession {
    @OptIn(ExperimentalForeignApi::class)
    override fun move(pointOnScreen: Offset) {
        val point = view.pointFromScreen(pointOnScreen)
        val caret = point.useContents { CGRectMake(x = x, y = y, width = 0.0, height = 0.0) }
        session.moveToPoint(point = point, withCaretRect = caret, trackingCaret = true)
    }

    override fun end() {
        session.invalidate()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun UIView.pointFromScreen(pointOnScreen: Offset): CValue<CGPoint> {
    val inWindow = window?.convertPoint(point = CGPointMake(x = pointOnScreen.x.toDouble(), y = pointOnScreen.y.toDouble()), fromWindow = null)
    return convertPoint(point = inWindow ?: CGPointMake(x = pointOnScreen.x.toDouble(), y = pointOnScreen.y.toDouble()), fromView = null)
}

private fun application(): UIApplication? {
    val application: UIApplication? = UIApplication.sharedApplication
    return application
}

private fun keyWindow(): UIWindow? =
    application()?.connectedScenes?.firstNotNullOfOrNull { (it as? UIWindowScene)?.keyWindow }
