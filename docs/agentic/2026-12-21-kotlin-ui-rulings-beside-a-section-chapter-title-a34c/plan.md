# Plan: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| State | approved |
| Checks | `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS` |
| Versions | 1 |

## Plan

## Goal
Build three Kotlin UI pieces from the approved spec for #292, on `claude/kotlin-rewrite`. First, a Rulings drawer and the core port that finds and reads rulings. U11's future reader puts the drawer beside each section. Second, a chapter title-page plate, shown once per run even across loads. Third, every frame shortcut named beside its control on desktop, and never on phones.

## Changes
Step 0. This worktree is based on `main`, which has no `kotlin/`. Rebase the ticket branch onto `origin/claude/kotlin-rewrite` (the owner chose this) before any edit. Paths below are relative to `kotlin/`. They were read from the `re-roll-dnd/integ` checkout of the same modules, so confirm each name with grep on the rebased tree before editing. Package root: `com.yonatankarp.reroll`.

### A. Shortcut names (R15–R19)
1. `reroll-adapters/input/ui-compose/src/commonMain/.../ui/frame/KeyNames.kt` (new):
   - `class KeyNames(val mac: Boolean)` with `fun label(key: String, withModifier: Boolean = true): String`. On a Mac with a modifier it gives `"⌘" + key`, elsewhere with a modifier `"Ctrl+" + key`, and with no modifier the `key` as is (for example `"Esc"`).
   - `val LocalKeyNames = staticCompositionLocalOf<KeyNames?> { null }`. Null means a non-desktop platform, where nothing is named.
   - `enum class FrameShortcut(val key: Key, val letter: String, val control: String)` with entries `Save(Key.S,"S","Save game")`, `Saves(Key.L,"L","Load game")`, `Undo(Key.Z,"Z","Undo last choice")`, `Journal(Key.J,"J","Journal")`, `Party(Key.I,"I","Character")`. Add one entry for every other Ctrl/⌘ key that `TextSizeKeys.kt` and `ZoomKeys.kt` take, read from those files, with the control each drives.
2. `ui/frame/KeyHint.kt` (new):
   - `@Composable fun KeyHint(key: String, withModifier: Boolean = true)` draws the label in the small-caps hint style. It is `clearAndSetSemantics {}` so a screen reader doesn't read it twice, and it draws nothing when `LocalKeyNames.current` is null.
   - `fun Modifier.namesShortcut(control: String, key: String, withModifier: Boolean = true): Modifier` (composed). With KeyNames, it sets `contentDescription = "$control, ${label}"`. With null, it returns the modifier unchanged.
   - `@Composable fun ShortcutTooltip(control: String, key: String, content: @Composable () -> Unit)` wraps content in material3 `TooltipBox` with a `PlainTooltip` reading `"$control (${label})"`, shown on hover and focus. With null, it draws only `content`.
3. Wire the controls:
   - In the game menu (find the menu items in `ui/frame/GameBar.kt`, or where `Opened.Menu` draws), add `KeyHint` and `namesShortcut` to Save game, Load game and Undo last choice. Undo's hint lives inside the Undo item, so hiding Undo (no `canUndo`) hides it too.
   - In `GameBar.kt`/`TopBar.kt`, wrap the Journal control and the Character/party badge in `ShortcutTooltip` and give them `namesShortcut`. Wrap any text-size or zoom control from step 1 the same way.
4. Provide `LocalKeyNames`: in `reroll-app/desktop`'s entry composition, `CompositionLocalProvider(LocalKeyNames provides KeyNames(mac = System.getProperty("os.name").startsWith("Mac")))`. Android and iOS entry points provide nothing (null).

### B. Chapter title page (R8–R14)
5. Core shown state: in the application port package that holds the play view (`application/port/input/shown`, next to `Combat`), add `data class ChapterOpening(val chapter: String, val picture: PicturePath, val adventureTitle: String, val sceneTitle: String)` and a nullable `chapterOpening` field on the play view.
   - The view sets it when the current scene's art-index entry names a `chapter` with a picture. `content-yaml` already reads `chapter` for `checkPack`: expose it through the content port as `chapterPicture(scene): Pair<String, PicturePath>?`.
   - It is null during character creation, and null when that chapter is in the run's seen set (step 6).
