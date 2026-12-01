package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.Document
import kotlin.test.Test
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class ExtensionEffectsTest {

    @Test
    fun GIVEN_an_extension_with_effects_WHEN_the_editor_shows_THEN_they_run_with_the_editors_state() = runComposeUiTest {
        val state = SkrivaEditorState(document = Document(blocks = emptyList()))
        var seen: SkrivaEditorState? = null
        val extension = object : SkrivaExtension {
            @Composable
            override fun Effects(state: SkrivaEditorState) {
                SideEffect { seen = state }
            }
        }

        setContent { SkrivaEditor(state = state, colors = TestEditorColors, config = TestConfig.copy(extensions = listOf(extension))) }

        runOnIdle { assertSame(state, seen) }
    }
}
