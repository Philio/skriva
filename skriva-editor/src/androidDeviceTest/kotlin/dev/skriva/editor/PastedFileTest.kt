package dev.skriva.editor

import android.content.ClipData
import android.content.ClipDescription
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PastedFileTest {

    @Test
    fun GIVEN_a_clip_pointing_at_a_private_file_WHEN_pasted_THEN_no_extension_reads_it_and_the_text_is_pasted() = runComposeUiTest {
        val secret = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "secret.png").apply { writeBytes(byteArrayOf(7, 8, 9)) }
        val item = ClipData.Item("there", null, null, Uri.fromFile(secret))
        val clipboard = InMemoryClipboard().apply {
            runBlocking { setClipEntry(ClipEntry(ClipData(ClipDescription("test", arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN, "image/png")), item))) }
        }
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hi "), caret = 3))
        val received = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                SkrivaEditor(state = state, colors = TestEditorColors, config = TestConfig.copy(extensions = listOf(takingImages { content -> received += content.mimeType })))
            }
        }

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hi there") }
        runOnIdle { assertEquals(emptyList(), received) }
    }
}
