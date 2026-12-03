package dev.skriva.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.skriva.editor.ProvideToolbarStyle
import dev.skriva.editor.SkrivaActions
import dev.skriva.editor.SkrivaConfig
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaIcons
import dev.skriva.editor.SkrivaTextStyle
import dev.skriva.editor.SkrivaToolbar
import dev.skriva.editor.SkrivaToolbarColors
import dev.skriva.editor.SkrivaTypography
import dev.skriva.editor.ToolbarButton
import dev.skriva.image.ImageUpload
import dev.skriva.image.PickedImage
import dev.skriva.image.SkrivaImages
import dev.skriva.material3.SkrivaMaterial3Defaults
import dev.skriva.viewer.SkrivaViewer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DemoApp(startEmpty: Boolean = false) {
    val state = rememberSaveable(saver = SkrivaEditorState.Saver) {
        SkrivaEditorState(initialValue = if (startEmpty) emptyValue() else sampleValue())
    }
    var previewing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uploads = remember { DemoImageUploads(scope = scope) }
    val config = remember(uploads.state) {
        DemoConfig.copy(extensions = listOf(SkrivaImages(onImagePicked = uploads::upload, uploads = uploads.state)))
    }
    SkrivaTheme {
        val editorColors = SkrivaMaterial3Defaults.editorColors()
        val toolbarColors = SkrivaMaterial3Defaults.toolbarColors()
        val typography = SkrivaMaterial3Defaults.typography()
        Scaffold(
            topBar = {
                DemoAppBar(
                    state = state,
                    previewing = previewing,
                    config = config,
                    toolbarColors = toolbarColors,
                    typography = typography,
                    onPreview = { previewing = !previewing },
                )
            },
            bottomBar = {
                if (!previewing) {
                    Column(
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                            )
                        )
                    ) {
                        HorizontalDivider()
                        SkrivaToolbar(
                            state = state,
                            colors = toolbarColors,
                            modifier = Modifier.fillMaxWidth(),
                            config = config,
                            typography = typography
                        )
                    }
                }
            },
        ) { padding ->
            val modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
            val margins = PaddingValues(bottom = 16.dp)
            if (previewing) {
                SkrivaViewer(
                    document = state.value.document,
                    colors = editorColors,
                    modifier = modifier,
                    config = config,
                    typography = typography,
                    contentPadding = margins,
                    checkbox = MaterialCheckbox
                )
            } else {
                SkrivaEditor(
                    state = state,
                    colors = editorColors,
                    modifier = modifier,
                    config = config,
                    typography = typography,
                    contentPadding = margins,
                    checkbox = MaterialCheckbox
                )
            }
        }
    }
}

@Composable
private fun DemoAppBar(
    state: SkrivaEditorState,
    previewing: Boolean,
    config: SkrivaConfig,
    toolbarColors: SkrivaToolbarColors,
    typography: SkrivaTypography,
    onPreview: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val logo = remember(scheme) {
        skrivaLogo(
            text = scheme.onSurface,
            band = scheme.primaryContainer,
            handles = scheme.primary
        )
    }
    TopAppBar(
        title = {
            Image(
                imageVector = logo,
                contentDescription = "Skriva",
                modifier = Modifier.height(30.dp).aspectRatio(logo.defaultWidth / logo.defaultHeight)
            )
        },
        actions = {
            if (!previewing) SkrivaActions(
                state = state,
                colors = toolbarColors,
                config = config,
                typography = typography
            )
            ProvideToolbarStyle(colors = toolbarColors, typography = typography) {
                if (previewing) {
                    ToolbarButton(icon = EditIcon, label = "Edit", onClick = onPreview)
                } else {
                    ToolbarButton(icon = PreviewIcon, label = "Preview", onClick = onPreview)
                }
            }
        },
    )
}

private val EditIcon by lazy {
    SkrivaIcons.symbol(
        name = "Edit",
        pathData = "M200-200h57l391-391-57-57-391 391v57Zm-80 80v-170l528-527q12-11 26.5-17t30.5-6q16 0 31 6t26 18l55 56q12 11 17.5 26t5.5 30q0 16-5.5 30.5T817-647L290-120H120Zm640-584-56-56 56 56Zm-141 85-28-29 57 57-29-28Z",
        sfSymbol = "pencil",
    )
}

private val PreviewIcon by lazy {
    SkrivaIcons.symbol(
        name = "Preview",
        pathData = "M607.5-372.5Q660-425 660-500t-52.5-127.5Q555-680 480-680t-127.5 52.5Q300-575 300-500t52.5 127.5Q405-320 480-320t127.5-52.5Zm-204-51Q372-455 372-500t31.5-76.5Q435-608 480-608t76.5 31.5Q588-545 588-500t-31.5 76.5Q525-392 480-392t-76.5-31.5ZM214-281.5Q94-363 40-500q54-137 174-218.5T480-800q146 0 266 81.5T920-500q-54 137-174 218.5T480-200q-146 0-266-81.5ZM480-500Zm207.5 160.5Q782-399 832-500q-50-101-144.5-160.5T480-720q-113 0-207.5 59.5T128-500q50 101 144.5 160.5T480-280q113 0 207.5-59.5Z",
        sfSymbol = "eye",
    )
}

private val MaterialCheckbox: @Composable (Boolean, ((Boolean) -> Unit)?) -> Unit =
    { checked, onCheckedChange ->
        SkrivaMaterial3Defaults.Checkbox(checked, onCheckedChange)
    }

private class DemoImageUploads(private val scope: CoroutineScope) {
    var state by mutableStateOf<Map<String, ImageUpload>>(emptyMap())
        private set

    fun upload(picked: PickedImage) {
        state = state + (picked.uri to ImageUpload.Uploading)
        scope.launch {
            delay(1500)
            state = state + (picked.uri to ImageUpload.Uploaded(url = picked.uri))
        }
    }
}

private val DemoConfig = SkrivaConfig(
    textStyles = listOf(
        SkrivaTextStyle(
            "caption",
            "Caption",
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontStyle = FontStyle.Italic,
                color = Color(0xFF8E8E96)
            ),
        ),
    ),
)
