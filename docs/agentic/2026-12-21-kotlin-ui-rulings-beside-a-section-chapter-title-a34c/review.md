# Review: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| Rounds | 7 |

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

## Round 1: 8 blocking, sent back to the build

2026-12-21 18:39:17 UTC · strong (high), opus

The change builds all three pieces in Kotlin. The rulings port, its service and the `FolderRulingsSource` adapter are in, with a `RulingsDrawer` that loads each ruling only when it is first opened. The chapter title page is shown once per run (run = adventure + seed, kept in `SeenChaptersFile` outside the save). Shortcut names appear on desktop through `KeyNames`/`LocalKeyNames`, and Android shows none. The behaviour matches the spec, but the picture baselines the plan says to commit (AC17) are only in `build/`, and two of the planned assertions are not in the tests.

### Acceptance criteria

- ✓ **AC1**: `RulingsService.on`/`read` with `headingPart` (RulingsService.kt); RulingsOnAndReadTest gets only "## Is Hush loud?\n\nNo." back; `RulingsDrawer` header "Rulings (n)" starts closed (RulingsListTest)
- ✓ **AC2**: `on` merges every book's rulings map (RulingsOnAndReadTest gives [loud, errata]); RulingsListTest shows "Rulings (2)"
- ✓ **AC3**: `RulingsDrawer` returns at once when refs is empty; RulingsDrawerTest `a section without rulings has no drawer`
- ✓ **AC4**: `read` returns Unreadable when the book, file or heading is missing; the drawer shows UNREADABLE (RulingsDrawerTest); FolderRulingsSource treats a damaged rulings.json as no rulings
- ✓ **AC5**: RulingsOnAndReadTest checks `on` reads nothing; RulingsDrawerTest opens a ruling three times and `read` runs once
- ✓ **AC6**: BoundSession.chapter comes from Presentation.chapterPicture, read from the art index's `chapter` (Covers.chapters); `PlayHolder.show` builds the ChapterOpening; ChapterPlate shows the adventure title, scene title and picture; ChapterOpeningTest, PlayChapterHolderTest
- ✓ **AC7**: ChapterOpeningService keys runs by adventure:seed, stored in SeenChaptersFile; ChapterOpeningTest covers undo, an earlier save and a fresh service over the same file
- ✓ **AC8**: Restart draws a new seed; ChapterOpeningTest `a run started again shows it again`
- ✓ **AC9**: Play.kt shows ChapterPlate instead of FirstSight while a chapter shows; PlayHolder keeps the waiting foes; PlayChapterThenFoeTest
- ✓ **AC10**: Play's onPreviewKeyEvent closes the plate on Esc; ChapterPlate closes on a tap anywhere and never takes focus; PlayHolder drops the chapter on the next session; PlayChapterPlateTest (Esc, press, number key)
- ✓ **AC11**: `takeIf { page.making == null }` and a null `chapter` when the scene has no art; PlayChapterPlateTest `a scene with no chapter picture…` and `none goes up while a hero is made`
- ✓ **AC12**: KeyNames.command gives ⌘ or Ctrl+; MenuItems has Save game, Load and Undo with FrameShortcut; BarButton, Vitals and BottomBar Tab show a KeyTip on hover and focus; Continue has an Esc keycap; KeyNamesTest, ShortcutScreenTest, ShortcutControlsTest
- ✓ **AC13**: ShortcutNamesTest checks that the set of keys barKeys and TextSize take equals the FrameShortcut letters; BookButton and BarButton name no key while the control is disabled or unoffered
- ✓ **AC14**: `GameBar.undoForbidden` (unforgiving && !undoable) hides the Undo item; ShortcutScreenTest `a difficulty that takes nothing back…`
- ✓ **AC15**: The key is added to the control's contentDescription list while Keycap and KeyTip clear their own semantics; ShortcutControlsTest checks the list and that the printed cap isn't read
- ✓ **AC16**: The Android `platformKeyNames` is null, so BookButton, BarButton, Tab, Vitals and ZoomKeyHint name nothing; ShortcutScreenTest `where no key is named…` (arrow/Return KeyHint rows on tablets noted as a suggestion)
- ✗ **AC17**: Picture tests are written, but no baseline PNGs are committed under src/jvmTest/screenshots (they exist only in build/pictures-292); sending them to the owner can't be confirmed

### Planned tests

- ✓ **frame/KeyNamesTest**: KeyNamesTest (⌘S, Ctrl+S, null) plus KeyNamesEscTest (Esc stays Esc)
- ✓ **frame/ShortcutNamesTest**: ShortcutNamesTest compares the Ctrl+A–Z, + and - keys barKeys and TextSize take with the FrameShortcut letters
- ≠ **frame/ShortcutLabelsTest**: Split into ShortcutLabelsTest, ShortcutControlsTest and ShortcutScreenTest; ⌘/Ctrl names, no-undo, said-once and no-keys cases are there, but the tooltip text "Journal (⌘J)"/"Character (⌘I)" is never asserted
- ≠ **board/ChapterPlateTest**: ChapterPlateTest and PlayChapterPlateTest cover titles, tap, Esc, number key and no plate; no unit test checks the picture is shown (always passes null)
- ✓ **table/PlayChapterThenFoeTest**: PlayChapterThenFoeTest `the title page comes first and the foe plate once it closes`
- ✓ **ChapterOpeningTest**: reroll-app/desktop/.../ChapterOpeningTest: during creation, after creation, undo, earlier save, relaunch, restart
- ✓ **SeenChaptersFileTest**: SeenChaptersFileTest writes, reopens and reads back; an unknown run reads empty
- ✓ **RulingsServiceTest**: RulingsOnAndReadTest (AC1–AC5 at the service level) and RulingsServiceTest
- ✓ **headingPart cases**: RulingsServiceTest: a deeper ### continues, the next ## stops, a missing heading gives null
- ✓ **library/RulingsDrawerTest**: RulingsDrawerTest (empty, read once, unreadable) plus RulingsListTest (Rulings (1)/(2)) and RulingsTextTest
- ≠ **RulingsDrawerPicturesTest**: Test written for desktop and phone; baselines not committed
- ≠ **ChapterPlatePicturesTest**: Test written for desktop, phone upright and sideways; baselines not committed
- ≠ **ShortcutNamesPicturesTest**: Test written for the desktop menu, the phone menu and the desktop tooltip; baselines not committed

