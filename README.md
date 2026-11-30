# Skriva

Skriva is a rich text editor for Compose and Compose Multiplatform, currently targeting Android and iOS. Its documents are built from blocks, but you edit them seamlessly as one continuous piece of text.

You can select across blocks, copy and paste with other apps, and drag blocks around to reorder them. The selection handles, magnifier and edit menu match the platform you're on.

## Features

- Bold, italic, underline, strikethrough, inline code, links, text colour, highlight and fonts
- Headings, nested bulleted, numbered and checklists, quotes, code blocks, dividers and alignment
- Named paragraph styles, like a caption
- Image blocks with upload support, and an extension API for your own blocks
- Undo and redo, block reordering and hardware keyboard shortcuts
- Copy and paste that keeps formatting, in both directions
- Android-style selection on Android and iOS-style selection on iOS
- A read-only viewer
- HTML, JSON, Tiptap JSON and protobuf converters
- Material 3 theming

## Install

Skriva is published to Maven Central. Add the BOM and whichever modules you need to your version catalog:

```toml
[versions]
skriva = "0.1.0"

[libraries]
skriva-bom = { module = "dev.skriva:skriva-bom", version.ref = "skriva" }
skriva-editor = { module = "dev.skriva:skriva-editor" }
skriva-material3 = { module = "dev.skriva:skriva-material3" }
```

Then add them to your shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.skriva.bom))
            implementation(libs.skriva.editor)
            implementation(libs.skriva.material3)
        }
    }
}
```

In an Android-only project, add them to your app's dependencies instead:

```kotlin
dependencies {
    implementation(platform(libs.skriva.bom))
    implementation(libs.skriva.editor)
    implementation(libs.skriva.material3)
}
```

| Module | Contents |
|---|---|
| `skriva-editor` | `SkrivaEditor`, `SkrivaToolbar`, `SkrivaActions` and `SkrivaEditorState`. Includes `skriva-core` and `skriva-html` |
| `skriva-viewer` | `SkrivaViewer`, for read-only documents |
| `skriva-material3` | Colours, typography and a checkbox based on your `MaterialTheme` |
| `skriva-image` | Image blocks, with a photo picker and upload support |
| `skriva-core` | The document model and editing commands, without any UI |
| `skriva-html` | HTML converter |
| `skriva-json` | JSON converter |
| `skriva-tiptap` | Tiptap JSON converter, for documents shared with the Tiptap web editor |
| `skriva-protobuf` | Protobuf converter |

Supported platforms are Android (minSdk 24) and iOS (arm64 devices and the arm64 simulator), with Kotlin 2.4 and Compose Multiplatform 1.12.

## Quick start

`SkrivaEditor` and `SkrivaToolbar` are separate composables that share a `SkrivaEditorState`, so you can lay them out however you like. Here the undo, redo and insert buttons go in the top bar, and the toolbar sits above the keyboard:

```kotlin
@Composable
fun NoteEditor() {
    val state = rememberSaveable(saver = SkrivaEditorState.Saver) { SkrivaEditorState(document = Document(blocks = emptyList())) }
    val editorColors = SkrivaMaterial3Defaults.editorColors()
    val toolbarColors = SkrivaMaterial3Defaults.toolbarColors()
    val typography = SkrivaMaterial3Defaults.typography()
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkrivaActions(state = state, colors = toolbarColors, typography = typography)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            ) {
                HorizontalDivider()
                SkrivaToolbar(state = state, colors = toolbarColors, modifier = Modifier.fillMaxWidth(), typography = typography)
            }
        },
    ) { padding ->
        SkrivaEditor(
            state = state,
            colors = editorColors,
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            typography = typography,
            contentPadding = PaddingValues(bottom = 16.dp),
            checkbox = { checked, onCheckedChange ->
                SkrivaMaterial3Defaults.Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            },
        )
    }
}
```

The current document is in `state.value.document`. To save changes as they happen:

```kotlin
LaunchedEffect(state) {
    snapshotFlow { state.value.document }.collectLatest { document ->
        notes.save(json = SkrivaJson.write(document = document))
    }
}
```

The editing commands in `skriva-core` can also be run from code:

```kotlin
state.edit { it.toggleMark(mark = Mark.Bold) }
state.edit { it.insertHorizontalRule() }
```

### Keyboard

The editor scrolls the caret into view by itself, so your window shouldn't also move when the keyboard opens.

On Android, use edge-to-edge with `adjustResize`. The insets padding in the example above then keeps the toolbar on top of the keyboard:

```xml
<activity
    android:name=".MainActivity"
    android:windowSoftInputMode="adjustResize" />
