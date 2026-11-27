package dev.skriva.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.time.TimeSource

internal expect val PopupWindowExcludesKeyboard: Boolean

internal class MenuToggle(private val clock: () -> Long) {
    var open by mutableStateOf(false)
        private set
    private var dismissedAt: Long? = null

    fun tap() {
        val sameTouch = dismissedAt?.let { clock() - it <= SameTouchMillis } == true
        dismissedAt = null
        open = !open && !sameTouch
    }

    fun dismiss() {
        if (open) dismissedAt = clock()
        open = false
    }

    fun close() {
        open = false
    }
}

private const val SameTouchMillis = 600L

internal fun monotonicClock(): () -> Long {
    val start = TimeSource.Monotonic.markNow()
    return { start.elapsedNow().inWholeMilliseconds }
}
