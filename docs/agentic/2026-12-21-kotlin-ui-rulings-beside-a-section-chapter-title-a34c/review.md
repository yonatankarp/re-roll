# Review: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| Rounds | 2 |

## Round 1: 32 blocking, sent back to the build

2026-12-21 14:54:33 UTC · strong (high), opus

The change covers two of the three pieces. Shortcut names are built (KeyNames, FrameShortcut, BookButton/BarButton `command`). The Rulings drawer and its service are built, but not placed in a reader, as the plan says. The chapter title page (R8–R14) is missing completely: there's no ChapterOpening, SeenChapters, MarkChapterSeen or ChapterPlate, and ui-slices.md still marks that row "missing". Most of the tests the plan names are missing or much smaller than planned, and there are no picture tests.

### Acceptance criteria

- ≠ **AC1**: RulingsService.on/read and RulingsDrawer exist, and headingPart is tested, but no test checks one ruling listed under "Rulings (1)" from another book, with only its own part shown
- ≠ **AC2**: on() merges the maps of every book, but no test checks two books giving "Rulings (2)"
- ✓ **AC3**: RulingsDrawerTest `a section without rulings has no drawer`
- ≠ **AC4**: UNREADABLE message is in RulingsDrawer.kt:65, but nothing tests it, and a source that throws isn't handled
- ≠ **AC5**: RulingsDrawerTest checks read-once in the UI. The service-level test (section() never called by on()) is missing
- ✗ **AC6**: No ChapterPlate or ChapterOpening anywhere
- ✗ **AC7**: No SeenChapters or MarkChapterSeen
- ✗ **AC8**: No per-run seen-chapter state
- ✗ **AC9**: Play.kt doesn't hold FirstSight back for a chapter plate. No PlayChapterThenFoeTest
- ✗ **AC10**: No chapter plate
- ✗ **AC11**: No chapter plate or creation gating
- ≠ **AC12**: KeyNames and FrameShortcut are wired into MenuItems, TopBar, BottomBar and Vitals. ShortcutLabelsTest checks only one Save button's ⌘S/Ctrl+S, not the menu items, the Journal/Character tooltips or the plate's Esc
- ✗ **AC13**: No ShortcutNamesTest tying FrameShortcut to the key handlers
- ≠ **AC14**: MenuItems shows Undo with enabled=undoable, and ShortcutLabelsTest checks that a disabled control names no key. Nothing tests that Undo and ⌘Z are absent when the difficulty doesn't allow undo
- ≠ **AC15**: contentDescription is ["Save","⌘S"], but no test checks the key is announced once or that the visible hint is cleared
- ≠ **AC16**: Null KeyNames is tested for one button. The FirstSight and Letter Esc constants bypass LocalKeyNames
- ✗ **AC17**: No *PicturesTest or baselines for the rulings drawer, the chapter plate or the shortcuts

### Planned tests

- ✗ **frame/KeyNamesTest**: Not found
- ✗ **frame/ShortcutNamesTest**: Not found
- ≠ **frame/ShortcutLabelsTest**: Two tests on one BookButton. No menu, tooltip, canUndo, announced-once or no-key-text checks
- ✗ **board/ChapterPlateTest**: Not found
- ✗ **table/PlayChapterThenFoeTest**: Not found
- ✗ **ChapterOpeningTest**: Not found
- ✗ **SeenChaptersFileTest**: Not found
- ≠ **RulingsServiceTest**: Only tests headingPart. No on/read tests for AC1–AC5
- ≠ **headingPart cases**: Tests same-level stop and heading-not-found. No case for a deeper heading continuing
- ≠ **library/RulingsDrawerTest**: Tests no drawer and read-once. No "Rulings (2)" or Unreadable test
- ✗ **RulingsDrawerPicturesTest**: Not found
- ✗ **ChapterPlatePicturesTest**: Not found
- ✗ **ShortcutNamesPicturesTest**: Not found

### Blocking

