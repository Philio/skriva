package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.unit.toSize
import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.BulletList
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextRegion
import dev.skriva.core.textBlocks

const val EDITOR = "editor"

val TestEditorColors = SkrivaEditorDefaults.colors(content = Color(0xFF1B1B21), accent = Color(0xFF3D4FD0), container = Color.White, outline = Color(0xFFC6C5D0))

val TestToolbarColors = SkrivaToolbarDefaults.colors(content = Color(0xFF1B1B21), accent = Color(0xFF3D4FD0), container = Color.White, outline = Color(0xFFC6C5D0))

val TestLabels = SkrivaLabels(
    undo = "Undo",
    moveBlock = "Drag to move",
    redo = "Redo",
    textStyle = "Text style",
    paragraph = "Text",
    heading = { level -> "Heading $level" },
    font = "Font",
    defaultFont = "Default",
    bold = "Bold",
    italic = "Italic",
    underline = "Underline",
    strikethrough = "Strikethrough",
    textColour = "Text colour",
    highlight = "Highlight",
    clearColour = "Clear colour",
    numberedList = "Numbered list",
    bulletedList = "Bulleted list",
    checklist = "Checklist",
    decreaseIndent = "Decrease indent",
    increaseIndent = "Increase indent",
    quote = "Quote",
    alignment = "Alignment",
    alignLeft = "Left",
    alignCentre = "Centre",
    alignRight = "Right",
    justify = "Justify",
    codeBlock = "Code block",
    inlineCode = "Inline code",
    clearFormatting = "Clear formatting",
    insert = "Insert",
    link = "Link",
    divider = "Divider",
    moveBlocks = "Move blocks",
    addLink = "Add link",
    editLink = "Edit link",
    linkText = "Text",
    removeLink = "Remove",
    apply = "Apply",
    cancel = "Cancel",
)

val TestConfig = SkrivaConfig(labels = TestLabels)

fun isSwatch(colour: String) = SemanticsMatcher.expectValue(SwatchColour, colour)

@Composable
fun AndroidLook(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSelectionLook provides SelectionLook.Android, content = content)
}

fun paragraph(id: Long, text: String) = Paragraph(BlockId(id), InlineContent(text))

fun divider(id: Long) = HorizontalRule(BlockId(id))

fun bullets(id: Long, vararg items: ListItem) = BulletList(BlockId(id), items.toList())

fun item(id: Long, vararg children: Block) = ListItem(BlockId(id), children.toList())

fun tasks(id: Long, vararg items: TaskItem) = TaskList(BlockId(id), items.toList())

fun task(id: Long, vararg children: Block, checked: Boolean = false) = TaskItem(BlockId(id), children.toList(), checked)

fun valueOf(vararg blocks: Block, focus: Long = blocks.first().id.value, caret: Int = 0) =
    EditorValue(Document(blocks.toList()), BlockId(focus), TextRegion.caret(caret))

val EditorValue.texts: List<String>
    get() = document.textBlocks().map { it.content.text }

fun SemanticsNodeInteraction.boundsOnScreen(): Rect {
    val node = fetchSemanticsNode()
    return Rect(node.positionOnScreen, node.size.toSize())
}
