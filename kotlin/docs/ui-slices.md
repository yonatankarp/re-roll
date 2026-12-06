# Re-roll in Kotlin: the UI track

The plan for the player-facing half of the Kotlin rewrite (issue
[#239](https://github.com/yonatankarp/re-roll/issues/239)): a Compose Multiplatform desktop app that replaces the Vite
UI and the Tauri shell, reaching a window the owner can play as early as the engine allows, and then parity with
today's app, screen by screen.

How to read it:

- **The owner** answers the decisions in section 1 (also on their own in [`ui-decisions.md`](ui-decisions.md)) and,
  per slice, looks at the before and after pictures named in section 6. Nothing else here asks anything of the owner.
- **Today's app** is in [`ui-reference/`](ui-reference/README.md): every screen captured, with what the player can do
  there and a critique. It is the list of what each screen must let the player do. It is not the look to copy:
  where a screen can be better, the Kotlin one will be (section 3).
- **Implementers and validators** read sections 2 and 4 to 8. A UI slice follows `kotlin/CLAUDE.md` like any other,
  plus the UI rules proposed in section 8.

The module paths follow the coming restructure: driving adapters under `kotlin/adapters/input/`, driven ones under
`kotlin/adapters/output/`, use-case interfaces under `application/port/input/`, test-only rule systems under
`kotlin/fixtures/`. Where the restructure has not landed when a slice starts, the slice uses today's paths and the
restructure moves it.

## 1. Decisions for the owner

Each block below is one choice for the owner: what is being decided, two or three options in plain words, and a
recommendation. They are ordered by how early each one blocks work. Answer with a letter each (or "recommended").
The first slice, U0, needs decisions 1 to 5; each later one is needed only by the slice named beside it.
Improvements that are plainly better and not a matter of taste need no answer: they are listed in section 3 of
[`ui-slices.md`](ui-slices.md).

The screens of today's app, with a critique of each, are in [`ui-reference/`](ui-reference/README.md). Today's app is
the list of what each screen must let the player do, not a look to copy: where a screen can be better, the Kotlin
one will be.

### Already decided (project rules, no options)

- **The UI is a driving adapter.** It calls use cases and reads `Session`, never the rule system's state (decision
  [#245](https://github.com/yonatankarp/re-roll/issues/245)). Every player action is an answer to a decision, so
  saves replay it; the UI keeps no game state of its own.
- **No game logic in the UI.** What a choice costs, whether a square is reachable, what a sheet says: the rule system
  works it out and the UI draws it.
- **The UI never names D&D.** It draws generic views (rows, cards, a grid with tokens) that any rule system fills.
- **Versions only in `gradle/libs.versions.toml`**; hexagonal modules; one concept per file; the test layout of
  rule 9; tests of behaviour, not of pixels for their own sake.
- **No dependence on one OS.** macOS, Windows and Linux, with the same features.
- **The direction in the root `CLAUDE.md`, "UI direction", stays** unless the owner changes it: it feels like playing
  D&D, a Player's Handbook page (parchment, the Solbera fonts, a leather top bar), only what the moment needs, the
  rest in drawers or tabs, transitions, acting on the map by click or drag, the option list kept for the keyboard.

### Answer sheet

| # | Decision | Options | Recommended | Needed by |
|---|---|---|---|---|
| 1 | The UI toolkit | A Compose desktop · B a web page in a window · C JavaFX | A | U0 |
| 2 | How UI slices are checked | A behaviour tests and screenshot tests · B behaviour tests only · C by hand | A | U0 |
| 3 | How a screen holds its state | A one state a screen, events up · B each widget asks the game · C a reducer framework | A | U0 |
| 4 | Moving between screens | A our own small stack · B Compose's navigation library · C a third-party library | A | U0 |
| 5 | Building the look | A Material underneath, parchment on top · B our own widgets from scratch | A | U0 |
| 6 | The window | A one layout that scales · B resizable, with a wide and a narrow layout · C full screen first | B | U1 |
| 7 | The game screen's layout | A today's single column · B an open book, two pages · C a stage with a dock below | B | U2 |
| 8 | Playing by keyboard | A today's keys · B today's keys and the whole board by keyboard · C B and screen-reader parity | B | U2, U9 |
| 9 | Motion and dice | A quiet transitions, a flat animated die · B rich, a 3D die · C no motion | A | U2, U9 |
| 10 | Where the journal and sheets live | A drawers, as today, made better · B a side rail always there · C full pages of a book | A | U4, U8 |
| 11 | Sound and narration | A Java audio, narration from recorded clips only · B A and narration made on the device · C no sound at first | A | U5 |
| 12 | How D&D's views reach the UI | A generic views any system fills · B generic views, the board drawn by a D&D UI module | A | U7 |
| 13 | The board and the actions in a fight | A today's grouped buttons · B the full action list, numbered · C an action bar under the map | B | U9 |
| 14 | Packaging and signing | A the platform installers, built on each OS · B a packaging service that cross-builds and updates | A | U6 |

### Decision 1. The UI toolkit

What we build the screens with. The Kotlin rewrite's `CLAUDE.md` already names Compose Multiplatform; this confirms
it.

- **A. Compose Multiplatform for desktop.** Kotlin all the way down, the same language as the game, one build. A
  real desktop window on macOS, Windows and Linux. Everything is drawn by us, so the parchment look is fully ours.
  Costs: today's CSS is redrawn by hand; the app ships its own Java runtime (about 80 to 120 MB).
- **B. Keep a web page in a window** (today's HTML and CSS in an embedded browser). Reuses today's look, but keeps
  two languages (Kotlin for the game, TypeScript or Kotlin compiled to JavaScript for the page) and a bridge between
  them, plus a browser engine bundled or one per OS. If the game itself were later run inside the page, its file
  reads would have to become asynchronous, a large change to the core.
- **C. JavaFX.** A mature Java desktop toolkit, but its look is old-fashioned to restyle, and it is not Kotlin-first.

**Recommended: A.** One language, one build, no browser, and the look is entirely in our hands.

### Decision 2. How UI slices are checked

The owner wants to see screens, not read code. Something must check each slice before the owner does.

- **A. Behaviour tests and screenshot tests.** Tests drive each screen (click a choice, press a key) against a fake
  game and check what happens; screenshot tests render each screen and compare it with a committed picture, so a
  change to a screen shows up as a picture diff. Baselines are made on Linux in CI only (fonts render differently per
  OS), as today's `visual.e2e.ts` does. A validator agent judges a slice from these, and the owner gets the pictures.
- **B. Behaviour tests only.** Cheaper, but a broken layout passes.
- **C. By hand.** The owner becomes the test suite.

**Recommended: A.**

### Decision 3. How a screen holds its state

The pattern every screen follows. It decides how easy screens are to test and change.

- **A. One state a screen, events up.** Each screen has one plain, unchangeable description of what it shows (the
  scene text, the choices, what is open). A small holder for each screen calls the use cases and publishes a new
  description after each one; the screen draws the description and sends the player's actions back up. This is
  what Android and Compose recommend ("unidirectional data flow").
- **B. Each widget asks the game itself.** Less code at first; logic spreads into the drawing code, and screens can't
  be tested without the whole game.
- **C. A reducer framework** (MVI libraries). The same idea as A with more ceremony and a dependency.

**Recommended: A.**

### Decision 4. Moving between screens

The game has about seven screens (menu, setup, creation, game, load, ending, settings) and a few drawers.

- **A. Our own small stack.** A short list of screens, the current one on top; Back or Esc goes down one. A sealed
  Kotlin type, no library.
- **B. Compose's navigation library.** Built for apps with many screens, deep links and back stacks per tab; more
  than a game needs.
- **C. A third-party library** (Voyager, Decompose). Same as B, plus a dependency outside JetBrains.

**Recommended: A.** It is the smallest thing that does the job, and nothing is ruled out later.

### Decision 5. Building the look

How the parchment, the Solbera fonts and the leather bar become Kotlin.

- **A. Material underneath, parchment on top.** Compose's ready-made buttons, dialogs, text fields and focus handling,
  with our colours, fonts and shapes in place of Material's. Keyboard focus, screen readers and text fields come for
  free. Some Material habits (the ripple on press) are turned off.
- **B. Our own widgets from scratch.** Total control, but every button, dialog and text field, with its focus and
  accessibility, is ours to write and maintain.

**Recommended: A.** It looks the same to the player and is much less to maintain.

### Decision 6. The window

- **A. One layout that scales.** Designed for one size and zoomed to fit. Simple; looks blurry or tiny on unusual
  screens.
- **B. Resizable, with a wide and a narrow layout.** A wide window shows the two-page layout (decision 7); below about
  1000 pixels wide it folds to one column. A minimum of about 800 by 600. Text size can be raised and lowered, as
  today.
- **C. Full screen first**, like a console game, with a window as an option.

**Recommended: B**, starting windowed at 1280 by 800, remembering the last size.

### Decision 7. The game screen's layout

The screen the player spends nearly all their time on. Today the picture pushes the choices below the window
(`09`, `41`, `49`), and fights switch to a different layout (`21`).

- **A. Today's single column, tidied.** Picture, text, choices, top to bottom; in a fight, map on the left, choices on
  the right.

```
  +------------------------------------------------+
  | RE-ROLL        [HP 12/12 AC 19] Journal Menu   |
  +------------------------------------------------+
  |            [      scene painting      ]        |
  |            Two dead horses block the trail...  |
  |            1 [Perception] Check the treeline   |
  |            2 Turn back and warn the village    |
  +------------------------------------------------+
```

- **B. An open book, two pages.** The left page holds the picture, or the map in a fight; the right page holds the
  text, what just happened and the choices. Nothing moves when a fight starts: the map simply takes the left page.
  The choices are always in view. On a narrow window the pages stack (decision 6).

```
  +------------------------------------------------+
  | RE-ROLL        [HP 12/12 AC 19] Journal Menu   |
  +-----------------------+------------------------+
  |                       | AMBUSH ON THE OLD ROAD |
  |   scene painting      | Two dead horses block  |
  |   (or the battle map  | the trail...           |
  |    in a fight)        | ---------------------- |
  |                       | 1 Check the treeline   |
  |                       |   Perception, DC shown |
  |                       | 2 Turn back (ends here)|
  +-----------------------+------------------------+
```

- **C. A stage with a dock below,** like a computer role-playing game: the picture or map fills the window, the text
  and choices sit in a panel along the bottom.

```
  +------------------------------------------------+
  | RE-ROLL        [HP 12/12 AC 19] Journal Menu   |
  +------------------------------------------------+
  |                                                |
  |        scene painting or battle map            |
  |                                                |
  +------------------------------------------------+
  | Two dead horses block the trail...             |
  | 1 Check the treeline   2 Turn back             |
  +------------------------------------------------+
```

**Recommended: B.** It is the most "Player's Handbook" of the three, keeps the choices always in view, and is one
layout for story and fight.

### Decision 8. Playing by keyboard

Today: number keys pick a choice, Enter throws a waiting die, Esc closes, Ctrl+J opens the journal, Ctrl+S saves.

- **A. Today's keys.**
- **B. Today's keys, and the whole board by keyboard.** Arrow keys move a cursor over the squares, Enter acts on the
  square under it, Tab steps through the tokens. A player never needs the mouse.
- **C. B, and the same for screen readers.** Every square and token announced. Compose's screen-reader support is good
  on macOS and Windows and limited on Linux, so this costs more and is uneven across systems.

**Recommended: B.** Screen-reader labels are still given to every control (see "Improvements" in the plan); full
announcements of the board can follow if wanted.

### Decision 9. Motion and dice

Today: pages fade, tokens walk, and a 3D d20 rolls on the map (`24`).

- **A. Quiet transitions and a flat animated die.** Scenes fade or turn like a page (about a quarter of a second),
  tokens slide, the die is a drawn d20 that spins and lands on its number. Cheap, smooth on every computer.
- **B. Rich: a 3D die and card flips.** Closest to today's die. Compose has no 3D, so the die is a pre-rendered
  animation or a separate 3D library: more weight and work.
- **C. No motion.** Fastest to build; feels flat, against the "UI direction".

**Recommended: A**, with an option to turn motion down for players who prefer it.

### Decision 10. Where the journal and sheets live

Today both are full-height drawers over the page (`11`, `12`) that dim the story and are mostly empty.

- **A. Drawers, as today, made better.** A narrower drawer that does not dim the story, sized to its content, with
  tabs for Story, Rolls and Leads, and the party's sheets as tabs; Ctrl+J and a key for the sheet.
- **B. A side rail always there.** A thin strip on the right with the party's portraits and HP; clicking one opens its
  sheet in the rail. Always in view, but it takes room from the two pages.
- **C. Full pages of the book.** The journal and the sheet are pages the player turns to, replacing the scene. Very
  bookish; the story is out of sight while reading them.

**Recommended: A**, with the party's HP kept in the top bar as today.

### Decision 11. Sound and narration

Today: ambience, music and effects (OGG, M4A, MP3 files), and narration that is either a recorded clip or made on the
device by a downloaded voice model.

- **A. Java's own audio, with small decoders written in Java; narration from recorded clips only.** The files play
  as they are, with no native parts, so it behaves the same on every system. Narration plays the clips an adventure
  ships (`narration/`). What the player loses against today: a scene without a clip is not read aloud (today the
  app reads it with the voice model), and the narrator picker offers only the voices clips were recorded in (the
  shipped clips are one voice, `af_heart`). No download, no voice model.
- **B. A, and narration made on the device too.** The voice model runs inside the app, as today. About 100 MB more
  (downloaded once), and one more native runtime to keep working on three systems.
- **C. No sound at first**, added later.

**Recommended: A.** Every shipped scene already has a recorded clip, and a book adventure gets its clips once, ahead
of time, from the narration tool. That tool is TypeScript today (`npm run narrate`) and goes with the old app
(#240), so with A a Kotlin narration tool is owed before then (the plan's section 4.3), or no new clips are made
after it.

### Decision 12. How D&D's views reach the UI

The sheet, the board, the shop, the treasure card and character creation are D&D's. The UI cannot read D&D's state
(already decided), so D&D describes them in generic terms and the UI draws them.

- **A. Generic views any system fills.** Sheets as sections of rows and tiles, the board as a grid of squares with
  tokens, walls and highlighted squares, creation as steps of cards: the same idea as today's TypeScript. The UI
  module never names D&D.
- **B. Generic views, but the board drawn by a D&D UI module.** The same as A, except that a separate D&D module draws
  the board, so it can show D&D-only things (cover, areas of spells) in its own way. One more module.

**Recommended: A.** D&D is the only system with a board; B can be done later if a second system ever needs a
different board.

### Decision 13. The board and the actions in a fight

Today the turn's actions hide behind three buttons (Attacks, Actions, Other, in `21`), and the hero's token opens a
menu on the map (`23`).

- **A. Today's grouped buttons**, tidied.
- **B. The full action list, numbered,** on the right page under whose turn it is, grouped by headings (Attacks,
  Actions, Move), with the same number keys as story choices. Clicking the map still moves and attacks; the token's
  menu stays.

```
  +-----------------------+------------------------+
  |   battle map          | Round 1 · Hollis's turn|
  |   (click a square to  | Move 30 ft left        |
  |    move, a foe to     | ATTACKS                |
  |    attack)            | 1 Longsword · Goblin 1 |
  |                       | 2 Shortbow  · Goblin 2 |
  |                       | ACTIONS                |
  |                       | 3 Second Wind  4 Dodge |
  |                       | 5 End your turn        |
  +-----------------------+------------------------+
```

- **C. An action bar under the map,** icons in a row, like many tactics games. Compact; needs an icon for every action.

**Recommended: B.** Everything the player can do is in view, and it works the same way as every other choice.

### Decision 14. Packaging and signing

- **A. The platform installers, built on each OS.** Compose's own packaging makes a DMG on macOS, an MSI on Windows
  and DEB and RPM packages on Linux, each built by CI on that OS. Free; no automatic updates.
- **B. A packaging service** (Hydraulic Conveyor) that builds all three from one machine and updates the app
  automatically. A paid tool, with a free licence offered to some open-source projects (to be checked before
  choosing it); one more tool.

**Recommended: A** now; B if automatic updates are wanted later.

**The one question that is truly the owner's:** whether to sign the app. Unsigned, macOS and Windows warn on first
launch ("unidentified developer"). Signing needs an Apple Developer account (99 USD a year) and a Windows code-signing
certificate, both in the owner's name.

## 2. How the project's rules apply to UI code

| Rule (`kotlin/CLAUDE.md`) | In the UI |
|---|---|
| 1 Hexagonal | `adapters/input/ui-compose` depends on `application` only, and calls use cases. It never imports `domain/run`, a rule system or another adapter; `tools/architecture`'s edge check enforces it. `app/desktop` is the only module that sees everything, and only wires. |
| 2 DDD | The UI holds no game state. Its screen states are plain immutable data classes built from a `Session`; a new session gives a new state. What the player has chosen goes through `AnswerDecision`, never into a field of the UI. |
| 3 Plugin pattern | The UI never names D&D or d6, in code or in tests. It draws the generic views of section 4.1; a D&D-only word appears only as text a rule system supplied. |
| 4 SRP | One screen, one state holder, one file each; a reusable piece (the top bar, a choice list, a card) is its own file. |
| 5 No over-engineering | A view member, a screen state field or a theme token exists only when a screen reads it. No component library "for later", no screen before its use cases. |
| 6 Meaningful tests | Behaviour tests drive the state holders and the screens (section 5.4); expected screens come from today's app (the reference set and the black-box `shown` goldens), never from the code under test. |
| 7 Port fidelity | What a screen lets the player do equals today's app; how it looks may improve (section 3), and each visible difference is recorded in the slice's section of this file. |
| 8 Idiomatic Kotlin | Sealed types for screens and events, `StateFlow` for state, no `Any`, no casts. |
| 9 Test layout | Unchanged: Given, When, Then, sentence names, fixtures in the domain's words (`aSessionAtTheRoad()`), hand-written fakes of `Session` and the use cases' ports. |
| 12 Closed sets are types | A screen, a drawer, a dice skin, a text size step: sealed types or enums, not strings. |
| Versions in the catalog | Compose Multiplatform, the Compose compiler plugin, Roborazzi and anything else enter `gradle/libs.versions.toml` in the slice that first needs them. |

## 3. Improvements we will make (no decision needed)

Plainly better than today, from the critique in [`ui-reference/README.md`](ui-reference/README.md); each lands in the
slice that builds its screen.

- **Choices stay in view.** The scene's picture never pushes the decision below the window (`09`, `41`, `49`, `51`).
- **Words for players, not developers.** No "Shipped (2)", no "plugin has changed since this save" in red for the whole
  session (`42`); a loaded save that is older than its content says so once, in plain words, and gets out of the way.
- **One creation design**, not two (`30` and `47`), with the step list on one line and the current pick in view.
- **Buttons look like buttons and line up**: the sheet's Print, Fill and Close (`11`); the menu's items are not dressed
  as story choices (`10`).
- **The safe choice is the prominent one** in a confirmation (`17`): "Keep playing" filled, "End the adventure" plain.
- **Feedback for every action**: saving shows a short toast (`16`), a level gained is a moment of its own (`49`), the
  death saves show their count (`45`).
- **Captions that match the moment**: the map's "Click a square to move" only when a move is offered (`20`, `45b`,
  `46`).
- **Rest only when one is offered**: the Rest button shows if and only if the session offers a rest (today it shows,
  greyed, on the creation screen, `05`). Whether D&D should offer a rest at full health in the first scene (`15`) is a
  rules question for the D&D track (4.3), not the UI's.
- **Drawers sized to their content**, not full-height panels with one line in them (`08`, `12`).
- **Cards show what a player chooses by**: an adventure's blurb, length and level on the menu (`01`); portraits where
  the content has them (`07`).
- **Every control is reachable by keyboard, has a visible focus ring and a screen-reader label, and meets WCAG AA
  contrast** (4.5:1 for text) against the parchment.
- **Autosave and manual saves look different** on the load screen, and Delete is not where the eye lands first (`28`).

## 4. What the UI needs from the core

The UI sees only `Session` and the use cases (#245). Today `Session` gives the core screen: `scene`, `told`,
`pending`, `ended`, `seed`, `inputs`, `adventure`, `answer`, `replayed`, `saved`. Everything else a screen shows needs
a new member or use case, added in the slice whose screen first reads it (rule 5). The black-box contract's `shown`
(`blackbox.md` 1.3) is the same data seen by a test: each member below names the `shown` field it fills, so the
black-box adapter and the UI read the same members and the `shown` goldens of the `dnd` cases check them.

### 4.1 New `Session` members

Story-side members are filled by `domain/run` and need no rule system. System-side members are filled through a new
typed driven port, `SystemView`, generic in the system's types it reads (the encounter among them, for the board's
map), held by `BoundTable` exactly as `SaveFormat` is and bound in the
composition root's one line per system. Its view types are plain data in a new `application` package, `shown`, with no
rule system's name in them. D&D implements it in a new driven adapter, `adapters/output/dnd-view` (depending on
`plugins/dnd` and `application`); d6 implements it beside `D6Files` and `D6Json` in `fixtures/system-d6-files`, saying
nothing, as today's d6 stub does.

| Member | What it is | Filled by | `shown` field (today's `SystemUi`) | First reader |
|---|---|---|---|---|
| `endsEarly: Set<Option.Id>` | story choices that end the adventure while another goes on | story (`wouldEnd`) | `endsEarly` | U2 |
| `ending: String?` | the ending's title | story, from the adventure's presentation (4.3) | `ending` | U2 |
| `picture: AssetPath?` | the scene's painting | story, presentation | not compared (art) | U2 |
| `story: List<String>` | every scene told since the run began, so the journal survives a load | story, folded from the log | not in `blackbox/1` (journal) | U4 |
| `leads: List<String>` | the clues revealed so far | story (`ClueRevealed`) | not in `blackbox/1` (journal) | U4 |
| `lines: List<Line>` | every line told since the last input: scenes and the system's events in words | story and `SystemView.line` (`describe`) | `log` | U7 |
| `choices: List<ChoiceGroup>` | the pending decision's options grouped under headings, each with its small print | `SystemView.choices` (`optionGroups`) | `details` | U7 |
| `party: List<Sheet>` | the player's sheet first, then the party's: summary, tags, sections of rows | `SystemView.party` (`sheets`) | `party` | U7 |
| `playerDied: Boolean` | the hero is dead, for the defeat's title | `SystemView.playerDied` | `playerDied` | U7 |
| `card: Card?` | a moment above the choices, such as treasure found | `SystemView.card` | `card` | U8 |
| `shop: Shop?` | a merchant in place of the choices | `SystemView.shop` | not in `blackbox/1` | U8 |
| `creation: Creation?` | a build step drawn as making a character | `SystemView.creation` | not in `blackbox/1` | U8 |
| `rolls: List<Roll>` | each roll for the journal's Rolls tab | `SystemView.roll` | not in `blackbox/1` | U8 |
| `combat: Combat?` | the turn order and, for a board, its grid, tokens, walls, light and which squares answer which option | `SystemView.combat` | `combat` | U9 |
| `cues: List<Cue>` | what the board animates since the last input: a walk, a roll, a hit | `SystemView.cue` | not compared (animation) | U9 |

Glossary terms (`SystemUi.terms`) are Later, with the library (U11).

### 4.2 Use cases and ports the UI needs

| Use case or port | What | Kind | First reader | Today |
|---|---|---|---|---|
| `ListAdventures` gives cards | each adventure's id, title, blurb, levels and cover, sorted by title | use case change | U1 | lists ids, sorted by id (slice 22's owed "by title") |
| `SettingsFor(adventure)` | the run's settings with their words: the system's difficulty, variant rules | use case, new | U1 | Later list, "session layer" |
| `ReadPicture(path)` over `PictureSource` | the bytes of a content picture: covers, scene art, portraits, tokens | use case and driven port, new; `adapters/output/content-yaml` implements the port | U1 | none |
| `RandomSeeds : SeedSource` | a fresh seed for each run a player starts | driven adapter, new, in `app/desktop` | U2 | Later list |
| `ListSaves`, `DeleteSave` | the save cards of every adventure, newest first; delete one | use cases, new; `SaveStore` gains `list` and `delete` | U3 | Later list |
| `Autosave` | keep the run under its adventure's autosave after each answer | use case, new | U3 | Later list |
| `RestartRun` | the same adventure and settings, a new seed | use case, new | U3 | Later list |
| a save's card | hero, level, HP, scene, difficulty, kind and time, written with the save so the list needs no replay | `SaveRun` writes it, 28's format holds it | U3 | Later list |
| `UndoAnswer` | Story difficulty's "undo your last choice" | use case, new; `Decision.revisable` | U8 | Later list |
| text answers (S8) | a typed character name | seam change, D26 | U8 | Later (S8) |
| `ReadSound(path)` and the narration index | ambience, music, effects and recorded narration clips | use case over `PictureSource`'s sibling, `SoundSource` | U5 | none |

Preferences that are not game state (volume, text size, dice skin, window size) are kept by the UI adapter itself in
Java's own preferences store (`java.util.prefs`), which works the same on every system. They never enter a save.

### 4.3 What the engine and D&D plans are asked to change

- **Slice 26 keeps what only the UI reads instead of dropping it**: the adventure's `title`, `blurb`, `levels`,
  `ambience`, `art`; each scene's `art` and title; NPC names; clock labels. They go into an adventure's
  presentation, held beside the `Table` by the content adapter, not into the story's domain model (no rule reads
  them). Doing it in 26 avoids a second pass over the same files. If 26 has already landed, U1 adds it.
- **Slice 28's format holds a save's card** (4.2), so U3 can list saves without resuming each one.
- **The composition root's one line per system takes a `SystemView`** beside its files and JSON seams (31 for d6,
  with d6's silent view; the D&D root for D&D).
- **A rest on offer at full health** (`15`): today D&D offers one in the first scene; whether it should is the D&D
  track's call, as a recorded deliberate difference if it changes.
- **A Kotlin narration tool**, if decision 11 is A: it makes an adventure's recorded clips ahead of time, as
  `npm run narrate` does today, before the old app is deleted (#240). The Later list's "Tooling" holds it.
- **The D&D track owes three things the UI needs and no plan names yet**: `DndJson`, the D&D `SystemJson` (without it
  a D&D adventure cannot be saved); `adapters/output/dnd-view`, the D&D `SystemView`; and the D&D composition root's
  line. They are D&D's because they read D&D's state.

## 5. Modules and how the code is built

### 5.1 Modules

| Module | Kind | Depends on | Holds |
|---|---|---|---|
| `adapters/input/ui-compose` | driving adapter | `application` | the theme, the screens, their state holders, the board renderer; Compose Multiplatform, desktop (JVM) target |
| `app/desktop` | composition root and app | everything it wires | `main`: the window, the content roots, the systems' lines, `RandomSeeds`, the file save store; packaging |
| `adapters/output/dnd-view` | driven adapter | `plugins/dnd`, `application` | `DndView : SystemView` (D&D track) |
| `fixtures/system-d6-files` | test rule system's adapters | as planned | `D6View : SystemView` beside `D6Files` and `D6Json` |

### 5.2 Inside `ui-compose`

Packages by what the player sees (rule 11): `look` (theme: colours, the Solbera fonts, shapes, the leather bar),
`frame` (the window's top bar, notices, drawers, the screen stack), `shelf` (menu and setup), `table` (the game
screen: scene, choices, confirmations, the ending), `making` (character creation), `sheet`, `journal`, `board`,
`saves`, `sound`. Each screen has a state (`data class …Screen`), a holder (`class …Holder`) that calls use cases off
the UI thread and publishes the state as a `StateFlow`, and a composable that draws the state and sends events up.

### 5.3 The look

`app/desktop/style.css` is ported into one theme, not copied rule by rule:

- **Colours**: `style.css`'s custom properties (`--bg`, `--panel`, `--ink`, `--muted`, `--line`, `--edge`, `--accent`,
  `--leather` and the rest) as named theme colours; each text and background pair checked for AA contrast.
- **Fonts**: the Solbera fonts in `app/desktop/fonts/` (Bookinsanity for text, Mr Eaves Small Caps for headings,
  Nodesto Caps Condensed for titles, Scaly Sans and Scaly Sans Caps for the interface), moved under the new module's resources with their CC BY-SA licence and
  credited in the app's About panel, as today.
- **The leather top bar**, the parchment gradient, the gold rules under headings, the drop cap.
- **Material 3 underneath** (decision 5): its components restyled with these tokens, ripple off.

### 5.4 Testing, so a validator can judge a slice without the owner

- **State holders**: plain JVM tests with hand-written fakes of the use cases' ports and of `Session` (rule 9). A
  holder test checks what state follows an event: answering a choice, a refusal, a load.
- **Screens**: Compose UI tests (`runComposeUiTest`, desktop) that click and type as a player would and check what the
  screen then shows, by text and by semantics (role, label, focus), never by pixel.
- **Screenshot tests**: Roborazzi on desktop renders each screen in its states at 1280 by 800 (and the narrow layout)
  and compares with a committed image. Baselines are made by CI on Linux only, as `visual.e2e.ts` does today; a
  slice that changes a screen on purpose commits the new images from the failed job's artifact after looking at each.
- **Parity data**: the view data of D&D's screens is checked against today's app by the black-box `shown` goldens
  (`kotlin/testing/blackbox/cases/dnd`) and, for what `blackbox/1` does not hold (sheets in full, creation, shop,
  board), against fixtures recorded once from the old app's `SystemUi` for the shipped adventures.
- **The validator** gets the code, these rules and the screenshots, plants its own defects in holders and screens,
  and reports PASS or FAIL as for engine slices.

### 5.5 Versions

Checked against Maven Central on 2026-12-06: Compose Multiplatform `1.13.0`, the Compose compiler plugin at the
Kotlin version (`2.5.0`, published), Roborazzi desktop `1.81.0`. U0's first act is to build that pair with the
repository's Kotlin and JDK 21; if they do not build together, U0 records the versions that do. No navigation or
view-model library (decisions 3 and 4).

## 6. The slices

The critical path is: the look first (U0, now), a d6 adventure playable in a window as soon as content can be read
and a table can be built (U1 after engine slice 27; U2 after 29, since a `BoundTable` cannot be made without a
`SaveFormat`, and the only one today is a test fake), the saves screens right after (U3), the rest of the shell (U4 to U6), then D&D:
its views drawn against recorded data while the D&D track finishes (U7 to U9), wired to the real D&D game when D13 to
D30 and the D&D adapters land (U10), and the book features last (U11, U12).

```
 this Mac:  U0 ─┬─ (26 ‖ 28) ─ 27 ─ U1 ─ 29 ─ U2* ─ U3 ─ U4 ─ U5 ─ U6 ─ (30, 31) ─ U7 ─┬─ U8 ─┬─ U10** ─ U11 ─ U12
                │                                                                     └─ U9 ─┘    ^
 D&D Mac:       └ D13 … D30, D29's file adapter, DndJson, dnd-view, D&D root ──────────────────────────┘
 *  first playable window (d6)
 ** parity with today's app for the shipped adventures
```

Each slice ends as any slice does (`kotlin/CLAUDE.md`, "How a slice is done"), and sends the owner its screenshots:
each new or changed screen beside its reference in `ui-reference/`, at 1280 by 800, rendered by the screenshot tests.

| # | Slice | Needs | Can start | Mac | Owner gets |
|---|---|---|---|---|---|
| U0 | The look and the frame | nothing new | **now** | this | screenshots |
| U1 | Menu and setup | 26, 27; `ListAdventures` cards, `SettingsFor`, `ReadPicture` | after 27 | this | screenshots |
| U2 | The game screen: a d6 adventure in a window | U1, 28, 29; `endsEarly`, `ending`, `picture`; `RandomSeeds`; `app/desktop` | after U1 and 29 | this | **a build to play** |
| U3 | Saves | U2; `ListSaves`, `DeleteSave`, `Autosave`, `RestartRun`, save cards | after U2 | this | a build |
| U4 | The journal, notices and errors | U2; `story`, `leads` | after U2 | this | screenshots |
| U5 | Sound and preferences | U2; `ReadSound`, the narration index | after U2 | this | a build |
| U6 | Installers for three systems | U2 | after U2 | this | installers |
| U7 | The shown seam | 31; `SystemView`, `lines`, `choices`, `party`, `playerDied`; the black-box adapter's `shown` | after 31 | this | screenshots |
| U8 | D&D's screens against recorded data | U7; `card`, `shop`, `creation`, `rolls`, `UndoAnswer` | after U7 | this | screenshots |
| U9 | The board against recorded data | U7; `combat`, `cues` | after U7 | this | screenshots |
| U10 | D&D in the window | U8, U9; D13 to D30, D29's file adapter, `DndJson`, `dnd-view`, the D&D root | when the D&D track lands them | both | **a build at parity** |
| U11 | Library, store, content folder, printing | U10; book kinds (D&D track, Later) | after U10 | this | a build |
| U12 | Parity sweep and the gate | U10, U11 | last | this | the full before and after set |

### U0. The look and the frame

- **Scope**: the `adapters/input/ui-compose` module, Compose in the catalog; the theme (5.3); the frame: the leather
  top bar with text size, the screen stack (decision 4), a drawer and a confirmation component; the state-holder
  pattern; Compose UI tests and the Roborazzi pipeline with Linux CI baselines. The one screen is the menu's shelf,
  drawn from `ListAdventures` with a fake `ContentSource` in tests (ids only until U1).
- **Not**: `app/desktop` (nothing to wire before 26 to 29: content, and a save format to build a table with; no
  throwaway root).
- **Owner gets**: the menu and the frame rendered, beside `01-menu`; the colour and type sheet (one picture of every
  colour, font and heading style).
- **Owner's question**: none, beyond decisions 1 to 5.

### U1. Menu and setup

- **Scope**: the shelf with adventure cards (title, blurb, levels, cover), the filter shown only with more than a
  handful of adventures; the setup screen with the run's settings from `SettingsFor` (d6 offers none; the screen then
  shows the adventure and Begin). The content changes of 4.3 if 26 has landed without them.
- **Before**: `01`, `02`, `03`, `04`, `52`.
- **Owner's question**: none.

### U2. The game screen: a d6 adventure in a window

- **Needs 29**: the composition root's d6 line builds each table with `JsonSaveFormat(D6Json)`; no stand-in format
  is made for the window.
- **Scope**: `app/desktop` with `main`, a window (decision 6) and the composition root for d6 (the d6 fixture packs
  as content until the packs' home is settled, 14.7 question 4); the game screen in the chosen layout (decision 7):
  the scene's painting, its text, what was told, the choices by click and number key, a refused answer said in plain
  words; the early-ending confirmation; the ending screen with Play again. After a load the scene itself is shown,
  since `told` is then empty (slice 23's owed note).
- **Before**: `09`, `17`, `33`, `48`.
- **Owner gets**: **the first build to play**, d6 `goblin-ambush` and `haunted-house` from start to ending.
- **Owner's question**: "does reading and choosing feel right?" (answers go to U4's polish, not to code).

### U3. Saves

- **Scope**: save (with a toast), load, Continue on the menu, the load screen with cards, delete with a second press,
  autosave after each answer, restart; a save older than its content says so once.
- **Before**: `16`, `27`, `28`, `39`, `42`.
- **Owner gets**: a build that keeps runs across restarts.

### U4. The journal, notices and errors

- **Scope**: the journal drawer (decision 10) with Story and Leads; the notice line for errors the player can act on
  (content that cannot be read, a save that cannot be loaded), in plain words with details folded.
- **Before**: `12`, `12-journal-leads`.

### U5. Sound and preferences

- **Scope**: ambience per adventure, music, effects, recorded narration (decision 11); the Sound panel; the
  preferences store (4.2).
- **Before**: `13`.

### U6. Installers for three systems

- **Scope**: Compose's packaging (decision 14) on a CI matrix of macOS, Windows and Linux runners (hosted only), on
  tags and on demand; the app's icon and name; signing only if the owner says so.
- **Owner gets**: an installer for each system.
- **Owner's question**: the signing question of decision 14.

### U7. The shown seam

- **Scope**: `SystemView` and the `application.shown` types for `lines`, `choices`, `party`, `playerDied`; d6's silent
  view; the composition root's line takes it; the black-box adapter fills `shown`'s `log`, `details`, `party` and
  `playerDied` from them; the game screen draws the log lines and grouped choices; the sheet drawer for a d6 run is
  empty and hidden.
- **Hot spots**: `Session`, `BoundTable`, the composition root, shared with the D&D Mac: announce the claim (7.2 of
  `architecture.md`).
- **Owner gets**: screenshots of the game screen with log lines and grouped choices from a fake.

### U8. D&D's screens against recorded data

- **Scope**: the sheet drawer (rows, tiles, marks; party tabs; stow and equip as answers), character creation (ways
  in, ready heroes, the question, build steps with the hero card, steppers, review, name), the treasure card, the
  shop, the camp and rests, level-up, the Rolls tab, undo for Story difficulty. Each drawn from view data recorded
  from the old app for `goblin-ambush`, as test fixtures.
- **Before**: `05` to `08`, `11`, `12-journal-rolls`, `15`, `30` to `32`, `40`, `41`, `43`, `49`, `50`, `51`.
- **Owner's question**: none beyond decision 10.

### U9. The board against recorded data

- **Scope**: the battle map or bare grid, tokens with initials or pictures, lit squares and risky squares, walls and
  terrain, the turn order, moving by click and by drag, the token's menu, acting on a foe, the die (decision 9),
  cues played in order and skippable, the actions beside the map (decision 13), the keyboard cursor (decision 8),
  zoom and fit, the foe's first sight.
- **Before**: `19` to `26`, `44` to `46b`.
- **Owner's question**: none beyond decisions 9 and 13.

### U10. D&D in the window

- **Scope**: the D&D composition root line (`DndFiles`, `JsonSaveFormat(DndJson)`, `DndView`), the shipped
  `plugins/` as content, `goblin-ambush` and `haunted-house` played end to end in the window; every recorded fixture
  of U8 and U9 checked against the live view data; the `dnd` black-box cases' `shown` compared.
- **Owner gets**: **a build at parity with today's app** for the shipped adventures; the owner then plays their own
  book adventures with it, from the main checkout, as today.

### U11. Library, store, content folder, printing

- **Scope**: the books' library and glossary links in scene text; Open content folder and Install from a zip; the
  Store (GitHub repositories, a token in the OS keychain, through a library that works on all three systems);
  printing a sheet and filling the official PDF. They need book content kinds that the D&D track or the Later list
  model, so their exact scope is fixed when U10 lands.
- **Before**: none captured (they need `books/` or the desktop shell); the slice captures today's from the main
  checkout first, without committing any book text.

### U12. Parity sweep and the gate

- **Scope**: every reference screen mapped to its Kotlin screen in a table in this file; the black-box gate's `shown`
  comparison green; what is left for deleting the old app (#240) listed.
- **Owner gets**: the whole before and after set in one page.

## 7. Ownership and parallel work

- **This Mac** runs the engine slices 26 to 31 and the U slices in the order of the diagram: U0 now; 28 beside 26
  (28 needs only 23), then 27 and 29, so the first playable build (U2) comes right after 29. 30 and 31 can follow the
  shell slices, since no screen needs the bot.
- **The D&D Mac** runs D13 to D30 and owes `DndJson`, `adapters/output/dnd-view` and the D&D root (4.3). It can build
  `dnd-view` member by member as U7 to U9 define the `shown` types, against the recorded fixtures.
- **Shared hot spots**: `Session` and `BoundTable` (U7, U8, U9 and the D&D Mac), the composition roots, `kotlin/CLAUDE.md`
  and `architecture.md`. A slice that edits one claims it as `architecture.md` 7.2 says.

## 8. Proposed rules for `kotlin/CLAUDE.md` (UI code)

Proposed, not yet in `kotlin/CLAUDE.md`; added by U0 once the owner has answered decisions 1 to 5.

> ### UI code
>
> - `adapters/input/ui-compose` calls use cases and reads `Session`, nothing else of the core. No rule, no
>   calculation, no game state in it: a number on screen is one the core gave.
> - Every player action is an answer to the pending decision, through `AnswerDecision`. Preferences that are not
>   game state (sound, text size, window) are the only state the UI keeps, and never enter a save.
> - The UI never names a rule system. A view member it reads is generic, and added to `Session` with its first
>   screen.
> - One screen: one immutable state class, one holder that calls use cases off the UI thread and publishes the state
>   as a `StateFlow`, one composable that draws the state and sends events up. Composables hold no logic beyond
>   layout.
> - Colours, fonts, sizes and shapes come from the theme in `look`, never as literals in a screen.
> - Every control is reachable by keyboard in a sensible order, has a screen-reader label and a visible focus ring,
>   and text meets WCAG AA contrast.
> - Tests: holder tests and Compose UI tests by rule 9, with hand-written fakes of `Session` and the ports; a
>   screenshot test for each screen state a slice builds. Screenshot baselines come from Linux CI only.
> - A UI slice sends the owner each new or changed screen beside its reference in `docs/ui-reference/`.
> - Nothing depends on one OS: no system voices, no native-only API without an equivalent on the other two.

## 9. Tracker body for #239

To paste over the issue's body:

```markdown
Tracks the player-facing half of the Kotlin rewrite: a Compose Multiplatform desktop app that replaces the Vite UI
and the Tauri shell. Plan: `kotlin/docs/ui-slices.md`; owner decisions: `kotlin/docs/ui-decisions.md`; today's
screens with a critique: `kotlin/docs/ui-reference/`.

- [x] Plan the UI slices against the application layer's use cases
- [ ] Owner answers decisions 1 to 14 (`ui-decisions.md`)
- [ ] U0 The look and the frame (can start now)
- [ ] U1 Menu and setup (after engine slices 26, 27)
- [ ] U2 The game screen: a d6 adventure in a window — first playable build (after 28, 29: a table needs a save format)
- [ ] U3 Saves: save, load, continue, autosave, delete, restart
- [ ] U4 The journal, notices and errors
- [ ] U5 Sound, narration clips and preferences
- [ ] U6 Installers for macOS, Windows and Linux
- [ ] U7 The shown seam: `SystemView`, log lines, grouped choices, sheets (after 31)
- [ ] U8 D&D's screens against recorded data: sheets, creation, card, shop, camp, level-up, rolls
- [ ] U9 The board against recorded data: map, tokens, move by click or drag, actions, die, keyboard
- [ ] U10 D&D in the window — parity with today's app (needs D13–D30, D29's file adapter, `DndJson`, `dnd-view`, the D&D root)
- [ ] U11 Library, store, content folder, printing
- [ ] U12 Parity sweep and the black-box gate

Owed by other tracks: slice 26 keeps the keys only the UI reads (title, blurb, art, ambience, scene titles); slice 28's
format holds a save's card, and runs beside 26 so the first playable build comes right after 29; the D&D track owes
`DndJson`, `adapters/output/dnd-view` and the D&D composition root; a Kotlin narration tool is owed before #240 if
narration stays clip-only.

Constraints carried over from the current app: it must not depend on any one OS; the look stays a Player's Handbook
page (parchment, the Solbera fonts, a leather top bar), improved where today's screens are weak; every player action
goes through decisions and events, never hidden UI state. Each UI slice ships with screenshots of the screens it
builds or changes, beside today's.
```