- **Chapter title page (R8–R14) is not built** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/board`): There is no ChapterOpening on the play view, no chapterPicture on the content port, no SeenChapters port or preferences adapter, no MarkChapterSeen use case, no ChapterPlate.kt, and nothing in Play.kt holds FirstSight back behind a chapter plate. A grep finds none of these names, and docs/ui-slices.md (lines 4250 and 4347) still lists the chapter title page as "missing". Plan steps 5–8 need to be built.
- **Most plan-named tests are missing**: These tests don't exist: KeyNamesTest, ShortcutNamesTest, ChapterPlateTest, PlayChapterThenFoeTest, ChapterOpeningTest, SeenChaptersFileTest, RulingsDrawerPicturesTest, ChapterPlatePicturesTest and ShortcutNamesPicturesTest. Others are much smaller than planned. RulingsServiceTest only tests headingPart and never tests the service's on/read (AC1–AC5). It also has no case for a deeper heading continuing the part. RulingsDrawerTest has only the no-drawer test and the read-once test: there is no "Rulings (2)" test and no Unreadable-message test. ShortcutLabelsTest checks only one BookButton's contentDescription. It doesn't check the menu items, the Journal/Character tooltips, hiding Undo when canUndo is false, ⌘S being announced once, or whether any "Esc" text shows when LocalKeyNames is null.
- **Plate Continue Esc hint not shown to be gated by platform** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/board/FirstSight.kt`): FirstSight and Letter keep their own `ESC = "Esc"` constants, and neither goes through KeyNames/LocalKeyNames. R19 and AC16 say a phone names no key, Esc included, and no test checks this. The plate's Continue should name Esc through LocalKeyNames (via KeyHint or BookButton's command), and a test should prove that nothing is named when LocalKeyNames is null.
- **AC1 is changed**: RulingsService.on/read and RulingsDrawer exist, and headingPart is tested, but no test checks one ruling listed under "Rulings (1)" from another book, with only its own part shown
- **AC2 is changed**: on() merges the maps of every book, but no test checks two books giving "Rulings (2)"
- **AC4 is changed**: UNREADABLE message is in RulingsDrawer.kt:65, but nothing tests it, and a source that throws isn't handled
- **AC5 is changed**: RulingsDrawerTest checks read-once in the UI. The service-level test (section() never called by on()) is missing
- **AC6 is missing**: No ChapterPlate or ChapterOpening anywhere
- **AC7 is missing**: No SeenChapters or MarkChapterSeen
- **AC8 is missing**: No per-run seen-chapter state
- **AC9 is missing**: Play.kt doesn't hold FirstSight back for a chapter plate. No PlayChapterThenFoeTest
- **AC10 is missing**: No chapter plate
- **AC11 is missing**: No chapter plate or creation gating
- **AC12 is changed**: KeyNames and FrameShortcut are wired into MenuItems, TopBar, BottomBar and Vitals. ShortcutLabelsTest checks only one Save button's ⌘S/Ctrl+S, not the menu items, the Journal/Character tooltips or the plate's Esc
- **AC13 is missing**: No ShortcutNamesTest tying FrameShortcut to the key handlers
- **AC14 is changed**: MenuItems shows Undo with enabled=undoable, and ShortcutLabelsTest checks that a disabled control names no key. Nothing tests that Undo and ⌘Z are absent when the difficulty doesn't allow undo
- **AC15 is changed**: contentDescription is ["Save","⌘S"], but no test checks the key is announced once or that the visible hint is cleared
- **AC16 is changed**: Null KeyNames is tested for one button. The FirstSight and Letter Esc constants bypass LocalKeyNames
- **AC17 is missing**: No *PicturesTest or baselines for the rulings drawer, the chapter plate or the shortcuts
- **frame/KeyNamesTest is missing**: Not found
- **frame/ShortcutNamesTest is missing**: Not found
- **frame/ShortcutLabelsTest is changed**: Two tests on one BookButton. No menu, tooltip, canUndo, announced-once or no-key-text checks
- **board/ChapterPlateTest is missing**: Not found
- **table/PlayChapterThenFoeTest is missing**: Not found
- **ChapterOpeningTest is missing**: Not found
- **SeenChaptersFileTest is missing**: Not found
- **RulingsServiceTest is changed**: Only tests headingPart. No on/read tests for AC1–AC5
- **headingPart cases is changed**: Tests same-level stop and heading-not-found. No case for a deeper heading continuing
- **library/RulingsDrawerTest is changed**: Tests no drawer and read-once. No "Rulings (2)" or Unreadable test
- **RulingsDrawerPicturesTest is missing**: Not found
- **ChapterPlatePicturesTest is missing**: Not found
- **ShortcutNamesPicturesTest is missing**: Not found

