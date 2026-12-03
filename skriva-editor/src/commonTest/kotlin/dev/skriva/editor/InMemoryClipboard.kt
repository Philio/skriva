package dev.skriva.editor

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.NativeClipboard

class InMemoryClipboard : Clipboard {
    private var entry: ClipEntry? = null

    override suspend fun getClipEntry(): ClipEntry? = entry

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        entry = clipEntry
    }

    @Deprecated("Skriva never reads the native clipboard from the in-memory fake")
    @Suppress("DEPRECATION")
    override val nativeClipboard: NativeClipboard
        get() = error("The in-memory clipboard has no native clipboard")
}
