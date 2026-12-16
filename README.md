[![CI](https://github.com/Philio/skriva/actions/workflows/ci.yml/badge.svg)](https://github.com/Philio/skriva/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/dev.skriva/skriva-bom?label=Maven%20Central)](https://central.sonatype.com/artifact/dev.skriva/skriva-bom)

<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
    <img src="docs/images/logo-light.svg" alt="Skriva">
  </picture>
</h1>

<p align="center">
  <img src="docs/images/demo-android.gif" alt="Skriva on Android" width="47%">
  <img src="docs/images/demo-ios.gif" alt="Skriva on iOS" width="48.2%">
</p>

---

Skriva (Swedish for "to write") is a rich text editor for Compose and Compose Multiplatform. It currently supports Android and iOS.

Documents are built from blocks (such as paragraphs, headings, lists and images), but they behave like one piece of text, because the whole document lives in a single state rather than one per block.

It works like a text editor and a block editor in one: selection runs across the whole document, copy and paste keeps formatting to and from other apps, and you can drag and drop blocks to reorder the document quickly.

## Features

### Editor

- Bold, italic, underline, strikethrough, inline code, links, text colour, highlight and fonts
- Headings, quotes, code blocks, dividers and alignment
- Nested bulleted lists, numbered lists and checklists
- Image blocks with native photo pickers, pasting and upload support
- Reorder blocks with drag and drop
- Undo and redo, and hardware keyboard shortcuts
- Smooth with very large documents (tested with 50,000 paragraphs)

### Platform look and feel

- Selection, magnifier and edit menu that match native behaviour on each platform
- Actions and toolbar buttons that match platform guidelines in size and use the appropriate icons (Material on Android, SF Symbols on iOS)
- Labels in 80+ languages, matching platform defaults where applicable

### Customising

- The default font list uses similar built-in fonts on each platform (no bundled font files), and can be extended or replaced completely. Custom fonts work with any of the [documented methods](https://developer.android.com/develop/ui/compose/text/fonts)
- Text styles can be extended or replaced. Skriva's styles simply wrap a standard `TextStyle`, with extra spacing for headings
- The colour palette for text and highlight can be extended or replaced
- Colours, typography and spacing match your own theme with the included Material 3 adapter, or define your own
- Independent actions and toolbar composables that can be placed anywhere, extended or replaced with custom implementations
- Custom block types through an extension API

### Viewing and saving

- An optional read-only viewer, with selectable text
- Converters for JSON, HTML and protobuf, plus a Tiptap module that reads and writes JSON compatible with the popular web editor

## Performance

Skriva is built to handle very large documents. The editor only composes the blocks that are on screen, so even a document with 50,000 paragraphs opens in under 30ms, and scrolling and typing stay well within the frame budget on 120Hz phones.

These figures come from the benchmark app in `benchmark`, run on a Pixel 11 Pro XL (Android 17) and an iPhone 16 Pro Max (iOS 27.2), both at 120Hz (8.3ms per frame). Each cell shows Pixel / iPhone:

| Document | Open | Scrolling | Typing | Memory |
|---|---|---|---|---|
| 1,000 paragraphs | 13 / 23ms | 2.3 / 1.8ms | 4.4 / 3.0ms | 97 / 135MB |
| 10,000 paragraphs | 15 / 27ms | 2.3 / 1.8ms | 4.3 / 3.6ms | 99 / 141MB |
| 50,000 paragraphs | 19 / 28ms | 1.7 / 1.7ms | 4.0 / 7.2ms | 107 / 165MB |
| 10,000 mixed blocks | 18 / 25ms | 2.0 / 2.4ms | 4.6 / 3.8ms | 102 / 145MB |

Scrolling and typing show the UI thread's work per frame (99th percentile), so lower than 8.3ms means no dropped frames. Memory is the whole app after garbage collection, and most of it is graphics memory that doesn't change with the document, so the document's own cost is the difference between rows. Converting the 50,000 paragraph document to and from JSON takes 37 and 67ms on the Pixel, and 32 and 73ms on the iPhone.

To run it yourself, install the Android app with `./gradlew :benchmark:androidApp:installProfile`, or open `benchmark/iosApp/iosApp.xcodeproj` in Xcode and run a Release build.

## Install

Add the BOM and modules you want to use to your version catalog:

```toml
[versions]
skriva = "0.2.0"

[libraries]
skriva-bom = { module = "dev.skriva:skriva-bom", version.ref = "skriva" }
skriva-editor = { module = "dev.skriva:skriva-editor" }
skriva-material3 = { module = "dev.skriva:skriva-material3" }
```

For Android projects, add the modules to `dependencies`:

```kotlin
dependencies {
    implementation(platform(libs.skriva.bom))
    implementation(libs.skriva.editor)
    implementation(libs.skriva.material3)
}
```

For Compose Multiplatform projects, add the modules to `commonMain`:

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

### Module overview

| Module | Contents |
|---|---|
| `skriva-editor` | `SkrivaEditor`, `SkrivaToolbar`, `SkrivaActions` and `SkrivaEditorState`<br>Includes `skriva-core` and `skriva-html` |
| `skriva-viewer` | `SkrivaViewer`, for read-only documents |
| `skriva-material3` | Adapters for Material 3 |
| `skriva-image` | Image blocks, with a photo picker, pasting and upload support |
| `skriva-core` | The document model and editing commands |
| `skriva-html` | HTML converter |
| `skriva-json` | JSON converter |
| `skriva-protobuf` | Protobuf converter |
| `skriva-tiptap` | Tiptap JSON converter, for documents shared with the Tiptap web editor |

Skriva runs on Android min SDK 24 and iOS 17 or later.

## Quick start

A typical implementation, like the [demo app](#demo), has the editor filling the screen, the actions in the top bar and the formatting toolbar above the keyboard. All three are separate composables that share one `SkrivaEditorState`:

```kotlin
@Composable
fun NoteEditor() {
    val state = rememberSaveable(saver = SkrivaEditorState.Saver) { SkrivaEditorState(document = Document(blocks = emptyList())) }
    val editorColors = SkrivaMaterial3Defaults.editorColors()
    val toolbarColors = SkrivaMaterial3Defaults.toolbarColors()
    val typography = SkrivaMaterial3Defaults.typography()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Note") },
                actions = { SkrivaActions(state = state, colors = toolbarColors, typography = typography) },
            )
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

> [!NOTE]
> Both the editor and viewer handle scrolling internally to allow lazy loading of the content, so they should not be added to a scrollable parent.

### Loading a document

Create the state from your document once it's loaded. Keying on the note's id gives each note its own state:

```kotlin
val state = rememberSaveable(note.id, saver = SkrivaEditorState.Saver) {
    SkrivaEditorState(document = note.document)
}
```

`SkrivaEditorState.Saver` keeps the document, caret and selection but not the history. For large documents use `remember` instead with a separate cache/database to [avoid exceeding Bundle size limitations](https://developer.android.com/guide/components/activities/parcelables-and-bundles).

### Saving a document

The current document is always in `state.value.document`. Pass it to your view model, for example when the user taps Save or leaves the screen:

```kotlin
viewModel.save(document = state.value.document)
```

### Save as you type

This can be achieved using a `snapshotFlow` with a `debounce` (to prevent saving on every keystroke):

```kotlin
LaunchedEffect(state) {
    snapshotFlow { state.value.document }
        .drop(1)
        .debounce(500.milliseconds)
        .collect { document -> viewModel.save(document = document) }
}
```

### Keyboard

On Android, enable edge-to-edge in your parent activity and add `adjustResize` to its manifest entry:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
```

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

For read-only documents, use `SkrivaViewer`. Text can still be selected and copied by default (disable this behaviour with `selectable = false`).

```kotlin
SkrivaViewer(
    document = note.document,
    colors = SkrivaMaterial3Defaults.editorColors(),
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    typography = SkrivaMaterial3Defaults.typography(),
)
```

## Formats

Convert documents in your data layer, several built-in converters are included:

### JSON

Stores exactly what's in the document, so along with protobuf it's the best choice for most apps:

```kotlin
val json = SkrivaJson.write(document = document)
val fromJson = SkrivaJson.read(json = json)
```

### Protobuf

Stores the same as JSON in a smaller, binary form:

```kotlin
val bytes = SkrivaProtobuf.write(document = document)
val fromBytes = SkrivaProtobuf.read(bytes = bytes)
```

### HTML

For showing documents on the web. Pass it your `SkrivaConfig` so custom fonts, blocks and link schemes come through:

```kotlin
val html = SkrivaHtml.write(document = document, config = config)
val fromHtml = SkrivaHtml.read(html = html, config = config)
```

> [!NOTE]
> Some HTML from external sources may look different than expected. Unsupported tags keep their text but lose their formatting, while media, forms and embedded content are removed.

### Tiptap

For documents shared with a [Tiptap](https://tiptap.dev) editor on the web:

```kotlin
val tiptap = SkrivaTiptap.write(document = document)
val fromTiptap = SkrivaTiptap.read(json = tiptap)
```

### Other formats

If you need a format that's not included, you can write your own converter that maps it to and from a `Document` (plain data classes in `skriva-core`). PRs for formats used by other popular tools are welcome. Once a converter is part of Skriva, it'll be kept up to date with any future changes to the document.

## Customising

### Colours

Colours match your own theme with the included Material 3 adapter, and any of them can be overridden:

```kotlin
val editorColors = SkrivaMaterial3Defaults.editorColors(linkColor = MaterialTheme.colorScheme.tertiary)
```

Or define your own, starting from four base colours:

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

Typography matches your theme with the Material 3 adapter too, or you can set your own styles for body text, headings, code and the toolbar. Headings can also add space above and below them to give more visible separation between sections:

```kotlin
val typography = SkrivaMaterial3Defaults.typography(
    base = SkrivaTypography(
        body = TextStyle(fontSize = 18.sp, lineHeight = 28.sp),
        headings = listOf(
            SkrivaHeadingStyle(
                text = TextStyle(fontSize = 32.sp, lineHeight = 40.sp),
                spaceAbove = 16.dp,
                spaceBelow = 8.dp,
            ),
            SkrivaHeadingStyle(
                text = TextStyle(fontSize = 24.sp, lineHeight = 32.sp),
                spaceAbove = 8.dp,
                spaceBelow = 8.dp,
            ),
        ),
    ),
)
```

### Config

Create a `SkrivaConfig` to define all your customisations. The editor, toolbar, actions and viewer should all get the same one, so for most apps we recommend creating it once and providing it with dependency injection.

| Property | Sets |
|---|---|
| `fonts` | The font menu |
| `headingLevels` | The headings in the text style menu (H1 to H3 by default) |
| `textStyles` | Named paragraph styles |
| `palette` | Text and highlight colours |
| `labels` | Your own wording for any label; the rest follow the device language |
| `spacing` | Space between blocks and between list items |
| `extensions` | Custom blocks, such as images |
| `linkSchemes` | Which links the viewer opens, the link dialog accepts and HTML keeps. Web, email and phone links by default; add your own with `LinkSchemes.Default + "notes"`, or set it to `null` to allow any link |

```kotlin
val config = SkrivaConfig(
    textStyles = listOf(
        SkrivaTextStyle(
            key = "caption",
            label = "Caption",
            style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontStyle = FontStyle.Italic),
        ),
    ),
    labels = SkrivaLabels(moveBlocks = "Reorder"),
)
```

### Fonts from Compose resources

In Compose Multiplatform, `Font(Res.font.…)` is a composable function, so a config that uses resource fonts can't be built in a DI module. Create it once at the top of your UI with `remember` instead, and pass it down. Android's `R.font` fonts don't have this limitation:

```kotlin
@Composable
fun App() {
    val literata = FontFamily(Font(resource = Res.font.literata))
    val config = remember(literata) {
        SkrivaConfig(fonts = SkrivaFonts.Defaults + SkrivaFont(key = "literata", label = "Literata", family = literata))
    }
    NoteEditor(config = config)
}
```

### Extending the toolbar

Add your own buttons to `SkrivaToolbar` through its `extra` slot:

```kotlin
SkrivaToolbar(
    state = state,
    colors = toolbarColors,
    config = config,
    typography = typography,
    extra = {
        ToolbarButton(icon = ShareIcon, label = "Share", onClick = { viewModel.share(document = state.value.document) })
    },
)
```

### Custom toolbars

Build your own toolbar from the same composables Skriva uses: `ToolbarButton`, `ToolbarMenu` and `ToolbarSeparator`, inside `ProvideToolbarStyle`. To label your buttons the same way as Skriva's, in the user's language, use `config.labels.resolve()` (or `images.labels.resolve()` for image buttons):

```kotlin
val labels = config.labels.resolve()
ProvideToolbarStyle(colors = toolbarColors, typography = typography) {
    ToolbarButton(
        icon = SkrivaIcons.Bold,
        label = labels.bold,
        onClick = { state.edit { it.toggleMark(mark = Mark.Bold) } },
        active = Mark.Bold in state.value.activeMarks,
    )
}
```

### SF Symbols

Toolbar buttons take an `ImageVector`, which is drawn as is on Android. On iOS, if the vector has an SF Symbol attached, the button draws that symbol instead, so the toolbar looks native. All of Skriva's own icons have one.

To attach one to your own icons, give the symbol's name, as shown in Apple's [SF Symbols](https://developer.apple.com/sf-symbols/) app. Do it when you create the icon with `SkrivaIcons.symbol`, or add it to any existing `ImageVector` with `withSfSymbol`. If the symbol isn't available on the device, the vector is drawn instead:

```kotlin
val PreviewIcon = SkrivaIcons.symbol(name = "Preview", pathData = previewPath, sfSymbol = "eye")
val ShareIcon = Icons.Filled.Share.withSfSymbol(name = "square.and.arrow.up")
```

### Checkboxes

Checklists use a plain checkbox by default. To use Material 3's instead, pass `SkrivaMaterial3Defaults.Checkbox` as `checkbox` to the editor and viewer, as in the quick start. Whichever you use, the editor tells screen readers that it's a checkbox, whether it's ticked and which item it belongs to, so a checkbox of your own doesn't need its own semantics.

## Images

Images come from the optional `skriva-image` module. Add `SkrivaImages` to your config's extensions and the insert menu gets an Image option that opens the system photo picker. A picked image shows straight away and is passed to `onImagePicked`, so your view model can upload it. Pass the view model's upload state back as `uploads`, and the image shows its progress, then switches to the uploaded URL:

```kotlin
val uploads by viewModel.imageUploads.collectAsState()
val config = remember(baseConfig, uploads) {
    baseConfig.copy(
        extensions = baseConfig.extensions + SkrivaImages(
            onImagePicked = viewModel::uploadImage,
            uploads = uploads,
            onRetry = viewModel::retryUpload,
        ),
    )
}
```

`uploads` maps each picked image's local URI to `ImageUpload.Uploading`, `Failed` or `Uploaded(url)`. With `onRetry`, failed uploads offer a Retry button. Without `onImagePicked`, images keep their local URI, so they only show on the device that added them.

Pasted images work the same way. An image copied in another app, or sent by the keyboard (like Gboard's clipboard and GIF suggestions), is added at the caret and passed to `onImagePicked`.

If a picked or pasted image can't be read, `onPickFailed` is called, so the user can be informed. `onPickCancelled` is called when the picker is closed without selecting an image.

## Custom blocks

An extension can add block types and insert menu items. A custom block is a type and a map of string attributes, and how it looks is up to you:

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
        SkrivaInsert(label = { "Callout" }, icon = CalloutIcon) { state ->
            { state.edit { it.insertCustomBlock(type = "callout", attrs = mapOf("text" to "Remember to save")) } }
        },
    )
}
```

The block's content runs in a `SkrivaBlockScope`, which gives you the block, its colours and its text style. `editable` is `false` in the viewer, so you can hide controls there, and `update` and `remove` change the block in the editor. To read and write the block as HTML, give its type an `HtmlBlockRule`, which maps its attributes to an HTML element and back.

An extension can take pasted content too. List the MIME types it handles in `pastes`, and the editor hands it anything matching from the clipboard or the keyboard, as `skriva-image` does for images. Small content can be read with `bytes()`, and `copyTo` copies it straight to a file, so large items like photos don't have to fit in memory.

An extension can also override `Effects` to work with the editor's state, as `skriva-image` does to swap in uploaded URLs.

## Demo

There's a sample app for both platforms in `demo`. On Android:

```bash
./gradlew :demo:androidApp:installDebug
```

On iOS, open `demo/iosApp/iosApp.xcodeproj` in Xcode.

## Licence

Apache License 2.0, see [LICENSE](LICENSE).