### Blocking

- **New picture baselines are not committed (AC17)** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/screenshots`): `RulingsDrawerPicturesTest`, `ChapterPlatePicturesTest` and `ShortcutNamesPicturesTest` record to `src/jvmTest/screenshots/{rulings-drawer,chapter-plate,shortcut-names}-*.png`, but none of those files is in the tree. The eight pictures exist only under `build/pictures-292/`, which isn't committed. The plan says to take the baselines from the Linux CI `ui-screenshots` artifact, commit them and send them to the owner. Without them, AC17 isn't met and the Linux job's `-Proborazzi.test.verify=true` has nothing to compare against. Fix: run CI on the branch, commit the eight baselines from the artifact, and send them to the owner.
- **Planned assertions missing: the tooltip's text and the title page's picture** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/frame/ShortcutControlsTest.kt`): The plan's `ShortcutLabelsTest` checks that the Journal and Character tooltips read "Journal (⌘J)" and "Character (⌘I)" (Ctrl+ off a Mac). The tests split from it (`ShortcutControlsTest`, `ShortcutScreenTest`) only check the control's contentDescription and that a second root (the popup) exists. They never check the words `KeyTip` draws, and `KeyTip` clears its semantics, so no test can find them. In the same way, the plan's `ChapterPlateTest` checks that the plate shows the picture (AC6), but every unit test passes `picture = null` and the `Image` has no description. Fix: tag the `KeyTip` text (for example with a testTag in the unmerged tree), assert its words, and assert that the plate draws its picture when given one.
- **AC17 is missing**: Picture tests are written, but no baseline PNGs are committed under src/jvmTest/screenshots (they exist only in build/pictures-292); sending them to the owner can't be confirmed
- **frame/ShortcutLabelsTest is changed**: Split into ShortcutLabelsTest, ShortcutControlsTest and ShortcutScreenTest; ⌘/Ctrl names, no-undo, said-once and no-keys cases are there, but the tooltip text "Journal (⌘J)"/"Character (⌘I)" is never asserted
- **board/ChapterPlateTest is changed**: ChapterPlateTest and PlayChapterPlateTest cover titles, tap, Esc, number key and no plate; no unit test checks the picture is shown (always passes null)
- **RulingsDrawerPicturesTest is changed**: Test written for desktop and phone; baselines not committed
- **ChapterPlatePicturesTest is changed**: Test written for desktop, phone upright and sideways; baselines not committed
- **ShortcutNamesPicturesTest is changed**: Test written for the desktop menu, the phone menu and the desktop tooltip; baselines not committed

### Suggestions

