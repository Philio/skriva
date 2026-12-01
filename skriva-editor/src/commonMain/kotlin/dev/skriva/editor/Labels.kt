package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.skriva.editor.resources.Res
import dev.skriva.editor.resources.add_link
import dev.skriva.editor.resources.align_centre
import dev.skriva.editor.resources.align_left
import dev.skriva.editor.resources.align_right
import dev.skriva.editor.resources.alignment
import dev.skriva.editor.resources.apply
import dev.skriva.editor.resources.bold
import dev.skriva.editor.resources.bulleted_list
import dev.skriva.editor.resources.cancel
import dev.skriva.editor.resources.checklist
import dev.skriva.editor.resources.clear_colour
import dev.skriva.editor.resources.clear_formatting
import dev.skriva.editor.resources.code_block
import dev.skriva.editor.resources.decrease_indent
import dev.skriva.editor.resources.default_font
import dev.skriva.editor.resources.divider
import dev.skriva.editor.resources.edit_link
import dev.skriva.editor.resources.font
import dev.skriva.editor.resources.font_casual
import dev.skriva.editor.resources.font_condensed
import dev.skriva.editor.resources.font_monospace
import dev.skriva.editor.resources.font_script
import dev.skriva.editor.resources.font_serif
import dev.skriva.editor.resources.font_typewriter
import dev.skriva.editor.resources.heading
import dev.skriva.editor.resources.highlight
import dev.skriva.editor.resources.increase_indent
import dev.skriva.editor.resources.inline_code
import dev.skriva.editor.resources.insert
import dev.skriva.editor.resources.italic
import dev.skriva.editor.resources.justify
import dev.skriva.editor.resources.link
import dev.skriva.editor.resources.link_text
import dev.skriva.editor.resources.move_block
import dev.skriva.editor.resources.move_blocks
import dev.skriva.editor.resources.numbered_list
import dev.skriva.editor.resources.paragraph
import dev.skriva.editor.resources.quote
import dev.skriva.editor.resources.redo
import dev.skriva.editor.resources.remove_link
import dev.skriva.editor.resources.strikethrough
import dev.skriva.editor.resources.text_colour
import dev.skriva.editor.resources.text_style
import dev.skriva.editor.resources.underline
import dev.skriva.editor.resources.undo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class Label {
    Undo,
    MoveBlock,
    Redo,
    TextStyle,
    Paragraph,
    Font,
    DefaultFont,
    Bold,
    Italic,
    Underline,
    Strikethrough,
    TextColour,
    Highlight,
    ClearColour,
    NumberedList,
    BulletedList,
    Checklist,
    DecreaseIndent,
    IncreaseIndent,
    Quote,
    Alignment,
    AlignLeft,
    AlignCentre,
    AlignRight,
    Justify,
    CodeBlock,
    InlineCode,
    ClearFormatting,
    Insert,
    Link,
    Divider,
    MoveBlocks,
    AddLink,
    EditLink,
    LinkText,
    RemoveLink,
    Apply,
    Cancel,
}

@Immutable
@ConsistentCopyVisibility
data class ResolvedSkrivaLabels internal constructor(
    val undo: String,
    val moveBlock: String,
    val redo: String,
    val textStyle: String,
    val paragraph: String,
    val heading: (level: Int) -> String,
    val font: String,
    val defaultFont: String,
    val bold: String,
    val italic: String,
    val underline: String,
    val strikethrough: String,
    val textColour: String,
    val highlight: String,
    val clearColour: String,
    val numberedList: String,
    val bulletedList: String,
    val checklist: String,
    val decreaseIndent: String,
    val increaseIndent: String,
    val quote: String,
    val alignment: String,
    val alignLeft: String,
    val alignCentre: String,
    val alignRight: String,
    val justify: String,
    val codeBlock: String,
    val inlineCode: String,
    val clearFormatting: String,
    val insert: String,
    val link: String,
    val divider: String,
    val moveBlocks: String,
    val addLink: String,
    val editLink: String,
    val linkText: String,
    val removeLink: String,
    val apply: String,
    val cancel: String,
    internal val fontNames: Map<String, String>,
) {
    fun fontName(font: SkrivaFont): String = fontNames[font.key]?.takeIf { font in SkrivaFonts.Defaults } ?: font.label
}

