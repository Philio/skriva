package dev.skriva.image

import androidx.compose.ui.graphics.Color
import dev.skriva.editor.SkrivaEditorDefaults
import dev.skriva.editor.SkrivaToolbarDefaults

val TestEditorColors = SkrivaEditorDefaults.colors(content = Color(0xFF1B1B21), accent = Color(0xFF3D4FD0), container = Color.White, outline = Color(0xFFC6C5D0))

val TestToolbarColors = SkrivaToolbarDefaults.colors(content = Color(0xFF1B1B21), accent = Color(0xFF3D4FD0), container = Color.White, outline = Color(0xFFC6C5D0))

val TestImageLabels = SkrivaImageLabels(
    addImage = "Add image",
    image = "Image",
    removeImage = "Remove image",
    uploading = "Uploading",
    uploadFailed = "Upload failed",
    retry = "Retry",
    remove = "Remove",
)