- **Key hints still show on Android tablets** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/shelf/Setup.kt`): `ZoomKeyHint` now hides when `LocalKeyNames` is null. The arrow/Return/number-key `KeyHint` rows in `Setup.kt`, `Shelf.kt` and `DetailsInsert.kt` (the last hidden only at phone width) still draw keycaps and give screen readers "Arrow keys move…" on Android tablets. They are hints rather than controls, but R19 means no key names at all on phones and tablets. Hiding them on the same null check would make this consistent.
- **A ruling is read on the UI thread, and read again if closed before it loads** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): `FolderRulingsSource.section` is `suspend` but calls the blocking `readText` without switching dispatcher, and the drawer calls it from `LaunchedEffect`, which runs on the UI thread. Also, if a row is closed before its read finishes, the effect is cancelled and opening it again reads the file again (R3). Reading on an IO dispatcher and keeping the in-flight read across close and open would fix both. The drawer's header and rows also don't tell screen readers whether they are expanded (no stateDescription or expand/collapse semantics).

## Round 1: 2 blocking, sent back to the build

2026-12-21 18:56:51 UTC · strong (high), opus

The change builds all three pieces in the Kotlin UI: the `Rulings` port with `RulingsService` and `FolderRulingsSource`, and an unplaced `RulingsDrawer`; chapter title pages shown once per run and kept outside the save in `SeenChaptersFile`; and shortcut names on desktop controls through `KeyNames`, `BookButton` and `KeyTip`. Every test the plan names exists, though some are split across differently named files. One gap remains against R19/AC16: the arrow/Return key hints on the shelf, setup and details screens still print key names, and tell them to screen readers, on Android tablets.

### Acceptance criteria

- ✓ **AC1**: `RulingsService.on`/`read` with `headingPart` (RulingsServiceTest stops at the next heading of the same level; RulingsOnAndReadTest returns only the 'Is Hush loud?' part). RulingsListTest: 'Rulings (1)' lists the heading. RulingsDrawer starts closed.
- ✓ **AC2**: RulingsOnAndReadTest lists the refs of two books on one section; RulingsListTest shows 'Rulings (2)'.
- ✓ **AC3**: RulingsDrawer returns nothing for empty refs (RulingsDrawerTest 'a section without rulings has no drawer'); `on` gives empty for a section without rulings.
- ✓ **AC4**: RulingsService returns Unreadable for a missing book, file or heading; RulingsDrawerTest shows UNREADABLE while the other ruling still opens; FolderRulingsSource treats a damaged rulings.json as no rulings.
- ✓ **AC5**: RulingsOnAndReadTest: `on` reads no section. RulingsDrawerTest: three clicks give a single read per ref, and nothing is read on opening the drawer.
- ✓ **AC6**: BoundSession.chapter comes from art-index chapters (Covers.chapters, presentationOf); ChapterOpeningTest (desktop) gives the opening after the hero is chosen; PlayChapterHolderTest checks the adventure title; ChapterPlate shows kicker, scene title and picture (ChapterPlateTest, ChapterPlatePictureShownTest).
- ✓ **AC7**: ChapterOpeningService keys runs by adventure:seed in SeenChaptersFile; ChapterOpeningTest covers undo, an earlier save and a new SeenChaptersFile (relaunch); PlayChapterHolderTest covers taking the same run up again.
- ✓ **AC8**: ChapterOpeningTest 'a run started again shows it again' (RestartRunService with RandomSeeds).
- ✓ **AC9**: Play.kt draws FirstSight only when chapter is null; PlayHolder keeps the waiting sighted foes; PlayChapterThenFoeTest.
- ✓ **AC10**: Esc handled in Play's onPreviewKeyEvent (putAwayTheChapter); tap via detectTapGestures; an answer clears the chapter in PlayHolder.show; Continue cannot take focus. PlayChapterPlateTest covers Esc, press, and a number key that answers and closes it.
- ✓ **AC11**: PlayChapterPlateTest 'a scene with no chapter picture puts none up' and 'none goes up while a hero is made' (PlayHolder gates on page.making == null).
- ✓ **AC12**: KeyNames.command gives ⌘X or Ctrl+X; MenuItems adds 'Save game' with ⌘S on desktop, plus Load ⌘L and Undo ⌘Z; BarButton/Vitals/BottomBar tooltips through KeyTip; FirstSight and ChapterPlate Continue show Esc. ShortcutLabelsTest, ShortcutScreenTest, ShortcutControlsTest, TooltipWordsTest, KeyNamesTest, KeyNamesEscTest. The character control is the Kotlin UI's 'Party'.
- ✓ **AC13**: FrameShortcut lists S, L, Z, J, I, +, -; ShortcutNamesTest checks that the set of Ctrl keys barKeys/TextSize take equals the FrameShortcut letters; keys are hidden when the control is disabled or unoffered.
- ✓ **AC14**: GameBar.undoForbidden (from Session.unforgiving && !undoable) hides the Undo item; ShortcutScreenTest 'a difficulty that takes nothing back shows no undo and no key for it'.
- ✓ **AC15**: BookButton/BarButton/Vitals set contentDescription [label, key]; Keycap and KeyTip clear their semantics; ShortcutControlsTest asserts [control, key] and no separate text node.
- ≠ **AC16**: Controls name no key when LocalKeyNames is null (ShortcutScreenTest), but KeyHint in Shelf, Setup and DetailsInsert still prints and says arrow/Return/number keys on Android tablets.
- ✓ **AC17**: RulingsDrawerPicturesTest, ChapterPlatePicturesTest (desktop, phone upright and sideways) and ShortcutNamesPicturesTest; baselines left to Linux CI, per decision 3.

### Planned tests

- ✓ **frame/KeyNamesTest**: KeyNamesTest (⌘S, Ctrl+S); Esc without a modifier in KeyNamesEscTest.
- ✓ **frame/ShortcutNamesTest**: ShortcutNamesTest: Ctrl A–Z, + and - taken by barKeys/TextSize equal the FrameShortcut letters.
- ✓ **frame/ShortcutLabelsTest**: Split across ShortcutLabelsTest (⌘S/Ctrl+S, none for null or disabled), ShortcutScreenTest (Ctrl+S/L/Z menu, undoForbidden, null names no key), ShortcutControlsTest (said once, no printed node), TooltipWordsTest (Journal (⌘J)/Party (⌘I) and Ctrl).
- ✓ **board/ChapterPlateTest**: ChapterPlateTest (titles, press/Continue close, Esc keycap hidden with no names), ChapterPlatePictureShownTest (picture), PlayChapterPlateTest (Esc, number key answers, none without picture or during creation).
- ✓ **table/PlayChapterThenFoeTest**: PlayChapterThenFoeTest 'the title page comes first and the foe plate once it closes'.
- ✓ **ChapterOpeningTest**: reroll-app/desktop ChapterOpeningTest: during/after creation, undo, earlier save, relaunch, restart; plus ChapterOpeningServiceTest in usecase.
- ✓ **SeenChaptersFileTest**: SeenChaptersFileTest: write, reopen, read; an unknown run reads empty.
- ✓ **RulingsServiceTest**: RulingsServiceTest and RulingsOnAndReadTest: one ruling's part, two books, none, unreadable, `on` reads nothing.
- ✓ **headingPart cases**: RulingsServiceTest: same level stops, deeper (### Why) continues, a missing heading gives null.
- ✓ **library/RulingsDrawerTest**: RulingsDrawerTest (empty draws nothing, read once, unreadable with another row open) and RulingsListTest (Rulings (1)/(2)).
- ✓ **RulingsDrawerPicturesTest**: Desktop and phone, drawer open on a ruling.
- ✓ **ChapterPlatePicturesTest**: Desktop, phone upright and phone sideways.
- ✓ **ShortcutNamesPicturesTest**: Desktop menu, phone menu with no keys, desktop tooltip.

### Blocking

- **Arrow/Return KeyHint still names keys on tablets, on screen and to screen readers (R19/AC16)** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/look/Keycap.kt`): The change hides ZoomKeyHint where LocalKeyNames is null (Android), but `KeyHint` ("[←][→] move [↵] choose", read out as "Arrow keys move between adventures; Return chooses; each adventure's number key chooses it directly") is still drawn on Android. Shelf.kt's `Hint()` sits in the wide two-page Book layout, which a tablet uses; Setup.kt shows it whenever there are tiles; DetailsInsert.kt gates it only on `width != WidthClass.Phone`. R19 says no key is named on phones or tablets, on screen or to a screen reader. Fix: return early from `KeyHint` when `LocalKeyNames.current == null`, as ZoomKeyHint does, and extend ShortcutScreenTest's 'no node names a key' check to a tablet-width shelf or setup.
- **AC16 is changed**: Controls name no key when LocalKeyNames is null (ShortcutScreenTest), but KeyHint in Shelf, Setup and DetailsInsert still prints and says arrow/Return/number keys on Android tablets.

