package dev.skriva.editor

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ToolbarButtonSizeTest {

    @Test
    fun GIVEN_a_toolbar_button_WHEN_it_shows_THEN_it_is_Materials_40dp_icon_button() = runComposeUiTest {
        setContent { ProvideToolbarStyle(colors = TestToolbarColors) { ToolbarButton(icon = SkrivaIcons.Bold, label = "Bold", onClick = {}) } }

        onNodeWithContentDescription("Bold").assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
    }
}