### Suggestions

- **read() doesn't turn read failures into Unreadable** (`kotlin/reroll-application/usecase/src/commonMain/kotlin/com/yonatankarp/reroll/application/usecase/RulingsService.kt`): read() returns Unreadable only when source.section returns null. If the source throws while reading a damaged file, the exception reaches the UI, but R5 says a damaged book shows the Unreadable message. Either confirm that FolderRulingsSource never throws, or document and test that it doesn't.

## Round 1: 16 blocking, sent back to the build

2026-12-21 15:44:02 UTC · strong (high), opus

Most of the three features are built: the Rulings port and service with a folder adapter and drawer, a chapter title page tracked once per run through SeenChapters, and shortcut names through KeyNames, BookButton, BarButton and KeyTip. Several plan-named tests check less than the plan asks for: ChapterPlateTest has no Esc, answered-choice or key pass-through cases, and ShortcutLabelsTest and the core chapter test cover much less. AC12 is also only partly met: Save is not in the game menu with ⌘S, and the badge is named "Party", not "Character". The drawer strips Markdown characters with its own renderer, which changes the book's text.

### Acceptance criteria

- ✓ **AC1**: RulingsService.on/read with headingPart (stops at the same or a higher heading level); RulingsServiceTest/RulingsOnAndReadTest; RulingsDrawer starts closed with "Rulings (n)"
- ✓ **AC2**: RulingsService.on flatMaps every book's map; RulingsListTest "Rulings (2)"
- ✓ **AC3**: RulingsDrawer returns early on empty refs; RulingsDrawerTest `a section without rulings has no drawer`
- ✓ **AC4**: Unreadable when section() is null or the heading is missing; drawer shows UNREADABLE; RulingsDrawerTest, FolderRulingsSourceTest
- ✓ **AC5**: on() reads only rulingMaps; drawer's LaunchedEffect reads only when text==null and keeps the result; RulingsDrawerTest checks read was called once per ref
- ✓ **AC6**: Covers.chapters → presentationOf → BoundSession.chapter → PlayHolder builds ChapterOpening (adventure title, scene title); ChapterPlate draws them; PlayChapterHolderTest
- ≠ **AC7**: ChapterOpeningService keys seen chapters by adventure:seed in SeenChaptersFile, so the behaviour looks right, but undo, loading an earlier save and relaunch through the service are not tested; only the file reopen (SeenChaptersFileTest) and a re-started holder are
- ≠ **AC8**: Relies on a restart dealing a new seed; tested only by swapping seeds on a fake session, not through RestartRun
- ✓ **AC9**: Play.kt shows FirstSight only when chapter==null; PlayHolder keeps `waiting` sighted foes; PlayChapterThenFoeTest
- ≠ **AC10**: Play handles Esc, PlayHolder clears the plate on a new session, and ChapterPlate closes on tap. Only tap/click is tested; Esc, answering a choice and keys passing through are not
- ≠ **AC11**: PlayHolder guards `page.making == null`, and no chapter picture means no ChapterArt; neither the creation case nor the no-picture case is tested
- ≠ **AC12**: Load ⌘L and Undo ⌘Z are in MenuItems; Save is only a bar tooltip (no "Save game ⌘S" in the menu); the badge reads "Party (⌘I)", not Character; Continue shows Esc
- ✓ **AC13**: FrameShortcut lists S, L, Z, J, I, +, -; ShortcutNamesTest checks that the handled Ctrl keys equal FrameShortcut's letters
- ≠ **AC14**: MenuItems hides Undo when undoForbidden (PlayBar sets it from Session.unforgiving), but no test covers the forbidden-difficulty case; ShortcutControlsTest only checks that undoable=false names no ⌘Z
- ✓ **AC15**: BookButton/BarButton/Tab set ContentDescription to [label, key]; KeyTip is clearAndSetSemantics; ShortcutControlsTest checks the description and that the cap text isn't a separate node
- ≠ **AC16**: Android's platformKeyNames is null, so nothing is named there; the test only checks one Save button with null KeyNames, not a whole-screen sweep for key names
- ✓ **AC17**: RulingsDrawerPicturesTest, ChapterPlatePicturesTest (desktop, phone, sideways), ShortcutNamesPicturesTest (desktop menu, phone menu, tooltip); I could not check from the diff whether baselines were committed or sent to the owner

