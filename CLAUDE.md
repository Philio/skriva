# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Skriva is a Kotlin Multiplatform rich text editor for Compose, targeting Android (minSdk 24) and iOS 17+. It is unpublished (0.1.0), so public API can change freely.

## Commands

Tests depend on the module type:

- **Compose modules** (`skriva-editor`, `skriva-viewer`, `skriva-image`, `skriva-material3`): `commonTest` runs as Android device tests, so they need a running emulator or device.
  - `./gradlew :skriva-editor:connectedAndroidDeviceTest`
  - A single class: add `-Pandroid.testInstrumentationRunnerArguments.class=dev.skriva.editor.UndoRedoTest`. Use one class per call: a comma-separated list only runs the first class.
- **Pure Kotlin modules** (`skriva-core`, `skriva-html`, `skriva-json`, `skriva-tiptap`, `skriva-protobuf`): `./gradlew :skriva-core:testAndroidHostTest`.
- **iOS** (macOS only): `./gradlew :skriva-editor:iosSimulatorArm64Test --device <UDID> --tests 'dev.skriva.editor.UndoRedoTest'`.
  - Always pass `--device`. Without it, the plugin picks the first device on the oldest installed runtime.
  - iOS 17 is the minimum, so run iOS-specific changes on an iOS 17 simulator as well as the latest.

The rest:

- **Lint:** `./gradlew lint`.
- **Demo:**
  - Android: `./gradlew :demo:androidApp:installDebug`.
  - iOS: the `iosApp` scheme in `demo/iosApp/iosApp.xcodeproj`. The shared UI is in `demo/shared`.

Platform-only tests live in `androidDeviceTest` and `iosTest`. iOS tests run as a bare process, with no `UIApplication`, window or `LocalUIViewController`. So UIKit-dependent features need a seam that tests can fake, like `LoupeHost` in `Magnifier.ios.kt`. On iOS, `assertIsNotDisplayed` throws for a node that doesn't exist; use `assertDoesNotExist`.

## Architecture

**`skriva-core`** has no Compose dependency.
- A `Document` is a list of blocks: `Paragraph`, `Heading`, `CodeBlock`, `HorizontalRule`, `Blockquote`, the lists, `TaskList` and `CustomBlock`. Text is `InlineContent`: plain text plus `MarkRange`s.
- `EditorValue` is the document plus the selection.
- Editing commands are pure `EditorValue -> EditorValue` functions, applied with `state.edit { it.toggleMark(...) }`.

**`skriva-editor`**
- `SkrivaEditorState` is the one state for the whole document. Each block does *not* keep its own state. It holds the value, the undo history (word-sized steps), reorder mode and layout bookkeeping.
- `SkrivaEditor` and `SkrivaBlocks`, which the viewer uses, both render through `EditorSurface`. That's a self-scrolling `LazyColumn`, so it must never sit inside another scrolling parent.
- Selection, handles, the magnifier and caret reveal work across the whole list.
- Keyboard input: Android uses an `InputConnection`; iOS goes through Compose's `PlatformTextInputMethodRequest` (`EditorInput.ios.kt`).

**Toolbar and actions** (`SkrivaToolbar`, `SkrivaActions`) are separate composables that only talk to `SkrivaEditorState`. Keep them decoupled: no toolbar parameters on the editor, and no editor internals in the toolbar. Custom toolbars are built from the same public `ToolbarButton`, `ToolbarMenu` and `ToolbarSeparator`.

**Extensions** (`SkrivaExtension`)
- An extension provides `blocks` (a `SkrivaBlockType` drawing a `CustomBlock`), `inserts` (insert menu items) and an optional `@Composable Effects(state)` that the editor runs.
- The editor must never know about a specific extension. Anything an extension needs from the app goes through that extension's own constructor, as events up and state down.
- `skriva-image` is built entirely on this API. Picking an image calls `onImagePicked`; the app passes its `uploads` state back; `Effects` swaps in uploaded URLs with `state.rewriteBlocks`. The UI never awaits a view model.

**`SkrivaConfig`** (fonts, heading levels, text styles, palette, labels, spacing, extensions) must be the same instance for the editor, toolbar, actions and viewer.

**Labels**
- `SkrivaLabels` fields are optional overrides. `resolve()` picks the app's override first, then the platform's own words, then Skriva's `composeResources` strings (over 90 `values*` folders, including plain `values-zh` and `values-yue`).
- Platform words on iOS: UIKit's `Localizable.strings`, read at runtime from UIKitCore's bundle (`Labels.ios.kt`). Never copy Apple's strings into the repo.
- Platform words on Android: undo, redo and cancel are copied from AOSP under Apache 2.0, with attribution in `NOTICE`.
- On iOS, labels follow the device language, not the app's.

**Native look**
- On iOS, icons carry an SF Symbol name (`SkrivaIcons.symbol(sfSymbol = …)`, `withSfSymbol`), and `ToolbarIcon` draws the symbol through UIKit. Other platforms draw the vector.
- iOS uses UIKit's own `UITextLoupeSession` for the magnifier. Android uses `Modifier.magnifier`.
- Toolbar buttons are 40dp on Android (Material 3's small icon button) and 44pt on iOS.

**Converters**
- JSON is the native format, and protobuf holds the same data more compactly. Both throw `SerializationException` on bad input.
- HTML is read leniently with Ksoup. Custom blocks need an `HtmlBlockRule`. The `SkrivaHtml` overloads that take a `SkrivaConfig` live in `skriva-editor`.
- Tiptap converts to and from the Tiptap web editor's JSON.

**`skriva-material3`** only adapts colours, typography and a checkbox from `MaterialTheme`.

## Conventions

- TDD: write the test first, and see it fail for the right reason before changing code.
- Test names follow `GIVEN_x_WHEN_y_THEN_z`; `skriva-core` uses backtick names. Use `androidx.compose.ui.test.v2.runComposeUiTest`.
- No explanatory comments or KDoc.
- Never mix positional and named arguments in one call. Demo and README code names every argument.
- Follow Compose and Material conventions. Justify sizes and behaviour by platform guidelines, and don't invent dp values.
- Agree new third-party dependencies before adding them.
- While working, run only the relevant test classes. Run the full Android and iOS suites before committing.
- Run the code-review skill on every change, and fix or discuss what it finds before committing.
- Check visual changes on the emulator or simulator before running tests.
- README and demo copy should read as if a person wrote it. Feature-list bullets don't end with a full stop.
