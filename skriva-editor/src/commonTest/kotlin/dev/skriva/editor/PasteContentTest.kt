package dev.skriva.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PasteContentTest {

    private val photo = TestImage(mimeType = "image/png", bytes = byteArrayOf(1, 2, 3))
    private val state = SkrivaEditorState(valueOf(paragraph(1, "Hi "), caret = 3))
    private val received = mutableListOf<Pair<String, List<Byte>>>()
    private val images = takingImages { content -> received += content.mimeType to content.bytes()?.toList().orEmpty() }

    @Test
    fun GIVEN_an_image_on_the_clipboard_and_an_extension_that_takes_images_WHEN_pasted_THEN_the_extension_gets_its_type_and_bytes() = runComposeUiTest {
        showEditor(clipboardHolding(image = photo), images)

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { runOnIdle { received.isNotEmpty() } }
        runOnIdle {
            assertEquals(listOf("image/png" to photo.bytes.toList()), received)
            assertEquals(listOf("Hi "), state.value.texts)
        }
    }

    @Test
    fun GIVEN_an_image_on_the_clipboard_WHEN_pasted_THEN_the_extension_can_copy_it_to_a_file() = runComposeUiTest {
        val path = newTestFile()
        val copied = mutableListOf<Boolean>()
        showEditor(clipboardHolding(image = photo), takingImages { content -> copied += content.copyTo(path = path) })

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { runOnIdle { copied.isNotEmpty() } }
        runOnIdle {
            assertEquals(listOf(true), copied)
            assertContentEquals(photo.bytes, testFileBytes(path))
        }
    }

    @Test
    fun GIVEN_a_file_already_at_the_path_WHEN_an_image_is_copied_to_it_THEN_the_file_holds_the_image() = runComposeUiTest {
        val path = newTestFile()
        writeTestFile(path = path, bytes = byteArrayOf(9, 9))
        val copied = mutableListOf<Boolean>()
        showEditor(clipboardHolding(image = photo), takingImages { content -> copied += content.copyTo(path = path) })

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { runOnIdle { copied.isNotEmpty() } }
        runOnIdle {
            assertEquals(listOf(true), copied)
            assertContentEquals(photo.bytes, testFileBytes(path))
        }
    }

    @Test
    fun GIVEN_an_image_with_plain_text_on_the_clipboard_WHEN_pasted_THEN_only_the_image_arrives() = runComposeUiTest {
        showEditor(clipboardHolding(text = "https://example.com/photo.png", image = photo), images)

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { runOnIdle { received.isNotEmpty() } }
        runOnIdle {
            assertEquals(listOf("image/png" to photo.bytes.toList()), received)
            assertEquals(listOf("Hi "), state.value.texts)
        }
    }

    @Test
    fun GIVEN_HTML_with_an_image_on_the_clipboard_WHEN_pasted_THEN_the_HTML_is_pasted() = runComposeUiTest {
        showEditor(clipboardHolding(text = "there", html = "<p>there</p>", image = photo), images)

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hi there") }
        runOnIdle { assertEquals(emptyList(), received) }
    }

    @Test
    fun GIVEN_an_image_no_extension_takes_and_text_WHEN_pasted_THEN_the_text_is_pasted() = runComposeUiTest {
        showEditor(clipboardHolding(text = "there", image = photo), takingImages("image/gif") { content -> received += content.mimeType to emptyList() })

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hi there") }
        runOnIdle { assertEquals(emptyList(), received) }
    }

    @Test
    fun GIVEN_plain_text_on_the_clipboard_and_an_extension_that_takes_anything_WHEN_pasted_THEN_the_text_is_pasted() = runComposeUiTest {
        showEditor(clipboardHolding(text = "there"), takingImages("*/*") { content -> received += content.mimeType to emptyList() })

        runOnIdle { state.paste() }

        waitUntil(timeoutMillis = 3_000) { state.value.texts == listOf("Hi there") }
        runOnIdle { assertEquals(emptyList(), received) }
    }

    private fun ComposeUiTest.showEditor(clipboard: Clipboard, extension: SkrivaExtension) {
        setContent {
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                SkrivaEditor(state = state, colors = TestEditorColors, config = TestConfig.copy(extensions = listOf(extension)))
            }
        }
    }
}
