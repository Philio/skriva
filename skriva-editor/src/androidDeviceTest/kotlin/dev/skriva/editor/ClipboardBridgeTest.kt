package dev.skriva.editor

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Fragment
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import kotlinx.coroutines.CoroutineScope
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

    @Test
    fun GIVEN_link_schemes_WHEN_a_link_with_one_of_them_is_copied_THEN_the_copied_HTML_keeps_it() = runComposeUiTest {
        var clipboard: Clipboard? = null
        var scope: CoroutineScope? = null
        setContent {
            clipboard = LocalClipboard.current
            scope = rememberCoroutineScope()
        }
        val board = clipboard!!
        val copier = EditorClipboard(
            clipboard = board,
            scope = scope!!,
            fonts = emptySet(),
            rules = emptyList(),
            linkSchemes = setOf("notes"),
            reader = { _, _ -> emptyList() },
            pastes = { emptyList() },
        )
        val linked = Paragraph(BlockId(1), InlineContent("Note", listOf(MarkRange(0, 4, Mark.Link(href = "notes://1", target = null, rel = null)))))

        copier.write(Fragment(listOf(linked)))
        awaitIdle()

        assertEquals(ClipContents("Note", """<p><a href="notes://1">Note</a></p>"""), board.readContents())
    }
}