### Planned tests

- ≠ **frame/KeyNamesTest**: Checks ⌘S, Ctrl+S and null; the "Esc stays Esc" case is missing
- ✓ **frame/ShortcutNamesTest**: Ctrl+A–Z plus +/- taken by barKeys/TextSize compared with FrameShortcut letters
- ≠ **frame/ShortcutLabelsTest**: Only a single Save BookButton (Mac/Ctrl/null/disabled); no menu S/L/Z, no tooltip text, no hidden Undo, no screen-wide AC16 sweep (ShortcutControlsTest covers part of this)
- ≠ **board/ChapterPlateTest**: Only click/tap and the Esc keycap; no Esc key, no answered choice, no number-key pass-through, no null-opening case
- ✓ **table/PlayChapterThenFoeTest**: Title page first, foe plate after chapter=null
- ≠ **ChapterOpeningTest (core)**: ChapterOpeningServiceTest with a fake session only; no creation, undo, earlier-save or relaunch cases
- ✓ **SeenChaptersFileTest**: reroll-app/desktop SeenChaptersFileTest writes, reopens, and reads an unknown run as empty
- ✓ **RulingsServiceTest**: RulingsServiceTest and RulingsOnAndReadTest in usecase commonTest
- ✓ **headingPart cases**: RulingsServiceTest (headingPart in the same module)
- ✓ **library/RulingsDrawerTest**: Empty draws nothing, read once, Unreadable message; Rulings (2) in RulingsListTest
- ✓ **RulingsDrawerPicturesTest**: Desktop and phone
- ✓ **ChapterPlatePicturesTest**: Desktop, phone portrait and landscape
- ✓ **ShortcutNamesPicturesTest**: Desktop menu, phone menu with no keys, desktop tooltip

### Blocking

