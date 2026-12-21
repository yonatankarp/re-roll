# Spec: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
The Kotlin UI has three things the TypeScript game had that no UI slice builds (parity audit rows F-m6, F-m11 and F-m12; U12a's parity table): rulings shown beside the book section they rule on, a title page shown as a chapter opens, and keyboard shortcuts named beside their controls. Without them, a reader can't see the Sage Advice answers and errata on what they're reading, a new chapter starts with no sense of occasion, and keyboard players have to guess the keys. This ticket builds all three in the Kotlin UI, on desktop and phone. U11's scope stays as it is.

## Requirements

**Rulings beside a section**

R1. When the book reader shows a section that one or more rulings apply to, a closed "Rulings (n)" drawer appears with the section's text. n is the number of rulings on that section, counted across every installed book that rules on it.

R2. Opened, the drawer lists each ruling by its heading. Each ruling opens in place, like its own drawer, and shows only that ruling's part of its source book (from its heading to the next heading at the same level or higher). It uses the same book-text rendering as the rest of the reader.

R3. A ruling's text loads the first time it is opened, not when the section loads. Opening it again doesn't load it again.

R4. A section that no ruling applies to has no Rulings drawer at all, not an empty one.

R5. If a ruling's source book or section can't be read (not installed, missing, damaged), the ruling still appears in the list, but opened it shows "This ruling's book can't be read." The rest of the reader and the other rulings keep working.

R6. Rulings come only from installed content. The UI never makes up or rewrites ruling text, and it shows the book's ruling headings and text as the book has them.

R7. The drawer and its rulings open and close by click, tap and keyboard. On a phone they fit the narrow width without scrolling sideways.

**Chapter title pages**

R8. When play reaches a scene that opens a chapter with its own title-page picture, a title page covers the play page. It shows the chapter's picture, the adventure's title as a small line above, and the scene's title.

R9. A chapter's title page shows only after character creation is done, never during it.

R10. Each chapter's title page shows at most once in a run (one playthrough of an adventure). Once shown, it never shows again in that run, whatever the player does: undoing, reloading, closing and reopening the app, or loading any save of that run, including one made before the chapter opened. Like the real-life table, the game doesn't take it back. Starting the adventure over begins a new run, where each chapter's title page can show again.

R11. If a fight begins in the same scene that opens a chapter, the chapter's title page shows first and the foe plate after it closes. The chapter's page is never skipped or lost.

R12. The title page closes on a click or tap anywhere on it, on Esc, or when the player answers the current choice. It never takes keyboard focus, so keys stay with the choices and the board. It has a visible "Continue" control that names Esc beside it on desktop (see R15–R18).

R13. Screen readers announce the title page as it appears. If focus was inside it when it closes, focus goes back to where it was before.

R14. Showing a title page is presentation only. It doesn't change gameplay, nothing about it appears in the log or journal, and it never affects what a run's choices or outcomes are. A scene with no chapter picture shows no title page. On a phone, in portrait or landscape, the picture fits on screen whole, and the text and Continue control stay readable and inside the screen.

**Shortcuts named beside their controls**

R15. On desktop, every control in the Kotlin UI that has a keyboard shortcut names it, including at least Character (I), Journal (J), Save game (S), Load game (L), Undo last choice (Z) and a plate's Continue (Esc). Menu items and labelled buttons show the key next to their label. A compact control with no room for it (such as a top-bar badge) names it in its tooltip on hover and on keyboard focus.

R16. Key names use the platform's modifier: ⌘ on macOS, Ctrl+ on Windows and Linux (for example ⌘S or Ctrl+S). Keys with no modifier are shown as is, such as Esc.

R17. The key named is always the key that works. A control whose shortcut doesn't work at the moment, or doesn't exist, names no key. A hidden control, such as Undo where the difficulty doesn't allow it, hides its key name with it.

R18. On desktop, screen readers announce each control's shortcut once, as part of the control, and don't read the visible key name a second time.

R19. On non-desktop platforms (phones and tablets), no control names a key, either on screen or to a screen reader, even if a keyboard is attached. Whether the shortcuts themselves work there doesn't change.

**All three**

R20. Each of the three is built in the Kotlin UI's existing Player's Handbook look, desktop first, and it works with touch and narrow screens on phones.

## Acceptance criteria

AC1. Given an installed book whose section "Hush" has one ruling from another installed book, under the heading "Is Hush loud?": when the reader opens "Hush", a closed "Rulings (1)" drawer shows. Opening it lists "Is Hush loud?", and opening that shows only that ruling's text, not the next ruling's.

AC2. Given two installed books that each rule once on the same section, then the drawer reads "Rulings (2)" and lists both.

AC3. Given a section no ruling applies to, then the reader shows no Rulings drawer.

AC4. Given a ruling whose source book is missing or unreadable, when the player opens that ruling, then it shows "This ruling's book can't be read." and the section's text and other rulings still show.

AC5. Given a section with rulings, then the section opens without reading any ruling's source. A ruling's source is read only when that ruling is first opened, and once only.

AC6. Given an adventure whose chapter has a title-page picture, when play first reaches the scene that opens it after character creation, then the title page shows the picture, the adventure title above, and the scene title.

AC7. Given a chapter title page was shown in a run, when the player undoes, reloads, relaunches the app, or loads a save of the same run made before that chapter, and plays into that chapter again, then the title page doesn't show again.

AC8. Given the player restarts the adventure (a new run), when they reach that chapter, then its title page shows again.

AC9. Given the scene that opens a chapter also starts a fight with a foe not met before, then the chapter's title page shows first, and once it closes the foe plate shows.

AC10. Given a title page is showing, then a click or tap on it, Esc, or answering the current choice each close it. While it shows, the arrow keys and choice keys still act on the choices and the board.

AC11. Given a scene that opens a chapter but has no chapter picture, then no title page shows. Given the creation screen, then no title page shows.

AC12. Given desktop on macOS, then the game menu shows "Save game ⌘S", "Load game ⌘L" and "Undo last choice ⌘Z", the Character and Journal controls name ⌘I and ⌘J (beside them, or in their tooltip on hover and focus), and a plate's Continue shows "Esc". On Windows or Linux, the same controls show Ctrl+S, Ctrl+L, Ctrl+Z, Ctrl+I and Ctrl+J.

AC13. Given every control in the Kotlin UI that has a working keyboard shortcut, then on desktop each one names its key, and pressing the named key does what the control does. No control names a key that does nothing.

AC14. Given a difficulty that doesn't allow undo, then neither "Undo last choice" nor ⌘Z/Ctrl+Z shows.

AC15. Given desktop with a screen reader, then each control with a shortcut is announced with its shortcut once, not twice.

AC16. Given a phone or tablet, with or without a keyboard attached, then no control shows a key name, and a screen reader announces none.

AC17. Each of the three (a section with its Rulings drawer open on a ruling, a chapter title page, and controls with their shortcuts named) is built and pictured on desktop and on a phone, as other Kotlin UI slices are, and the pictures are sent to the owner.

## Non-goals
- Adding rulings to U11's scope, or changing U11 in any other way.
- Writing, importing or changing ruling content, chapter pictures or any other book content. This ticket only shows what installed content already holds.
- New keyboard shortcuts, or changes to existing ones. Only how the existing ones are named changes.
- Any change to the TypeScript game.
- Rulings anywhere but the book reader, such as during play or in the glossary.

## Open questions
None
