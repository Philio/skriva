package dev.skriva.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.sp
import dev.skriva.core.BlockId
import dev.skriva.core.EditorValue
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.core.TextType
import dev.skriva.core.commitText
import dev.skriva.core.inBlockquote
import dev.skriva.core.link
import dev.skriva.core.textType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SkrivaActionsTest {

    private val selectedHello = valueOf(paragraph(1, "Hello world")).copy(selection = TextRegion(0, 5))

    @Test
    fun GIVEN_the_actions_WHEN_they_show_THEN_undo_redo_insert_and_move_run_in_order() = runComposeUiTest {
        actionsShowing()

        val controls = onAllNodes(hasAnyAncestor(hasTestTag(ACTIONS)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ContentDescription].joinToString() }
        assertEquals(listOf("Undo", "Redo", "Insert", "Move blocks"), controls)
    }

    @Test
    fun GIVEN_no_edits_WHEN_the_actions_show_THEN_undo_and_redo_are_disabled() = runComposeUiTest {
        actionsShowing()

        onNodeWithContentDescription("Undo").assertIsNotEnabled()
        onNodeWithContentDescription("Redo").assertIsNotEnabled()
    }

    @Test
    fun GIVEN_an_edit_WHEN_undo_then_redo_are_tapped_THEN_it_goes_and_comes_back() = runComposeUiTest {
        val state = actionsShowing()
        runOnIdle { state.edit { it.commitText("x") } }

        onNodeWithContentDescription("Undo").performClick()
        runOnIdle { assertEquals(listOf("Hello world"), state.value.texts) }
        onNodeWithContentDescription("Redo").assertIsEnabled().performClick()

        runOnIdle { assertEquals(listOf("xHello world"), state.value.texts) }
    }

    @Test
    fun GIVEN_the_insert_menu_WHEN_it_opens_THEN_it_offers_link_code_block_quote_and_divider() = runComposeUiTest {
        actionsShowing()

        onNodeWithContentDescription("Insert").performClick()

        assertEquals(listOf("Link", "Code block", "Quote", "Divider"), menuItems())
    }

    @Test
    fun GIVEN_an_extension_with_an_insert_WHEN_the_menu_opens_THEN_its_item_comes_first_and_runs() = runComposeUiTest {
        var polls = 0
        val extension = object : SkrivaExtension {
            override val inserts = listOf(SkrivaInsert({ "Poll" }, SkrivaIcons.Checklist) { { polls++ } })
        }
        actionsShowing(config = SkrivaConfig(extensions = listOf(extension), labels = TestLabels))

        onNodeWithContentDescription("Insert").performClick()
        assertEquals(listOf("Poll", "Link", "Code block", "Quote", "Divider"), menuItems())
        onNodeWithText("Poll").performClick()

        runOnIdle { assertEquals(1, polls) }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_code_block_is_picked_twice_THEN_it_becomes_code_and_then_text_again() = runComposeUiTest {
        val state = actionsShowing()

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Code block").performClick()
        runOnIdle { assertEquals(TextType.Code, state.value.textType) }
        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Code block").assertIsOn().performClick()

        runOnIdle { assertEquals(TextType.Paragraph, state.value.textType) }
    }

    @Test
    fun GIVEN_a_paragraph_WHEN_quote_is_picked_THEN_it_is_quoted() = runComposeUiTest {
        val state = actionsShowing()

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Quote").performClick()

        runOnIdle { assertTrue(state.value.inBlockquote) }
    }

    @Test
    fun GIVEN_a_caret_WHEN_divider_is_picked_THEN_a_rule_is_inserted() = runComposeUiTest {
        val state = actionsShowing()

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Divider").performClick()

        runOnIdle { assertTrue(state.value.document.blocks.any { it is HorizontalRule }) }
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_a_link_without_a_scheme_is_added_THEN_it_links_over_https() = runComposeUiTest {
        val state = actionsShowing(selectedHello)

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        onNodeWithText("Add link").assertExists()
        field("Text").assertDoesNotExist()
        field("Link").performTextInput("skriva.dev")
        onNodeWithText("Apply").performClick()

        runOnIdle { assertEquals("https://skriva.dev", state.value.link) }
        onNodeWithText("Add link").assertDoesNotExist()
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_a_relative_link_is_added_THEN_it_is_kept_as_typed() = runComposeUiTest {
        val state = actionsShowing(selectedHello)

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("/docs")
        onNodeWithText("Apply").performClick()

        runOnIdle { assertEquals("/docs", state.value.link) }
    }

    @Test
    fun GIVEN_addresses_WHEN_a_scheme_is_added_THEN_only_hostnames_get_https() {
        val relative = listOf("/docs", "#top", "?page=2", "./docs", "../docs")

        assertEquals(relative, relative.map { withScheme(it) })
        assertEquals(
            listOf("https://skriva.dev", "https://skriva.dev/docs", "notes://1"),
            listOf("skriva.dev", "//skriva.dev/docs", "notes://1").map { withScheme(it) },
        )
    }

    @Test
    fun GIVEN_a_selected_word_WHEN_a_javascript_link_is_typed_THEN_it_cannot_be_applied() = runComposeUiTest {
        val state = actionsShowing(selectedHello)

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("javascript:alert(1)")

        onNodeWithText("Apply").assertIsNotEnabled().performClick()
        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_link_schemes_WHEN_a_link_with_one_of_them_is_typed_THEN_it_can_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = setOf("https", "notes")))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("Notes://1")
        onNodeWithText("Apply").performClick()

        runOnIdle { assertEquals("Notes://1", state.value.link) }
    }

    @Test
    fun GIVEN_link_schemes_WHEN_a_link_with_another_scheme_is_typed_THEN_it_cannot_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = setOf("https")))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("mailto:hello@skriva.dev")

        onNodeWithText("Apply").assertIsNotEnabled().performClick()
        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_the_default_link_schemes_WHEN_an_FTP_link_is_typed_THEN_it_cannot_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello)

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("ftp://skriva.dev")

        onNodeWithText("Apply").assertIsNotEnabled().performClick()
        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_link_schemes_turned_off_WHEN_a_link_with_any_scheme_is_typed_THEN_it_can_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = null))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("notes://1")
        onNodeWithText("Apply").performClick()

        runOnIdle { assertEquals("notes://1", state.value.link) }
    }

    @Test
    fun GIVEN_no_link_schemes_allowed_WHEN_a_web_address_is_typed_THEN_it_cannot_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = emptySet()))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("skriva.dev")

        onNodeWithText("Apply").assertIsNotEnabled().performClick()
        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_no_link_schemes_allowed_WHEN_a_relative_link_is_typed_THEN_it_can_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = emptySet()))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("#top")
        onNodeWithText("Apply").performClick()

        runOnIdle { assertEquals("#top", state.value.link) }
    }

    @Test
    fun GIVEN_link_schemes_without_https_WHEN_a_protocol_relative_link_is_typed_THEN_it_cannot_be_applied() = runComposeUiTest {
        val state = actionsShowing(value = selectedHello, config = TestConfig.copy(linkSchemes = setOf("notes")))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Link").performTextInput("//skriva.dev")

        onNodeWithText("Apply").assertIsNotEnabled().performClick()
        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_a_caret_WHEN_a_link_is_added_with_its_text_THEN_the_linked_text_is_inserted() = runComposeUiTest {
        val state = actionsShowing()

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        field("Text").performTextInput("site")
        field("Link").performTextInput("https://example.com")
        onNodeWithText("Apply").performClick()

        runOnIdle {
            assertEquals(listOf("siteHello world"), state.value.texts)
            assertEquals(listOf(MarkRange(0, 4, Mark.Link("https://example.com"))), (state.value.document.blocks.single() as Paragraph).content.marks)
        }
    }

    @Test
    fun GIVEN_a_selected_link_WHEN_the_link_dialog_removes_it_THEN_the_text_is_plain() = runComposeUiTest {
        val linked = Paragraph(BlockId(1), InlineContent("Hello world", listOf(MarkRange(0, 5, Mark.Link("https://example.com")))))
        val state = actionsShowing(valueOf(linked).copy(selection = TextRegion(0, 5)))

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()
        onNodeWithText("Edit link").assertExists()
        onNodeWithText("Remove").performClick()

        runOnIdle { assertNull(state.value.link) }
    }

    @Test
    fun GIVEN_inserts_that_swap_places_WHEN_one_is_picked_THEN_its_own_action_runs() = runComposeUiTest {
        val picked = mutableListOf<String>()
        fun extension(name: String) = object : SkrivaExtension {
            override val inserts = listOf(
                SkrivaInsert({ name }, SkrivaIcons.Add) {
                    val own = remember { name }
                    val action = { picked += own }
                    action
                },
            )
        }
        val poll = extension("Poll")
        val video = extension("Video")
        var extensions by mutableStateOf(listOf(poll, video))
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello")))
        setContent { SkrivaActions(state, TestToolbarColors, config = SkrivaConfig(extensions = extensions, labels = TestLabels)) }

        extensions = listOf(video, poll)
        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Video").performClick()

        runOnIdle { assertEquals(listOf("Video"), picked) }
    }

    @Test
    fun GIVEN_move_WHEN_tapped_THEN_reorder_mode_turns_on_and_the_button_is_on() = runComposeUiTest {
        val state = actionsShowing()

        onNodeWithContentDescription("Move blocks").performClick()

        runOnIdle { assertTrue(state.reorderMode) }
        onNodeWithContentDescription("Move blocks").assertIsOn()
    }

    @Test
    fun GIVEN_the_link_dialog_WHEN_it_opens_THEN_its_text_follows_the_material3_dialog_type_scale() = runComposeUiTest {
        actionsShowing(selectedHello)

        onNodeWithContentDescription("Insert").performClick()
        onNodeWithText("Link").performClick()

        assertEquals(24.sp, onNodeWithText("Add link").layout().layoutInput.style.fontSize)
        assertEquals(12.sp, onNodeWithText("Link").layout().layoutInput.style.fontSize)
        assertEquals(16.sp, field("Link").layout().layoutInput.style.fontSize)
    }

    @Test
    fun GIVEN_an_extension_rebuilt_with_keyed_inserts_WHEN_the_actions_recompose_THEN_each_insert_keeps_what_it_remembered() = runComposeUiTest {
        var remembered = 0
        val state = SkrivaEditorState(valueOf(paragraph(1, "Hello world")))
        var version by mutableStateOf(0)
        setContent {
            val config = remember(version) { TestConfig.copy(extensions = listOf(rememberingExtension(onRemember = { remembered++ }))) }
            SkrivaActions(state = state, colors = TestToolbarColors, config = config)
        }

        runOnIdle { version++ }

        runOnIdle { assertEquals(1, remembered) }
    }

    private fun rememberingExtension(onRemember: () -> Int) = object : SkrivaExtension {
        override val inserts = listOf(
            SkrivaInsert(label = { "Poll" }, icon = SkrivaIcons.Add, key = "poll", rememberAction = { _ ->
                remember { onRemember() }
                val action: () -> Unit = {}
                action
            }),
        )
    }

    private fun ComposeUiTest.field(label: String) = onNode(hasSetTextAction() and hasContentDescription(label))

    private fun ComposeUiTest.menuItems(): List<String> =
        onAllNodes(hasAnyAncestor(isPopup()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))
            .fetchSemanticsNodes()
            .filter { it.config[SemanticsProperties.Role] in setOf(Role.Button, Role.Checkbox) }
            .map { it.config[SemanticsProperties.Text].joinToString() }

    private fun ComposeUiTest.actionsShowing(
        value: EditorValue = valueOf(paragraph(1, "Hello world")),
        config: SkrivaConfig = TestConfig,
    ): SkrivaEditorState {
        val state = SkrivaEditorState(value)
        setContent {
            Column {
                SkrivaActions(state, TestToolbarColors, Modifier.testTag(ACTIONS), config = config)
                SkrivaEditor(state, TestEditorColors, config = config)
            }
        }
        return state
    }

    private companion object {
        const val ACTIONS = "actions"
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }
}
