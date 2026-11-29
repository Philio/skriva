package dev.skriva.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextRegion
import dev.skriva.editor.SkrivaBlocks
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaEditorColors
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaInternalApi
import dev.skriva.editor.SkrivaToolbarColors
import dev.skriva.editor.SkrivaHeadingStyle
import dev.skriva.editor.SkrivaTypography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SkrivaMaterial3DefaultsTest {

    private val scheme = lightColorScheme(
        primary = Color(0xFF3D4FD0),
        onSurface = Color(0xFF102030),
        onSurfaceVariant = Color(0xFF46464F),
        secondaryContainer = Color(0xFFE0E1F9),
        onSecondaryContainer = Color(0xFF444559),
        surfaceContainer = Color(0xFFEFEDF4),
        surfaceContainerHigh = Color(0xFFEAE7EF),
        surfaceContainerHighest = Color(0xFFE4E1E9),
        outlineVariant = Color(0xFFC6C5D0),
    )
    private val typography = Typography(
        bodyLarge = TextStyle(fontFamily = FontFamily.Serif),
        headlineMedium = TextStyle(fontFamily = FontFamily.Cursive),
    )

    @Test
    fun GIVEN_a_material_theme_WHEN_editor_colours_are_read_THEN_they_follow_its_scheme() = runComposeUiTest {
        lateinit var colors: SkrivaEditorColors

        setContent { MaterialTheme(scheme) { colors = SkrivaMaterial3Defaults.editorColors() } }

        runOnIdle {
            assertEquals(scheme.onSurface, colors.textColor)
            assertEquals(scheme.primary, colors.cursorColor)
            assertEquals(scheme.primary, colors.linkColor)
            assertEquals(scheme.outlineVariant, colors.quoteBarColor)
            assertEquals(scheme.surfaceContainerHigh, colors.codeBlockContainerColor)
            assertEquals(scheme.surfaceContainerHighest, colors.inlineCodeContainerColor)
            assertEquals(scheme.surfaceContainer, colors.loupeContainerColor)
            assertEquals(scheme.onPrimary, colors.checkmarkColor)
        }
    }

    @Test
    fun GIVEN_a_material_theme_WHEN_toolbar_colours_are_read_THEN_they_follow_its_scheme() = runComposeUiTest {
        lateinit var colors: SkrivaToolbarColors

        setContent { MaterialTheme(scheme) { colors = SkrivaMaterial3Defaults.toolbarColors() } }

        runOnIdle {
            assertEquals(scheme.onSurfaceVariant, colors.contentColor)
            assertEquals(scheme.onSecondaryContainer, colors.activeContentColor)
            assertEquals(scheme.secondaryContainer, colors.activeContainerColor)
            assertEquals(scheme.primary, colors.accentColor)
            assertEquals(scheme.surfaceContainer, colors.menuContainerColor)
            assertEquals(scheme.onSurface, colors.menuContentColor)
            assertEquals(scheme.outlineVariant, colors.separatorColor)
        }
    }

    @Test
    fun GIVEN_a_material_typeface_WHEN_typography_is_read_THEN_text_and_headings_use_it_at_skrivas_sizes() = runComposeUiTest {
        lateinit var skriva: SkrivaTypography

        setContent { MaterialTheme(scheme, typography = typography) { skriva = SkrivaMaterial3Defaults.typography() } }

        runOnIdle {
            assertEquals(FontFamily.Serif, skriva.body.fontFamily)
            assertEquals(FontFamily.Cursive, skriva.heading(1).fontFamily)
            assertEquals(SkrivaTypography.Default.body.fontSize, skriva.body.fontSize)
            assertEquals(SkrivaTypography.Default.heading(1).fontSize, skriva.heading(1).fontSize)
        }
    }

    @Test
    fun GIVEN_a_material_label_typeface_WHEN_typography_is_read_THEN_menu_items_use_it() = runComposeUiTest {
        var read: SkrivaTypography? = null
        setContent {
            MaterialTheme(typography = Typography(labelLarge = TextStyle(fontFamily = FontFamily.Serif))) {
                read = SkrivaMaterial3Defaults.typography()
            }
        }

        runOnIdle { assertEquals(FontFamily.Serif, read!!.menuItem.fontFamily) }
    }

    @Test
    fun GIVEN_a_base_with_its_own_heading_typeface_WHEN_typography_is_read_THEN_headings_keep_it() = runComposeUiTest {
        val base = SkrivaTypography(headings = listOf(SkrivaHeadingStyle(TextStyle(fontFamily = FontFamily.Monospace, fontSize = 32.sp))))
        lateinit var skriva: SkrivaTypography

        setContent { MaterialTheme(scheme, typography = typography) { skriva = SkrivaMaterial3Defaults.typography(base) } }

        runOnIdle {
            assertEquals(FontFamily.Monospace, skriva.heading(1).fontFamily)
            assertEquals(FontFamily.Serif, skriva.body.fontFamily)
        }
    }

    @Test
    fun GIVEN_the_material_checkbox_WHEN_a_task_is_tapped_THEN_it_ticks() = runComposeUiTest {
        val task = TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("To do"))))
        val state = SkrivaEditorState(EditorValue(Document(listOf(TaskList(BlockId(1), listOf(task)))), BlockId(3), TextRegion.caret(0)))
        setContent {
            MaterialTheme(scheme) {
                SkrivaEditor(state, SkrivaMaterial3Defaults.editorColors(), checkbox = { checked, onCheckedChange ->
                    SkrivaMaterial3Defaults.Checkbox(checked, onCheckedChange)
                })
            }
        }

        onNode(isToggleable()).performClick()

        runOnIdle { assertTrue((state.value.document.blocks.single() as TaskList).children.single().checked) }
    }

    @Test
    fun GIVEN_the_material_checkbox_WHEN_a_task_shows_THEN_its_row_is_as_tall_as_with_skrivas_own_box() = runComposeUiTest {
        fun editor() = SkrivaEditorState(
            EditorValue(Document(listOf(TaskList(BlockId(1), listOf(TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("To do")))))))), BlockId(3), TextRegion.caret(0)),
        )
        setContent {
            MaterialTheme(scheme) {
                Column {
                    SkrivaEditor(editor(), SkrivaMaterial3Defaults.editorColors(), Modifier.testTag("skriva"))
                    SkrivaEditor(editor(), SkrivaMaterial3Defaults.editorColors(), Modifier.testTag("material"), checkbox = { checked, onCheckedChange ->
                        SkrivaMaterial3Defaults.Checkbox(checked, onCheckedChange)
                    })
                }
            }
        }

        assertEquals(onNodeWithTag("skriva").fetchSemanticsNode().size.height, onNodeWithTag("material").fetchSemanticsNode().size.height)
    }

    @OptIn(SkrivaInternalApi::class)
    @Test
    fun GIVEN_the_material_checkbox_WHEN_a_ticked_task_shows_read_only_THEN_it_reads_as_ticked_and_cannot_be_tapped() = runComposeUiTest {
        val task = TaskItem(BlockId(2), listOf(Paragraph(BlockId(3), InlineContent("Done"))), checked = true)
        setContent {
            MaterialTheme(scheme) {
                SkrivaBlocks(Document(listOf(TaskList(BlockId(1), listOf(task)))), SkrivaMaterial3Defaults.editorColors(), checkbox = { checked, onCheckedChange ->
                    SkrivaMaterial3Defaults.Checkbox(checked, onCheckedChange)
                })
            }
        }

        onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).assertIsOn().assertHasNoClickAction()
    }

    @Test
    fun GIVEN_a_material_theme_WHEN_the_editor_uses_the_material3_defaults_THEN_its_text_matches_the_app() = runComposeUiTest {
        val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("Themed")))), BlockId(1), TextRegion.caret(0)))

        setContent {
            MaterialTheme(scheme, typography = typography) {
                SkrivaEditor(state, SkrivaMaterial3Defaults.editorColors(), typography = SkrivaMaterial3Defaults.typography())
            }
        }

        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText("Themed").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertEquals(scheme.onSurface, results.single().layoutInput.style.color)
        assertEquals(FontFamily.Serif, results.single().layoutInput.style.fontFamily)
        assertEquals(16.sp, results.single().layoutInput.style.fontSize)
    }
}