6. Seen chapters, outside the save (R10): add output port `SeenChapters { fun seen(run: RunId): Set<String>; fun markSeen(run: RunId, chapter: String) }` and input use case `MarkChapterSeen(run, chapter)`.
   - The desktop implementation lives in the existing preferences adapter (the one that stores text size). It writes `seen-chapters/<runId>` as a list, so it survives undo, reload, relaunch and loading any save of that run.
   - A restart makes a new `RunId`, so its set starts empty. Add an in-memory implementation for tests and the headless app.
7. `ui/board/ChapterPlate.kt` (new), modelled on `FirstSight.kt`: `@Composable fun ChapterPlate(opening: ChapterOpening, picture: ImageBitmap?, onDone: () -> Unit, modifier: Modifier = Modifier)`.
   - It shows the picture with `ContentScale.Fit` inside `widthIn(max=…)`/`heightIn(max = screen − margins)`, so it fits a phone in portrait and in landscape. Above sit the adventure title as the kicker and the scene title, then a Continue `BookButton` holding `KeyHint("Esc", withModifier = false)` with `namesShortcut("Continue","Esc",false)`.
   - It uses a polite live region and never requests focus. A tap anywhere on it calls `onDone`.
8. In `ui/table/Play.kt`, where FirstSight is shown:
   - Keep `var chapterShowing`. When `view.chapterOpening` is non-null and no plate shows, show ChapterPlate and call `MarkChapterSeen` once, as it shows.
   - Hold FirstSight back while ChapterPlate shows, and let it show after `onDone` (R11).
   - Close the plate on Escape (in Play's key handler, before other keys, without consuming focus), on any choice answered, and on tap. Number keys and board keys still pass through.

### C. Rulings drawer (R1–R7)
9. Core: input port `application/port/input/library/Rulings.kt` with:
   - `data class RulingRef(val book: String, val file: String, val heading: String)`
   - `sealed interface RulingText { data class Readable(val markdown: String); data object Unreadable }`
   - `interface Rulings { fun on(book: String, section: String): List<RulingRef>; suspend fun read(ref: RulingRef): RulingText }`
   - Service `RulingsService(source: RulingsSource)`. `on` merges the `rulings` maps of every installed book, keyed `"$book/$section"`, in book order. `read` loads `ref.file` from `ref.book` and returns `headingPart(markdown, ref.heading)`, or `Unreadable` on any missing book, missing file, read failure or heading not found.
   - `fun headingPart(markdown, heading): String?` returns from the heading line to the next heading of the same or higher level (fewer or equal `#`).
10. Output port `RulingsSource { fun rulingMaps(): List<Map<String, List<RulingRef>>>; fun section(book: String, file: String): String? }`, implemented in `reroll-adapters/output/content-yaml`. It reads each installed book's `rulings.json` (`{"rulings": {"<book>/<file>": [{book,file,heading}]}}`, the format the TS library uses) and its section files. A malformed `rulings.json` counts as no rulings for that book, not a refusal of the whole library.
11. `ui/library/RulingsDrawer.kt` (new): `@Composable fun RulingsDrawer(refs: List<RulingRef>, read: suspend (RulingRef) -> RulingText)`.
   - It returns nothing when `refs` is empty.
   - It shows a collapsible header "Rulings (n)", closed at first, and one collapsible row per ref, titled with its heading. The first expand launches `read` once and keeps the result in `remember { mutableStateMapOf<RulingRef, RulingText>() }`.
   - `Readable` renders with the scene-text Markdown composable already in ui-compose (grep `fun .*Markdown`). `Unreadable` shows "This ruling's book can't be read."
   - It fills the width (`fillMaxWidth`, no horizontal scroll), and each row is clickable and keyboard-toggleable (`Role.Button`).
12. `docs/ui-slices.md`: U11's scope names "the rulings drawer beside each section (built: `RulingsDrawer`, `Rulings`)". In U12a, set the chapter title-page and shortcut-name rows to "at parity", and the rulings row to "drawer built; placed by U11".

### Tests (`reroll-adapters/input/ui-compose/src/jvmTest/...` unless noted)
- `frame/KeyNamesTest`: Mac → `⌘S`. Not Mac → `Ctrl+S`. `Esc` without a modifier stays `Esc` (AC12).
- `frame/ShortcutNamesTest`: for every `FrameShortcut`, the matching key event is taken by `barKeys`/`TextSizeKeys`/`ZoomKeys`. For every Ctrl/⌘ letter A–Z, if the handlers take it, `FrameShortcut` names it (AC13).
- `frame/ShortcutLabelsTest` (compose UI test):
  - With `KeyNames(mac=true)`, the menu shows nodes "⌘S", "⌘L", "⌘Z", and the Journal and Character tooltips read "Journal (⌘J)" and "Character (⌘I)". With `mac=false`, the same with Ctrl+ (AC12).
  - With `canUndo=false`, there is no "Undo last choice" and no ⌘Z (AC14).
  - The Save node's merged contentDescription holds "⌘S" exactly once, and the hint node is cleared (AC15).
  - With `LocalKeyNames` null, there is no node with text matching `⌘|Ctrl\+|Esc` and no contentDescription naming a key (AC16).
- `board/ChapterPlateTest`:
  - It shows the adventure title, scene title and picture (AC6).
  - Tap, Esc and an answered choice each call `onDone`, and a number key still answers while it shows (AC10).
  - A view with `chapterOpening` null shows no plate (AC11).
- `table/PlayChapterThenFoeTest`: a view with both `chapterOpening` and new foes shows ChapterPlate first, and FirstSight only after `onDone` (AC9).
- Core (`application` module test) `ChapterOpeningTest`:
  - A scene with chapter art gives an opening after creation and null during creation (AC6, AC11).
  - After `MarkChapterSeen`, the view gives null after undo, after loading an earlier save of the same run, and after a new `SeenChapters` instance over the same preferences file (relaunch) (AC7).
  - After restart (a new RunId) it shows again (AC8).
- Preferences adapter test `SeenChaptersFileTest`: it writes, reopens and reads the same set. An unknown run reads empty.
- Core `RulingsServiceTest`:
  - One ruling → `on` lists it, and `read` returns only "Is Hush loud?"'s part, not "Is Gloom dark?" (AC1).
  - Two books ruling on one section → two refs (AC2).
  - A section with none → empty (AC3).
  - A missing book or file → `Unreadable` (AC4).
  - `section()` is called zero times by `on`, and once per first `read` (AC5).
- `headingPart` cases: same level stops, deeper level continues, heading not found → null.
- `library/RulingsDrawerTest`:
  - Empty refs draw nothing (AC3). "Rulings (2)" with two refs (AC2).
  - Expanding twice calls `read` once (AC5). Unreadable shows the message while other rows still open (AC4).
- Pictures (Roborazzi, as the other `*PicturesTest`, desktop and phone widths): `RulingsDrawerPicturesTest` (drawer open on a ruling), `ChapterPlatePicturesTest` (phone portrait and landscape too), `ShortcutNamesPicturesTest` (open menu and tooltip on desktop; the same menu on phone with no keys) (AC17). The baselines come from the Linux CI job's `ui-screenshots` artifact. Commit them, and send them to the owner.

## Verification
- From `kotlin/`, `./gradlew check` runs every test above (on macOS without picture verification). The `kotlin (ubuntu-latest)` CI job verifies the pictures.
- AC1–AC5: `RulingsServiceTest`, `RulingsDrawerTest`.
- AC6: `ChapterOpeningTest`, `ChapterPlateTest`. AC7, AC8: `ChapterOpeningTest`, `SeenChaptersFileTest`. AC9: `PlayChapterThenFoeTest`. AC10, AC11: `ChapterPlateTest`, `ChapterOpeningTest`.
- AC12: `KeyNamesTest`, `ShortcutLabelsTest`. AC13: `ShortcutNamesTest`. AC14–AC16: `ShortcutLabelsTest`.
- AC17: the three `*PicturesTest` baselines, made on Linux CI and sent to the owner.
- Per CLAUDE.md, dispatch CI on the branch (`gh workflow run ci.yml --ref <branch>`) and merge only when it's green.

## Risks and open questions
- This worktree lacks `kotlin/`. The build must rebase onto `claude/kotlin-rewrite` first, and names were read from a sibling checkout (`re-roll-dnd/integ`), so they may differ slightly there.
- No shipped adventure has chapter art, so the title page only appears in play with book art. Tests use a fixture scene.
- The rulings drawer has no screen to sit in until U11 builds the reader. It is tested and pictured alone, as the owner chose.
- Seen chapters live in preferences keyed by run id, so a run's file grows by one entry per chapter. That's negligible, and nothing ever prunes it.
- The macOS `kotlin` CI job is non-blocking and known to time out in some UI tests, so local `check` on macOS may be flaky in those same tests.

### CI only

- `npm run typecheck, lint, format:check, check-pack:fixtures, npm test` (ci.yml / check (ubuntu-latest, windows-latest, macos-latest); pull request, push to main, manual): other, TypeScript job; this ticket changes only Kotlin (TS changes are banned), and Node 26 lives under the real HOME's nvm, which the empty-HOME sandbox lacks
- `./gradlew check -Proborazzi.test.verify=true (with Android compile), checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Picture baselines are made and verified on Linux only, with the runner's Android SDK
- `./gradlew check, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Windows runner
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly; nightly, manual): different OS, ubuntu-latest only, long soak
- `Installer builds and signed latest.json` (kotlin-release.yml (macos-latest, macos-15-intel, windows-latest, ubuntu-22.04); tag, manual via ci.yml installers): needs secrets, Signing keys and the release environment; other OSes

