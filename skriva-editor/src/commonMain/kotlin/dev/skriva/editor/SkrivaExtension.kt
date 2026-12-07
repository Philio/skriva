package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import dev.skriva.core.CustomBlock
import dev.skriva.core.removeCustomBlock
import dev.skriva.core.updateCustomBlock
import dev.skriva.html.HtmlBlockRule

interface SkrivaExtension {
    val blocks: List<SkrivaBlockType> get() = emptyList()
    val inserts: List<SkrivaInsert> get() = emptyList()
    val pastes: List<SkrivaPaste> get() = emptyList()

    @Composable
    fun Effects(state: SkrivaEditorState) {
    }
}

@Immutable
class SkrivaInsert(
    val label: @Composable () -> String,
    val icon: ImageVector,
    val key: Any? = null,
    val rememberAction: @Composable (SkrivaEditorState) -> () -> Unit,
)

@Immutable
class SkrivaPaste(
    val mimeTypes: Set<String>,
    val rememberAction: @Composable (SkrivaEditorState) -> suspend (SkrivaPastedContent) -> Unit,
)

class SkrivaPastedContent(
    val mimeType: String,
    private val read: suspend () -> ByteArray?,
    private val copy: suspend (path: String) -> Boolean,
) {
    suspend fun bytes(): ByteArray? = read()

    suspend fun copyTo(path: String): Boolean = copy(path)
}

@Immutable
class SkrivaBlockType(
    val type: String,
    val html: HtmlBlockRule? = null,
    val content: @Composable SkrivaBlockScope.() -> Unit,
)

@Stable
class SkrivaBlockScope internal constructor(
    val block: CustomBlock,
    val state: SkrivaEditorState?,
    val colors: SkrivaBlockColors,
    val textStyle: TextStyle,
) {
    val editable: Boolean get() = state != null

    fun update(attrs: Map<String, String>) {
        state?.edit { it.updateCustomBlock(block.id, attrs) }
    }

    fun remove() {
        state?.edit { it.removeCustomBlock(block.id) }
    }
}

@Immutable
data class SkrivaBlockColors(
    val content: Color,
    val accent: Color,
    val surface: Color,
    val border: Color,
)
