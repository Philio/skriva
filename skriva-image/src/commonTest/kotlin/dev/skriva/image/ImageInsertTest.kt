package dev.skriva.image

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.skriva.core.BlockId
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.InlineContent
import dev.skriva.core.Paragraph
import dev.skriva.core.TextRegion
import dev.skriva.editor.SkrivaActions
import dev.skriva.editor.SkrivaConfig
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.editor.SkrivaLabels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalTestApi::class)
class ImageInsertTest {

    @Test
    fun GIVEN_the_image_extension_WHEN_the_insert_menu_opens_THEN_image_comes_first() = runComposeUiTest {
        val state = SkrivaEditorState(EditorValue(Document(listOf(Paragraph(BlockId(1), InlineContent("Hello")))), BlockId(1), TextRegion.caret(0)))
        setContent {
            val config = SkrivaConfig(
                labels = SkrivaLabels(insert = "Insert", link = "Link", divider = "Divider"),
                extensions = listOf(SkrivaImages(labels = TestImageLabels)),
            )
            Column {
                SkrivaActions(state, TestToolbarColors, config = config)
                SkrivaEditor(state, TestEditorColors, config = config)
            }
        }

        onNodeWithContentDescription("Insert").performClick()

        val items = onAllNodes(hasAnyAncestor(isPopup()) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].joinToString() }
        assertEquals(listOf("Image", "Link", "Divider"), items)
    }

    @Test
    fun GIVEN_the_images_extension_is_rebuilt_with_new_upload_state_WHEN_its_insert_is_keyed_THEN_the_key_stays_the_same() {
        val before = SkrivaImages().inserts.single().key
        val after = SkrivaImages(uploads = mapOf("file:///tmp/a.jpg" to ImageUpload.Uploading)).inserts.single().key

        assertNotNull(before)
        assertEquals(before, after)
    }
}