### Suggestions

- **A ruling closed before its read finishes is read again, and a read that throws is not shown as unreadable** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): The read runs in a `LaunchedEffect` inside the open branch, so closing the row cancels it, and reopening launches `read` a second time (AC5 says once only). An exception from `read` reaches composition instead of showing UNREADABLE (R5). Start the read from a `rememberCoroutineScope` on first open, remembered per ref, and map any failure to `RulingText.Unreadable`.
- **Book-text rendering is private to the drawer** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): R2 asks that rulings use the same book-text rendering as the rest of the reader. `BookText` and its emphasis stripping are private, so U11's reader would need its own. Making it internal and shared now would keep them the same.
- **Unused imports left from tests moved elsewhere** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/board/ChapterPlateTest.kt`): `Key`, `isFocused`, `performKeyInput` and `pressKey` are imported but unused; the Esc and number-key cases live in PlayChapterPlateTest. Remove them.
- **No in-memory SeenChapters as the plan described** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/table/RunCases.kt`): Plan step 6 asked for an in-memory SeenChapters for tests and the headless app. The change leaves `chapters` nullable and defaulting to null, and tests use object literals. This is harmless (the headless app draws no UI), but a shared in-memory implementation would avoid repeated fakes.

## Round 2: passed

2026-12-21 19:09:06 UTC · strong (high), opus

The blocking key-name problem from the last round is fixed. `KeyHint` now draws only an empty `Spacer` when `LocalKeyNames` is null, so the shelf, setup, details and saves hints no longer name keys on Android phones or tablets, and `NoKeyHintsTest` checks the shelf and setup. All three features are built as the spec and plan ask, and AC17 counts as met under decision 3. Four suggestions from the last round are still open; none blocks.

### Acceptance criteria

- ✓ **AC1**: RulingsService.on/read and headingPart; RulingsServiceTest (only the 'Is Hush loud?' part); RulingsDrawer lists headings and shows the text once opened
- ✓ **AC2**: RulingsServiceTest (two books give two refs); RulingsListTest shows 'Rulings (2)'
- ✓ **AC3**: RulingsDrawer returns nothing when refs is empty; RulingsDrawerTest 'a section without rulings has no drawer'
- ✓ **AC4**: RulingsService gives Unreadable; the drawer shows UNREADABLE while other rows still work (RulingsDrawerTest)
- ✓ **AC5**: RulingsOnAndReadTest (on reads nothing); RulingsDrawerTest: three opens give one read
- ✓ **AC6**: BoundSession.chapter, ChapterOpeningService, PlayHolder builds ChapterOpening, ChapterPlate; ChapterOpeningTest, ChapterPlateTest, ChapterPlatePictureShownTest
- ✓ **AC7**: SeenChaptersFile kept outside the save; ChapterOpeningTest covers undo, earlier save and relaunch
- ✓ **AC8**: ChapterOpeningTest: a restart shows the page again
- ✓ **AC9**: PlayHolder keeps waiting foes and Play shows FirstSight only once the chapter is null; PlayChapterThenFoeTest
- ✓ **AC10**: Play's onPreviewKeyEvent closes it on Esc, the plate closes on a tap, and Continue can't take focus; PlayChapterPlateTest checks Esc and number-key answers
- ✓ **AC11**: PlayHolder skips the page while making is non-null; a chapter is only set where chapterPicture exists; PlayChapterPlateTest
- ✓ **AC12**: KeyNames.command (⌘/Ctrl+); menu Save/Load/Undo with command; Journal and Party KeyTip tooltips; Continue keycap Esc; ShortcutScreenTest, TooltipWordsTest, KeyNamesTest
- ✓ **AC13**: FrameShortcut entries match the keys barKeys/TextSize take; ShortcutNamesTest; disabled controls name no key
- ✓ **AC14**: MenuItems hides Undo when undoForbidden; ShortcutScreenTest
- ✓ **AC15**: The key is added to the contentDescription and the printed node is not read again; ShortcutControlsTest, ShortcutLabelsTest
- ✓ **AC16**: Android platformKeyNames is null; BookButton, BarButton, Tab and Vitals drop the key; KeyHint and ZoomKeyHint draw nothing; ShortcutScreenTest and NoKeyHintsTest
- ✓ **AC17**: RulingsDrawerPicturesTest, ChapterPlatePicturesTest and ShortcutNamesPicturesTest on desktop and phone; Linux baselines come from CI per decision 3

### Planned tests

