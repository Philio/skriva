package dev.skriva.viewer

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.editor.SkrivaEditorDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation

private const val VIEWER = "viewer"

@OptIn(ExperimentalTestApi::class)
class SkrivaViewerTest {

    private val TestEditorColors = SkrivaEditorDefaults.colors(content = Color(0xFF1B1B21), accent = Color(0xFF3D4FD0), container = Color.White, outline = Color(0xFFC6C5D0))

    private val document = Document(
        listOf(
            Heading(BlockId(1), 1, InlineContent("Title")),
            Paragraph(BlockId(2), InlineContent("Read me", listOf(MarkRange(0, 4, Mark.Bold)))),
        ),
    )

    @Test
    fun GIVEN_a_custom_checkbox_WHEN_a_task_is_viewed_THEN_it_draws_the_task() = runComposeUiTest {
        val tasks = Document(listOf(TaskList(BlockId(1), listOf(TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("Milk"))))))))
        var drawn = ""
        setContent {
            SkrivaViewer(document = tasks, colors = TestEditorColors, checkbox = { checked, _ ->
                drawn = if (checked) "Got" else "Need"
                BasicText(drawn)
            })
        }

        runOnIdle { assertEquals("Need", drawn) }
    }

    @Test
    fun GIVEN_a_document_WHEN_viewed_THEN_its_text_shows() = runComposeUiTest {
        viewing(document)

        onNodeWithText("Title").assertExists()
        onNodeWithText("Read me").assertExists()
    }

    @Test
    fun GIVEN_a_content_colour_WHEN_viewed_THEN_the_text_takes_it() = runComposeUiTest {
        val colors = SkrivaEditorDefaults.colors(content = Color.Red, accent = Color.Blue, container = Color.White, outline = Color.Gray)

        setContent { SkrivaViewer(Document(listOf(Paragraph(BlockId(1), InlineContent("Tinted")))), colors) }


        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText("Tinted").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertEquals(Color.Red, results.single().layoutInput.style.color)
    }

    @Test
    fun GIVEN_selectable_text_WHEN_long_pressed_THEN_copy_and_select_all_are_offered_but_not_paste_or_cut() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        viewing(document, menu = menu)

        onNodeWithText("Read me").performTouchInput { longClick(centerLeft + Offset(20f, 0f)) }

        runOnIdle {
            assertEquals(TextToolbarStatus.Shown, menu.status)
            assertTrue(menu.copy != null && menu.selectAll != null)
            assertTrue(menu.paste == null && menu.cut == null)
        }
    }

    @Test
    fun GIVEN_selection_turned_off_WHEN_long_pressed_THEN_nothing_is_offered() = runComposeUiTest {
        val menu = RecordingTextToolbar()
        viewing(document, menu = menu, selectable = false)

        onNodeWithText("Read me").performTouchInput { longClick(centerLeft + Offset(20f, 0f)) }

        runOnIdle {
            assertNull(menu.copy)
            assertEquals(TextToolbarStatus.Hidden, menu.status)
            assertEquals(emptyList(), contextMenu.keys)
        }
    }

    @Test
    fun GIVEN_selectable_text_WHEN_a_link_is_tapped_THEN_it_still_opens() = runComposeUiTest {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        val linked = Document(listOf(Paragraph(BlockId(1), InlineContent("Skriva", listOf(MarkRange(0, 6, Mark.Link("https://skriva.dev")))))))
        viewing(linked, uriHandler = handler)

        onAllNodesWithText("Skriva").onFirst().performTouchInput { click(centerLeft + Offset(20f, 0f)) }

        runOnIdle { assertEquals(listOf("https://skriva.dev"), opened) }
    }

    @Test
    fun GIVEN_a_document_ending_in_empty_lines_WHEN_viewed_THEN_they_take_no_space() = runComposeUiTest {
        val trimmed = Document(listOf(Paragraph(BlockId(1), InlineContent("Hi"))))
        val padded = Document(
            listOf(
                Paragraph(BlockId(1), InlineContent("Hi")),
                Paragraph(BlockId(2)),
                Heading(BlockId(3), 2, InlineContent()),
                Paragraph(BlockId(4), InlineContent("  ")),
            ),
        )

        assertEquals(heightOf(trimmed, selectable = true), heightOf(padded, selectable = true))
        assertEquals(heightOf(trimmed, selectable = false), heightOf(padded, selectable = false))
    }

    @Test
    fun GIVEN_an_empty_line_between_paragraphs_WHEN_viewed_THEN_it_keeps_its_space() = runComposeUiTest {
        val joined = Document(listOf(Paragraph(BlockId(1), InlineContent("Hi")), Paragraph(BlockId(2), InlineContent("There"))))
        val spaced = Document(listOf(Paragraph(BlockId(1), InlineContent("Hi")), Paragraph(BlockId(2)), Paragraph(BlockId(3), InlineContent("There"))))

        assertTrue(heightOf(spaced, selectable = true) > heightOf(joined, selectable = true))
    }

    private var viewed by mutableStateOf(Document(emptyList()))
    private var viewedSelectable by mutableStateOf(true)
    private var contentSet = false

    @Test
    fun GIVEN_a_document_far_taller_than_the_viewer_WHEN_it_shows_THEN_it_builds_only_what_is_near_the_screen_and_scrolls_to_the_rest() = runComposeUiTest {
        setContent { SkrivaViewer(long, TestEditorColors, Modifier.fillMaxSize()) }

        onNodeWithText("Paragraph 1").assertIsDisplayed()
        onNodeWithText("Paragraph 300").assertDoesNotExist()

        onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Paragraph 300"))

        onNodeWithText("Paragraph 300").assertIsDisplayed()
    }

    @Test
    fun GIVEN_content_padding_WHEN_the_viewer_shows_THEN_the_first_block_starts_inside_it() = runComposeUiTest {
        setContent { SkrivaViewer(long, TestEditorColors, Modifier.fillMaxSize().testTag(VIEWER), contentPadding = PaddingValues(start = 24.dp, top = 40.dp)) }

        val viewer = onNodeWithTag(VIEWER).getBoundsInRoot()
        val first = onNodeWithText("Paragraph 1").getBoundsInRoot()
        assertEquals((viewer.left + 24.dp).value, first.left.value, 0.5f)
        assertEquals((viewer.top + 40.dp).value, first.top.value, 0.5f)
    }

    private val long = Document((1L..300L).map { Paragraph(BlockId(it), InlineContent("Paragraph $it")) })

    private fun ComposeUiTest.heightOf(document: Document, selectable: Boolean): Dp {
        viewed = document
        viewedSelectable = selectable
        if (!contentSet) {
            setContent { SkrivaViewer(viewed, TestEditorColors, Modifier.testTag(VIEWER), selectable = viewedSelectable) }
            contentSet = true
        }
        return onNodeWithTag(VIEWER).getBoundsInRoot().height
    }

    private val contextMenu = RecordingContextMenu()

    private fun ComposeUiTest.viewing(
        document: Document,
        menu: TextToolbar = RecordingTextToolbar(),
        selectable: Boolean = true,
        uriHandler: UriHandler? = null,
    ) {
        setContent {
            CompositionLocalProvider(LocalTextToolbar provides menu, LocalTextContextMenuToolbarProvider provides contextMenu) {
                if (uriHandler == null) {
                    SkrivaViewer(document, TestEditorColors, selectable = selectable)
                } else {
                    CompositionLocalProvider(LocalUriHandler provides uriHandler) { SkrivaViewer(document, TestEditorColors, selectable = selectable) }
                }
            }
        }
    }

    private class RecordingContextMenu : TextContextMenuProvider {
        var keys: List<Any> = emptyList()

        override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
            keys = dataProvider.data().components.map { it.key }
            awaitCancellation()
        }
    }

    private class RecordingTextToolbar : TextToolbar {
        var copy: (() -> Unit)? = null
        var paste: (() -> Unit)? = null
        var cut: (() -> Unit)? = null
        var selectAll: (() -> Unit)? = null
        override var status: TextToolbarStatus = TextToolbarStatus.Hidden
            private set

        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {
            copy = onCopyRequested
            paste = onPasteRequested
            cut = onCutRequested
            selectAll = onSelectAllRequested
            status = TextToolbarStatus.Shown
        }

        override fun hide() {
            copy = null
            status = TextToolbarStatus.Hidden
        }
    }
}