@Composable
internal fun SkrivaLabels.moveBlockLabel(): String = moveBlock ?: rememberSystemLabels()[Label.MoveBlock] ?: stringResource(Res.string.move_block)

@Composable
fun SkrivaLabels.resolve(): ResolvedSkrivaLabels {
    val system = rememberSystemLabels()
    val headingFormat = heading ?: stringResource(Res.string.heading).let { format ->
        remember(format) { { level: Int -> format.replace("%1\$d", level.toString()) } }
    }

    @Composable
    fun pick(override: String?, label: Label, resource: StringResource): String = override ?: system[label] ?: stringResource(resource)

    return ResolvedSkrivaLabels(
        undo = pick(undo, Label.Undo, Res.string.undo),
        moveBlock = pick(moveBlock, Label.MoveBlock, Res.string.move_block),
        redo = pick(redo, Label.Redo, Res.string.redo),
        textStyle = pick(textStyle, Label.TextStyle, Res.string.text_style),
        paragraph = pick(paragraph, Label.Paragraph, Res.string.paragraph),
        heading = headingFormat,
        font = pick(font, Label.Font, Res.string.font),
        defaultFont = pick(defaultFont, Label.DefaultFont, Res.string.default_font),
        bold = pick(bold, Label.Bold, Res.string.bold),
        italic = pick(italic, Label.Italic, Res.string.italic),
        underline = pick(underline, Label.Underline, Res.string.underline),
        strikethrough = pick(strikethrough, Label.Strikethrough, Res.string.strikethrough),
        textColour = pick(textColour, Label.TextColour, Res.string.text_colour),
        highlight = pick(highlight, Label.Highlight, Res.string.highlight),
        clearColour = pick(clearColour, Label.ClearColour, Res.string.clear_colour),
        numberedList = pick(numberedList, Label.NumberedList, Res.string.numbered_list),
        bulletedList = pick(bulletedList, Label.BulletedList, Res.string.bulleted_list),
        checklist = pick(checklist, Label.Checklist, Res.string.checklist),
        decreaseIndent = pick(decreaseIndent, Label.DecreaseIndent, Res.string.decrease_indent),
        increaseIndent = pick(increaseIndent, Label.IncreaseIndent, Res.string.increase_indent),
        quote = pick(quote, Label.Quote, Res.string.quote),
        alignment = pick(alignment, Label.Alignment, Res.string.alignment),
        alignLeft = pick(alignLeft, Label.AlignLeft, Res.string.align_left),
        alignCentre = pick(alignCentre, Label.AlignCentre, Res.string.align_centre),
        alignRight = pick(alignRight, Label.AlignRight, Res.string.align_right),
        justify = pick(justify, Label.Justify, Res.string.justify),
        codeBlock = pick(codeBlock, Label.CodeBlock, Res.string.code_block),
        inlineCode = pick(inlineCode, Label.InlineCode, Res.string.inline_code),
        clearFormatting = pick(clearFormatting, Label.ClearFormatting, Res.string.clear_formatting),
        insert = pick(insert, Label.Insert, Res.string.insert),
        link = pick(link, Label.Link, Res.string.link),
        divider = pick(divider, Label.Divider, Res.string.divider),
        moveBlocks = pick(moveBlocks, Label.MoveBlocks, Res.string.move_blocks),
        addLink = pick(addLink, Label.AddLink, Res.string.add_link),
        editLink = pick(editLink, Label.EditLink, Res.string.edit_link),
        linkText = pick(linkText, Label.LinkText, Res.string.link_text),
        removeLink = pick(removeLink, Label.RemoveLink, Res.string.remove_link),
        apply = pick(apply, Label.Apply, Res.string.apply),
        cancel = pick(cancel, Label.Cancel, Res.string.cancel),
        fontNames = mapOf(
            "serif" to stringResource(Res.string.font_serif),
            "monospace" to stringResource(Res.string.font_monospace),
            "typewriter" to stringResource(Res.string.font_typewriter),
            "condensed" to stringResource(Res.string.font_condensed),
            "script" to stringResource(Res.string.font_script),
            "casual" to stringResource(Res.string.font_casual),
        ),
    )
}

@Composable
internal expect fun rememberSystemLabels(): Map<Label, String>
