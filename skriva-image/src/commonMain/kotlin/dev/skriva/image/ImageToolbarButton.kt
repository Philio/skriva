package dev.skriva.image

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaIcons
import dev.skriva.editor.SkrivaToolbarScope
import dev.skriva.editor.ToolbarButton

@Composable
fun SkrivaToolbarScope.ImageToolbarButton(state: SkrivaEditorState, images: SkrivaImages, modifier: Modifier = Modifier) {
    ToolbarButton(icon = ImageIcons.Image, label = images.labels.resolve().addImage, onClick = rememberAddImage(state = state, images = images), modifier = modifier)
}

@Composable
fun rememberAddImage(state: SkrivaEditorState, images: SkrivaImages): () -> Unit {
    return rememberImagePicker(
        onPicked = { picked -> images.add(state, picked) },
        onCancelled = { images.onPickCancelled?.invoke() },
        onFailed = { images.onPickFailed?.invoke() },
    )
}

@Composable
internal expect fun rememberImagePicker(onPicked: (PickedImage) -> Unit, onCancelled: () -> Unit, onFailed: () -> Unit): () -> Unit

object ImageIcons {
    val Image: ImageVector by lazy {
        SkrivaIcons.symbol(
            name = "Image",
            pathData = "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560H200v560Zm40-80h480L570-480 450-320l-90-120-120 160Zm-40 80v-560 560Z",
            sfSymbol = "photo",
        )
    }
    val Close: ImageVector by lazy {
        SkrivaIcons.symbol(name = "Close", pathData = "m256-200-56-56 224-224-224-224 56-56 224 224 224-224 56 56-224 224 224 224-56 56-224-224-224 224Z", sfSymbol = "xmark")
    }
}
