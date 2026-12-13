# Changelog

## 0.2.0

Changes in `skriva-core`, `skriva-editor`, `skriva-html`, `skriva-image` and `skriva-tiptap`.

- Images can be pasted from other apps and from the keyboard, like Gboard's clipboard and GIF suggestions
- Pasted images are passed to `onImagePicked`, like picked photos
- Picked and pasted images are saved to a temp file, so large ones don't have to fit in memory
- On Android, a photo that can't be read while it's being picked, like a cloud photo that stops downloading, is skipped instead of crashing the app
- On iOS, picked and pasted JPEG, PNG, GIF and WebP files are kept as they are, so transparency and animation survive, and only other formats such as HEIC are converted to JPEG. As on Android, kept files aren't resized and keep their metadata
- An extension can take pasted content by listing the MIME types it handles in `SkrivaExtension.pastes`, then read it with `bytes()` or copy it to a file with `copyTo`
- Headings and paragraphs with a named style keep their style when you press Enter at the start or in the middle, so only Enter at the end starts a plain paragraph
- An image, divider or custom block added on an empty line takes that line's place when text follows it
- Anything pasted or inserted at the top of the document shows there and pushes the text below it down, instead of landing out of view
- Links follow `SkrivaConfig.linkSchemes`: the viewer only opens links with those schemes, the link dialog only accepts them, and HTML only keeps them, including when you copy and paste. JSON, protobuf and Tiptap keep every link
- `linkSchemes` defaults to `LinkSchemes.Default`, which is web, email and phone links. Add your own with `LinkSchemes.Default + "notes"`, or set it to null to allow any link. Links without a scheme, like `/docs`, are always allowed
- The viewer no longer opens other links, like `javascript:`, `intent:` or `file:`, by default. They show as plain text instead
- HTML no longer keeps FTP links by default, and `SkrivaHtml.isSafeLink` is replaced by `LinkSchemes.allows` in `skriva-core`
- Tiptap mentions and emoji are read as their text, like `@Ann` or `:wave:`, and stay in their paragraph instead of splitting it. Writing back gives plain text, so a mention's id isn't kept
- Text and highlight colours with transparency in hex, like `#ff000080` or `#f008`, now show with that transparency instead of being ignored
- Colours that aren't valid, like `#-12345` or `rgba(255, 0, 0, 0.5.)`, are ignored instead of showing a different colour
- Text and highlight colours written as CSS names, like `navy` or `rebeccapurple`, or as `rgb()` with percentages or spaces, now show in the editor and viewer, and the HTML reader keeps all of CSS's colour names instead of only the basic ones
- When the keyboard opens over the caret at the end of the document, the editor scrolls the caret into view instead of leaving it under the keyboard
- An image or other block inserted or pasted near the bottom of the screen stays in view, instead of the editor scrolling it off the top to show the line after it
- After you scroll while the keyboard is up and then close it, tapping back on the caret keeps it in view when the keyboard opens again, instead of the keyboard covering it
- On iOS, choosing Select in the edit menu shows Cut, Copy and Paste for the selected word, like other text views, instead of leaving it selected with no menu
- TalkBack and VoiceOver read each checklist checkbox as a checkbox named after its item, and say whether it's ticked. Before, it had no name, and on iOS an unticked one sounded like a plain button. This covers a custom `checkbox` too, and replaces any semantics it sets
- Colour swatches are read out as colour names, like "Dark red" or "Light blue", instead of hex codes
- On iOS, UI tests can type into the editor with XCUITest's `typeText` and `typeKey` once it has focus. The block you're typing in now counts as a text field being edited, and VoiceOver reads it that way too

## 0.1.1

Fixes in `skriva-core` and `skriva-editor`.

- A list item dragged to just above the first item of its list stays in that list
- A list item dragged into another list of the same kind, such as one checklist into another, joins that list and keeps its checkbox
- List items pasted into an empty paragraph keep their type, including the first one
- Opening or closing the keyboard no longer scrolls the editor back to the caret after you've scrolled away from it

## 0.1.0

Initial release