- ✓ **frame/KeyNamesTest**: KeyNamesTest (⌘S, Ctrl+S); Esc with no modifier in KeyNamesEscTest.
- ✓ **frame/ShortcutNamesTest**: ShortcutNamesTest: the Ctrl A–Z, + and - keys barKeys/TextSize take equal the FrameShortcut letters.
- ✓ **frame/ShortcutLabelsTest**: Split across ShortcutLabelsTest, ShortcutScreenTest, ShortcutControlsTest and TooltipWordsTest.
- ✓ **board/ChapterPlateTest**: ChapterPlateTest, ChapterPlatePictureShownTest, PlayChapterPlateTest.
- ✓ **table/PlayChapterThenFoeTest**: PlayChapterThenFoeTest in ui-compose jvmTest.
- ✓ **ChapterOpeningTest**: reroll-app/desktop ChapterOpeningTest, plus ChapterOpeningServiceTest in usecase.
- ✓ **SeenChaptersFileTest**: reroll-app/desktop SeenChaptersFileTest.
- ✓ **RulingsServiceTest**: RulingsServiceTest and RulingsOnAndReadTest in usecase commonTest.
- ✓ **headingPart cases**: RulingsServiceTest: same level stops, deeper continues, a missing heading gives null.
- ✓ **library/RulingsDrawerTest**: RulingsDrawerTest and RulingsListTest.
- ✓ **RulingsDrawerPicturesTest**: Desktop and phone, drawer open on a ruling.
- ✓ **ChapterPlatePicturesTest**: Desktop, phone upright and phone sideways.
- ✓ **ShortcutNamesPicturesTest**: Desktop menu, phone menu with no keys, desktop tooltip.

### Previous round

- ✓ fixed: **Arrow/Return KeyHint still names keys on tablets, on screen and to screen readers (R19/AC16)**: KeyHint in Keycap.kt now draws only an empty Spacer when LocalKeyNames is null, which covers Shelf, Setup, DetailsInsert and Saves. NoKeyHintsTest checks the shelf and setup hints go once the names are null.
- ● still open (suggestion): **A ruling closed before its read finishes is read again, and a read that throws is not shown as unreadable**
- ● still open (suggestion): **Book-text rendering is private to the drawer**
- ● still open (suggestion): **Unused imports left from tests moved elsewhere**
- ● still open (suggestion): **No in-memory SeenChapters as the plan described**
- ✓ fixed: **AC16 is changed**: KeyHint no longer prints or says keys where LocalKeyNames is null, so no control names a key on Android phones or tablets.

### Suggestions

- **A ruling closed before its read finishes is read again, and a read that throws is not shown as unreadable** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): The read runs in a `LaunchedEffect` inside the open branch, so closing the row cancels it, and reopening launches `read` a second time (AC5 says once only). An exception from `read` reaches composition instead of showing UNREADABLE (R5). Start the read from a `rememberCoroutineScope` on first open, remembered per ref, and map any failure to `RulingText.Unreadable`.
- **Book-text rendering is private to the drawer** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): R2 asks that rulings use the same book-text rendering as the rest of the reader. `BookText` and its emphasis stripping are private, so U11's reader would need its own. Making it internal and shared now would keep them the same.
- **Unused imports left from tests moved elsewhere** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/board/ChapterPlateTest.kt`): `Key`, `isFocused`, `performKeyInput` and `pressKey` are imported but unused; the Esc and number-key cases live in PlayChapterPlateTest. Remove them.
- **No in-memory SeenChapters as the plan described** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/table/RunCases.kt`): Plan step 6 asked for an in-memory SeenChapters for tests and the headless app. The change leaves `chapters` nullable and defaulting to null, and tests use object literals. This is harmless (the headless app draws no UI), but a shared in-memory implementation would avoid repeated fakes.

## Round 1: passed

2026-12-21 22:37:25 UTC · strong (high), opus

The change builds all three pieces in the Kotlin UI as the spec and plan say. First, a Rulings port and service with a reader for installed books and the drawer; placing the drawer in the book reader is left to U11, as planned. Second, a chapter title page shown once per run, keyed on adventure plus starting seed and kept in a file outside the saves. Third, shortcut names on desktop controls with the platform's modifier, and none on Android. Every criterion and named test is present. The test files are split up and the names differ slightly from the plan, but they check what the plan asks. The remaining findings are suggestions only.

### Acceptance criteria