## Visual check

Skipped: No live view reaches these screens. No shipped adventure has chapter art, the rulings drawer has no screen until U11's reader, and the shortcut menu needs a running game. The plan's Roborazzi *PicturesTest captures (desktop and phone) are the visual check, made on Linux CI.

## Task list

1. **Rebase onto claude/kotlin-rewrite**: Step 0: rebase the ticket branch onto origin/claude/kotlin-rewrite so kotlin/ exists; no code changes. Check: `test -f kotlin/settings.gradle.kts`
2. **Shortcut names on desktop, none on phones**: Changes A1–A4: KeyNames, LocalKeyNames, FrameShortcut, KeyHint, namesShortcut, ShortcutTooltip, menu/bar wiring, desktop provider; tests KeyNamesTest, ShortcutNamesTest, ShortcutLabelsTest, ShortcutNamesPicturesTest. (AC12, AC13, AC14, AC15, AC16, AC17) Check: `cd kotlin && ./gradlew :reroll-adapters:input:ui-compose:jvmTest -x :reroll-adapters:input:ui-compose:compileAndroidMain`
3. **Chapter opening in core and seen chapters**: Changes B5–B6: ChapterOpening on the play view, content port chapterPicture, SeenChapters port, MarkChapterSeen use case, preferences and in-memory adapters; tests ChapterOpeningTest, SeenChaptersFileTest. (AC6, AC7, AC8, AC11) Check: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain`
4. **Chapter plate in the UI**: Changes B7–B8: ChapterPlate composable, Play ordering before FirstSight, Esc/tap/answer closing; tests ChapterPlateTest, PlayChapterThenFoeTest, ChapterPlatePicturesTest. (AC6, AC9, AC10, AC11, AC17) Check: `cd kotlin && ./gradlew :reroll-adapters:input:ui-compose:jvmTest -x :reroll-adapters:input:ui-compose:compileAndroidMain`
5. **Rulings port, adapter and drawer**: Changes C9–C12: Rulings port and service, headingPart, RulingsSource in content-yaml, RulingsDrawer, ui-slices.md update; tests RulingsServiceTest, RulingsDrawerTest, RulingsDrawerPicturesTest. (AC1, AC2, AC3, AC4, AC5, AC17) Check: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

## Plan check: handed to you

The plan can't be built as written. The spec puts the Rulings drawer in the book reader and rules out any change to U11. The plan only builds the drawer on its own, leaves placing it to U11, and adds it to U11's scope in docs. The plan also relies on steps outside the worktree: dispatching CI, taking picture baselines from a CI artifact, and sending the pictures to the owner. Most of the other criteria are covered by named tests. The plan's Kotlin names couldn't be checked, because this worktree has no kotlin/ folder.

- ✗ **AC1**: RulingsServiceTest and RulingsDrawerTest test the port and the drawer on their own. But AC1 needs a closed drawer to show 'when the reader opens Hush'. The plan puts the drawer in no reader and leaves that to U11, so no test opens a section in the reader.
- ✓ **AC2**: C9/C11: RulingsService merges every book's rulings. RulingsServiceTest checks two books give two refs, and RulingsDrawerTest checks the header reads 'Rulings (2)'.
- ✓ **AC3**: C11: RulingsDrawer draws nothing when refs is empty (RulingsDrawerTest). RulingsServiceTest checks a section with no rulings gives an empty list. Nothing in the reader itself is tested.
- ✓ **AC4**: C9: read returns Unreadable. RulingsServiceTest covers a missing book or file, and RulingsDrawerTest checks the message shows while other rows still open.
- ✓ **AC5**: RulingsServiceTest checks section() isn't called by on and is called once per first read. RulingsDrawerTest checks that expanding twice calls read once.
- ✓ **AC6**: B5/B7: ChapterOpening on the play view and the ChapterPlate composable. ChapterOpeningTest and ChapterPlateTest check the picture, adventure title and scene title.
- ✓ **AC7**: B6: SeenChapters is kept in preferences, keyed by run id. ChapterOpeningTest covers undo, loading an earlier save and relaunch, and SeenChaptersFileTest covers the file. This depends on a RunId that is stored in saves, which can't be confirmed here.
- ✓ **AC8**: B6: a restart makes a new RunId. ChapterOpeningTest checks the title page shows again after a restart.
- ✓ **AC9**: B8: Play holds FirstSight back while the chapter plate shows. PlayChapterThenFoeTest checks the order.
- ✓ **AC10**: B7/B8: the plate closes on tap, Esc or an answered choice. ChapterPlateTest checks each one calls onDone and that a number key still answers. Closing on an answered choice and keys passing through happen in Play, though, and are tested only on the plate.
- ✓ **AC11**: ChapterOpeningTest checks there is no opening during creation or without chapter art. ChapterPlateTest checks a null opening shows no plate.
- ✓ **AC12**: A1–A4: KeyNames, KeyHint and ShortcutTooltip. KeyNamesTest, plus ShortcutLabelsTest with mac true and false, check the menu labels ⌘/Ctrl+ S, L, Z and the Journal and Character tooltips.
- ✓ **AC13**: FrameShortcut lists the shortcuts. ShortcutNamesTest checks in both directions: every named shortcut is taken by the key handlers, and every Ctrl/⌘ letter the handlers take is named.
- ✓ **AC14**: Undo's key hint sits inside the Undo item. ShortcutLabelsTest checks that with canUndo=false there is no Undo item and no ⌘Z.
- ✓ **AC15**: KeyHint uses clearAndSetSemantics and namesShortcut sets the contentDescription. ShortcutLabelsTest checks '⌘S' appears exactly once.
- ✓ **AC16**: With LocalKeyNames null (Android and iOS), ShortcutLabelsTest checks no node shows a key name and no contentDescription names a key.
- ✓ **AC17**: Three Roborazzi *PicturesTest files cover desktop and phone. But the baselines come only from a Linux CI artifact and must be sent to the owner, which the build can't do without the person (see problems). The rulings picture shows the drawer on its own, not beside a section.

### Problems

- Contradicts a non-goal. Step C12 edits docs/ui-slices.md so U11's scope names 'the rulings drawer beside each section'. The spec says 'U11's scope stays as it is' and rules out 'Adding rulings to U11's scope, or changing U11 in any other way.'
- Leaves out R1/R2/AC1. The spec requires the drawer to appear in the book reader with the section's text. The plan builds and tests the drawer on its own and leaves its placement to U11's future reader, so the book reader never shows a Rulings drawer. The plan's note that 'the owner chose' this isn't in the spec.
- Acts outside the worktree, in the Verification step: 'dispatch CI on the branch (gh workflow run ci.yml --ref <branch>) and merge only when it's green'. Dispatching CI and merging need the person. They approve them now or the plan drops them.
- Acts outside the worktree, in the Pictures tests and tasks 2, 4 and 5 (AC17): the baselines 'come from the Linux CI job's ui-screenshots artifact'. That needs a pushed branch and a CI run, and downloading the artifact. 'Send them to the owner' also needs the person. The build can't get or commit verified baselines on its own.
- Step 0 / Task 1 rebases onto origin/claude/kotlin-rewrite. This worktree has no kotlin/ folder (kotlin/settings.gradle.kts is absent). Every Kotlin name the plan uses came from a sibling checkout (re-roll-dnd/integ) and can't be confirmed here. These include RunId, the shown package next to Combat, FirstSight.kt, TextSizeKeys/ZoomKeys, barKeys, the preferences adapter, and content-yaml's existing 'chapter' reading. AC7/AC8 depend on a run id that every save of a run carries, and the plan doesn't show that one exists.
- 'CI only' entry for the nightly './gradlew :reroll-app:headless:soak': the reason 'different OS, ubuntu-latest only' doesn't hold. It is a Gradle task that could run on macOS, so it belongs in the check command or needs a valid reason.
- 'CI only' list against the repository's ci.yml: the ci.yml in this worktree (main) also runs test:coverage, check-bundle, notices --check, cargo clippy/test, Playwright test:ui and tauri build, and the plan lists none of them. If they are still in the rebased branch's ci.yml, they need a reason too (Node/Rust are unavailable, and the ticket makes no TS changes).