```

On iOS, turn off Compose's focus scrolling:

```kotlin
fun MainViewController() = ComposeUIViewController(
    configure = { onFocusBehavior = OnFocusBehavior.DoNothing },
) {
    App()
}
```

## Viewer

`SkrivaViewer` shows a document without editing. The text can still be selected and copied unless you pass `selectable = false`.

```kotlin
SkrivaViewer(
    document = note.document,
    colors = SkrivaMaterial3Defaults.editorColors(),
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    typography = SkrivaMaterial3Defaults.typography(),
)
```

## Loading and saving

Every converter has a `write` and a `read`:

```kotlin
val json = SkrivaJson.write(document = document)
val fromJson = SkrivaJson.read(json = json)

val html = SkrivaHtml.write(document = document, config = config)
val fromHtml = SkrivaHtml.read(html = html, config = config)

val tiptap = SkrivaTiptap.write(document = document)
val fromTiptap = SkrivaTiptap.read(json = tiptap)

val bytes = SkrivaProtobuf.write(document = document)
val fromBytes = SkrivaProtobuf.read(bytes = bytes)
```

JSON is Skriva's native format and keeps everything, so start there if you're not sure. HTML works for the web and email. Pass it your `SkrivaConfig` (these overloads are in `dev.skriva.editor`) to keep custom fonts and blocks. Tiptap JSON is for sharing documents with a [Tiptap](https://tiptap.dev) editor on the web, and protobuf is the most compact.

To keep the document when the screen rotates, or when Android closes the app in the background, remember the state with `rememberSaveable` and `SkrivaEditorState.Saver`, as in the quick start. It saves the document, caret and selection, but not the undo history. Android asks apps to keep saved state under about 50KB, so for long documents save the document yourself instead, for example as JSON in a file or database.

## Customising

### Colours

`skriva-material3` takes its colours from your `MaterialTheme`. You can override any of them:

```kotlin
val editorColors = SkrivaMaterial3Defaults.editorColors(linkColor = MaterialTheme.colorScheme.tertiary)
```

If you're not using Material 3, start from four base colours and override individual colours the same way:

```kotlin
val editorColors = SkrivaEditorDefaults.colors(
    content = Color(0xFF1B1B1F),
    accent = Color(0xFF3346F0),
    container = Color(0xFFFBF8FF),
    outline = Color(0xFFC6C5D0),
)
val toolbarColors = SkrivaToolbarDefaults.colors(
    content = Color(0xFF1B1B1F),
    accent = Color(0xFF3346F0),
    container = Color(0xFFFBF8FF),
    outline = Color(0xFFC6C5D0),
)
```

### Typography

`SkrivaTypography` sets the styles for body text, each heading level, code, toolbar labels and menu items. The defaults follow the Material 3 type scale, and `SkrivaMaterial3Defaults.typography()` uses your theme's fonts. Headings also set their own spacing above and below:

```kotlin
val typography = SkrivaMaterial3Defaults.typography(
    base = SkrivaTypography(
        headings = listOf(
            SkrivaHeadingStyle(
                text = TextStyle(fontSize = 32.sp, lineHeight = 40.sp),
                spaceAbove = 16.dp,
                spaceBelow = 8.dp,
            ),
            SkrivaHeadingStyle(text = TextStyle(fontSize = 24.sp, lineHeight = 32.sp), spaceAbove = 8.dp, spaceBelow = 8.dp),
        ),
    ),
)
```

### Config

`SkrivaConfig` controls what the editor supports. Use the same config for the editor, toolbar, actions and viewer.

| Property | Sets |
|---|---|
| `fonts` | The font menu |
| `headingLevels` | The headings in the text style menu (H1 to H3 by default) |
| `textStyles` | Named paragraph styles |
| `palette` | Text and highlight colours |
| `labels` | Labels and accessibility text, for translations |
| `spacing` | Space between blocks and between list items |
| `extensions` | Custom blocks, such as images |

```kotlin
val config = SkrivaConfig(
    textStyles = listOf(
        SkrivaTextStyle(
            key = "caption",
            label = "Caption",
            style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontStyle = FontStyle.Italic),
        ),
    ),
    labels = SkrivaLabels(bold = "Fett", italic = "Kursiv"),
)
```

### Toolbar

You can add your own buttons to `SkrivaToolbar` through its `extra` slot. To build a toolbar from scratch, use `ToolbarButton`, `ToolbarMenu` and `ToolbarSeparator` inside `ProvideToolbarStyle`:

```kotlin
ProvideToolbarStyle(colors = toolbarColors, typography = typography) {
    ToolbarButton(
        icon = SkrivaIcons.Bold,
        label = "Bold",
        onClick = { state.edit { it.toggleMark(mark = Mark.Bold) } },
        active = Mark.Bold in state.value.activeMarks,
    )
}
```

### Checkboxes

Checklists use a simple built-in checkbox. Pass `checkbox` to the editor and viewer to replace it, for example with `SkrivaMaterial3Defaults.Checkbox`.

## Images

`SkrivaImages` adds image blocks and an Image option to the insert menu. A picked image shows up right away, then switches to the URL your `upload` function returns:

```kotlin
val images = SkrivaImages(
    upload = { picked -> api.uploadImage(bytes = picked.bytes(), mimeType = picked.mimeType) },
)
val config = SkrivaConfig(extensions = listOf(images))
```

Without `upload`, images keep their local URI. Failed uploads can be retried or removed.

## Custom blocks

Extensions can add block types and insert menu options. A custom block is stored as a type and a map of string attributes, and you decide how to draw it:

```kotlin
object Callouts : SkrivaExtension {
    override val blocks = listOf(
        SkrivaBlockType(type = "callout") {
            BasicText(
                text = block.attrs["text"].orEmpty(),
                modifier = Modifier.background(color = colors.surface).padding(all = 12.dp),
                style = textStyle.copy(color = colors.content),
            )
        },
    )

    override val inserts = listOf(
        SkrivaInsert(label = "Callout", icon = CalloutIcon) { state ->
            { state.edit { it.insertCustomBlock(type = "callout", attrs = mapOf("text" to "Remember to save")) } }
        },
    )
}
```

Inside a block, `editable` tells you whether it's in the editor or the viewer, and you can change the block with `update` and `remove`. To support HTML, give the block type an `HtmlBlockRule`.

## Notes

- `SkrivaEditor` and `SkrivaViewer` handle their own scrolling, so don't put them inside `verticalScroll` or another lazy list. Use `contentPadding` to add space around the content and `scrollState` to control the scroll position
- `skriva-core` doesn't depend on Compose, so you can test documents and editing commands with plain unit tests

## Demo

The `demo` folder has a sample app for both platforms. To run it on Android:

```bash
./gradlew :demo:androidApp:installDebug
```

For iOS, open `demo/iosApp/iosApp.xcodeproj` in Xcode.

## Status

Skriva is at version 0.1.0, and the API may change before 1.0.

## Licence

Apache License 2.0, see [LICENSE](LICENSE).