- ✓ **AC1**: RulingsService.on/read and headingPart. RulingsOnAndReadTest: read(loud) returns only the 'Is Hush loud?' part. RulingsServiceTest: the part runs to the next heading at the same level. RulingsListTest: 'Rulings (1)' opens to list the heading.
- ✓ **AC2**: RulingsService.on uses flatMap over every book's rulings map. RulingsOnAndReadTest lists both refs. RulingsListTest and RulingsDrawerTest show 'Rulings (2)'.
- ✓ **AC3**: RulingsDrawer returns early when refs is empty. RulingsDrawerTest `a section without rulings has no drawer`; RulingsOnAndReadTest gives an empty list for an unruled section.
- ✓ **AC4**: RulingsService returns Unreadable when section() is null or the heading isn't found. FolderRulingsSource returns null on a missing book, a path outside the book folder or an IOException. RulingsDrawerTest shows UNREADABLE for one ruling after the other was read.
- ✓ **AC5**: RulingsOnAndReadTest: on() reads nothing. RulingsDrawerTest: nothing is read when the drawer opens, and each ruling is read once after three toggles.
- ✓ **AC6**: BoundSession.chapter comes from Presentation.chapterPicture, read from the art index's `chapter` entries. PlayHolder builds ChapterOpening with the adventure title and scene title. ChapterPlate shows both titles and the picture. Tests: ChapterOpeningTest, ChapterPlateTest, ChapterPlatePictureShownTest, PlayChapterHolderTest.
- ✓ **AC7**: ChapterOpeningService keys runs by adventure and seed; SeenChaptersFile keeps them in a file next to the saves. ChapterOpeningTest covers undo, an earlier save and a fresh SeenChaptersFile (relaunch). PlayChapterHolderTest covers taking up the same run again.
- ✓ **AC8**: ChapterOpeningTest `a run started again shows it again`: RestartRunService with RandomSeeds gives a new run.
- ✓ **AC9**: Play.kt shows ChapterPlate instead of FirstSight while chapter != null; PlayHolder carries waiting foes forward. PlayChapterThenFoeTest.
- ✓ **AC10**: Play's onPreviewKeyEvent handles Esc and calls putAwayTheChapter. PlayHolder drops the chapter when the session changes. ChapterPlate closes on a tap anywhere and its Continue can't take focus. PlayChapterPlateTest covers Esc, a press, and a number key that answers and closes it.
- ✓ **AC11**: PlayHolder guards with page.making == null, and the chapter is null without chapter art. PlayChapterPlateTest `a scene with no chapter picture puts none up` and `none goes up while a hero is made`; ChapterOpeningTest asserts null during creation.
- ✓ **AC12**: KeyNames.command gives ⌘X or Ctrl+X; Desktop.kt provides it from os.name. The menu adds 'Save game' with ⌘S on desktop, plus Load and Undo keys; the Journal and Party controls name their keys in a KeyTip; the plates' Continue shows the Esc keycap. Tests: KeyNamesTest, KeyNamesEscTest, ShortcutControlsTest, ShortcutScreenTest, TooltipWordsTest. The Kotlin UI names the Character control 'Party'.
- ✓ **AC13**: FrameShortcut lists S, L, Z, J, I, + and −. ShortcutNamesTest checks that the set barKeys and TextSize take equals FrameShortcut's letters. Controls pass `command`, wired to the same intents.
- ✓ **AC14**: MenuItems hides Undo when undoForbidden, which PlayBar sets from page.unforgiving && !undoable. A disabled button names no key. ShortcutScreenTest `a difficulty that takes nothing back...`; ShortcutControlsTest `undo names no key...`.
- ✓ **AC15**: BookButton, BarButton, Tab and Vitals set contentDescription to [label, key]. Keycap clears its semantics and the KeyTip text is cleared. ShortcutControlsTest asserts the exact list and that no separate key text exists.
- ✓ **AC16**: The androidMain platformKeyNames is null, so BookButton, BarButton, Tab, Vitals, KeyHint and ZoomKeyHint name nothing. ShortcutScreenTest finds no node naming a key; ShortcutLabelsTest gives ['Save'] with null names; NoKeyHintsTest covers the shelf; ChapterPlateTest covers the Esc keycap.
- ✓ **AC17**: Picture tests for the drawer (desktop and phone), the chapter plate (desktop, phone upright and sideways) and the shortcut names (menu on desktop and phone, tooltip on desktop). Per decision 3, Linux CI records the baselines.

### Planned tests

- ✓ **frame/KeyNamesTest**: KeyNamesTest (⌘S, Ctrl+S, null without a platform); Esc with no modifier is in KeyNamesEscTest.
- ✓ **frame/ShortcutNamesTest**: ShortcutNamesTest checks that the Ctrl letters A–Z plus + and − taken by barKeys/TextSize equal FrameShortcut's letters.
- ✓ **frame/ShortcutLabelsTest**: Split across ShortcutLabelsTest, ShortcutControlsTest, ShortcutScreenTest and TooltipWordsTest: ⌘ and Ctrl+ menu keys, Journal and Party tooltip text, no Undo or ⌘Z when undo is forbidden, the key spoken once, and nothing named with null names.
- ✓ **board/ChapterPlateTest**: ChapterPlateTest (titles, tap, Continue, no Esc without names) and ChapterPlatePictureShownTest (picture drawn); Esc, an answered choice, a number key and the null case are in PlayChapterPlateTest.
- ✓ **table/PlayChapterThenFoeTest**: PlayChapterThenFoeTest: the title page shows first, then the foe plate once it closes.
- ✓ **ChapterOpeningTest**: In reroll-app/desktop jvmTest rather than the application module (it uses the real shipped content): chapter after creation and null during it; still seen after undo, an earlier save and a new SeenChaptersFile; shown again after restart.
- ✓ **SeenChaptersFileTest**: reroll-app/desktop SeenChaptersFileTest: written, reopened and read back; an unknown run reads empty.
- ✓ **RulingsServiceTest**: RulingsOnAndReadTest (one or two books, none, Unreadable without the book, nothing read by on()); once-per-first-read is checked in RulingsDrawerTest.
- ✓ **headingPart cases**: RulingsServiceTest: stops at the same level, continues through a deeper one, null when the heading isn't found.
- ✓ **library/RulingsDrawerTest**: RulingsDrawerTest (no drawer when empty, read once, Unreadable message) and RulingsListTest ('Rulings (1)' and 'Rulings (2)').
- ✓ **RulingsDrawerPicturesTest**: Desktop and phone, with the drawer open on a ruling.
- ✓ **ChapterPlatePicturesTest**: Desktop, phone upright and phone sideways.
- ✓ **ShortcutNamesPicturesTest**: Menu on desktop, menu on phone with no keys, tooltip on desktop.

### Suggestions