- **ChapterPlateTest lacks the Esc, answered-choice, key pass-through and no-plate cases** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/board/ChapterPlateTest.kt`): The plan asks ChapterPlateTest to show that tap, Esc and an answered choice each call onDone, that a number key still answers while the plate shows (AC10), and that a view with chapterOpening null shows no plate (AC11). The test only clicks the titles and the Continue button, and checks the Esc keycap's width. The Esc handling in Play.onPreviewKeyEvent, the plate closing when a new session comes in (PlayHolder `takeIf { next === session }`), and keys passing through to the choices are all untested. Add these cases, driven through Play/PlayHolder where needed.
- **ShortcutLabelsTest checks one BookButton instead of the menu, tooltips, hidden Undo and the no-keys platform** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/frame/ShortcutLabelsTest.kt`): The plan's ShortcutLabelsTest should check, on Mac and off it, the menu nodes for S, L and Z, the tooltips "Journal (⌘J)" and "Character (⌘I)", that no Undo or ⌘Z shows when undo is not allowed, and that the merged Save description holds ⌘S once. With null KeyNames, no node anywhere should match ⌘|Ctrl+|Esc. The file only checks a single Save BookButton's contentDescription. ShortcutControlsTest covers part of the rest (Load/Undo/A+ on Mac, Journal Ctrl+J, Undo with undoable=false). Still nothing tests the tooltip text, the Ctrl variant of the menu, `undoForbidden` hiding the Undo item (AC14), or a whole-screen sweep with null KeyNames (AC16).
- **Game menu has no "Save game ⌘S" and the badge is named Party, not Character** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/MenuItems.kt`): AC12 asks for the game menu to show "Save game ⌘S", "Load game ⌘L" and "Undo last choice ⌘Z", and for the Character control to name ⌘I. On desktop, MenuItems holds Load, Undo, Restart and Back; Save is only on the top-bar BarButton (as a tooltip) and in the phone's MoreItems. The Party bar button and the Vitals badge read "Party (⌘I)". Either add Save with its keycap to the desktop menu and name the control as the spec says, or record why the spec's wording doesn't apply.
- **Core chapter-opening test misses the creation, undo, earlier-save and relaunch cases** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/usecase/ChapterOpeningServiceTest.kt`): The plan's ChapterOpeningTest should cover: a real scene with chapter art gives an opening after creation and none during creation (AC6, AC11); after markSeen there is none after undo, after loading an earlier save of the same run, and after a new SeenChapters over the same file (AC7); and a restart shows it again (AC8). ChapterOpeningServiceTest only overrides `chapter` on a fake session and swaps seeds. Nothing tests the creation guard in PlayHolder (`page.making == null`), Presentation.chapterPicture/BoundSession.chapter built from a real art index, undo or loading a save. The test also uses a different seed as its stand-in for a restart without checking that RestartRun really deals a new seed. The run key is `adventure:seed`, so AC8 depends on that.
- **Rulings use a private Markdown renderer that deletes every *, _ and ` from the book's text** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): Plan step 11 and R2 say a ruling uses the reader's existing book-text Markdown composable. Instead, RulingsDrawer adds a private BookText that splits on blank lines and runs `replace(EMPHASIS, "")` with `[*_`]`. That deletes those characters anywhere in the text, not just emphasis markers, and drops lists and tables. This conflicts with R6 (show the ruling text as the book has it) and leaves the reader with two renderers. Use the shared Markdown composable.
- **AC7 is changed**: ChapterOpeningService keys seen chapters by adventure:seed in SeenChaptersFile, so the behaviour looks right, but undo, loading an earlier save and relaunch through the service are not tested; only the file reopen (SeenChaptersFileTest) and a re-started holder are
- **AC8 is changed**: Relies on a restart dealing a new seed; tested only by swapping seeds on a fake session, not through RestartRun
- **AC10 is changed**: Play handles Esc, PlayHolder clears the plate on a new session, and ChapterPlate closes on tap. Only tap/click is tested; Esc, answering a choice and keys passing through are not
- **AC11 is changed**: PlayHolder guards `page.making == null`, and no chapter picture means no ChapterArt; neither the creation case nor the no-picture case is tested
- **AC12 is changed**: Load ⌘L and Undo ⌘Z are in MenuItems; Save is only a bar tooltip (no "Save game ⌘S" in the menu); the badge reads "Party (⌘I)", not Character; Continue shows Esc
- **AC14 is changed**: MenuItems hides Undo when undoForbidden (PlayBar sets it from Session.unforgiving), but no test covers the forbidden-difficulty case; ShortcutControlsTest only checks that undoable=false names no ⌘Z
- **AC16 is changed**: Android's platformKeyNames is null, so nothing is named there; the test only checks one Save button with null KeyNames, not a whole-screen sweep for key names
- **frame/KeyNamesTest is changed**: Checks ⌘S, Ctrl+S and null; the "Esc stays Esc" case is missing
- **frame/ShortcutLabelsTest is changed**: Only a single Save BookButton (Mac/Ctrl/null/disabled); no menu S/L/Z, no tooltip text, no hidden Undo, no screen-wide AC16 sweep (ShortcutControlsTest covers part of this)
- **board/ChapterPlateTest is changed**: Only click/tap and the Esc keycap; no Esc key, no answered choice, no number-key pass-through, no null-opening case
- **ChapterOpeningTest (core) is changed**: ChapterOpeningServiceTest with a fake session only; no creation, undo, earlier-save or relaunch cases

### Suggestions

- **KeyNamesTest has no case for Esc without a modifier** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/frame/KeyNamesTest.kt`): The plan's KeyNamesTest includes "Esc without a modifier stays Esc". KeyNames has no label function, so bare keys go through BookButton's keycap. ChapterPlateTest checks the Esc keycap appears, which partly covers this, but the named test case is gone.
- **Seen chapters are kept in a file next to the saves, not in the preferences adapter** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/SeenChaptersFile.kt`): The plan put seen chapters in the existing preferences adapter. The change writes a tab-separated file beside the saves folder instead. It works, but the plan doesn't say why it changed. Run ids are `adventure:seed` and chapter keys are `adventure:scene`, so a tab or newline in either would break the line format.
