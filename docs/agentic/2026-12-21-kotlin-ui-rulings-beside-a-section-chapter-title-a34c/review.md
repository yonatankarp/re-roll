# Review: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| Rounds | 1 |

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