- **The ruling file is read on the UI thread** (`kotlin/reroll-adapters/output/content-yaml/src/jvmMain/kotlin/com/yonatankarp/reroll/yaml/library/FolderRulingsSource.kt`): `section` is declared `suspend` but calls `readText` without switching dispatcher. `RulingsDrawer` starts `read` from a `LaunchedEffect`, which runs on the UI dispatcher, so the disk read happens on the UI thread. Wrap the read in `withContext(Dispatchers.IO)` (or the app's worker dispatcher) in the adapter or in `RulingsService.read`.
- **Closing a ruling while it loads, then opening it again, reads it twice** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): The read is a `LaunchedEffect` inside the opened row. Closing the row before `read` returns cancels it, and opening it again starts a new read, which breaks R3's 'once only' whenever the read really suspends (it would after the dispatcher fix above). Start the read from a remembered coroutine scope that survives closing, or remember an in-flight `Deferred` for each ref.
- **The ruling text renderer is basic** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): No Markdown composable existed in ui-compose, so the drawer has its own private `BookText`. It strips paired emphasis marks and shows lists and tables as raw lines. R6 asks for the book's text 'as the book has them', so when U11 builds the reader, it should share one renderer with the drawer and draw emphasis and lists properly.
- **A comment is on the wrong constant** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/MenuItems.kt`): The comment 'The Menu's button that takes back the last choice.' now sits above the new `SAVE_GAME` constant instead of `UNDO`. Move it back to `UNDO` and give `SAVE_GAME` its own comment.

## Round 1: passed

2026-12-21 23:14:59 UTC · strong (high), opus

The change builds all three pieces in the Kotlin UI and departs from the plan only in ways that are equivalent or required by the spec. The pieces are a Rulings port, adapter and drawer (tested and pictured on their own, since U11 places it), a chapter title page shown once per run and keyed outside the save, and shortcut names that use the platform's modifier on desktop and are never named on Android. Every acceptance criterion and every planned test is present, some split across several test files; the suggestions are small robustness and accessibility points.

### Acceptance criteria

- ✓ **AC1**: `RulingsService.on`/`read` with `headingPart` (it stops at the next heading of the same or higher level). `RulingsOnAndReadTest` checks that read returns only the "Is Hush loud?" part, without "Is Gloom dark?". `RulingsListTest` checks "Rulings (1)" lists the heading. `RulingsDrawer` starts closed.
- ✓ **AC2**: `RulingsService.on` merges `rulingMaps()` of every book. `RulingsOnAndReadTest` lists two refs from two books, and `RulingsListTest` shows "Rulings (2)".
- ✓ **AC3**: `RulingsDrawer` returns early on empty refs. `RulingsDrawerTest` "a section without rulings has no drawer"; `on` returns empty for feats.md.
- ✓ **AC4**: `RulingText.Unreadable` renders `UNREADABLE` ("This ruling's book can't be read."). `RulingsDrawerTest` opens a lost ruling after a readable one. `FolderRulingsSourceTest` covers a missing book or file, a bad path and a malformed rulings.json.
- ✓ **AC5**: `on` doesn't call `section` (`RulingsOnAndReadTest` asserts `read` is empty). The drawer caches in a `mutableStateMapOf` and calls `read` only when nothing is cached. `RulingsDrawerTest` opens a ruling three times and gets one read.
- ✓ **AC6**: `BoundSession.chapter` comes from `Presentation.chapterPicture` (art index `chapter`). `PlayHolder` builds a `ChapterOpening` with the adventure title and scene title only when `page.making == null`. `ChapterPlate` draws the kicker, title and picture. Tests: `ChapterOpeningTest` (desktop), `PlayChapterHolderTest`, `ChapterPlateTest`, `ChapterPlatePictureShownTest`.
- ✓ **AC7**: `SeenChaptersFile` (a file next to the saves) keyed by adventure and seed. `ChapterOpeningTest` checks undo, an earlier save and a new `SeenChaptersFile` (relaunch); `PlayChapterHolderTest` checks the same run taken up again.
- ✓ **AC8**: `ChapterOpeningTest` "a run started again shows it again" (RestartRunService with RandomSeeds), and `ChapterOpeningServiceTest`.
- ✓ **AC9**: `Play.kt` shows `ChapterPlate` instead of `FirstSight` while `screen.chapter` is set. `PlayHolder` carries `waiting` sighted foes over. Test: `PlayChapterThenFoeTest`.
- ✓ **AC10**: Escape is handled in Play's onPreviewKeyEvent with `putAwayTheChapter`. A tap anywhere on the plate calls `detectTapGestures`. An answer clears `chapter` because `next !== session`. Continue has `canFocus = false`. Tests: `PlayChapterPlateTest` (esc, press, number key answers and closes) and `ChapterPlateTest`.
- ✓ **AC11**: `PlayChapterPlateTest` "a scene with no chapter picture puts none up" and "none goes up while a hero is made"; `ChapterOpeningTest` checks `chapter` is null during creation.
- ✓ **AC12**: `KeyNames.command` gives ⌘X or Ctrl+X, and `Desktop.kt` provides it from os.name. The menu has Save game (desktop only), Load ("Load a game") and Undo with `command`. The bar's Journal and Party buttons, and Vitals, show `KeyTip` on hover and focus. The plate's Continue shows the Esc keycap. Tests: `KeyNamesTest`, `KeyNamesEscTest`, `ShortcutControlsTest`, `ShortcutScreenTest`, `TooltipWordsTest`. The labels keep the existing Kotlin names (see the suggestion).
- ✓ **AC13**: `FrameShortcut` lists S, L, Z, J, I, + and −. `ShortcutNamesTest` checks that the set of Ctrl keys `barKeys` and `TextSize.keyed` take equals `FrameShortcut`'s letters. Keys are hidden when a control is disabled or has nothing to offer (`BookButton` `live`, `BarButton`, Tab).
- ✓ **AC14**: `MenuItems` leaves out Undo when `undoForbidden` (unforgiving and not undoable, via `PlayBar`/`Page.unforgiving`). `ShortcutScreenTest` "a difficulty that takes nothing back shows no undo and no key for it".
- ✓ **AC15**: The key goes into the control's own contentDescription list, while `Keycap` and `KeyTip` clear their semantics. `ShortcutControlsTest` asserts the list `[control, key]` and that no text node holds the key.
- ✓ **AC16**: Android's `platformKeyNames` is null, and with it `BookButton`, `BarButton`, Tab, Vitals, `KeyHint` and `ZoomKeyHint` name nothing. `ShortcutScreenTest` (no node names ⌘, Ctrl+ or Esc), `ShortcutLabelsTest` and `NoKeyHintsTest`.
- ✓ **AC17**: `RulingsDrawerPicturesTest`, `ChapterPlatePicturesTest` (desktop, phone, phone sideways) and `ShortcutNamesPicturesTest` (menu on desktop and phone, tooltip on desktop), with baseline PNGs committed. Decision 3 accepts the pictures being recorded on CI.

### Planned tests

- ✓ **frame/KeyNamesTest**: `KeyNamesTest` checks ⌘S and Ctrl+S; `KeyNamesEscTest` checks that Esc stays Esc on both platforms.
- ✓ **frame/ShortcutNamesTest**: `ShortcutNamesTest` compares Ctrl+A–Z plus + and − taken by the handlers with `FrameShortcut`'s letters, in both directions.
- ✓ **frame/ShortcutLabelsTest**: The planned checks are spread over `ShortcutLabelsTest` (⌘S and Ctrl+S, none when null or disabled), `ShortcutControlsTest` (menu ⌘L, ⌘Z and ⌘+ said once with the cap cleared; Undo without a key when not undoable), `ShortcutScreenTest` (Ctrl+S, L and Z in the menu; Undo forbidden; no key named when null) and `TooltipWordsTest` ("Journal (⌘J)", "Party (⌘I)", Ctrl variants).
- ✓ **board/ChapterPlateTest**: `ChapterPlateTest` (titles, closing by a press and by Continue, Esc not named when null), `ChapterPlatePictureShownTest` (picture drawn), `PlayChapterPlateTest` (Esc, press, number key answers and closes, none without art, none during creation).
- ✓ **table/PlayChapterThenFoeTest**: `PlayChapterThenFoeTest`: the title page shows first, and the foe plate shows after `chapter` is cleared.
- ✓ **ChapterOpeningTest**: `reroll-app/desktop` `ChapterOpeningTest`, end to end with the shipped goblin-ambush: creation null, undo, earlier save, relaunch, restart. `ChapterOpeningServiceTest` in the usecase module as well.
- ✓ **SeenChaptersFileTest**: `SeenChaptersFileTest`: written, reopened and read back; an unknown run reads empty.
- ✓ **RulingsServiceTest**: `RulingsOnAndReadTest`: two books, none on a section, no read during `on`, a readable part only, unreadable without the book. The once-only read is covered in `RulingsDrawerTest`.
- ✓ **headingPart cases**: `RulingsServiceTest`: a deeper heading continues, the same level stops, a heading not found gives null.
- ✓ **library/RulingsDrawerTest**: `RulingsDrawerTest` (empty draws nothing, read once over repeated opens, Unreadable message) and `RulingsListTest` (Rulings (1) and (2)).
- ✓ **RulingsDrawerPicturesTest / ChapterPlatePicturesTest / ShortcutNamesPicturesTest**: All three are present with desktop and phone captures (the chapter plate also sideways), and baselines are committed under jvmTest/screenshots.

### Suggestions

- **Reading a ruling blocks the caller's thread, and only IOException becomes Unreadable** (`kotlin/reroll-adapters/output/content-yaml/src/jvmMain/kotlin/com/yonatankarp/reroll/yaml/library/FolderRulingsSource.kt`): `section()` is `suspend` but reads the file on whatever thread calls it. `RulingsDrawer` calls `read` from a `LaunchedEffect` on the UI thread, so a large file stalls it. Only `IOException` is caught, so any other error (a `SecurityException`, say) would crash the screen instead of showing "This ruling's book can't be read." (R5). Move the read to a background thread (`withContext(Dispatchers.IO)`) and map any failure in `RulingsService.read` to `RulingText.Unreadable`.
- **Drawer and ruling rows don't tell screen readers whether they are open** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/library/RulingsDrawer.kt`): The "Rulings (n)" header and each ruling row are plain BookButtons that toggle. Nothing tells a screen reader whether the drawer or a ruling is expanded or collapsed. Adding expanded/collapsed semantics, or a state description, would make R7 better for screen-reader users.
- **Menu and badge labels differ from AC12's wording** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/frame/MenuItems.kt`): AC12 quotes "Load game ⌘L" and a Character control. The Kotlin UI keeps its existing labels: "Load a game", described as "Load a saved game", and "Party", whose tooltip reads "Party (⌘I)". The keys named are right, and renaming wasn't asked for, but if the owner wants the spec's wording it's a rename.
- **A run is identified by adventure and seed only** (`kotlin/reroll-application/usecase/src/commonMain/kotlin/com/yonatankarp/reroll/application/usecase/ChapterOpeningService.kt`): `run(session)` is `"${session.adventure}:${session.seed}"`. Two separate runs of one adventure that start with the same seed would share the chapters already seen. A restart only counts as a new run because the desktop draws random seeds. That's fine in real play, but fixed seeds (bot seeds, tests) would collide. A run id kept in the save would make R10 independent of how seeds are drawn.
