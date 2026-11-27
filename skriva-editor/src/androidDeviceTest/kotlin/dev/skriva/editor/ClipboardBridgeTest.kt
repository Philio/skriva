package dev.skriva.editor

import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ClipboardBridgeTest {

    @Test
    fun GIVEN_text_written_to_the_platform_clipboard_WHEN_it_is_read_back_THEN_it_is_the_same_text() = runComposeUiTest {
        var clipboard: Clipboard? = null
        setContent { clipboard = LocalClipboard.current }
        val board = clipboard!!

        board.writeContents(ClipContents("skriva bridge", null))

        assertEquals(ClipContents("skriva bridge", null), board.readContents())
    }

    @Test
    fun GIVEN_text_and_HTML_written_to_the_platform_clipboard_WHEN_read_back_THEN_both_come_back() = runComposeUiTest {
        var clipboard: Clipboard? = null
        setContent { clipboard = LocalClipboard.current }
        val board = clipboard!!

        board.writeContents(ClipContents("skriva bridge", "<p><strong>skriva</strong> bridge</p>"))

        assertEquals(ClipContents("skriva bridge", "<p><strong>skriva</strong> bridge</p>"), board.readContents())
    }
}
