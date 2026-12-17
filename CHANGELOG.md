# Changelog

All notable changes to Skriva are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.2.0] - 2026-12-17

Changes in `skriva-core`, `skriva-editor`, `skriva-html`, `skriva-image` and `skriva-tiptap`, and dependency updates in every module.

### Added

- Images can be pasted from other apps and from the keyboard, like Gboard's clipboard and GIF suggestions ([#6](https://github.com/Philio/skriva/pull/6))
- Pasted images are passed to `onImagePicked`, like picked photos ([#6](https://github.com/Philio/skriva/pull/6))
- An extension can take pasted content by listing the MIME types it handles in `SkrivaExtension.pastes`, then read it with `bytes()` or copy it to a file with `copyTo` ([#6](https://github.com/Philio/skriva/pull/6))
- Links follow `SkrivaConfig.linkSchemes`: the viewer only opens links with those schemes, the link dialog only accepts them, and HTML only keeps them, including when you copy and paste. JSON, protobuf and Tiptap keep every link ([#11](https://github.com/Philio/skriva/pull/11))
- `onPickFailed` and `onPickCancelled` on `SkrivaImages`, so apps can tell when a picked or pasted image couldn't be read, or when the picker closed without one ([#28](https://github.com/Philio/skriva/pull/28))

### Changed

- Picked and pasted images are saved to a temp file, so large ones don't have to fit in memory ([#13](https://github.com/Philio/skriva/pull/13))
- On iOS, picked and pasted JPEG, PNG, GIF and WebP files are kept as they are, so transparency and animation survive, and only other formats such as HEIC are converted to JPEG. As on Android, kept files aren't resized and keep their metadata ([#9](https://github.com/Philio/skriva/pull/9))
- `linkSchemes` defaults to `LinkSchemes.Default`, which is web, email and phone links. Add your own with `LinkSchemes.Default + "notes"`, or set it to null to allow any link. Links without a scheme, like `/docs`, are always allowed ([#11](https://github.com/Philio/skriva/pull/11))
- The viewer no longer opens other links, like `javascript:`, `intent:` or `file:`, by default. They show as plain text instead ([#11](https://github.com/Philio/skriva/pull/11))
- HTML no longer keeps FTP links by default, and `SkrivaHtml.isSafeLink` is replaced by `LinkSchemes.allows` in `skriva-core` ([#11](https://github.com/Philio/skriva/pull/11))
- On Android, dragging a selection handle grows the selection a word at a time and shrinks it by character, matching the default behaviour ([#30](https://github.com/Philio/skriva/pull/30))

### Fixed

- On Android, a photo that can't be read while it's being picked, like a cloud photo that stops downloading, is skipped instead of crashing the app ([#14](https://github.com/Philio/skriva/pull/14))
- Headings and paragraphs with a named style keep their style when you press Enter at the start or in the middle, so only Enter at the end starts a plain paragraph ([#3](https://github.com/Philio/skriva/pull/3))
- An image, divider or custom block added on an empty line takes that line's place when text follows it ([#7](https://github.com/Philio/skriva/pull/7))
- Anything pasted or inserted at the top of the document shows there and pushes the text below it down, instead of landing out of view ([#8](https://github.com/Philio/skriva/pull/8))
- Tiptap mentions and emoji are read as their text, like `@Ann` or `:wave:`, and stay in their paragraph instead of splitting it. Writing back gives plain text, so a mention's id isn't kept ([#10](https://github.com/Philio/skriva/pull/10))
- Text and highlight colours with transparency in hex, like `#ff000080` or `#f008`, now show with that transparency instead of being ignored ([#16](https://github.com/Philio/skriva/pull/16))
- Colours that aren't valid, like `#-12345` or `rgba(255, 0, 0, 0.5.)`, are ignored instead of showing a different colour ([#16](https://github.com/Philio/skriva/pull/16))
- Text and highlight colours written as CSS names, like `navy` or `rebeccapurple`, or as `rgb()` with percentages or spaces, now show in the editor and viewer, and the HTML reader keeps all of CSS's colour names instead of only the basic ones ([#24](https://github.com/Philio/skriva/pull/24))
- When the keyboard opens over the caret at the end of the document, the editor scrolls the caret into view instead of leaving it under the keyboard ([#18](https://github.com/Philio/skriva/pull/18))
- An image or other block inserted or pasted near the bottom of the screen stays in view, instead of the editor scrolling it off the top to show the line after it ([#19](https://github.com/Philio/skriva/pull/19))
- After you scroll while the keyboard is up and then close it, tapping back on the caret keeps it in view when the keyboard opens again, instead of the keyboard covering it ([#20](https://github.com/Philio/skriva/pull/20))
- On iOS, choosing Select in the edit menu shows Cut, Copy and Paste for the selected word, like other text views, instead of leaving it selected with no menu ([#21](https://github.com/Philio/skriva/pull/21))
- TalkBack and VoiceOver read each checklist checkbox as a checkbox named after its item, and say whether it's ticked. Before, it had no name, and on iOS an unticked one sounded like a plain button. This covers a custom `checkbox` too, and replaces any semantics it sets ([#22](https://github.com/Philio/skriva/pull/22))
- Colour swatches are read out as colour names, like "Dark red" or "Light blue", instead of hex codes ([#22](https://github.com/Philio/skriva/pull/22))
- On iOS, UI tests can type into the editor with XCUITest's `typeText` and `typeKey` once it has focus. The block you're typing in now counts as a text field being edited, and VoiceOver reads it that way too ([#23](https://github.com/Philio/skriva/pull/23))
- On Android, the magnifier shows the selection as it is while you drag, instead of one step behind ([#29](https://github.com/Philio/skriva/pull/29))
- After you turn bold or another style off, pressing Return keeps it off on the new line instead of turning it back on ([#31](https://github.com/Philio/skriva/pull/31))

### Dependencies

- Kotlin 2.5.0 ([#32](https://github.com/Philio/skriva/pull/32))
- Compose Multiplatform 1.13.0 ([#32](https://github.com/Philio/skriva/pull/32))
- Material3 1.13.0 ([#32](https://github.com/Philio/skriva/pull/32))
- Coil 3.7.0 ([#32](https://github.com/Philio/skriva/pull/32))
- Android compileSdk 37.1 ([#32](https://github.com/Philio/skriva/pull/32))

## [0.1.1] - 2026-12-03

Fixes in `skriva-core` and `skriva-editor`.

### Fixed

- A list item dragged to just above the first item of its list stays in that list ([#2](https://github.com/Philio/skriva/pull/2))
- A list item dragged into another list of the same kind, such as one checklist into another, joins that list and keeps its checkbox ([#2](https://github.com/Philio/skriva/pull/2))
- List items pasted into an empty paragraph keep their type, including the first one ([#2](https://github.com/Philio/skriva/pull/2))
- Opening or closing the keyboard no longer scrolls the editor back to the caret after you've scrolled away from it ([#2](https://github.com/Philio/skriva/pull/2))

## [0.1.0] - 2026-12-01

Initial release

[Unreleased]: https://github.com/Philio/skriva/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/Philio/skriva/compare/v0.1.1...v0.2.0
[0.1.1]: https://github.com/Philio/skriva/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/Philio/skriva/releases/tag/v0.1.0
