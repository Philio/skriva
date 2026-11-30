package dev.skriva.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import dev.skriva.image.SkrivaImages
import dev.skriva.material3.SkrivaMaterial3Defaults
import dev.skriva.viewer.SkrivaViewer
import kotlinx.coroutines.delay

@Composable
fun DemoApp() {
    val state = rememberSaveable(saver = SkrivaEditorState.Saver) { SkrivaEditorState(sampleValue()) }
    var previewing by rememberSaveable { mutableStateOf(false) }
    SkrivaTheme {
        val editorColors = SkrivaMaterial3Defaults.editorColors()
        val toolbarColors = SkrivaMaterial3Defaults.toolbarColors()
        val typography = SkrivaMaterial3Defaults.typography()
        Scaffold(
            topBar = {
                DemoAppBar(
                    state = state,
                    previewing = previewing,
                    toolbarColors = toolbarColors,
                    typography = typography,
                    onPreview = { previewing = !previewing },
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    ),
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
                            config = DemoConfig,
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
                    config = DemoConfig,
                    typography = typography,
                    contentPadding = margins,
                    checkbox = MaterialCheckbox
                )
            } else {
                SkrivaEditor(
                    state = state,
                    colors = editorColors,
                    modifier = modifier,
                    config = DemoConfig,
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
    toolbarColors: SkrivaToolbarColors,
    typography: SkrivaTypography,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val logo = remember(scheme) {
        skrivaLogo(
            text = scheme.onSurface,
            band = scheme.primaryContainer,
            handles = scheme.primary
        )
    }
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            imageVector = logo,
            contentDescription = "Skriva",
            modifier = Modifier.height(30.dp).aspectRatio(logo.defaultWidth / logo.defaultHeight)
        )
        Spacer(Modifier.weight(1f))
        if (!previewing) SkrivaActions(
            state = state,
            colors = toolbarColors,
            config = DemoConfig,
            typography = typography
        )
        ProvideToolbarStyle(toolbarColors, typography) {
            if (previewing) {
                ToolbarButton(EditIcon, label = "Edit", onClick = onPreview)
            } else {
                ToolbarButton(PreviewIcon, label = "Preview", onClick = onPreview)
            }
        }
    }
}

private val EditIcon by lazy {
    SkrivaIcons.symbol(
        "Edit",
        "M200-200h57l391-391-57-57-391 391v57Zm-80 80v-170l528-527q12-11 26.5-17t30.5-6q16 0 31 6t26 18l55 56q12 11 17.5 26t5.5 30q0 16-5.5 30.5T817-647L290-120H120Zm640-584-56-56 56 56Zm-141 85-28-29 57 57-29-28Z",
    )
}

private val PreviewIcon by lazy {
    SkrivaIcons.symbol(
        "Preview",
        "M607.5-372.5Q660-425 660-500t-52.5-127.5Q555-680 480-680t-127.5 52.5Q300-575 300-500t52.5 127.5Q405-320 480-320t127.5-52.5Zm-204-51Q372-455 372-500t31.5-76.5Q435-608 480-608t76.5 31.5Q588-545 588-500t-31.5 76.5Q525-392 480-392t-76.5-31.5ZM214-281.5Q94-363 40-500q54-137 174-218.5T480-800q146 0 266 81.5T920-500q-54 137-174 218.5T480-200q-146 0-266-81.5ZM480-500Zm207.5 160.5Q782-399 832-500q-50-101-144.5-160.5T480-720q-113 0-207.5 59.5T128-500q50 101 144.5 160.5T480-280q113 0 207.5-59.5Z",
    )
}

private val MaterialCheckbox: @Composable (Boolean, ((Boolean) -> Unit)?) -> Unit =
    { checked, onCheckedChange ->
        SkrivaMaterial3Defaults.Checkbox(checked, onCheckedChange)
    }

private val DemoImages = SkrivaImages(
    upload = { picked ->
        delay(1500)
        picked.uri
    },
)

private val DemoConfig = SkrivaConfig(
    extensions = listOf(DemoImages),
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
