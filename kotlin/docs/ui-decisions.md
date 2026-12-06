# Re-roll in Kotlin: UI decisions for the owner

Section 1 of [`ui-slices.md`](ui-slices.md), the UI plan, on its own so it can be read in one sitting.

Each block below is one choice for the owner: what is being decided, two or three options in plain words, and a
recommendation. They are ordered by how early each one blocks work. Answer with a letter each (or "recommended").
The first slice, U0, needs decisions 1 to 5; each later one is needed only by the slice named beside it.
Improvements that are plainly better and not a matter of taste need no answer: they are listed in section 3 of
[`ui-slices.md`](ui-slices.md).

The screens of today's app, with a critique of each, are in [`ui-reference/`](ui-reference/README.md). Today's app is
the list of what each screen must let the player do, not a look to copy: where a screen can be better, the Kotlin
one will be.

## Already decided (project rules, no options)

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

## Answer sheet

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

## Decision 1. The UI toolkit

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

## Decision 2. How UI slices are checked

The owner wants to see screens, not read code. Something must check each slice before the owner does.

- **A. Behaviour tests and screenshot tests.** Tests drive each screen (click a choice, press a key) against a fake
  game and check what happens; screenshot tests render each screen and compare it with a committed picture, so a
  change to a screen shows up as a picture diff. Baselines are made on Linux in CI only (fonts render differently per
  OS), as today's `visual.e2e.ts` does. A validator agent judges a slice from these, and the owner gets the pictures.
- **B. Behaviour tests only.** Cheaper, but a broken layout passes.
- **C. By hand.** The owner becomes the test suite.

**Recommended: A.**

## Decision 3. How a screen holds its state

The pattern every screen follows. It decides how easy screens are to test and change.

- **A. One state a screen, events up.** Each screen has one plain, unchangeable description of what it shows (the
  scene text, the choices, what is open). A small holder for each screen calls the use cases and publishes a new
  description after each one; the screen draws the description and sends the player's actions back up. This is
  what Android and Compose recommend ("unidirectional data flow").
- **B. Each widget asks the game itself.** Less code at first; logic spreads into the drawing code, and screens can't
  be tested without the whole game.
- **C. A reducer framework** (MVI libraries). The same idea as A with more ceremony and a dependency.

**Recommended: A.**

## Decision 4. Moving between screens

The game has about seven screens (menu, setup, creation, game, load, ending, settings) and a few drawers.

- **A. Our own small stack.** A short list of screens, the current one on top; Back or Esc goes down one. A sealed
  Kotlin type, no library.
- **B. Compose's navigation library.** Built for apps with many screens, deep links and back stacks per tab; more
  than a game needs.
- **C. A third-party library** (Voyager, Decompose). Same as B, plus a dependency outside JetBrains.

**Recommended: A.** It is the smallest thing that does the job, and nothing is ruled out later.

## Decision 5. Building the look

How the parchment, the Solbera fonts and the leather bar become Kotlin.

- **A. Material underneath, parchment on top.** Compose's ready-made buttons, dialogs, text fields and focus handling,
  with our colours, fonts and shapes in place of Material's. Keyboard focus, screen readers and text fields come for
  free. Some Material habits (the ripple on press) are turned off.
- **B. Our own widgets from scratch.** Total control, but every button, dialog and text field, with its focus and
  accessibility, is ours to write and maintain.

**Recommended: A.** It looks the same to the player and is much less to maintain.

## Decision 6. The window

- **A. One layout that scales.** Designed for one size and zoomed to fit. Simple; looks blurry or tiny on unusual
  screens.
- **B. Resizable, with a wide and a narrow layout.** A wide window shows the two-page layout (decision 7); below about
  1000 pixels wide it folds to one column. A minimum of about 800 by 600. Text size can be raised and lowered, as
  today.
- **C. Full screen first**, like a console game, with a window as an option.

**Recommended: B**, starting windowed at 1280 by 800, remembering the last size.

## Decision 7. The game screen's layout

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

## Decision 8. Playing by keyboard

Today: number keys pick a choice, Enter throws a waiting die, Esc closes, Ctrl+J opens the journal, Ctrl+S saves.

- **A. Today's keys.**
- **B. Today's keys, and the whole board by keyboard.** Arrow keys move a cursor over the squares, Enter acts on the
  square under it, Tab steps through the tokens. A player never needs the mouse.
- **C. B, and the same for screen readers.** Every square and token announced. Compose's screen-reader support is good
  on macOS and Windows and limited on Linux, so this costs more and is uneven across systems.

**Recommended: B.** Screen-reader labels are still given to every control (see "Improvements" in the plan); full
announcements of the board can follow if wanted.

## Decision 9. Motion and dice

Today: pages fade, tokens walk, and a 3D d20 rolls on the map (`24`).

- **A. Quiet transitions and a flat animated die.** Scenes fade or turn like a page (about a quarter of a second),
  tokens slide, the die is a drawn d20 that spins and lands on its number. Cheap, smooth on every computer.
- **B. Rich: a 3D die and card flips.** Closest to today's die. Compose has no 3D, so the die is a pre-rendered
  animation or a separate 3D library: more weight and work.
- **C. No motion.** Fastest to build; feels flat, against the "UI direction".

**Recommended: A**, with an option to turn motion down for players who prefer it.

## Decision 10. Where the journal and sheets live

Today both are full-height drawers over the page (`11`, `12`) that dim the story and are mostly empty.

- **A. Drawers, as today, made better.** A narrower drawer that does not dim the story, sized to its content, with
  tabs for Story, Rolls and Leads, and the party's sheets as tabs; Ctrl+J and a key for the sheet.
- **B. A side rail always there.** A thin strip on the right with the party's portraits and HP; clicking one opens its
  sheet in the rail. Always in view, but it takes room from the two pages.
- **C. Full pages of the book.** The journal and the sheet are pages the player turns to, replacing the scene. Very
  bookish; the story is out of sight while reading them.

**Recommended: A**, with the party's HP kept in the top bar as today.

## Decision 11. Sound and narration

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

## Decision 12. How D&D's views reach the UI

The sheet, the board, the shop, the treasure card and character creation are D&D's. The UI cannot read D&D's state
(already decided), so D&D describes them in generic terms and the UI draws them.

- **A. Generic views any system fills.** Sheets as sections of rows and tiles, the board as a grid of squares with
  tokens, walls and highlighted squares, creation as steps of cards: the same idea as today's TypeScript. The UI
  module never names D&D.
- **B. Generic views, but the board drawn by a D&D UI module.** The same as A, except that a separate D&D module draws
  the board, so it can show D&D-only things (cover, areas of spells) in its own way. One more module.

**Recommended: A.** D&D is the only system with a board; B can be done later if a second system ever needs a
different board.

## Decision 13. The board and the actions in a fight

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

## Decision 14. Packaging and signing

- **A. The platform installers, built on each OS.** Compose's own packaging makes a DMG on macOS, an MSI on Windows
  and DEB and RPM packages on Linux, each built by CI on that OS. Free; no automatic updates.
- **B. A packaging service** (Hydraulic Conveyor) that builds all three from one machine and updates the app
  automatically. A paid tool, with a free licence offered to some open-source projects (to be checked before
  choosing it); one more tool.

**Recommended: A** now; B if automatic updates are wanted later.

**The one question that is truly the owner's:** whether to sign the app. Unsigned, macOS and Windows warn on first
launch ("unidentified developer"). Signing needs an Apple Developer account (99 USD a year) and a Windows code-signing
certificate, both in the owner's name.
