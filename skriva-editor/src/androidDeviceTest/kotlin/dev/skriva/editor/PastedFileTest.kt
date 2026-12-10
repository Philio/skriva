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
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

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

    @Test
    fun GIVEN_pasted_content_that_breaks_off_part_way_WHEN_copied_to_a_file_THEN_it_fails_and_leaves_no_file() = runBlocking {
        val uri = TestImageProvider.addBrokenOff(TestImage(mimeType = "image/png", bytes = byteArrayOf(1, 2, 3)))
        val path = newTestFile()
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver

        val copied = resolver.pastedContent(uri = uri, mimeType = "image/png").copyTo(path = path)

        assertFalse(copied)
        assertFalse(File(path).exists())
    }

    @Test
    fun GIVEN_a_file_already_at_the_path_WHEN_a_copy_breaks_off_part_way_THEN_the_file_is_left_as_it_was_and_nothing_is_left_beside_it() = runBlocking {
        val uri = TestImageProvider.addBrokenOff(TestImage(mimeType = "image/png", bytes = byteArrayOf(1, 2, 3)))
        val file = File(newTestFile()).apply { writeBytes(byteArrayOf(9, 9)) }
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver

        val copied = resolver.pastedContent(uri = uri, mimeType = "image/png").copyTo(path = file.path)

        assertFalse(copied)
        assertContentEquals(byteArrayOf(9, 9), file.readBytes())
        assertEquals(listOf(file.name), file.parentFile?.list()?.filter { it.startsWith(file.name) })
    }
}
