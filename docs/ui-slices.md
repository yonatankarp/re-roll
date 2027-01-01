# Re-roll in Kotlin: the UI track

The plan for the player-facing half of the Kotlin game (issue
[#239](https://github.com/yonatankarp/re-roll/issues/239)): a Compose Multiplatform app, reaching a window the owner
can play as early as the engine allows, and then parity with the reference screens, screen by screen. It targets desktop first and is mobile compatible from the start: the screens are shared code
with a phone layout and touch input, so a port to Android and iOS after the desktop release adds platforms without
moving code (section 1, "Already decided", and section 4.4).

How to read it:

- **The owner** answered the decisions in section 1 on 2026-12-07 (also on their own in
  [`ui-decisions.md`](ui-decisions.md)) and, per slice, looks at the before and after pictures named in section 6.
  The two spikes that followed are done and decided: the die trial (decision 9, our own Compose die) and U5's audio
  spike (decision 11, re-decided: our own sound port with each platform's Opus decoder). Nothing else here asks
  anything of the owner.
- **The reference screens** are in [`ui-reference/`](ui-reference/README.md): every screen captured, with what the player can do
  there and a critique. They are the list of what each screen must let the player do. They are not the look to copy:
  where a screen can be better, the Kotlin one will be (section 3).
- **Implementers and validators** read sections 2 and 4 to 8. A UI slice follows `CLAUDE.md` like any other,
  plus the UI rules proposed in section 8.

The module paths follow the coming restructure: driving adapters under `adapters/input/`, driven ones under
`adapters/output/`, use-case interfaces under `application/port/input/`, test-only rule systems under
`fixtures/`. Where the restructure has not landed when a slice starts, the slice uses today's paths and the
restructure moves it.

## 1. Decisions for the owner

Each block below is one choice for the owner: what is being decided, two or three options in plain words, and a
recommendation. They are ordered by how early each one blocks work. Answer with a letter each (or "recommended").
All fifteen are answered (the owner, 2026-12-07), so U0, which needed decisions 1 to 5 and 15, can start. Three
answers left work before their slice builds: a spike for 9 and for 11, both done and decided (the die is our own
Compose die; sound is our own port, decision 11 re-decided), and the updater's design for 14 (U6).
Improvements that are plainly better and not a matter of taste need no answer: they are listed in section 3 of
[`ui-slices.md`](ui-slices.md).

Every decision was weighed again for phones and tablets (the "mobile compatible" rule below). Each one ends with a
**Mobile** line that says what that changed, or that nothing did. Where a recommendation moved, the line says so.

The reference screens, with a critique of each, are in [`ui-reference/`](ui-reference/README.md). They are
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
- **No dependence on one OS.** macOS, Windows and Linux now, Android and iOS later, with the same features.
- **Desktop first, mobile compatible from the start.** The first release is for desktop computers. A port to phones
  and tablets (Android and iOS, by touch) follows a successful desktop release, and nothing built now may block it.
  Concretely:
  - **Shared code.** The screens are written once, in Compose Multiplatform's common code, which uses no desktop-only
    API (no desktop windows, no Java sound, files or preferences). Only the desktop app's own module holds desktop
    code.
  - **A phone layout for every screen.** Each screen has a narrow layout for a phone held upright, not only a wide one
    for a desktop window (decision 6).
  - **Touch is first-class.** Everything is done by tap and drag. Every touch target is at least 48dp (about a
    fingertip; a dp is a size that looks the same on every screen). Nothing is reachable only by hover, right-click
    or a key. The keyboard stays, as an addition for desktop players.
  - **Sound, files and settings** go through multiplatform libraries or through Kotlin's `expect`/`actual` (one
    shared question, one answer per platform), never straight to a desktop API.
  - **Desktop-only work stays desktop-only.** Installers and signing are for desktop now; phone app stores are a
    separate decision when the port starts.
- **The direction in the root `CLAUDE.md`, "UI direction", stays** unless the owner changes it: it feels like playing
  D&D, a Player's Handbook page (parchment, the Solbera fonts, a leather top bar), only what the moment needs, the
  rest in drawers or tabs, transitions, acting on the map by click, tap or drag, the option list kept for the keyboard.

### Answer sheet

| # | Decision | Options | Recommended | Needed by |
|---|---|---|---|---|
| 1 | The UI toolkit | A Compose Multiplatform · B a web page in a window · C JavaFX | **Decided: A** (owner, 2026-12-07) | U0 |
| 2 | How UI slices are checked | A behaviour tests and screenshot tests · B behaviour tests only · C by hand | **Decided: A** (owner, 2026-12-07) | U0 |
| 3 | How a screen holds its state | A one state a screen, events up · B each widget asks the game · C a reducer framework | **Decided: A** (owner, 2026-12-07) | U0 |
| 4 | Moving between screens | A our own small stack · B Compose's navigation library · C a third-party library | **Decided: B** (owner, 2026-12-07) | U0 |
| 5 | Building the look | A Material underneath, parchment on top · B our own widgets from scratch | **Decided: A** (owner, 2026-12-07) | U0 |
| 6 | Screen sizes | A one layout that scales · B a layout for each width: phone, tablet, desktop · C full screen first | **Decided: B** (owner, 2026-12-07) | U1 |
| 7 | The game screen's layout | A a single column · B an open book, two pages (one on a phone) · C a stage with a dock below | **Decided: B** (owner, 2026-12-07) | U2 |
| 8 | Playing by keyboard | A the reference keys · B the reference keys and the whole board by keyboard · C B and screen-reader parity | **Decided: B** (owner, 2026-12-07) | U2, U9 |
| 9 | Motion and dice | A quiet transitions, a flat animated die · B rich, a 3D die · C no motion | **Decided: B**, the die our own Compose die after the trial (owner, 2026-12-07) | U2, U9 |
| 10 | Where the journal and sheets live | A drawers (sheets from below on a phone), made better · B a side rail always there · C full pages of a book | **Decided: A** (owner, 2026-12-07) | U4, U8 |
| 11 | Sound and narration | A our own sound port, clips only · B a multiplatform audio library, clips only · C A and narration made on the device · D no sound at first | **Re-decided: A**, Ogg Opus decoded by each platform (after U5's spike; was B) | U5 |
| 12 | How D&D's views reach the UI | A generic views any system fills · B generic views, the board drawn by a D&D UI module | **Decided: A** (owner, 2026-12-07) | U7 |
| 13 | The board and the actions in a fight | A grouped buttons · B the full action list, numbered · C an action bar under the map | **Decided: B** (owner, 2026-12-07) | U9 |
| 14 | Packaging and signing | A the desktop installers, built on each OS · B a packaging service that cross-builds and updates | **Decided: A** (owner, 2026-12-07) | U6 |
| 15 | Checking for desktop-only code | A an Android build from U0, compile only · B Android and iOS builds from U0 · C desktop only until the port | **Decided: A** (owner, 2026-12-07) | U0 |

### Decision 1. The UI toolkit

**Decided: A** (the owner, 2026-12-07). Compose Multiplatform, desktop first.

What we build the screens with. The Kotlin rewrite's `CLAUDE.md` already names Compose Multiplatform; this confirms
it.

- **A. Compose Multiplatform, desktop first.** Kotlin all the way down, the same language as the game, one build. A
  real desktop window on macOS, Windows and Linux. Everything is drawn by us, so the parchment look is fully ours.
  The same screens run on Android, where Compose is Google's own toolkit, and on iOS, which JetBrains declared stable
  in Compose Multiplatform 1.8.0 (May 2025). Costs: the look is drawn by hand; the desktop app ships its own
  Java runtime (about 80 to 120 MB). Phones need no Java runtime from us.
- **B. Keep a web page in a window** (HTML and CSS in an embedded browser). Reuses a web look, but keeps
  two languages (Kotlin for the game, JavaScript or Kotlin compiled to it for the page) and a bridge between
  them, plus a browser engine bundled or one per OS. If the game itself were later run inside the page, its file
  reads would have to become asynchronous, a large change to the core. On phones the page would sit in each phone's
  web view, as Tauri 2 does it, and the bridge would have to be built and kept on every platform.
- **C. JavaFX.** A mature Java desktop toolkit, but its look is old-fashioned to restyle, and it is not Kotlin-first.
  It reaches phones only through a third-party toolchain (Gluon), not a route Google or Apple support.

**Recommended: A.** One language, one build, no browser, and the look is entirely in our hands.

**Mobile:** makes A stronger. It is the only option whose same screens run on phones without a second toolkit or a
bridge. Recommendation unchanged.

### Decision 2. How UI slices are checked

**Decided: A** (the owner, 2026-12-07). Behaviour tests and screenshot tests, each screen at a desktop and at a phone
size.

The owner wants to see screens, not read code. Something must check each slice before the owner does.

- **A. Behaviour tests and screenshot tests.** Tests drive each screen (click or tap a choice, press a key) against a
  fake game and check what happens; screenshot tests render each screen and compare it with a committed picture, so
  a change to a screen shows up as a picture diff. Each screen is rendered at a desktop size and at a phone size, on
  the desktop, with no phone or emulator needed. Baselines are made on Linux in CI only (fonts render differently per
  OS). A validator agent judges a slice from these, and the owner gets the pictures.
  Costs: twice the pictures to look at and keep.
- **B. Behaviour tests only.** Cheaper, but a broken layout passes, and a phone layout nobody looks at breaks first.
- **C. By hand.** The owner becomes the test suite.

**Recommended: A.**

**Mobile:** each screen gets a phone-size picture beside its desktop one. Recommendation unchanged.

### Decision 3. How a screen holds its state

**Decided: A** (the owner, 2026-12-07). One state a screen, events up.

The pattern every screen follows. It decides how easy screens are to test and change.

- **A. One state a screen, events up.** Each screen has one plain, unchangeable description of what it shows (the
  scene text, the choices, what is open). A small holder for each screen calls the use cases and publishes a new
  description after each one; the screen draws the description and sends the player's actions back up. This is
  what Android and Compose recommend ("unidirectional data flow").
- **B. Each widget asks the game itself.** Less code at first; logic spreads into the drawing code, and screens can't
  be tested without the whole game.
- **C. A reducer framework** (MVI libraries). The same idea as A with more ceremony and a dependency.

**Recommended: A.**

**Mobile:** unchanged. A phone may close the app in the background or rebuild a screen when it is turned. With A
that loses nothing: the game lives in the session and the autosave (U3), so a holder is simply rebuilt from them.

### Decision 4. Moving between screens

**Decided: B, Compose's navigation library** (the owner, 2026-12-07). The owner's reason: it is more extensible, and
it uses features the platform already has. What follows from it:

- JetBrains' multiplatform navigation artifact goes in the version catalog.
- It turns each platform's back gesture into "go back", so the game needs no back handler of its own.
- Routes are typed: each screen is a Kotlin type, not a string.
- If its type-safe routes need kotlinx-serialization, that dependency stays in the UI adapter module, as that
  adapter's own choice, and never reaches the core. The serialization rule allows it there explicitly: the
  architecture check refuses kotlinx-serialization outside `content-yaml`, `save-json` and `adapters/input/bot`, so
  U0 adds the UI module to that allowed list.
- U0 checks all of this in a build before the frame is built on it.

The game has about seven screens (menu, setup, creation, game, load, ending, settings) and a few drawers.

- **A. Our own small stack.** A short list of screens, the current one on top; Back or Esc goes down one. A sealed
  Kotlin type, no library. On phones it must also answer Android's Back gesture and iOS's swipe from the left edge,
  through Compose's shared `BackHandler` (a small separate library). Forum reports say the iOS swipe has had bugs;
  not checked by us.
- **B. Compose's navigation library.** Built for apps with many screens, deep links and back stacks per tab; more
  than a game needs. It is multiplatform now, and its documentation says it turns each platform's back gesture into
  "go back" for us.
- **C. A third-party library** (Voyager, Decompose). Same as B, plus a dependency outside JetBrains.

**Recommended: A.** It is the smallest thing that does the job, and nothing is ruled out later.

**Mobile:** adds a real point for B, which handles the phones' back gestures itself. A stays recommended: a game
with seven screens needs one back handler, and the choice can be looked at again when the port starts.

### Decision 5. Building the look

**Decided: A** (the owner, 2026-12-07). Material underneath, parchment on top.

How the parchment, the Solbera fonts and the leather bar become Kotlin.

- **A. Material underneath, parchment on top.** Compose's ready-made buttons, dialogs, text fields and focus handling,
  with our colours, fonts and shapes in place of Material's. Keyboard focus, screen readers and text fields come for
  free, and so do a 48dp touch area on every control and the phones' own on-screen keyboards. Material's ripple on
  press is turned off and replaced by our own pressed look (the parchment darkens), since on touch the press is the
  only feedback a player gets.
- **B. Our own widgets from scratch.** Total control, but every button, dialog and text field, with its focus,
  accessibility and touch handling, is ours to write and maintain.

**Recommended: A.** It looks the same to the player and is much less to maintain.

**Mobile:** makes A stronger (touch areas and phone keyboards come with it). Recommendation unchanged.

### Decision 6. Screen sizes

**Decided: B** (the owner, 2026-12-07). A layout for each width: phone, tablet, desktop.

Was "the window". A phone is a window too, so this decision now covers every size the game is shown at.

Sizes are in dp, which look the same whatever the screen's pixel density. The usual widths, and the ones Compose's
own multiplatform layout library (`material3-adaptive`) names, are: a phone below 600dp, a tablet from 600 to 840dp,
and a large tablet held sideways or a desktop window above 840dp.

- **A. One layout that scales.** Designed for one size and zoomed to fit. Simple, but it fails on a phone: a page
  drawn for 1280 wide and shrunk to 400 has text a third of its size.
- **B. A layout for each width: phone, tablet, desktop.** Above 840dp, the two pages of decision 7. On a tablet, two
  pages held sideways and one held upright. On a phone, one page, the choices at the bottom, and drawers that come up
  from below (decision 10). Turning a phone or tablet is just a change of width, so it needs no rule of its own. On
  desktop the window can be made as narrow as a phone, which is how the phone layout is checked before there is a
  phone build. Text size can be raised and lowered.
- **C. Full screen first**, like a console game, with a window as an option. On phones every app is full screen
  anyway, so this only answers the desktop question and still needs B's layouts for phones.

**Recommended: B**, starting windowed at 1280 by 800 on desktop, remembering the last size.

**Mobile:** changed the content of B. It was "a wide and a narrow layout, folding to one column below about 1000
pixels, with a minimum window of 800 by 600". It is now three widths in dp, and the desktop window may go as narrow
as a phone. The letter recommended is the same.

### Decision 7. The game screen's layout

**Decided: B, the open book** (the owner, 2026-12-07, after seeing the mocks). One thing for U2 that the mocks
showed: the book's left page is tall and the shipped paintings are wide, so the page shows only their middle third.
U2 either gives each scene picture a tall crop or shows the wide picture at the top of the page with the scene's
title or its first lines under it, and screenshots both on a real scene before choosing. Since decided (the owner,
2026-12-07): crop to fill the left page, and show the painting whole with the scene's title under it when filling
would enlarge it past 1.5 times on the screen; [`ui-decisions.md`](ui-decisions.md), decision 7, has the record.

The screen the player spends nearly all their time on. In the reference screens the picture pushes the choices
below the window (`09`, `41`, `49`), and fights switch to a different layout (`21`).

- **A. A single column, tidied.** Picture, text, choices, top to bottom; in a fight, map on the left, choices on the
  right. On a phone: the same column, but the picture must shrink to a band, or the reference screens' flaw (choices pushed off the
  screen) is worse on a small screen.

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
  The choices are always in view.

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

  On a phone, one page: the picture as a band at the top (a tap enlarges it), the text below it, and the choices
  pinned to the bottom edge, so they stay in view. That is close to A's column with the picture held small. Swiping
  between the two pages was weighed and dropped: on the picture page the choices would be out of view, and in a fight
  the player needs the map and the actions together. In a fight on a phone held upright, the map fills the screen
  and the actions sit in a sheet pulled up from the bottom (half height, higher if pulled). The map and the full list
  cannot both be in view at once there; held sideways, the phone has room for both.

```
  +--------------------+     +--------------------+
  | RE-ROLL  HP 12  ≡  |     | RE-ROLL  HP 12  ≡  |
  +--------------------+     +--------------------+
  | [ scene painting ] |     |                    |
  |  AMBUSH ON THE ... |     |    battle map      |
  |  Two dead horses   |     |                    |
  |  block the trail...|     +--------------------+
  +--------------------+     | ‾‾ Hollis's turn   |
  | 1 Check treeline   |     | 1 Longsword · G1   |
  | 2 Turn back        |     | 2 Shortbow  · G2 … |
  +--------------------+     +--------------------+
     a story scene              a fight
```

- **C. A stage with a dock below,** like a computer role-playing game: the picture or map fills the window, the text
  and choices sit in a panel along the bottom. On a phone it is nearly the same as on desktop, which is how many
  phone games look. On desktop, long story text in a short dock is cramped.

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

**Mobile:** on a phone the three options come to nearly the same thing: picture or map above, text and choices
below. They differ on desktop and tablets, where the first release is, and there B is still the best. So mobile
closes most of the gap to C, but the recommendation is unchanged. B's phone form is now part of the option.

### Decision 8. Playing by keyboard

**Decided: B, "plus support for touch screens etc"** (the owner, 2026-12-07). Touch is already first-class under the
mobile rule; this makes it explicit for the board. Every board action done by keyboard also has a touch form: a tap
on a square or a foe previews what would happen, and a second tap or Confirm does it; a drag on the hero's token
moves it; two fingers pinch to zoom.

The reference keys: number keys pick a choice, Enter throws a waiting die, Esc closes, Ctrl+J opens the journal, Ctrl+S saves,
and Ctrl or ⌘ with `=`, `-` and `0` make the text larger, smaller and the book's own size again (this last left out
of the list when the owner decided; it is one of the reference keys all the same, and comes with the rest in U2).

Whatever is chosen here, touch is the main way to play on phones and tablets: every action can be done by tap or
drag. The keyboard is an addition for desktop players (and tablets with a keyboard), never the only way to do
something.

- **A. The reference keys.**
- **B. The reference keys, and the whole board by keyboard.** Arrow keys move a cursor over the squares, Enter acts on the
  square under it, Tab steps through the tokens. A desktop player never needs the mouse.
- **C. B, and the same for screen readers.** Every square and token announced. Compose's screen-reader support is good
  on macOS and Windows and limited on Linux, so this costs more and is uneven across systems. On phones it would use
  Android's TalkBack and iOS's VoiceOver; how well Compose supports VoiceOver is not checked.

**Recommended: B.** Screen-reader labels are still given to every control (see "Improvements" in the plan); full
announcements of the board can follow if wanted.

**Mobile:** makes touch the primary input on phones and tablets; the keys stay for desktop. Recommendation unchanged.

### Decision 9. Motion and dice

**The die: our own Compose die** (the owner, 2026-12-07, after the die trial; option 1 of the three it showed). A d20
drawn in 3D by our own code on a Compose canvas, in shared code with no library: it runs wherever Compose runs, adds
no library to the app, and its licence is ours. The trial also tried a 3D engine embedded in Compose (Filament) and a
roll rendered ahead of time in Blender and played back as frames. U9 builds the die. More in
[`ui-decisions.md`](ui-decisions.md), decision 9.

What was decided before the trial, kept as history:

**Decided: B, a rich 3D die** (the owner, 2026-12-07), "ideally from an already existing implementation". What
followed from it (the spike below is done: it was the die trial):

- The slice that first draws the die, U2 or U9, starts with a spike that compares existing ways to show a 3D die in
  Compose Multiplatform on desktop, Android and iOS: an existing 3D library or engine that can be embedded in
  Compose, or a pre-rendered animation of a 3D die. Each way is judged on its weight, its battery use and heat on
  phones, its licence, and whether it runs on all three platforms. No library has been checked yet; the spike is
  where that happens.
- The owner sees the spike's result before the die is built.
- The setting to turn motion down stays, and so does following the system's own "reduce motion" setting.

In the reference screens pages fade, tokens walk, and a 3D d20 rolls on the map (`24`).

- **A. Quiet transitions and a flat animated die.** Scenes fade or turn like a page (about a quarter of a second),
  tokens slide, the die is a drawn d20 that spins and lands on its number. Cheap, smooth on every computer and on
  modest phones.
- **B. Rich: a 3D die and card flips.** Closest to the reference die. Compose has no 3D, so the die is a pre-rendered
  animation or a separate 3D library: more weight and work, and on a phone more battery, heat and app size.
- **C. No motion.** Fastest to build; feels flat, against the "UI direction".

**Recommended: A**, with an option to turn motion down for players who prefer it, and following the system's own
"reduce motion" setting where the platform has one.

**Mobile:** makes A stronger (phones are slower and run on battery). Recommendation unchanged.

### Decision 10. Where the journal and sheets live

**Decided: A** (the owner, 2026-12-07). Drawers made better, sheets from below on a phone, the party's HP in the top
bar.

In the reference screens both are full-height drawers over the page (`11`, `12`) that dim the story and are mostly
empty.

- **A. Drawers, made better.** A narrower drawer that does not dim the story, sized to its content, with
  tabs for Story, Rolls and Leads, and the party's sheets as tabs; Ctrl+J and a key for the sheet on desktop. On a
  phone the drawer becomes a sheet that comes up from the bottom (half or full height, swiped down to close), the
  usual place for one on phones.
- **B. A side rail always there.** A thin strip on the right with the party's portraits and HP; clicking one opens its
  sheet in the rail. Always in view, but it takes room from the two pages, and on a phone there is no room beside the
  one page at all, so it would need a different form there anyway.
- **C. Full pages of the book.** The journal and the sheet are pages the player turns to, replacing the scene. Very
  bookish, and it works on a phone as full screens; the story is out of sight while reading them.

**Recommended: A**, with the party's HP kept in the top bar.

**Mobile:** rules B out on phones and gives A its phone form, the sheet from below. Recommendation unchanged.

### Decision 11. Sound and narration

**Re-decided: A, our own sound port, with each platform's own decoder** (the owner, 2026-12-07, after the U5
spike's two trials). The sound assets and the content format use Ogg Opus alone. Ours: the mixer, the speaker output
on each platform (`expect`/`actual`) and one small Ogg demuxer in `commonMain`. Decoding: Concentus, the BSD Java
port of libopus, vendored from upstream as a third-party module on desktop; `MediaExtractor` and `MediaCodec` on
Android; our demuxer feeding `AudioConverter` with `kAudioFormatOpus` on iOS. Narration stays clip-only. The reasons,
the trial's evidence and what is owed to U5 and the mobile work are in [`ui-decisions.md`](ui-decisions.md),
decision 11.

What was decided before the spike, kept as history:

**Decided: B, ideally** (the owner, 2026-12-07): a multiplatform audio library, narration from recorded clips only;
"if not possible we'd rethink". What followed from it:

- U5 starts with a spike that tries the candidates in a build: Gadulka, Soundscape, and any newer one found by then.
  A candidate passes if it plays from bytes; plays OGG, or there is a plan for OGG; runs on desktop with no JavaFX;
  runs on Android and iOS; and is maintained.
- If none passes, the owner decides again. A, our own sound port, is the fallback to put to them; it is not decided.
- Narration is clip-only either way, made by the Kotlin narration tool (#240).

The reference sound: ambience, music and effects (OGG, M4A and MP3 files; the shipped adventures hold about as many OGG as M4A),
and narration that is either a recorded clip or made on the device by a downloaded voice model.

Two facts shape this decision for phones. Java's own sound (the plan's old option A) exists only in desktop Java:
Android does not have it and iOS does not run Java. And each phone has its own player (Android's media player,
Apple's AVFoundation). As far as we know Apple's player does not play OGG files, so for iOS those files would be
converted to M4A or decoded by our own code. That is to be checked when the port starts.

- **A. A sound port of our own; narration from recorded clips only.** The screens ask one shared question, "play
  this sound"; each platform answers with its own player (Kotlin's `expect`/`actual`). Desktop now: Java's audio,
  with small decoders written in Java, no native parts, the same on every desktop system. Android and iOS: their own
  players, written when the port starts. Narration plays the clips an adventure ships (`narration/`). What the player
  loses: a scene without a clip is not read aloud, and
  the narrator picker offers only the voices clips were recorded in (the shipped clips are one voice, `af_heart`).
  Costs: one small player for each platform to keep, and the OGG question on iOS.
- **B. A multiplatform audio library; narration from recorded clips only.** Less code of ours, if a good one exists.
  Found in December 2026, none tried in a build: Gadulka (1.14.0) plays on Android, iOS and desktop, but uses JavaFX
  on desktop (a large extra runtime that, as far as we know, does not play OGG either) and its examples play from an
  address, while our sounds arrive as bytes; Soundscape (0.4.0) lists Android, iOS and desktop, but is young (5 stars
  on GitHub, last active about six months ago). Neither is one we would rely on yet.
- **C. A, and narration made on the device too.** The voice model runs inside the app. On desktop, about
  100 MB more (downloaded once), and one more native runtime to keep working on three systems. On a phone it is far
  harder: a model that size competes for the phone's memory and battery, and the runtime and the part that turns
  words into sounds must each be built for Android and for iOS.
- **D. No sound at first**, added later.

**Recommended: A.** Every shipped scene already has a recorded clip, and a book adventure gets its clips once, ahead
of time, from Kotlin's narration tool, `narrate` (#240; the plan's section 4.3).

**Mobile:** changed the recommendation. It was "Java's own audio", which works on desktop only. It is now our own
sound port, with Java's audio behind it on desktop and each phone's own player added at the port. Option B is new;
the old C (no sound at first) is now D. Clip-only narration is still recommended, more firmly, since narration made
on the device is far harder on a phone.

### Decision 12. How D&D's views reach the UI

**Decided: A** (the owner, 2026-12-07). Generic views any system fills.

The sheet, the board, the shop, the treasure card and character creation are D&D's. The UI cannot read D&D's state
(already decided), so D&D describes them in generic terms and the UI draws them.

- **A. Generic views any system fills.** Sheets as sections of rows and tiles, the board as a grid of squares with
  tokens, walls and highlighted squares, creation as steps of cards. The UI
  module never names D&D.
- **B. Generic views, but the board drawn by a D&D UI module.** The same as A, except that a separate D&D module draws
  the board, so it can show D&D-only things (cover, areas of spells) in its own way. One more module.

**Recommended: A.** D&D is the only system with a board; B can be done later if a second system ever needs a
different board.

**Mobile:** unchanged by mobile.

### Decision 13. The board and the actions in a fight

**Decided: B** (the owner, 2026-12-07). The full action list, numbered. The owner notes that the plan is to allow
free-text input later, so this may be rethought then: decision 13 is to be looked at again when free-text input is
planned.

In the reference screens the turn's actions hide behind three buttons (Attacks, Actions, Other, in `21`), and the
hero's token opens a menu on the map (`23`).

On touch, whichever option is chosen: fingers are fatter than a mouse pointer, and there is no hover. So a square
on the map is at least 48dp once zoomed (two fingers pinch to zoom); a drag that starts on the hero's token moves
it, and a drag anywhere else moves the map; a tap on a square or a foe shows what would happen (the path to a
square, a foe's reach, a spell's area: shown on hover in the reference screens), and a second tap or a Confirm button does it.

- **A. Grouped buttons**, tidied. On a phone three buttons save room, but they still hide the actions.
- **B. The full action list, numbered,** on the right page under whose turn it is, grouped by headings (Attacks,
  Actions, Move), with the same number keys as story choices. Clicking or tapping the map still moves and attacks;
  the token's menu stays. On a phone the list is in the sheet pulled up below the map (decision 7); its rows are wide,
  easy targets, and the numbers matter only with a keyboard.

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

- **C. An action bar under the map,** icons in a row, like many tactics games. Compact, and suits a phone held
  sideways; needs an icon for every action, and on touch a label under each icon (no hover to say what it is), so
  the row fills up fast.

**Recommended: B.** Everything the player can do is in view, and it works the same way as every other choice.

**Mobile:** adds the touch rules above to every option and gives B its phone form. Recommendation unchanged.

### Decision 14. Packaging and signing

**Decided: A, at no additional cost** (the owner, 2026-12-07). The desktop installers, built on each OS by CI. No
paid Apple Developer account, no paid Windows certificate and no paid packaging service; that also answers the
signing question below. Automatic updates are wanted, done for free the way the owner's other two apps do it:

- **Lorekeeper**, a Tauri app: GitHub Releases carry the update files, each signed with the project's own update key,
  and a `latest.json` the app reads to find a new version. Its Mac build is signed with the project's own self-made
  certificate, not Apple's. Its Windows build ships unsigned.
- **Mimic**, a Mac app: self-signed by decision, with updates through Sparkle, which checks EdDSA-signed updates.

For Re-roll's Compose desktop app, U6 designs the equivalent. Most likely it is a small updater of our own: on launch
it reads a `latest.json` from GitHub Releases, downloads the installer for the player's OS, checks its Ed25519
signature against a public key built into the app (the JDK has Ed25519 built in), and hands over to the installer.
The update key is kept as Lorekeeper's is. Before building its own, U6 checks whether Hydraulic Conveyor's free
licence for open-source projects applies to Re-roll, a public repository, since Conveyor does updates itself; that is
not known yet. Unsigned builds warn on first launch, and the release notes say how to open them, as Lorekeeper's do.
Phone app stores stay a separate decision, later.

This decision is about the desktop release only. Builds for the phones' app stores (Google Play, Apple's App Store)
are a separate decision when the mobile port starts; nothing chosen here blocks them.

- **A. The desktop installers, built on each OS.** Compose's own packaging makes a DMG on macOS, an MSI on Windows
  and DEB and RPM packages on Linux, each built by CI on that OS. Free; no automatic updates.
- **B. A packaging service** (Hydraulic Conveyor) that builds all three from one machine and updates the app
  automatically. A paid tool, with a free licence offered to some open-source projects (to be checked before
  choosing it); one more tool. Desktop only.

**Recommended: A** now; B if automatic updates are wanted later.

**The one question that is truly the owner's:** whether to sign the app. Unsigned, macOS and Windows warn on first
launch ("unidentified developer"). Signing needs an Apple Developer account (99 USD a year) and a Windows code-signing
certificate, both in the owner's name. The same Apple account is the one Apple's App Store would need later.

**Mobile:** unchanged for the desktop; app stores are left to their own decision later.

### Decision 15. Checking for desktop-only code

**Decided: A now** (the owner, 2026-12-07). An Android build from U0, compile only. B, adding an iOS compile check,
comes later, as the mobile port's first step.

New, for the mobile rule. The screens are written in shared code from U0 either way, laid out so that an Android or
iOS build can be added without moving code. The question is whether a build checks, from the start, that no
desktop-only code creeps into it. "Compile only" means CI builds the shared code for the phone on every push: no
app is made or shipped, and no phone is needed.

- **A. An Android build from U0, compile only.** Catches the likeliest slips: desktop windows and menus, Java's
  desktop drawing and sound, and any library we pick that has no Android version. (As built, U0: it catches them
  because it compiles against Android's own library alone; the build tools had also put the desktop's Java on its
  classpath, which let AWT, Swing and Java sound through until U0's fix round took it off. The architecture check in
  `tools/architecture` also refuses the UI naming the desktop's Java, as a second guard.) Costs: Google's Android build
  plugin and the Android SDK enter the build (CI's Linux machines carry the SDK; a computer that builds the UI needs
  it installed once); builds get somewhat slower; one more version to keep in step with Compose and Kotlin. Limit:
  Android has Java's own file and settings APIs too, so A does not catch those; the UI rules (section 8 of the plan)
  forbid them in shared code, and the architecture check refuses `java.io.File` and `java.util.prefs` in the UI by
  name (U0's fix round), though not every file or settings API Java has.
  The engine's modules build for desktop Java only today;
  Android should be able to use them as they are, to be checked in U0.
- **B. Android and iOS builds from U0, compile only.** As A, plus an iOS build on CI's macOS machine. Catches
  everything, Java's file and settings APIs included, since iOS has no Java. Costs: the engine's core modules
  (`domain`, `application`) must build for iOS now too, which is engine work outside the UI; Kotlin's iOS compiler is
  slow (minutes); every library the UI picks must have an iOS version from day one.
- **C. Desktop only until the port starts.** Nothing extra in the build now. The honest cost: with only one platform,
  Kotlin lets the shared code use any Java API without a word, so nothing stops desktop-only calls creeping in. They
  show up only when the port starts, all at once, as rework across screens built months earlier, along with any
  library chosen that has no phone version.

**Recommended: A.** It is cheap insurance against the likeliest slips and leaves the engine alone. B's iOS check
becomes the mobile port's first step.

## 2. How the project's rules apply to UI code

| Rule (`CLAUDE.md`) | In the UI |
|---|---|
| 1 Hexagonal | `adapters/input/ui-compose` depends on `application/port` only, and calls use cases. Its code names only its own packages, the driving ports (`application.port.input`) and the packages those ports name: of `domain/run`, the start, turn and log packages whose types the ports carry (`Seed`, `Input`, `Step`, `Resumption`), never a run's state; of `domain/story` and the kernel, likewise only what the ports carry; never a rule system or another adapter. The build cannot stop more, since `application/port` hands `domain/run` on as an `api`; `tools/architecture` refuses any other package (U0's fix round). The module names kotlinx-serialization only for the navigation library's typed routes (decision 4), as the adapter's own choice, and `tools/architecture` allows it only in `ui.frame`, where the routes are declared. `reroll-app/desktop` is the only module that sees everything, and only wires; the phone apps of the port will be roots beside it. |
| 2 DDD | The UI holds no game state. Its screen states are plain immutable data classes built from a `Session`; a new session gives a new state. What the player has chosen goes through `AnswerDecision`, never into a field of the UI. |
| 3 Plugin pattern | The UI never names D&D or d6, in code or in tests. It draws the generic views of section 4.1; a D&D-only word appears only as text a rule system supplied. |
| 4 SRP | One screen, one state holder, one file each; a reusable piece (the top bar, a choice list, a card) is its own file. |
| 5 No over-engineering | A view member, a screen state field or a theme token exists only when a screen reads it. No component library "for later", no screen before its use cases. |
| 6 Meaningful tests | Behaviour tests drive the state holders and the screens (section 5.4); expected screens come from the reference set and the black-box `shown` goldens, never from the code under test. |
| 7 Port fidelity | What a screen lets the player do equals the reference set; how it looks may improve (section 3), and each visible difference is recorded in the slice's section of this file. |
| 8 Idiomatic Kotlin | Sealed types for screens and events, `StateFlow` for state, no `Any`, no casts. |
| 9 Test layout | Unchanged: Given, When, Then, sentence names, fixtures in the domain's words (`aSessionAtTheRoad()`), hand-written fakes of `Session` and the use cases' ports. |
| 12 Closed sets are types | A screen, a drawer, a dice skin, a text size step: sealed types or enums, not strings. |
| Versions in the catalog | Compose Multiplatform, the Compose compiler plugin, Roborazzi and anything else enter `gradle/libs.versions.toml` in the slice that first needs them. |

## 3. Improvements we will make (no decision needed)

Plainly better than the reference screens, from the critique in [`ui-reference/README.md`](ui-reference/README.md); each lands in the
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
- **Rest only when one is offered**: the Rest button shows if and only if the session offers a rest (the reference shows it,
  greyed, on the creation screen, `05`). Whether D&D should offer a rest at full health in the first scene (`15`) is a
  rules question for the D&D track (4.3), not the UI's.
- **Drawers sized to their content**, not full-height panels with one line in them (`08`, `12`).
- **Cards show what a player chooses by**: an adventure's blurb, length and level on the menu (`01`); portraits where
  the content has them (`07`).
- **Every control is reachable by keyboard, has a visible focus ring and a screen-reader label, and meets WCAG AA
  contrast** (4.5:1 for text) against the parchment.
- **Autosave and manual saves look different** on the load screen, and Delete is not where the eye lands first (`28`).

Ready for phones and tablets (the mobile rule in section 1), and better on desktop too:

- **Touch targets of at least 48dp** on every control: the reference text size buttons (`01`), "All the ways in" (`06`),
  "Not now" (`15`) and the steppers (`32`) are small even for a mouse.
- **Nothing only on hover, right-click or a key.** Whatever a hover shows in the reference screens (the token's label in `23`, the path
  to a square, a foe's reach) is also shown by a tap, and every shortcut has a button or a choice beside it.
- **A layout that adapts to width** (decision 6): no row of buttons that wraps onto two lines when the window narrows
  (`26`), and no panel pushed out of sight below the map.
- **A pressed look on every control**, since on touch there is no hover state to say "this is a button".
- **Prompts that say what to do on any device**: "click, or press Enter" (`24`) reads "tap, click or press Enter",
  or simply names the act ("Roll").
- **Text follows the system's text size** as well as the game's own buttons, so a player who has set larger text on
  their phone or computer gets it.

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
rule system's name in them. As built (U7): the package is `application.port.input.shown` in `application/port`, since
the application splits by role first (rule 11) and these are what the driving ports carry, so the UI may name them;
`SystemView` is in `application.port.output` beside `SaveFormat`. `engine-slices.md` section 42 has the API. D&D implements it in a new driven adapter, `adapters/output/dnd-view` (depending on
`plugins/dnd` and `application`); d6 implements it beside `D6Files` and `D6Records` in `fixtures/system-d6-files`, saying
nothing.

| Member | What it is | Filled by | `shown` field | First reader |
|---|---|---|---|---|
| `endsEarly: Set<Option.Id>` | story choices that end the adventure while another goes on | story | `endsEarly` | U2 |
| `ending: String?` | the ending's title | story, from the adventure's presentation (4.3) | `ending` | U2 |
| `picture: AssetPath?` | the scene's painting | story, presentation | not compared (art) | U2 |
| `sceneTitle: String?` | the scene's title, for the whole painting's caption and the window's title | story, presentation | not compared | U2b |
| `story: List<Line>` | every line told since the run began, scenes and the system's words, so the journal survives a load (built as `Line`s, not strings: the journal shows the system's lines too) | story and `SystemView.line`, folded from the log | not compared (U4 in detail) | U4 ✓ |
| `leads: List<Lead>` | the clues revealed so far, those of one secret together, the newest first, each with the step it was found at | story (`ClueRevealed`) | not compared (U4 in detail) | U4 ✓ |
| `lines: List<Line>` | every line told since the last input: scenes and the system's events in words | story and `SystemView.line` | `log` | U7 |
| `choices: List<ChoiceGroup>` | the pending decision's options grouped under headings, each with its small print | `SystemView.choices` | `details` | U7 |
| `party: List<Sheet>` | the player's sheet first, then the party's: summary and tags (U7); sections of rows, each row's answer drawn offered only where the decision offers it to the sheet's actor (U8a) | `SystemView.party` | `party` | U7 (sections U8a ✓, drawn U8b ✓) |
| `playerDied: Boolean` | the hero is dead, for the defeat's title | `SystemView.playerDied` | `playerDied` | U7 |
| `card: Card?` | a moment above the choices, such as treasure found | `SystemView.card` | `card` | U8a ✓ (drawn U8d ✓) |
| `shop: Shop?` | a merchant in place of the choices | `SystemView.shop` | not in `blackbox/1` | U8a ✓ (drawn U8d ✓) |
| `creation: Creation?` | a build step drawn as making a character | `SystemView.creation` | not in `blackbox/1` | U8a ✓ (drawn U8c ✓; a level's choice U8d ✓) |
| `rolls: List<List<Roll>>` | each roll for the journal's Rolls tab, a list for each input | `SystemView.roll` | not in `blackbox/1` | U8a ✓ (drawn U8b ✓) |
| `tally: List<String>` | what the ending counts, in words ("4 foes defeated", "1 level gained"), over everything the system said since the run began | `SystemView.tally` (none unless the system counts; D&D's beside `DndView` until U10a lands) | not in `blackbox/1` | U10b (tests); drawn by R1 |
| `undoable: Boolean`, `undone(): Undone` | whether the last answer can be taken back, and the run as it stood before it | the session, from the log, the start's settings and `Decision.revisable` | not in `blackbox/1` | the session layer built it; no screen reads it yet |
| `combat: Combat?` | the turn order and, for a board, its grid, tokens, walls, light and which squares answer which option | `SystemView.combat` | `combat` | U9a ✓, U9b ✓ (the squares that answer, what is aimed at each fighter, its reach and cover; `DndView`'s owed, "U9a in detail", "U9b in detail") |
| `cues: List<Cue>` | what the board animates since the last input: a walk, a roll, a hit | `SystemView.cue` | not compared (animation) | U9d |

Glossary terms are Later, with the library (U11).

### 4.2 Use cases and ports the UI needs

| Use case or port | What | Kind | First reader | Today |
|---|---|---|---|---|
| `ListAdventures` gives cards | each adventure's id, title, blurb, levels and cover, sorted by title | use case change | U1 | built (U1, engine-slices 43) |
| `SettingsFor(adventure)` | the run's settings with their words: the system's difficulty, variant rules | use case, new | U1 | built (U1): the system's settings; their words wait for a `detail` (D&D's, U10) |
| `ReadPicture(path)` over `PictureSource` | the bytes of a content picture: covers, scene art, portraits, tokens | use case and driven port, new; `adapters/output/content-yaml` implements the port | U1 | built (U1): covers; scene art and portraits read through it later |
| `RandomSeeds : SeedSource` | a fresh seed for each run a player starts | driven adapter, new, in `reroll-app/desktop` | U2 | Later list |
| `ListSaves`, `DeleteSave` | the save cards of every adventure, newest first; delete one | use cases, new; `SaveStore` gains `list` and `delete` | U3 | built (U3, engine-slices 46) |
| `Autosave` | keep the run under its adventure's autosave after each answer | use case, new | U3 | built (U3) |
| `RestartRun` | the same adventure and settings, a new seed | use case, new | U3 | built (U3) |
| a save's card | hero, level, HP, scene, difficulty, kind and time, written with the save so the list needs no replay | `SaveRun` writes it, 28's format holds it | U3 | built (U3): kept in a card file beside the save, not in 28's format; d6 gives scene, painting and hero; level, HP and difficulty wait for `DndRecords` |
| `UndoAnswer` | Story difficulty's "undo your last choice", and Back while making a hero | use case, new; `Decision.revisable`, `SystemSetting.forgiving`, `Session.undoable` and `undone()` | after U8 | built (the session layer, engine-slices 52); the window owes its button ("The session layer: what the UI owes") |
| text answers (S8) | a typed character name | seam change, D26 | after U8 | engine and D&D built (S8, `engine-slices.md` section 54); the field built with R5 (`NameField`, "S8. What the UI owes for the hero's name") |
| `ReadSound(path)` and the narration index | ambience, music, effects and recorded narration clips | use case over `PictureSource`'s sibling, `SoundSource` | U5 | none |

Preferences that are not game state (volume, text size, dice skin, window size) are kept by the UI adapter itself,
behind one small `expect`/`actual` store, so the shared code never names a desktop API. On desktop it is Java's own
preferences store (`java.util.prefs`), which works the same on every desktop system. At the port, Android and iOS
get their own stores, or a multiplatform settings library replaces all three (candidates: `multiplatform-settings`,
Jetpack DataStore; neither checked yet). They never enter a save.

### 4.3 What the engine and D&D plans are asked to change

- **Slice 26 keeps what only the UI reads instead of dropping it**: the adventure's `title`, `blurb`, `levels`,
  `ambience`, `art`; each scene's `art` and title; NPC names; clock labels. They go into an adventure's
  presentation, held beside the `Table` by the content adapter, not into the story's domain model (no rule reads
  them). Doing it in 26 avoids a second pass over the same files. If 26 has already landed, U1 adds it. (U1 kept the
  title, blurb and levels, read for the cards from `adventure.yaml` alone; the rest wait for
  their readers.)
- **Slice 28's format holds a save's card** (4.2), so U3 can list saves without resuming each one. (U3 kept the card in its
  own file beside the save instead, so 28's format did not change: engine-slices 46.)
- **The composition root's one line per system takes a `SystemView`** beside its files and JSON seams (31 for d6,
  with d6's silent view; the D&D root for D&D).
- **A rest on offer at full health** (`15`): today D&D offers one in the first scene; whether it should is the D&D
  track's call, as a recorded deliberate difference if it changes.
- ~~**A Kotlin narration tool**, since narration stays clip-only (decision 11)~~: built, `./gradlew :reroll-tools:cli:narrate` (`reroll-tools/cli`,
  `tools.narration`), writing Ogg Opus ("The narration tool in detail").

- **The D&D track owes three things the UI needs and no plan names yet**: `DndRecords`, the D&D `SystemRecords` (without it
  a D&D adventure cannot be saved); `adapters/output/dnd-view`, the D&D `SystemView`; and the D&D composition root's
  line. They are D&D's because they read D&D's state.

### 4.4 Known items for the mobile port (not work for now)

Recorded so the port is not a surprise; none of it is done before the desktop release. Paths are as on
`claude/kotlin-rewrite` at `11c0bc2`.

- **The engine's modules build for desktop Java only.** `domain/*`, `application/*` and `plugins/dnd` put their code
  in shared `commonMain`, and none of it imports a Java API today, but each declares only the `jvm()` target, so
  nothing proves it compiles for iOS. Adding iOS targets to them is the port's first check (decision 15's B).
- **Reading content and keeping saves are desktop Java code.** `adapters/output/content-yaml` scans plugin folders in
  `src/jvmMain`, and `FileSaveStore` is in `adapters/output/save-json/src/jvmMain`. Android runs Java code, so they
  should work there, pointed at the app's own storage instead of a user folder. iOS is Kotlin/Native, not Java, and
  needs other file adapters behind the same ports (`ContentSource`, `SaveStore`, `PictureSource`, `SoundSource`). The
  hexagon makes them swappable; the core does not change. The parsers are multiplatform already:
  `kotlinx-serialization` supports iOS, and `snakeyaml-engine-kmp` lists Kotlin/Native among its targets (which iOS
  targets exactly, not checked).
- **`reroll-app/desktop` holds `RandomSeeds` and the file save store's wiring.** Each phone app needs its own composition
  root beside it (`app/android`, `app/ios`), and `RandomSeeds` moves to shared code or gets a phone twin.
- **Sound** plays on Android and iOS through our own sound port (decision 11): each phone's `opusDecoder` and
  `openSpeaker` (Android's `MediaCodec` and `AudioTrack`, iOS's `AudioConverter`), the rest shared ("U5 in detail",
  Owed).
- **Desktop-only features of U11 need a phone form**: "Open content folder" and "Install from a zip" (U11a, behind
  `ContentFolder`, whose `open` and `pickZip` a phone answers) become a file picker or the share sheet (iOS has no folder the player browses); printing goes through each phone's print or share
  sheet; the Store's token goes to Android's Keystore and iOS's Keychain.
- **App-store builds and their signing** are a decision of their own (decision 14).
- `app/headless` never ships, so it stays desktop Java.

## 5. Modules and how the code is built

### 5.1 Modules

| Module | Kind | Depends on | Holds |
|---|---|---|---|
| `adapters/input/ui-compose` | driving adapter | `application` | the theme, the screens, their state holders, the board renderer; Compose Multiplatform, all of it in `commonMain`; the desktop (JVM) target, and an Android target compiled as a check (decision 15) |
| `reroll-app/desktop` | composition root and app | everything it wires | `main`: the window, the content roots, the systems' lines, `RandomSeeds`, the file save store; packaging. The only desktop-only UI module |
| `adapters/output/dnd-view` | driven adapter | `plugins/dnd`, `application` | `DndView : SystemView` (D&D track) |
| `fixtures/system-d6-files` | test rule system's adapters | as planned | `D6View : SystemView` beside `D6Files` and `D6Records` |

### 5.2 Inside `ui-compose`

Packages by what the player sees (rule 11): `look` (theme: colours, the Solbera fonts, shapes, the leather bar), `frame`
(the window's top bar, notices, drawers, the navigation between screens), `shelf` (menu and setup), `table` (the game
screen: scene, choices, confirmations, the ending), `creation` (character creation; planned as `making`, built as `creation` in U8c), `sheet`, `journal`, `board`, `saves`,
`sound`. Each screen has a state (`data class …Screen`), a holder (`class …Holder`) that calls use cases off the UI
thread and publishes the state as a `StateFlow`, and a composable that draws the state and sends events up.

All of it is shared code (`commonMain`): no desktop window, file, sound or preference API. A screen picks its layout
from the width class (decision 6), read once in `frame` through Compose's multiplatform `material3-adaptive`, and passed
down. What a platform must answer (decoding Opus and opening the speakers, U5) is an `expect`/`actual` pair, the
desktop's `actual` written now, the phones' at the port; preferences are text the composition root keeps.

### 5.3 The look

One theme holds the look, not a stylesheet copied rule by rule:

- **Colours**: its custom properties (`--bg`, `--panel`, `--ink`, `--muted`, `--line`, `--edge`, `--accent`,
  `--leather` and the rest) as named theme colours; each text and background pair checked for AA contrast.
- **Fonts**: the Solbera fonts (Bookinsanity for text, Mr Eaves Small Caps for headings,
  Nodesto Caps Condensed for titles, Scaly Sans and Scaly Sans Caps for the interface), moved under the new module's resources with their CC BY-SA licence and
  credited in the app's About panel.
- **The leather top bar**, the parchment gradient, the gold rules under headings, the drop cap.
- **Material 3 underneath** (decision 5): its components restyled with these tokens, ripple off and a pressed look
  of our own in its place; Material's 48dp minimum touch area kept on.

### 5.4 Testing, so a validator can judge a slice without the owner

- **State holders**: plain JVM tests with hand-written fakes of the use cases' ports and of `Session` (rule 9). A
  holder test checks what state follows an event: answering a choice, a refusal, a load.
- **Screens**: Compose UI tests (`runComposeUiTest`, desktop) that click, tap and type as a player would and check
  what the screen then shows, by text and by semantics (role, label, focus), never by pixel. Each screen's tests run
  at a desktop and at a phone width, and a test checks that every control can be reached without a key or a hover.
- **Screenshot tests**: Roborazzi on desktop renders each screen in its states at 1280 by 800 and at a phone's 400 by
  860 (and at a tablet width where a screen differs there), and compares with a committed image. Baselines are made
  by CI on Linux only; a slice that changes a screen on purpose commits the new images
  from the failed job's artifact after looking at each.
- **Parity data**: the view data of D&D's screens is checked against the black-box `shown` goldens
  (`testing/blackbox/cases/dnd`) and, for what `blackbox/1` does not hold (sheets in full, creation, shop,
  board), against view fixtures recorded once for the shipped adventures.
- **The validator** gets the code, these rules and the screenshots, plants its own defects in holders and screens,
  and reports PASS or FAIL as for engine slices.

### 5.5 Versions

Checked against Maven Central on 2026-12-06: Compose Multiplatform `1.13.0`, the Compose compiler plugin at the
Kotlin version (`2.5.0`, published), Roborazzi desktop `1.81.0`. U0's first act is to build that pair with the
repository's Kotlin and JDK 21; if they do not build together, U0 records the versions that do. No view-model library
(decision 3); the navigation library is decision 4's.

Checked and chosen by U0 (its section below, "U0 in detail", gives the sources): Compose Multiplatform `1.13.0` with
the Compose compiler plugin `2.5.0`; Material 3 `1.13.0`; `material3-adaptive` `1.3.0` for the width classes; the
navigation library `2.10.0`, whose typed routes do need kotlinx-serialization; `navigationevent-compose` `1.1.0`; the
Android Gradle plugin `9.4.1`; Roborazzi `1.81.0`; `kotlinx-coroutines-test` `1.11.0`. No audio library: U5's sound
port is our own, with Concentus vendored for the desktop (decision 11). Compose's shared `BackHandler` library is not needed: the navigation
library turns each platform's back gesture into "go back".

## 6. The slices

The critical path is: the look first (U0, now), a d6 adventure playable in a window as soon as content can be read
and a table can be built (U1 after engine slice 27; U2 after 29, since a `BoundTable` cannot be made without a
`SaveFormat`, and the only one today is a test fake), the saves screens right after (U3), the rest of the shell (U4 to U6), then D&D:
its views drawn against recorded data while the D&D track finishes (U7 to U9), wired to the real D&D game when D13 to
D30 and the D&D adapters land (U10), and the book features last (U11, U12).

```
 this Mac:  U0 ─┬─ (26 ‖ 28) ─ 27 ─ U1 ─ 29 ─ U2* ─ U3 ─ U4 ─ U5 ─ U6 ─ (30, 31) ─ U7 ─┬─ U8 ─┬─ U10** ─ U11 ─ U12
                │                                                                     └─ U9 ─┘    ^
 D&D Mac:       └ D13 … D30, D29's file adapter, DndRecords, dnd-view, D&D root ──────────────────────────┘
 *  first playable window (d6)
 ** parity with the reference set for the shipped adventures
```

Each slice ends as any slice does (`CLAUDE.md`, "How a slice is done"), and sends the owner its screenshots:
each new or changed screen beside its reference in `ui-reference/`, at 1280 by 800 and at a phone's 400 by 860,
rendered by the screenshot tests.

| # | Slice | Needs | Can start | Mac | Owner gets |
|---|---|---|---|---|---|
| U0 | The look and the frame | nothing new | **now** | this | screenshots |
| U1 | Menu and setup | 26, 27; `ListAdventures` cards, `SettingsFor`, `ReadPicture` | after 27 | this | screenshots |
| U2 | The game screen: a d6 adventure in a window | U1, 28, 29; `endsEarly`, `ending`, `picture`; `RandomSeeds`; `reroll-app/desktop` | after U1 and 29 | this | **a build to play** |
| U3 | Saves | U2; `ListSaves`, `DeleteSave`, `Autosave`, `RestartRun`, save cards | after U2 | this | a build |
| U4 | The journal, notices and errors | U2; `story`, `leads` | after U2 | this | screenshots |
| U5 | Sound and preferences | U2; `ReadSound`, the narration index; the audio spike is done (decision 11 re-decided) | after U2 | this | a build |
| U6 | Installers and updates for the three desktop systems | U2 | after U2 | this | installers and an update |
| U7 | The shown seam | 31; `SystemView`, `lines`, `choices`, `party`, `playerDied`; the black-box adapter's `shown` | after 31 | this | screenshots |
| U8 | D&D's screens against recorded data | U7; `card`, `shop`, `creation`, `rolls`, `UndoAnswer` | after U7 | this | screenshots |
| U9 | The board against recorded data | U7; `combat`, `cues` | after U7 | this | screenshots |
| U10 | D&D in the window | U8, U9; D13 to D30, D29's file adapter, `DndRecords`, `dnd-view`, the D&D root | when the D&D track lands them | both | **a build at parity** |
| U11 | Library, store, content folder, printing | U10; book kinds (D&D track, Later) | after U10 | this | a build |
| U12 | Parity sweep and the gate | U10, U11 | last | this | the full before and after set |

### U0. The look and the frame

- **Scope**: the `adapters/input/ui-compose` module, Compose in the catalog; the theme (5.3); the frame: the leather
  top bar with text size, navigation between screens with Compose's multiplatform navigation library and typed
  routes (decision 4), a drawer and a confirmation component; the state-holder pattern; Compose UI tests and the
  Roborazzi pipeline with Linux CI baselines. If the navigation library's typed routes need kotlinx-serialization,
  `adapters/input/ui-compose` is added to the modules the architecture check allows it (`ENCODINGS` in
  `tools/architecture`'s `PackageGraph`), and the serialization rule says why. The one screen is the menu's shelf,
  drawn from `ListAdventures` with a fake `ContentSource` in tests (ids only until U1).
- **Ready for phones from the first line**: all of the module's code in `commonMain`, with the desktop (JVM) target
  and an Android target in the build's target list, so the iOS target is added later without moving a file. The
  Android compile check runs on CI from U0 (decision 15); the iOS check waits for the port. The frame reads the width
  class (decision 6) and the shelf has its phone layout; the theme carries the 48dp touch area and the pressed look;
  the screenshot pipeline renders the desktop and the phone sizes from the start.
- **Not**: `reroll-app/desktop` (nothing to wire before 26 to 29: content, and a save format to build a table with; no
  throwaway root).
- **Owner gets**: the menu and the frame rendered at desktop and phone sizes, beside `01-menu`; the colour and type
  sheet (one picture of every colour, font and heading style).
- **Owner's question**: none; decisions 1 to 5 and 15 are answered.

### U0 in detail

Built on `claude/kotlin-rewrite`. What follows is what U0 did, the versions it chose and why, and every visible
difference from the reference menu (rule 7 in the table of section 2).

**The module.** `adapters/input/ui-compose`, all of its code in `commonMain`, with two targets: `jvm()` (the desktop)
and `android { }`, from the Android Gradle plugin's Kotlin Multiplatform library plugin
(`com.android.kotlin.multiplatform.library`), compiled as a check. An iOS target is added beside them with no file
moved. `check` depends on `compileAndroidMain`, since Android has no tests of its own, so CI's kotlin job compiles it
on every push (decision 15). Decision 15's open question is answered: the engine's modules, which declare only
`jvm()`, are read by the Android target as they are (Kotlin lets an Android compilation take a JVM library), and the
shared `commonMain` metadata compiles against them; the engine needs no change for Android. `settings.gradle.kts` adds
`google()` for the Android plugin and AndroidX. The SDK is found through `ANDROID_HOME` (`local.properties` is
ignored by git); the plugin installs the Android 37.1 platform on first use, here and on CI's runner, whose Android SDK
is used as it comes; `compileSdk` (37.1) and `minSdk` (24) are versions in `libs.versions.toml`. The Android compile
runs with `noJdk`: the Kotlin plugin's JDK toolchain put the desktop's JDK on its classpath beside `android.jar`, so
AWT, Swing, Java sound and ImageIO compiled for Android until U0's fix round took it off (a validator's finding);
now it refuses them. `tools/architecture` refuses them by name as well (Architecture, below).

**Versions**, each in `gradle/libs.versions.toml` only, checked on 2026-12-07:

| What | Version | Why, and the source |
|---|---|---|
| Compose Multiplatform (runtime, foundation, ui, Material 3, resources, ui-test) and its Gradle plugin | `1.13.0` | The current stable release (December 2026), from its changelog (`CHANGELOG.md` in JetBrains/compose-multiplatform), which lists Material 3 `1.13.0`, Navigation `2.10.0`, Navigation Event `1.1.0` and Material 3 Adaptive `1.4.0-alpha01` as its companions; it is built with Kotlin 2.4.20 and needs `compileSdk` 37.1 on Android, minimum SDK 24 |
| The Compose compiler plugin | `2.5.0` | It ships with Kotlin, at the repository's Kotlin version |
| The Android Gradle plugin | `9.4.1` | The newest release inside Kotlin 2.5.0's tested range (kotlinlang.org, "Configure a Gradle project": KGP 2.5.0 takes Gradle 8.14 to 9.8.1 and AGP 8.8.2 to 9.4.1). AGP 9.4's notes give API level 37 as its maximum and Gradle 9.6 as its minimum, so it takes Compose's 37.1 and the repository's Gradle 9.8. AGP 9.5.3 is newer but outside Kotlin's tested range |
| Navigation (`org.jetbrains.androidx.navigation:navigation-compose`) | `2.10.0` | Decision 4's library, at the version Compose `1.13.0` names. Its typed routes are `@Serializable` classes, so the module applies the serialization compiler plugin (`2.5.0`, with Kotlin) and is the fourth module the architecture check lets name kotlinx-serialization. Navigation 3 (`1.2.0`) exists too; it is a different library with a back stack of our own, not the one decision 4 describes |
| Navigation Event (`navigationevent-compose`) | `1.1.0` | The platform's back, which the navigation library already uses; the drawer answers it before the screens. The version Compose `1.13.0` names |
| Material 3 Adaptive (`adaptive`) | `1.3.0` | The width classes (decision 6). The newest stable; Compose `1.13.0` names `1.4.0-alpha01`, an alpha |
| Roborazzi (`roborazzi-compose-desktop` and its Gradle plugin) | `1.81.0` | The current release (2 December 2026, GitHub releases of takahirom/roborazzi), with Compose Desktop support (its `compose_multiplatform.md`) |
| `kotlinx-coroutines-core` and `kotlinx-coroutines-test` | `1.11.0` | The current release on Maven Central: the holder's worker and its `StateFlow` (core, named in the module's own dependencies rather than taken through Compose), and the holder's tests |

**The look** (`ui.look`, section 5.3). `Palette`: the colours by role, parchment, panel, ink, muted, gold, edge,
accent and the leather's, with a pressed shade for each surface a button sits on, the page's glow, age and sheen, and
brass, the preferred button's focus ring. `Sizes`: the book's sizes by role, the space between things, the page's, the
reading column's and the drawer's widths, the cards' heights, the lines and rings, so no screen writes a size of its
own. `Faces`: the Solbera fonts, copied (renamed with underscores, which Compose resources need; all but Mr Eaves Small
Caps with USE_TYPO_METRICS set, so Windows sets their lines and baselines as other systems do) into
`composeResources/font/`, with their CC BY-SA 4.0 licence and an attribution in `composeResources/files/fonts/`, and
credited in About. `bookType`: the book's type
in Material's slots (the game's name, a page's heading, a section's heading, what is read, a hint, a button, a small
label in capitals). `BookTheme`: Material 3 with our colour scheme, type and shapes (small for a button, medium for a
card, large for the drawer beside the page, rounded at its lower left alone), Material's ripple off. `BookButton` with
`ButtonLook` (filled, plain, on the leather): at least 48dp either way, darker while pressed, a 3dp ring in its look's
ring colour while it has the keyboard's focus, each ring at 3:1 or more against its button and the ground it stands on
(WCAG's contrast for what is not text). A button that is not enabled looks faded, is read out as unavailable and does
nothing, but keeps its place in the keyboard's order and its focus. `Heading`,
`Subheading` over a gold rule, and `paper`, the page's three gradients. Every text colour is checked against
its ground for WCAG AA.

**The frame** (`ui.frame`). `Frame` puts the leather `TopBar` (the name, A− and A+, About) above the screen the
navigation library has on top. The name keeps to one line: where a phone's width and the largest text leave it too
little room it is drawn smaller, down to a button label's size, and cut short only past that, so the bar keeps its
height and every button stays in the window (at 400dp and 175% it was three lines and the bar about 187dp tall).
`Route` is the closed set of screens, typed; U0's one screen is `Route.Shelf`. The
platform's back goes back a screen: Android's Back and the phones' gestures through the library, and Esc in a desktop
window through Compose Desktop's own window, which turns Esc into a back; no key handler of ours. `WidthClass` (phone,
tablet, desktop) is read once from `material3-adaptive` at Material's breakpoints, 600dp and 840dp (a window of
exactly 840dp is a desktop), and handed to the screens. `TextSize` has five steps (100% to 175%), applied as
a font scale on top of the system's own, so the system's text size counts too. `Drawer`: headed by its title
and a Close button in both forms; a sheet from below on a phone, which a swipe down or a tap above it also closes, with
no drag handle (Material's took the keyboard's first step and could not be pressed by it); on a tablet or desktop a
narrow panel from the right, below the bar, as tall as what it holds, the page left in view and undimmed; and in both,
back closes it before it reaches the screen. `Confirmation`: the question and two answers,
the safe one filled; putting the question away answers the safe one. `About` holds the game's line and the fonts'
credit. Later it gained the sounds', Concentus's licence, and the native code inside skiko: the credit sentences
FreeType, the Independent JPEG Group and the DNG SDK ask for, always shown, and each library's licence text folded under
its name (Skia, ICU, HarfBuzz, FreeType, libpng, zlib, libjpeg-turbo, libwebp, Expat, Wuffs, Piex, the DNG SDK and the
Spider Symbol font), then a line that the Java libraries are listed in `THIRD_PARTY_LIBRARIES.md` and the Apache
License 2.0 folded under its name. The texts are copied unchanged from the files at the commits Skia pins into
`composeResources/files/licences/` (its README lists each source), read as resources. Its `skiko-version.txt` is the one
pin of the skiko they were reviewed for: the desktop's `notices` and `checkNotices` fail on any other, so a skiko update
cannot pass `check` until the native list and these texts are reviewed. `AboutTest` opens each name and finds a line of
its text, and finds each credit sentence; `AboutPicturesTest` draws Skia's unfolded on a desktop and on a phone at the
largest text.

**The shelf** (`ui.shelf`), decision 3's pattern: `ShelfScreen` is the one immutable state (`Listing`, then `Listed`
with the adventures, possibly none), `ShelfHolder` asks `ListAdventures` once, on a worker off the drawing thread, and
publishes the state as a `StateFlow`, and `Shelf` draws it. Each adventure is a card with its id until U1 gives cards
titles and covers: on a phone a column of rows, two to a row on a tablet, three on a desktop, in a 760dp reading
column. The shelf has no event yet: picking an adventure comes with U1's setup screen. `ReRoll` (package `ui`) is the
screens in the frame in the book's look, the entry `reroll-app/desktop` will call.

**Visible differences from the reference menu** (`01-menu`):

- The shelf shows ids, not titles and covers (U1), and no filter (U1 shows it only past a handful of adventures).
- No "Shipped (2)" heading over the cards (section 3, words for players).
- About is a button on the bar opening a drawer, since there is no journal yet; the reference has it in the journal drawer.
- A− and A+ at their ends stay in the keyboard's order and keep its focus, are said to be
  unavailable, look faded and do nothing. Ctrl or ⌘ with `=`, `-` and `0` are not built yet; they come with decision
  8's keys in U2.
- The text size is kept while the app runs, not across launches: keeping preferences is U5's.
- No dark scheme. Section 5.3 does not ask for it, and U5 builds it
  with the preferences.
- No drop cap: it needs a scene's text, and U2 builds it.
- Focus is shown by a ring, a 3dp border in the button's look's ring colour (the heading red on the page, brass on the
  preferred red button, the bar's light ink on the leather), since the ripple's focus layer is off with the ripple. A
  click gives a button focus too, so About wears its ring while its drawer is open.
- The phone's sheet has a Close button and no drag handle.
- A button's label sits 16dp from its sides, not Material's 24dp, so the bar's three buttons and the name fit a phone
  at the largest text.

**Tests** (`src/jvmTest`, rule 9; fakes in `ui.fixtures`: `Bookcase`, a `ContentSource` in memory read through the
real `ListAdventuresService`, `WatchedListing`, a `ListAdventures` that notes the thread it is asked on, and
`HeldListing`, one that gives nothing until it is closed):

- `ShelfHolderTest` (5): listing until listed; the adventures in the order the game lists them; an empty bookcase;
  listed once however often the state is read; listed on the worker, off the drawing thread.
- `ShelfRouteTest` (1): the game's own shelf, the holder as the route builds it, lists off the thread that draws.
- `ShelfTest` (6): each adventure by its id; an empty shelf says so; while listing it does not; a phone's column, a
  tablet's two to a row, a desktop's three.
- `FrameNavigationTest` (3), with a second screen of the tests' own: the frame opens on its start; going to another
  screen; the platform's back, sent through the navigation-event dispatcher as Android, a phone's gesture and a
  desktop window's Esc send it, goes back. Esc's own translation is Compose Desktop's window's, which a test scene
  does not have; it is seen in `reroll-app/desktop` (U2).
- `FrameWidthTest` (2): the frame reads a phone's window and a desktop's and lays the shelf out for each.
- `WidthClassTest` (1): the width class at 360, 599, 600, 839, 840 and 1280dp.
- `TextSizeTest` (8): the steps up give the sizes 100, 115, 130, 150 and 175 percent, read off the page's
  heading, the largest among them; a step down after a step up restores the size; at each end its button leaves the
  text as it is, and is said to be unavailable (two each); the system's text size (a font scale of 1.3) scales the
  page's text too, as section 3 promises; opening About keeps the size the player chose.
- `TopBarTest` (3): on a phone at the largest text the name keeps to one line, the bar is no taller than a desktop's,
  and every control of the bar is inside the window.
- `DrawerTest` (10): About opens the credit; on a desktop at the right, and with the page's heading in view beside
  it; on a phone from below; Close puts it away on a desktop and on a phone; the platform's back puts it away and
  stays on the screen, on a desktop and on a phone; a tap above the phone's sheet puts it away; on a phone the
  keyboard's first step in the sheet reaches Close, and Enter puts the sheet away.
- `ConfirmationTest` (6): each answer by its button; the question shown with both; putting the question away (a
  click outside it) keeps playing; Keep playing drawn as the button to prefer (filled with the accent), End the
  adventure as a plain one (the panel). Esc a test scene cannot send; it is Material's dialog's.
- `TouchTargetTest` (2): every control of the frame, the shelf and the open drawer is at least 48dp both ways, on a
  phone and on a desktop.
- `FocusTest` (3): the keyboard's first step (Tab) lands on A−, which stays in the keyboard's order at the book's own
  size; A+ keeps the keyboard's focus when Enter takes it to the largest size; a button with the keyboard's focus
  looks different from itself at rest, its ring.
- `ContrastTest` (2): every text colour on its ground at AA (4.5:1); every focus ring against its button and the
  grounds it stands on at 3:1.
- `PicturesTest` (11): the screenshot tests, below.

Mutants planted and killed in the fix round: the phone's sheet with `onDismissRequest = {}`; the holder's default
worker made `Dispatchers.Unconfined`; `BookButton` handing `enabled` to Material's button (focus lost at an end);
Keep playing drawn plain; `ui.shelf` naming `run.state.GameState`.

**Screenshots.** `PicturesTest` renders the shelf (three adventures, none, and still listing) and About's drawer at
1280 by 800 and 400 by 860, the shelf at a tablet's 700 by 1000 (two to a row) and on a phone at the largest text, and
the colour and type sheet (every colour, typeface and style, and the buttons, the preferred one wearing its ring) at
1280 by 1500: eleven pictures. Each takes the whole window, sheets included, once the fonts have loaded, and passes it
to Roborazzi under an explicit name in `src/jvmTest/screenshots/`.
A local `check` sets no Roborazzi mode, so it renders and compares nothing. CI's kotlin
job runs `check -Proborazzi.test.verify=true`: a picture that differs from the committed one, or has none, fails the
job, and the job keeps what it rendered as the `ui-screenshots` artifact (`<name>_actual.png`, and `<name>_compare.png`
beside a committed one). A picture is accepted by looking at it and committing `<name>_actual.png` as
`src/jvmTest/screenshots/<name>.png`; U0's first pictures were accepted that way from CI's first run.

**Architecture.** The module depends on `application/port` (and through it the kernel's `PluginId`); its tests on
`application/usecase`. `tools/architecture` names it in `ArchitectureSettings`, hides the serializer that the plugin
writes for a route, and lets it name kotlinx-serialization (`ENCODINGS`), in `ui.frame` alone, where the routes are
declared. Since `application/port` hands `domain/run` on as an `api`, the compiler lets the UI name any of it, so the
check (U0's fix round) refuses a UI package naming a package of ours beyond its own, the driving ports and the
packages those name, and refuses the UI naming the desktop's Java (`java.awt`, `java.applet`, `java.desktop`,
`javax.swing`, `javax.sound`, `javax.imageio`, `javax.print`) and `java.io.File` and `java.util.prefs`, which Android
has and iOS has not. `CLAUDE.md` gains section 8's UI rules.

### U1. Menu and setup

- **Scope**: the shelf with adventure cards (title, blurb, levels, cover), the filter shown only with more than a
  handful of adventures; the setup screen with the run's settings from `SettingsFor` (d6 offers none; the screen then
  shows the adventure and Begin). The content changes of 4.3 if 26 has landed without them.
- **Before**: `01`, `02`, `03`, `04`, `52`.
- **Owner's question**: none.

### U1 in detail

Built on `claude/kotlin-rewrite` (`e36fc88`). The engine side, `ListAdventures`' cards, `SettingsFor`, `ReadPicture`
and `PictureSource`, is `engine-slices.md` section 43.

**The shelf** (`ui.shelf`). `ShelfHolder` lists the adventures once on its worker, publishes them, then reads their
covers through `ReadPicture` on the worker and decodes each into an `ImageBitmap` (`Pictures.kt`; a missing cover,
bytes that are no picture, or a read that fails, even by throwing, leave the card without one). `ShelfScreen.Listed` holds the cards, the covers read so far
and the filter typed. Each card (`BookCard`, new in `ui.look`: a panel at least a fingertip tall that darkens when
pressed and wears the plain button's ring when focused) holds the cover, then the title, "Levels …" where the
adventure declares them, and the blurb. Without a cover a leather plate shows the title; it is hidden from screen
readers, which read the title beside it. One card to a row on a phone with a 80 by 120dp cover, two on a tablet and
three on a desktop with a 120 by 180dp one; the desktop's shelf takes the page's width. Past five adventures a filter
by title appears above the cards: it matches the title in any case, without the spaces around what is typed, and when
nothing matches says so in a polite live region ("No adventure's title has “…” in it. Try a shorter word.").

**The setup** (`ui.shelf`). Picking a card navigates to `Route.Setup`, a typed route holding the card (id, title,
blurb, levels, cover path), so the screen draws at once. `SetupHolder` asks `SettingsFor` on its worker, with each
setting at its default chosen, then reads the cover. `Setup` draws Back, the cover as a banner, the title, the levels
and the blurb, then each setting under its name as a group of options to choose one of (radio buttons to a screen
reader; stacked on a phone, side by side wider), then Begin the adventure. With no settings, as d6 has, it shows the
adventure and Begin. While the adventure opens it shows no Begin; if it cannot be opened it says so in plain words.
Begin sends up the options chosen and does nothing yet: starting the run is U2's. Back and the platform's back both
return to the shelf.

**Visible differences from the reference screens** (`01`, `02`, `03`, `04`, `52`):

- A card puts its cover beside the title and blurb, not above the title alone, so a phone shows them in a column of
  rows; the blurb is on the card (the reference has it on the setup only). Levels show where declared.
- The filter appears only past five adventures (decision 6's plan). It has no clear button.
- No "Shipped (2)" heading (U0's difference stands), so the adventures
  are one list by title, `ListAdventures`' order.
- The setup screen is shown even when the system has no settings (U1's scope); the reference menu skips it. Its way back
  is a Back button on the page, not "Menu" in the bar.
- An option shows its label only: an option's words ("Your party takes a third of the damage…") and the
  folded "Variant rules" (`04`) need a description the engine does not have yet (section 43, for the D&D track).
- An adventure that cannot be opened says so on its setup; the issues themselves are U4's notices.
- The title's heading uses the page's heading style, not the display face of the reference setup.

**Tests** (`src/jvmTest`, rule 9; fakes in `ui.fixtures`: `Bookcase`, a `ContentSource` in memory whose tables offer
the settings it is given or refuse; `Gallery`, a `PictureSource` holding the shipped covers and bytes that are no
picture, noting the thread it is read on; `TheGame`, the game over the real use cases, with `PACE` and `OMENS`,
two settings of a made-up rule system; `WatchedSettings`):

- `ShelfHolderTest` (11): listing until listed; the order the game lists them, by title; empty; listed once; the
  adventures and covers read on the worker; once listed each cover that is a picture shown (a missing or broken one
  left out); a cover whose reading throws left out and the others shown (fix round); each cover read once from its
  card's path; the filter kept and what it matches shown; filtering keeps the
  covers read; a filter typed while listing changes nothing.
- `ShelfScreenTest` (2): a filter only past a handful; matching in any case without the spaces around it, and never
  a word of a blurb alone.
- `BitmapTest` (1, fix round): a cover whose reading throws is no picture to draw.
- `ShelfTest` (15): a card's title, levels and blurb; a card without a cover gives a screen reader its title once
  (the plate hidden, fix round); no levels where none are named; its cover once read; empty and
  listing; no filter for a handful, a filter past it; typing sends it up; only the matching cards; the message when
  none matches; picking a card sends it up; a phone's column, a tablet's two, a desktop's three.
- `SetupHolderTest` (11): opening until offered; each setting at its default; no settings; refused; asked for the
  adventure on the worker; a choice keeps the other settings' choices; choosing again replaces the choice before; a
  choice while opening changes nothing; the cover shown once read; a cover whose reading throws left out, under
  `runTest`, which fails on what the holder leaves uncaught (fix round); read from the card's path.
- `SetupTest` (11): the title, levels and blurb; the cover; each setting's heading and options with the chosen one
  selected; a press sends up the setting and option; Begin sends up the options chosen; no settings shows Begin alone;
  no Begin while opening; a refused adventure says so with no Begin; Back sends up; stacked on a phone, side by side
  on a desktop.
- `SetupRouteTest` (5): picking a card on the game's shelf opens its setup with its settings, and its levels and
  blurb; a choice stays chosen;
  Back and the platform's back return to the shelf.
- `TouchTargetTest` (+3): the filter and cards on a phone, the setup on a phone and on a desktop, every control at
  least 48dp both ways.
- `FocusTest` (+2): the setup's keyboard order, A−, A+, About, Back, each option, Begin; a focused card wears a ring.
- `ContrastTest`: a heading on a pressed panel at AA; a card's ring on a chosen card and a chosen card's red edge on
  its card and on the page at 3:1.
- `FrameWidthTest` compares the shelf by title.

**Screenshots** (`PicturesTest`, 19, once their covers are drawn): the shelf's pictures redrawn with cards and covers;
`shelf-filter-desktop` (six adventures with the filter), `shelf-filter-phone` ("the" typed), `shelf-filter-empty-desktop`
("dragon", none matching); `setup-desktop`, `setup-tablet`, `setup-phone` (the old road with two settings);
`setup-plain-desktop` (an adventure with levels and no cover, no settings) and `setup-plain-phone` (the old road, no
settings).

**Mutants** (with the engine's, section 43): of the UI's twelve, ten were killed at once; filtering forgetting the
covers and the route losing the blurb lived and are killed by the two tests named there. The validator's round found
two more alive, the filter matching the blurb and the plate read out, now killed (section 43, "Validator round").

**Owed** (seen in the validator's look at the pictures; each changes a screenshot, so it waits for a round that
retakes them):

- On a tablet, cards in one row can differ in height, and a card taller than its cover shows a strip of panel under
  the cover. Taken by R3b: a row's cards share one cover size and one room for their words.
- On a phone the leather plate's title can break inside a word ("Lighthouse" split across lines) in its 80dp width.
  Taken by R3b: the title is set smaller until its longest word fits.

### U2. The game screen: a d6 adventure in a window

- **Needs 29**: the composition root's d6 line builds each table with `JsonSaveFormat(D6Records)`; no stand-in format
  is made for the window.
- **Scope**: `reroll-app/desktop` with `main`, a window (decision 6) and the composition root for d6 (the d6 fixture packs
  as content until the packs' home is settled, 14.7 question 4); the game screen in the chosen layout (decision 7),
  at desktop and phone widths: the scene's painting, its text, what was told, the choices by click, tap and number
  key, a refused answer said in plain words; the early-ending confirmation; the ending screen with Play again. After
  a load the scene itself is shown, since `told` is then empty (slice 23's owed note). U7's owed drawing: the log
  lines and the grouped choices from `Session.lines` and `Session.choices`, and the sheet drawer hidden for d6 (U7). The reference keys (decision 8),
  the text size's among them (Ctrl or ⌘ with `=`, `-` and `0`). Esc in the window goes back, through Compose
  Desktop's window, which turns it into the platform's back (U0's tests send that back straight to the dispatcher,
  having no window); a test in `reroll-app/desktop` sees the window do it. The drop cap on a scene's first letter (5.3),
  which needs a scene's text.
- **The die**: not drawn here. It is our own Compose die (decision 9, decided after the die trial), and U9 builds it.
- **Before**: `09`, `17`, `33`, `48`.
- **Owner gets**: **the first build to play**, d6 `goblin-ambush` and `haunted-house` from start to ending.
- **Owner's question**: "does reading and choosing feel right?" (answers go to U4's polish, not to code).

### U2 in detail

Built on `claude/kotlin-rewrite` as U2a: the engine side (`f16fd15`, `engine-slices.md` section 44), the game screen
and `reroll-app/desktop` (`e2fa428`), the mutation round (`4021875`) and CI's pictures (`12172d3`). U2b, the polish, is
built after it (below, "U2b"). The owner plays it from this folder with `./gradlew :reroll-app:desktop:run`.

**The engine side** (section 44). `Session.endsEarly` (the choices that surely end the adventure while another
carries it on), `Session.ending` (the title of the ending come to) and `Session.picture` (the scene's painting); the
content adapter keeps each scene's title and art as a `Presentation`; `ReadPicture`, `Picture` and `PicturePath`
move to `port.input.picture`.

Since the audit's round 1 (`claude/kotlin-audit-session-cost`), a session works out `endsEarly`, `story`, `rolls`,
`tally` and `leads` once, at their first read, and keeps them, and only the scene's own decision is tried. Each choice
is tried no further than its first roll, which already makes it uncertain. A fault the rule
system meets while a choice is tried leaves the choice uncertain, rather than failing the screen. Playing that choice for real meets the same fault, where it is told.

**The game screen** (`ui.table`). Begin on the setup navigates to `Route.Play`, which carries the card in words as
`Route.Setup` does and the settings chosen as two lists, the settings' ids and the options at the same places (a
route carries words and lists of words, never a map or a nested class), and takes the setup off the back stack, so
the way back from a run is the shelf. `PlayHolder` starts the run through `StartRun` and answers each choice through
`AnswerDecision`, both on its worker; the page is worked out there too (`Page.of`: the lines told, the choices, those
that end early, the closing and the party), since finding the choices that end early tries each. A scene's painting,
or else the adventure's cover, is read before the page is shown, so its words and its painting arrive together, and
is read again only when it changes, and then through `PictureCache`, the cache of decoded pictures every screen shares (the 32 most recently asked for kept; one missing or not a picture never kept), so a cover or painting one screen decoded is not decoded again for the setup, the saves or the run. While the game works on one answer a second press is dropped, so a double press
answers once; the holder keeps what the game works on as one state (nothing, something other than an answer, an answer, an answer with a save or a start again waiting for it, a later press taking the earlier one's place), so whether a press is taken, dropped or left waiting for the answer is decided by exhaustive `when`s over that one state, in `work`, `afterAnswer` and the guards of the presses (pattern audit, State). `Play` draws an open book on a desktop (decision 7): the painting on the left page, cut to fill it, a
gold rule, and the right page with the adventure's title, a Party button when the run has a party, the scene's lines
(the first scene's first letter large in the title face, a system's lines smaller and in italics under it), then the
choices, which take at most 60% of the page before they scroll, so they stay in view under a long scene whose lines
scroll in the rest. On a tablet or a phone it is one page with the painting across its top (260dp tall on a tablet,
180dp on a phone). With neither a painting nor a cover, the leather plate shows the adventure's title.

- **Choices**: each a card with its number, its label, its small print and, for one that ends the adventure early,
  "Ends the adventure"; titled groups under a subheading; numbered across the groups in the order drawn. A press,
  a tap, or the digit 1 to 9 picks one: the page takes the keyboard's focus each time it changes, so the digits work
  with nothing clicked first. A digit picks by the character it types (the number pad's too) or by being one of the
  digit row's keys (AZERTY's top row types `&é"` unshifted); a held key picks once, its repeats ignored until it is
  let go; nothing is picked with Alt, Ctrl, ⌘ or Shift held, or behind the party's drawer, and a question's dialog
  holds the keyboard.
- **Ending early**: a choice in `endsEarly` is put to the player first ("End the adventure here? “…” ends this
  adventure. Other choices carry the story on."), Keep playing preferred; nothing else is taken meanwhile.
- **A refused answer** is told in the game's words above the choices, in a polite live region, and goes once an
  answer is taken.
- **The closing**: the ending's title, or "The end" with none; a dead end; the hero's death; or the party's fall,
  then Play again (a new run with the same settings, from a new seed) and Back to the menu.
- **The party's drawer** (decision 10): each sheet's title, its line under it, its figures as label and value, and its
  words joined by " · ". No button when the party is empty, as for d6.
- **Back**: the platform's back (a gesture, Back, Esc on desktop) asks first while the story goes on, since a run
  is not kept until U3 ("Leave this adventure? It isn't saved, so it can't be taken up again."); once it has ended,
  back goes straight to the shelf. Since gap C1 the page's **Menu** button does the same, so a mouse or touch player
  has a way out too: it asks the same question while the story goes on and is not kept (since U3, before the first
  answer is autosaved), and goes straight to the shelf otherwise, after an answer or an ending. It shows whenever a
  page is shown, after Journal. `PlayRoute` holds the one choice between asking and leaving, which the back handler
  and the button both call (`PlayRouteTest`'s `menu …` tests, and `SavesNavigationTest`'s `back once an answer is kept …`). On a desktop or tablet the page's buttons go
  under the running head, together and to the right, when the head would not stand on one line beside them, as at
  1280 by 800 with four or five. Since the alignment pass after C1 the running head never wraps beside the buttons (a
  title too long for the page's width wraps on its own row), and at the larger text sizes the buttons wrap among
  themselves, to the right, rather than squeeze the last below a fingertip (`PlayTest`'s `on a desktop the running head
  stands on one line …`, `… a running head that shares its line with the buttons starts at the page's edge …` and the
  two `… every button over the page keeps a fingertip's room …` at Huge and Largest).
- **Text size by keyboard** (decision 8): Ctrl, or ⌘, with `=` or `+`, `-` and `0`, in the frame, so it works on
  every screen once something in the window has the keyboard's focus.
- **An adventure that cannot be played** says so in plain words, with Back to the menu.

**`reroll-app/desktop`**. `main` opens a 1280 by 800 window titled Re-roll holding `Desktop`, which wires the UI's use cases
over the d6 packs in `testing/d6` (through `app/headless`'s `d6Adventures`, a recorded shortcut until D&D plays),
`FilePictureSource` over the same folder, and `RandomSeeds` (the first eight characters of a random UUID, a seed a
player can read out). Its test plays both d6 adventures from the shelf to their end through that wiring, each answer
the first choice offered, and keeps pictures of the start, the next page and the end when given a folder
(`-Preroll.shots=<folder>`). The d6 packs carry no art and no scene titles, so a d6 run shows the plate, and its
ending's title is the scene's id in words ("Safe road").

**Decision 7's question**, a tall crop or the wide painting at the top of the left page: U2 rendered both on the old
road's paintings; whole, the painting fills the top third and leaves the rest bare, so U2 crops (`ui-decisions.md`,
decision 7). The owner may still choose the other.

**Differences from the plan, and why**:

- `RandomSeeds` is in `reroll-app/desktop`, not the application: a seed source is an adapter, and only the window needs a
  random one.
- The d6 wiring comes from `app/headless` rather than a line of `reroll-app/desktop`'s own, until a shipped rule system is
  wired there.
- The game screen's state names where the run stands (`Opening`, `Refused`, `Playing` with its page) rather than
  holding the session: a session is the holder's, the screen draws plain data.
- An ending with no scene has no form: a story that ends always stands in a scene.
- A digit key is matched by the character it types and by Compose's `Key`, never by the key's physical place (the
  web's `KeyboardEvent.code`), which Compose Multiplatform's shared key events do not carry. `Key` comes from the
  platform's key code: on Android the key's place; on the desktop AWT's virtual key, which for AZERTY's top row is
  expected to be the digit's but is not checked on each system. Nor do the shared events say a key repeats, so the
  page counts a digit held from its press to its release: a key let go where the page cannot see it (over a dialog)
  is forgotten when the question is put away.

**Visible differences from the reference screens** (`09`, `17`, `33`, `48`):

- The painting takes the left page beside the story on a desktop, never above it, so the choices are never pushed
  below the window (decision 7).
- The ending is drawn on the page under the last scene, with Play again filled and Back to the menu beside it, not
  as a separate panel; a dead end, a death and the party's fall each have their words.
- The early-ending question is a confirmation over the page (`17`), its preferred answer Keep playing; each choice
  that ends early says so on its card before it is pressed.
- A choice's number is on its card, and the digits pick it without a click first.
- Leaving a run asks first.

**The validator's fix round**. The validator failed U2a on five findings, each fixed with a test that kills its
mutant alone:

- A second press while the game worked on the first could put a choice of the page before to the player, and taking
  it sent it to the next page's session. `PlayHolder.choose` now takes nothing while the game works or when the page
  shown does not offer the choice, and a new page puts away any question left open (`PlayHolderTest`, +3).
- The digit keys lacked guards: held-key repeats, Alt, Ctrl, ⌘ and Shift, a drawer open, and the
  digit row on AZERTY. `NumberKeys` holds them (`NumberKeysTest`, 6: the number pad, the digit row typing `&`, zero,
  a held key, a key let go, the four held keys); `Play` ignores digits behind the party's drawer and starts the keys
  afresh after a question (`PlayTest`, +2); the About drawer already takes the keyboard to the top bar, and a test
  keeps it so (`PlayRouteTest`, +1). A guard against a text field has nothing to guard here: the
  page has none.
- A painting already shown being read again lived (mutant M19): the test now walks from the fight to the hollow,
  both showing the cover, which is read once.
- The holder's picture assertions name their expected and actual values.
- These docs: decision 11's row names who re-decided it; section 44 no longer points at scratch files.

Of 16 mutants planted one at a time over the fix (the two guards in `choose`, the question put away, M19, each
match, guard and the held key in `NumberKeys`, the drawer and the fresh start in `Play`), all were killed, each by
its new test. The validator's probe of the race passes. No screenshot changes (CI's run on the fix).

**U2b, the polish** (built on `claude/kotlin-rewrite` after U2a; `engine-slices.md` section 45 for the engine side):

- **The painting (decision 7, decided by the owner).** On a desktop the left page cuts the painting to fill it unless
  that would enlarge it more than 1.5 times in the screen's pixels (`fillsSharply`); then it shows the painting whole
  across the top, with the scene's title under it as a caption (`LeftPage`). `Session.sceneTitle` is new for it
  (section 45). A tablet's and a phone's band keep their crop. `ui-decisions.md`, decision 7, has the numbers and why
  the title and not the party.
- **Quiet transitions (decision 9).** Each new page of lines and choices, each new painting and each new caption fades
  in over a quarter of a second (`turnsIn`, `TURN_MILLIS`). One fade in place, not a crossfade, so the page is never
  in the tree twice. Reduced motion: Compose on Android scales every animation by the system's animator duration
  scale, which Android's "Remove animations" sets to nothing, so the fade is then skipped (from Compose's documented
  behaviour, not checked on a device); the desktop follows each system's own setting since gap C32. iOS is the port's.
- **A two-line drop cap.** The scene's first letter in the title face stands two lines tall, the first two lines set
  beside it and the rest under it the page's full width. The split is measured
  at the page's width, so it holds at every text size; the scene is read out as one text. A scene that takes fewer
  lines beside the cap than the cap spans (one line, such as "Make your hero." or the fight's opening line) stands on
  the cap's baseline instead, a raised initial, so its first word reads as one and the line does not hang at the cap's
  top; the choice is the measured line count at the page's width, so it holds at the largest text and on a phone
  (since the alignment pass after C1, the owner's report: `StoryLinesTest`'s `a scene of one line stands on its first
  letter's baseline` and its phone twin at the largest text).
  Since #416 every scene opens so: the owner, playing a book adventure, asked that the first line match the big
  letter's bottom, not its top. The first line, measured at the page's width less the cap, stands on the cap's
  baseline and the rest runs the page's full width under it (`StoryLinesTest`'s `the first line of a long scene stands
  on its first letter's baseline`, on a desktop's page and a phone). The letter stands from its word only by the
  face's own side bearings, no gap added, so a "Y" reads as part of "You" (`the first letter stands no further from
  its word than a word space`); a scene of one line keeps its raised initial, as every scene now has.
  The initial rises a part of a line over the first, so a page that leaves the scene less than its least lines (a short
  window, the largest text, a fight's choices taking their share) opens it plainly, every line kept for reading
  (`PageRoomTest`'s fight cases in the smallest desktop window and on a phone at the largest text; `on a page with room
  the scene's first letter rises over its first line`).
- **The window.** It is titled by the adventure and the scene the story stands in (`Ambush on the Old Road — Ambush`),
  and by the game's name elsewhere (`ReRoll`'s `onTitle`, set by `main`). It opens at
  1280 by 800 and may be made as narrow as 360, so the phone layout can be tried in it,
  and as short as 480, where one page's painting gives way to the page (the fix round, below). Keeping its size
  across launches is U5's preferences.
- **The text-size keys before anything has the keyboard's focus.** The frame takes the keyboard whenever a screen is
  shown, so Ctrl or ⌘ with `=` works on the shelf just opened; a screen that takes it for itself (the game screen)
  still does, after. Neither is a stop of Tab's own once the focus has left it (`holdsTheKeyboard`, the fix round).
- **The choices on a phone.** They take all the room the scene's lines leave them, so a fight's five choices, "Run
  for it" last, are all in view with nothing scrolled (`play-fight-phone`); under a long scene they keep 60% of the
  page and scroll there, as before. The same measuring holds on every width.
- **An adventure that cannot be played** shows its cover, read when the run is refused, not the plate.

Tests added: `FillsSharplyTest` (1 table of 9 rows: half again exactly and a pixel past, each way, 1x against 2x and
1.5x, the old road's small painting, a painting made smaller), `PlayTest` +6 (the small painting whole above its
title; the same cover whole on a screen of two pixels to a dp; the drop-capped scene read out whole; a scene of three
lines running on under the cap past one of one line; a scene of two lines no taller beside the cap than one of one; a
phone's fight with its last choice wholly in view), `PlayRouteTest` +4 (the window titled by the run's adventure and
scene; none once left; a new page fading in over a quarter of a second, then still; at the largest text on a phone a
fight's choices leaving the scene's lines room), `PlayHolderTest` +1 (a refused adventure's cover read),
`TextSizeKeysTest` +1 (the shelf just opened), `SessionEndingTest` +2 (section 45). CI's run 47938293088 made the 16
play pictures that change (the drop cap everywhere, the road's small painting shown whole, the refused screen's cover,
the phone's fight with every choice), each looked at and committed.

**The mutation round.** 21 mutants planted one at a time over U2b, each against its module's tests: the 1.5 limit,
its edge and its maximum, the fallback never taken, the caption dropped, the page's size in dp rather than pixels, the
page's title lost, the fade snapped, slowed or left off the page, the choices capped at 60% or never, the rest of a
scene under the cap dropped, the cap beside one line, a refused adventure's cover unread, the window's title without
the scene or kept after leaving, the frame taking no keyboard, the scene's title only at an ending or its raw name,
and the refusal put under the choices. 16 were killed at once (two first written so they did not compile, and planted
again in a form that did). Five lived and are killed by tests made stronger or added: the slowed fade (the test had
read the fade's own length, and now waits a quarter of a second of its own), the choices capped and uncapped (the
phone's fight now asks that its last choice be wholly in view, not only above the window's edge, and a new test asks
the lines keep room at the largest text), the rest of the scene dropped and the cap beside one line (two drop-cap
tests measure a scene against a shorter one).

**The validator's fix round (U2b).** The validator failed U2b on nine findings, each fixed with a test that kills its
mutant:

- **An ending's title twice.** With the painting whole, the left page captioned it with the scene's title, which at
  an ending is the ending's own, already the right page's heading. The caption is the scene's only while the story
  goes on (`LeftPageTest`: the safe road's ending at two pixels to a dp, with its real 1200 by 672 painting).
- **The smallest window.** At 700 by 480 the tablet's 260dp band left the scene's lines 7dp, at 360 by 480 about
  one line. One page's band now gives way to the page: it is as tall as the window leaves after the page's reading
  room (`Sizes.readingRoom`, 320sp, so it grows with the text), and is left out when less than `Sizes.leastBanner`
  (96dp) is left. A phone of 400 by 860 and a tablet of 700 by 1000 keep their 180 and 260dp at the book's own text
  size, and the phone its 180 at the largest. At 480 tall the band goes and the fight's lines and first choice are
  wholly in view, at 700 and at 360 wide (`PageRoomTest`). At the largest text a window of 360 by 480 has no room for
  three lines and a whole first choice together (the choices keep their 60% and scroll); the minimum height stays
  480, which the book's own text size fits.
- **The choices' 60% under a long scene** was untested (mutant V12): a long scene over a fight's five choices now
  keeps the first wholly in view and scrolls to the last (`PageRoomTest`).
- **A tall painting shown whole** ran past the page and lost its caption, and a small one was enlarged past the 1.5
  times decision 7 promises. Whole, the painting is fitted both ways to what the page leaves once the caption has its
  room, never enlarged past `MOST_ENLARGED` (the same 1.5, unchanged), and centred (`LeftPageTest`: a 300 by 600
  painting, the road's at two pixels to a dp no wider than 1.5 times its 597 pixels, and a 1400 by 400 one, shown
  whole only when its sides are read the right way round). Decision 7's text says so.
- **The drop cap** took the first UTF-16 unit: an opening quote stood alone in the cap and an emoji was split. It now
  takes the punctuation before the first letter (opening and closing quotes and brackets, an ellipsis, as a printed
  page and CSS's `::first-letter` do), the whole character (both halves of a surrogate pair) and the marks after it
  (a combining accent, an emoji's variation selector); an emoji joined of several (ZWJ) is still cut at its first.
  `StoryLinesTest`: a table of 13 openings, and the lines beside a quoted scene's cap starting further in than beside
  the same scene's unquoted, each drawn in turn at the top of the page.
- **The frame's focus stop.** The frame's column, and the game screen's page, took the keyboard as a focusable with no
  label or ring, and Shift with Tab came back to them. Both now hold it through `holdsTheKeyboard` (`ui.frame`): it
  takes the focus each time its screen or page changes and can be focused only until the focus leaves it, so Tab and
  Shift with Tab never land on it, while the text-size and number keys still work with nothing clicked
  (`FocusTest`: back from the bar's first button to the shelf's card, back from Party to About).
- **A key during the fade.** A key on the first frame of a new page picked a choice the player could not see yet.
  The page takes no pick, by key or by press, until its fade has finished, so the guard follows the fade's length and
  the platform's removal of motion; the key is still read as held, so its repeats do not pick after (`PageTurnTest`:
  a key at the first frame and another once in answer once; a press at the first frame is not taken).
- **The fade's mutants.** V8 (150ms) is killed by the fade test now catching the page still coming in at 200ms; V9 (the
  cropped painting not faded) by a new painting compared at its first frame and settled; V10 (the page's fade keyed on
  the whole screen) by a refusal that leaves the page's pixels as they were; V14 (`CAP_LINES` 3) by ink at the left
  edge under the cap. V4 (the painting's sides swapped) by the 1400 by 400 painting.
- **Style.** The fade test's behaviour moved from Given to When; tests no longer follow the companion object; imports
  sorted; `PlayHolder`'s long KDoc line wrapped. `PlayTest`'s drop-cap and left-page tests moved to `StoryLinesTest`
  and `LeftPageTest`, and its fixtures to `fixtures/Plays.kt`, so no file passes a few hundred lines.

The validator's V13 (the room left one gap short) is killed too: under a long scene the last choice, scrolled to, must
end inside the page's margin. V17 (no gap after the cap) is killed by a new test: the lines beside the cap stand
clear of its ink by more than the gap (7 pixels with it, 3 without, at one pixel to a dp). V15 (the rest under the cap not trimmed) stays: it is equivalent, since a line breaks after its
space, so the rest never starts with one.

**The fix round's mutation pass.** 21 mutants planted one at a time over the fix, each against the whole module's
tests: the caption at an ending, the band never giving way, a sliver of it kept, V12, the whole painting not fitted
to the page's height, not capped, V4, V8, V9, V10, V13, V14, V15, V17, picks not held during the fade, the drop cap's
punctuation, surrogate and marks each dropped, `capOf` not used, the holder staying a stop, and the holder never
taking the keyboard. 20 were killed, each by the test written for it (the last also by the number-key and text-size
tests). V15 is equivalent. Two needed a second look: `capOf` unused first lived, and the quoted scene's test was added;
V12 first hung the run (scrolling to a choice in a list of no height never ends), and the test now scrolls only once
the first choice is in view. Tests added: `LeftPageTest` +4 (with 2 moved from `PlayTest`), `StoryLinesTest` +4 (with 3
moved), `PageTurnTest` 4, `PageRoomTest` +4 (with the largest-text test moved from `PlayRouteTest` and made to ask
for three lines, or all of a shorter scene), `FocusTest` +2, and `PlayRouteTest`'s fade test made to catch the page
still coming in.

CI's Linux runs (47952362055, 47953432264, 47954682935) failed the drop cap's two pixel tests, and only them: Linux sets
the scene's lines about 23 pixels apart where the Mac sets 25, and wraps the road's scene a word earlier, so a third
line read at rows fixed on the Mac's lines fell off the drawing. The tests now find the cap's rows in the drawing
itself (ink under the cap's last red row, the text's first column past its last). The quoted scene's test counted the
cap's red pixels, and on Linux the quoted cap's H, set a few pixels further in, came out with fewer of them than the
whole quote added (460 against 466); it now compares where the lines beside the cap start (44 pixels in against 30 on
Linux), with the two openings drawn in turn at the top of the page. Runs 47955556163, 47958924641 and 47959823714 drew
the pages on Linux to see them (`ZzDiagTest`, removed after); run 47957099513 passed the other two tests.

Before and after pictures of the ending, the two smallest windows and the tall and small paintings are in the
session's scratch folder (`u2b-fix-shots/`).

**Deferred from U2b, and why**:

- **The ending's tally** ("2 foes defeated · 1 level gained") moves to U10. It counts the
  rule system's own moments, a foe of the party's defeated and the hero gaining a level, which only D&D has: d6 has
  neither, so a `Session` member for it would show nothing in anything that plays, and a rule system's events are its
  own to count (a `SystemView` member). U10, where D&D first plays in the window, adds it with its first reader.
- **A test that Esc in a real window goes back.** Compose Desktop turns Esc into the platform's back in the window's
  own scene (its AWT mediator), which the test harness's window lacks: a key sent to the harness reaches no back
  handler. A real window needs a display, and CI's Linux runners have none (no virtual display in `ci.yml`). Adding
  one to CI for one test is the owner's call; until then the tests send the back straight to the dispatcher, and Esc
  was tried by hand in U2a.

**A question for U9**: the Kotlin game screen picks any decision's choices by number, a fight's among them. U9, which draws the
board and its keys (decision 8: arrows over the squares, Enter, Tab through the tokens), decides whether the digits
keep picking a fight's actions beside the board's own keys.

- For the mobile port (its U-slice): `PlayRoute` keeps its `PlayHolder` in `remember`, so an Android recreation (a
  rotation, a change of theme or language) drops the holder and starts the run again from a new seed. The port must
  hold it in state that outlives a recreation (a `ViewModel`, or saveable state carrying the run's save once U3 gives
  one). (Closed by U3a: the holders are `ViewModel`s kept by their navigation entries, and a run is autosaved after
  each answer.) The phone's band is cut to fill and, on a phone of three pixels to a dp, enlarges the 1200-wide paintings
  about twice; whether the band should follow decision 7's fallback is the port's to look at on a device.

### U3. Saves

- **Scope**: save (with a toast), load, Continue on the menu, the load screen with cards, delete with a second press,
  autosave after each answer, restart; a save older than its content says so once.
- **Before**: `16`, `27`, `28`, `39`, `42`.
- **Owner gets**: a build that keeps runs across restarts.

### U3 in detail

Built on `claude/kotlin-rewrite` in three parts: U3a, the screens' holders as `ViewModel`s kept by their navigation
entries and what is open over the game screen as its state (`14bb195`, `ui-decisions.md` decision 3, "The pattern as
built"); U3b, the engine side (`9c68cb3` and its mutation round `ce4a300`, `engine-slices.md` section 46); and U3c, the
screens (`982eead`) and their mutation round; then a fix round after the validator (below).

- **The shelf**: once a save is kept, the heading is followed by **Continue**, a card of the newest save of a run that
  has not ended: "Continue", the adventure's title, who and where ("Ash, Human fighter ·
  9 of 12 Hit points · Ambush", either left out when the save shows none) and how long ago it was kept ("5 min. ago",
  or its date from a week on), all read out in that order; then **Load a game (*n*)**.
- **Load a game** (`ui.saves`: `SavesScreen`, `SavesHolder`, `Saves`, `Route.Saves`): every save, newest first, as a
  card with its scene's painting, the hero (or the adventure's title when there is no hero), the adventure, the scene
  and when it was kept ("Autosave · 5 min. ago", "Saved · Dec 1, 2026, 3:04 PM" from a week on). A save whose card
  cannot be read but whose text reads is shown as a save with no card (the adventure's title, "Saved"), to be loaded
  or deleted; one whose text cannot be read either is shown as a damaged save that can only be deleted, which is now
  true of it. Each card has its own Delete, which asks first
  ("Delete this save? … It can't be brought back."). On a phone the cards fill the width and "Back to the menu" sits
  under the heading.
- **Loading** (`Route.Load`, the game screen opened with `Opening.Load`): the run is taken up where the save left it.
  A save that is gone, cannot be read, or no longer fits its adventure says so on the page, with "Back to the menu".
- **The game screen**: **Save** (and Ctrl+S or Cmd+S) keeps the run under a name of its time and says "✓ Saved" or
  "Not saved: …" as a polite announcement; each answer is autosaved under the run's own autosave (`<seed>-autosave`,
  the five newest kept, `engine-slices.md` section 46), and an autosave that fails says "Autosave failed: …", the old
  game's words, as an assertive announcement, kept under the title until a save is kept (the next answer's autosave
  or the player's Save); **Restart** asks first and starts the same adventure with its settings and a new seed, the
  question saying what becomes of the run: "This run stays in your saves as it stands now." when it is kept, "Where
  this run stands isn't saved, so it can't be taken up again from here." when it is not. Leaving asks only when the
  run is not kept. A Save, or a Start again the player was asked about, pressed while the game works on an answer
  waits for it and is done once it is, on the run the answer led to (a Save is let go when that answer ended the
  story, since an ended run offers no Save); a later such press takes the place of an earlier one. A press while
  anything else is worked on is not taken, as before, so a second Save pressed while the first is written saves once,
  and a choice pressed during an answer is still not taken, so a double press answers once. The party's drawer does not open over a question.
- **The desktop** keeps saves in the system's own place for an app's data (`savesFolder`: Application Support on macOS,
  `%APPDATA%` on Windows, `$XDG_DATA_HOME` or `~/.local/share` elsewhere, a named folder taken only when it is a whole
  path, so an empty or relative one never puts the saves where the game was started), through `FileSaveStore`.
  Closing the window while a run goes on that is not kept asks first ("Quit the game? Where this run stands isn't
  saved, …", Keep playing or Quit): the game screen tells the window whether it would lose the run (`ReRoll`'s
  `onUnkept`), and the window's `onCloseRequest` asks. ⌘Q on a Mac goes through the system's quit handler
  (`java.awt.Desktop`'s, where the system has one), which is meant to ask the same but has not been tried; neither the
  window's question nor the quit handler has a test (they need a real window and the system's menu), only what the
  game screen tells the window (`PlayUnkeptTest`). An end the system forces (logging out, a crash) is not asked about.

Deliberate differences, with their reasons:

- **Delete asks in a dialog**, not by a second press of an armed button: the dialog is the game's one way to ask
  (`Confirmation`), and it reads the same to touch, keyboard and screen readers.
- ~~One autosave per adventure~~: removed by the fix round, which keeps one autosave per run with the five newest, since
  one per adventure let a new run, or another run taken up, write over the only save of the
  run before.
- **Autosave after each answer only**, not at the start: a run with no answer has nothing to lose.
- **A save older than its content** was not told yet: telling it needs the content's hash in the card, which no port
  gave. Owed after U4, for the reasons in "U4 in detail"; built since in gap O17 (`engine-slices.md`, "Plugins a save
  was played with (O17)"), told once on the page.
- **Continue is on the menu only**, not on each adventure's card: one row serves every adventure until the owner asks
  for more.
- **Ties** in the list (two saves kept in the same instant) are ordered by adventure id and name, the last first by
  UTF-16 code unit (`String.compareTo`), never by the system's locale.
- **A Save or a Start again pressed during an answer waits for it**: the press is kept and done once the answer is,
  since nothing on the page shows that the game is working.
- **The current save** (gap E-U2): `ListSaves` takes the run it is listed from (`playing`) and tells its own
  autosave as `current`, matched by name (the run's adventure and seed), and the saves screen draws the mark under the
  row's words, on its own line so it wraps on a phone and in large text, and reads it out in the row's label. Gap C2
  (below) opens the saves from a run, which passes the run. The black box does not record `current`: the
  recorded listings never held it (only kind, name, adventure, steps and ended), so adding it would change
  `blackbox/1`; `steps` was already recorded.

Pictures (CI's baselines): `shelf-saves-desktop`, `shelf-saves-phone`, `saves-desktop`, `saves-phone`,
`saves-delete-desktop`, `saves-empty-desktop`, `play-saved-desktop`, `play-saved-phone`, `play-restart-desktop`,
`play-unloaded-desktop`, and from the fix round `play-autosave-failed-desktop`; and the game screen's earlier pictures
again, now with Save and Restart in the heading's row. The fix round changed `shelf-saves-desktop`,
`shelf-saves-phone` (Continue) and `play-restart-desktop` (the question's words). The current save added
`saves-current-desktop`, `saves-current-phone` and `saves-current-selected-phone-largest-text`.

**Load mid-game** (gap C2). Built: the bar's Menu, on every
width, holds Load a game first among a run's items (Save is on the bar since R3a), and Ctrl+L (⌘L) does the same from
anywhere in a run (`barKeys`). Either puts the Menu away and opens `Route.Saves` over the run, which stays on the back
stack with its holder, so Back, Esc or the platform's back returns to it as it was left; the run's last session is
handed to `SavesRoute` as `playing`, so its autosave is marked Current, and Back reads "Back to the game". A save loaded
there replaces the run as one loaded from the shelf does (`popUpTo<Route.Shelf>`), without asking. The window is told
the run would still be lost while the saves are open over it (`onUnkept` stays true until the run's entry is gone, not
when its page leaves the screen), so closing the window there asks as it does from the run. Tests: `SavesFromARunTest`,
`PlayUnkeptTest`, `FocusTest` (the Menu's order: Close, Load a game, Undo, Restart, Back to the menu). Pictures:
`saves-from-a-run-desktop`, `saves-from-a-run-phone`, and `bar-menu-desktop`, `bar-menu-phone` changed.
The run replaced is let go only once the navigation is done with its entry, after the loaded run has begun to sound,
so the game's one `Accompanist` is told which session is left (`leave(session)`) and ignores the replaced run's, or the
loaded run would fall silent until its next answer (`AccompanimentTest`). The run replaced also tells the window it
would lose nothing (`onUnkept(false)`) only then; harmless while a loaded run starts kept, but an answer given within
that moment would leave the window not asking until the run's next change. Asking before loading over an unkept run
would have to account for it.

Owner's question left open: Back to the menu asks first over a run that is not kept ("Leave this adventure?"), but
loading another save over such a run does not ask. Asking there too is a one-line change if wanted.

**Shortcuts on keyboards whose letters are not Latin** (gap C10). A shortcut's letter is read from the character the
layout types when it is a Latin letter, and otherwise from the key's place, so Ctrl+S saves on a Hebrew, Cyrillic or
Greek keyboard. Compose's `Key` on
the desktop is AWT's key code, so what happens there is the JDK's (jdk21u's own sources read): a Mac names a Latin
letter by its character and any other by the key's place (`NsCharToJavaVirtualKeyCode` in `AWTEvent.m`), that rule
exactly; Windows names letters by their virtual keys, which these layouts keep on QWERTY's places; Linux names every
key by its keysym in the first configured layout (`XKeysym.getLegacyJavaKeycodeOnly`), and with no Hebrew, Cyrillic or
Greek keysym in AWT's table a player whose first layout is one of them got `Key.Unknown`, and no shortcut. Built:
`barKeys` reads an unknown key by its place (`KeyEvent.place`, an `expect`; the desktop's `actual` takes the X key code,
AWT's raw code, from the event's public description, since the field is private; Android names hardware keys by place
already and answers none). A Mac carries no raw code and Windows' raw codes for the keys it cannot name are none of the
five letters, so the read never fires there. The number keys need nothing: these layouts type digits on the number row,
and the digit path already reads them; the text size's `=`, `-` and `0` are the same on them. Not matched: Linux with
AZERTY first names the number row by `&`, `é` and the rest, so the number keys pick there only by the digit typed with
Shift, which they refuse. Tests: `BarKeysLayoutsTest` (a Mac's Hebrew ⌘+ד saves, Linux's
unknown key at S's X key code saves, one at a place no shortcut has is not taken).

**Reduced motion** (gap C32). The game follows the system's reduced-motion setting and has no setting of its own.
The game's notice does not animate. Built: `LocalStill` in `look`, provided by `BookTheme(still)` from `ReRoll(still)`;
under it `turnsIn` and the moment card start whole (their `Animatable` begun at its end, so no frame is drawn at
nothing), the desktop's drawer starts in place, and Material's components (the phone's sheet and its scrim, the boxes and
the slider) move by `StillMotion`, a `MotionScheme` of snaps. The setting is read by the desktop's composition root
off the drawing thread at launch (`stillAsked`): a Mac's `defaults read com.apple.universalaccess reduceMotion` (1),
Windows' `SPI_GETCLIENTAREAANIMATION` through PowerShell and WPF's `SystemParameters.ClientAreaAnimation` (False),
GNOME's `gsettings get org.gnome.desktop.interface enable-animations` (false); anything else, or a question that fails,
asks for none. A change applies at the next launch; Windows' answer takes a moment, so its first frames may move.
Android needs no code: Compose there scales every animation by the animator duration scale, which "Remove animations"
sets to nothing. The screens themselves never fade: the navigation library's transitions are none on the desktop. Decision 9's in-game setting to turn motion down is still open. Tests:
`StillTest` (each thing drawn in its first frames as it is settled), `StillnessTest`
(each system's answer, the inverted ones among them).

### The session layer: what the UI owes

The engine side of the session layer is built (`engine-slices.md` section 52) while `reroll-adapters/input/ui-compose`
is rewritten by the restyle slice, so nothing here touched the UI. What the window still owes:

- ~~**Undo.** `RunCases` gains `undoAnswer: UndoAnswer`, and `Desktop` passes `UndoAnswerService`. The game screen
  shows an Undo button, with Ctrl+Z, while `Session.undoable`; a press calls `UndoAnswer`, shows the session it gives
  back, autosaves it, and says "Your last choice is undone." to a screen reader.~~ Built with R3a ("R3a in detail"),
  the button in the bar's Menu, unavailable rather than hidden where the session forbids it, Ctrl+Z telling the
  refusal's `reason.said` there.
- **Back while making a hero.** The creation step draws Back (or Undo on the sheet once a hero is ready) while
  `Session.undoable`, through the same `UndoAnswer`: D&D's choice of character and its sheet are revisable, so Back
  walks the sheet's steps back to the choice of how to make a hero, under any difficulty. R3a's bar draws Back while a
  hero is made and takes back the last step where the session allows, else leaves; the step track beside it and the
  sheet's Undo are built with R5 ("R5 in detail").
- ~~**Deleting a save** on the saves screen asks first with the restyled confirmation of
  `docs/ui-mocks/screens/a-saves-delete.webp`, then calls `DeleteSave`, as U3's screen does today.~~ Built
  with R2 ("R2 in detail").
- **The steps played** are on each save's card (`SaveCard.steps`, none on a card written before). Optional.
- **The autosave at the start** stays U3's departure ("U3 in detail"): the black box autosaves a run as it starts;
  the window may add it with one call after a start, or keep the departure.

### U4. The journal, notices and errors

- **Scope**: the journal drawer (decision 10) with Story and Leads; the notice line for errors the player can act on
  (content that cannot be read, a save that cannot be loaded), in plain words with details folded.
- **Before**: `12`, `12-journal-leads`.

### U4 in detail

Built on `claude/kotlin-rewrite` in two parts: U4a, the engine's `story` and `leads` and the journal (`5f80bbc`,
`engine-slices.md` section 47), and U4b, the notice line (`2e4ba70`); then their mutation round and these docs
(`5c7e25c`) and CI's pictures (`1341f24`); then the validator's fix round (below, "Fix round").

- **The journal** (`ui.table`: `JournalDrawer`, decision 10's A). A **Journal** button after Party, whenever a page is
  shown, and Ctrl+J (⌘J on a Mac) open it, and either puts it away again, as do Close and the platform's back (Esc
  on a desktop, the gesture or Back on a phone, where the sheet is also swiped down), staying on the game screen. It is
  the game screen's state (`PlayScreen.Open.Journal`, the tab in `PlayScreen.tab`), in place of the party's drawer when
  that is open, and the Party button opens the party's drawer in its place; it does not open over a question, and
  while it is open no number key or press picks a choice behind it. On a desktop or tablet it is the right-hand drawer,
  opened below the game screen's heading row, so Party, Journal, Menu (since C1), Save and Restart stay in view and pressable while it
  is open (each drawer's own button puts it away, Save saves with the drawer left open, Restart asks in its place); on
  a phone the sheet from below, opened at its full height. In both the title, Close and the tabs stay in place and only
  the story or the leads scroll below them (`Drawer`'s fixed `head`).
  - **Story**: every line told since the run began, the scenes in the accent's italics and the system's lines plain;
    it opens at the newest line. A very long run shows its newest 500 lines
    (`Page.STORY_KEPT`), so the drawer never lays out an unbounded list.
  - **Leads**: the clues found, those of one secret on one card, the newest secret first. A clue found since the leads were last looked at wears a **New** pill, and the Leads tab reads "Leads •"
    ("Leads, with new clues") while one does and the tab is not shown. Clues are seen when the leads are put away,
    by closing or by turning to Story; those of a run just begun or taken up again are no news. With none: "No leads
    yet. The clues you find are kept here."
  - **Keyboard and screen reader**: the tabs are `Role.Tab` with `selected`, the drawer a pane titled "Journal"; the
    open tab takes the focus when the drawer opens, Ctrl+J inside it puts it away and Ctrl+S saves as on the page.
- **The notice line** (`ui.frame`: `Notice`, `NoticeLine`). An error the player can act on is told in plain words,
  at once (an assertive live region), with what went wrong folded under a **Details** button, read out as hidden or
  shown, one line a detail. Used for: an adventure that cannot be opened, on its setup and on the game screen ("This
  adventure couldn't be opened.", the content's issues as details); a save that cannot be taken up ("This save
  couldn't be opened. It may be damaged, or from an older version of the adventure.", what the saves said or each
  finding as details; a save whose adventure cannot be opened says the adventure's words, with its issues); a save
  that could not be deleted ("… couldn't be deleted.", what the store said as details); a save of the player's that
  failed ("Not saved.") and the failed autosave ("Autosave failed."), each with what the store said, or why the name
  could not be kept, as details. "✓ Saved" stays a polite note.

Deliberate differences, with their reasons:

- **The whole story is told again after a load.** The plan's row asks for a journal that survives a load, so `story` is folded from the whole log.
- **The notice is the screen's own**, under its heading, not a global bar hung from the top bar, and it is not
  put away by Esc or a click: each screen with an error shows it where the work failed, and it goes with the screen.
  Whether its details are unfolded is the line's own `rememberSaveable` state, like a scroll, not screen state: it
  opens nothing over the screen and the game does not wait on it.
- **The Journal button toggles**. Focus moves into the journal when it opens and back with
  the platform's own handling when it closes; the party's and About drawers are unchanged.
- **On a phone the game screen's four buttons (five since C1's Menu) wrap** at the largest text sizes (a `FlowRow`), against section 3's "no
  wrapping row": in a plain row, "Restart" broke inside the word.
- **A save that could not be deleted says "<label> couldn't be deleted."**, with what the store said under Details.
  Naming the save says which one, and trying again would not help a store that refuses.
- **A failed save's plain line is plain**: "Autosave failed." and "Not saved.", with what the store said under
  Details, not in the line: a store's message can carry absolute paths and the system's own errors. "Not saved." is now a notice, told at once like the others, where
  U3 made "Not saved: …" a polite note: the player's save did not happen and the next press of Save is theirs to make.
- **The drawers open below the game screen's heading row on a desktop or tablet** (the coordinator, 2026-12-08, in
  the fix round), still over the page and undimmed as decision 10 says: drawers hung from the top would cover
  the buttons that open them, so a button that toggles could not be pressed by pointer. The Party button toggles too,
  and opens its drawer in the journal's place; Save works while a drawer is open and leaves it open, and Restart asks
  in a drawer's place (U3 refused both while anything was open). About, opened from the top bar, still opens at the
  top and covers the game screen's buttons while it is open; it is not the game screen's.
- **On a phone a drawer's button does not toggle it**: the sheet is drawn in a window of its own over the screen, so a
  tap on the screen's buttons lands on the sheet's scrim, which puts the sheet away. Close, back, a swipe down and the
  scrim close it. The sheet opens at its full height (no half-open stop): half open, a long journal showed neither its
  header nor its newest line.
- **Not in the journal**: About (in the top bar) and a Rolls tab (U8's, with the rolls).

Owed, with why:

- **A save older than its content** (U3's row) was still not told: nothing computed a content hash in Kotlin, the
  Kotlin save held no plugin list (`engine-slices.md` 14.5, Later) and `SaveStore.read` returned no card. Built since
  in gap O17 (`engine-slices.md`, "Plugins a save was played with (O17)"): each save holds its run's plugins with their
  content fingerprints, and a changed one is told once on the page.
- **A line's actor** ("Ash: …") and **moment** (U2's owed items): `SystemView.line` gives a string,
  so an actor needs the seam to give one; D&D's view is the first that has speakers (U8).

Tests: `JournalHolderTest` (16, 19 after the fix round), `JournalTest` (20, 22 after it), `PageTest`'s story and leads, `NoticeLineTest` (7), and the
holders' refusals with their details (`PlayHolderTest`, `PlayKeptTest`, `SetupHolderTest`, `SavesHolderTest`). The
mutation round planted 35 defects across U4 (7 in the engine, 28 in the UI); three lived (a lead news only when all
its clues are, the journal opening with no page, the Leads tab marked while shown) and each has a test now.

Pictures (CI's baselines): `journal-story-desktop`, `journal-story-phone`, `journal-leads-desktop`,
`journal-leads-phone`, `play-refused-details-phone`; and the game screen's earlier pictures again, now with Journal
in the heading's row; `play-refused-desktop` with the notice's words and Details; `play-unloaded-desktop` with the
notice's colour ("This save is no longer there." has no details); and `play-autosave-failed-desktop`.

**Fix round** (after the validator failed U4). What it found and what was done:

- A long story scrolled the drawer's header away: with sixty lines Close and the tabs left the window on a desktop,
  and on a phone the sheet opened half way, showing neither the header nor the newest line. `Drawer` now keeps its
  title, Close and a fixed `head` (the journal's tabs) in place and scrolls only what is below them, on every width,
  and the phone's sheet opens at its full height. The party's and About drawers share it unchanged.
- The Journal and Party buttons could not toggle by pointer, the drawer covering them on a desktop and the scrim on a
  phone: the drawers now open below the heading row on a desktop or tablet (deliberate differences, above).
- The failed saves' plain lines showed the store's message; it is under Details now.
- The delete wording is recorded as a deliberate difference.
- Surviving mutants killed: clue order within one answer, only an answer's first clue, a clue found again dropped
  (`engine-slices.md` 47, Fix round); a run started again keeping the leads seen of the run before; a new page from an
  answer in flight closing the journal (it stays open: a player reading it should not lose it); the Journal button
  only while the run goes on (it is there at an ending); the autosave's notice made polite; the desktop drawer's pane
  title dropped.

Tests added: `JournalPlaceTest` (8: a sixty-line story on a desktop and on a phone, its Close and tab in view and
its newest line shown; the pane's title on a desktop; by pointer on a desktop, the Journal button putting the open
journal away, Party opening in its place, Save saving with it open), `JournalHolderTest` (3: a run started again,
the journal opened during an answer, the leads seen when the party's drawer takes the journal's place), `WhatIsOpenTest` (Party toggling, opening in the journal's place, Restart in a
drawer's place), `PlayKeptTest` (saving with the journal open, split from nothing saved over a question or at an
ending), `PlaySavingTest` (the failed saves' plain lines with the store's words under Details, the autosave's notice
assertive), `JournalTest` (2: the Journal button at an ending, Ctrl+S in the open journal saving, since the journal
holds the keyboard and Save now works over it). Every new test was proved by planting the defect it is
for and seeing it, and only tests about it, fail (19 plants in the UI, 3 in the engine). Pictures from CI: new,
`journal-long-desktop` and `journal-long-phone`, a sixty-line story; changed, `journal-story-desktop`,
`journal-leads-desktop` and `play-party-desktop` (the drawer below the heading row), `journal-leads-phone` (the
sheet's fixed head) and `play-autosave-failed-desktop` ("Autosave failed." with Details).

### U5. Sound and preferences

- **The audio spike is done** (decision 11, re-decided after its two trials): no library; our own sound port. U5
  builds it: the content's sounds as Ogg Opus only (the shipped OGG and M4A files converted once); one small Ogg
  demuxer in `commonMain`; the mixer; the speaker output for each platform (`expect`/`actual`), the desktop's now;
  and Concentus, vendored from its upstream source as a third-party module with its BSD licence, decoding on desktop.
  Android's `MediaExtractor` and `MediaCodec` and iOS's `AudioConverter` are written with the mobile port. Owed by
  the trials: a real iPhone and the oldest iOS that works; Android at runtime (`MediaCodec` may apply the codec delay
  itself, so pre-skip is not trimmed twice); the converter's priming read from its prime info; CRC checks and chained
  Ogg streams. The trials' code stays out of the repository; U5 writes its own.
- **Scope**: ambience per adventure, music, effects, recorded narration (decision 11), through that port; the Sound panel; the preferences store (4.2), desktop's `actual` only, which keeps the text size across
  launches. The dark scheme: a second `Palette` that U0 left out, following the system's dark mode.
- **Before**: `13`.

### U5 in detail

Built on `claude/kotlin-u5`: Concentus vendored (`d5053b9`); the shipped narration as Ogg Opus (`aa030f7`); the sound
port's core (`1940d86`); the engine's side (`c6b564e`, `engine-slices.md` section 49) and its docs (`8d2f1e9`); the
game heard, the Sound drawer and the preferences (`2864a64`); the dark scheme (`c30723f`); the ambience and the
mutation round (`cf62f61`).

- **The port, no audio library** (decision 11). All in `ui.audio`, shared code but for two `expect`/`actual` pairs:
  - **The Ogg demuxer** (`readOggOpus`): pages found by their capture pattern, each checked by its CRC-32; packets
    joined across pages; the Opus head (channels, pre-skip, output gain) and tags read first. A damaged page, or bytes
    between pages that are none, is passed over (`OggFlaw.Damaged`); bytes that end inside a page end the stream
    there (`Truncated`); a page of another stream, multiplexed or chained, is not read (`OtherStream`); bytes with no
    Ogg page, or a stream whose head is not Opus, are refused (`NotOgg`, `NotOpus`). Nothing is thrown and every loop
    moves forward, so damaged bytes never hang the game (`OggDamageTest`).
  - **The decoded source** (`OpusSource`): cuts the head's pre-skip from the start and trims the end to the last
    page's granule, applies the head's gain, and loops from the first packet when asked (music).
  - **The mixer** (`Mixer`): four buses, `Ambience` at 0.35 ducked to 0.3 of that, `Music` at 0.3 ducked to 0.35,
    `Effects` and `Narration` at 1; each sound with its gain and a straight-line fade; the buses and the one volume
    glide to a new level so nothing clicks; the game's requests carried out at the start of the next block, on the
    thread that renders, so a sound never changes halfway through a block. A sound that throws while it is read ends
    there and the rest play on. `Pcm16` clips to 16 bits for the speakers.
  - **The platform's two answers**: `opusDecoder(channels)` and `openSpeaker(fill)`. The desktop's decode with
    Concentus (`third-party/concentus`, vendored unmodified from lostromb/concentus at `9edc8dc`, BSD, its README
    pinning the commit) and play through a javax.sound `SourceDataLine` at 48,000 stereo frames a second, fed 1,024
    frames at a time on a thread of its own. Android's both return none and say so in their KDoc: every sound stays
    silent there, never pretending to play. No speakers that open means no `Accompaniment` at all.
- **What is heard** (`Accompaniment`, followed by the play screen through `Accompanist`, opened by `accompanied` for
  as long as the game is shown):
  - **The ambience**: a `Soundscape` made as it plays for each `Ambience` the session reports, from no file, as the old
    game made it with Web Audio: beds of looped white noise through biquad filters (`Biquad`, the cookbook's low,
    high and band pass, Q in decibels for the first two as Web Audio has it), held sine and triangle notes, slow
    sways (`Sway`), short noise bursts and falling pings at moments a `Random` picks (`Swell`, exponential like Web
    Audio's ramps), and a stone echo for caves and temples (`Echo`, 0.23 s, fed back through a 1,800 Hz low pass at
    0.4). Each of the ten places keeps its recipe's numbers. A change of place crossfades over 1.5 s; a place
    with no sound fades out; the ambience is ducked under a reading.
  - **The music**: `Mood.of(ambience, ended)` (calm, or darker in a cave, temple, storm or swamp; none once the story
    has ended), crossfading over 2 s, looped. The two pieces are Kevin MacLeod's (CC BY 4.0), loudness-normalised,
    cut to 100 s and re-encoded to Opus once; credited in About and in `credits.json`.
  - **The effects**: `Sting.between(before, after, begun)`: the page turning to a new scene, the ending's or the
    defeat's sound in its place, none for a run just begun, started again or loaded; Kenney's CC0 sounds, at half gain.
  - **The narration**: the session's `reading` read through `ReadSound` on the worker, played on its bus with the
    ambience and the music ducked under it; stopped by any answer and started again only by a new scene; a reading
    that is missing, damaged or cannot be decoded is silence, and the game goes on.
  - Every sound is read and decoded off the thread that draws, and each read is wrapped so a failure is silence.
    The game's own sounds (`files/sounds/*.ogg`, Compose resources) are read once each.
- **The Sound drawer** (`ui.frame.SoundPanel`), opened by a **Sound** button on the bar between A+ and About: the
  volume as a slider from 0 to 100 percent (said as "N percent"), and a box each for Ambience, Music, Effects and
  Narration, each a 48dp row that the whole row ticks, with a ring, sent up as it changes. A phone gets it as a sheet, a desktop as the drawer.
- **The preferences** (`ui.preferences.Preferences`): the text size, the sound settings and the window's size, kept
  as `key=value` lines (`text-size`, `volume`, `ambience`, `music`, `effects`, `narration`, `window=WxH`). Each is
  read on its own: one missing or damaged is the game's own and the rest are kept; a volume past its ends is taken
  at the nearer one; a key the game does not know, or a line that is none, is passed over. The desktop keeps them
  in `preferences.txt` beside the saves (`PreferencesFile`, `reroll-app/desktop`): written to a file beside it and moved
  into place, so a game stopped mid-write leaves the old file whole; a file that cannot be read is the game's own, one
  that cannot be written is not remembered and applies for now. The window opens at its kept size.
- **The dark scheme** (`ui.look.Scheme`): a night scheme beside the day's, read through `LocalScheme` by the
  composable `Palette`; `ReRoll` follows the system's dark mode (`isSystemInDarkTheme`), `BookTheme` defaults to day
  so tests are the same everywhere. Every text and ring is checked at AA by `ContrastTest`, for both schemes.

Deliberate differences, with their reasons:

- **The Filled button's ring in the dark** is a dark band inside the gold button (`brass` #17130F), not a light ring
  around it: no one colour stands 3:1 against both the gold button and the dark page, and the band does against the
  button, which stands out from the page itself. `ContrastTest` checks the button or its ring against the page.
- **No voice picker**: the shipped clips are one voice (`af_heart`), and narration is clips only (decision 11).
- **No narration Pause or Skip**: the reading stops at an answer or when Narration is turned off.
- **A drawer, not a dialog** (`docs/ui-reference/13-sound-panel.webp`): the
  Kotlin frame shows its panels in drawers (decision 10), so the page stays in view beside it on a desktop.
- **Close, not Done**, at the head of the Sound drawer, as every drawer of the frame has it.
- **No narrator note about a downloaded voice**: a line says narration is quiet where a scene has no recording.
- **One button on phones, sound at most one click away** (the owner's decision, 2026-12-08, made in the fix round
  below). With Sound a fourth button, A−, A+, Sound and About filled a 400dp bar at the largest text size, and the
  game's name was cut to nothing. On a phone the bar now has one Settings button. It opens a single drawer with the
  Sound panel at its top and About below it. Desktop and tablet keep Sound and About.
- **The soundscape has no recorded run to compare with.** It
  keeps its recipes' numbers; the filters, ramps and echo are tested against their published definitions (the
  cookbook biquad's level at and away from its frequency, an exponential ramp's ends, the delay's time); and its
  moments are random by nature, so the tests check properties (every place heard, both ears alike, never ending).
- **The music starts from its beginning** when its mood comes back.
- **No migration of ambience and music from a single "effects" setting**: no Kotlin preferences existed before.
- **The game's own sounds** are UI resources (Compose's `files/`), not content, since every adventure shares them.
- **Preferences in a plain file**, not `java.util.prefs`: shared code reads and writes the text, and the desktop's
  file sits beside the saves, so a player can find, move or delete it.

Owed:

- **Android and iOS**: Android's `MediaExtractor` and `MediaCodec` decoder and its `AudioTrack` speaker, minding that
  `MediaCodec` may apply the codec delay itself so pre-skip is not cut twice; iOS's `AudioConverter` with
  `kAudioFormatOpus` and its priming read from its prime info, a speaker through `AVAudioEngine`, a real iPhone and the
  oldest iOS that works (decision 11).
- **The private books repository's sounds** need the same one-time conversion to Ogg Opus there (its narration clips
  and any sound it ships); this repository never reads it.
- **Chained Ogg streams**: a stream chained after the first is not read (`OtherStream`); no shipped sound is chained.
- ~~**A fight's music and ducking, and the level-up, rest and shop sounds**~~: the fight's cue sounds built in U9d-2,
  the rest, shop and coin sounds and the fight's music in U12c; the level-up sting waits on the D&D track's "Level up!"
  moment ("U12c in detail").
- ~~**The motion preference** (decision 9's reduced motion on the desktop, U2's note)~~: the system's own setting is
  followed since gap C32; an in-game setting is still open.
- ~~**A Kotlin narration tool** (#240), writing Ogg Opus from the start~~: built, `./gradlew :reroll-tools:cli:narrate` ("The narration tool in detail").

Tests (each important one proved by planting its defect and seeing it fail; the last round planted 47 defects in
the sound, preferences and scheme code, and `Preferences.read`'s `limit = 2` split is the one left, equivalent, since
a value holding `=` is refused either way): new,
`OggDemuxerTest` (6), `OggDamageTest` (11), `OpusHeadTest` (5), `OpusSourceTest` (8), `Pcm16Test` (2), `MixerTest`
(12), `DesktopDecodingTest` (4, against ffmpeg's own decode of the same files), `BiquadTest` (8), `EchoTest` (3),
`SwellTest` (3), `SoundscapeTest` (4), `AccompanimentTest` (15), `MoodTest` (2), `StingTest` (8), `PreferencesTest`
(8), `SoundPanelTest` (4), `AccompaniedPlayTest` (4), `PreferencesFileTest` (5); changed, `ContrastTest` (both
schemes), `FocusTest` (the Sound button), `DrawerTest` (the phone sheet's tests open the short Sound sheet, since the
About sheet with the sounds' credits fills the window), `PicturesTest` (+4) and `PlayPicturesTest` (+2),
`PackageGraphUiTest` (+2, the UI's desktop code may name desktop Java, its shared code may not). Pictures: new,
`sound-desktop`, `sound-phone`, `sound-dark-phone`, `shelf-dark-desktop`, `play-road-dark-desktop` and
`play-road-dark-phone`; changed, every picture with the bar (the Sound button and its gold rule), `drawer-desktop` and
`drawer-phone` (the sounds' credits) and `type-sheet`.

#### U5 fix round

The validator failed U5 at `ad80bcd` with six findings and nine further notes. What changed:

- **A damaged packet no longer silences everything.** Concentus checks itself with Java assertions that throw an
  `AssertionError` whether or not assertions are on, and one such packet ended the speakers' feed. The desktop
  decoder now takes an `AssertionError` as a damaged packet. When a sound's read throws, the mixer ends that sound
  and the rest play on. An exception or a failed check stops there. Anything else is passed on once the sound is
  gone, for the platform to judge, since shared code cannot name a failing machine. The desktop's speakers play a
  block of silence for a mix that fails and ask for the next. Only a `VirtualMachineError` or the line's own failure
  ends their feed.
  Tests: `DesktopDecodingTest`'s "a packet that trips the decoder's own checks is decoded as damaged rather than
  thrown" and "… is passed over and the other sounds play on" (the validator's 389-byte file, `a-tripping-packet.ogg`).
  `MixerTest`'s "a sound that fails one of its own checks ends and the others play on" uses `TrippingSource`.
  "A sound that throws what no sound should is passed on" and "… is ended first and the others play on" use
  `UnfinishedSource`.
- **The window's size is clamped.** `Preferences.Window` holds 360 by 480 up to 7680 by 4320. A kept size outside
  that is read at the nearer end (`Window.within`), and the window opens no larger than the screen's room for it.
  Test: `PreferencesTest`'s "a window's size beyond its ends is taken at the nearer one", both ends and one side alone.
- **Concentus's BSD notice is in About**, under Code, with its copyright, conditions and disclaimer. Test:
  `DrawerTest`'s "about carries the licence of the code the game's sounds are decoded with". The installers
  carry the repository's `THIRD_PARTY_NOTICES.md`, which holds Concentus's licence, in the resources they install
  beside the game. Added after U6 reached `main`; `BundledNoticesTest`
  checks the installers' resources hold it as it stands.
- **The duck is released when a reading ends by itself**: `AccompanimentTest`'s "the place comes back up once a
  reading has ended by itself" fails with the narrator's `onEnd` emptied.
- **Preferences are written whole beside the file and moved into its place.** A failed write leaves no temporary file.
  Writes happen off the thread that draws, half a second after the preferences stop changing, and once more as the
  game quits. Writes go one at a time, so the write made as the game quits lands last. Tests: `PreferencesFileTest`'s "preferences are written whole beside the file and moved into its place,
  never written into it" compares the file's key before and after, and is skipped where the file system has none.
  "Preferences written where a folder full of other things stands leave nothing beside it" covers a failed write.
- **The dark scheme follows the system**: `SystemSchemeTest` shows the game with the system's scheme set dark, then
  light, and passes no `dark`. It reads the scheme through `LocalSystemTheme`, which Compose marks internal and means
  to hide; the test must change when Compose does.
- **Ogg packets are joined in linear time** into room that doubles as it fills. A packet over 64 KiB, more than any
  Opus packet holds, is passed over as damage. The pages checked against their checksums are bounded at 16 times the
  bytes plus 1 MiB, so a run of false page starts is given up on. A granule position before the pre-skip, however far,
  gives no frames rather than overflowing. Tests: `OggDamageTest`'s "a packet longer than any opus packet is passed
  over as damage and the packets after it are read", "a long run of false page starts is given up on before each is
  checked" and "a granule position as far before the start as can be is heard as nothing".
- **A place's noise is made off the thread that draws**, and a place made after another was asked for is not heard.
  Test: `AccompanimentTest`'s "ambience turned off while its place is still being made is not heard". **The speakers
  are still opened on it**: the play screen's holder takes its accompanist once, as it is made, so speakers opened
  later would go unheard by a run already under way. Opening them off that thread needs the holder to be told when the
  accompanist arrives, which is more than this round's scope.
- **The music guard and the speakers' release are tested**: "music turned off while its piece is still being read is
  not heard" (`AccompanimentTest`) and "the speakers are let go once the game is no longer shown"
  (`AccompaniedTest`, with `ClosingSpeaker`).
- **Rule 9**: the tolerances in `DesktopDecodingTest`, `MixerTest`, `OpusHeadTest` and `BiquadTest` are named under
  Given, and the tests asserting two things are split in two.
- **The phone bar** (the owner's decision, 2026-12-08: "one button on phones, sound at most one click away"). On a
  phone, A−, A+ and Settings are the bar's buttons. Settings is a plain word beside the text size and is at least 48dp,
  and a screen reader hears "Settings: the volume, what is heard, and about the game". "Menu" was passed over, since the
  game already calls the shelf the menu ("Back to the menu"). Settings opens one drawer with the Sound panel at its
  top, its volume and four boxes usable at once, then About under its own subheading, reached by scrolling. Desktop and
  tablet keep Sound and About as they were. The settings sheet fills a phone's window, so two drawer tests changed.
  "On a phone the drawer is a sheet that comes up from below" now looks four frames into the sheet's rise. "A tap above
  the sheet puts it away" became "a swipe down puts the sheet away on a phone", since no room is left above the sheet.
  Tests: `SettingsTest` (4) covers the phone bar's one button, the desktop bar unchanged, the volume shown with no
  further press, and About below the sound. `TouchTargetTest`'s "every control of the frame and the open settings is a
  fingertip wide and tall on a phone" checks the sizes. At the largest text on a phone, the game's name now shows
  whole beside A−, A+ and Settings (`shelf-phone-largest-text`, `play-road-phone-largest-text`). The phone tests in `DrawerTest` and `PicturesTest` press
  Settings. The pictures `drawer-phone` (now the end of About, scrolled to in the settings sheet), `sound-phone`, `sound-dark-phone`
  and every phone picture with the bar change.
- **The Sound panel's slider** uses the `SliderState` overload in place of the deprecated one. That overload leaves
  moving the thumb to its caller, so the panel sets it from the settings. Test: `SoundPanelTest`'s "the volume slider
  stands where the volume set leaves it".

Each new test was seen to fail with its defect planted: the decoder's and the mixer's catches, both ends of the
clamp, the licence, the narrator's end, the music and place guards, the speakers' release, the system's scheme, the
packet cap, the checking bound, the granule guard, the temporary file's removal, a write straight into the file, and
in the mixer a failing sound kept, a failure swallowed, and a failed check passed on, and in the slider its change
dropped and its thumb left where it was, and for the phone bar its branches swapped, the sound left out of the
settings drawer, About left out, and About put above the sound (26 defects, all caught). The
speakers' feed going on past a failed mix has no test, since it needs a sound device.

The test counts in "Tests" above are as of `ad80bcd`. This round adds, by class:
- `DesktopDecodingTest` +3: the tripping packet twice, and a test split.
- `MixerTest` +5: one tripping source, two unfinished, and two tests split.
- `OggDamageTest` +3.
- `AccompanimentTest` +3.
- `PreferencesTest` +1.
- `PreferencesFileTest` +2.
- `DrawerTest` +1.
- `SoundPanelTest` +1.
- `TouchTargetTest` +1.
- `SettingsTest` (4), new.
- `AccompaniedTest` (1) and `SystemSchemeTest` (2), both new.

#### U5 second fix round

The validator's second look, at `165d350`, confirmed the first round's six fixes and found four more, with five
further notes. What changed:

- **Tags of any size are read.** The 64 KiB cap held the head and tags too, so a sound whose tags carry a cover
  picture was refused as not Opus. Only audio packets are capped now. The head and the tags may be as long as the
  most the game reads of any one file, 16 MiB. Test: `OggDemuxerTest`'s "tags longer than any audio packet, as a cover
  picture makes them, are read past to the sound", over tags of 100,000 bytes laid on pages by `withTagsOf`.
- **The speakers stop feeding a line that fails quietly.** Java's line can take less than a block, or nothing,
  without throwing, when its device fails or stops. The feed ignored that and mixed as fast as the processor allowed.
  A write that takes less than a whole block now ends the feed and lets the line go. `LineSpeaker` takes the write and
  the release as functions, so a test can stand in for the line. Test: `LineSpeakerTest`'s "a line that takes less
  than a whole block is fed no more and let go", with `ShortLine`.
- **The desktop's preferences are kept by `PreferencesKeeper`**, out of `main`. It holds what the player chose and
  what the window was made, writes them half a second after they stop changing, and writes them once more as the
  game is left. A write already under way when the game is left finishes first, and none starts after. The window's
  size comes from **`ScreenRoom`**: it opens within the screen's room, and on a screen smaller than 360 by 480 the
  screen wins, both for the opening size and for the least the window may be made. Every way out (closing the window,
  ⌘Q, Quit after asking, and the update's hand-over) goes through the keeper's `quit`. Tests:
  - `PreferencesKeeperTest` (4): only the last of several changes is written once they settle, with the window kept;
    the window's size is held within its least; quitting writes before the game is left and nothing after; and a
    write held halfway finishes before the quit's write, which lands last.
  - `ScreenRoomTest` (4): a kept size cut to a smaller screen, the first opening, the least on a large screen, and
    a screen smaller than the least window.
- **The tablet bar is tested.** `SettingsTest`'s "on a tablet the bar keeps sound and about and has no settings
  button".
- **Writes are checked to be whole.** The test that compared the file's key is replaced: `PreferencesFileTest`'s
  "preferences read while others are written are always the old or the new, never none or half of one" reads the
  file over and over while 2,000 writes go on. Writing into the file in place lets it read a missing or half-written
  file.
- **Sounds over a mebibyte are read whole**: `OggDemuxerTest`'s "a sound of more than a mebibyte is read whole" (tags
  of 1,200,000 bytes), which fails with the checking bound's per-byte term dropped.
- **A granule position inside the pre-skip gives no frames**: `OggDamageTest`'s "a granule position inside the pre
  skip is heard as nothing" (granule 100, pre-skip 312).
- **The bar's drawers are one at a time** (`BarDrawer`), and none stays open once the window is made a width whose
  bar has other buttons. Narrowing or widening the window no longer carries the phone's Settings onto the desktop bar.
  Test: `SettingsTest`'s "settings open on a phone close as the window is widened and sound then opens alone", which
  widens the window the game is told it is in (`StretchedWindow`).

Each new test was seen to fail with its defect planted, each alone (14 defects, all caught):
- the head and tags held to the audio cap;
- the checking bound's per-byte term dropped;
- the granule guard at nought;
- a short write ignored, which spins the feed (the test fails it from a separate thread within five seconds, since
  the spinning feed would not hear an interruption);
- the drawer kept across widths;
- the tablet put on the phone's bar;
- the window dropped from a change chosen;
- the moment of settling skipped;
- the quit's write left out;
- the quit's write not waiting for one under way;
- a write let through after the quit;
- the screen's room not capping the opening size;
- the least size held over a small screen;
- a write made in place.

This round adds, by class:
- `OggDemuxerTest` +2.
- `OggDamageTest` +1.
- `SettingsTest` +2.
- `LineSpeakerTest` (1), `PreferencesKeeperTest` (4) and `ScreenRoomTest` (4), all new.
- `PreferencesFileTest`: one test replaced.

### U6. Installers and updates for the three desktop systems

- **Scope**: Compose's packaging (decision 14) on a CI matrix of macOS, Windows and Linux runners (hosted only), on
  tags and on demand; the app's icon and name; no paid signing (no Apple Developer account, no Windows certificate),
  and release notes that say how to open an unsigned build. Desktop only: app-store builds for phones are a separate
  decision when the port starts.
- **Automatic updates, at no cost** (decision 14): first check whether Hydraulic Conveyor's free licence for
  open-source projects applies to Re-roll. If not, design the updater of our own that decision 14 sketches (a
  `latest.json` on GitHub Releases, the installer for the OS, its Ed25519 signature checked against a public key in
  the app, then the installer), with the update key kept as Lorekeeper's is.
- **Owner gets**: an installer for each system, and an update reaching an installed copy.
- **Owner's question**: none; decision 14 answered the signing question (no paid signing). U6 raised one about
  Conveyor and made two small choices of its own, marked below.

### U6 in detail

Built on `claude/kotlin-u6`: the installers (`bd9001b`), the release workflow (`14b6eb7`), the update use cases
(`7bb316c`), the releases adapter (`1a941f7`), the offer over the shelf and the desktop's wiring (`8719a80`), and the
docs (`dc630df`, this section). The validator's fix round (below, "The fix round") signed `latest.json` itself,
bounded every download, added Cancel, kept the update key to tag runs in the `release` environment, and built in the
owner's public key.

**Conveyor first, as decision 14 asked** (checked 2026-12-08). Hydraulic's pricing page says "Any project released under
an OSI-approved license can use Conveyor gratis" (https://hydraulic.dev/pricing.html); Re-roll is GPL-3.0-or-later,
which is OSI-approved, so the free licence applies. Its FAQ (https://conveyor.hydraulic.dev/latest/faq/) asks an
open-source project to set `app.vcs-url` and to say, somewhere visible, that the app is packaged with Conveyor, with a
link; its terms, section 2.6 (https://hydraulic.dev/eula.html), say the same. Neither page says how an open-source
project gets its licence key. It is not plainly simpler here, though: with no bought certificates
(https://conveyor.hydraulic.dev/latest/configs/keys-and-certificates/), Conveyor signs with a self-made certificate and
installs through a terminal command on macOS (a script that copies the app and clears its quarantine flag), and on
Windows an administrator must trust that certificate, players without one getting no automatic updates. It would also
replace the DMG, MSI, DEB and RPM that decision 14 chose, building everything from one machine with a closed tool. So
U6 built the updater of our own. **Owner's question:** keep our own updater (built, recommended), or move to Conveyor
under its open-source licence, with the "Packaged with Conveyor" line and the terminal installs above.

**The archives** (issue #294 replaced decision 14's DMG, MSI, DEB and RPM): `createDistributable` puts the app and its
Java runtime in one folder (`build/compose/binaries/main/app/`), which the release zips on macOS and Windows and tars on
Linux, as `Re-roll-<version>-<platform>.zip` or `.tar.gz`. The player unpacks it and starts the app from the folder;
saved games and settings live outside it. Each archive is unpacked and started on the OS that built it before anything is
published. None is signed, and the release notes say how to open each.

- **Owner decision taken by U6, marked:** the Kotlin game's version starts at **1.0.0**, kept in
  `gradle.properties` (`reroll.version`): macOS refuses an app whose version starts with 0 (tried: jpackage
  fails on 0.1.0). Change it there.
- **Owner decision taken by U6, marked:** a release of the Kotlin game is tagged **`kotlin-v<version>`**.

**The release workflow** (`.github/workflows/kotlin-release.yml`): each archive built, unpacked and started on its own GitHub-hosted runner
(`macos-latest` for Apple silicon, `macos-15-intel` for Intel Macs, `windows-latest`, and `ubuntu-22.04` for the Linux
tarball, so it runs on older glibc too), never the self-hosted ones. A first quick `version` job reads `reroll.version` and fails a tag that is not
`kotlin-v<that version>` before anything is built. `.github/scripts/latest-json.sh` then writes `latest.json`:
`{"version": "1.0.0", "platforms": {"<platform>": {"url": …, "sha256": "<hex>", "size": <bytes>}, …}}`, the platforms
being `darwin-aarch64`, `darwin-x86_64`, `windows-x86_64` and `linux-x86_64`; signs the file's
exact bytes with the update key (raw Ed25519, `openssl pkeyutl -sign -rawin`) into `latest.json.sig`, 64 raw bytes;
and checks the signature back against the key's public half. On a tag, the `publish` job does so with the key, in the
`release` environment, and makes a draft release of the archives, `latest.json` and `latest.json.sig`, with notes
on opening unsigned builds, and the owner publishes it. Run any other way, by hand or from CI with the `installers`
input (`gh workflow run ci.yml --ref <branch> -f installers=true`, since GitHub dispatches a workflow by name only once
it is on `main`), only the `preview` job runs: it never sees the key (no environment, and the secret is passed only
when `github.ref_type` is `tag`), signs with a throwaway key, and keeps `latest.json`, `latest.json.sig` and the
throwaway key's public half (`throwaway-key.txt`) as the run's `latest-json` artifact, publishing nothing. The key is
the `RE_ROLL_UPDATE_KEY` secret; a tag run without it fails, and so does one whose key's public half is not
`RELEASE_KEY` in `Updates.kt`, so no release goes out that every installed copy would refuse. `publish` checks the
repository out without keeping its credentials (`persist-credentials: false`).

- **`gh workflow run kotlin-release.yml --ref kotlin-v<version>`** also runs `publish`, since the ref is a tag; that is
  as safe as pushing the tag, because it builds and signs the tagged code.
- **A tag pushed before the owner's step 2 below**: GitHub makes the `release` environment the first time a job names
  it, with no rules, so that first `publish` runs unguarded and signs with the repository-level secret. Step 2 sets the
  rules and moves the secret; do it before the first tag.

**The updater** (`engine-slices.md` section 50 has the ports and use cases): `latest.json` is fetched from the newest
release and read only once its signature checks, each fetch bounded in size and time. When it lists a newer version with
an archive for this computer (`ThisComputer`: a Mac's processor, or Windows or Linux on x64), the player is offered it,
and on Download the system's opener (`open`, `explorer`, `xdg-open`) opens that release's page in the browser. The game
downloads no archive.
- **The player is asked** (`ui.update`), over the shelf only, never during a run: "Re-roll 1.2.0 is ready", with the
  size of the download, **Not now** the prominent answer (putting the question away answers Not now too) and
  **Download** the plain one, as `Confirmation` asks. Not now puts it off until the next launch.
- On Download, "Opening the page of Re-roll 1.2.0…" shows with a **Cancel** button (or the dialog's own dismiss, Escape
  on a desktop, which the tests cannot press; never a tap beside it), which stops the wait and goes back to the shelf.
  `InstallUpdate` opens the release's page (the archive's address up to its tag) with the system's opener, its output
  let go: `open` on a Mac, `explorer` on Windows, `xdg-open` on Linux. The game waits up to five seconds for the
  opener's answer; one that answers non-zero (Windows' `explorer` answers 1 even when it worked, so its answer is
  ignored there) or cannot start is told as "The download page couldn't be opened." with why under Details. Once the
  page is open the game says "The download page is open in your browser." and stays open, with OK; a Cancel that lands
  once the page has opened says so all the same. The player unpacks the archive over the old folder and starts it,
  and the game keeps nothing in that folder.

Deliberate differences and limits, with their reasons:

- **It asks before installing and never updates during a game.**
- **`latest.json` is signed**, rather than each archive: a `latest.json` changed after signing (a newer version written over an old release, to offer its old archive as an upgrade) is refused, and one replayed whole from an old release is that old release and offers
  nothing, since it is not newer. A new release published between reading `latest.json` and its signature fails that
  launch's check; the next one reads both of the new release.
- **`releases/latest` is the repository's**: if the newest published release has no `latest.json`, installed copies
  see a 404 and nothing more until the next Kotlin release.
- **The player downloads and unpacks the new release** (issue #294): the game opens its release page in the system's
  browser and installs nothing itself, so nothing needs admin rights.
- **No archive for Linux or Windows on ARM**: GitHub's ARM runners are free for public repositories, but nothing has
  asked for them yet, and such a machine is offered nothing (`platform` is none). The x64 Windows build runs on ARM
  Windows.

Owed, with why:

- **An update reaching an installed copy** (the slice's "Owner gets") can be shown only once two releases are
  published. Each piece is tested (below), and the workflow's script was tried end to end: its `latest.json` and
  `latest.json.sig`, served on this machine, were read and verified by `GitHubReleases` with the script's key, each
  installer downloaded and accepted by its hash, and the same files refused under another key.
- **The installed apps on Windows and Linux** were built by CI and not opened on a machine.

**The owner's steps for the update key**:

1. Done (2026-12-08): the owner made the Ed25519 key pair, keeps the private half outside the repository, and set it as
   the repository secret `RE_ROLL_UPDATE_KEY`. Losing it means installed copies can no longer be updated.
2. **To do, before the first tag: guard the `release` environment and move the secret into it**, so only a reviewed
   tag's `publish` job can read it:
   - create the environment: Settings, Environments, New environment, `release`;
   - under Deployment branches and tags, choose Selected branches and tags and add the tag rule `kotlin-v*`;
   - under Deployment protection rules, tick Required reviewers and add yourself, so each release waits for you;
   - add a tag ruleset (Settings, Rules, Rulesets, New tag ruleset) targeting `kotlin-v*` that restricts creating,
     updating and deleting those tags to you (the repository admin role as its bypass list);
   - `gh secret set RE_ROLL_UPDATE_KEY --env release --repo yonatankarp/re-roll < re-roll-update-key.pem`;
   - then delete the repository-level one: `gh secret delete RE_ROLL_UPDATE_KEY --repo yonatankarp/re-roll`.
3. Done: the public half (`openssl pkey -pubout -outform DER | base64`) is `RELEASE_KEY` in
   `reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/Updates.kt`; tests pin its value and check it
   parses as an Ed25519 key, and `publish` refuses a key whose public half differs.
4. Each release: set `reroll.version` in `gradle.properties`, merge to `main`, push the tag
   `kotlin-v<that version>`, check the draft release, and publish it, marked latest.

Tests: `CheckForUpdateTest` (8), `InstallUpdateTest` (6), `VersionOrderTest` (2), `LatestJsonTest` (6: every
platform, some, an unknown one passed over, twelve malformed files each a typed failure, one bad installer first, in
the middle and last, every cut-short file a failure and never a throw), `ReleaseKeyTest` (5: a good signature, one
byte changed, another key, signatures that are none, keys that are none; each with a key made in the test),
`GitHubReleasesTest` (7, against a releases page served on this machine: the latest link followed, a 404, no server,
a signed download, a tampered one, a missing one, an address that is none), `UpdateHolderTest` (13), `UpdateOfferTest`
(4: offered over the shelf, Download opening the page and saying so, Not now opening nothing, an update found
during a run not shown over it), `ThisComputerTest` (4) and `UpdatesTest` (4).

The mutation round planted 21 defects, each alone, and each was killed by the tests written for it: the version order
without its patch, or minor before major; the same version offered, an older one offered, any platform's archive
offered; an `http` archive accepted; a signature that is none accepted; an update opened unasked, opened twice, put off
while opening, a refused one's notice kept; Not now opening a page, the offer drawn over a run; a build without the
key still looking. (The planted defects of the download path, since removed, are not listed.)

**The fix round** (the validator's findings on `8248b56`, each fixed and tested):

- A download that stalled after its headers hung the Installing dialog for good, which had no button: the body is now
  read as it arrives, each part waited for no longer than the idle limit and all of it within the deadline, and Cancel
  interrupts the work. Tested against the page served on this machine: a line that never answers, one that stalls
  after ten bytes, one that trickles past the deadline, and a download interrupted while it waits.
- A branch's run by hand would have signed with the real key: the key now reaches only the tag-only `publish` job,
  under the `release` environment, and a branch run's `preview` job never names it.
- `latest.json` itself was unsigned, so an old signed installer could be offered under a newer version: `latest.json`
  is now signed whole and lists hashes instead (above). Tested: a version changed after signing refused, another key's
  signature refused, no signature refused, an old release's signed file read as that old release (which
  `CheckForUpdateTest` never offers), an installer whose hash is not the one listed refused, one longer than listed
  refused.
- `RELEASE_KEY` is the owner's public key, read with `parse`.
- Also: `latest.json` capped at 64 KiB; anything a use case throws told as a failure, never thrown on into the
  holder's scope; downloads only from GitHub's hosts over HTTPS, redirects included; a literal `latest.json` as the
  workflow writes it, its platform names written out rather than taken from the code; the "not over a run" test waits
  for the worker to finish rather than sleeping; tests that putting the offer away installs nothing, that a refused
  update never closes the game, that each installer goes into a new owner-only folder, and that the latest link is
  HTTPS; the installer named for the new version and deleted when it cannot be opened; the installer's output let go.

The fix round's mutation pass planted 26 defects, each alone, and each was killed by the test written for it: the
signature check skipped, read beside the wrong file; the hash check skipped; the size cap dropped, a longer installer
told as failed rather than tampered; the host check skipped, HTTP allowed; the idle wait, the header wait or the
deadline dropped; Cancel not interrupting, its cancellation swallowed into a notice, the job left running, Cancel
acting on any screen, no Cancel button; a throwing check or install thrown on; putting the offer away installing, a
refused update closing the game; one shared temp folder, the installer named for the installed version, kept when it
could not be opened, its output kept; the latest link over HTTP, a bad key crashing `main`; the Mac platform names
swapped.

**The last round** (the re-validation's should-fixes on `fc4e025`): `publish` checks the key against `RELEASE_KEY`, and
a test pins it; a listed size past 1 GiB is no installer; the deadline holds across redirect hops; tests for the four
mutants that had survived (a redirect loop stopped at five hops, a trickling `latest.json` given up at its own 30
seconds rather than an installer's 30 minutes, an endless body refused once past its size rather than read to the end,
a body given up let go of so the line stops sending), and one that a redirect's wait keeps within the deadline; `publish`'s checkout keeps no credentials. Its mutation pass planted 14 defects, each alone, and each was killed by the test written for it: the
size cap dropped or off by one; the hop deadline ignored; redirects followed without end; the size checked only once
the body ended; a body never let go of; the built-in key changed. (The download's own, the sweep and the installer's
opener, went with those paths.)

Tests now: `CheckForUpdateTest` (8), `InstallUpdateTest` (6), `VersionOrderTest` (2), `LatestJsonTest` (8),
`ReleaseKeyTest` (5), `GitHubReleasesTest` (25), `UpdateHolderTest` (17), `UpdateOfferTest` (8), `ThisComputerTest`
(11) and `UpdatesTest` (8).

Pictures (CI's baselines): `update-offered-desktop`, `update-offered-phone`, `update-installing-desktop`,
`update-installing-phone`, `update-refused-desktop` and `update-refused-phone`. There is no reference screen: the old
app had no updates.

### U7. The shown seam

- **Scope**: `SystemView` and the `application.shown` types for `lines`, `choices`, `party`, `playerDied`; d6's silent
  view; the composition root's line takes it; the black-box adapter fills `shown`'s `log`, `details`, `party` and
  `playerDied` from them; the game screen draws the log lines and grouped choices; the sheet drawer for a d6 run is
  empty and hidden.
- **Hot spots**: `Session`, `BoundTable`, the composition root, shared with the D&D Mac: announce the claim (7.2 of
  `architecture.md`).
- **Owner gets**: screenshots of the game screen with log lines and grouped choices from a fake.
- **Claimed**: by the U7 session on `claude/kotlin-u7` (2026-12-07), for the engine side below. The claim on tracker
  #239 is the coordinating session's to write; this session did not edit the issue.
- **As built, the engine side** (`engine-slices.md` section 42): `SystemView` (`line`, `choices`, `party`,
  `playerDied`), the `shown` types (`Line`, `ChoiceGroup`, `Sheet`), `Session.lines`, `choices`, `party` and
  `playerDied`; `BoundTable` takes the view and `installed(...)` takes it last; d6's `D6View` in
  `fixtures/system-d6-files`; the black box fills `shown`'s `log`, `details`, `party` and `playerDied`, and all 17 d6
  cases match them. `Sheet` holds what `shown.party` compares (actor, title, subtitle, summary rows, tags); its
  sections wait for the sheet drawer (U8).
- **Owed to U2**, since the game screen does not exist yet: the game screen draws `Session.lines` (a scene line as the
  scene's text, a system's line as a smaller line under it) and `Session.choices` (a heading over each titled group,
  numbered across groups in the order drawn); the sheet drawer for a d6 run, whose `party` is empty, is hidden; and
  the screenshots of both from a fake `Session`. U7 is ticked when they land. **Landed with U2** ("U2 in detail"):
  the pictures `play-fight-desktop` and `play-fight-phone` show the log lines and the grouped choices, and the d6
  runs in `reroll-app/desktop` show no Party button.

### U8. D&D's screens against recorded data

- **Scope**: the sheet drawer (rows, tiles, marks; party tabs; stow and equip as answers), character creation (ways
  in, ready heroes, the question, build steps with the hero card, steppers, review, name), the treasure card, the
  shop, the camp and rests, level-up, the Rolls tab, undo for Story difficulty. Each drawn from view data recorded
  for `goblin-ambush`, as test fixtures.
- **Split** (2026-12-08): U8a, the seam the screens share, built first and alone; then the screens, none of them
  editing the port. Creation ships with suggested names only and no undo, and the camp's rests wait on S10 ("U8a in
  detail"; S10's engine side is built since, "S10" below, and S8's, "S8. What the UI owes for the hero's name").
- **Before**: `05` to `08`, `11`, `12-journal-rolls`, `15`, `30` to `32`, `40`, `41`, `43`, `49`, `50`, `51`.
- **Owner's question**: none beyond decision 10.

### U8a. The seam for D&D's screens

- **Scope**: what U8's screens read of a session, built alone so the screens can follow in parallel without editing
  the port: the `shown` types (a sheet's sections, rows and answers; `Card`, `Shop`, `Creation`, `Roll`),
  `SystemView`'s `card`, `shop`, `creation` and `roll`, `Session`'s `card`, `shop`, `creation` and `rolls`, d6's empty
  answers, the fake `Session`s, and the goblin ambush's recorded views as test fixtures. No screen.
- **Claimed**: by the U8a session on `claude/kotlin-u8-seam` (2026-12-08).

### U8a in detail

Built on `claude/kotlin-u8-seam`: the seam (`9f33415`, `engine-slices.md` section 51), the recorded views and their
reader (`12169f4`), U5's loose ends (`51cf7ef`), and the mutation round's test (`cfb7712`).

- **The types** (`application.port.input.shown`), each list copied in, each closed set an enum:
  - **`Sheet`** gains `sections`. A `Section` has a title, a `Layout` (`List` of rows, `Boxes` for tiles such as the
    abilities, `Marks` for ticked rows such as proficiencies, with the `mark` drawn), and `Row`s. A row has a label, a
    value, an optional detail and note, `marked`, and an optional `Answer`: the option it gives (stow, equip, drink,
    attune), its label, a `hint` saying when it can be given, and `offered`.
  - **`Card`**: a moment above the choices (treasure found, spoils): a title, an `Icon` (`Coin`), lines and a footer.
  - **`Shop`**: drawn in place of the choices: the merchant, the purse, `Ware`s to buy and to sell (name, summary,
    price, a note, and the option that buys or sells it, none where the player cannot), and the option that leaves.
  - **`Creation`**: a step of making or levelling a hero, drawn in place of the choices: the steps along the top
    (`Done`, `Current`, `Todo`, each with the option that goes back to it), a heading and intro, its `Choice`s drawn as
    cards (selected, recommended), the summary rows, the ways in (`Door`s, with the question asked behind one), the
    groups of picks (`Cards` or `Chips`, folded or not), the steppers of the ability scores, the hero card (title,
    numbers, abilities, strengths), the review rows (each with the option that changes it) and the button onward.
  - **`Roll`**: a line of the journal's Rolls tab: who, what, the arithmetic, and `Success`, `Failure` or `None`.
- **The ports**: `SystemView`'s new members answer none unless a system draws them, so `D6View`, the test views and
  `DndView` compile unchanged and d6 answers empty. `Session.rolls` is a list for each input, the start first, worked
  out over the log against the state before each entry, so a loaded or replayed run lists the same rolls. Only the
  system's own events are asked for a roll: the dice are the system's, and an event every system
  shares (a foe beaten, a fight begun) rolls none.
- **Each row's answer is worked out by the session**: offered only where the decision waited on is the sheet's actor's
  and accepts the option; otherwise kept, not pressable, if it has a hint, and dropped if not. A stow or equip is then an
  answer through `AnswerDecision` like any choice, and the screen reckons nothing.
- **Where the fixtures came from**: recorded headless (with the D&D UI, `plugins` as the
  only root) over the shipped `goblin-ambush` at the default
  difficulty (normal), the view it gave after each input mapped into `testing/dnd-views/goblin-ambush`, 20 JSON
  files. Recording twice gave the same bytes. Enough to bring a Kotlin run to the same
  moments (U10):
  - **Seed `u8a`**, the inputs in order: `srd52:pregen/wizard`, `0`, `done`, `0`, the fight, `done`, `arcana`,
    `srd52:spell/burning-hands`, `rest:short`, `gear`, `attune:srd52:item/ring-of-protection`, `done`, `finish`, `2`,
    `buy:srd52:item/dagger`, `leave`. The fight is answered, for as long as one is on, with the first listed choice in
    the `Attacks` group, else `pass`, else the first that is neither `move` nor `flee`. An input not on screen (a typed
    answer) is given to the game directly.
  - **Seed `u8b`**: `build`, `species:srd52:species/elf`, `next`, `class:srd52:class/wizard`, then `next` five times.
  - **The moments**, from `u8a`: `creation-ways-in` at the start, before any input; `card-treasure` at the first view
    with a card and `card-spoils` at the second; `sheet-in-a-fight` at the first decision whose id starts
    `dnd5.5e:turn:player`; `level-up-skill` and `level-up-spell` at the decisions whose ids end `:scholar-0` and
    `:spells-0`; `camp` at the first decision `scene:camp`, and `camp-after-the-rest` at `scene:camp` just after
    `finish`; `short-rest` at the first decision starting `dnd5.5e:shortRest`; `sheet-changing-gear` at the first
    starting `dnd5.5e:gear`; `shop` at the first view with a shop, and `shop-after-buying` just after the dagger is
    bought; `rolls` at the last view. From `u8b`, after its 1st, 3rd, 5th, 6th, 7th, 8th and 9th inputs:
    `creation-species`, `-class`, `-background`, `-abilities`, `-skills`, `-name` and `-review`.
  - **What each file holds**: `decision` (its id, its actor, `options`, every option's id, hidden ones
    included, and `typedAnswers`, whether the decision has a `text` field), and the moment's view: `card`, `shop`,
    `creation`, `party`, the camp's `choices` (the option groups: title, and each option's id, label and detail) and
    `rests`, or `rolls` with `inputs`.
  - **The mapping**: fields renamed to the `shown` types' (a sheet's `id` as `actor`, a creation's `card` as `hero`);
    every closed set's value title-cased into its enum's name (`cards` to `Cards`, `done` to `Done`; a section with no
    layout `List`); a choice's option is its `answer`, else its `id`; a row's answer is the row's `option` (id, label,
    hint), `offered` when the view's choices hold one drawn on that sheet with that id; a card's icon, when there is
    one, is `Coin` (the gold coin, the only one the game draws); a roll is `None` when it has no success, else `Success`
    or `Failure`; the rolls are grouped by the input they came in, one list for each input (`inputs`, the view's
    count), the start first. Nothing is left out, so a missing value is written as null.
  - **Read** by the UI tests through `RecordedView` (`ui/fixtures`). `RecordedViewTest` (8) checks every file reads;
    the treasure card, Tam's stall, the fight's combat boxes and saving throws, and every roll, each whole; every answer
    among its decision's options unless typed; the gear change's offered shortbow and hinted potion; and a list of rolls
    for each recorded input. `RecordedCreationTest` (6) reads the ways in, the steppers, the hero, the elf's picks, the
    folded groups and the review whole. Each expected value is written out in the test from the file, never from the
    reader. U8 draws its screens from them; U10 checks `DndView` against them.
- **Left out on purpose**:
  - **Typed names and undo.** U8 ships making a hero with the suggested names only, and Story difficulty without
    "undo your last choice": a typed answer is S8 (D26) and `UndoAnswer` with `Decision.revisable` is on the engine
    plan's Later list, and neither has a reader in the Kotlin core yet. The name step offers suggested names only;
    4.2's rows say so. Both have readers since: undo (`engine-slices.md` section 52) and typed answers (section 54,
    `Creation.name`), and the screens since: Undo with R3a and the name field with R5 ("S8. What the UI owes for the
    hero's name").
  - **Rests.** The camp's rests are scene actions (S10), which the Kotlin story has not built, so `Session` has no
    `rests` yet; the camp fixtures record them as `ChoiceGroup.Choice`s with the party before and after.
  - **Pictures and looks.** Every creation and item picture the shipped adventure gave was empty, so neither is
    modelled.
  - **Things with no reader yet** (rule 5): glossary terms in rows (U11), print and the character form (U11), a
    sheet's level and kind (the save cards have their own), pinned rows, the top bar's meter, a ware's item id. A step
    drawn as a list rather than cards: every recorded step is cards, so `Creation` has no layout; the screen slice adds it back with its first reader.
  - **What the screens decide**: a shop or creation is drawn in place of the choices, a section with no rows and an
    empty list of creation choices are not drawn. The recorded data says what is there; drawing it is U8's.
  - **Typed build answers.** The Kotlin `MakeHero` offers each build change as
    an option with the same id, so the fixtures' answers are options.
  - **Hidden options.** Two options are hidden from the list: a potion's Drink at full health, drawn on the
    sheet as not offered with its hint, and taking the suggested build before the review. Kotlin's `Option` has no
    `hidden`, so the fixtures record every option of each decision. The camp's full-health Drink, recorded not
    offered, is settled with D29e (`dnd-slices.md`, "Drink at full health"): outside a fight a Drink is never offered at full health, so it is not among the decision's options and the sheet draws it not offered with its hint. Whether the build's early accept is listed is U8's to settle.
- **U5's loose ends**:
  - The bar's open drawer is kept across a resize while the bar keeps its buttons (`rememberSaveable` keyed on whether
    the bar is a phone's), so Sound open on a tablet stays open on a desktop; `SettingsTest` checks it and failed
    before.
  - Two mutants that lived through U5 are killed: a sound read past a run of false page starts, each claiming more than
    its own length, is read whole after them (`OggDamageTest`, the per-byte check cut from 16 to 1); closing a drawer
    opens no other (`DrawerTest`).
  - Three paths in the docs given their `reroll-` prefix.
- **The mutation round**: 29 defects planted in the session, the types and the fixture reader (listed in
  `engine-slices.md` section 51). The validator then found 10 of the reader's field mutants alive; the fix round wrote
  the whole values above and planted all 10 again, each caught.
- **Fix round** (validator, 2026-12-08): the reader's tests read whole values; `Creation.Layout` dropped (rule 5);
  this section says how to record the fixtures again; the rolls asked of the system's own events only; the rolls'
  count compared with the recorded inputs; the replay test's expected rolls written out.

### U8b in detail

Built on `claude/kotlin-u8-sheets`, beside U8c and U8d, in its own package, `ui.sheet`, with small hooks in
`ui.table` and `ui.frame`.

- **The sheet drawer** (`ui.sheet`: `SheetDrawer`, `SheetSection`, `ListedRow`), drawn from `Session.party`. The
  Party button, and **Ctrl+I** (⌘I on a Mac, free beside Ctrl+J, Ctrl+S and the
  text size's `=`, `-` and `0`), open it and put it away; it replaces U2's `PartyDrawer`. It is the same `Drawer` as
  the journal (decision 10's A): on a desktop or tablet a narrow panel from the right below the heading row, leaving
  the story undimmed; on a phone a sheet from the bottom, swiped down to close.
  - **Tabs**: one for each of the party, the player first, when there is more than one.
    Which one is shown is the game screen's state (`PlayScreen.sheet`), kept while the drawer is put away; a sheet no
    longer in the party falls back to the player's. The tab shown takes the keyboard as the drawer opens.
  - **The sheet**: its title, the line under it, its words (such as its conditions), then each section with rows, in
    its layout: **boxes** as tiles, three to a row, each its label, value and note read out together; **marks** as a
    dot, filled and read out as the section's mark (such as "proficient") when the row is marked, then its value,
    label and note; a **list** as each row's label beside its value and its answer, the rows with more to them drawn
    after the rest, each folded until pressed (read out as shown or hidden).
  - **Answers**: a row's answer (stow, equip, attune, drink) is a button that gives its option through
    `AnswerDecision` (`PlayIntents.giveAnswer`), taken only from the open drawer and only when the page shown offers
    it, so a press meant for the page before is never given; the drawer stays open over the page the answer brings,
    and the run is autosaved as after any answer. An answer not offered is drawn not pressable, read out as "Drink
    Potion of Healing: Already at full health", with its hint shown under the row.
  - **Keys in the drawer**: once a control in it has the keyboard, Ctrl+I puts it away, Ctrl+J opens the journal in its
    place and Ctrl+S saves, as on the page; Ctrl+I in the journal opens the party's drawer in its place. The page takes
    the keyboard back as the drawer is put away.
- **The bar's figures** (`ui.frame`: `TopBar`): U2 did not show the party's HP, so the top bar now shows the figures
  the player's sheet keeps in view (its `summary`, such as "HP 8/8  AC 12"), after the hero's name on a desktop or
  tablet and the first figure's value alone on a phone (its label still read out), read out together. They take only
  the room the game's name leaves at its full size and are left out whole where they would be cut short (a phone or a
  tablet a step up in text size), so neither the name nor a figure is half read. `PlayRoute`
  sends the player's sheet up (`onPlayer`) through `ReRoll` to `Frame`, as the window's title travels, and none once
  the run is left.
- **The journal's Rolls tab** (`ui.sheet`: `RollList`), between Story and Leads (`PlayScreen.JournalTab.Rolls`), from
  `Session.rolls`: the newest answer's rolls first, each answer's in the order rolled, a gold rule between answers, and
  an answer that rolled nothing left out; the newest 100 rolls only (`Page.ROLLS_KEPT`), cutting the oldest answer's
  oldest rolls. A roll reads "Who · what · the arithmetic" and a ✓ or ✗, read out
  as success or failure; damage has no mark. With none: "No rolls yet." Turning from Leads to Rolls counts the leads
  as seen, as turning to Story does.

Deliberate differences, with their reasons:

- **The sheet's summary is not drawn in the drawer**: it is the bar's, and the sheet draws only its
  sections; U2's drawer showed it because it had nothing else.
- **The bar's figures do not open the sheet**: the Party button and
  Ctrl+I open it, and a second button in the bar would only duplicate them. A meter and a "Down" are not
  drawn: the seam has no meter (U8a left it out, rule 5), and the status of a fallen hero comes from the fight (U9).
- **The bar's figures are shortened on a phone and left out where they would be cut**, never wrapped. A phone's bar has room for the first figure's value alone ("9 of 12", its label still read
  out), and at larger text sizes for none, since a figure cut mid-word misleads and the bar keeps one line and its
  height; the sheet keeps every figure a press away. Which figures a narrow bar keeps was the owner's to settle: on
  2026-12-08 the owner chose (a), keep it as built, the phone's short "9 of 12".
- **A not-offered answer's hint is shown**, not only in a tooltip on hover: section 3 rules out anything shown only on
  hover.
- **The rolls' marks are drawn in ink**, the actor in the headings' red: the book's scheme has no green, and the ✓ and
  ✗ say it alone. No "Recent rolls, newest first" label is given.
- **A folded row is unfolded by the row's own state**, like a scroll and as the notice's Details are (U4): it opens
  nothing over the screen and the game does not wait on it.
- **Not ported**: pictures before a row's label
  (none in the shipped content, U8a).

Tests: `SheetHolderTest` (10: the drawer at the player's sheet, turning to a friend's, not while put away, opened
again at the sheet last shown; a row's answer given, the drawer staying open over the page it brings, an answer not
offered, one given while the drawer is put away and one no sheet of the page offers not given, a second press giving
it once), `SheetDrawerTest` (15: the tabs, the player first, only the one shown selected, a tab sending up its sheet,
the sheet turned to and the player's when it is gone, no tabs for a party of one, the words, a section with no rows not
drawn, a tile read out whole, the marked rows read out as proficient and no other, the rows with more to them after the
rest, folding and unfolding, an offered answer sent up, an answer not offered unavailable with its hint, the hint shown
only for one not offered), `SheetKeysTest` (8: Ctrl+I and ⌘I, I alone, the keyboard taken to the sheet shown, Ctrl+I,
Ctrl+J and Ctrl+S in the drawer, Ctrl+I in the journal, the page's number keys working again once it is put away),
`JournalRollsTest` (7: the three tabs in order, the Rolls tab sent up, a roll's words and tick, the marks read out
and none for damage, the newest answer first and each answer in order, none yet, and not "none yet" with rolls),
`PageTest` (+4: the rolls' order and empty answers, the hundred kept with an answer cut and a run of exactly a
hundred, the answers offered), `JournalHolderTest` (+1: the leads seen on turning to the rolls) and
`PlayerFiguresTest` (9: the name and figures on a desktop, read out together, whole on a tablet, the first figure read
out on a phone and its value shown without its label, left out a step up in text size rather than cut short, none on
the shelf, none once the run is left, every control of a phone's bar in the window at the largest text during a run);
`PlayTest`'s party drawer test now checks the player's sheet. Expected values are the recorded fixtures' (Corin Vale's
party in a fight and changing gear, Tobin at camp, the rolls from the start to the merchant), never the code's. The
mutation pass planted 33 defects in the slice's code; 32 were caught, and the one that lived (a second press while an
answer is worked on, refused twice over) showed a check the holder already makes, which was removed. The bar's fit,
reworked after CI's first pictures, had 4 more planted: the figures measured into whatever room is left (cut short),
the fit checked only against no room at all, the name's width left out of the room, all caught by
`PlayerFiguresTest`, and the figures placed against the name instead of the buttons, caught by the pictures alone.

Pictures (CI's baselines; references in `docs/ui-reference/`): `sheet-fight-desktop` and `sheet-fight-phone` (`11`),
`sheet-gear-desktop` and `sheet-gear-phone` (`11`, reached through the game's routes, with the bar's figures),
`sheet-camp-desktop` and `sheet-camp-phone` (`11`, Tobin's tab), `journal-rolls-desktop` and `journal-rolls-phone`
(`12-journal-rolls`). Changed: every picture of a run drawn through the whole game with the old road's party (the bar
now shows Ash's figures), the journal's (a Rolls tab between Story and Leads) and the party's drawer's (the sheet in
place of the summary).

### U8c in detail

D&D's character creation, built on `claude/kotlin-u8-creation` beside U8b and U8d, drawn from the goblin ambush's
recorded views (U8a). The screen is the game screen's: while `Session.creation` makes a hero, `Play` draws the step in
place of the choices and `PlayHolder` answers its presses, so it has no route, state or holder of its own.

A `Creation` makes a hero when it has doors or a hero card (`Creation.makesAHero`, in `ui.creation`), the
rule for drawing the sheet. A level-up has neither, so it makes no hero; the rule holds over all ten recorded
creation views. Until U8d draws it, a level-up is read as the page's ordinary choices with nothing hidden, numbered and keyed,
and the page turns as any page does. U8d reads the negation of the same rule.

- **The package** (`ui.creation`, which reads `ui.frame`, `ui.look`, the `shown` types and the kernel's option ids):
  - `CreationStep`, the step drawn in place of the choices. While the step has doors, the ways in (`WaysIn`): every
    door with its summary, a door that answers at once (Build it myself) giving its answer, any other opened. An opened
    door shows its picks, the ready heroes as cards with their summaries, or its question with each answer as a card.
    An answer leads to its heroes, headed "…: heroes for you", the best first. "All the ways in" and "Another answer"
    go back. Without doors: the steps along the top (`StepsAlong`); the hero card; the heading and intro; the step's
    own picks as cards; the first group, then the steppers, then the other groups (`PickGroup`, cards or chips, a
    folded group behind a button); the summary rows; the review with a Change beside each row; and the way on, filled.
  - `Making`, where the player looks among the ways in (every way in, a door opened, or a question answered), kept in
    `PlayScreen.making` and shown afresh with each new session.
  - `CreationIntents` (`pick`, `lookAt`, `showDetails`), which `PlayIntents` extends and `PlayHolder` answers.
  - `HeroCard`: the hero's title over a gold rule, its subtitle, its numbers and abilities as tiles, its strengths.
  - `ChoiceDetails`: a pick's summary and detail in the frame's `Drawer`, opened as `PlayScreen.Open.Details`.
  - `PickCard` (a pick as a card, a Suggested badge on the recommended one, a Details button under one with a
    detail), `StepperRows` (minus, value, plus; a sign with no answer drawn and read out as not pressable),
    `Grid` (rows of equal cells), and `Creation.answers`, every answer the step draws and no other: with doors, a door
    that answers at once, or else the picks behind its question's answers, or else its own picks; without, its steps,
    picks, steppers, changes and the way on.
- **The hooks in shared files**, each a line or two:
  - `Page` carries `creation`, and `making`, the same step when it makes a hero. Only under a step that makes a hero
    are `choices` left empty, so no number key takes an option unseen.
  - `PlayScreen` gains `making` and `Open.Details`.
  - `PlayHolder.pick` answers through the same path as a choice: autosave, the one-press-at-a-time rule and refusals
    behave as for any choice. It acts only while a hero is made (`Page.making`) and gives an answer only when the step
    shown draws it, so a press meant for the step before is never given. Any other step's options, a level-up's among
    them, are taken by `choose` alone, which asks before a choice that ends the adventure early.
  - **A pick's details** (`PlayScreen.Open.Details`), one set of rules, which U8d adopts in place of its own:
    - They open only while nothing else is open over the page, so never over the journal or a question.
    - The party's drawer and the journal open in their place.
    - While they are open nothing is given but their own pick, pressed on its own card beside them on a desktop
      (through `pick`); it is answered and the drawer is put away at once.
    - The next session shown puts them away.
    - The reference drawer (`08-creation-hero-details`) has only Close, so U8c's has no Choose button. A level-up's
      drawer has "Choose <label>"; U8d draws it and gives it through `choose`, not `pick`,
      which acts only while a hero is made.
  - `Play` draws `CreationStep` in place of `ChoiceList`, the hero card on a desktop's left page in place of the
    painting, and the details drawer. While a hero is made, the page turns, and takes the keyboard back, only as the
    step's heading changes. A pick within a step therefore does not fade the page, and a keyboard player who pressed +
    finds the focus still on it. Every other page, a level-up's among them, turns as it changes, since both recorded
    level-ups are headed "Level 2" and come one after the other, and a press meant for the first must not land on the
    second.
  - The tests' `SentUp` and `aPlay` pass the new intents.
- **The screens and their pictures** (`src/jvmTest/screenshots`, each at 1280 by 800 and 400 by 860, `-desktop` and
  `-phone`; `CreationPicturesTest`):

  | Picture | Reference | Drawn from |
  |---|---|---|
  | `creation-ways-in` | `05-creation-ways-in` | the `creation-ways-in` recording |
  | `creation-question` | `06-creation-question` | the same recording, the question's door opened |
  | `creation-answered` | none (no reference was taken) | the same recording, With magic answered |
  | `creation-ready-heroes` | `07-creation-ready-heroes` | the same recording, the ready heroes' door opened |
  | `creation-hero-details` | `08-creation-hero-details` | the same recording, the Human Fighter's details open |
  | `build-species` | `30-build-species` | `creation-species` |
  | `build-class` | `31-build-class` | `creation-class` |
  | `build-background` | `31-build-background` | `creation-background` |
  | `build-abilities` | `31-build-abilities` | `creation-abilities` |
  | `build-point-buy` | `32-build-point-buy` | no recording: `creation-abilities` changed by hand (`thePointBuySpent`: Point buy selected, the steppers titled "Point buy" with "0 of 27 points left. Scores run from 8 to 15.", no plus) |
  | `build-skills` | `31-build-skills` | `creation-skills` |
  | `build-name` | `31-build-name` | `creation-name` |
  | `build-review` | `31-build-review` | `creation-review` |

  The pictures without a recording of their own: the question, the answered question, the ready heroes and the details
  are the ways-in recording with the screen's own state set; only the point buy needed `shown` values made by hand. The
  summary rows have no recorded value (every recording's is empty) and are checked by a UI test with a row made by hand.
  No step needs `Creation.Layout`: every recorded step is cards or chips.

  No recorded step of making a hero, nor either level-up, holds a party, and the references (05 to 08, 30
  to 32) show no figures in the bar and no Party button. So the fake session making a hero has no party, and no picture
  shows the bar's figures or a way into the party. What party `DndView` reports while a hero is made is open for U10,
  which wires D&D's view to the game.
- **Deliberate differences**:
  - **The hero card on a desktop has the left page**, in place of the painting, as the map takes it in a fight (decision
    7). On a tablet or phone it is folded above the step, its title
    and subtitle in view, and Show unfolds the rest.
  - **The scene's words stay above the step.** The task named the step "in place of the story and choices", but the old
    game showed the scene's line ("Choose your character.", "Make your hero.") above it, and `Session.creation` is
    drawn in place of the choices; the lines are short, so the step keeps nearly all the room.
  - **The name step offers the suggested name only**: its intro, the hero card and Next, with no field and no "Use this
    name". Typed names wait for S8, as section 4.2's row says ("U8 ships suggested names only"). S8's engine and D&D
    sides are built since, and the field with R5 ("S8. What the UI owes for the hero's name").
  - **No Undo or Back**: `UndoAnswer` is on the Later list (4.2).
  - **Taking the hero early is not drawn.** Every build step's decision lists `accept`. The step draws only its own answers, `Page.choices` is empty under it, and `PlayHolder.pick` gives only an
    answer the step shows, so it can be neither pressed nor keyed. This settles the question U8a left to U8.
  - **The steps carry no numbers**: the UI numbers nothing the view does not give. A step
    done carries a tick and is read out "Done", the current one "Current step", one to come "To do".
  - **A folded group's button shows its title alone**, without a count of its picks, for the same reason.
  - **Picks are read out as checked or not**, on every group, since a group's note alone
    says whether it takes one pick or several. A chosen pick is the book's chosen card, the darker parchment edged in
    red, not a filled red chip. Ready heroes, doors and question answers are plain buttons. A chip the hero has already
    is not given again; a card is.
  - **Chips are small cards**, two to a row on a phone and on a desktop's right page, three on a tablet, each with its
    summary and badge as a card has.
  - **The details drawer has no "Choose" button**; the pick is pressed on the page.
  - **The ways in's top-level `choices`**, which repeat the doors' picks without their summaries, are not drawn, since
    the doors are, and are not answered: a top-level choice behind no door is never given.
- **Tests** (rule 9, hand-written fakes): `MakingHolderTest` (22) drives `PlayHolder` over `HeroInTheMaking`, a fake
  session that stands at a recorded moment and walks on to the moment each answer names. `AnswersTest` (11) checks
  `Creation.answers`, and `MakesAHeroTest` (2) the rule over the ten recordings. `WaysInTest` (13) and `BuildStepTest`
  (19) press and read `CreationStep` at a desktop's and a phone's width. `MakingOnThePageTest` (14) covers the step on
  the game screen: the hero on the left page, drawn once, its numbers and scores read, or folded on a tablet or phone; the number
  keys; the details drawer; a press during the page's turn; and the focus kept on a plus pressed by the keyboard.
  `NewLevelOnThePageTest` (5) covers a level-up read as the page's choices, its two "Level 2" steps one after the other
  among them. `CreationPicturesTest` (26) makes the pictures, the pointer moved off what it pressed before each.
- **The mutation round**: 41 defects planted, in the shared hooks and each branch of the package. 39 were caught. The
  other 2 would not compile: dropping `Open.Details` from the drawers' exhaustive `when`s. The first pass left three of
  `Creation.answers`' mutants alive, because the recordings hide them: the ways in repeat the doors' picks among their
  own choices and the review's changes repeat its steps; and the one stepper tested had no minus. `AnswersTest` gained
  steps built by hand that tell each apart, and those three, with a fourth for the question's picks, were caught.
- **The fix round** (the validator's findings): a level-up drawn as making a hero, the page turn keyed on a heading two
  level-ups share, `Creation.answers` letting through the ways in's top-level choices, and one set of rules for a
  pick's details. 17 defects planted in what it changed, among them the validator's own (the fade's gate on a press
  dropped, the door's answer dropped, the hero left off a tablet, its scores dropped, a second card on a desktop's
  step). The first pass left one alive, a level-up drawn by `CreationStep` while its choices stayed listed, which a test
  pressing a level-up's pick now tells apart; all 17 were caught. Its re-validation found the pictures showing the old
  road's party beside a hero being made, and `pick` reading any creation; the fake session now has no party, `pick`
  acts only while a hero is made, and two more defects (`pick` on a level-up, the hero's numbers dropped) were caught.

### U8d in detail

Built on `claude/kotlin-u8-moments`: D&D's moments on the game screen, drawn from the session's `card`, `shop` and
`creation` and from the recorded goblin ambush, in a package of their own, `ui.moment`, which `ui.table` draws and which
never names `ui.table` (no cycle). No seam was changed. It was merged after U8b and U8c reached main; where U8c had
built the same piece, U8c's was kept (below).

- **The treasure card** (`MomentCard`), above the choices whenever the session has a card: its title in the heading
  face with the coin beside it (`Coin`, drawn on a canvas in the bar's gold, edged in the card's border, since the
  icon is `Card.Icon.Coin` and no picture comes with it), its lines with a gold hairline between them, and its footer
  under a gold rule, on a panel with the accent's rule along its top. It is read out politely as it comes. It comes in
  each time what it says changes (the card is a value, so a second find of the same things, its
  purse in the footer, still comes in): it rises 10dp into place while fading in over 0.45s, its lines follow 0.25s
  in and 140ms apart, each over 0.35s, and a glint sweeps across it once from 0.3s for 0.9s, in the scheme's `glow`.
  The find's choice stays a numbered story choice below it, picked by its digit as before. The
  find's one option, `done`, reads "Carry on"; the recordings of a find hold the card and the decision's options but not the
  choices' labels, so the tests' fixture names it so (`CARRY_ON`).
- **The stall** (`Stall`), in place of the choices: the merchant under a gold rule, "Your purse: …" with the coin, the
  Buy and Sell tabs, the open tab's wares two to a row on the right page of a tablet's or desktop's book and one to a
  row on a phone (U8c's `Grid` and `cardColumns`), each with its name, what it does, its note in italics and a button "Buy · 2 gp" read
  out as "Buy Dagger for 2 gp", then Leave. A ware with no option keeps its button, drawn faded, read out as
  unavailable and doing nothing, with its note ("Not enough gold"). A tab with nothing says so ("Nothing left to
  buy.", "Nothing they'll buy."). The tabs are read out as tabs, the open one selected, and the arrow keys move between
  them. The tab is the screen's state (`PlayScreen.wares`): Buy whenever a stall opens, kept across trades. After a
  trade the keyboard's focus goes back to the ware traded, or to the first ware still to be traded once it cannot be,
  or else to Leave; the page's own taking of the keyboard as it turns is overtaken by it.
- **A level's choice** (`LevelUp`), in place of the choices: the step's heading ("Level 2") under a gold rule, its
  intro when it has one, and its picks as U8c's cards (`PickCard`, pressed rather than toggled), two to a row on the
  right page and one on a phone, each its label and the line under it, pressed to take its option. A pick with more
  to it (the spells) has Details under its card, which opens the whole of it in a drawer (`PickDetails`: the line, all
  of the text, and "Choose Burning Hands"), U8c's `PlayScreen.Open.Details` opened by U8c's `showDetails`; putting it
  away gives the keyboard back to the Details it was opened by (`PickCard` gained a `details` modifier for it). A
  skill has nothing more, so no Details, as `51` shows.
- **How a level's choice is told from making a hero.** Both are `Session.creation`. U8c's `Creation.makesAHero` tells
  them (doors or a hero), checked over every recorded step by `MakesAHeroTest`, so U8d's own `isLevelUp` and its
  test were dropped in the merge. `steps` cannot tell them, as the ways in have none either. `Page.levelUp` is a
  creation that makes no hero and `Page.making` one that does; in `Play` the level-up branch stands before
  `CreationStep`'s. Until this merge U8c drew a level's picks as numbered story choices; they are now `LevelUp`'s
  cards, which no digit picks (`NewLevelOnThePageTest`'s key test was turned round to say so).
- **The game screen's hooks** (`ui.table`): `Page` carries `card` and `shop` beside U8c's `creation`; its `numbered`
  is empty while a stall or a level's choice is drawn, so the digits pick nothing there. One intent per act: a ware, Leave and a level's pick are each taken by `choose`, as
  the page's choice that gives its option (`Page.choiceOf`), since the session's choices hold every option of the
  decision waited on; U8d's own `give` was dropped in the merge, and U8c's `pick` stays the making of a hero's alone.
  `choose` takes any choice the page offers (`Page.offers`), numbered or not, so it asks before a ware or a pick that
  would end the adventure early as before a story choice. It takes nothing while anything is open over the page but a
  pick's details, and then only that pick, which puts them away at once (U8c's rule for its own picks), so the drawer's
  "Choose …" and the pick's own card beside it on a desktop both answer it. `showWares` sets the stall's tab, kept
  while the stall stays and Buy again once it is left. The card's one answer is its numbered choice, as any story
  choice.
- **Rests and camp.** S10 is not built, so the session has no `rests`: what the fixtures give is ordinary choices. The
  short rest is "Finish resting" and "Change gear", and the camp its four story choices and the party; each is drawn
  as the game screen draws any choices, pictured below. `camp-after-the-rest` differs from `camp` only in the party's
  sheets, the ring attuned; since U8b the bar keeps the player's figures in view, so its Armour class (12 before, 13
  after) shows, and it is pictured too, with the camp's choices, which the recording after the rest does not hold.

**Pictures** (from CI's Linux run, each beside its reference in `docs/ui-reference/`):

Each is under `reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`, at 1280 by 800 (`-desktop`) and 400 by 860
(`-phone`). Each is taken in the whole game, begun from the shelf (`TheGame`), so the leather bar and the player's
figures stand above the page as on every other picture of a run; the first round drew the game screen alone. The
party beside each is the recorded run's, Corin Vale's, read from its camp, since the other moments' recordings hold
none; the hand-made Ash of the old road's fixtures stood there at first, a hero the run never had.

- `moment-treasure-desktop.png`, `moment-treasure-phone.png`: the treasure card. No reference shows a card; the
  nearest is `49-after-level-up.webp`, whose page the card stood above.
- `moment-spoils-desktop.png`, `moment-spoils-phone.png`: the spoils of a fight, several lines. As above.
- `shop-desktop.png`, `shop-phone.png`: the stall's Buy tab, a ware it cannot sell drawn not pressable with its note:
  `41-shop.webp`.
- `shop-sell-desktop.png`, `shop-sell-phone.png`: the stall's Sell tab: `41-shop.webp`.
- `level-up-skill-desktop.png`, `level-up-skill-phone.png`: a level's skill: `51-level-up-after-fight.webp`.
- `level-up-spell-desktop.png`, `level-up-spell-phone.png`: a level's spell, each pick with Details:
  `40-level-up.webp`.
- `level-up-details-desktop.png`, `level-up-details-phone.png`: a spell's details in their drawer:
  `40-level-up.webp`.
- `short-rest-desktop.png`, `short-rest-phone.png`: the short rest's choices: `43-rest-in-progress.webp`.
- `camp-desktop.png`, `camp-phone.png`: the camp's choices: `50-camp.webp` (its campfire dialog owed, below) and
  `49-after-level-up.webp`.
- `camp-after-the-rest-desktop.png`, `camp-after-the-rest-phone.png`: the camp once the ring is attuned, the bar's
  AC 13 on a desktop (a phone's bar keeps only the first figure, so its picture matches `camp-phone`'s): `50-camp.webp`.
- In `level-up-details-desktop.png` and `shop-sell-phone.png` the control pressed to get there (Details, Sell) keeps
  its focus ring, as a press on the desktop gives it the keyboard.
- `15-rest.webp` has no picture: the bar's Rest button is owed; `Session.rests` is built since S10 (below, "S10").

**Owed, since the `shown` types cannot carry it** (no seam change here):

- **The decision's prompt.** "Choose a skill." and "Choose a spell." over a level's choice (`40`, `51`), and the rest's
  "You rest with 20 of 20 HP and 2 Hit Dice left." (`43`), are the decision's prompt; the recordings do not hold it and
  the game screen draws no prompt yet. Built since
  (U12b).
- **The campfire.** The bar's Rest button and the Make camp dialog with the short and long rests (`15`, `50`) need
  `Session.rests`, built since S10 ("S10" below); the dialog itself is owed there.
- **What a rest brought back.** A "Rested" summary would compare each sheet before and after; the UI reckons
  nothing, so it waits on the system's words for it (lines, or a card) with the rests.
- **The "Level up!" callout** (`49`): a line of the system's set apart; drawing a kind of line
  differently needs the line to say it is one.
- **The card's and a trade's sound.** A coin as a card comes and on each trade; the game's own sounds
  (`files/sounds`) have none, so neither is heard yet.
- The camp's full-health Drink, recorded not offered: settled with D29e (`dnd-slices.md`, "Drink at full health"): outside a fight a Drink is never offered at full health, so it is not among the decision's options and the sheet draws it not offered with its hint.

**Differences from the reference screens, and why**:

- The stall's tabs, wares and Leave are drawn in the book's look (U2's cards and buttons) rather than as pill
  tabs and a grid of three; two to a row is what the right page has room for.
- A pick's Details is a button of its own under its card, not a strip joined to it: Compose's book card is one press,
  and a second press inside it would be a button within a button for a screen reader.
- The card also comes in on the first page of a run taken up from a save; the whole page
  fades in there anyway.

**Shared with U8c** since the merge: U8c's `Grid` (U8d's `SideBySide` dropped), `PickCard`, `PlayScreen.Open.Details`,
`showDetails` and `makesAHero`. `PickDetails` stays apart from U8c's `ChoiceDetails`: it has a "Choose …" button, which
a hero's details leave to the pick's card beside them; folding the two into one is left for whoever next changes
either.

**Tests** (83, after the merge and the validator's round): `MomentCardTest` 7 (the card's words, read out politely, the coin before the title, a hairline between lines, rising in, its lines in turn, the glint), `StallTest` 17 (the tabs read out as tabs, at least a fingertip, ringed when focused, the arrow taking the keyboard over, the ware's "Buy · 2 gp", a ware bought and sold, the potion not pressable with its note and giving nothing, the selected tab, a tab pressed and by arrow, Leave, the merchant and purse, an empty tab, the focus after the last dagger sold and after nothing is left), `LevelUpTest` 7 (with the picks never read out as toggles and a level's intro), `PickDetailsTest` 3, `PageMomentsTest` 7 (a choice under another label not offered, the digits beside a card, a stall and a level's choice, a ware's choice found by its option and none for an option no choice gives, a choice of another page not offered), `PlayMomentsHolderTest` 11 (nothing chosen while starting again is asked, a ware taken through `choose`, the potion never, nothing while the party's drawer is open, the tab kept and reset, a level's pick taken though unnumbered, the pick of the open details taken and the drawer put away before the answer comes, another pick refused), `PlayMomentsTest` 11 (on the game screen: Choose in details opened on a level still coming in not given, the card above its choice, the digit beside it and none at a stall, a ware and a pick given, the tab the screen holds, choosing from the drawer, a press during the page's fade not given, the focus after a trade and after the drawer is put away), and `MomentPicturesTest` 20 pictures. `IsLevelUpTest` went with `isLevelUp`; U8c's `NewLevelOnThePageTest` now says no digit picks a level's picks. The fakes are `StartsAt` and `AnswersInTurn`, and the moments' walks are in `fixtures/Moments.kt`, each now with the choices its decision gives and its painting, hung in the tests' `Gallery`; the shared `Walk` is unchanged, and `SentUp` takes `showWares`.

**The mutation round**: 36 mutants planted one at a time over the branches added (the digits beside a stall and a level, the page's answers, `isLevelUp` each way, every guard of `give`, `showWares` and `openDetails`, the drawers replacing each other, the tab kept and reset, the card, the stall's tab and the details drawer drawn, the fade guard on `give`, the details passed down, the focus after a trade and its two fallbacks, the potion's button, the arrow keys, the selected tab, the empty tab, the card's live region, rise, lines in turn and glint, Details only where there is more, the focus given back, and Sell showing Buy's wares). All 36 were killed. The two that first did not compile were planted again in a form that did. The coin left out is caught only by the pictures. After the merge, 15 more over what it changed: the pick of the open details taken whatever it is, and none taken, the details left open as it is, `choose` back to the numbered choices only, the tab kept past the stall, a level's picks numbered, every creation a level's choice, `choiceOf` taking the first choice, the stall's and the level's presses bypassing the page's fade, `PickCard`'s `details` dropped, and the four below. 14 were killed. The fifteenth, the drawer's "Choose …" through the page's fade guard or not, was taken for equivalent and the guard was taken out; the validator showed it was not: a pick's Details can be pressed on a level still coming in, and its drawer's Choose touched before the page has, so the guard is back and `a pick chosen from details opened on a level still coming in is not given` holds it (killed when planted out again). The validator's own round left ten more alive, each with a test now, each killed when planted again: the Restarting arm of `choose` (`nothing is chosen while starting again is asked about`), the stall's tabs read out as buttons, the arrow key leaving the keyboard on the old tab, a level's picks read out as toggles, a level's intro dropped (a hand-built step with one, as no recording has it), the dot of "Buy · 2 gp" dropped, the tabs under a fingertip, no ring on a tab taking the keyboard (its pixels compared before and after), the card's coin dropped (the title stands a coin's width in from the lines) and no hairline between the card's lines (two gaps and a hairline apart). `Page.offers` matching on the option alone was tightened with `a choice giving a ware's option under another label is not offered`.

**Folded into U8d, owed by earlier slices**:

- U8b's validator's three mutants that only CI's pictures caught each have a bounds test now: the bar's figures placed against the name (`PlayerFiguresTest`: their right edge stands `Sizes.near` left of A−), no gold rule between answers in the Rolls tab (`JournalRollsTest`: two answers' rolls stand two gaps and one rule's width apart), and the sheet drawer drawn the desktop's way on a phone (`SheetDrawerTest`: on a phone it is the window's width and stands at its foot). Each was planted again and killed.
- A party of one took no keyboard as its sheet drawer opened, since only a tab was asked for it. With no tabs the drawer's Close takes it now (`SheetDrawerTest`), killed when planted back.
- #246's mutation note in `engine-slices.md` said M18 let a ring vanish without a word; under M18 `AlreadyReplaced` still names the ring's member, so only the findings for each of its entries are lost, and it says so now.

### U9. The board against recorded data

- **The die is decided** (decision 9): our own Compose die, a d20 drawn in 3D on a Compose canvas in shared code,
  chosen by the owner from the die trial. No spike is left; U9 builds it.
- **A question from U2b**: the Kotlin game screen picks any
  decision's choices by number. U9 decides whether the digits keep picking a fight's actions beside the board's keys
  ("U2 in detail").
- **Scope**: the battle map or bare grid, tokens with initials or pictures, lit squares and risky squares, walls and
  terrain, the turn order, moving by click, tap and drag, the token's menu, acting on a foe, the die (decision 9),
  cues played in order and skippable, the actions beside the map (decision 13), the keyboard cursor (decision 8),
  zoom and fit, the foe's first sight. Touch as decision 13 sets it out: pinch to zoom until a square is at least
  48dp, a drag on the hero's token moves it and a drag elsewhere moves the map, a tap previews and a second tap or
  Confirm acts; on a phone the actions in a sheet pulled up below the map.
- **Before**: `19` to `26`, `44` to `46b`.
- **Owner's question**: none beyond decision 13; the die is decided.
- **Split** (2026-12-12): U9 is XL, so it is built in four sub-slices. Each is merged on its own and sends its own
  pictures, desktop and phone. Every one is drawn against recorded view data (`testing/dnd-views`).
  Wiring the real D&D game is U10's.
  - **U9a. The board, read-only.** The seam (`shown.Combat`, `Session.combat`, `SystemView.combat`), the recorded
    fight, and the board drawn in place of the painting. It draws:
    - the battle map or a bare grid, with walls;
    - the ground: difficult, cover, water, dim, dark and lit squares;
    - the squares that give a foe an Opportunity Attack;
    - tokens with their pictures, or initials where there are none;
    - the turn order, with the one whose turn it is scrolled to;
    - zoom and fit, by buttons, pinch and drag, with a 48dp least square where it is played by touch.

    Nothing on it answers a decision yet. Built ("U9a in detail").
  - **U9b. Acting.** Its first part is built ("U9b in detail"): moving by click, tap and drag with the route and its
    cost, the squares that answer, reach and the cover shield, and the zoom keys. Its second, U9b-2, is built ("U9b-2
    in detail"): a tap on a foe narrowing the actions, the panel and the phone's sheet, and the keyboard cursor. Its
    third, U9b-3, is built ("U9b-3 in detail"): the pick bar, an area's outline, the cursor kept in view and Enter
    going round a shared square, and the touch zoom row clear of tokens. Its fourth, U9b-4, is built ("U9b-4 in detail"):
    the turn's marks and movement, whose turn it is, a foe's armour class, End turn pinned, the legend and the slip
    kept clear. Its fifth, U9b-5, is built ("U9b-5 in detail"): the phone's Map, the legend's "can reach" and the route's
    cost striped on the movement bar; what it left, the chance to hit, an area round the player and named cover, waits
    on data, listed there.
    Moving by click, tap and drag, with the route and its cost. Also:
    - the token's menu;
    - acting on a foe;
    - the actions beside the map, numbered, with the number keys picking them as they pick a story's choices (decision
      13 says "the same number keys as story choices", which answers U2b's question);
    - the keyboard cursor (decision 8: arrows over the squares, Enter, Tab through the tokens);
    - the board's zoom keys, as the owner decided (below): `[` zooms out, `]` zooms in and `F` fits the map while the
      board is on screen, whether or not it has the keyboard, with a `KeyHint` beside the zoom buttons and a test;
    - touch as decision 13 sets it out: a tap previews, and a second tap or Confirm acts;
    - the phone's sheet of actions pulled up below the map;
    - the mocks' layout (`a-fight`, `a-fight-target`, `a-fight-phone`): the map wide, with the actions in a panel
      beside it.

    It adds the squares and foes that answer which option (4.1's "which squares answer which option") to
    `Combat`. It also draws, while the player picks a target, the player's reach and a
    foe's cover against them (the shield). The board's keys are decided, below.
  - **U9c. The die.** Our own Compose d20 (decision 9), drawn in 3D on a canvas in shared code, rolled for the
    player's rolls and still where the system asks for less motion. Built ("U9c in detail").
  - **U9d. Cues and first sight.** `Session.cues` and `SystemView.cue`: a walk, a roll, a hit, played in order and
    skippable. Also the foe's first sight and the fog over what the party has not seen. And the rest of what the old
    board showed of how the fight stands, which U9a left out: health rings, the condition badges, the legend, lasting
    areas other than light (clouds, auras, wall spells, a dim light's faint glow), and the light everywhere else (a dim
    or dark map shaded all over). Rings, badges, the others' rolls and blows and the first sight built ("U9d in
    detail"); the cues' sounds, the board held before the answer, the board's other moments and the cues of an
    answer that ends the fight built in U9d-2 ("U9d-2 in detail"); the screen reader's gaps, the cues kept across a
    change of layout, the turn's head held with the board, the lunge and caption, a blow's dice, the walk and the dying
    ring built in U9d-3 ("U9d-3 in detail"); the rest is U9d-4 there.
- **The board's keys: B, decided by the owner, 2026-12-12.** `[` zooms out, `]` zooms in and `F` fits the map. The
  old `0`, `−` and `=` keep picking the tenth to twelfth choice, and Ctrl or ⌘ with them keeps setting the text size.
  Built with U9b's keyboard cursor: U9a's zoom is the board composable's own state, and keys read whether or not the
  board has the keyboard go through the game screen's key handling, which U9b reworks for the cursor. Since decision 18, `0`, `−` and `=` pick the tenth to twelfth choice everywhere a seal shows. Ctrl or ⌘
  with `=`, `-` and `0` set the text size. So zoom keys `+`, `−` and `0` clash with both. U9a zooms only by its buttons
  (reachable by Tab), a pinch and a drag. The options:
  - **A. Zoom keys while the board has the keyboard.** Once Tab or a click puts the keyboard on the board, `+` and
    `−` zoom and `0` fits it. There, `0`, `−` and `=` no longer pick the tenth to twelfth action; the number keys 1
    to 9 still do.
  - **B. Keys that clash with nothing.** `[` and `]` zoom out and in, and `F` fits the board, whether or not the board
    has the keyboard. Every number key keeps picking an action.
  - **C. No zoom keys.** Zoom by the buttons, which Tab reaches, a pinch, and the mouse wheel with Ctrl or ⌘.
  - **Recommended: B.** No key changes meaning with where the keyboard is, and decision 18's keys stay whole.

### U9a in detail

Built on `claude/kotlin-board`.

- **The seam** (`application.port.input.shown`):
  - **`Combat`**: a fight's title, its fighters in turn order, and its board, none for a fight with no board. Its
    lists are copied in. Every fighter's square lies on the board, and a fight with no board has no squares.
  - **`Combat.Fighter`**: id, name, side (`Ally` or `Enemy`), whether it is its turn (`acting`), the system's words for
    how it stands (`details`), its square (none while off the board) and its token's picture.
  - **`Combat.Board`**: columns and rows, the battle map (its picture and the crop of it the squares cover), the wall
    squares, the `Ground` (`Difficult`, `HalfCover`, `ThreeQuartersCover`, `Water`, `Dim`, `Dark`, `Lit`), and the
    risky squares, those the player could walk to only by giving a foe an Opportunity Attack. Every square named lies on
    the board.
  - **`SystemView.combat(state)`** answers none unless a system draws fights. **`Session.combat`** is the view's, while
    a decision is waited on: none once the story has ended. `BoundSession` gives it. The d6 showcase view in the use
    cases' tests draws a duel to check that it reaches the session.
- **The recorded fight**: played headless, as U8a's recordings were. Recording twice gave the same
  bytes.
  - **How it was played**:
    - `plugins` as the only root.
    - The shipped `goblin-ambush` from seed `u8a` at normal difficulty.
    - Inputs: `srd52:pregen/wizard`, `0`, `done`, `0`.
    - Then the fight, answered as U8a's was: the first choice in the `Attacks` group, else `pass`, else the first that
      is neither `move` nor `flee`.
  - **`combat-first-turn`**: the first decision starting `dnd5.5e:turn:player`, in the rearguard's fight on the road
    map, round 1.
  - **`combat-lit`**: the wizard then answers `spell:srd52:spell/light|player`. This is the next player decision with
    an area on the board.
  - **The mapping**:
    - The combat view's combatants as fighters: `active` as `acting`, its `side` as given.
    - Each one's square from the state's `actors[id].position`, and its picture from `tokenArt[id].path`.
    - The grid and walls from the state's `combat.grid` and `combat.walls`.
    - The map from the view's `board.map`, its image under the adventure's root.
    - The ground from `board.terrain`.
    - A light area as `Lit` squares and a dim one as `Dim`: every square within the area's reach of its centre, as far
      as the board goes. The recorder refuses any other area, and a light everywhere else
      that is not bright.
    - The risky squares: the view's `board.moves` with `provokes` above 0.
    - The decision's option groups as `choices`, mapped as U8a's were.
  - **Read** by `RecordedView.combat`. `RecordedViewTest` reads the first turn's fighters and board whole, and the
    light's lit squares.
- **The board** (`ui.board`, a package of its own):
  - **`Fight`**: the turn order over the board. It is drawn by `table`'s `LeftPage` on a desktop, filling the left
    page, and by `Painting` on one page in the painting's place. On one page the band is `Battle.banner` tall while
    the fight has a board, the only change to `Play`.
  - **`TurnOrder`**: each fighter's token, and on a desktop their name and details. On one page (a phone or a tablet)
    the tokens alone, each read out with its name and details. The one whose turn it is is marked, read as "Their
    turn", and scrolled to the middle of the row.
  - **`FightBoard`** draws the board on a canvas (`Squares`):
    - the battle map cropped to the board, or parchment with the walls filled in where there is none or its picture
      is not read;
    - the ground: difficult hatched, cover edged, water washed, dim and dark shaded, lit glowing;
    - the risky squares hatched red;
    - the grid over it all;
    - each fighter on the board as a `Token`: its picture or its initials (the first letters of its name's first two
      words, in capitals), ringed in its side's colour, with gilt for its turn. Tokens and the
      turn order's entries are keyed by the fighter's id.
  - **Zoom**: pinch zooms and drag pans (`detectTransformGestures`). Zoom in, Zoom out and Fit the map are 48dp
    buttons in its corner, each faded and doing nothing where it would change nothing. The arithmetic is `Framing`, a
    plain class:
    - fitted whole;
    - up to four times fitted, or a fingertip where that is more;
    - never smaller than fitted;
    - never moved off its frame, and centred when smaller than it.

    Where it is played by touch (one page), a board whose fitted squares are under 48dp opens with them 48dp across,
    around the one whose turn it is. The zoom is the composable's own remembered state, kept while the frame keeps its
    size. It is not the holder's: it is how the board is looked at, not what the run is.
  - **`look`'s `Battle`**, a new file: the board's sizes and colours.
  - **`PlayHolder`** reads the battle map and the tokens' pictures through its `PictureCache` as each session is shown,
    before the page, as it does the painting, into `PlayScreen.pieces`. A picture the source lacks is left out, and its
    token shows its initials. `Page.combat` is the session's.
- **On purpose**:
  - **A bare grid fills its walls in** (decided by the owner, 2026-12-12), so the
    player can see where no one can go before U9b lets them move. A battle map's walls are still not drawn over it.
  - **A lit square is a flat warm wash**, since the board draws ground square by square: the square of the light's
    reach around its centre, clipped to the board.
  - **A dim light's area** would be read by the recorder as `Dim` squares, which the board shades. Neither shipped fight has one. U9d draws lasting areas as areas, and then a dim
    light's glow apart from dim ground.
- **Left out on purpose**, each owed by the sub-slice named:
  - **The light everywhere else** (a dim or dark map): U9d. Neither shipped fight has one, and the recorder refuses
    one.
  - **Reach and cover against the player**: U9b.
  - **Areas other than light, health rings, the condition badges, the legend**: U9d. **Fog**: U9d.
  - **Ctrl or ⌘ with the wheel.** Its pointer event is not common code on every platform. Owed with U9b's keys.
- **Pictures**: `FightPicturesTest`, desktop and phone:
  - the road map with its risky squares (`fight-map-*`);
  - a bare grid, the same fight with no map (`fight-bare-grid-*`);
  - the Light lit (`fight-lit-*`);
  - eight more goblins making the turn order run past the page (`fight-warband-*`);
  - zoomed in two notches (`fight-zoomed-*`);
  - on a phone, which opens zoomed, fitted (`fight-fitted-phone`).

  The bare grid and the warband are made from the recorded fight in the tests' fixtures (`theFightOnABareGrid`,
  `theFightWithAWarband`). Neither shipped adventure fights on a bare grid or fields that many.
- **Typed findings: what `DndView.combat` needs.** These are held for the D&D track (the other Mac) and U10. No D&D
  rules code was changed here.
  - **`DndView.combat` is not built.** D&D answers none, so the window shows no board until it is. Already in the
    Kotlin D&D state: the order and round, `placement` (each creature's square), and `Terrain`'s walls, difficult,
    half and three-quarters cover, dim and dark squares.
  - **The battle map's picture and crop are not kept for the view.** `grid.battlemap.Picture` holds an id made of the
    image and the cell size, for fog, not the image's path and crop the board draws.
  - **Risky squares need a view rule.** The player's walkable squares (`Terrain.reachable` or `walksFrom`), each with
    the Opportunity Attacks it would provoke (`OpportunityAttacks`), foes
    unseen left out.
  - **Lit squares need lasting light areas.** The Kotlin state has no lasting areas of light (areas of kind
    `light`, `sunlight` and `dim`), so a Light spell gives no lit squares yet.
  - **Water has no terrain.** `Terrain` has no water squares.
  - **The fighters' words**: HP for allies and a wound word for foes, temp HP, status, conditions, riding,
    Legendary Resistance and concentration, as the recorded `details` give them.
  - **Tokens' pictures**: nothing in Kotlin gives a creature's token path yet.
  - **Foes the party cannot see** are left out of the recorded order and board. The Kotlin view must do the same.
- **Validation** (2026-12-12): the two recordings played again (seed `u8a`, the same inputs and
  answers) gave the same fighters, squares, pictures, walls, ground, lit squares and risky squares. The validator
  added the tokens' initials, keyed the tokens by fighter, and added `TokenTest` (the initials),
  `FightTest`'s battle map drawn cropped (the recorded crop is the whole road map, so no picture could catch a crop
  ignored) and `CombatTest`'s wall and ground off the board. Mutations caught: the acting fighter unmarked (turn order
  by `FightTest`, the gilt ring and the phone's opening square by the pictures), a square off the board, a crop
  ignored, a wall, the risky hatching and the light dropped (pictures), the phone not opening at 48dp, the holder not
  reading the pictures, and `BoundSession` not passing `combat` or passing it after the end.

### U9b in detail

Built on `claude/kotlin-board-acting`, the first part of U9b: moving on the board with the route and its cost, the
squares that answer, reach and the cover shield, and the owner's zoom keys. The rest is U9b-2, below.

- **The seam** (`shown.Combat`, every new field optional, so a system that gives none draws U9a's board):
  - **`Combat.Board.spots`**: the squares that answer the decision the player is asked (4.1's "which squares answer which
    option"). A `Spot` is its square, its `answers` in turn, what pointing at it says (`said`), its `cost` and the
    `route` walked there, from the square after the player's own. On the turn a square answers Move and then the
    square, so one click does it; while Move asks where to, the square answers itself alone. Every square and route
    square lies on the board, and a spot answers something.
  - **`Combat.Fighter.aimedAt`**: the options aimed at that fighter, and for the player's own token those aimed at no
    one in particular. Read now only to show the shield; U9b-2's menu reads it.
  - **`Combat.Fighter.reach`**, in squares, none where there is none to show, and **`Combat.Fighter.cover`**, its mark
    ("+2") and the system's words, none where it has no cover against the player.
- **The recordings** (the U9a recorder, extended; the same seed, inputs and answers): `combat-first-turn` and
  `combat-lit` gain the new fields only, every old field byte for byte the same; `combat-moving` is a second run, the
  same to the first turn, that answers `move`, so its decision asks where to. The spots of the turn are the view's
  `board.moves` (answers `move` and `x,y`, said "N ft" or "N ft, gives an Opportunity Attack", the cost "N ft", the
  route its `path`); while Move asks, the decision's own square options (the label said, the cost the label's feet).
  `reach` is the view's `reach` over 5, `cover` the view's `cover` with
  the shield's words. `RecordedViewTest` reads them, and checks that every square's first answer and every option
  aimed at a fighter is an option of its decision.
- **Acting** (`ui.board`):
  - `FightBoard` washes the spots faintly. A mouse resting on one, or a first tap where the board is played by touch,
    marks it stronger, dashes the route from the hero over the squares walked (red where it gives an Opportunity
    Attack), and shows the cost on a dark slip above the square, read out with what the square says. A click, a second
    tap, or the hero's token dragged and dropped on it takes it. A drag anywhere else still moves the map.
  - A mouse resting on a token, or a tap on it or anywhere on its square, shows the squares its melee reaches, dashed
    red, and the shield with its cover's mark on its shoulder while the player has something to aim at it, its cover's
    words read out as it shows.
  - `Framing.squareAt` finds the square under a point.
  - **`PlayIntents.walk`** takes a spot: only one the page's board offers, whose first answer is a choice of the page
    and none that ends the adventure early, with nothing open over the page. `PlayHolder` answers each of its answers
    in turn through `AnswerDecision`, each kept under the autosave as any answer is (so Move then the square is two
    answers in the log, each taken back by Undo as any answer is). A refusal stops the
    rest, and the run is shown as the answers taken left it, with the refusal said.
- **The zoom keys** (decision B, the owner's): `ZoomKeys`, read by `Play`'s key handling before the number keys while
  a board is on the page (a drawer or a question open over it holds the keyboard itself, so they are not read then): `]` zooms in, `[` zooms out, `F` fits. With Ctrl, ⌘ or Alt held
  they are not the board's. The typed character is read first, so a layout that types a bracket without a modifier
  works, and else the key by its place; a layout that needs Option or AltGr for a bracket (a German or French Mac) has
  only the zoom buttons and `F`, since a held Alt is never the board's. `0`, `−` and `=` still pick the tenth to twelfth
  choice. `ZoomKeyHint` tells them under the board on a desktop, so it hides none of its squares, read out as one
  sentence; a phone played by touch shows none. `BoardKeysTest` holds all of it.
- **On purpose**:
  - **The cost shows for a square of the question of where to as well**, not only in the square's hover title, which a
    finger never sees.
  - **The first tap previews by touch**, as decision 13 sets it out. A mouse still takes it at the first click.
  - **The shield and the reach show on a tap** as well as on hover, since a phone has no hover.
  - **The shield shows for what the token's menu would hold.** The board shows it while `aimedAt` holds one, and `aimedAt` leaves Study out. Cover
    changes nothing Study does, so a shield beside it would only tell what no choice uses.
  - **The shield's words are read out** as it shows, not only as a hover title.
- **Pictures** (`FightPicturesTest`): the route to the pines pointed at (`fight-route-desktop`), a route that gives the
  chief an Opportunity Attack (`fight-risky-route-desktop`), a square tapped once on a phone (`fight-route-phone`), the
  chief pointed at and tapped, with its reach and shield (`fight-chief-desktop`, `fight-chief-phone`), and the squares
  of the question of where to (`fight-moving-desktop`, `fight-moving-phone`). U9a's pictures change with the spots
  washed, and the zoom keys told on a desktop.
- **Typed findings: what `DndView.combat` needs besides U9a's.** Held for the D&D track (the other Mac) and U10; no D&D
  rules code was changed.
  - **The squares the player can walk to, with their routes and costs.** The Kotlin state has `Terrain.reachable` and
    `walksFrom`; a view rule must give each square its path and its feet, difficult ground counted double, and on the turn answer Move and then the square.
  - **Move as a question of where to.** The Kotlin D&D decisions must offer `move` and then a square
    (`dnd5.5e:moveTo`), or one square option each on the turn, for a square to
    answer them.
  - **What is aimed at each fighter.** `DndView` must say it
    per fighter, since the UI never parses an option.
  - **Melee reach** per creature, and **cover against the player** per creature (from the
    player's square, as +2 or +5 with the words for each).
- **U9b-2, the rest of U9b**, not built here:
  - **The token's menu.** Its look is not in the mocks (`a-fight-target` picks a target in the panel beside the map,
    and a token's menu is not drawn), so it waits on the owner's question below. `aimedAt` is in place for it, and so
    is "out of reach" and "no attack left".
  - **Acting on a foe** while picking targets or aiming an area: the pick bar (its count, Cast and Back), the area's
    outline and who it catches (it needs the shapes), Esc as Back.
  - **The keyboard cursor** (decision 8): arrows over the squares, Enter, Tab through the tokens, the square said.
  - **The mocks' layout**: the map wide with the actions in a panel beside it (`a-fight`, `a-fight-target`), and the
    phone's sheet of actions pulled up below the map (`a-fight-phone`), with Confirm for a square tapped once.
  - **Ctrl or ⌘ with the wheel** to zoom.
- **The owner's question for U9b-2: what a tap on a foe does.** The mocks pick a target in the panel beside the map instead and draw no menu.
  - **A. A menu beside the token**: its options as rows on a slip of vellum by the token, the first
    taken by a click or a second tap.
  - **B. The panel answers the tap.** A tap on a foe narrows the actions in the panel (or the phone's sheet) to those
    aimed at it, each still numbered; the board draws no menu.
  - **Recommended: B.** It follows the mocks, keeps one place where actions are read and numbered, and on a phone the
    sheet already holds the actions where a thumb reaches them.
  - **B, decided by the owner, 2026-12-12.** A tap on a foe (a click, or Enter on the keyboard cursor) draws no menu on
    the board. It narrows the action panel, or the phone's pull-up sheet, to the actions aimed at that foe, still
    numbered, so the number keys pick them. Tapping the foe again, tapping elsewhere, or Esc goes back to all actions.
    Where nothing can be aimed at the foe, the panel says why ("out of reach", "no attack left"), in words the system's
    view gives, never reckoned by the UI. The shield stays showing while the foe is picked (the U9b quirk, where a
    click on a foe on a desktop hid its shield again, is fixed).

### U9b-2 in detail

Built on `claude/kotlin-board-targets`: the owner's decision B above, the mocks' layout (the panel beside the map, the
phone's pull-up sheet with Confirm), and the keyboard cursor. The rest is U9b-3, below.

- **The seam**: **`Combat.Fighter.whyNot`**, optional, the system's words for why nothing can be aimed at a fighter
  now, none where it has none to say.
- **The recordings** (the U9b recorder, extended; the same seed, inputs and answers; recorded twice, the same bytes):
  `combat-first-turn`, `combat-lit` and `combat-moving` gain `whyNot` only, every earlier field the same. It is the
  note for a foe (a fighter on the other side from the player) with nothing aimed at it while the player
  is asked something, "<name> is out of reach. Move closer first." where an option aims at a fighter of that foe's
  side, and else "You have no attack left this turn." On the first turn the goblin warrior is out of reach (it is down);
  once the wizard has cast Light, and while Move asks where to, both goblins
  have no attack left. `RecordedViewTest` reads them, and checks that every option aimed at a fighter is a choice
  drawn, so a narrowed list loses none.
- **The pick** (`table`): `PlayScreen.picked`, the fighter picked, put away as each new page is shown.
  `PlayIntents.pickFighter` picks a fighter of the page's fight that has something aimed at it or words for why not,
  and otherwise puts the pick away; it answers nothing, so it is taken whatever the game is working on.
  `PlayScreen.aimed` is the page's choices whose option the picked fighter's `aimedAt` holds, in their groups, and
  `PlayScreen.numbered` is what the number keys pick: those, numbered from 1, or else every choice of the page.
  Picking from the narrowed list is a choice of the page, through `choose`, `PlayHolder` and `AnswerDecision`.
- **The panel** (`table.AimedAt`): All actions (a 48dp button, which puts the pick away), the heading "Aimed at <name>"
  and, where nothing is aimed, the `whyNot` words, both read out as they show (a polite live region), then the
  narrowed `ChoiceList`. Esc puts the pick away too, read by `Play`'s key handling before the number keys.
- **The board** (`board.FightBoard`): a click or tap on a token, or anywhere on its square, picks its fighter, or puts
  the pick away when it is the one picked; a tap anywhere else on the board puts it away. The reach and the shield
  show while a fighter is pointed at, picked or under the cursor, so a click never hides them. A token is read out by
  its fighter's name, with its cover's words after it while the shield shows.
- **The keyboard cursor** (decision 8): the board takes the keyboard (Tab), showing a cursor in the focus colour on the
  player's own square. The arrows move it within the board, showing the route and cost of a square that answers, or a
  fighter's reach and shield, and saying what is there (a square's `said` on its cost slip; a fighter's name and
  details; else "Nothing to do there."). Enter or Space takes the square or picks the fighter. Tab goes on through the
  tokens, each a button with a focus ring that Enter or Space picks.
- **The layout** (`table.Battlefield`): while a fight is on the page, a desktop draws the board wide on the table with
  the page's words and actions in a 400dp panel of page beside it (`a-fight`, `a-fight-target`), in place of the open
  book. A tablet or a phone draws the board above and the actions in a sheet at the foot, 42% of the room, pulled up
  to 65% by its handle (so the board keeps a row of squares or more) (a fingertip tall, by a tap, Enter or a drag; read out as what it would do). By touch, a square
  tapped once is offered at the sheet's foot as one Confirm button with what the square says, which takes it.
- **A pick pulls the sheet up** (decided by the owner, 2026-12-12): on a phone, picking a fighter on the board pulls the
  sheet up, so every action aimed at that fighter is in view, where lowered about one showed. The sheet is the
  tablet's too, so a tablet does the same; a desktop's panel is unchanged. The sheet moves as the handle moves it, in
  one step with no animation, so reduced motion needs nothing more. Putting the pick away leaves the sheet where it
  is, and the sheet let down by hand while a fighter is picked stays down until the next pick (`PlayAimedTest`;
  `fight-chief-phone` shows it).
  So the fighter stays in view on the strip of board the pulled-up sheet leaves, a board played by touch brings the
  fighter picked to its middle (`Framing.centred`, as far as the board goes), and draws its three zoom buttons in one
  row at its foot, each still a fingertip, in place of a column down its side that covered nearly all that strip; the
  row stands at the board's head while the fighter picked is in its lower half, so it never covers that fighter
  (`BoardPickingTest`). A desktop's buttons stay a column.
- **Ctrl or ⌘ with the wheel** (`board.FightBoard`): a notch away zooms in about the pointer by one step, a notch
  towards out; the wheel alone is left to scroll.
- **On purpose**:
  - **No menu on the board** (the owner's decision B). A tap narrows the panel instead.
  - **A click on a foe with one thing to do does not do it at once.** The board narrows the panel to it, and the player takes it
    from there, as every other action is taken.
  - **"Out of reach" and "no attack left" are said in the panel**, as the heading of what is aimed at the foe, not on a
    slip beside its token, since the board draws no menu. The words are the view's (`whyNot`), not reckoned by the UI.
  - **Allies and the player's own token are picked as foes are** where something is aimed at them (Oren's Help and
    Mage Armor; the wizard's own Dash, Dodge and End your turn). The words for why not are only for foes.
  - **Enter on a square two creatures share** picks the first fighter there. Neither shipped fight has two on a square (U9b-3).
  - **The cursor says what is there, not the square's name.** The cursor says only what stands or answers there (a square's own words name it where the
    view does, as while Move asks where to).
  - **A desktop's fight is laid out as the mocks draw it**, the board wide and the actions in a panel, and the party's
    row under the painting is not drawn then; the hero's vitals are in the bar.
- **Typed findings: what `DndView.combat` needs besides U9a's and U9b's.** Held for the D&D track (the other Mac) and
  U10; no D&D rules code was changed.
  - **Why nothing can be aimed at a foe** (`whyNot`), per fighter, as above: out of reach while an attack on another
    foe of its side is offered, else no attack left; only for a foe with nothing aimed at it while the player is asked.
- **Pictures** (`FightPicturesTest`): the chief clicked, the panel narrowed to what is aimed at it with its shield
  (`fight-chief-picked-desktop`), and tapped on a phone, the sheet narrowed (`fight-chief-phone`, which now shows it); the goblin
  warrior clicked, out of reach (`fight-out-of-reach-desktop`); a goblin clicked once the Light is cast, no attack
  left (`fight-no-attack-left-desktop`); the cursor moved onto the chief (`fight-cursor-desktop`); and the sheet pulled
  up (`fight-sheet-raised-phone`). Every earlier fight picture changes with the layout, and `fight-route-phone` shows
  Confirm.
- **U9b-3, the rest of U9b**, not built here (U9b-3 built the first, second and fourth items and part of the third; the
  rest is U9b-4, "U9b-3 in detail"):
  - **Acting on a foe while picking targets or aiming an area**: the pick bar (its count, Cast and Back), the area's
    outline and who it catches, and Esc as Back there. It needs a recording of the old `dnd5.5e:targets:` and
    `dnd5.5e:aim:` decisions and port data for the old `shapes`.
  - **The cursor on a zoomed board** kept in view as it moves, and Enter going through the creatures sharing a square.
  - **What the mocks draw that the view does not give yet**: the turn's Action, Bonus action and Reaction marks, the
    movement left as a bar, the legend, the chance to hit beside each target and a target's armour class, the panel's
    "<name>'s turn" heading, End turn pinned at the sheet's foot (which would need the UI to know `pass` by its id), and
    the phone's Map tab.
  - **A narrowed action's area or target shown on the board** while it is pointed at.

### U9b-3 in detail

Built on `claude/kotlin-board-picking`: picking targets one at a time and aiming an area, the cursor on a zoomed board
and on a shared square, and the touch zoom row clear of tokens. The rest is U9b-4, below.

- **The seam** (`shown.Combat`, every new field optional, so a system that gives none draws U9b-2's board):
  - **`Combat.picking`**, a `Combat.Picking`, while the player picks targets one at a time or aims an area: the
    system's words for how far it has got (`said`), the option that casts it (`cast`, none until it can be cast) and the
    one that goes `back`. The UI knows neither by its id.
  - **`Combat.Fighter.chosen`**: how many times the fighter is chosen as a target so far, 0 where it is not.
  - **`Combat.Board.Spot.area`**: where an area is aimed at the square, the squares it lands on; every one on the board.
- **The recordings** (the U9b-2 recorder, extended; the same seed, inputs and answers; recorded twice, the same bytes):
  `combat-first-turn`, `combat-lit` and `combat-moving` gain the new fields only (`picking` null, `chosen` 0, `area`
  empty), every old field the same. Three new branches from the wizard's first turn, each a run of its own the same to
  there: `combat-picking` answers `spell:srd52:spell/magic-missile|pick` and `+rearguard:chief-1` (one dart of three,
  no Cast, since darts repeat), `combat-picked` two more `+rearguard:chief-1` (three of three, Cast), and
  `combat-aiming` answers `spell:srd52:spell/sleep|aim`. The mapping: a `dnd5.5e:targets:` decision's count and the
  creatures chosen are read from its id (`said` "N of T chosen"; `cast` where the
  decision offers `cast`; `back`); a `dnd5.5e:aim:` decision says "Choose where it lands" with `back`. Its square options
  are spots as the question of where to move's were (the label said, no cost), each with `area` every square the old
  `covers` gives from the player's square for the view's `board.shapes` of the action aimed. `chosen` counts each
  fighter in the decision's chosen list. `RecordedViewTest` reads them and checks `cast` and `back` are options of the
  decision.
- **The pick bar** (`table.PickBar`), heading the actions in the panel or the sheet while `picking` is there: Back (its
  choice's label read out), the system's words (a polite live region), and once it can be cast the cast choice as the
  page's filled next step. Each is pressed through `choose`, `PlayHolder` and `AnswerDecision`, one answer at a time, so
  a pick of three darts is three answers and Cast, each in the log. Esc goes back too, read by `Play`'s key handling
  after a fighter picked is put away (Esc with a fighter picked puts the pick away first).
- **The board while picking** (`board.Token`): a fighter chosen is ringed in the selection's colour, with "×N" at its
  foot where it is chosen more than once, and read out "<name>, chosen" or "<name>, chosen N times", in the turn order
  as on the board. A tap on a fighter narrows the panel to its add and take-back options (decision B), as on the turn.
- **The board while aiming** (`board.FightBoard`, `Pointing`): every square in range answers. Pointing at one, tapping
  it once by touch, or the cursor on it, washes and edges the squares the area lands on and shows what the square says
  (who it catches) on the slip; a click, a second tap, Enter or Confirm aims there. A square a fighter stands on is aimed
  at, not the fighter picked, by tap, click, the token's own button and Enter alike. The hero's token is not dragged
  while aiming (`BoardAimingTest`).
- **The cursor**: each arrow brings its square whole into the frame, moving the board the least (`Framing.kept`), so a
  zoomed board follows it. Enter on a square several stand on goes round them from the one picked, passing over any
  with nothing aimed at it and no words for why (`nextOn`); the first there where none has.
- **The touch zoom row** (`zoomRowAt`): it stands in the first corner of bottom right, top right, bottom left and top
  left that covers no token's square, nor the square tapped once and the square above it, where its slip shows, and only where every corner covers one by U9b-2's rule (at the foot, or at the
  head while the fighter picked is in the lower half). `fight-zoomed-phone`'s "+" no longer covers Bram.
- **On purpose**:
  - **A tap on a fighter while picking targets narrows the panel** (decision B) to its add and take-back options. The owner may want a tap to add at once
    for this case (below).
  - **A self-centred area (a cone, a line, a cube from the caster) is aimed only at the eight squares beside the
    player.** Turning a point anywhere into the nearest of the eight ways would be reckoning over squares
    the view does not give, so the board only answers the squares that answer. Neither recorded fight's aims
    are self-centred (Sleep is aimed at a square in range).
  - **No ring on the creatures an area would catch**, since the board's own geometry could disagree with the rules'
    own list. The board shows the outline and the system's words for who it catches.
  - **The pick bar heads the actions**, in the panel or the sheet, as `a-fight-target`'s header does, not over the
    board's top; so it covers no square and the touch zoom row keeps its corners.
  - **The hero's token is not dragged while aiming**.
  - **Esc goes back wherever the page has the keyboard**, not only while the board has it; with
    a fighter picked it puts the pick away first.
- **The owner's question: a tap on a foe while picking targets.**
  - **A. As on the turn** (built): the panel narrows to "One at <name>" and "Take one back", and the player presses one.
  - **B. A tap adds**: a tap adds a target at once where adding is all there is to do to it (a second tap on a
    chosen one taking it back where the pick is full), the panel unchanged.
  - **Recommended: B.** Picking darts is the one moment a tap's meaning is obvious, and A costs two presses a dart.
- **Typed findings: what `DndView.combat` needs besides U9a's, U9b's and U9b-2's.** Held for the D&D track (the other
  Mac) and U10; no D&D rules code was changed.
  - **The pick's progress** (`picking`): while picking targets, the words for how many are chosen of how many, the cast
    option once offered and back; while aiming, back. The Kotlin D&D decisions must offer picking and aiming as the
    old `targets:` and `aim:` decisions did, one answer a target.
  - **How many times each fighter is chosen** (`chosen`).
  - **Where an area lands** (`Spot.area`), for each square an area can be aimed at: the squares it covers from the
    caster by the rules' own geometry.
- **Pictures** (`FightPicturesTest`): one dart of three (`fight-picking-desktop`), all three with Cast
  (`fight-picked-desktop`, `fight-picked-phone`), Sleep aimed at the chief pointed at (`fight-aiming-desktop`) and
  tapped once with Confirm (`fight-aiming-phone`), and the cursor moved past the edge of a zoomed phone board
  (`fight-cursor-zoomed-phone`). Phone pictures whose zoom row covered a token change (`fight-zoomed-phone`).
- **U9b-4, the rest of U9b**, not built here, each needing view data and a recording not yet made:
  - the turn's Action, Bonus action and Reaction marks, and the movement left as a bar;
  - the legend;
  - the chance to hit beside each target, and a target's armour class;
  - the panel's "<name>'s turn" heading;
  - End turn pinned at the sheet's foot, marked by the port (the UI must not know `pass` by its id);
  - the phone's Map tab;
  - the touch zoom row kept clear of a slip shown below the square tapped once, as it is where that square stands at
    the frame's top; `zoomRowAt` keeps clear only the square above it;
  - a narrowed action's area or target shown on the board while its row is pointed at or focused.

### U9b-4 in detail

Built on `claude/kotlin-board-turn`: what the player's turn has left, whose turn it is, a foe's armour class, End turn
pinned at the foot, the legend, and the slip of a square kept clear of tokens and of the touch zoom row. The rest is
U9b-5, below.

- **The seam** (`shown.Combat`, every new field optional and defaulted, so a system that gives none draws U9b-3's board):
  - **`Combat.turn`**, a `Combat.Turn`, while it is the player's turn: its `marks`, each thing the turn may be spent on
    in the system's words with whether it is `spent`, and the `movement` left, a `share` of the turn's whole and the
    system's words (`said`), none where the system shows none.
  - **`Combat.endTurn`**: the option that ends the turn, none where the decision offers none. The UI knows `pass` by
    this mark, never by its id.
  - **`Combat.Fighter.armour`**: for a foe, the system's words for how hard it is to hit, its armour class with the
    cover it has against the player.
- **The recordings** (the U9d recorder, extended; the same seeds, inputs and answers; recorded twice, the same bytes):
  every `combat-*` state gains the new fields only, every earlier field the same (checked by stripping the new keys and
  comparing): `marks` are Action, Bonus action and Reaction from the player's
  budget, spent where it is false; `movement` is the speed less the feet moved, "L of W ft left", none where the
  speed is 0; `endTurn` is `pass` where the decision offers it; `armour` is "Armor Class N", plus the
  cover bonus the shield reads, ", with half cover" or ", with three-quarters
  cover" after it, for each fighter on the other side from the player. One new state, `combat-walked`, from **seed
  u8a**, normal, goblin ambush: the first turn's Move and the first square 10 ft away, so 20 of 30 ft are left.
  `RecordedViewTest` reads them and checks `endTurn` is an option of the decision.
  U9d-2's states, recorded alongside, gained the same fields on merging, from the validator's own oracle over the
  same run (seed u8a, each decision matched by its id and options): `combat-begun` has no `turn` and no `endTurn`, the
  initiative's question coming before the player's turn; `combat-first-round`, `combat-struck` (the action spent) and
  `combat-round-two` have both; every earlier field the same.
- **The head of the actions** (`table.TurnHead`), in the panel or the sheet under the pick bar, so Back stays in view on a lowered sheet, and over the choices: "<name>'s
  turn" for the fighter whose turn it is, the marks each a dot, filled while not spent and hollow once spent (read out
  "Action, spent"), and the movement left as a bar with its words.
- **End turn pinned** (`PlayScreen.endTurn`, `listed`, `endTurnKey`): the choice `endTurn` marks is taken out of the
  list, narrowed or not, and drawn at the foot of the desktop's panel and of the phone's sheet as the same card, with
  its seal where a number key picks it. The number keys number it last, so the seals of the rest run on from 1 whatever
  place the decision drew it in; with a foe picked nothing aimed at it is the turn's end, so it shows with no seal and
  no key picks it. On the sheet a square tapped once puts Confirm in its place, the next step.
- **The phone's sheet in a fight** (`Play`'s `Leaf`, found by the validator): the sheet let down below the board heads
  with whose turn it is, as `a-fight-phone` draws it, with no scene title or lines above it. Every line told since the
  last answer was at first left off the sheet, leaving a line no cue plays (a lost attack, a foe fleeing, a spell's
  words) to the journal alone on a phone; #391 L-a puts the system's words for what happened back on the sheet, under
  the turn's head (below), the scene's words still left to the journal. The refusal of an answer stays on the sheet. The lowered sheet takes 55% of the room under the bars (it took
  42%), so the first two actions show whole above End turn (`FightSheetTest`). A desktop's panel keeps the scene's words.
- **A foe's armour class** (`table.AimedAt`): under "Aimed at <name>", in the system's words.
- **The legend** (`board.Legend`), on a desktop's panel under the turn's head: each mark the board has now, drawn as it
  is on a square (the board's own drawing over one square) with its words: the squares that give a foe an Opportunity
  Attack, difficult terrain, half and three-quarters cover, water, bright light (since #391, below), dim light and
  darkness. A phone's sheet keeps its room for the actions.
- **The slip of a square** (`board.slipBelow`, `slipAt`): over the square pointed at or tapped once, or under it where
  over it the frame's top would cut it off, or where over it it would cover a token and under it covers none and fits.
  The touch zoom row (`zoomRowAt`) keeps clear of the slip where it stands, over or under, in place of the square above.
  `fight-aiming-desktop`'s slip at K8 no longer half covers Tobin.
- **On purpose**:
  - **The mocks' turn head, End turn and armour class are new**. Their words are the
    system's (marks, movement, armour), and only "'s turn" is the UI's, as "Aimed at" is.
  - **End turn keeps a seal and its number key**, as the mocks draw it on a desktop; the phone's mock draws a plain
    button, but one card on both keeps the keys alike.
  - **Confirm takes End turn's place on the sheet** while a square is tapped once, so the sheet's foot holds one step.
  - **The legend is on the panel**, as the mocks draw it, not under the zoom buttons; it is left off a phone's sheet,
    as the phone's mock leaves it; water comes before the light, as the ground's kinds are listed. The old legend
    listed no lit squares; since #391 it names them "Bright light", beside dim light. It names no reach or cover of a named thing ("Ash can reach", "Dead
    horses: half cover"), which the view does not give.
  - **A square's slip goes under it where over it would cover a token**.
  - **The movement bar shows what is left**, not also the cost of the route pointed at as the mocks' hatched part does.
- **Typed findings: what `DndView.combat` needs besides U9a's to U9b-3's and U9d's.** Held for the D&D track (the other
  Mac) and U10; no D&D rules code was changed.
  - **The turn's marks** (`turn.marks`): the actor's action, bonus action and reaction, spent where its budget is.
  - **The movement left** (`turn.movement`): the turn's speed with its dashes, less the feet moved, as a share and in
    words.
  - **The turn's end** (`endTurn`): the decision's `pass` option.
  - **A foe's armour class** (`Fighter.armour`): its AC with the cover it has against the player, in the sheet's words.
- **The chance to hit: A, decided by the owner, 2026-12-13.** The question as it was put: The mocks draw "40% to hit" beside each target and "To hit: 13 or higher on the
  d20". No view offers a chance, and reckoning one is rules logic, not recording.
  - **A.** The D&D track adds a chance per option aimed at a foe to `DndView` (cover and advantage counted), and U9b-5
    draws it beside each target.
  - **B.** Show what the player needs on the d20 ("13 or higher"), from the AC and the attack's bonus, given the same way.
  - **C.** Leave it out: the armour class and each attack's "+4 to hit" already say it.
  - **Recommended: A**, as the mocks draw it, built once the view gives it.
- **Pictures** (`FightPicturesTest`): the wizard's turn once 10 ft are walked, the bar two thirds full
  (`fight-walked-desktop`, `fight-walked-phone`). Every fight picture changes with the head, the legend and End turn
  pinned, `fight-aiming-desktop` with the slip under K8, and `fight-chief-picked-desktop` with the chief's armour class.
- **U9b-5, the rest of U9b**, not built here:
  - the chance to hit beside each target, decided by the owner, 2026-12-13: A. Each option aimed at a foe shows its
    chance to hit ("40% to hit"), as the mocks draw it, cover, advantage and disadvantage counted. The D&D view works it
    out per option, given through a new optional port field, with a typed finding for the D&D track; U9b-5 draws it;
  - the phone's Map tab: the mocks put Map beside Story, Party, Journal and More, but do not say what Story shows in a
    fight or what Map hides; an owner question once U9b-5 is taken up;
  - a narrowed action's area shown on the board while its row is pointed at or focused, which needs the area of an
    action aimed at no square (an emanation round the player) as port data, and a recording of one: no shipped fight's
    first turn offers one;
  - the legend's reach and named cover, and the route's cost hatched on the movement bar.

### U9b-5 in detail

Built on `claude/kotlin-board-map`: the phone's Map tab, the legend's squares the player can reach, and the route's cost
striped on the movement bar. The rest of U9b-5's list waits on data no shipped fight gives, below.

- **The phone's Map: decided by the owner, 2026-12-17.** On a phone during a fight the bottom bar has Map, between
  Journal and More, as the mocks place it (`frame.BottomBar`, `GameBar.map`, `BarIntents.showMap`). It shows the board
  full screen with no sheet of actions (`PlayScreen.mapped`, `Battlefield`'s `mapped`), so the player can look about the
  map. Tapping a foe there picks it and brings back the Story tab's sheet, narrowed to the actions aimed at it and pulled
  up (`PlayHolder.pickFighter`); tapping a square once brings the sheet back with its preview and Confirm (`Play`'s
  `preview`, through `close`). Outside a fight there is no Map tab, as there was none before; a desktop and a tablet are
  unchanged. Map and the pick are view state only: every action still goes through `PlayIntents`, `PlayHolder` and
  `AnswerDecision`.
  - Story, Esc, Party, Journal and More put the board shown alone away, as the tabs are one place at a time; the token
    dragged onto a square there walks and keeps the board alone (a square it is dragged over is not told up as one
    tapped, which would bring the sheet back mid-drag, so on a desktop too the bar is striped by pointing, not mid-drag);
    the fight ending puts it away.
  - No number key takes an action while the board is shown alone, as none is on screen. The board is shown alone on a
    phone only: a window widened past one shows the page and its number keys again.
  - The page takes the keyboard back each time the board is shown alone and each time the page comes back
    (`holdsTheKeyboard`), so the number keys work at once even where the sheet's handle held the focus.
  - By touch the board given more or less room (the sheet coming back, or pulled up or let down) keeps its zoom and the
    point in its middle (`Framing.carried`), and the square tapped once is kept in view (`Framing.kept`), so a square
    tapped on the board alone is still where the player looked. By mouse, and on a new board, it opens afresh as before.
- **The route's cost on the movement bar** (`table.TurnHead`'s `spending`, on a desktop's panel; the phone's compact
  head draws no bar): while a square that answers is pointed at, by the mouse or the keyboard's cursor, the share of
  the turn's whole movement its walk spends is striped at the end of what is left, the solid part what the walk would
  leave, as the mocks draw it. The square pointed at is told up by the board on a desktop as by touch (`onPreview`).
- **The legend's "can reach"** (`board.Legend`'s `acting`): first in the legend, while any square that answers has a cost
  (a walk, as against an area aimed, which costs nothing to tell), the squares the one whose turn it is can walk to, drawn
  as the board washes them, with "<name> can reach". The name is the system's; " can reach" is the UI's words.
- **The seam** (`shown.Combat`, optional and defaulted): **`Combat.Board.Spot.spends`**, the share of the turn's whole
  movement walking there spends, from 0 to 1, none where the system shows none.
- **The recordings** (recorded again; the U9b-4 and U9d-3 recorders were not kept): seed **u8a**,
  normal, goblin ambush, the plugins root, the wizard's ready hero. It plays to each state again (`combat-first-turn`
  and `combat-first-round` after the initiative's `decline`, `combat-moving` after `move`, `combat-walked` after `move`
  and `7,4`), checks the decision id and that every square's walk costs what the recording says
  (`moves[].feet`), and adds `spends` (the walk's `feet` over the player's speed) after each spot's `cost` line. No
  other line changes: stripping the new lines gives the committed bytes back, and recording twice gives the same bytes.
  The other states keep no `spends`; the reader takes it as none (`RecordedView`).
- **Differences from the mocks, on purpose**:
  - **The phone's mock draws Map selected with the sheet of actions up**; the owner's decision shows the board alone.
  - **"Can reach" is the walk's squares**, the board's wash, as the art direction's "reachable squares" read; the old
    board's legend had no such entry and named no melee reach either.
  - **The movement bar's stripes show on a desktop only**: a phone's sheet keeps its compact head with no bar.
- **Typed findings: what U9b-5 leaves, and what `DndView.combat` needs.** Held for the D&D track (the other Mac) and U10;
  no D&D rules code was changed.
  - **The walk's share of the movement** (`Spot.spends`): the feet of the walk over the turn's whole speed with its dashes.
  - **An action's area round the player**, shown while its row is pointed at or focused (an emanation
    outline): not built. No shipped fight offers one: a sweep with each ready hero (fighter, rogue, cleric,
    wizard), seeds u8a and bot-0 to bot-4, normal, every player decision through goblin ambush (385 fight views), offered
    no emanation (the emanation spells are level 3 and up, Turn Undead needs Channel Divinity and undead, and the level
    up comes after the last fight). With nothing to record, no port field is added (rule 5); it waits for content that
    offers one, with its recording.
  - **Named cover** ("Dead horses: half cover"): not built. The content names no cover (a battle map's `h` squares carry
    no name; the names are only a comment in the encounter's file), so there is nothing to
    record. It needs the content format to name a map's marks first.
  - **The chance to hit** (decided by the owner, 2026-12-13: A): not built, and no port field added, since nothing could
    read or fill it yet (rule 5). The D&D view works out a chance per option aimed at a foe, cover, advantage and
    disadvantage counted, and a later slice draws it beside each target.
- **Pictures** (`MapPicturesTest`): the board alone on a phone's Map (`fight-map-alone-phone`); a square tapped there
  bringing the sheet back with Confirm (`fight-map-tapped-phone`); a square ten feet on pointed at once ten feet are
  walked, its share striped on the bar (`fight-walk-cost-desktop`). Every desktop fight picture with squares to walk to
  changes with the legend's "can reach", every phone fight picture with Map in its bar, and a desktop picture with a
  square pointed at with the stripes.

### U9c in detail

Built on `claude/kotlin-board-die`: our own Compose d20 (decision 9), thrown on the table for the player's own rolls.

- **The seam** (`application.port.input.shown.Roll`), two optional fields, defaulted so every view compiles unchanged:
  - **`mine`**: whether the player's own hero rolled it. `foe` alone cannot tell the player from a companion, and the
    die is thrown for the player's rolls only; everyone else's d20 is U9d's cue.
  - **`setAside`**: the die rolled beside the one that counted and set aside, as with Advantage or Disadvantage, a
    `Kept`. It lies only beside a die that counted, of the same sides (`RollTest`).
- **Which rolls are thrown** (`ui.dice.thrownBetween`): the player's own rolls (`mine`) whose die that counted is a
  d20, made by the inputs an answer added, in the order made. The holder sets `PlayScreen.thrown` from them only when
  an answer is shown, so a run begun, taken up from a save or taken back throws none, though its last input's rolls are
  still in `Session.rolls` (`DiceHolderTest`). `PlayIntents.putAwayTheDice` clears them. Nothing of it reaches the
  session or a save: the dice are the screen's alone.
- **The die** (`ui.dice`): `D20Shape`, an icosahedron from the golden rectangles' corners, its faces numbered so that
  opposite faces add up to 21; at rest it turns the face rolled to the eye, tipped back a little so its sides show
  (`D20ShapeTest`: each of the twenty faces shown at rest). `D20` draws it on a canvas with no library: the faces
  turned to the eye, back to front, each lit by how squarely it meets the light, the numbers written upright, the face
  shown's large and its neighbours' small and faint. Red wax, gilt on its highest face, dark leather on its lowest
  (`look.Dice`).
- **The throw** (`ui.dice.ThrownDice`): each roll's die tumbles in for 800ms, spinning about a slant of its own and
  slowing, and falls from a little larger to its size; once at rest its note shows under it, on a slip of leather: the
  roll's label, its arithmetic and the outcome's mark, in the journal's words. A die set aside is drawn smaller and
  faint beside the one kept. The dice lie at rest 1.4s and are put away. In a fight they are thrown in the middle of the
  board's panel, the turn order with the map, so a little above the map's own middle, desktop and phone alike; out of
  one (a check), in the middle of the page.
- **Never in the way** (`ui.dice.skipsTheDice`, on the game screen): the dice take no press. Any press or key while
  they roll puts them away and still does what it does, a choice pressed or picked by its number key taken as ever,
  and a press on the dice or their note reaching what lies beneath: the note is drawn, not a `Surface`, which would take
  the press (`ThrownDiceTest`, the validator's find).
- **Less motion** (`LocalStill`): the dice are at rest from their first frame and put away after 600ms.
- **Read out**: the dice are a polite live region, read as the journal reads each roll ("Corin Vale · Throw Dagger →
  Goblin Chief · 13 + 6 = 19 vs AC 17, hit").
- **Heard**: `Sting.Dice`, Kenney's CC0 "dice-throw-1" from Casino Audio, already Ogg Opus, plays as the
  player's dice are thrown, after the ending's and the defeat's sounds and before the page's; credited in About and
  `credits.json`.
- **Differences, on purpose**:
  - **No throw by hand.** The mocks'
    motion table (`ui-mocks/ART-DIRECTION.md`, 7) has the die tumble and settle in 900ms or less, skippable on any
    input, so it rolls at once and never holds the game up.
  - **800ms, not 1100ms**, for the same reason, and 1.4s at rest; 600ms under less motion.
  - **Two dice for Advantage or Disadvantage.** The die shows the one set aside beside it where the view gives it (`setAside`).
  - **In the middle of the board**, not between the attacker and its target: `Roll` names no fighter. Where on the
    board a roll lands is U9d's, with the cues.
  - **Only the player's rolls.** Every other fighter's attack and save is U9d's cues.
  - **One clatter, not one of three**: a `Sting` is one sound.
  - **No dice skins.** Skins chosen in a dice panel (`14-dice-panel`) are left out; the die wears
    the book's wax and gilt.
- **Typed findings: what `DndView` needs for the die.** Held for the D&D track (the other Mac); no D&D code was
  changed.
  - **`Roll.mine`**: true for a roll the player's own hero made (a `RollReported` or `DeathSaveRolled` whose actor is
    the player). Until it is given, the live game throws no die.
  - **`Roll.setAside`**: the d20 rolled and set aside with Advantage or Disadvantage. D&D's `RollReported` keeps only
    the natural roll that counted, so the event would need the other die as an outcome (a new optional field).
- **Recordings**: none new. The recorded `rollReported` holds neither field, so the pictures' rolls are named
  fixtures (`Throws.kt`); the plain throw is the wizard's dagger at the chief as `rolls.json` recorded it (13 + 6 = 19
  vs AC 17, a hit).
- **Pictures** (`DicePicturesTest`, desktop and phone over the recorded fight on the road): `dice-thrown`, the dagger
  at rest on 13; `dice-highest`, on 20, gilt; `dice-lowest`, on 1, dark; `dice-advantage`, 17 kept and 5 set aside;
  `dice-still`, at rest from the first frames with less motion. `drawer-desktop`, the Menu's About, changes with the new credit.
- **Left for later**: damage dice (a handful thrown where a blow lands), the dice of others and a die landing by
  the fighters, both with U9d's cues; the in-game motion setting (owed since U5).

### U9d in detail

Built on `claude/kotlin-board-cues`: the board tells how the fight stands and plays what the last answer brought about.
The first, coherent part of U9d; the rest is U9d-2, below.

- **The seam**, every field optional and defaulted, so every view compiles unchanged:
  - **`Combat.Fighter.health`**: the share of its hit points a fighter has left, 0 to 1, none where the system shows
    none. **`conditions`**: the `Combat.Condition`s it is under, each a `mark` on its token (two letters, such as "Pr",
    so prone, poisoned and paralyzed stay apart) and the system's words (`said`). **`kind`**: the `Combat.Fighter.Kind`
    of creature it is, its name and the picture the party first sees it in, none where it has no picture of its own.
  - **`Session.cues`** and **`SystemView.cue`**: what the last input brought about, in order, as `Cue`s: `Rolled` (who
    rolled, at whom, the `Roll`), `Hurt` (who, how much, the system's line) and `Gained` (who, the condition's word, the
    line). `BoundTable.cues` asks the view of each of the system's own events, read against the state before it, so
    the session keeps what it told (`Telling`s) and words its lines and cues from them. None for a run begun or taken
    up. Cues are outcomes the events already carry, never reckoned by the UI, and never saved.
- **Health rings** (`ui.board.Token`): 3dp outside the token, `hp` on `hp-track`, drained clockwise from the top
  (the mocks, 5.13), draining over 400ms as a blow lands, at once with less motion. A fighter with none left is down:
  faint and grey, with no ring or badges, read out "down".
- **Condition badges**: one dark disc over the token's head for each condition, its two letters in parchment; the
  conditions are read out after the name. On the turn order too.
- **Cues** (`ui.board.Cues`, over `FightBoard`): played one after another once the player's own dice are put away.
  Another fighter's d20 tumbles down between it and its target (over it for a roll at no one), and its outcome's word
  shows over the one it was rolled at; the player's own roll shows only its word, its die being thrown on the table. A
  blow's damage rises from the one it landed on; a condition's word over the one that gained it. 900ms a roll (the
  mocks' limit for a die), 650ms a blow, 550ms a condition; under less motion nothing moves and none shows longer than
  600ms. Each is read out as a polite live region in the journal's or the system's words. They take no press: any
  press or key puts them away (`PlayIntents.putAwayTheCues`) and still does what it does, but for one putting the
  player's own dice away, which leaves the cues to play after them.
- **The first sight of a foe** (`ui.board.FirstSight`): the kinds of foe an answer brings the party its first sight
  of in the run stand on a plate over the page: up to three pictures, "A foe appears" or "Foes appear", their names in
  a sentence, and Continue (Esc). Read out as it shows; a press on the plate, Continue or Esc puts it away
  (`PlayIntents.putAwayTheSight`), and a press on the plate takes nothing hidden under it; any other press or key puts it away too and still does what it does. `PlayHolder` remembers the kinds seen, the screen's alone: a run begun or taken up
  has seen its own already, and a kind seen is not shown again after Undo.
- **The legend** stays with U9b-4, as that list has it (built there).
- **Typed findings: what `DndView` needs for the cues.** Held for the D&D track (the other Mac); no D&D code changed.
  - **`Fighter.health`**: a combatant's hit points over its maximum, clamped at 0.
  - **`Fighter.conditions`**: each condition the combatant is under, its two-letter mark and its name; Dodging and Hidden
    are badges here too.
  - **`Fighter.kind`**: the monster's name and its art, for a foe with art of its own.
  - **`DndView.cue`**: an attack roll, a check or a death save as `Rolled` (the roller, an attack's target, the roll as
    the journal words it, with `mine`); damage taken as `Hurt` with the journal's line; a condition gained as `Gained`,
    "resists …" left out; nothing for a foe the party cannot see, but its attack on the party.
- **Recordings**: the recorder of U9b-3 adds `health`, `conditions`, `kind` to every fighter and `cues` to each state,
  the cues since the input before, mapped from the recorded cues and journal rows. Every earlier field is unchanged.
  One new state, `combat-gained`, from **seed u8d** (the same inputs as the rest, normal, goblin ambush): fought to the
  first time the player is asked after a fighter gains a condition, the warrior shooting and missing, the chief
  fumbling, the warrior falling prone and incapacitated and the chief taking 5 psychic damage. u8a gives none soon.
- **On purpose**:
  - **One colour of ring**, `hp` on `hp-track` as the mocks set it.
  - **Every condition a badge**, Dodging and Hidden among them.
  - **A down token** is faint and grey.
  - **The others' dice land between the two**, smaller than the player's (U9c threw them in the middle).
  - **No sound with a cue, for now**; the
    dice's clatter is the player's own. Not settled by the mocks, whose principle 6 keeps sound for damage, a
    condition, a turn and a roll, and whose Settings have an Effects switch: an owner question, below.
  - **The board shows how the fight stands after the answer as soon as the page shows**: the rings drain, a fighter
    falls faint and its badges appear before the cues that tell why have played. U9d-2.
  - **The plate** stands over the page, not filling it.
- **Pictures** (`CuesPicturesTest`, desktop and phone over the recorded fight): `fight-gained`, the rings and the
  warrior's badges; `cue-shot`, the warrior's die landed between it and the wizard with its miss over him;
  `cue-hurt-desktop`, the chief's −5 rising; `first-sight`, the goblins' plate. Every fight picture changes with the
  rings, and those where the warrior is down (the first turn) with it faint.
- **U9d-2, the rest of U9d**, not built here:
  - a walk played along its path (the mocks' token move), and a lunge and caption of who does what;
  - the cues of an answer that ends the fight, held before the next scene;
  - lasting areas (clouds, auras, wall spells, a dim light's glow) and the light everywhere else (a dim or dark map),
    which no shipped fight has and the recorder refuses;
  - the fog over what the party has not seen;
  - damage dice thrown where a blow lands, and the dying ring (dashed, with the Dying badge);
  - the board held as it stood before the answer while the cues play, each token changing as its cue plays;
  - the board's other moments, which no `Cue` carries yet: a heal's +N rising, "Down!" over a fighter down, the
    fight's start ("Roll for initiative!", and who is surprised) and end (Victory, Defeat or the fight is over), a
    spell's glow as it is cast, the turn passing, a legendary action, Legendary Resistance with how many are left, a
    lair action, and a save resisted ("resists …"); `actorDowned` and `actorDefeated` are shared events
    (`Occurrence.Told`), which `BoundTable.cues` passes over, so a fighter down needs its own way to the board;
  - Esc while both the plate and the cues show puts the plate away only, the cues playing on.
- **Typed findings for the D&D track** (validation): `Fighter.health` clamped to 1 as well as 0, since the port refuses
  more (temporary hit points are not health); "riding …" and
  "Legendary Resistance (N left)" are not conditions; `SystemView.cue` reads only the state before the event, where a
  foe unseen both before and after it would be hidden.
- **Owner question (validation): sound with the cues.** Answered B, decided by the owner, 2026-12-13; built in U9d-2. U9d plays no sound for a cue (a hit,
  a miss, a blow, a heal, a condition). A: stay silent, the dice's clatter the
  only sound of a fight. B (recommended): in U9d-2, add CC0 cue sounds and play them on the Effects bus, so the
  Effects switch turns them off. C: a sound only for a blow landing on the party. Silence is safe until answered, and
  adding sound later changes nothing else.

### U9d-2 in detail

Built on `claude/kotlin-board-cues-2`: the rest of U9d's first list but what is left for U9d-3, below.

- **Sound with the cues: B, decided by the owner, 2026-12-13.** The board's cues make sounds: CC0 cue
  sounds, played on the **Effects** bus, so the Settings Effects switch turns them off. The player's own
  roll keeps the dice's clatter from U9c and makes no other. The mapping:
  - another fighter's roll, an attack, a check or a death save: the dice (`Sting.Dice`, the clatter U9c ported);
  - a blow: `hit`; a critical hit: `hit` with `critical` over it;
  - a condition gained, and a save resisted ("resists …", the old `status` kind): `status`;
  - a fighter down: `down`; the fight begun: `fight-start`; the fight over, however it ended: `fight-won`;
  - the turn passing: `turn`; a step: `step`;
  - a legendary action: `legendary`; Legendary Resistance: `resist`; a lair action: `lair`;
  - a heal, a spell cast and a miss: none, since there is no file for them.
  `Sting.of` maps each cue to its sounds; the board tells the screen each cue as it begins (`PlayIntents.hear`), the
  holder tells `Accompanist.cue`, and `Accompaniment` plays it as the Effects setting allows. A cue skipped is not heard.
- **Licences**: every file is Kenney's (kenney.nl), CC0 1.0, as `credits.json` gives it, copied
  peak-normalised, mono Ogg Opus: `hit.ogg` (impactPunch_heavy_000), `critical.ogg` (impactPlate_heavy_000),
  `resist.ogg` (impactMetal_heavy_000), `legendary.ogg` (impactBell_heavy_000), `lair.ogg` (impactMining_000) from
  Impact Sounds; `down.ogg` (dropLeather), `step.ogg` (footstep00), `fight-start.ogg` (drawKnife1) from RPG Audio;
  `turn.ogg` (tick_002), `status.ogg` (glass_002) from Interface Sounds; `fight-won.ogg` (jingles_PIZZI10) from Music
  Jingles. Credited in the UI's `credits.json`, in About (Impact Sounds and Interface Sounds added) and in
  `THIRD_PARTY_NOTICES.md` (written by `./gradlew :reroll-tools:notices:notices`).
- **The seam** (`Cue`), every new field optional or defaulted:
  - `Hurt.critical` and `Hurt.health`, the share of its hit points the blow left, none where the system shows none.
  - New cues: `Healed` (how much, the line, the health left), `Down` (the line), `Began` (who is `Surprised`, the
    party or its foes, if anyone), `Ended` (its `Outcome`: Victory, Defeat or Over), `Cast`, `Turned`, `Moved` (the
    square stepped to), `Legendary` (the action, the line), `LegendaryResistance` (the uses left, the line), `Lair` (the
    action, the line) and `Resisted` (what was resisted, the line). The banner's words ("Roll for initiative!",
    "Surprised!", "You catch them by surprise!", "Victory!", "Defeat", "The fight is over", "Lair action: …") and the
    words over a token ("Down!", "Resists …", "Legendary Resistance (N left)") are the board's.
  - `SystemView.cue` reads an `Occurrence`, the system's own events and those every system shares alike, as `line`
    does, so `actorDowned` and `actorDefeated` reach the board through the view, which alone knows whether the party
    sees the fighter (`BoundTable.cues`; `SessionCuesTest` through the d6 showcase's foes driven off).
- **The board held before the answer**: the holder keeps the fight as it stood before an answer that brought cues
  (`PlayScreen.held`, the screen's alone), and its pieces; putting the cues away lets it go. While the cues wait for the
  player's dice and while they play, each fighter stands as it stood before (`ui.board.standing`): its health, square,
  turn and conditions, each changed only as a cue that changes it plays, to the health the cue tells or else the one
  after the answer, to the square stepped to, the turn passed, the conditions after; a fighter down has none left.
  The ring drains as the blow lands (U9d's 400ms). The squares that answer and what is aimed at each fighter are the
  answer's at once, since a press while the cues play still does its job.
- **The new moments on the board** (`ui.board.Cues`): a heal's `+N` rising in green; "Down!" rising in red; a
  condition's or a save resisted's word; a legendary action's name in gold with a gold glow round its token; Legendary
  Resistance with the uses left; a spell's violet glow; a banner across the board's middle for the start ("Roll for
  initiative!", then who is surprised), the end and a lair action, the lair's red shadow closing in round the board.
  The turn passing and a step show on the tokens themselves. Paces: start 1100ms (2200 with a
  surprise), end 1300, turn 250, heal 650, down 700, cast and step 450, legendary and Legendary Resistance 900, lair
  1100, a save resisted 550. Each is read out in the system's words where it gives them, a banner in its own.
- **An answer that ends the fight**: the page drawn is the next one, but the fight held stays in the book's place
  (the board with the page's words and choices beside it, or in the sheet below on a phone) until its cues have
  played or are put away. A press or key still skips them and
  does its own job.
- **Esc with the plate and the cues both showing** puts away the plate only; the cues play on (it already did: the
  plate's Esc is read first and taken; `FightEndingCuesTest` holds it).
- **Recordings** (seed **u8a**, normal difficulty, plugins root, goblin ambush, the same opening inputs as U8; then
  each turn the first attack offered, else pass: Decline, Throw Dagger, Reroll, pass, Shortbow, which ends the fight).
  The recorder of U9d maps the new cues too and keeps the U9d mapping of the old ones, with a blow's `critical` and
  `health` (its hit points after over its most before), a fighter down's line from the journal, and the end's outcome
  (every foe it showed down, or the whole party, or else neither). Five new states:
  `combat-begun` (the opening's last choice), `combat-first-round` (Decline; its fight is `combat-first-turn`'s,
  field for field), `combat-struck` (Reroll), `combat-round-two` (pass) and `combat-won` (Shortbow; no fight, the
  next page's choices and the cues). Every old fixture is unchanged. No heal, save resisted, defeat, surprise,
  legendary or lair moment comes in this fight; those are named fixtures in the tests.
- **On purpose**:
  - **One recording, not one of three**, for another fighter's dice, a blow and a step, as U9c's clatter; one step.
  - **The levels**: every cue's sound plays at the stings' level; and a critical's ring with its blow, not 30ms after.
  - **No sound for a heal, a spell cast or a miss** (above).
  - **A step jumps** to its square as it plays; the walk along its path is U9d-3 (built there).
  - **A fight begun** shows the board as the answer left it, since there was no fight before it to hold; the old
    board laid out every fighter as the fight began.
  - **The page and Victory sound as the answer is shown**, before the cues of a fight it ended have played.
  - **The fight's end's banner** is worded by its `Outcome`, which the system gives.
  - **The words under each fighter in the turn order** (its `details`, "Bloodied", "Down · dead") are the held fight's
    until a blow, heal, fall or condition of that fighter plays, then the answer's, so the chief reads Bloodied only
    as the battleaxe lands. A fighter down where the fight after does not show it down, as the chief felled by the
    shot that ended the fight, reads nothing under its name, since the UI words nothing itself (the validator's fix:
    it read Bloodied under Victory). Likewise a condition gained shows the conditions after the answer, so one gained
    and lost within it (prone, then standing up) shows no badge.
  - **A press skips the dice, the cues and the plate as it is let go**, not as it lands, so a press on Carry on beside
    the fight held still carries on when putting the cues away takes the fight off the page (the validator's fix: the
    page changed under the press and the release was lost). A key still skips as it goes down.
  - **The actions beside the held board are the new page's**, since a press while the cues play still does its job.
  - **The fight's end sounds `fight-won` however it ended**.
- **Typed findings: what `DndView` needs.** Held for the D&D track (the other Mac); no D&D code changed.
  - **`DndView.cue`** now reads an `Occurrence`: `actorDowned` and `actorDefeated` as `Down`, with the journal's line,
    nothing for a foe the party cannot see.
  - **`Hurt.critical`** from `damaged.critical`; **`Hurt.health`** and **`Healed.health`**, the fighter's hit points
    after the event over its maximum, clamped to 0..1.
  - **`Healed`** from `healed`; **`Began`** from `combatStarted`, with its `surprised`; **`Ended`** from
    `combatEnded`, with the outcome (every foe down, the party down, or neither); **`Cast`** from a spell slot spent;
    **`Turned`** from `turnAdvanced`; **`Moved`** from `moved`; **`Legendary`**, **`LegendaryResistance`** (with the
    uses left) and **`Lair`** from their events; **`Resisted`** from a save succeeded, its label.
  - **`Moved`'s route**: the old `moved` event carries only the square stepped to; a walk played along its path needs
    the route walked as an outcome (a new optional field).
- **Pictures** (`HeldFightPicturesTest`, desktop and phone, through the game from the shelf): `cue-held`, the second
  round over the board held, Tobin's battleaxe landing on the chief, whose ring drains from what the dagger left only
  now, Tobin's turn ringed; `cue-victory`, the fight the shortbow ended held on the page, the chief down and Victory
  across the board, the next page's words and Carry on beside it. `BoardMomentsPicturesTest` draws the moments no
  shipped fight brings about over the second round: `cue-surprised` (desktop and phone), `cue-defeat`, `cue-healed`,
  `cue-cast`, `cue-legendary` and `cue-lair` (desktop and phone). `drawer-desktop`, the Menu's About, changes with the
  two new credits.
- **U9d-3, the rest of U9d**, not built here:
  - a walk played along its path (the mocks' token move, a square each 60ms, at most 600ms; jump with the path drawn
    for 400ms under less motion), once `Moved` carries the route;
  - a lunge toward the target and a caption of who does what;
  - lasting areas (clouds, auras, wall spells, a dim light's glow) and the light everywhere else (a dim or dark map),
    which no shipped fight has and the recorder refuses;
  - the fog over what the party has not seen;
  - damage dice thrown where a blow lands, and the dying ring (dashed, with the Dying badge);
  - sounds made in code for a heal, a spell and a miss, if the owner wants them made.

### U9d-3 in detail

Built on `claude/kotlin-board-cues-3`, from main at e77316c.

- **The screen reader's gaps.** A spell cast, the turn passing and a step are read out as a polite live region as they
  play: a cast in the system's words (`Cue.Cast.said`, new and optional), else "<name> casts a spell"; the turn as
  "<name>'s turn"; a step as "<name> moves". Where the system asks for less motion the start with a side surprised draws
  "Roll for initiative!" and who is surprised together, one under the other, as it reads them; before, it drew only the
  surprise.
- **The cues across a change of layout.** Narrowing or widening the window between a phone's layout and a desktop's
  draws the board again. The place of the cue playing is the screen's (`PlayScreen.playing`, none before the first
  begins, reset with each page), and the board tells it each cue's place as it begins (`PlayIntents.beginCue`, which
  takes the place of `hear`): the holder hears a cue only when its place is past the one playing, so a board drawn again
  goes on from the cue that was playing and nothing is heard twice (`CuesAcrossLayoutsTest`, `HeldFightHolderTest`).
- **The turn's head held with the board.** While the cues play, the head of the actions names the fighter acting on the
  board as it stands (`PlayScreen.acting`), and tells the turn of the fight before the answer until a cue passes the
  turn, then the answer's turn where it passed to the fighter acting after the answer, and no marks or movement while it
  is another's (`PlayScreen.turnLeft`, `ui.board.turnStanding`). The actions stay the answer's, as U9d-2 recorded.
- **The lunge and its caption.** A roll for an attack carries the attack (`Cue.Rolled.attack`, new and optional: what it
  is made with and its `Style`, melee, ranged or spell). While it plays, "<attacker> attacks <target> with <name>" shows
  across the top of the board on a dark pill, or across its foot where a touch board's zoom row takes a top corner (the
  validator's fix: the row covered it on a phone), and a melee attacker's token lunges 45% of the way to its target once its
  die has landed, and back (`CuesPlaying.shiftOf`); less motion leaves the lunge out.
- **The caption wraps: decided by the owner, 2026-12-18.** On a phone the caption was cut off ("Tobin attacks Goblin
  Chief with Batt…"). It now wraps to at most two lines (`Battle.CAPTION_LINES`) and is cut short only past them, in the
  same place, top or foot. At the foot it may cover a token for the moment it shows; the owner accepted that. A desktop
  board, where one line fits, is unchanged (`AttackCuesTest`; `cue-lunge-phone` drawn again).
- **A blow's dice.** A blow carries the dice its attack rolled (`Cue.Hurt.dice`, new and optional, such as "1d8+3"),
  shown under the token it lands on with what they came to ("1d8+3 = 9") while the blow plays.
- **The walk.** A step carries its route (`Cue.Moved.route`, new and optional: every square from the one it stood on to
  the one it stops on). A walk plays a square each 60ms, at most 600ms, the token moving along it; with less motion the
  token stands on its last square at once and the way it walked is drawn dashed for 400ms. A step with no route jumps,
  as in U9d-2.
- **The dying ring.** A fighter down and dying (`Combat.Fighter.dying`, new and defaulted; a fighter dying has none of its
  hit points left) is drawn faint with a dashed ring in `hp` and the Dying badge (`Glyph.Dying`, the mocks' heart cracked
  through) over its head, and read out "<name>, down, dying". While the cues play it is dying as the fight after the
  answer has it from the blow or fall that downs it.
- **Recordings** (the U9d-2 recorder, merged with U9b-4's turn and armour, extended; plugins root, goblin ambush,
  normal): the five states of seed **u8a** recorded again gain `attack` on each roll, `dice` on each blow of an attack
  that hit, `said` on each cast (the journal's line for the spell slot spent), `route` on each step (the walk the rules
  planned from where the walker stood just before the event; none for a step no walk reaches, as the chief's in the
  second round) and `dying` on each fighter; every earlier line of those files is unchanged, the new keys only added. One
  new state, `combat-dying`, from **seed bot-6** with the same inputs: fought to the first time the player is asked while
  a fighter of the party is dying (Lys). The older fixtures, recorded before, have none of the new fields, which the
  test reader takes as none.
- **On purpose**:
  - **The cue cut off by a change of layout plays again from its start**, though it is not heard again.
  - **A blow's dice are told, not thrown**: "1d8+3 = 9" on a slip. Faces made up to fit the total would be reckoning the UI may not do, and no event carries the faces.
  - **Only a melee attack moves the token** (the lunge); an arrow and spell bolt flying to the target are
    U9d-4.
  - **The dying ring is the mocks'**.
  - **A fighter downed and then healed within one answer**, as the wizard from bot-6, shows no dying ring between the two,
    since the fight after the answer has it dying no more.
- **Typed findings: what `DndView` needs.** Held for the D&D track (the other Mac); no D&D code changed.
  - **`Cue.Rolled.attack`** from an attack roll: the action's name and its style, a spell's if it has a spell level, else
    melee within 10 feet (touch or self too), else ranged.
  - **`Cue.Hurt.dice`**: the damage dice of the attack that hit the same fighter just before, as the action words them
    ("2d6+1d4+3", the bonus folded in), none for damage of no attack.
  - **`Cue.Cast.said`**: the journal's line of the spell slot spent.
  - **`Cue.Moved.route`**: the walk's path as an outcome; the `moved` event carries only the square stepped to, so the
    rules must record the path walked (a new optional field on the event) rather than the view planning it again.
  - **`Combat.Fighter.dying`**: down, not dead and not stable.
- **Pictures** (`BoardMotionPicturesTest`): `cue-lunge-desktop` and `cue-lunge-phone`, Tobin lunging at the chief with
  the caption; `cue-dice-desktop`, the battleaxe's dice under the chief; `cue-walk-still-desktop`, Tobin's walk drawn
  under less motion; `cue-surprised-still-desktop`, both lines of the surprise; `fight-dying-desktop` and
  `fight-dying-phone`, Lys dying.
- **U9d-4, the rest of U9d**, not built here:
  - **the fog over what the party has not seen**: the goblin ambush has it (`fog`, the squares revealed
    and those seen now), so it is recorded, not deferred for want of data; left out of this slice for its size: a new
    board field, every fight fixture recorded again by one recorder (the U9b-4 states as well as U9d-2's), the squares
    in the fog left unwashed, and every fight picture changed;
  - lasting areas (clouds, auras, wall spells, a dim light's glow) and the light everywhere else (a dim or dark map):
    neither shipped adventure's battle maps set a light, and no recorded input brings a lasting area about (the light
    the wizard casts is recorded as lit ground, U9b); the recorder still refuses both;
  - an arrow and spell bolt flying from attacker to target;
  - sounds made in code for a heal, a spell and a miss, if the owner wants them made.

### U9d-4 in detail

Built on `claude/kotlin-board-fog`, from main at 4149c7c. The first item of U9d-3's "the rest of U9d": the fog.

- **The fog** (`Combat.Board.fog`, new and defaulted: a `Fog` of the squares the party has ever seen, `revealed`, and
  those it sees now, `seen`; none where the whole board shows, as on a bare grid or in a recording made before). Every
  square it names is on the board. Each square of a board shows one of three ways (`ui.board.Sight`): as it is where the
  party sees it now or the board has no fog, as it was where it saw it once and does not see it now, and not at all
  where it has never seen it. A square seen now but never revealed shows as it is.
- **How it is drawn**: one pixel a square, stretched over the board with smoothing, so its edge
  fades across a square (`ui.board.fogPicture`, made once for each board). A square never seen is under old parchment,
  mottled a little square by square, the same every time (`Battle.unseen`); one
  remembered under a sepia shade (`Battle.remembered`). The fog lies over the map, the walls, the ground
  (cover, difficult, water and light alike) and the grid, so a square never seen shows no grid line; the risky hatching, the squares that answer, the route, a reach, an area aimed, the cursor and
  the tokens lie over it.
- **What the fog leaves out of the board** (`ui.board.everSeen`: not among the squares revealed, even where the party sees it now): a square never seen that answers what is asked is neither washed nor taken by
  a click, a tap, a drag dropped on it or Enter; the list of choices still
  offers it. As recorded this is Sleep aimed: the six corners among the trees answer, and the board leaves them out. A
  square never seen is not hatched as risky. A remembered square is still washed and taken. A reach or an area aimed is
  drawn over the fog as it falls. The legend is as before: it lists the ground
  however much of it lies in the fog. Tokens are not hidden by the board: the view leaves out a foe the party does not
  see (`unseenFoe`), so every fighter given stands where the party can see it.
- **Recordings** (a new recorder in the slice's scratchpad, plugins root, goblin ambush, normal): every fight
  state is played to again, seed **u8a** (the opening, then each state's own inputs, or U8a's answers
  until the state's decision, its options and every fighter's square and details match), **u8d** for `combat-gained`
  and **bot-6** for `combat-dying`, and gains a `fog` as the board's first key, `board.fog`, its squares
  in rows. Every earlier line is unchanged: `git diff --numstat` shows 0 lines deleted in each of the 13 files (`combat-won`
  has no board). In each, the party sees all but the six corners among the trees, or seven in the three states before
  the wizard's first turn (the top row's tenth square besides), and sees now all it has seen: no state of u8a, u8d or
  bot-6 has a remembered square. So the remembered shade and a fog that hides a part of the road are drawn from a
  test-made fog (`theRoadInAFog`): Move asking where to, the party having seen the road up to ten squares across and
  seeing now only within three of the wizard, the goblins, in the part never seen, left out as the view would.
- **On purpose**: while the cues of an answer play the fog
  already shows what the party sees once they end, rather than clearing in step with each walk, and the risky hatching
  lies over the fog.
- **Typed findings: what `DndView.combat` needs to supply the fog.** Held for the D&D track (the other Mac); no D&D code
  changed.
  - **The squares revealed, on the fight's grid**: `DndState.revealed[combat.picture.id]` holds them in the picture's
    cells; each less `combat.picture.corner`, and only those on the board. None where
    `combat.picture` is none (`fogged`).
  - **The squares seen now**: `partySight(senses).squares`, which, with `PartySight` and `fogged`, is `internal` to
    `reroll-plugins/dnd`, so `dnd-view` cannot read it; the rules must offer it (or the fog whole) to the view.
  - **What the fog keeps from the view's other fields**: a foe the party does not see left out of
    the fighters and the turn order (`unseenFoe`, public already), and from the squares the player may walk to, from
    the risky squares, and from the foes counted as giving an Opportunity Attack; and no square walked to that the party
    has not seen. The board leaves out only what answers a decision in the fog.
- **Pictures** (`FightPicturesTest`): `fight-fog-desktop`, and `fight-fog-phone` fitted whole, Move asking where to in
  the test-made fog; every fight picture on the road map gains its fogged corners, `fight-aiming-desktop` and
  `fight-aiming-phone` without the corners' wash.
- **Still to come, the rest of U9d**, as U9d-3 left them: lasting areas (clouds, auras, wall spells, a dim light's glow)
  and the light everywhere else (a dim or dark map), which neither shipped adventure's recordings bring about; an
  arrow and spell bolt flying from attacker to target (lasting areas lie under the fog, over the ground); and sounds
  made in code for a heal, a spell and a miss, if the owner wants them made.

- **Validation** (an independent oracle playing to each fight state and working out the squares
  revealed from its state): every fixture's fog matched, its earlier lines byte for byte. Fixed: an answer square or a risky
  square seen now but never revealed was taken and hatched; it is left out now (`everSeen`); the colours'
  KDoc reworded. Tests added for the fog's colours, Enter, hover and the drag on a square never seen, no risky hatching
  in the fog, and the fog laid over the map and the grid.

### U9d-5 in detail

Built on `claude/ui-u9d-rest`, from main at 3c37367. The rest of U9d but what waits on the rules.

- **A missile in flight** (`CuesPlaying.flightOf`, drawn by `ui.board.Cues`): a roll for a shot or a throw
  (`Cue.Rolled.attack`'s `Style.Ranged`) flies an arrow, and one for a spell attack (`Style.Spell`) a spell's bolt, from
  the attacker's middle to its target's once the die has landed (55% into the roll), speeding up as it goes (ease-in):
  the arrow in 300ms, the bolt to the roll's end, 405ms. They are drawn so: the arrow a wooden shaft with a steel head, pointing along its way, 34dp long; the bolt a white heart
  in a violet rim with a violet glow, 22dp across. The bolt's gradient's stops (white to 25%,
  violet at 45%, clear at 70%) were measured against the corner of its 22px box, 15.6px out, so the heart reaches 3.9px
  and the rim 7px of its 11px radius (0.35 and 0.64 here), fading to clear violet at its edge; its glow, a box-shadow of
  18px blur and 8px spread at 0.6, stays near 0.6 out to about 10px, is half that at the spread's edge (19px) and gone by
  about 37px, drawn as a radial glow reaching 26dp beyond the bolt with alphas 0.6, 0.6, 0.3 and 0 at 0, 0.27, 0.51 and 1
  of the way out (the validator's fix: it was smaller and fainter). A melee blow lunges as in U9d-3 and flies nothing; a roll at no one on
  the board, or with no attack, flies nothing. With less motion nothing flies. The missile is read out as nothing: the
  roll's words stay the only ones.
- **The seam: no new field.** `Cue.Rolled.attack` (U9d-3) already says how each attack is made, from `dnd-view`'s
  `cue/Cues.kt` (a spell's action a spell, a throw or a reach beyond melee ranged, else melee); `CuesTest` holds the
  shortbow, scimitar, thrown dagger and Fire Bolt, and the headless `RecordedCuesTest` the live goblin ambush (u8a), the
  wizard's dagger thrown ranged, Bram's Guiding Bolt a spell and Tobin's battleaxe melee.
- **The made sounds** (`audio`'s `Made`): sounds made in code for a heal, a spell cast and a miss,
  on the Effects bus, so the Effects switch and the volume rule them, and nothing plays once the run
  is left. A heal: three sine notes, 1047, 1319 and 1568 Hz, 80ms apart, 400ms each, at 0.35. A spell: four, 1319, 1760,
  2093 and 2637 Hz sliding up 1%, 50ms apart, 300ms each, at 0.2, over 450ms of white noise through a high-pass filter
  sweeping from 3 to 7 kHz, at 0.15. A miss: 220ms of noise through a band-pass sweeping from 500 Hz to 3.5 kHz, at 0.5,
  380ms into the roll. Each note rises over 10ms and each burst over 5ms from a whisper and falls back by its end, on
  exponential ramps; the filters' Q is 1.5. They play at a third of the stings' level. Each plays once as its cue begins (`Accompanist.cue`),
  so a cue skipped or played again after a change of layout is not heard twice. A miss sounds only for another fighter's
  attack, never for the player's own roll.
- **On purpose**:
  - **The roll's word shows as the die lands**, while the missile flies, as U9d had it.
  - **The bolt flies 405ms**, to land within the roll.
  - **A miss's whoosh comes 380ms in**; this board's die lands at 495ms.
- **Pictures** (`BoardMotionPicturesTest`, recorded by CI): `cue-missile-desktop` and `cue-missile-phone`, the wizard's
  dagger halfway to the chief; `cue-bolt-desktop`, Bram's Guiding Bolt halfway, 700ms into the roll, clear of Bram and the
  die (the validator's fix: at 800ms it sat on the die).
- **Still to come, waiting on the rules** (R1/R2 and #363): lasting areas (clouds, auras, wall spells, a dim light's glow)
  and the light everywhere else (a dim or dark map), which neither shipped adventure's recordings bring about.

### #391 cues

Built on `claude/ui-cues-391`, from main at 242d31ca: the two cue items of #391 the owner approved (2026-12-24), L-b
and R-c.

- **The seam: two new `Cue` cases.** `Cue.Lost(fighter, said)`, an attack lost before it was made, and
  `Cue.Rose(fighter, said, health)`, a fighter brought back from none of its hit points. In `dnd-view`'s `cue/Cues.kt`,
  `DndEvent.AttackLost` (off the no-cue list) gives `Lost` on the attacker in the line the journal tells, and
  `DndEvent.Revived` gives `Rose` in place of the heal it played as, with the share of hit points it revives to. A lost
  attack of a foe the party sees neither before nor after plays nothing, as with every other cue of an unseen fighter.
- **L-b, the lost attack's caption** (`ui.board.Cues`): "<Name>'s attack is lost" across the board on the dark slip
  the attack's caption uses, where that caption stands (`captionAt`), for a roll's time (900ms). The screen reader reads
  the journal's line, which says why. No sound.
- **R-c, the rising**: a glow in the heal's green swelling and fading round the one risen, the cast glow's size, with
  "<Name> rises" across the board as the caption, for a heal's time (650ms); no "+N", so it reads apart from a heal. Its
  token takes the health the cue tells as it plays (`standing`). With less motion (`LocalStill`) there is no glow, only
  the caption. The screen reader reads the system's line once. It sounds as the heal it is (`Made.Heal`), with no sting.
- **Tests**: `dnd-view` `CuesTest` (a goblin's attack lost is `Lost`; Hollis revived, from 0 and from dead, is `Rose`, not
  `Healed`); `ui-compose` `RoseAndLostCuesTest` (the caption, the glow and the caption, one read-out each, and no glow
  with less motion), `StandingTest`, `CueStingTest`, `MadeSoundsTest`.
- **Live check: none.** No recorded run (the u8 recordings in `testing/dnd-views`) has a lost attack or a Revivify, so the
  headless recorder only learned to write the two kinds (`RecordedFight`) and `RecordedView` to read them.
- **Pictures** (`BoardMomentsPicturesTest`, recorded by CI): `cue-attack-lost-desktop` and `-phone`, the chief's attack
  lost halfway; `cue-rises-desktop`, Tobin rising, and `cue-rises-phone`, Oren rising (Tobin stands at the phone board's lower edge, under the caption), each 200ms in, the glow still bright.

### U10. D&D in the window

- **Scope**: the D&D composition root line (`DndFiles`, `JsonSaveFormat(DndRecords)`, `DndView`), the shipped
  `plugins/` as content, `goblin-ambush` and `haunted-house` played end to end in the window; every recorded fixture
  of U8 and U9 checked against the live view data; the `dnd` black-box cases' `shown` compared. The ending's tally
  owed by U2b (foes defeated, levels gained, counted by the rule system's view).
- **Owner gets**: **a build at parity with the reference set** for the shipped adventures. The window reads the
  plugins it bundles (`shippedAdventures`, the `plugins` folder of its resources) and, since the content roots, a
  `books` folder beside them; `./gradlew :reroll-app:desktop:run` reads the checkout in place, so its `books/` is
  listed there. The owner's book adventures are listed but do not play yet: every one is refused as it opens, since
  the rules books it needs require `world` plugins the scan does not read (the `worlds` kind is not ported), and the
  D&D effects and folders not ported yet are behind that. An installed game's `books` is the player's content folder
  since U11a ("U11a in detail").

### U10a in detail

U10 is split: U10a fills `DndView`'s live members from D&D's state and proves them against U8's recordings; U10b
(`claude/kotlin-u10-window`) puts D&D in the window. U10a's rules side is recorded in `dnd-slices.md` (D29e), which
owns `dnd-view`'s history.

- **Built**: `card` (the treasure found, coins and items in the order found, and the purse), `shop` (every ware
  stocked with its price and why it cannot be bought, Sold out, Not enough gold or N left; each thing to sell with
  You have N; leaving), `roll` (checks, saves, attacks with a natural 1 or 20 told, Death Saving Throws, damage taken),
  `creation` for the ways in (the pregens, a ready hero of each class, the question of how the player likes to play,
  building one), for each part of the hero sheet and for a level's pick, and each sheet's sections (Combat, Equipment with each row's Equip, Stow or
  Drink answer and its hint, Abilities, Saving throws, Skills, Senses, Attacks and actions, Spellcasting, Cantrips,
  Spells, Features). `ui-compose` is untouched: it already draws these from the `shown` types.
- **Compared** from live sessions in `reroll-app/headless` (`RecordedMomentsTest`), field by field: the ways in (whole
  since S8), the treasure and spoils cards, the party's sheets on the hero's first turn and the hero's
  sheet at camp (but the rows not played here, named), the level's skill and spell picks (story-only marks aside, and
  every old story spell marked), the camp's choices, Tam's stall before and after buying, and the first 13 lists of
  `rolls.json`.
- **Waiting, as ignored tests naming the cause** (`RecordedMomentsAwaitedTest`, `RecordedHeroBuiltTest`): the
  companions' camp sheets (the Fighting Style feat draw), `short-rest`, `sheet-changing-gear`, `camp-after-the-rest`
  and the camp rest's rolls (turned on with S10), and the companions' names (turned on with S8, in the every-roll
  comparison).
- **The hero sheet** as a step of making a hero is `creation` for `MakeHero`: compared with the seven u8b files
  (`RecordedHeroBuiltTest`), with what it shows otherwise set aside by name (D29e): the part's own way back, a pick's
  answer, the story fold, a tool's apostrophe and the review's spell ability.

### U10b in detail

Built on `claude/kotlin-u10-window`: the shipped D&D adventures in the window, beside U10a, which fills `DndView`'s
card, shop, creation, rolls and sheet sections on `claude/kotlin-u10-view`. U10b left `dnd-view` and `ui-compose` alone.

- **The D&D root line moved out of the harness.** `installed`, `Bound`, `dndAdventures` (with `DND_PLUGINS`) and
  `LibraryWords` moved from `reroll-app/headless` into a new module, `reroll-app/installed`, which both composition roots
  read. The desktop needed D&D's line, and the line lived beside `d6Adventures` in the harness, so reading it meant
  depending on `reroll-fixtures/` through the harness. That was U2's shortcut, and it would have shipped a test rule
  system in the installers. `reroll-app/installed` names no test rule system, so the desktop depends on it and on no
  fixture. The harness keeps `d6Adventures`, the bots and the black box, and reads the line from there. A module of its
  own, not a source set shared between the two roots, so the architecture check sees one owner and the compiler keeps
  the fixtures out of the shipped game.
- **The desktop plays the shipped adventures.** `Desktop` opens `shippedAdventures(storage)`, which is
  `dndAdventures(storage, listOf(DND_PLUGINS))` over the content folder the installer bundles (since the content
  roots, `CONTENT_ROOTS`: the plugins, then `books`). Saves go through
  `DndRecords` inside `JsonSaveFormat`, the view is `DndView`. Its tests play through the use cases over the bundled
  folder (`ShippedAdventuresTest`): the shelf lists both adventures, a goblin ambush from `bot-0` gives the recorded
  case's lines and pending decisions up to the first turn of the fight, a haunted house reaches its ending with the
  recorded lines, and a run saved mid-fight through `FileSaveStore` loads back at the same decision. The expected values
  are the recorded black-box cases'. `PlayedOnTheDesktopTest` opens the goblin ambush from the shelf in a Compose window
  and begins it, and plays the haunted house from `bot-0` to its ending there (the wizard, the cellar door, past the
  footsteps, the lock forced), by pressing what the page shows.
- **Nothing that ships names the harness or a test rule system.** The architecture check refuses a composition root but
  `reroll-app/headless` that refers to a package of the harness or of `reroll-fixtures/` (`PackageGraph`, with
  `PackageGraphEdgesTest`), and `ShipsNoTestsTest` refuses d6's system or the harness on the desktop's classpath, which
  a line in its build file alone would bring in (the validator planted that line and nothing failed before).
- **Bundling.** The installers bundle `plugins/adventures` and `plugins/rules/srd52`, each under its own path, and
  `THIRD_PARTY_NOTICES.md`; no d6 pack. `BundledContentTest` checks
  the bundle holds exactly those, its manifests are the two adventures and the rules, and every file is byte-identical
  to the repository's. Checked once in a real build (then a DMG, now `createDistributable` makes the same `.app`): the app holds 119 files
  (4.5 MB) under `Contents/app/resources`, identical to the repository's, no `systems`, no d6.
- **Licences of what ships.** The SRD 5.2 (CC BY 4.0) is named in `THIRD_PARTY_NOTICES.md` and attributed in
  `srd52/plugin.yaml`. Every painting and icon in both adventures' `assets/` is listed file by file. Two gaps, left
  for the owner: the adventures' manifests carry no licence field, and the recorded readings in each adventure's
  `narration/af_heart/` (made with Kokoro-82M, whose model the notices name as downloaded on first use) are bundled but
  not listed as bundled files.
- **The ending's tally** (owed by U2b). `SystemView.tally(said)` takes everything the system said since the run began,
  each with the state before it, and answers none unless the system counts; `Session.tally` (also none by default, so no
  fake changes) and `BoundSession` hand it the whole log's tellings, so a loaded run counts from its start again. d6
  answers nothing, though its foes fall. D&D's count: each foe of the party defeated (a creature not
  on the party's side, or one the run no longer holds) and each level the hero gained, "N foe(s) defeated" and "N
  level(s) gained", foes first, a count of none left out. **Where it lives**: `DndView` (`ending/Tally` in
  `dnd-view`), moved there by U10a from `CompletedDndView` in `reroll-app/installed`, which wrapped `DndView` while
  `dnd-view` was U10a's; the wrapper is gone. The goblin ambushes the smart bot plays from `bot-0` at story and hard end with "4
  foes defeated", "1 level gained"; `DndTallyTest` expects the same for smart-normal-bot-0's ending and "3 foes defeated", "1 level gained" for
  random-normal-bot-2's, none for random-normal-bot-21's defeat. D&D tells the party by its side, not by the party's
  ids: the two agree while the party's side holds the hero and the companions alone and no
  creature changes sides, and a comment in `Tally` says when they would stop agreeing. **Drawing it** was owed to the restyle of
  `ui-compose`, and R1 draws it ("R1 in detail").
- **Clues found are told** (found by the fix round's per-part comparison). The recorded D&D log tells a clue the party
  finds as a line of its own ("Fresh mortar dust on the caretaker's sleeves."), where the Kotlin session handed the
  view only the system's events. The seam is generic: `run`'s `told` now gives a `Telling.Clue` for each clue found, in
  the order it happened, and `SystemView.clue(text)` words it, none by default, so d6 tells none and its cases stay as
  recorded. D&D tells it as it reads, in `DndView` since U10a (in `CompletedDndView` beside the tally before). Tests: `ToldTest` (a clue told, and the caretaker's before the door), `SessionCluesTest`
  (in the system's words before the scene it leads to, none from a system without words, kept in the story),
  `EndingTest` in `dnd-view` (`CompletedDndViewTest` before).
- **The `dnd` black-box cases.** All seventeen play to their last command. Each step's choice labels differ from the
  first screen, since the black box reads the raw options and the recorded game showed them in words (the engine
  proposal on #237, `session.choices`), so labels are not compared. `DndBlackBoxPartsTest` compares the log, the small
  print, the party and the hero's death each on its own, step by step (`Compared`), and pins the first step each
  differs at, the log's with its first differing line. Two readings make the comparison reach past the first screens,
  each on what is owed elsewhere:
  - The party is titled here by its ids (`player`, `companion-1`), where the recorded sheets name the hero and the
    companions. Each step's titles are read as the recorded ones of the same actors there, in the log and on the
    sheets, and a test locks that the titles so read are those ids alone. The companions' names are the owed item
    "companions by name" in the D&D plan (the run's party draws them and D&D does not keep them, and `ContentWords`
    sees only the library, so `LibraryWords` cannot fill them); a ready hero's name is S8's, and its greeting is read
    without the name. S8 since: the hero and the companions carry their names, so `Compared` reads every part as
    recorded and the titles test is gone; no pin moved.
  - The recorded scenes' rests were left out of the recorded small print until S10, which compares them.

  | Case | Log (step, line) | Small print | Party | Death |
  |---|---|---|---|---|
  | goblin smart-story-bot-0 | 6, 10: Favored Enemy | 3: Light and Ready | 16: after the log | agrees |
  | goblin smart-normal-bot-0 | 6, 10: Favored Enemy | 3: Light and Ready | 12: after the log | agrees |
  | goblin smart-hard-bot-0 | 6, 10: Favored Enemy | 3: Light and Ready | 17: after the log | agrees |
  | goblin smart-normal-bot-1 | 6, 0: Favored Enemy | 4: Light and Ready | 6: Favored Enemy | agrees |
  | goblin random-story-bot-1 | agrees | agrees | agrees | agrees |
  | goblin random-normal-bot-2 | 8, 8: companion tactics | 5: Ready, a feature's text, Cloud's Jaunt | 2: Unarmored Defense | agrees |
  | goblin random-hard-bot-45 | 4, 0: companion tactics | 4: after the log | 5: after the log | agrees |
  | goblin random-normal-bot-21 | 3, 2: Favored Enemy | 3: Ready, a healing spell's higher slot, Bardic Inspiration | agrees | agrees |
  | goblin answer-forms | agrees | agrees | 1: Unarmored Defense | agrees |
  | goblin not-a-choice | agrees | agrees | 4: Unarmored Defense | agrees |
  | goblin map-move | 5, 14: companion tactics | 5: Ready and Shove, a feature's text | 1: Unarmored Defense | agrees |
  | goblin save-load-in-combat | 5, 14: companion tactics | 5: Ready and Shove, a feature's text | 1: Unarmored Defense | agrees |
  | goblin rest-and-sheet | agrees (since S10) | agrees | 1: Unarmored Defense | agrees |
  | haunted smart-normal-bot-0 | agrees, to the ending | agrees | agrees | agrees |
  | haunted random-story-bot-1 | agrees | agrees | agrees | agrees |
  | haunted random-hard-bot-2 | agrees | agrees | 2: Unarmored Defense | agrees |
  | haunted restart | agrees | agrees | 1: Unarmored Defense | agrees |

  After a part's first difference a run plays on dice and choices of its own, so what differs later ("after the log":
  Hit Points, a companion stable or dying, the bard's death, a level 2 wizard's Armor Class of 12 against 13, the
  recorded death saves and ending of smart-normal-bot-0, the `b0` and `ab0` turns of random-normal-bot-2 and -21)
  follows from it until shown otherwise. What each waits on:
  - **Favored Enemy** (the D&D track's): the recorded ranger companion casts Hunter's Mark with Favored Enemy's free
    use ("Sera uses favored enemy."), where here it spends a level 1 slot (bot-0) or attacks (smart-normal-bot-1). The
    free cast is D30j's part 3b.
  - **The ready hero's species**, settled by U10a (D29e): a ready barbarian or bard was recommended a Dragonborn here
    where the recorded one is a Goliath or a Tiefling, and the bard's spells differed with it. With every class's
    species suggested, the table above is as measured after U10a: random-normal-bot-2 and -21 and the haunted
    random-hard-bot-2 now differ first where the rows say, and -21's bard dies as recorded.
  - **Companion tactics** (the D&D track's tactics): the recorded bard companion spends a level 1 slot where here it
    shoots its Light Crossbow (random-hard-bot-45, step 4); the recorded barbarian companion shoots its Heavy Crossbow
    at the chief in half cover (AC 17), where here it swings its Battleaxe at AC 15 (map-move and save-load-in-combat,
    step 5). Their cause in the tactics is not found yet.
  - **Light and Ready, and Shove** (D32 and D31, the D&D track's): the recorded first turn offers Light and holding an
    attack, and a fighter's turn a shove, which are not offered here.
  - **A feature's text** (D29d's deliberate difference, a fixed bug, kept by U10a): the recorded small print of a
    feature such as Rage or Second Wind is "No roll needed."; here its rules text follows.
  - **A healing spell's higher slot** (D29d's deliberate difference, a fixed bug, kept by U10a): "adds 2d8 damage"
    recorded, "adds 2d8 healing" here.
  - **Bardic Inspiration** (the D&D track's): not played here, so not offered; its recorded "No roll needed." goes
    with the option, not with dnd-view's words.
  - **A Goliath's Cloud's Jaunt** (the D&D track's, a species trait, D44): offered on the recorded first turn, not played here.
  - **Unarmored Defense** (the D&D track's, owed since D9a): a monk companion's Armor Class is 13 here, 15 recorded.
  - ~~**S10**: the short rest's lines, and the rests' small print left out above~~: both agree since S10.
  - The haunted house's clues are told now, so its cases' logs agree to their last step; the smart bot's agrees to its
    ending, which a test locks.
  - The D&D track's items above (Favored Enemy, the species, the companions' tactics and names, Unarmored Defense, Light,
    Ready and Shove) are listed for #237 with each case and step in the report to the coordinator, which posts them.
- **The bot, played for real** (`dndBot`, 20 runs, `--smart --difficulty=normal`): the goblin ambush ended 8 times on
  the safe road and 12 in the village, no party defeat, no failure, every scene
  visited; the haunted house ended 14 times in the escape and 6 with the doors sealed, no defeat, no failure, every
  scene visited. No defeat in the 8 fights is under Normal's 15 to 45% band: a finding for the engine and the
  difficulty settings (the fights are U9's), never for the content.
- **Mutation pass** (each planted defect, then the tests): the tally counting a party member as a foe, counting a
  companion's level, keeping a count of none, losing the singular, putting levels first, counting the system's own
  events, the session counting only the last answer's events, and D&D's line without the wrapper: each
  killed. Bundling all of `plugins` (with `systems`) or leaving out `srd52`: killed. Bundling `plugins/rules` whole
  survived, since `srd52` is its only folder today (an equivalent mutant).

### U10c S5 in detail: token pictures (#284)

S5 of the #284 design: the pictures the board draws each monster's token with, read from the art index the content
already ships. No rules, no seam and no `shown` change.

- **Read**: content-yaml's `tokens()` reads each art index entry's `monster` (an existing field the index check
  already allows) and gives the monster its `file` under the plugin's `assets`. Only the run's plugins count, and the
  first entry to name a monster keeps it. An index damaged anywhere gives no token, as it gives no cover.
  `Content.Read.tokens` holds them.
- **Words**: `ContentWords.token(monster)`, which `LibraryWords` fills from `Content.Read.tokens`.
  The test words (`WordsOf`, `ShippedWords`) carry the goblin ambush's two tokens.
- **For the board**: `board/Tokens.kt` gives `tokenOf(actor)` (`Fighter.picture`) and `kindOf(actor)` (`Fighter.kind`:
  the monster's name and picture). A character has neither.
- **Wired**: `board/Fights.kt` fills `Fighter.picture` and `Fighter.kind` with them, and the live `picture`/`kind`
  comparison of the recorded fights is on (`TOKENS` is no longer set aside).
- **Tests**: the index read (`TokensTest` in content-yaml), the helpers over the roadside goblins, and the shipped
  goblin ambush's goblin warrior and chief through `LibraryWords`.

### U10c in detail (#284)

#284 feeds the board, the cues and the dice from the live game, in the slices of its design (S0 to S7, with the rules
track's R1 to R4). Built so far: S1, S2 and S5, on `claude/ui-284t`, S4, on `claude/ui-284c`, S0 and S3, on
`claude/ui-284s`, S6a (R1 and R2 folded in), on `claude/ui-284-s6a`, S6b (R3 at 7074f03a and R4 at a7beb595, in
the rules PRs #406 and #409), and S7, the parity sign-off, on `claude/ui-284-s7`. Only S0 changes a member, `SystemView.combat`, now `combat(pending, state)`; none adds or changes a `shown` type or
`Session` member, and `ui-compose` is untouched: it already draws every field from the `shown` types.

- **S1, the hero's own roll** (`dnd-view` `roll/Thrown.kt`): `DndView.roll` marks a roll `mine` when the hero rolled
  its d20, a check, an attack, a saving throw or a Death Saving Throw; anyone else's, and the damage the hero takes, are
  not. So the window throws the die for the hero's rolls. `Rolls.kt` is not touched: `Thrown` reads what `Rolls`
  made. `setAside` came with R3, below.
- **S2, the board from the run alone** (`board/Fights.kt`, `board/Grounds.kt`): `DndView.combat` gives the round as its
  title, everyone in the Initiative order but a foe the party does not see now, the one acting, each one's square
  and side, how each stands (a party member by "HP 7 of 12", a foe by how hurt it looks, then what its sheet says of
  how it stands: dying, stable or dead, its marks, Exhaustion and Concentration, but not the effects the sheet tells
  by where they came from), its share of hit points left, its conditions (two letters each, Invisible "Iv" apart from
  Incapacitated "In"), a foe's Armor Class, and whether it is dying; the board's size, walls and ground (difficult,
  half and three-quarters cover, Dim Light, Darkness, each in reading order), and on a map cropped from a picture the
  squares of it the party has ever seen, and, since S6a, of them those it sees now, as the rules read it (R1). A fight with no map is a bare grid. The sheet's `tags` are split so the board
  reads `standing` alone; the sheets are unchanged.
- **Left empty, each with a `shortcut:` comment naming what turns it on**: `picking`, `turn`, `endTurn`, `aimedAt`,
  `whyNot`, `chosen` and the board's `spots` (the decision, S0 and S3);
  `reach`, `cover`, the cover in a foe's Armor Class and `risky` (the rules' reads, R1); `map` (R2); all of them filled
  since S6a.
- **Compared** from live sessions in `reroll-app/headless` (`RecordedFightTest`), field by field, the shares to four
  places: the board as the u8a fight began (`combat-begun`), on the hero's first turn (`combat-first-round`, and
  `combat-first-turn`, recorded before `dying` was), once the dagger struck (`combat-struck`) and on the second turn
  (`combat-round-two`), and none once the fight is won (`combat-won`); and over the whole run, `mine` exactly for the
  rolls `rolls.json` gives to Corin Vale but damage taken. Set aside by name (`AsideInAFight`): the fields left
  empty above, and the Armor Class of a foe recorded with cover counted in ("Armor Class 17, with
  half cover" for the chief's 15).
- **Waiting, as ignored tests naming the cause** (`RecordedFightAwaitedTest`): the decision's fields (S0, S3), reach, cover,
  Armor Class and risky squares (R1), and the map (R2), each comparing only what it waits on; since S6a they compare in
  `RecordedFightTest`, and those two awaited tests are gone.
- **Not tried yet**: `combat-gained` (seed u8d) and `combat-dying` (bot-6) come with S4's cues; `combat-lit` waits on
  Light (D32).
- **Tests**: `ThrownTest` (8), `FightsTest` (19, each condition's mark checked against the recorded letters) and
  `GroundsTest` (7) in `dnd-view`, over fights set up by hand
  (`board/Boards.kt`) and the roadside; `RollsTest` reads each roll as the journal's row alone, `mine` being `Thrown`'s.
- **Mutation pass** (35 planted defects, with a control, counted by the slice's own `dnd-view` tests): every roll
  thrown as the hero's, or none, damage counted as a throw, a death save or an attack not; the order reversed, the
  first in the order always acting, unseen foes kept, every fighter an ally, a square's x and y swapped, a party member
  told by its wounds, health not capped at 1, a dead foe or a stable ally dying, a condition marked twice, Invisible
  marked "In", a condition's words in lower case, a party member's Armor Class shown, the round off by one, how a
  fighter stands cut short or left out, the sheet's effects by source on the board; difficult ground or Darkness lost,
  ground read down the columns, no walls, the picture's corner added, seen cells off the board kept, no fog, the board
  turned on its side; nothing seen now, every picture's cells read, only attacks thrown as the hero's, an ally's thrown
  as the hero's, Paralyzed marked "Pr". All 35 killed; the first in the order always acting survived the first pass, until the test of
  the turn passed on.
- **Goldens**: none move; every board picture is drawn from `testing/dnd-views`. In the window a fight now shows the
  board.
- **S4, the cues** (`dnd-view` `cue/Cues.kt`): `DndView.cue` gives what the board plays of each thing that happens
  in a fight, from the event and the run before and after it. An attack rolled at its target, named by what it is made
  with and styled as a spell, a shot or throw, or a melee blow by the action's reach; a check and a Death Saving Throw
  rolled at no one; each with the journal's roll. A save made is `Resisted`, told by the ability saved with, since the
  event does not name the spell; a save failed plays nothing. Damage taken is `Hurt` and Hit
  Points regained `Healed`, each with the journal's line and the share of Hit Points left after it, a critical hit
  marked. A condition gained is `Gained`; tactics and effects told by their source are not. A fighter downed or
  defeated is `Down`, and the fight's start (`Began`, with the side the story caught unaware) and end (`Ended`: won,
  lost, or run from as over) play too. A spell slot spent is `Cast` with its line. The turn passing is `Turned`, to
  the one whose turn it is after it, and a step is `Moved`. Nothing plays out of a fight. Nothing plays of a foe the
  party sees neither before nor after, but its attack on the party.
- **Left empty, each with a `shortcut:` comment**: legendary and lair actions and Legendary Resistance (not modelled,
  Q2); a step's `route` (R4, `Moved.path`), so a token jumped, filled since R4; a blow's `dice`, which no event carries; and a foe arriving or leaving the fight (#348), for which no
  `Cue` kind exists, so the board shows it once the moment's cues have played.
- **On purpose**: a tactic taken (such as dodging) and Help, Sap and Vex play nothing, as U9d's recorder mapped only
  conditions to `Gained`. A creature that hides plays nothing either, not the Invisible its hiding gives.
- **Compared live** (`RecordedCuesTest` in `reroll-app/headless`): the cues of `combat-begun`, `combat-first-round`,
  `combat-struck`, `combat-round-two` and `combat-won` from seed u8a, whole; `combat-gained` from seed u8d, of the kinds
  first recorded (rolls, blows and conditions); `combat-dying` from seed bot-6 up to Tobin's first cast, where bot-6
  leaves the recording on purpose (D30l2, Command as built: the recorded Tobin cast Command, whose save drew a
  die, and this one casts Bless, which draws none, so every later draw moves back one), the whole awaited in
  `RecordedFightAwaitedTest`. Set aside by name in `AsideInAFight`: `route` and `dice`, and in the older recordings the
  fields recorded only later.
- **Tests**: `CuesTest` (17) in `dnd-view`, over the roadside and a room with a goblin behind the wall.
- **Mutation pass** (24 planted defects, with a control, counted by `CuesTest` and `RecordedCuesTest`): cues out of a
  fight, a flight or the party's defeat played as won, the wrong side surprised or none, the turn to the one before,
  health read before the blow or the heal, no critical hit, a condition in lower case, a cast for any resource, a spell
  attack or a throw not told so, melee and ranged swapped, an attack at no one, a failed save resisted, an unseen foe's
  attack on the party hidden, a foe stepping into sight hidden, a step's x and y swapped, a foe defeated not down, a
  death save or a check not rolled, an attack unnamed, a creature that hid gaining Invisible. All 24 killed.
- **Goldens**: none move.
- **S0, the seam** (owner-approved, Q1 A): `SystemView.combat(pending, state)` takes the place of `combat(state)`, so
  the fight's view is given the decision waited on, as `card`, `shop` and `creation` are; none unless a system draws
  it. `BoundSession.combat` asks it. No `shown` or `Session` member changes; d6 compiles unchanged. With one member
  there is nothing for a view that delegates to another (`by`) to forget to override. `SessionDrawnTest` checks that a
  view drawing the decision's first option on a square reaches `Session.combat` (`Pointing`).
- **S3, acting on the board** (`board/Aims.kt`, `Spots.kt`, `TurnHead.kt`, `DndView.combat(pending, state)`): each
  fighter's `aimedAt` is the options aimed at it, in the order offered, an exhaustive `when` over the turn's choices
  (a spell or feature at one creature on it, at many or an area on the one asked, Help and Grapple on whom they name);
  those aimed at no one in particular are on the hero's own token. Walking is answered on the board's squares, casting
  or turning back from picking targets or aiming in the picking bar, so neither is on a token,
  and Study stays in the list. A foe with nothing aimed at it says why (`whyNot`): out of reach
  while the turn can strike at or study another foe, else "You have no attack left this turn."; a party member and a
  fight with nothing asked say nothing. `endTurn` is the turn's Pass. While asked where to walk, each square is a spot
  answering it, said as the list says it, costing its feet. While aiming an area the board has no spots, so a click on
  a foe or a dropped token casts nothing: the board takes a square as aimed only with the squares the area lands on,
  which waited on R1; since S6a each square answers on the board with the squares it lands on, so a click on a creature's
  square aims there.
  Picking targets fills `picking` ("1 of 3 chosen", Cast once it can be cast, Back) and each fighter's `chosen`; an
  area aimed shows "Choose where it lands" and Back. `turn.marks` (Action, Bonus action, Reaction, each spent or not)
  shows while the hero is asked about its own turn: the turn, a walk, targets or an area. A scene's decision is
  answered in its list alone. So, until R1 (S6a turned it on), the hero attacks and casts at a creature from its token; after Move is
  pressed in the list, a click, a second tap or dropping the hero's token on a square walks there. The turn itself
  offers no squares and no Move on a token, and an area is aimed from the list.
- **Left empty until R1, each with a `shortcut:` comment, all filled by S6a**: the turn's own squares (Move, then the square), a walk's
  share of the turn's movement (`spends`) and the Opportunity Attack in its cost, the squares to aim an area at and
  those it lands on (`area`), `turn.movement`, and, as before, reach, cover, `risky` and `fog.seen`. A covered foe shows its plain Armor
  Class until then (Q3 A).
- **Token art** (owner): an adventure's own art index draws a monster in place of a rules plugin's. content-yaml's
  `tokens()` lets the last plugin to load name a monster, the adventure loading after the rules it requires; in one
  index the first entry still keeps it.
- **Compared live** (`RecordedFightTest`): the decision's fields are no longer set aside, so the five boards compared
  before compare them too, and five more from seed u8a's first turn: asked where to move (`combat-moving`), walked to
  7,4 (`combat-walked`), one and three Magic Missile darts at the chief (`combat-picking`, `combat-picked`), and Sleep
  aimed (`combat-aiming`). Set aside for R1 (`withoutWalksAwaited`, removed by S6a): `turn.movement`, a spot's `spends` and `area`, and
  the spots of a decision not answered on squares, the turn's walks and an area's squares. A live check holds that
  while Sleep is aimed nothing on the board answers but Back on the hero's token. `RecordedFightAwaitedTest`'s S0/S3
  test runs.
- **Tests**: `AimsTest` (12), `SpotsTest` (11) and `TurnHeadTest` (4) in `dnd-view`; `TokensTest`'s precedence row
  flipped.
- **Mutation pass** (27 planted defects, with a control, counted by the slice's own tests in `dnd-view`, the use cases,
  content-yaml and `RecordedFightTest`): Study on a token, an attack, a spell at one or Help on the one taking it,
  staying, taking a dart back or turning back from aiming on no token, a reaction's options on none, the turn ended by
  its first choice, every foe out of reach, a party member or a fight with nothing asked saying why not, striking at the
  party counted, a walk's cost without "ft", a square said by its answer, never ready to cast, darts counted once a
  creature or a creature chosen once at most, an area costing feet, the first square to walk to left out, an action
  spent shown unspent, no turn head while walking or one for a reaction, the session asking without the decision, the
  new member not falling back on the old, the first plugin or an index's last entry drawing a token. All 27 killed.
  After the validator's round the area's spots and `combat(state)` went, and with them the mutants of an area costing
  feet and of the fallback; the one planted since, an area's squares answering on the board again, is killed.
- **Goldens**: none move.

### U10c S6a in detail: R1 and R2 on the live board (#284)

S6a folds the rules track's R1 (the fight's reads, `FightReads`, in `reroll-plugins/dnd`) and R2 (the fight's
`Picture`, its image, crop, columns and rows) into `dnd-view`'s board. No `Session`, `Combat`, `Cue` or `SystemView`
member changes; `ui-compose` is untouched, as it already draws every field. `DndView` hands `Fights` the rules'
`FightReads.of(rulebook)`.

- **Walking from the turn** (`board/Walking.kt`, `Spots.kt`): while the turn offers Move, each square the rules say the
  hero can walk to (`squaresToMove`) is a spot answering Move and then that square, the square's option taken from the
  rules' own `MoveTo`, in reading order: said "N ft", or "N ft, gives an Opportunity
  Attack", costing "N ft", with the route the rules walk it (`Reach.path`). So one click, a second tap or the hero's
  token dropped walks there.
- **Movement** (`TurnHead.kt`): the turn's head shows the feet left (`feetLeft`) of the turn's whole movement, what is
  left and what it has moved, so a Dash counts ("50 of 60 ft left"); none where the turn has none to move, as a creature
  held in place. Each walk, from the turn or asked where to, `spends` its feet's share of that whole.
- **An area aimed on the board** (`Spots.kt`): `AimArea` is back in `Spots.of`, each square to aim at a spot with the
  squares the rules say the area covers there (`areaSquares`). Since the board takes a square with an area as aimed
  even where a fighter stands on it, a click on the chief's square aims Sleep there and picks nobody.
- **Opportunity Attacks**: on the hero's own turn, the squares whose walk gives a foe the party sees an Opportunity
  Attack (`provokedBy`, foes unseen left out) are `risky`, and the turn's spot says so.
  `meleeReach` is shown only as each standing fighter's `reach`, in squares, never as a danger ring.
- **Cover** (`board/Covers.kt`): each fighter but the hero has the cover the rules give it against the hero
  (`coverAgainst`), +2 or +5 with the shield's words, and a foe's Armor Class counts it in ("Armor Class 17, with
  half cover").
- **Fog**: `fog.seen` is what the party sees now (`seenNow`), no longer every square ever seen.
- **The map** (`Grounds.kt`): `Board.map` is the fight's `Picture.image` found under the adventure's folder, through a
  new `ContentWords.picture(image)` that `LibraryWords` fills from content-yaml's new `Content.Read.roots` (each plugin's
  folder by its id), with the picture's crop. `PlayHolder` already reads `board.map.picture` into `PlayScreen.pieces`.
- **On purpose**: the hero's reach. The recordings read a melee weapon that can be thrown,
  Corin Vale's dagger, by its thrown range, so they give Corin no melee reach; the rules here reach 5 feet with it. It is
  the one field `RecordedFightTest` leaves out of the recordings.
- **Compared live** (`RecordedFightTest`): the ten recorded boards of seed u8a are compared whole, R1's and R2's fields
  among them, and `AsideInAFight`'s R1 and R2 set-asides (`RULES_READS`, `MAP` as awaited, `withoutWalksAwaited`, the
  covered Armor Class left out) are gone; the cues' `route` (R4) and `dice` stay set aside. New live checks: each turn
  square answers Move and then a square the rules then offer; the walks that give the chief an Opportunity Attack are
  risky and say so; reach, cover, Armor Class and risky squares as recorded; the road's map and crop as recorded; while
  Sleep is aimed, the chief's square aims it over the squares recorded round it and aims nothing at the chief, and taking
  it on the board casts it.
- **Tests**: `WalksTest` (8), `ShieldsTest` (5), `SpotsTest`, `TurnHeadTest` and `GroundsTest` in `dnd-view`;
  `LibraryWordsTokensTest`'s map picture in `reroll-app/installed`.
- **Mutation pass** (20 planted defects, with a control, counted by `dnd-view`'s tests, `RecordedFightTest` and
  `LibraryWordsTokensTest`): a turn's square not answering Move first, a walk never said to give an Opportunity Attack,
  the risky squares inverted or shown off the hero's turn, the whole movement without what was moved, the movement's
  words, a walk asked where to spending its share of what is left, an area landing nowhere, reach in feet or for a
  creature downed, the three-quarters shield's mark, the cover not counted in the Armor Class, every square ever seen
  as seen now or none, no map, the map not found under the adventure's folder, a turn's route lost, Move answered where
  the turn offers none, the turn's squares out of reading order, and the hero shielded against itself. 19 killed; the
  last is equivalent, as the rules give a creature no cover against itself. The walk asked where to survived the first
  pass, until `WalksTest` checked a walk after the hero had moved.
- **Left to S6b**: R3, the die set aside (`Roll.setAside`), and R4, a step's route (`Cue.Moved.route`).
- **R3, the die set aside** (the rules track, for S6b): D&D's `RollReported` keeps the other d20 of a roll with
  Advantage or Disadvantage as `setAside`, the lower under Advantage and the higher under Disadvantage, none for one
  die; every check, saving throw and attack roll, on a creature or an object, sets it, Advantage from a Luck Point
  too, and an attack rolled again with Heroic Inspiration sets aside whichever of the fresh d20 and the one it kept
  does not count. A save writes it as `"setAside": <face>` on `rollReported` only when
  there is one, so saves before it read with none and the golden saves are unchanged (`SetAsideSavedTest`). `dnd-view`'s
  `Thrown` gives it as `Roll.setAside`, a d20 (`ThrownSetAsideTest`); `ui-compose` already drew it. A Death Saving Throw
  with Advantage (a Luck Point's) keeps its lower d20 the same way, as `"setAside"` on `deathSaveRolled`, and `Thrown`
  shows it (`DeathSaveSetAsideTest`, `ThrownSetAsideTest`); the shortcut that left it out is gone.
- **R4, a step's route** (`DndEvent.Moved.path`): a move keeps the squares it went through, in order, from the one the
  mover stood on to the one it ends on, and `DndView.cue` gives them as `Cue.Moved.route`, so the board walks a token
  along them. A walk, the hero's or a monster's, a Rampage's and a flight on a failed save among them, takes them from
  the way its square was found (`Terrain.Reach.path`, carried to the walk's end on `DndFrame.FinishMove.path`), a leap
  over difficult ground going straight from where it sets off to where it lands. A forced move (a shove away, the Push
  mastery, a spell's push) takes the squares it is pushed through, one at a time (`Terrain.pushed`, now the push's
  squares). Moves that keep none: a move in place (movement spent where the mover stands) and a creature dragged along
  by its grappler, whose token still jumps (`shortcut:` in `draggedAlong`). No teleport plays yet (the rules read
  `teleport` as not played), so none records two ends.
  - **Save shape**: `dnd5.5e:moved` and `dnd5.5e:finishMove` take `"path"`, a list of `{"x", "y"}` squares after
    their other fields, written only where the move kept one, so the goldens stay byte for byte and an older save's
    move reads with none. A path that does not end on the move's `to` is malformed at the move, and so is a
    `finishMove` or a `moveTo` walk whose path does not end on its square.
  - **Compared live**: `RecordedCuesTest` compares each step's route with the recordings; `AsideInAFight` sets aside
    only a blow's `dice` now.
  - **Tests**: `MovePathTest` (the plugin), `PushTest` and `GrappleTakenTest`'s shove with the squares pushed through,
    `CuesTest` in `dnd-view`, `MovePathSavedTest` in `dnd-files`.

- **S6b, closed out** (R3 at 7074f03a, R4 at a7beb595): no test was left ignored for R3, R4 or a step's route;
  `RecordedFightAwaitedTest`'s one ignored test, `combat-dying` from seed bot-6, waits on bot-6 leaving the old
  recording on purpose (D30l2, #359), not on them. No u8a roll has Advantage, so `ThrownSetAsideTest` adds a roll the
  rules make: Hollis's shortbow at a restrained goblin on scripted d20s 3 then 15, shown with the 3 set
  aside. `DiceHolderTest` throws a roll with a die set aside and `dice-advantage` draws it.
- **S7, the parity sign-off**: U12a's twelve fight rows flipped below ("Fights on the board"), each with its test and
  sha. `PlayedOnTheDesktopTest` plays one fight turn on the live board in the desktop window: from seed u8a, through
  the road and the find into the fight, a click on the goblin chief's token narrows the turn to what is aimed at him
  ("Aimed at Goblin Chief") under the `Battlefield` layout, and the dagger thrown from there, with Disadvantage, misses
  on the 8 kept, the 14 set aside drawn beside it (R3 seen live, where no u8a roll of the recordings had two dice);
  the miss is kept rather than rerolled with Heroic Inspiration, the turn's attacks are gone, and the turn is ended.
  The desktop's run leaves u8a's recording at the Heroic Inspiration reroll (#359), so it is checked by what the page
  says, not against the recording. Its "press what the page shows" still finds the choices under `Battlefield`, as
  the panel is the page's list; only the chief's token needs finding among the board's buttons, since his name also
  reads out in the turn order. Pictures of that run (the board, the dice thrown, a cue) come from the same test with
  `-Preroll.shots=<folder>`: the desktop's real wiring and shipped content.
- **Mutation pass** (4 planted defects, with a control, counted by `ThrownSetAsideTest` and `PlayedOnTheDesktopTest`):
  the shown roll setting no die aside, the rules setting aside the die that counts under Advantage (killed only by the
  new roll the rules make), a click on a token picking no one, and nothing aimed at a foe. All 4 killed.
- **The page's prompt beside a card** (`Page.of`, #284's last line): the clause that kept a level pick's prompt beside a
  card without members is dropped. Since 4f661891 a party card (with members) never hides the prompt, and a level
  pick's card is always the level's party card, so no real state reached the clause and removing it survived every
  test. The rule left is pinned: with the party-card arm removed too, three prompt tests fail (a level's pick beside
  its card, and the Long Rest's Change question on a desktop and a phone).
- **Routed, so #284 leaves nothing behind**: legendary and lair actions and Legendary Resistance on the board (`Cue.Legendary`,
  `Cue.LegendaryResistance`, `Cue.Lair`, drawn but never given) to #362; lit squares and the Light spell
  (`combat-lit`, `fight-lit`) and water ground to #363; a Death Saving Throw's die set aside (since landed, PR #424) and a blow's damage `dice`
  (`Damaged` carries none) to #238; a foe arriving or
  leaving the fight, which no `Cue` kind tells (a shown change), to #391.

### U10d in detail: Rested and Level up! (#284)

The cards shown after a rest and after a level-up (owner's A1b, A2a, A3a, A4a; mocks `u-rested*`, `u-levelup*`). Each
is the built `MomentCard`, above the choices, until the next answer.

- **Seam, all additive**: `SystemView.moment(said, state)`, a card from what the last answer told, defaulting to
  none; `Session.card` gives it where `SystemView.card` gives none (no new `Session` member). `Card` gains `aside` (the
  rest's hours), `members` (`Card.Member`: name, heading, figure, gain, note, mark) and `fanfare`, made by `Card.of`;
  `Card.Icon` gains `ShortRest` and `LongRest`. The old `Card(title, icon, lines, footer)` is unchanged.
- **D&D** (`dnd-view` `card/Moments.kt`): a level gained wins over a rest in the same answer. "Level up!" (a fanfare
  where the answer awarded the level) has a row per `CharacterAdvanced`: "Ash reaches level 2" (the class's level), then the class, the Hit Point maximum,
  the features the level added (class and subclass alike, from the build before and after), what was picked
  (companions' picks are the policy's, A3a), and each level of spell slot gained, with the class's mark. A rest's
  card is "Short rest" or "Long rest" with its hours from `RestFinished`, a row per `Rested`: Hit Points now and of the
  maximum, what the rest healed as "+N" in the colour of success (a Long Rest's from the Hit Points before it, a Short
  Rest's from `Rested.healed`, A1b), a Short Rest's Hit Dice spent and left as the mock words them ("1 Hit Die spent
  (d10), 1 of 2 left", "2 Hit Dice spent (d8), none left", from `Rested.hitDiceSpent`; a member who spent none keeps
  "1 of 2 Hit Dice left (d10)", the mock's bare line, and no "+N"), and what came back (Hit Dice, spell slots, each
  feature's uses, by name). A living member of the party at 0 Hit Points, who begins no rest and so has no `Rested`
  (#391), gets a row of its own after those who rested: "0 of 15 HP" over "Gained nothing from the rest at 0 HP", no
  "+N"; the dead (`Actor.isDead`) get none, and a rest that found the whole party down still has its card, from
  `RestFinished`. The player's row is first. `OwnLines` is not touched: the card needs no journal line.
  The live check: `RestedOnDndTest` plays s10f's short rest at the camp and reads the card, the hero's two d6 Hit Dice
  and Bram's two d8 as recorded.
- **Differences from the mock**: a feature back after a Short Rest says its uses ("Second Wind back, 2 of 2 uses"),
  where the short mock says only "Second Wind back".
- **Left out, with `shortcut:`**: `Sting.LevelUp` played the ending's CC0
  jingle at first, then Kenney's jingles_PIZZI02; the owner found both too small for a level reached, so it now plays
  the last flourish of Spring Spring's "Just a random fanfare" (OpenGameArt, CC0), and the ending's `victory.ogg` the
  closing swell of Emma_MA's "Triumphant" (OpenGameArt, CC0), each credited in `credits.json` and About. The level-up pick mock is built: see "Level up! during the
  player's pick" below.
- **UI** (`MomentCard`): a fanfare has a 4dp accent rule and its title centred; a member row is a medallion, the
  heading with the figure and gain beside it (under it on a phone), the note under it, the mark at its end, read out
  as one. `Sting.LevelUp` plays once as a fanfare card comes on an answer, never for a run taken back to it, and plays
  whatever the motion setting; the coins now ring only for a card of money.
- **Pictures**: `rested-short`, `rested-downed` (a short rest with Tobin at 0 HP, #391, the party beside it showing him at 0 too), `rested-long`,
  `level-up-party`, each `-desktop` and `-phone`, over the recorded camp and its party.

### Level up! during the player's pick (#284)

The "Level up!" card while the player picks what their level gives (mocks `u-levelup-pick`, `u-levelup-pick-phone`;
owner's A2a, A3a, L2 A, "Yes, add the Done/Choosing step", and L3 A, recorded on #284, 2026-12-24).

- **Seam, additive**: `Card.Member.step: Card.Member.Step?`, defaulting to none, with `Step { Done, Choosing }`: where a
  member stands in a moment still under way; and `SystemView.moment(said, pending, state)`, the moment as it stands
  while a decision waits, defaulting to `moment(said, state)`, which `BoundSession.card` asks where `card` shows none.
  No other port type changes.
- **D&D** (`dnd-view` `card/Moments.kt`): `card` shows nothing for a `LevelChoice`; while one is pending, `moment`
  shows "Level up!" with the player's level the last answer finished, if it did (from its `CharacterAdvanced` in what
  the answer said), done; then the player's row choosing: "Corin Vale reaches level 2" over "Wizard · choosing a
  spell", the level the choice's own and the pick's kind from the choice asked, with the class's mark; then each
  companion one level above the player, who took the level being picked in this award (the party goes up together),
  worded as their `CharacterAdvanced` row is (from their build without its last level), done. After the last pick no
  `LevelChoice` waits, so the card is the built `moment` one, `level-up-party`'s shape, with no step.
- **Two levels in one award**: the player's level 2 is told as a done row over their level 3's pick, on the card of
  the answer that took it; the next pick of level 3 says what it says (`AwardMomentsTest` plays a cleric given 900
  points through the rules).
- **Sting**: the card is a fanfare only on the answer that awarded the points (`XpAwarded` among what it said), so
  `Sting.LevelUp` is heard once an award, however many levels and picks it asks (`AwardMomentsTest`,
  `LevelPickCardTest`, and `LevelUpPickOnDndTest` over the live u8a run). A level with no pick is celebrated by its
  `moment` card as before. The pick's prompt ("Choose a spell.", "(2 of 4)") is asked over the picks beside the card.
- **UI** (`MomentCard`, `Play`): a done row has a check in the colour of success in place of the class mark; the
  choosing row stands on the band, its note in the accent, with a quill before the class mark; each row is read out
  with "done" or "choosing" last, so neither rests on colour. On a desktop the card takes the party row's place under
  the painting while a level's pick is shown on the right page; on a phone and a tablet it stays above the picks, as
  the phone mock has it. The card comes in, and is read out, only when what it says changes, not when its fanfare look
  goes on the next pick. The tiles keep their number keys and focus order.
- **Differences from the mock**: the fanfare look (the broad rule, the title centred) is on the awarding answer's pick
  only; the next picks draw the card plainly. The player's level finished on one answer of a two-level award is shown
  done on that answer's card only, not on the further picks of the next level. The choosing row has a quill before its class mark, where the mock has the class
  mark alone, so the row is not marked by its band's colour only. A card whose pick changes kind ("choosing a skill",
  then "choosing a spell") comes in and is read out again with the new words. The mock's chooser is a companion; here
  only the player is ever asked (companions pick by policy, A3a).
- **Pictures**: `level-up-pick-desktop` and `level-up-pick-phone`, a spell picked at level 2 with the party gone up.

### No-slop slice 5a in detail: Hit Points at level up (#416)

The UI side of the rules' new-game setting "Hit Points at level up" (Average, Roll, Ask each time; `claude/dnd-lane91`).

- **The setting row**: the setup screen already lists every `SystemSetting` the rules offer, under its name, its
  options as tiles numbered across the settings, by keyboard and touch, with nothing that needs hover; so nothing is
  added. `SetupTest` and `SetupKeysTest` prove it with D&D's two settings (tiles 1 to 3 the difficulty, 4 to 6 the
  Hit Points, Ask each time chosen and begun with), and the headless `LevelUpHitPointsOnDndTest` that the live rules
  offer those words, the average the default. The choice goes to `StartRun` with the difficulty, so it is the run's
  own and is saved with it (the engine's `LevelUpHpSavedTest`).
- **The Ask choice** (`dnd-view` `creation/Creations.kt`, `card/Moments.kt`): a `HitPointsChoice` is drawn as the
  level's tiles, as a `LevelChoice` is: "Level 2" over the system's own prompt, "Hit Points at level up." (owner's
  wording), and a tile for each option under the system's label, "Take the average (6)" and "Roll the Hit Die", with
  the class's name and its Hit Die under them in words the view gives ("Wizard · the same every time", "Wizard · d6 +
  Constitution", short enough for one line on a tile). The UI reckons nothing and names no rule system: the tiles are `LevelUp`'s, with their
  number keys, focus order and touch. While it is asked the "Level up!" card has the player's row "choosing Hit
  Points", the companions done, as for any pick.
- **Sting**: the card is a fanfare only on the answer that awarded the level, so `Sting.LevelUp` is still heard once
  a level, whichever way the Hit Points are taken (`HitPointsMomentsTest`, and `LevelUpHitPointsOnDndTest` over two
  live runs of u8a asked each time, one taking the average and one rolling).
- **Dice** (`ui/dice/DieShape.kt`, `Die.kt`): the game's own die solid, once the d20 alone, is now any of the d6
  (cube), d8 (octahedron), d10 (pentagonal trapezohedron, kites kept flat), d12 (dodecahedron) and d20, each found
  from its corners as the flat sides they bound, numbered so opposite faces make one more than its sides, drawn and
  turned by each face's own outward direction. `Die` draws any of them, a d20 unless told. Nothing throws the new
  ones yet (the thrown Hit Die is 5b, after lane90's `DieRolled`); `DieShapesPicturesTest` shows them at rest.
- **Recorded view**: `testing/dnd-views/goblin-ambush/level-up-hit-points.json` is the live view at the Hit Points
  asked, recorded from this game (not the old one), checked against the live session by `LevelUpHitPointsOnDndTest`.
- **Pictures**: `setup-hit-points-desktop`, `setup-hit-points-phone` (scrolled to the row), `level-up-hit-points-desktop`,
  `level-up-hit-points-phone`, `dice-shapes-desktop`, `dice-shapes-phone`.

### No-slop slice 5b in detail: the thrown Hit Die (#416)

- **The roll** (`dnd-view` `roll/Rolls.kt`, `roll/Thrown.kt`): the engine's `DieRolled` of a Hit Die, on a Short Rest
  (after its `ResourceSpent`, before its `Healed`) or on a rolled level (before its `CharacterAdvanced`), is a journal
  row "Hit Die" with its die of its sides leading it and the sum of die and Constitution ("5 + 2 = 7", "4 − 1 = 3", the
  die alone when nothing is added); the hero's own is thrown, a companion's only listed (`HitDieRollsTest`).
- **The throw** (`ui/dice/Thrown.kt`, `ThrownDice.kt`): the table throws the player's own roll whose die it has a shape
  for, a d6 to a d20 (5a's `DieShape`), and draws each in its shape; a d4 or a d100 is not thrown (`ThrownTest`).
- **Live**: `HitDieThrownOnDndTest` plays s10f's hurt wizard spending its two d6 in the camp's short rest, each thrown
  as the hero's, the companions' listed only, and u8a's wizard rolling its level's Hit Points, the d6 thrown with the
  sum the Hit Points it added. `LevelUpHitPointsOnTheDesktopTest` sees both throws in the real window.
- **Pictures**: `dice-hit-die-desktop`, `dice-hit-die-phone`.
- **Drawn in its shape**: `ThrownShapeDrawnTest` throws the same roll on a d6 to a d20 and finds five different
  drawings, so `ThrownDice` drawing every thrown die as a d20 (U9) fails a local test, not only CI's `dice-hit-die`
  goldens.

### No-slop slice 4 in detail: the dice result pill and the count-up (#416)

Decisions D4, D5, D6 and D19 of `docs/ui-mocks/no-slop/PLAN.md`; mocks `dice-result.png` (option C),
`dice-result-c.png` and `dice-anim.png`; the owner's answers on the first pictures (2026-12-27).

- **Seam, additive**: `Roll.bonus: Int?`, what was added to the die that counted, refused where no die counted;
  `Roll.total`, the die and its bonus, worked out by the port so the UI adds nothing; `Roll.verdict`, how the roll
  came out for the party (`Verdict`: gained, perfect, lost, harm, told, told by default); and `Roll.said: String?`, the
  DM's one sentence of it, none where the system says nothing. The first design carried a Critical Hit and the attack's
  weapon and target for the UI to word the sentence from a pool of its own; the coordinator ruled that the UI never
  words the rules (2026-12-27), so the pool and the verdict moved into the view and those members were never built.
  The approved `target` would show what a roll had to reach (D6), so it is not built either.
- **The view** (`dnd-view` `roll/Rolls.kt`, a file shared with the rules track, `roll/Told.kt`, and `words/Names.kt`'s
  `shortOf` and `nounOf`): a check, a save, an attack (on a creature or an object), a Death Saving Throw and a Hit Die
  tell their bonus and are told. The verdict: a foe's hit or success is harm to the party whatever its die (the
  journal already marks a foe's success in danger's red; the owner asked that a foe's success never wear the
  player's gold tick), a Critical Hit by one of the party perfect, any other hit or success gained, a miss or a failure
  lost, a Hit Die told. The sentence, short as the owner asked ("The dagger finds the chief."): a line of the pool
  written for the verdict; an attack's names the thing it was made with, in lower case (a weapon in hand or thrown, a
  spell, a stat block's action, a fist for an Unarmed Strike, a blow where nothing is named) and whom it was made at;
  any other roll's who rolled and what. A character goes by the first word of its name ("Corin"), a monster by "the"
  and the last word of its stat block's name ("the chief", "the warrior"), an object as its map names it. The die's
  face picks the line, so a roll is told alike every time. Damage says nothing (`RollToldTest`, `RollSaidTest`,
  `ObjectRollsTest`, `HitDieRollsTest`).
- **The pill** (`ui/dice/Tone.kt`, `look/Dice.kt`'s `Pill`s): the view's sentence, none where it says nothing, then the
  sum ("13 + 6 = 19"), on the treasure card's and the letter's paper (`panel`), rimmed, worded and marked by its verdict
  as the journal's roll rows colour the same outcome, with the journal's marks (a hit's, a miss's, a success's, a
  failure's): gained the gold rule and mark with ink words; perfect a gilt rim, a star, and a gilt ring with the glow
  round it; lost a vellum slip's edge with muted words and mark; harm danger's red rim, words and mark; told a slip's
  edge and ink. No green, no Armor Class or DC, no "needs N". Words are never gold, and each pill's words meet AA on
  its paper (`ToneTest`, `ContrastTest`, `PillGlowTest`, which counts the gilt ring's pixels).
- **Where the pill stands** (`ui/dice/PillPlace.kt`'s `pillAt`): the board hands what lies over it (`FightBoard`'s
  and `Fight`'s `over`) its tokens' squares and its zoom buttons; the pill stands under the dice where it covers none
  of them, else at the nearest place on a grid that covers none, else at the nearest that covers no zoom button nor
  the dice, else under the dice. On a phone's short board that means clear of the zoom row at least
  (`PillPlaceTest`, `PillOnTheBoardTest`).
- **The count-up** (`ui/dice/Rise.kt`, `ThrownDice.kt`): the die tumbles in (800 ms) and lands on its natural roll,
  and keeps it; the bonus flies in on a leather slip from above and behind it, then the sum beside the die counts a
  whole number at a time to the total ("13 + 6 = 13" to "= 19", 600 ms, the first 40% the flight); then the slip gives
  way to the pill, which carries the total, and the dice rest 1400 ms more. The owner overrode D5's face counting up
  (2026-12-27): a d20 showing 19 or 26 reads as a die that cannot be, so the die keeps its natural number and the count
  runs on the slip. With less motion the end frame shows from the first (`RiseTest`, `CountUpTest`). A screen reader
  reads the line and the sum ("The dagger strikes the chief. 13 + 6 = 19.").
- **Left as it was**: the bonus flies in from beside the die, not from the hero's token as the mock draws it (the dice
  know nothing of the board); a natural 1 has no line of its own, and a failed save and a failed check look alike; a
  foe's rolls are not thrown, so the red pill waits for them; the journal's rows and the board's cues still read the
  view's math (slice 6); on a phone the die itself may still stand under the zoom row.
- **Pictures**: every `dice-*` golden changes; new `dice-counting-desktop`, `dice-counting-phone`.

### #376 S3 in detail: a condition that waits for the next fight

The view of the story condition S1 and S2 play (`DndState.pending`, `DndEvent.ConditionPending`), approved by the
owner on 2026-12-23 ("Approve save + chip"; the coordinator ruled that it covers the port member below). The rules
tell no line of their own for it, so dnd-view tells each once.

- **Seam, additive**: `Sheet.nextFight: List<String>`, defaulting to none, the conditions waiting to take hold in the
  member's next fight, each by its mark ("frightened"). No other port type changes.
- **Log lines** (`OwnLines`). Left: "Hollis Brand is frightened of the Goblin Warrior until the next fight.", or
  "… is poisoned until the next fight." with no source. Taking hold as the fight starts (the `EffectAdded` whose source
  is `Source.ofStory` of its condition, in place of the plain "… is frightened."): "Hollis Brand starts the fight
  frightened of Goblin Warrior 1.", naming the creature it is bound to. Dropped, told at `CombatStarted`, as the rules
  drop it silently: "Hollis Brand is no longer frightened, with no Goblin Chief in the fight.", for each pending whose
  bearer is in the fight (a dead one is not, and is told nothing) and whose source starts outside it.
- **The sheet** (`Sheets`, `SheetDrawer`): `nextFight` from `pending`, kept out of the words line. Each is a chip,
  "frightened · next fight", under the words: the condition badge's round ends drawn out to its words, outlined and
  inked in the page's muted colour, as it is not on yet, in a flow row that wraps on a phone. It goes as the fight
  starts, whether the condition takes hold (then a live "frightened") or is dropped, since `CombatStarted` clears
  `pending`.
- **The ribbon** (`Ribbons`, `marked`, defaulting to none): a member with something waiting wears a 6dp dot after
  their name in the ribbon's own ink, and is read out "Tobin, frightened · next fight", so nothing rests on the dot or
  on hover; no key is named.
- **Pictures**: `sheet-next-fight-desktop` and `-phone`, the party at camp with a fear on Corin and Tobin.

### S10. What the UI owes for rests and the camp's gear

The engine and D&D sides of S10 are built (`engine-slices.md` section 53, `dnd-slices.md` "S10 in D&D"); the UI was
not touched. What it now has, and what it owes:

- **What the session gives.** `Session.rests`: the scene's rests, each a `ChoiceGroup.Choice` whose label is the
  rest's ("Short rest (1 hour)", "Long rest (wait 3 hours, then 8)") and whose detail is its small print ("Spend Hit
  Dice to heal", "Restore HP, Hit Dice and spell slots"); empty where none is offered (in a fight, in a scene that
  leaves no time to rest, once rested this visit). `Session.actions`: the ids of the options a sheet's row answers
  (`equip:`, `stow:`, `attune:`, `unattune:`, `drink:`). `Session.choices` leaves both out, so the option list shows
  the story's choices alone. Every fake `Session` compiles unchanged (both default to empty). Each is answered as any
  option, through `AnswerDecision`.
- ~~**The bar's Rest button and the Make camp dialog** (`ui-mocks/screens/a-rest.webp`): the button opens the dialog
  only while `Session.rests` holds something, dimmed otherwise; each rest a numbered card with
  its label and small print, and Not now (Esc).~~ Built with R3a ("R3a in detail"); dimmed, Rest still opens a letter
  that says why there is no rest now. The short rest's own questions ("You rest with 14 of 20 HP and 2 Hit
  Dice left.", spend a die, change gear, finish) are ordinary decisions the game screen draws as it does today.
- **Owed by the seam, not drawable from it yet** (a `Session`/`SystemView` change with the UI slice that draws the
  dialog): the hours apart from the name (the mock's "1 hour" at the card's right; the UI must not cut the label), each
  member's preview lines ("Ash, 14 of 20 HP and 2 of 2 Hit Dice (d10)", "Wren, back to 15 HP and 3 of 3 spell slots"),
  and an icon for each rest. D&D can give all three from its state; the shown type for them is the UI slice's to add.
- **The sheet's gear answers.** A row's answer (`Sheet.Answer`) is now offered between a scene's choices, since the
  decision offers the scene's actions: Equip, Stow, Drink (only while hurt), Attune and End attunement (only where the
  party can rest; hinted "Attune where the party can rest", or "Already attuned to 3 items"). The sheet's Equipment
  gains an Attunement row "N of 3" and an attunable item's row says "Attuned" or "Not attuned". `SheetDrawer` draws
  them with no change; its screenshots of a camp sheet change once a fixture is recorded with them.
- **What a rest brought back** stays owed: the system's words for it (lines, or a card) come with the dialog's slice.
- The recorded fixtures `short-rest`, `sheet-changing-gear` and `camp-after-the-rest` now match a live session (the
  headless `RecordedMomentsTest`), so the UI's rest screens can be tested against them.

### S8. What the UI owes for the hero's name

The engine and D&D sides of S8 are built (`engine-slices.md` section 54, `dnd-slices.md` "S8 in D&D"); the UI's side is
built with R5 ("R5 in detail"), the phone's picture with its keyboard up left out, as no test window draws one. What it
had, and what it owed:

- **What the session gives.** `Creation.name` (`port/input/shown`), on the name part of the hero sheet only, else
  null: `value`, the name the hero goes by now (the one typed, else the one its class suggests, "Edric Quill" for the
  u8b wizard); `prefix`, `"name:"`; and `text`, a `TextAnswer` with the field's `label` ("Name") and `maxLength` (40).
  Every fake compiles unchanged (`Creation`'s factory defaults `name` to null). The hero card's title and the review's
  Name already carry the name, and the ready heroes' labels theirs, so the screens show them with no change.
- **The Name field**: a one-line text field under the intro, filled with `value`, labelled
  with `text.label` for the screen reader, taking at most `text.maxLength` characters. Its answer is `prefix` and the
  text trimmed, given through `AnswerDecision` as any option's id. Nothing to check in the UI: `TextAnswer.takes` is
  the domain's (trimmed, 1 to 40 characters, no control or format character), and the D&D sheet asks again unchanged
  when a name is not one a hero can have, so the field needs no error state of its own beyond keeping what was typed.
  An empty field leaves the hero under its suggested name.
- **The keyboard**: Enter in the field gives the name; Tab moves on to Next. The number keys must not pick a choice
  while the field holds focus (`holdsTheKeyboard`), and Esc leaves the field without giving it.
- **Next with a name typed and not yet given** gives the name first and then Next, so a name is
  never lost by pressing Next.
- **On a phone**: the soft keyboard's action is Done, giving the name; the field stays in view above the keyboard
  (the step scrolls), capitalises words, and turns autocorrect and suggestions off, since names are rarely words.
- **Screenshots**: the name step with a name typed, at 1280 by 800 and 400 by 860, with the keyboard up on the phone.

### Content roots (gaps I1, T4, E-U1)

- **Scope**: the D&D bot and the desktop read every content root, not the bundled `plugins` alone. Through
  the existing seam: `dndAdventures(storage, roots)` and `YamlContentSource`'s relative roots; no new port, no path in
  the domain. `reroll-app/installed`'s `ContentRoots.kt`: `BOOKS`, `CONTENT_ROOTS` (`plugins`, then `books`) and
  `contentRoots(written)`.
- **The roots**: the command line's roots are `RE_ROLL_ROOTS` split on commas (no trimming), in the
  order written, **in place of** the default `plugins,books`, never added to it; the unit tests set it to `plugins`
  to leave the books out. A root that is no folder lists nothing, with no notice, so a missing `books` needs no check
  of its own (the Kotlin scan already treats a missing root so). A root that would read outside the folder (`""`,
  `../x`, `/tmp`): `YamlContentSource` refuses it as it is built, and `DndBot`'s `main` says so on the
  error stream and exits 2 as for refused arguments.
- **Decisions**: the variable is read at the command line's edge only (`DndBot`'s `main`); the desktop reads
  `CONTENT_ROOTS` and not the variable. `./gradlew :reroll-app:desktop:run` hands `main` the
  checkout (`reroll.content`) in place of the resources folder,
  so a checkout's `books/` reaches the window; an installed game reads its resources folder, which holds no `books`,
  until U11 points that root at the player's content folder. The d6 bot keeps its d6 packs alone.
- **Differences, recorded**: a refused adventure is told on the error stream and the bot plays the rest, exiting 1
  (as for any refused adventure here), each refusal after the adventure's id. A root that is a link to a folder outside the storage (a worktree's `books` linked to the main
  checkout's) lists nothing, since the scan reads no file whose real path leaves the storage; `rootsOutside`
  (`reroll-adapters/output/content-yaml`, moved there from `reroll-app/installed` so the content source can answer
  `ContentSource.rootsOutside`) finds such a root, and `DndBot` tells it on the error stream ("books is a link outside this
  folder and is not read; clone it in instead (cp -c -R)"), plays the rest and exits at least 1, so a run never passes
  having left the books out unseen. The window tells it on the shelf, above the adventures: `ListAdventures.rootsOutside`
  passes the content's on, and the shelf holder, asking it with the adventures off the thread that draws, shows a
  notice for each such folder ("Your books folder is a link to a folder elsewhere, so its adventures aren't read. Copy
  the folder in instead of linking it."), worded for every platform since only a Mac copies with `cp -c -R`; the
  desktop's `main` no longer writes it to its error stream, which a player never sees (`ShelfHolderTest`,
  `SourceRootsTest`, `ListAdventuresTest`, pictures `shelf-books-linked-desktop` and `-phone`). A missing root stays silent.
- **Tests**: `ContentRootsTest` (`reroll-app/headless`, 4, over temp folders holding the d6 packs): no roots written
  reads the books beside the plugins; no books lists the plugins alone; the roots written replace both (`plugins`
  with books present leaves them out); every root written read in its order, a missing one in the middle holding
  nothing. Planted: the variable ignored (2 fail), the default appended to the roots written (1), `books` left out of
  the default (1), only the first root written read (1), the roots written sorted (1, once the order test wrote them
  unsorted). `DndBotRootsTest` (`reroll-app/headless`, 4, through `dndBot`, the bot's `main` without the process's
  environment): books linked from outside are told and the run exits 1; no books tells nothing and passes; roots
  written that leave the linked books out tell nothing and pass; a storage that is no folder (a `reroll.content` naming
  none) tells nothing rather than throwing. Planted: the throw (1 fails), the link left untold (1 fails), told but
  passing (1), a missing root told (1), the roots written ignored (1). `CommandLineReportTest`'s refusal case now
  expects each issue after the adventure's id, one issue of another plugin among them. `BooksOnTheShelfTest` (`reroll-app/desktop`, 1): `shippedAdventures` lists a made-up adventure under
  `books` after one under `plugins`; planted, the desktop's roots back to `plugins` alone, it fails.
- **Measured** (a local run against a clone of the owner's books, counts only): `dndBot` 1 run lists 14 adventures,
  the 2 shipped ones each played with no failure, the other 12 refused as they open, all 12 for the one kind of
  finding, a required plugin missing (39 findings in all: rules books each requiring a world plugin); exit 1.
  With `RE_ROLL_ROOTS=plugins` it lists the 2 shipped alone, so the variable reaches the bot through Gradle.
- **Owed**: book art (the books' `assets/<book>/index.json` tier before the plugins', `engine-slices.md`, "Book art is
  not read"); the `worlds` kind and what the book adventures need beyond it (the D&D track); a notice at listing for a
  plugin that cannot be read and, in the window rather than its error stream, for a root linked from outside. U11a made the player's content folder the installed game's `books` root ("U11a in detail").

### U11. Library, store, content folder, printing

- **Scope**: the books' library and glossary links in scene text; Open content folder and Install from a zip (built,
  "U11a in detail"); the Store (GitHub repositories, a token in the OS keychain, through a library that works on all three desktop
  systems); printing a sheet and filling the official PDF (built, "U11 printing in detail"). They need book content kinds that the D&D track or the
  Later list model, so their exact scope is fixed when U10 lands. Folders, zips and printing are desktop forms; their
  phone forms (a file picker or share sheet, the phone's keychain, its print sheet) wait for the port (4.4), so these
  sit behind ports the phones can answer differently.
- **Before**: none captured (they need `books/`).

### U11a in detail

The content folder, U11's first part (the owner, 2026-12-18): the player's content folder is an installed game's
`books` root, the shelf shows it in the system's file manager, and a zip is installed in it. The library and glossary,
the Store and printing are U11's remainder.

- **Where the folder is.** The system's folder for
  an app's data, then `app.re-roll.desktop/plugins` (`reroll-app/desktop`'s `playersFolder`). That is
  `~/Library/Application Support` on a Mac, `%APPDATA%` on Windows (`~/AppData/Roaming` when it is not set), and
  `$XDG_DATA_HOME` on Linux (`~/.local/share` when it is not set or not absolute); the saves' folder is worked out the
  same way (`appData`, shared with `savesFolder`). It is made at launch if missing, with `adventures`, `rules`,
  `worlds`, `assets` and `library` in it (`madeWithItsFolders`); a folder that cannot be made is read as it is (holding
  nothing) and an install in it is told as something gone wrong, with the system's reason under Details. A run from the checkout (`reroll.content`) reads the
  checkout's `books`, as before, and offers both buttons on it.
- **The seam.** The scan, the content source, the pictures, the sounds and the check read one storage folder with
  roots relative to it; an installed game's books are not under it. `yaml.plugin`'s `Folders` is that storage: a base,
  and roots placed in folders of their own (`Folders(resources, mapOf("books" to contentFolder))`). Every reader goes
  through it, and each still refuses a file whose real path leaves its own folder, a placed root's being that root's
  folder; the linked-outside notice and the scan rules are unchanged (`rootsOutside` asks the root's own folder, so a
  placed root is never told as a link). The headless tools hand `Folders(storage)`, with nothing placed.
- **The ports.** `port/input/content`: `OpenContentFolder`, and `InstallZip`, telling `ZipInstalled`: `NonePicked`,
  `Installed(names)` or `Refused(said)`. `port/output`: `ContentFolder` (`open`, `pickZip`, the zip's bytes or none),
  answered on the desktop by `DesktopFolder` and on a phone, when it is ported, by its file picker or share sheet
  (4.4); `ContentInstaller` (`install`), answered by `ZipInstaller` in `yaml.install`. `InstallZipService` picks a zip,
  installs it, and on `Installed` tells the content source to `forget`, a default member of `ContentSource` that
  `YamlContentSource` answers by letting go of every adventure set out, so one replaced is read afresh. The UI names
  no file, path or AWT type: `ContentCases` holds the two use cases, handed in by the composition root, none where the
  game has no content folder.
- **Opening the folder** (`DesktopFolder.open`): `open` on a Mac, `explorer` on Windows, `xdg-open` elsewhere, started
  and not waited on. One that cannot start is told under the buttons: "The content folder
  couldn't be opened.", the error under Details.
- **Installing a zip, matched message for message** (`planInstall`, checked
  over 31 zips). A zip is one plugin (its `plugin.yaml` at the top or in one folder, its kind's folder and its id the
  plugin's own) or a book laid out as the content folder (`adventures`, `rules`, `worlds`, `assets`, `library`, wrapped
  in one top folder or not). Names written with `\` are read with `/`; `__MACOSX` and hidden names are passed over.
  Refused: no zip, an empty zip, a path that climbs out or is absolute, a kind's folder holding a
  file of the wrong type, a book's part with no manifest, a manifest that cannot be read or does not match its folder,
  a plugin id that is already another kind's, a shipped plugin, two plugins of one id, a file outside the layout, and
  the rest of the table (`PlanInstallTest`'s refusals, 21 rows). What came of it is told: "Installed tale, realm." names the plugins, or every part when it held only pictures and text.
- **Unpacking, zip-slip safe** (`unpack`). Each file's path is checked again as it is written, apart from the plan: a
  plain piece, never `.`, `..`, a hidden name, or one holding `:`, `\`, a NUL or a line break, and the normalized
  path inside its part's folder; one that fails refuses the whole zip with the message ("adventures/tale/c:evil.yaml
  isn't a file adventures/ may hold"), and nothing is placed. The glossary is one file, so nothing may be written under its name
  ("library/glossary.json/x.json isn't a file library/ may hold"), refused. Everything is unpacked under `.installing` at the
  folder's top first, then each part is put in place, the copy it replaces moved aside and put back if the move fails;
  `.installing` is removed before and after, whatever happens. A replaced plugin keeps no stale file.
- **The shelf.** Under the shelf's adventures, at the foot of a desktop's left page (after Continue and Load a game
  when there are saves), and after the list on a phone or tablet: Open content folder and Install from a zip, book
  buttons of 48dp in a row that wraps, each read out with what it is for ("Open content folder: add your own
  adventures and rules there"; "Install from a zip: one plugin, or a book laid out like the content folder", the old
  hover tooltips' words). Pressing Install shows the system's file dialog; while it works neither button takes a
  press. "Installed tale." is told in a polite live region and the adventures are listed again, so a new one is on the
  shelf at once; a refusal is a notice line in the zip's own words; no zip picked tells nothing. The adventures are
  also listed again when the window comes back to the player, so a book put in by hand shows up. An empty shelf with
  a content folder says "There are no adventures here yet. Install one from a zip, or open the content folder and put
  one there."
- **Differences, recorded.**
  - After replacing a plugin or installing assets or a library, the content source forgets what it read and the shelf lists again; the told line is always
    "Installed …". A cover replaced may stay as it was until the game is started again (the UI's `PictureCache`).
  - A manifest that cannot be read is told with Kotlin's own flaw words (`ManifestRead`), joined by "; ", after the
    same lead-in.
  - A plugin's name is checked as the scan checks ids (`PluginId.parse`), which also refuses a device name and a
    trailing dot.
  - Worlds are not in the scan yet, so a world plugin whose id clashes is not told as "already have"; it is still
    placed under `worlds/`.
  - The unpacked size is counted as the zip is read, not taken from what its entries declare, and refused past 4 GB
    before anything else is looked at.
  - One `.installing` at the folder's top, not one beside each part, since the scan reads every folder inside a kind's.
  - The tooltips are the buttons' spoken descriptions (no hover here, decision 2's touch rule).
  - The shelf lists again when the window regains focus.
- **Tests.** `PlanInstallTest` (content-yaml, 9: the 22 refusals, a plugin at the top and in its folder, a book and its
  glossary, a wrapped book, backslashes, replacing in place, a world, a manifest's flaws). `ZipInstallerTest` (13: installed and told, found by the next
  scan, a replaced file gone, a book's adventure told alone, pictures and text alone told by their parts, the glossary
  as one file, no zip, a shipped plugin, `c:evil.yaml` refused as written with nothing placed, a file under the glossary's name refused, a climbing or hidden path refused by the unpacking itself, a staging folder left by a crash never put in place, past the size limit).
  `FoldersTest` (4: a placed root listed, read, a path climbing out of it refused, not told as a link).
  `InstallZipTest` (4) and `OpenContentFolderTest` (1) in the use cases. `PlayersFolderTest` (desktop, 6: each system's
  folder and its fallbacks, the folders made, each system's opener) and `BooksOnTheShelfTest`'s books kept elsewhere.
  `ShelfContentFolderTest` (11: offered or not, shown, a failure to show told, installed and told, the new adventure
  listed, refused, no zip after a refusal, a throw, a second press while working, the window coming back) and
  `ShelfContentButtonsTest` (4: each press by touch, the spoken names, no press while working, none without a folder).
  Pictures: `shelf-folder-desktop` and `-phone`, `shelf-folder-empty-*`, `shelf-folder-installed-*`,
  `shelf-folder-refused-*` and `shelf-folder-saves-desktop`.
- **Mutations planted**: `..` let through the plan (1 fails), the copy being replaced taken for none (1), every part
  told in place of the plugins alone (1, by the test added for it), the placed roots ignored (4), replacing in the same
  place refused (2), `:` let through at write time (1), no listing after an install (1), listing on the first focus (1),
  a press while working installing again (1), `forget` on a refusal (1). One lived: the old copy deleted in place of
  moved aside, which differs only when moving the new one in fails, and no test can make a move fail without a seam
  in the file system kept for it alone; review holds it.
- **Validated** by an oracle of its own over 48 zips built apart from the implementer's (`../`, absolute, a drive,
  symlink entries, duplicate names, a 4.25 GB bomb, empty, garbage, a wrong manifest, clashes, a replace, case and
  device names) beside `ZipInstaller`: the same outcome and words for
  all but the recorded differences (manifest flaw words, `PluginId.parse`) and one gap, now closed: a file under the
  glossary's name was written as the glossary. Of 23 mutations planted, four lived at
  first and were killed by tests added (a hidden name and a stale staging folder at write time, a line break in the
  plan); two still live: the write-time `startsWith` check, which the plain-name check before it makes unreachable,
  and the old copy not moved back, above. A replaced copy whose move back also fails is deleted with the staging
  folder; that needs two failing moves in a row.
- **Owed.** The phone forms (4.4): a file picker or the share sheet for a zip, and no folder to show on iOS. A cover
  kept by the picture cache after its plugin is replaced. A zip is read whole into memory, so one over 2 GB is refused as
  it is picked (told as something gone wrong, "The zip is more than 2 GB, which is too big.") before the 4 GB check;
  reading it from the file instead waits for a book that large. U11's remainder: the library and glossary links, the Store
  (built, "U11 Store in detail"), printing.

### U11 Store in detail

The Store, U11's second part (the owner's decisions C1a, C2a and C6a). A store is a GitHub repository whose release
tagged `store` holds a `store.json` (format 1: each package's title, size and parts) and the packages' zips.

- **Built.** The shelf's Store button, on a row of its own above Open content folder and Install from a zip (C1a; the
  Book library beside it is the library's lane). The Store (`ui.store`): the stores added, numbered rows with what each
  offers and how its token is kept, or that it couldn't be read; a store's page, its packages with their kinds and
  sizes, its token's line, a field for a new token where GitHub refused it or it couldn't be read, Forget its token, and
  Remove store, asked first in a letter because the token it forgets can't be brought back (C2a); the form a store is
  added with, its repository (`owner/repo` or a link) and a token for a private one, each refusal under its field. On a
  desktop the list on the left page and the page or the form on the right, a store's number key or the arrows opening
  it; on a phone the list, each page and the form apart, Back at the top and Add store pinned at the foot. Behind it the
  application's `store` ports and use cases (`ListStores`, `AddStore`, `ForgetToken`, `RemoveStore` over `StoreList`,
  `StoreTokens` and `StoreShelves`), and `reroll-adapters/output/github-store`: `GitHubStore` reads a public store's
  `store.json` from the release's download and a private one's through GitHub's API with its token, sent to the API's
  host alone, each fetch bounded in size and time, from GitHub's hosts only, redirects followed by hand;
  `StoreListFile` keeps the stores added beside the saves; `KeptTokens` keeps each token in the system's keychain.
- **The keychain library: java-keyring** (`com.github.javakeyring:java-keyring`, BSD-3-Clause). One Java API over
  macOS's Keychain and Windows' Credential Manager (through JNA) and the Secret Service on Linux (GNOME Keyring,
  KWallet, KeePassXC, through dbus-java), so the desktop game needs no native code of its own on any of the three. It is
  on Maven Central, pure JVM with JNA's own prebuilt natives, and permissively licensed (its dependencies MIT, BSD,
  Apache-2.0, and JNA's dual LGPL-2.1 or Apache-2.0);
  each token is kept under the service name (`app.re-roll.desktop.store`) and account (the repository). Considered and not taken:
  `microsoft/credential-secure-storage-for-java` (no Linux Secret Service without libsecret's native library), and
  calling each system's tool (`security`, `cmdkey`, `secret-tool`), which puts the token on a command line.
- **No keychain (C6a).** Where the keychain refuses a token (a Linux with no Secret Service, a locked one), the token
  is kept only until the game closes, and the player is told so: "This computer has no keychain the game can use, so the
  token is kept only until the game closes." ("device" on a phone). The store's line says "Token kept until the game
  closes". Which it will be is known only once the token is kept, so the token's field says both beforehand: "Kept in
  this computer's keychain if it has one the game can use, or else until the game closes; never in a save." A keychain
  whose native library can't be loaded (JNA's `UnsatisfiedLinkError`) counts as none. The desktop's runtime carries
  `jdk.security.auth`, which dbus-java needs to reach the Secret Service.
- **Differences from the mocks, on purpose.** Sizes to a tenth below 10 MB ("1.2 MB"), whole from
  there; "repository" in the player's words; "device" on a phone where a desktop says "computer"; the remove letter
  names the token only when one is kept. As in the mocks: a store's row puts the lock before "Token kept", after its
  packages; a store that couldn't be read says why in a tinted panel with a red edge; on a phone Forget its token and
  Remove store stand one over the other and Use this token runs across the page. The built screens are in
  `ui-mocks/screens/built/` beside a note.
- **A store's list, read strictly.** In `store.json`, each package's id, title, zip, size, SHA-256, parts and plugins (with their kind, version, distribution and
  requires) are all required, each part is a content folder and one plain name in it (so never `adventures/../x`),
  and anything else is a list the game can't read.
- **Installing (built; the design is [store-install-design.md](store-install-design.md), from PR #367).** Each
  package's row has Install, Update or Installed beside it:
  installed from this store with its plugins still in the game, Installed while its zip is the one the store lists and
  Update once it lists a new one; otherwise Installed where it holds plugins and all are in the game
  (`ContentSource.plugins`), else Install. Installing puts in first the packages giving what it needs, looked for in
  its own store first and then the others, each once; a plugin no store holds refuses it before anything downloads, and
  a package that fails stops the rest, those before it staying in. The row says Installing while it goes in, and what
  came of it is told under the page; the shelf lists its adventures again when the player comes back.
- **Differences from the design (#367), on purpose.** An install that stops partway tells the player which packages
  went in before it stopped, as well as why it stopped. The Store is offered only where the game has a content folder
  to install into, so a game without one shows no Store button.
- **Owed.** The Book library button. The phones'
  keychains (Android's Keystore, iOS's Keychain) behind `StoreTokens`, with the port (4.4).

### U11 printing in detail

Printing, U11's third part (the owner, 2026-12-23): the party's drawer puts the sheet shown on paper, and fills the
official form-fillable sheet where the player keeps it. Built on `claude/cloud-u11-print` from the mocks
`u-print`, `u-print-phone`, `u-print-official` and `u-print-page`.

- **Decisions** (the owner): **C3a**, the printed sheet is white paper and black ink, no parchment, no colour, so it
  prints on any printer and reads as a plain sheet. **C4b**, Fill official sheet shows only when the official PDF form
  is in the player's content folder (`assets/sheets/dnd_5e_charactersheet_formfillable.pdf`); the game never bundles or
  downloads the form. This drops the mock's notice that the form "isn't in your content folder": with the button
  hidden there is nothing to tell. **C5a**, a phone goes straight to its share or print sheet: the button is Share or
  print (`PaperWay.ShareOrPrint`), the desktop's Print or save as PDF (`PaperWay.PrintOrSave`), and both send the same
  `PrintSheet`.
- **Ports**: `port.input.print`'s `PrintSheet`, `FindOfficialSheet` and `FillOfficialSheet`, pass-through services
  over the driven `Printer` and `OfficialSheet`. They take a `Sheet` the session already shows, so no `Session` or
  `SystemView` member is added.
- **The UI** (`ui.print`): `PaperRow`, the buttons under the sheet's title in `SheetDrawer` (a slot the game screen
  fills, so the drawer names no printing), side by side on a desktop and full width on a phone, a failure told under
  them with its details (`Notice`); `PaperHolder`, the row's state (`Paper`), which looks for the official form each
  time the drawer opens, ignores a press while a sheet is going to paper, puts away the last failure as a press starts,
  and names where the sheet was printed from, the adventure and the scene ("Ambush on the Old Road · Camp in the
  Pines"). `PrintedSheet` is the printed page as a common composable, an A4 page with one dp a point, laid out from a
  `Printout`, the sheet as a rule system's printed sheet arranges it, after the mock `u-print-page`: the name and the
  head's fields, each a label over its value on a hairline; a band of the abilities down a narrow column, the boxes
  three to a line beside them, the `Tally` (death saves) under them, then the blocks beside (saving throws, the attack
  table) and the blocks aside in a third column (skills); then the rest flowed into two columns by `flow`, a section or
  table split only between rows and going on under its heading with ", continued" (no row is ever cut by a page's end,
  below the band as anywhere), the columns balanced on the last page, the place printed from and "Re-roll · page N of
  M" at the foot. Each line of words is told where it lands (`Ink`, through `PrintedText`), for the PDF's text layer. Its type is the book's Solbera faces in black
  (`look`'s `Printed`). No key is named: there is no print shortcut (none in the mocks; Ctrl+P is a later choice).
- **The desktop** (`reroll-app/desktop`): `dndPrintout` lays D&D's sheet out as a `Printout` by its sections' titles and
  rows' labels (the abilities by their full names; Armor Class, Initiative, Speed, the current, maximum and temporary
  hit points read from the Hit Points row and its note, Hit Dice, Proficiency and Passive Perception as boxes; the
  attacks whose summary starts with a bonus as a table; the features by name), in the composition root, beside
  `dndFormFields`, so the UI names no rule system. `PdfPrinter` renders each page of `PrintedSheet` off screen
  (`ImageComposeScene`) at 300 dpi in grey and writes them as an A4 PDF, each page's picture with its words laid over it
  invisibly (owner decision **P1**, "Add a hidden text layer": Helvetica in rendering mode neither, each line on its
  baseline and stretched to its drawn width), so the PDF can be searched, copied from and read aloud; titled with the
  hero's name, in a new temporary folder under the name "<hero> sheet.pdf" (never a bare device name Windows keeps, for
  a hero named Con or Nul), then opens it in the system's viewer (`open`, `explorer`, `xdg-open`), where the player prints or saves it.
  `OfficialForm` opens a copy of the player's form, fills its fields and opens the copy; the player's own file is never
  written. `dndFormFields` maps D&D's sheet onto the form's field names by its sections' titles and rows' labels; it
  lives in the composition root, which already knows the game is D&D, so the UI names no rule system.
- **The PDF library**: Apache PDFBox 3.0.8 (Apache-2.0). Pure Java, so the same jar runs on macOS, Windows and Linux
  with no native code; it both writes a PDF and fills an AcroForm, so one library serves both buttons; it is
  maintained by the Apache Software Foundation and a port to Android exists (`pdfbox-android`) for the phones. Skia
  (skiko) has no PDF backend on the desktop, and the book's fonts are CFF, so the page is drawn by Compose and embedded
  as pictures, which keeps the look exactly, with the hidden text layer above for search and screen readers. PDFBox's
  jars carry third-party data of their own (Adobe's font metrics, glyph lists and CMaps, a CC0 colour profile,
  Liberation Sans, Unicode's data files), listed under "Bundled inside pdfbox" in `THIRD_PARTY_LIBRARIES.md`.
- **The official form's head**: `DndHead` reads the subtitle ("Human Wizard 2 · Evoker · Sage · Level 2, 300 XP")
  into species, classes, subclass, background and experience; the form's ClassLevel takes the classes and subclass,
  its species field (named "Race ") the species, and Background and XP their own.
- **Recorded differences from the mock `u-print-page`**, each because `Sheet` does not carry it and adding it would
  change `SystemView`: the death saves' rings are blank (the sheet holds no count of successes and failures); the
  attack table has no Notes column (a row holds the bonus and damage only, no properties or range); the coins are not
  five boxes (the sheet has only the gold, which stays a row of the equipment); the Hit Dice box notes "of 2", not
  "2 left"; the mock shows no Experience field, which the printout adds since the sheet has it; actions that are not
  attacks (a potion drunk, Second Wind) are listed under "Other actions" after the equipment, and the spellcasting,
  cantrips, spells and companions' help follow in the sheet's order, which the mock (a fighter) does not show.
- **Owed, needing the owner's approval** (left out, since they change `SystemView` or `Session`): the official form's
  fields that `Sheet` does not carry as rows (alignment, coins by kind, spells by level with prepared boxes, death
  saves, inspiration, personality) want a `SystemView` member that
  gives a system's form fields, after which `dndFormFields` moves into `DndView`; the same member, or one that gives a
  system's printout, would close the differences from the mock above and move `dndPrintout` there too. The phones' `Printer` and
  `OfficialSheet` adapters wait for the port (4.4).
- **Pictures**: `print-desktop`, `print-phone`, `print-official-desktop`, `print-official-phone`,
  `print-failed-desktop`, and the printed pages `print-page-1` and `print-page-2` (Corin Vale at camp), copied with a
  sample PDF's first page to `docs/ui-mocks/screens/built/`.

### U11b in detail

The book library, U11's second part (the owner's B1a, B2a and B3a): a library of the SRD 5.2.1 shipped with the game,
the player's books beside it, the library its own two-page screen, and the rulings other books make on a section
placed beside it. Glossary links in story text (U11c), the Store (#365) and printing are U11's remainder.

- **The shipped library.** `plugins/rules/srd52/library`: an `index.json` (`plugin`, `title`, `licence`, `entries`,
  each with its `path` of headings and its `file`) and one Markdown file a heading, `### Heading` first, the layout the
  importer's `writeLibrary` writes for a book. The importer's `srd` command writes it from `sources/srd52/text`, the
  SRD 5.2.1's text as `pdftotext` gave it (`importer.dnd.srd`'s `srdLibrary`): each chapter cut at its headings
  (spells, magic items, monsters and feats by the line that follows an entry's name, a class's sections under the
  class and a subclass's under both), run-in headings marked `***Name.***`, a spell's labels bold, a stat block's
  parts under `####` with its abilities one table from Str to Cha, a table's runs of cells set as a Markdown table
  (a table of rolls by its ranges, else its rows cut where its first column counts up, or where its cells' kinds line
  up; a header the text set at a paragraph's end taken in, and one said again over a page left out), and a paragraph a heading or a
  box cut in two made whole. 1,809 sections. The text is the SRD's, nothing added; a cell the extract clipped stays
  clipped, since the PDF's layout is not read. A check fails on each shape badly read text takes (`LibraryShape`:
  a table as runs of words, a paragraph cut off, a run-in left unmarked, a monster's abilities read across its
  columns, a path two sections share) and on any difference between the shipped library and what the command makes
  of the text (`ShippedSrdLibraryTest`); the library first shipped had 202, 9, 47, 330 and 105 (27 paths). The
  converter's damage and entry fixes (owner's L1 = B, #370 held for them) add five more shapes, each 0 now, with the
  library at 9a8f045c's count first: an action run on into the damage line before it, its name ending in its use
  ("Acid Spray (Recharge 6).", "Legendary Resistance (3/Day, or 4/Day in Lair).") left unmarked, 44 sections; a damage
  roll cut from its type by a page ("10 (3d6)" / "Thunder damage"), 1; a magic item whose kind line wraps at its list
  of weapons run into the item before it, 8 sections holding 13 items (Dancing Sword, Vorpal Sword, Mithral Armor and
  others, now sections of their own); a spell's labelled line the page wrapped, its end a paragraph of its own, or a
  `Component:` label left plain, 31; and bullets the text set on lines of their own, list items with no words, 5.
  Tables: a count that stands after a name (the giant strength belts and potions, the fear table) keeps each row's
  name in it, and a class's starting equipment is the last cell of its core traits, not a paragraph after them (8
  classes), and a heading with the sentence under it, run on after a table, starts its own section again (Equipment
  Proficiencies, Gaining a Level, Weapons, which no longer sits under Vex, Armor and Combat Encounters). Tables are
  also read line by line where a cell runs over lines and pages (`LineTables`): a table of rolls, its die alone on a
  line and its ranges counting up to the die's last face (Bag of Beans, Wand of Wonder, Potion Miscibility), and a
  class's core traits, a row for each label the SRD prints. Column labels run into one cell are split (the Standard
  Array), a header said again over a page is left out and one a cell short split (Spell Scroll), and a class's columns
  by level printed apart from its table are rows under their header, their spell slot levels taken from either side
  of the numbers (Bard, Cleric, Druid, Wizard, Barbarian, Fighter, Monk, Warlock); a class's feature heading run on from a table's last cell starts its own section again. `ScrambledTable` counts the tables
  still left short or with labels run together: 45 before, 30 after, each listed in `ShippedSrdLibraryTest` as past
  what the text can rebuild. Re-validation found some of the 30 readable, and others broken that the check missed. The
  check now also fails on a header cell that is empty, cut at its start ("antrips"), run together ("Proficiency Level
  Bonus Class Features"), holding a row's values or a sentence; on a header said again in a row; on one column of
  numbers under a label; and on a class's features table set as a paragraph. It finds 7 sections
  now, each listed with the reason it is past reading: cells clipped at a column's edge (Saving Throw
  Proficiencies, Wood Elf, Vex, Apparatus of the Crab) or two tables' cells set in turn (Adventuring Gear, Lifestyle
  Expenses, Special Movement). A trap's name over its kind line ("Deadly Trap (Levels 1–4)") heads a section of its
  own and ends the table before it (Collapsing Roof, Falling Net, Hidden Pit), and a heading run on into the sentence
  after a table ("Rules Definitions") ends it, so the glossary's Ability Check is a section again. New readers: a table of two labels
  said again (Actions), a class's spell list level by level, a die line naming its column ("1d8 Ray"), a page number
  kept where it counts a table's rows (Trinkets), labels after the rows (Bard), labels of a left half on one line
  (Object Armor Class), whole rows before the first count (Spell Scroll Costs), slot labels unruled (Multiclass) or
  with a cell before them (Paladin, Ranger), a ruled label over columns (XP Budget), a label run on into a row's cell
  (Ranger), a cell table after a line table (Druid Features). Where the text holds a table's words in an order no rule
  puts back, a mend (`TableMends`) stands for it only when it holds the same letters and digits as the table read
  from the text, so it moves the text's words and adds none: Cover, Influence, Travel Pace, Potions of Healing,
  Experience Points, Horn of Valhalla, Manual of Golems, Food Needs, Tack, Teleportation Outcome, Prayer Beads,
  Mental Stress, Mysterious Deck, Holy Symbols and the glossary's abbreviations. The page
  sets a table as the handbook does (`PageTable`): its header bold over a rule, every other row on the band, its
  columns sharing the room down to their longest word and scrolling sideways past that. Its credit
  is in About (a Book library heading) and `THIRD_PARTY_NOTICES.md`. A rules plugin's `library` folder is not read for
  content (`yaml.content`), so a run passes it over, and `checkPack` reads it as a library instead (`FolderLibrary.shippedFaults`: a book that will not open, an entry with no heading or file, a file that cannot be read); library coverage reads only a root's own
  `library`, so the SRD is not held to it.
- **Reading the books.** `FolderLibrary` (`yaml.library`), the application's `LibrarySource`: for each root, every
  rules plugin's `library` folder, shipped, its licence told, then every `library/<book>` folder, the player's, whose
  `licence` is not believed; the names sorted, the first of an id kept. A book whose `index.json` is missing, cannot
  be read, or has no title or entries is told unopened with why; an entry whose path is not all words or whose file is
  not a plain name in its folder is left out. A title written as a folder name (`Project_Lamordia`, `fixture tome`)
  is set as words (`bookTitle`). `ListBooksService` lists the shipped books first, then the player's by title, then
  those that cannot be opened; `ReadSectionService` reads a section, unreadable where it is not there. The rulings are
  `FolderRulingsSource` over the same folders (`FolderLibrary.folders`).
- **The screen.** `Route.Library`, opened by the shelf's Book library, on a row of its own above the content folder's
  two (the Store's goes beside it on that row), Back returning to the shelf. On a desktop the open book: the books on
  the left page, each a folding row with its subtitle ("Rules, CC BY 4.0" or "Your book"), the open one's headings
  under a search of them, grouped by chapter, the match underlined and the count above; the section on the right page,
  its book and chapter in small caps, its heading in the display face, its text with its run-ins bold italic, and the
  rulings drawer below, "Rulings on this section (n)", "From your other books", each ruling a row that unfolds its
  text, read when first opened. Back sits at the right page's foot with its Esc keycap, named only through
  `LocalKeyNames`. On a tablet or a phone two steps: the books and headings, then the section, Headings and the
  platform's back going back to them, Back pinned at the foot leaving the library. Esc in the search puts it down
  first. The first 300 headings are listed, with how to find the rest, so the SRD's 1,785 do not all compose at once.
- **Differences from the old game, recorded.** The shipped books come before the player's (the old listed by title
  alone), as the mock draws. The way out reads Back, not Back to the game, since only the shelf opens the library
  until U11c's term marks do. The search is of headings, as the mock counts them.
- **Owed.** U11c's term marks in story text and the glossary, which open a section from a run (the Back then returns to
  the run). The library's phone forms are drawn, but a phone has no `books` root yet (4.4).

### U12. Parity sweep and the gate

- **Scope**: every reference screen mapped to its Kotlin screen in a table in this file; the black-box gate's `shown`
  comparison green; what is left listed (#240).
- **Owner gets**: the whole before and after set in one page.

### U12a: the parity table

Every reference screen and state (the pictures in `ui-reference/`, and the states no picture holds) beside the Kotlin screen that takes its place, from main at
b1fdf5e. Pictures are named without their `-desktop`, `-phone` or `-tablet` ending, under
`reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`. A status is one of:

- **at parity**: built and fed by the live game, or a generic screen every system uses; a difference recorded on purpose
  is named. "Dropped by decision" is at parity: the thing is left out on purpose, and the row says where that was decided.
- **waits on U10's live data**: built against the recordings in `testing/dnd-views`, but `DndView` does not give it yet,
  so the window does not show it. `DndView` gives `card`, `shop`, `creation`, `party`, `rest`, `roll`, `round`, `icon`,
  `clue` and `tally`; since #284 also `combat`, `cue`, `Roll.mine` and `Roll.setAside`, so no row waits on it now (S7).
- **owed**: planned, and the slice or track that owns it named.
- **missing**: a reference screen or state no open slice holds. Each was checked in the Kotlin code.

**Menu and setup**

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `01-menu`, the shelf | `ShelfScreen`, `Shelf`, `ShelfHolder` | U0, U1, R1, R3b | `shelf`, `shelf-tablet`, `shelf-phone-largest-text`, `shelf-plate-phone-largest-text`, `shelf-empty`, `shelf-dark` | at parity; one list by title, no "Shipped" heading (U1) |
| `02-menu-filter-empty` | `Shelf`'s filter | U1 | `shelf-filter`, `shelf-filter-empty` | at parity; the filter shows past five adventures (U1) |
| `27-menu-with-saves`: Continue, Load a game | `Shelf`, `ShelfHolder` | U3 | `shelf-saves` | at parity |
| The menu that could not be opened (code only) | `ShelfScreen`, `NoticeLine` with Try again | R3b | `shelf-failed` | at parity |
| `03-setup`, `52-setup-haunted-house` | `SetupScreen`, `Setup`, `SetupHolder` | U1, R2 | `setup`, `setup-tablet`, `setup-plain`, `setup-dark`, `setup-failed` | at parity, but an option shows its label only (next row) |
| `04-setup-variant-rules`, and each option's words | `Setup` | none yet | none | owed: the variant rules (basic-rules-2014:variant-rule/encumbrance, basic-rules-2014:variant-rule/skills-with-different-abilities) are D45's on the D&D track, and an option's words wait for 4.2's `detail` on `SettingsFor`; `DndSystem` offers Difficulty alone |
| Text size, A− and A+ | `TextSize`, the Menu's slider | U0, R4 | `type-sheet`, `sound` | at parity; kept across launches (U5) |
| The dark scheme | `Scheme` | U5, R1 | `shelf-dark`, `setup-dark`, `play-road-dark`, `saves-dark` | at parity |
| The busy overlay, "One moment…" (code only) | `Waiting` | R3a, R3b | `play-busy` | at parity |

**Making a hero** (live since U10a: `RecordedHeroBuiltTest` compares the seven u8b steps)

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `05-creation-ways-in` | `WaysIn`, `CreationStep` | U8c, R5 | `creation-ways-in` | at parity |
| `06-creation-question` | `WaysIn` | U8c, R5 | `creation-question`, `creation-answered` | at parity |
| `07-creation-ready-heroes` | `PickGroup`, `PickCard` | U8c, R5 | `creation-ready-heroes` | at parity |
| `08-creation-hero-details` | `ChoiceDetails` | U8c, R5 | `creation-hero-details` | at parity; details inline under the row, not a drawer (R5, question 3) |
| `30-build-species`, `31-build-*`, `32-build-point-buy` | `CreationStep`, `HeroCard`, `StepperRows`, `NameField`, `frame`'s `StepTrack` | U8c, S8, R5 | `build-species`, `build-class`, `build-background`, `build-abilities`, `build-point-buy`, `build-skills`, `build-name`, `build-name-typed`, `build-review` | at parity |
| `47-mid-creation`, the older creation flow | none | none | none | at parity: dropped by decision (one creation design, `ui-reference/README.md`; old saves need not load, owner 2026-12-08 and 2026-12-12) |

**The game screen**

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `09-game-scene`, `48-haunted-house` | `PlayScreen`, `Play`, `Page`, `Painting`, `StoryLines`, `ChoiceList`, `PlayHolder` | U2, R1, R3a | `play-road`, `play-road-tablet`, `play-road-phone-largest-text`, `play-road-dark`, `play-plate` | at parity; the haunted house is played to its ending in the window (`PlayedOnTheDesktopTest`) |
| The decision's prompt over its choices ("Choose a skill.", "You rest with 20 of 20 HP…", seen in `40`, `43`, `51`) | `Page.prompt`, `PlayScreen.prompt`, `table`'s `Prompt` | U12b | `level-up-skill`, `level-up-spell`, `short-rest`, `fight-*` | at parity (U12b); "Make your hero." not drawn over the build steps, the step standing in for it ("U12b in detail") |
| A chapter's title page, a plate over the page as a chapter opens, once a run (code only) | `ChapterOpenings`, `SeenChapters`, `ChapterPlate` | #292 | none (`ChapterPlateTest`) | at parity |
| `10-game-menu`, and the bar's summary of the hero | the bar (`GameBar`, `MenuItems`, `Vitals`), the Menu folio | U3 (C1, C2), R3a, R4 | `bar-menu`, `bar-more-phone`, `drawer` | at parity; its Dice item is the dice skins row |
| `16-save-game` | Save, Ctrl+S, "✓ Saved" | U3 | `play-saved` | at parity |
| Load game, Restart adventure, Undo last choice, Main menu (the game menu's) | `MenuItems`, `Confirmation` | U3 (C2), R3a | `saves-from-a-run`, `play-restart`, `play-undone`, `play-leave` | at parity |
| `17-ends-early-confirm` | `Confirmation` | U2, R4 | `play-ends-early` | at parity; Keep playing is the answer Esc takes (R4) |
| `15-rest`, `50-camp` | the bar's Rest, `Camp` | S10, R3a, seam shields | `camp`, `bar-camp`, `bar-no-rest`, `seam-camp` | at parity; the companions' camp sheets wait on D43 (`RecordedMomentsAwaitedTest`) |
| `43-rest-in-progress` | the short rest's decisions on the page, its prompt over them | S10, R3a, U12b | `short-rest` | at parity |
| The camp's "Rested" summary, what each member got back (code only) | none: lines say "finishes a short rest" and "regains N HP" | the D&D track | none | owed: the D&D track (the owner, 2026-12-18), a typed finding for it: `DndView` passes on each `Rested(actor, rest, maxHp, spent)`, then the UI draws it; the camp's cards say beforehand what each rest would come to (seam shields), nothing after |
| `40-level-up`, `51-level-up-after-fight` | `LevelUp`, `PickDetails` | U8d, R5 | `level-up-skill`, `level-up-spell`, `level-up-details` | at parity (live, `RecordedMomentsTest`) |
| `49-after-level-up`: "Level up!" and who reaches which level, set apart over the result | none | R5 | none | owed: the D&D track, with its level-up sound (the owner, 2026-12-18; R5's ledger, "a level-up's party summary and 'reaches level 2' line", blocked on rules work) |
| `41-shop` | `Stall`, `ShopTab`, the toast after a trade | U8d, R4, seam shields | `shop`, `shop-sell`, `seam-trade` | at parity (live, Tam's stall before and after buying) |
| The treasure and spoils cards (code only) | `MomentCard` | U8d | `moment-treasure`, `moment-spoils` | at parity (live) |
| `42-loaded-save-warning` | the changed save told once on the page | O17 (`engine-slices.md`, "Plugins a save was played with (O17)") | `play-plugin-changed`, `play-plugin-missing` | at parity |
| An adventure or save that cannot be opened, a save or autosave that failed | `NoticeLine` | U4, R3a, R3b | `play-refused`, `play-refused-details`, `play-failed`, `play-autosave-failed`, `play-unloaded` | at parity; the notice is the screen's own, not dismissed by a click (U4) |
| Number keys and shortcuts, non-Latin layouts, Ctrl off a Mac | `NumberKeys`, `barKeys`, `Shortcuts` | U2, R2, R3a | none (key tests) | at parity |
| A shortcut named beside its control, as Ctrl off a Mac and ⌘ on one: the Journal button's "Journal (Ctrl+J)", ⌘S beside Save game | `KeyNames`, `BookButton`, `KeyTip` | #292 | none (`ShortcutLabelsTest`) | at parity on desktop; none on Android |

**Drawers and panels**

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `11-character-sheet` | `SheetDrawer`, `SheetSection`, `ListedRow` | U8b, R4, seam shields | `sheet-camp`, `sheet-fight`, `sheet-gear`, `seam-sheet`, `seam-shields`, `play-party` | at parity (live); Hit Points first, decided (seam shields); rows not played yet wait on D43 |
| The sheet's Print or save as PDF, Fill official sheet | none | U11 | `print-desktop`, `print-phone`, `print-official-desktop`, `print-official-phone`, `print-failed-desktop`, `print-page-1`, `print-page-2` | built, differences recorded in "U11 printing in detail" |
| `12-journal`, `12-journal-story-mid-fight` | `JournalDrawer`, Story | U4, R4, seam shields | `journal-story`, `journal-long`, `seam-story` | at parity |
| `12-journal-leads` | `JournalDrawer`, Leads | U4 | `journal-leads` | at parity |
| `12-journal-rolls` | `RollList` | U8b, R4, seam shields | `journal-rolls`, `seam-rolls` | at parity (live: the first 13 lists of `rolls.json` compared) |
| The fight's result ticker and its "Why?" fold of the latest rolls (code only) | the page's lines and the journal's Rolls tab | none | `journal-rolls` | at parity: dropped by decision (the owner, 2026-12-18: the journal's Rolls tab replaces them) |
| The journal's About fold: the game, each plugin's attribution (the SRD's CC BY 4.0 line) and its art credits | `About`, the run's content's credit first (`Session.credits`) | U12b | `about-credits`, `about-licences`, `drawer` | at parity (U12b); in the Menu's About during a run, none off a run ("U12b in detail") |
| `13-sound-panel` | `SoundPanel`, the Menu's Sound & text | U5, R4 | `sound`, `sound-dark` | at parity; the narrator's voice dropped by decision 11 |
| Narration: recorded clips, and a voice model where none is recorded | `Accompaniment`, clips only | U5 | none | at parity: on-device narration dropped by decision 11; the clips made ahead by the Kotlin narration tool, `./gradlew :reroll-tools:cli:narrate` |
| Ambience, music, the page, victory and defeat sounds | `Accompaniment`, `Soundscape`, `Mood`, `Sting` | U5 | none | at parity |
| The rest and shop stings, the coins of a card and a trade, and a fight's music (the level-up's is `49`'s) | `Sting.Rest`, `Sting.Shop`, `Sting.Coins`, `Mood.Combat` | U12c | none | at parity; a fight's music plays live since `DndView.combat` (#284), as `Accompaniment` plays it while the session has a fight; the level-up sting waits with `49` ("U12c in detail") |
| `14-dice-panel`, the dice skins | none | U9c | none | at parity: dropped by decision (U9c, "No dice skins"; confirmed by the owner, 2026-12-18: one die, in wax and gilt) |

**Fights on the board** (live since #284: `DndView` gives `combat`, `cue` and the die's fields; signed off in its S7)

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `19-art-plate` | `FirstSight` | U9d | `first-sight` | at parity (live, #284 S5 at 2c628375: each foe's picture and kind as recorded, `RecordedFightAwaitedTest`'s first-turn tokens) |
| `20-before-fight`: Alert's swap beside the map | the board with the page's choices | U9a, U9b | `fight-map` | at parity (live, #284 S2 at 2c628375, the map since S6a at b4a069d1: `RecordedFightTest`'s `combat-begun`); Alert's swap is offered before the first turn (`RecordedCuesTest`'s `combat-begun` waits on it), its rows on the sheets wait on D43 (`RecordedMomentsAwaitedTest`) |
| `21-fight-start` | `Fight`, `FightBoard`, `TurnOrder`, `Legend`, `table`'s `Battlefield`, `TurnHead` | U9a, U9b to U9b-5 | `fight-map`, `fight-chief`, `fight-warband`, `fight-zoomed`, `fight-fitted`, `fight-lit`, `fight-map-alone`, `fight-sheet-raised` | at parity (live, #284 S2 at 2c628375 and S0/S3 at 35b8476c: `RecordedFightTest`'s ten u8a boards whole since S6a at b4a069d1; played in the window by `PlayedOnTheDesktopTest`, S7); `fight-lit` waits on Light (#363) |
| `22-fight-moved` | the route, its cost and the walk | U9b, U9b-5, U9d-3 | `fight-moving`, `fight-route`, `fight-walked`, `fight-walk-cost`, `fight-risky-route`, `cue-walk-still` | at parity (live, #284 S6a at b4a069d1: `RecordedFightTest`'s `combat-moving` and `combat-walked`, `WalksTest`; the walk's route since R4 at a7beb595, `RecordedCuesTest`) |
| `23-fight-token-menu` | a fighter picked narrows the actions (`AimedAt`) | U9b-2 | `fight-picked`, `fight-picking`, `fight-chief-picked`, `fight-map-tapped`, `fight-out-of-reach`, `fight-no-attack-left` | at parity (live, #284 S3 at 35b8476c: `RecordedFightTest`'s `combat-picking` and `combat-picked`, `AimsTest`; a click on the chief's token in the window narrows the turn, `PlayedOnTheDesktopTest`, S7); the menu on the token replaced by the panel (U9b-2) |
| `24-fight-foe-clicked` and the die | `PickBar`, `ThrownDice`, `D20` | U9b-3, U9c | `fight-aiming`, `fight-cursor`, `dice-thrown`, `dice-highest`, `dice-lowest`, `dice-advantage`, `dice-still` | at parity (live, #284 S3 at 35b8476c for the pick bar, `combat-aiming`; `Roll.mine` S1 at 2c628375, `RecordedFightTest` over `rolls.json`; `Roll.setAside` R3 at 7074f03a, `ThrownSetAsideTest`'s roll the rules make with Advantage and the window's dagger thrown with Disadvantage in `PlayedOnTheDesktopTest`, S7); the throw by hand dropped (U9c) |
| `26-fight-narrow` | the phone's sheet of actions and Map | U9b-2, U9b-5 | `fight-*-phone`, `fight-cursor-zoomed` | at parity: the same `Combat` as the desktop's, live since #284 (rows above), drawn for a phone by `ui-compose` alone |
| `44-mid-combat` on the bare grid | `FightBoard` | U9a | `fight-bare-grid` | at parity (#284 S2 at 2c628375: a fight with no map is a bare grid, `GroundsTest`); every shipped fight has a map, so none shows it live |
| `45-death-saves`, `45b-dying-on-the-board` | the dying ring, the death save's die | U9c, U9d-3 | `fight-dying` | at parity (live, #284 S2 at 2c628375 for `dying`, `FightsTest`; the death save thrown as the hero's, S1, `ThrownTest`; `RecordedCuesTest`'s `combat-dying` from seed bot-6 to its first difference, D30l2); a Death Saving Throw with Advantage shows one die, owed on #238 |
| `46-reaction`, `46b-reaction-on-the-board` | a reaction's options in the panel, as any decision's | U9b | none: no recording holds a reaction | at parity (#391 D-a at f59a107e: the Shield offer marks attacker and target, `StrikeMarksTest`, `ReactionChoicesTest`) |
| The cues: walks, blows, spells, heals, the fall, the start and end, legendary and lair actions | `Cues`, `CuesPlaying` | U9d to U9d-3 | `cue-*`, `fight-gained` | at parity (live, #284 S4 at 759960c7: `RecordedCuesTest`'s u8a, u8d and bot-6 cues, `CuesTest`; routes since R4 at a7beb595; the others' turns played in the window, `PlayedOnTheDesktopTest`, S7); legendary and lair actions owed on #362, a blow's dice on #238 |
| The fog | `Fog`, `Sight` | U9d-4 | `fight-fog` | at parity (live, #284 S2 at 2c628375 for squares ever seen, `fog.seen` since S6a at b4a069d1, `RecordedFightTest`) |
| Lasting areas, a dim or dark map, the arrow and bolt in flight, the made heal, spell and miss sounds | none | U9d | none | owed: the rest of U9d ("U9d-4 in detail"); the sounds only if the owner wants them |
| "More choices (n)" folding a fight's long list, and the turn's actions in tabs (code only, `21`) | the panel lists every action, numbered | U9b | `fight-map` | at parity, superseded by decision 13 |

**Saves and endings**

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| `28-load-screen`, the damaged save, the Current mark | `SavesScreen`, `Saves`, `SavesHolder` | U3, R2, R3b | `saves`, `saves-delete`, `saves-empty`, `saves-current`, `saves-earlier-autosave`, `saves-failed`, `saves-dark` | at parity |
| `39-load-screen-golden`, a golden save | none | none | none | at parity: dropped by decision (saves are a clean break) |
| `33-ending` and its tally | `Closing`, the tally | U2, R1, U10b | `play-ending`, `ending-tally` | at parity |
| A defeat (not captured) | `Closing` | U2 | `play-death` | at parity |
| A dead end (not captured) | `Closing` | U2 | none | at parity; no shipped scene dead-ends |
| "Adventure complete" with no scene | none | U2 | none | at parity: dropped by decision (a story that ends stands in a scene, "U2 in detail") |

**Books and content**

| Reference screen | Kotlin | Slice | Pictures | Status |
|---|---|---|---|---|
| The book library, a book's search and its sections (`library.e2e.ts`) | `Library`, `Headings`, `FolderLibrary`, the SRD 5.2.1's library shipped | U11b | `library-desktop`, `library-phone`, `library-section-phone`, `library-table-phone`, `library-failed-desktop`, `library-failed-phone`, `shelf-library-desktop`, `shelf-library-phone` | at parity, with the differences in "U11b in detail" |
| The rulings beside a section (`library.e2e.ts`) | `Rulings`, `RulingsDrawer`, `FolderRulingsSource`, under the section | U11b | `library-desktop`, `rulings-drawer-desktop`, `rulings-drawer-phone` | at parity |
| The scene's read-aloud boxes from the books it links (#276 B7) | `FromTheBookButton`, `FromTheBookDrawer`, `PlayHolder` reading `ReadSection.readAloud` once per scene's `Session.sections`, never `read` nor a section's heading | B7 | `from-the-book-button-desktop`, `from-the-book-button-phone`, `from-the-book-desktop`, `from-the-book-phone` | new: a quiet From the book button under the scene's lines, only where a box is marked and some box adds to the scene's own words, spacing and quote marks aside (`readAloudBeyond`, #416); the drawer heads one box by the scene's name and several by number, Esc closes it |
| A term explained in the text and in a fight, opening its section (`glossary.e2e.ts`) | none | U11 | none | owed: U11 |
| The Store: stores added, listed, removed, a token kept (`store.e2e.ts`) | `Store` (U11 Store) | U11 | `store-*` | built; installing a package owed ("U11 Store in detail") |
| Open content folder, Install from a zip | none | U11a | `shelf-folder`, `shelf-folder-empty`, `shelf-folder-installed`, `shelf-folder-refused`, `shelf-folder-saves` | at parity, differences recorded in "U11a in detail" |
| A book adventure played | listed and refused as it opens | Content roots | `shelf-books-linked` | owed: the `worlds` kind and the D&D effects behind it (the D&D track, "U10. D&D in the window") |

The black-box gate's `shown` comparison is U12's other half. New in Kotlin, with no reference screen: the
update offer (U6, `update-*`) and the notice that `books` is a link (`shelf-books-linked`).

**Counts.** 71 rows: 58 at parity (7 of them with something dropped by decision; #284 S7 flipped the 12 that waited
on U10's live data), 11 owed, 2 missing (U11a brought the content folder to parity, U12b the decision's prompt and the content's credits).

**What is left:**

- ~~`DndView.combat`, `cue`, and `Roll.mine` and `setAside`, so the 12 fight rows reach the window; then each fight
  row checked live~~: built by #284, signed off in its S7 ("U10c in detail").
- The black-box gate's `shown` comparison green: U10b's table, Favored Enemy, companion tactics, Light, Ready and Shove,
  Unarmored Defense and the rest on the D&D track.
- The companions' sheets and spells between choices (D43) that `RecordedMomentsAwaitedTest` waits on.
- The variant rules (D45) and an option's words on the setup.
- U11: library, rulings, glossary, store, print and the official sheet; U11a's content folder is built.
- The `worlds` kind, so a book adventure plays.
- The rest of U9d.
- ~~`DndView.combat`, so a fight's music is heard live~~: `DndView.combat` is built (#284).
- The D&D track: `DndView` passing on each `Rested`, so the camp tells what a rest brought back; and "Level up!" set
  apart, with who reached which level and its sound (R5's ledger).
- A chapter's title page and a shortcut named beside its control are built.
- ~~A Kotlin narration tool writing Ogg Opus (decision 11)~~: built (below).

### The narration tool in detail

`./gradlew :reroll-tools:cli:narrate --args="<adventure> [--voice=af_heart|bm_george|bf_emma] [--root=<folder>] [--out=<folder>]"` (`reroll-tools/cli`,
package `tools.narration`; decision 11, #240). It reads each text a scene can show, its own
and each variant's, once, and writes it as Ogg Opus to `narration/<voice>/<hash of the text>.ogg` in the adventure's
folder, the name the game looks a reading up by (`yaml.adventure`'s `presentationOf`), listing it in
`narration/index.yaml` with its scene, voice, length and the model that read it (#321). A text met again is skipped, a changed one read again and its
old clip removed, other voices' clips and the shipped `.mp3`s left alone. It finds
the adventure under `plugins/adventures` or `books/adventures`, so a book's run from the main checkout.

- **Where it reads and writes** (#393): Gradle runs the tool in the repository root, so by default it reads that
  root's adventures and writes into them. `--root=<folder>` reads the adventures under another folder's `plugins/`
  and `books/`; `--out=<folder>` writes the clips and the index to `<folder>/<adventure>/` instead of the adventure's
  `narration/`, starting from the index found there, so a parity check or a trial run leaves `plugins/` and `books/`
  untouched. A relative folder is taken from the repository root. `NarrationTest` holds a run with both to the same
  texts and index as a run in place, with every file outside the out folder unchanged.

- **The voice port** (`SpeechSynthesizer`): one piece of text in one voice, as mono samples at 24,000 a second.
  `KokoroSynthesizer` is Kokoro-82M's ONNX build on the CPU through ONNX Runtime, from a pinned revision and
  hashes, downloaded once into `~/.cache/re-roll/kokoro` and checked against its
  hash before each use; espeak-ng turns the words into phonemes; ffmpeg's libopus encodes. All three run on macOS,
  Windows and Linux; no system voice is used.
- **How it reads** (`ReadAloud.kt`): game shorthand
  said as words ("2d6", "DC", "30 ft."), a paragraph at a time, short sentences read together, the first piece kept
  under 100 characters, each piece trimmed of the voice's own silence and faded at the cuts, then paused 0.35 s
  after a sentence and 0.7 s after a paragraph. kokoro-js's own sentence splitter and its text normalisation
  (titles, times, years, money, initials) are ported too (`Sentences.kt`, `normalisedText`), and held to what
  kokoro-js 1.2.1 makes of a set of hard cases (`KokoroTextTest`).
- **The clips U5 converted once**: the shipped adventures' Ogg clips sit beside the `.mp3`s their index lists. Run on
  them, the tool lists each `.ogg` with its `.mp3`'s length and reads nothing (`ShippedNarrationTest`). An `.mp3`
  listed with no `.ogg` beside it is read like any new text, and once a text changes, the unlisted `.ogg` made of
  its old words is removed with the other stale clips while the `.mp3` stays (`NarrationTest`).

espeak-ng drops the last letter of what it reads from stdin with no line end ("roses" read as "rose"), so `espeak`
ends its input with one.

Deliberate differences: a piece longer than Kokoro's 510 tokens is read in parts; espeak-ng is the system's program,
so a word can differ where its versions do; and a clip made again sounds like, but is not sample for sample, the
shipped one, nor quite as long: each piece's length differs by whole 25 ms steps, up to about 0.2 s a clip, because
the ONNX Runtime's version does.

Owed: nothing for #240. espeak-ng and ffmpeg are programs the person installs (`brew`, `apt`, `winget`); bundling
them, or phonemes and Opus in Kotlin, would spare that.

### U12b in detail

Two of U12a's rows owed to U12b, brought to parity: the decision's prompt over its choices, and the credit the content asks
to be given, in About. The owner approved it on 2026-12-18.

- **The prompt.** `Page.prompt` is what the decision waited on asks (`Session.pending`'s `prompt`), except where
  something else on the page says it: none for the scene's own decision, whose prompt is the scene's text, and none
  where a card or a stall stands in for it (since #312 lane65: a card of the decision's own, such as a find, not one
  telling of the party after a rest or a level, and none for a level's choice whose intro says what it asks). The UI
  compares the prompt with `Session.scene` and reads no option id.
  `PlayScreen.prompt` holds it back while the board plays the cues of the last answer, so "Round 1: …'s turn (8 HP)."
  never runs ahead of the board. `table`'s `Prompt` draws it in the page's accent ink (`titleSmall`), as plain text a
  screen reader reads, directly over the choices: above a level's picks, above the story's choices, and in
  a fight above the actions, under the pick bar, the turn's head and the legend, on a desktop's panel and a phone's
  sheet alike.
- **Where the prompt is drawn** (the shipped goblin ambush, plugins root, normal). The page draws the prompt unless
  it is the scene's text or a card or a stall is shown, and hides it with the choices while the board settles. Over
  the recorded moments it draws "Choose your character.", "Make your hero.",
  "Round 1: Corin Vale's turn (8 HP).", "Where does Corin Vale move?", "Where does Corin Vale aim Sleep?", "Magic
  Missile: choose where each of 3 goes (1 of 3).", "Alert: swap Initiative with an ally?", "Choose a skill.", "Choose a
  spell.", "You rest with 14 of 14 HP and 2 Hit Dice left." and "Change your gear. You are attuned to 0 of 3 items.";
  a scene's decision, a find and Tam's stall draw none.
- **The recordings.** Each file of `testing/dnd-views/goblin-ambush` gains the decision's `prompt`, one line after its
  `actor`, every other line as it was. A recorder played each moment again from the seed and inputs
  its slice recorded it with, took the first view whose decision id and options are
  the recorded ones, and wrote its prompt. `RecordedView.decision.prompt` reads it, and the test walks ask it: the
  fight's turn, the move's question, a level's choice, the short rest, a find and the stall. A walk's stop asks the
  scene's words unless it says otherwise, as a scene's own decision does, so every page of the old road draws no prompt.
- **The credits.** `ManifestReader` keeps a manifest's `attribution` (`ManifestRead.Written`, `Catalog.Plugin`). The
  reader of a plugin's `assets/credits.json` moves from `yaml.check` to `yaml.art` (`Credits`, one reader for the check
  and the run) and keeps each credit (`Credits.Credit`, its licence a `Credits.Licence`, each with the words About uses).
  It reads the file as a list of credits, each a bare file name, a title, an author, a source
  address and a licence (CC0-1.0, CC-BY-3.0, CC-BY-4.0 or PD), and the changes, if any; nothing else. `creditsOf`
  (`yaml.content`) gives, plugin by plugin in the order the run loads them, the attribution, then a line for each
  credit, `“title” by author (CC BY 3.0), source; changes`, the licence's dashes as spaces and PD as "public domain".
  `Content.Read.credits` carries them, worked out the first time they are asked for; `installed` hands them to the
  `BoundTable` (a new optional `credits`), and `Session.credits` (defaulted to none) gives them. The play screen puts
  them on its `Page` and on the bar (`GameBar.credits`), and the Menu's About draws them under "Adventure and rules",
  after the game's own line and before the fonts. Off a run About
  gives none. The shipped goblin ambush gives the SRD's
  attribution, then its nine pictures' credits (`ShippedCreditsTest`).
- **Deliberate differences**:
  - **No "Make your hero." over the build steps.** The
    step stands in place of the headings and the lines (R5), with its own heading and the steps along the bar. The ways
    in still draw their own prompt, "Choose your character.", as before.
  - **The prompt and the turn's head both name whose turn it is** on the board. The prompt is drawn, since "Where does … move?", "… is dying." and the Heroic
    Inspiration question say what the turn's head does not. Owner question 1.
  - **The fight's prompts name the hero by id** ("Round 1: player's turn (8 HP)."), since the engine has not yet named
    the hero in its prompts (`dnd-slices.md`, "Prompts naming the hero"). In the window a fight is still the page's
    plain choices, so this shows there now.
  - **Credits that cannot be read lose only their own plugin's lines.**
  - **About is in the Menu**, so it is reached off a run too, and gives no content's credit there.
  - About keeps the game's own sentence, not the rule system's words.
- **Tests.** Unit: `PagePromptTest` (a system's decision asked; a scene's, a find's and a stall's not; a fight's turn
  held while the cues play and asked after), `ManifestKeptTest` (an attribution kept, none where none is written, an
  edition still let go), `PluginCreditsTest` (attributions then credits in load order, each licence's words and the
  changes, credits that break the rules giving none, a good one beside a bad one included, credits that cannot be read
  giving none and leaving the attributions). Compose: `PromptOnThePageTest` (asked once over a level's picks on a
  desktop, the short rest on a phone, a fight's turn on a desktop's panel and a phone's sheet; not while the cues play),
  `AboutContentTest` (each line once under its heading during a run, no heading for a run whose content asks none or
  off a run). Live: `RecordedPromptsTest` (the scene's decision asks the scene's words, so the page draws nothing
  twice; the level, rest and gear prompts as recorded), `ShippedCreditsTest`. Pictures: `about-credits` at both sizes
  (made-up credits), and the play pictures that now show a prompt (`level-up-*`, `short-rest`, the fight pictures).
- **Mutations planted** (each caught by the test named): the scene comparison dropped (`PagePromptTest`); the card or
  the stall left out of the exception (the find's and the stall's rows); the hold while the cues play dropped (both
  hold tests); the prompt left off a level's picks or a fight's actions (`PromptOnThePageTest`); the attribution after
  the credits (`PluginCreditsTest`); a licence's words or the changes dropped (its table); a broken file losing the
  attribution too (both rows); the attribution not kept (`ManifestKeptTest`); `installed` not handing the credits on
  (`ShippedCreditsTest`); the Menu handing About none (`AboutContentTest`).
- **Owed**: nothing for these two rows. The hero named in the engine's prompts stays with the D&D track.
- **Owner questions**:
  1. On the board, the prompt under the turn's head repeats whose turn it is: keep both (built, recommended: the
     prompt says what the head does not when the hero moves, is dying or may reroll), or draw no prompt for a turn
     whose head is shown.
  2. While a hero is built step by step: no "Make your hero." (built, recommended: the step's heading and the bar's
     steps say it), or the line over each step.
  3. The heading over the content's credit in About: "Adventure and rules" (built), or none.

### U12c in detail

Built on `claude/kotlin-moment-sounds`: the moments' sounds U5 left owed, and a fight's music.

- **When each sound plays** (`Sting.between`, now a list, since a stall sounds with its page):
  - **The page, the ending, the defeat and the dice** as before, one of them at most.
  - **A rest** (`rest`, Kenney's jingles_PIZZI13): an answer given since the session before is one of the rests the
    scene offered.
  - **A stall opened** (`shop`, handleCoins2): the session after shows a stall and the one before did not. On a new
    page it sounds beside the page.
  - **Coins** (`coins`, handleCoins): a card come above the choices that was not there before, any card; or an answer since the session before that trades one of the stall's wares. Leaving the stall
    rings nothing. Both at once ring once.
  - None for a run just begun, started again or taken up from a save, as before.
- **The fight's music** (`Mood.Combat`, Kevin MacLeod's "Five Armies"): `Mood.of(ambience, fighting, ended)`, none once
  the story has ended, else the fight's while `Session.combat` is there, over any place's mood, else the place's. It
  crossfades over the same 2 s as the others, on the Music bus at its 0.3, ducked under a reading, and starts from its
  beginning each fight.
- **Buses and levels**: the stings on the Effects bus at 0.5; the coins on the Effects bus at 0.315
  (0.15 by 3 by 0.7), so they are softer than a page. `Sting.gain` holds each. The Effects
  switch keeps every sting unasked, the Music switch the fight's music; neither changes the game, a save or input.
- **Files and licences** (already Ogg Opus, so nothing re-encoded): `rest.ogg`
  (jingles_PIZZI13 from Music Jingles), `shop.ogg` (handleCoins2) and `coins.ogg` (handleCoins) from RPG Audio, all
  Kenney's, CC0 1.0; `music-combat.ogg`, "Five Armies" by Kevin MacLeod (incompetech.com), CC BY 4.0, the first 100
  seconds, loudness-normalised and faded in and out. Credited in the UI's `credits.json`, in About (a line for "Five
  Armies"; Music Jingles and RPG Audio were credited already) and in `THIRD_PARTY_NOTICES.md`.
- **On purpose**:
  - **A rest sounds as it is taken**, not once its own questions (a short rest's Hit Dice) are answered: the camp
    closes as the rest is taken, the rest's questions on the page.
  - **The coins of a card ring as the answer is shown**, as U9d-2's page and Victory do.
  - **A trade's coins ring as the answer is shown**, not as the button is pressed, read from the session's answers so
    a key and a press ring alike.
- **Typed findings**:
  - **A fight's music plays live only once `DndView.combat` exists** (the D&D track): a real game has no `Combat` until
    then, so it is heard in tests, through the recorded fight on the road, and not yet in the window.
  - **The level-up sting is owed** to the D&D track's "Level up!" moment: a session tells no level reached yet, so
    there is nothing to sound it on. Its file (`level-up.ogg`, jingles_PIZZI02) waits with it.
- **Tests**: `StingTest` (+7: a rest, a stall at the camp and on a new page, a ware bought, leaving, a card come and a
  card still shown; the old ones now lists), `MoodTest` (+3: the fight's music wherever the fight is, none once a
  fight ended the story, every mood's music shipped and credited), `MomentSoundsTest` (new, 7: which of the game's
  sounds is asked for with the fight on the page and after it, with Music off, a rest with Effects on and off, a ware
  bought, and the coins' level against a page's). The walk fixture keeps the answer a step was taken by
  (`Walk.answered`). Pictures: `drawer-desktop`, About's new credit line.
- **Validation** (an independent validator, 22 planted defects): one fidelity gap fixed, **the place is brought down
  under a fight** (at the ambience's ducked share, as under a reading; the music is not, so the fight's own music is
  heard at its level). Tests added for the six defects that lived: `AccompanimentTest` (+3: the place under a fight,
  the music under a reading, the fight's music not brought down under the fight), `StingTest` (+3: a rest that leads
  on to a scene with none, a ware bought as a card comes ringing once, a rest answered before the session before not
  heard again, the last over a session whose inputs grow as a real one's), `MomentSoundsTest` (+3: no music once the
  story has ended, the fight's music fading in, a rest at a page's level) and `DrawerTest` (+1: About credits every
  sound in `credits.json` whose licence asks for a credit).

### The restyle: option A (decisions 16 to 18)

The owner approved the look of `ui-mocks/` (decision 16, 2026-12-09): the Player's Handbook designed for Compose, with
leather, gilt, vellum and wax seals, its depth coming from material and light. `ui-mocks/ART-DIRECTION.md` is the
standard and `ui-mocks/FACTS.md` the facts every screen agrees with. Today's screens (U0 to U8d) do what they must, but
in U0's look. The restyle redraws them in slices, each building the mocks it names. It keeps every intent, every
accessible name, the keyboard and touch rules (48dp targets, focus rings) and each screen's state and holder. Where a
mock moves a control or changes how a screen behaves, the slice that builds it says so and changes the tests that pin
the old behaviour in the same commit. Fights and the map are U9's, built straight in the new look (decision 17), so no
R slice touches them.

| Slice | Mocks it builds | Composables it changes |
|---|---|---|
| **R1** The tokens, the theme, the shared parts, the shelf, the game page and the ending | `a-shelf`, `a-shelf-phone`, `a-play`, `a-play-night`, `a-play-phone`, `a-play-phone-scrolled`, `a-ending` (with the tally) | `look` (`Scheme`, `bookType`, `BookTheme`, `Sizes`, `ButtonLook`, `BookButton`, `BookCard`, `Heading`, `Subheading`, `paper`, and new `Book`, `Seal`, `Divider`, `Plate`, `Medallion`, `Glyph`, `focusRing`), `frame` (`TopBar`, `Drawer` as a folio, `Confirmation` as a letter), `shelf` (`Shelf`), `table` (`Play`, `ChoiceList`, `StoryLines`, `Painting`, `LeftPage`, `Page`, `Closing`) |
| **R2** Setup, saves and the update | `a-setup`, `a-saves`, `a-saves-delete`, `a-update` | `shelf` (`Setup`), `saves` (`Saves`), `update` (`UpdateOffer`); tiles with corner seals (§5.3), the switch rows (§5.7), save rows as picture tiles (§5.18), a destructive button (§5.1) |
| **R3** The bar's three states and the phone's bottom bar | the bars of every mock (§5.14) | `frame` (`Frame`, `TopBar`), `table` (`Play`): A−, A+, Sound and About behind Menu; Party, Journal and Save on the game bar; Rest; the vitals pill with its medallion; the phone's Story, Party, Journal and More. Split in two: R3a, the bar, Rest, Undo and the game page's failures ("R3a in detail"), and R3b, the shelf's errors and the saves' labels |
| **R4** The drawers and letters | `a-sheet`, `a-journal`, `a-journal-rolls`, `a-sound`, `a-rest`, `a-confirm`, `a-shop` | `sheet` (`SheetDrawer`, `SheetSection`, `ListedRow`, `RollList`), `table` (`JournalDrawer`), `frame` (`SoundPanel`, `About`), `moment` (`Stall`, `ShopTab`, `MomentCard`); ribbon tabs (§5.9), the stat strip's cartouches and shields (§5.5), sliders and switches (§5.7, §5.8), the roll row (§5.17) |
| **R5** Making a hero and levelling up | `a-ways-in`, `a-question`, `a-ready-heroes`, `a-species`, `a-class`, `a-class-phone`, `a-abilities`, `a-skills`, `a-review`, `a-level-up` | `creation` (`CreationStep`, `WaysIn`, `PickCard`, `PickGroup`, `StepperRows`, `HeroCard`, `StepsAlong` (now `frame`'s `StepTrack`), `ChoiceDetails`), `moment` (`LevelUp`, `PickDetails`); the step track in the bar (§5.14), tiles with the selected foil (§5.3), steppers (§5.6), inline details (§5.3) |
| U9 | `a-fight`, `a-fight-target`, `a-death-saves`, `a-fight-phone` | built in the new look from the start |

**Owner's questions** (each to be answered before the slice that needs it):

- **R3: the bar.** The mocks put A−, A+, Sound and About behind one Menu, and Party, Journal and Save on the game's bar
  in place of the page's buttons. That changes the keyboard's order (`FocusTest` pins today's) and where a player
  finds each control. The recommendation is to take the mocks as drawn. **Answered** (the owner, 2026-12-11, "Yes, all
  three"): as drawn. Built with R3a.
- **R3: Rest on the bar.** The mocks give the bar a Rest button, enabled at camp and disabled in a fight. The seam has
  no rest of its own: the game rests through a scene's choices. Either the seam grows one (`Session` saying which
  choice rests and why none can), or the bar has no Rest and resting stays a choice. The recommendation is the
  second until the D&D track offers a rest decision. Since then S10 gave `Session.rests`. **Answered** (the owner,
  2026-12-11): add Rest, over `Session.rests`. Built with R3a.
- **The phone's page.** §6.4 has one page that scrolls whole, so the painting goes away and the choices come into
  reach. U2b chose the opposite: the choices stay in view and the lines scroll above them, so a fight's actions are
  never below the fold (`on a phone every choice of a fight is in view with nothing scrolled`). R1 keeps U2b's,
  restyled, and the scrolled mock is the same page. The recommendation is to keep U2b's for fights (U9 draws them on
  the map anyway) and decide for story scenes with R3. **Answered** (the owner, 2026-12-11): the choices stay in view
  on every page, the lines scrolling above them, story scenes as fights. Built with R3a.
- **Number keys past nine** (decision 18, C). Built with R2 ("R2 in detail"): 0, − and = pick the tenth to twelfth
  everywhere a seal shows, and the arrows move between tiles and rows with Return taking the one focused.

### R1 in detail

R1 builds option A's tokens, theme and shared parts, and draws the shelf, the game page and the ending with them.
Every intent, accessible name, Tab stop and keyboard path stays as it was; the bar keeps A−, A+, Sound and About (R3
moves them), and the page keeps Party, Journal, Save and Restart beside its running head (and Menu after Journal since
gap C1).

- **Tokens** (`look`). `Scheme` holds ART-DIRECTION §2.1 and §2.2 exactly, by day and by night: the page and its lit
  centre, its deep edge and the gutter, panel, vellum and band, ink, muted and label, the accent and the fill with its
  pressed and lit edges, the wash a plain button presses to, success, the edges, the two focus colours, gilt, brass,
  wax, leather and the cover's, the table and the shade. The old `pressed`, `accentPressed`, `leatherGold`, `age` and
  `sheen` are gone, their readers moved to `band` and `gold`. `bookType` sets §2.3's roles: Display (Nodesto, 40/44,
  32/36 on a phone), Title 28/32, Heading 20/24, Story 19/30 (17/26 on a phone), Body 17/24, Event and Meta, Label and
  the button's caps at 15 with 0.06em. `Sizes` adds §2.4's spacing, the bar's 60 (52 on a phone), the book's margins,
  the moulding, seal, medallion, fleuron and choice heights, the shadows' 3 and 24. Shapes are 4dp, pills round.
- **Parts.** `BookButton` is a pill: Filled (the fill, its lit edge on focus), Plain (a 1.5dp label-coloured outline,
  the wash when pressed) and Leather. `focusRing` draws §2.7's 2dp ring 2dp outside any control, ink on paper and the
  light gold on leather, so it shows on every ground (`ContrastTest` checks it against the page, its deep edge, a
  panel and the leather). `BookCard` is a slip of vellum lifted 3dp, flat when pressed, its edge the accent when
  chosen. `Book` is the open book on its table: the cover, the tooled line, two lit pages, the gutter's fold and the
  gilt fore-edge. `Plate` is a painting's gilt moulding, `Seal` a number key's wax, `Divider` the fleuron rule,
  `Medallion` a party member's initial in brass, `Glyph` the two drawn icons R1 needs (the check and the fleuron),
  ported from `ui-mocks/source/icons.svg` as vectors. `Display` heads a page; `Heading` and `Subheading` stay.
- **Frame.** The bar is leather with a stitched seam and a gilt hairline, the player's figures in a sunk pill after
  the hero's medallion (the medallion on a desktop only: a tablet's bar has no room for it beside its buttons). A
  drawer is a folio, its title in Title type; a question is a letter on the panel, Keep filled and the other plain.
- **The shelf** (`a-shelf`, `a-shelf-phone`). On a desktop, the open book: with a save to continue, its adventure's
  cover in a plate on the left page under Continue, the adventure's title, where the story stands, how long ago it was
  kept, then Continue and Load a game (n); the adventures on the right under Choose an adventure, two to a row, each a
  slip with its cover over its title, levels and blurb. With no save, the left page heads the shelf and holds the
  filter, and the right page the cards (a design call: a blank left page read as missing). On a tablet or a phone,
  one page: the plate across it, the resume lines, then the adventures, one a row on a phone with a small cover, two on
  a tablet, and Continue and Load a game pinned at the foot in reach of a thumb.
- **The game page** (`a-play`, `a-play-night`). The book again: the painting in its plate on the left page, cut to fill
  it or whole where filling would blur it, as before (the fix round cuts it short instead); the party under it, each a medallion with the name and the first
  figure the sheet keeps in view, read out as one, a party of four going on to a second line where one is too
  narrow. The right page runs the adventure's title as its head beside the
  page's buttons, then the scene's title in Display over the fleuron, the story in Story type under its drop cap, what
  happened in small capitals, and the choices as slips, each with the wax seal of the number key that picks it (1 to
  9). The scene's title moved from the plate's caption to the right page's head, as the mock has it.
- **The phone's page** (`a-play-phone`). U2b's page kept, restyled: the painting's band in its plate, the page's title
  in Display, the buttons under it, the lines scrolling above the choices, which stay in view. `a-play-phone-scrolled`
  is the same page: §6.4's one scroll waits on the owner (the questions above).
- **The ending** (`a-ending`). The ending's title takes the page's Display, then the line under it where there is one,
  then the tally, the session's counts joined with " · ", on any end, an ending, a defeat
  or a dead end, and none when nothing was counted; then Play again (filled) and Back to the menu. `Closing` carries
  the joined tally; `Page.of` hands it `Session.tally`.
- **What the seam does not give**, drawn as the seam gives it: the bar's hit-point bar (the sheet gives "9 of 12" as
  words, so the pill shows the words, no bar, U8's sheet would have to give the numbers); Continue's hero line and its
  difficulty ("Ash, human fighter, level 2", "on Normal": the save's card gives where and when; the plate shows the
  adventure's cover, the save's painting needing the shelf to read it, which R2 can add with the saves' tiles); Rest
  on the bar (no rest of its own in the seam, the owner's question); a choice's small print stays under its label
  rather than trailing it; seals past the ninth choice (no keys yet, decision 18 C, with R2).
- **Left out**: the paper's fibre (an SVG filter in the mocks; a bitmap or a shader would be the Compose way, and the
  lit gradient carries the page without it), the focus ring's glow halo, and the drop cap's three-line rule (every
  scene keeps its cap). None is needed for a screen to read; each can come with R4's materials pass.
- **Tests changed with the look.** `ContrastTest` rebuilt from §2.1 and §2.2's pairs, the ring drawn outside its
  control checked against the grounds around it. `LeftPageTest`: the scene's title is beside the painting now, not
  under it, and the page's room is about 480 by 526; the wide painting's short side is 330 so it still fills one way
  and not the other. `ShelfTest`: a desktop's shelf has two adventures to a row of its right page. `SavesNavigationTest`
  presses the Continue that can be pressed, since the left page is headed Continue too. `TouchTargetTest` measured a
  control the page's edge cuts off at its laid-out size (the fix round undoes it). `PlaySavingTest` and `SavesPicturesTest` read "Saved", the
  check now drawn. `Sizes.readingRoom` grows from 320 to 400 so a short window's page keeps room for its title, and
  `PageRoomTest` holds unchanged. The bar's buttons keep their words 8dp in from their sides, not 16, so a phone's
  bar holds the game's name whole at the largest text with the capitals' wider words; with that room a phone's bar
  holds the figures one step up, so `PlayerFiguresTest` leaves them out at the largest text instead.
- **New tests.** `ClosingTest`: an ending's counts one after another, a defeat's and a dead end's as an ending's, a
  single count alone, none when nothing was counted. `PlayTest`: an ending shows the tally, and none when nothing was
  counted. Pictures: `ending-tally-desktop` and `ending-tally-phone`.
- **Mutation pass** (each planted, then `ClosingTest` and `PlayTest` run): the separator a comma (4 failed), a tally of
  nothing drawn as an empty line (6), a dead end's tally dropped (1), `Page.of` not handing the tally on (1), the
  ending not drawing it (1). Each was caught.
- **ART-DIRECTION's checklist (§10)**, screen by screen. Shelf (desktop, phone): one Display per page, tokens only,
  every target 48dp or more (`TouchTargetTest`), the ring on every control, the pinned strip on the phone; the shelf's
  corner seals wait for R2's keys. Game page (day, night): Display, Divider, Story and Event roles in order, the seals on
  1 to 9 only, contrast checked by day and by night (`ContrastTest`), the gilt plate's moulding at 9dp, the party read
  as one each. Phone: the page in reach, the choices in view (`PlayTest`), the bar at the largest text no taller than a
  desktop's (`TopBarTest`). Ending: one Display, the tally in Meta, Play again the one filled button. Letter and folio:
  the panel, Keep filled. Not met: the bar's three states (R3) and the phone's bottom bar (R3).

- **Fix round** (validator, on e0af96a):
  - **The desktop shelf turns its pages.** The right page's cards ran past its margin and were cut mid-page (its
    scroll's viewport ended inside the page's 48dp padding). They now go a page at a time, by spreads, as a book's
    do: as many whole rows as the right page holds, then Previous, "Page n of m" (told as it changes) and Next at its
    foot. Page Down and Page Up turn them too, from anywhere in the book (a card, the filter, the buttons). A button
    keeps the keyboard's focus as it turns, and Next keeps it on the last page, where it does nothing (the carousel
    pattern, ART-DIRECTION §6.3: focus stays on the control used), so a second Enter never picks a card; only Page
    Down or Page Up turning the page from under the card that held it hands the focus to the new page's first card.
    A shelf whose cards
    fit has one page and no buttons. A row too tall for the page beside the buttons draws its covers smaller, so no
    card is ever cut; every row is measured, unseen and unread, to count the pages, and only the open page's are
    drawn. Phones and tablets keep their one scrolling page. `spreads` and `Paging` (`ui.shelf`) are the logic,
    `SpreadsTest` their table and edges; `ShelfPagesTest` checks at 1280 by 800, with and without Continue, and in a
    window where two rows would fit only without the buttons, that every card and all drawn on it lie inside the
    right page's margin, above its buttons, its words never cut short, and that Next, Previous, Page Down and Page Up
    turn. The shelf has no number keys yet (its corner seals are R2's), so none had to work across pages; R2 numbers
    the cards across them.
  - **`TouchTargetTest` measures what can be touched again.** A control is as big as the part of it not cut off,
    except inside a part of the screen that scrolls, where it can be scrolled to whole and is measured as it is laid
    out: so a control an edge that does not scroll cuts short fails. Three tests pin the rule on a button cut in half,
    across or down its length by a box that clips (reported) and by a list that scrolls (not reported), and a touch
    area stops at the edges of what holds the control. Planted: the laid-out size for every control (each way), the
    touch area reaching past its holder, no list exempted: each caught.
  - **The left page never ends in bare paper.** Where filling the page would enlarge the painting past 1.5 times, it
    was shown whole, a wide painting leaving bare paper between its plate and the party. It is now cut to as much of
    the page as it fills sharply (`sharpRoom`, no more than 1.5 times either way): the old road's painting at one pixel
    to a dp stands 480 by 501 where whole it stood 480 by 268. Decision 7's sharpness rule holds; its "whole" fallback
    gives way to ART-DIRECTION §3's ("fills the page down to what sits beneath it, cropped, never stretched"), which the
    owner approved later. On a dense screen a small painting still cannot fill the page sharply, and leaves paper below
    it: the old road's at two pixels to a dp is 895 by 501 of a page 960 by 1052. `SharpRoomTest` replaces
    `FillsSharplyTest`, and `LeftPageTest` checks the cut painting beside the title, taller than whole, enlarged no
    more than half again either way.
  - **What a screen reader is told is pinned** (`PlayReadAloudTest`): each of the party read as one with its figure by
    its label, Save read as "Save the game", "Saved" and the ending's title and lines told when the reader is free, and
    seals on the first nine of ten choices only.
  - **Tokens.** `leatherPressed` is gone: a pressed bar button sinks to `leather`. `shade` is elevation 1's deepest
    layer by day (#4A321A at 25%) and elevation 2's middle one by night (black at 35%). `ContrastTest` adds muted and
    label on `pageDeep`. `Confirmation` no longer sets a tonal elevation, which its panel colour never showed.
  - **The ending's pictures** count what D&D counts, foes defeated and a level gained.
  - **Mutation pass** over the fix, each planted alone: the exact fit refused, a tall row not given a page of its own,
    turning past the first or the last page, the open page left past the last when there are fewer, every turn counted,
    Page Down and Page Up swapped, no room kept for the buttons, rows measured as tall as they like, covers never
    standing smaller, no focus after a turn, the measured rows read out, only the first page drawn, the sharp height or
    width uncapped, the party read by name alone, the ending's title or lines not told, Save unnamed, "Saved" not told,
    seals on ten or on eight: each caught.
- **Second fix round** (validator, on 0d28ae3):
  - **Next and Previous keep the keyboard's focus.** A turn moved it to the new page's first card, so Enter on Next
    twice started the adventure on that card. Now only Page Down or Page Up from a card moves it (`Paging.cardsGone`,
    the row holding the focus kept in `Paging.focusedRow`). `ShelfPagesTest`: Enter on Next twice turns two pages,
    keeps the focus on Next and picks nothing; on the last page Next keeps the focus and is read out as not pressable.
  - **Pinned:** "Page n of m" told when the reader is free (`ShelfPagesTest`); a painting cut short of the page fills
    its plate to every edge, cropped (`LeftPageTest`, a painting all of one colour looked at by each edge); every
    control of a sheet in the party's drawer a fingertip either way, its folding rows among them (`TouchTargetTest`).
  - **Mutation pass**, each planted alone: every turn moving the focus (the old way), a key turn moving it with no card
    focused, a button's turn moving a card's focus, the keys not marked as keys, no focus after a key turn, the page's
    label not told, the painting fitted rather than cropped, a folding row under a fingertip: each caught.

### R2 in detail

R2 draws the setup, the saved games, the letter that asks before a save is deleted and the update's letter in option
A's look (`a-setup`, `a-saves`, `a-saves-delete`, `a-update`), and brings decision 18's keys: seals and number keys to
twelve, the arrows, and the shelf's covers numbered.

- **Tokens** (`look`). R1's tokens had no destructive colour, no selected leather and no foil, which §5.1 and §5.3
  need, so `Scheme` adds them from ART-DIRECTION §2.1 and `source/base.css`, by day and by night: `danger` and its
  `dangerWash` (14% by day, 18% at night), the selected oxblood's lit, middle and deep stops (`selectedLight`,
  `selected`, `selectedDeep`) with its edge (`selectedEdge`, the fill by day, the foil at night) and `foil`. `Sizes`
  adds the tile's seal and how far it stands out past the corner (24, 8), a tile's least height (64), the keycap and
  its key (24, 16), and the letter's width and margin (520, 32); `column`, `sceneWidth` and `sceneHeight` lost their
  readers and are gone.
- **Parts.** `Seal` draws the eleventh and twelfth keys as − and = glyphs, read out by name, and a small seal for a
  tile's corner. `BookCard` takes `chosen` (deep oxblood leather from its lit corner, the foil check at its top end, the
  edge in `selectedEdge`) and `number` (the wax seal on its top start corner, ringed in the page's colour, read out
  after the card's words). `ButtonLook` adds `Destructive` (the danger outline and words, the danger wash pressed) and
  `Text` (a quiet line of the accent, no outline). `BookButton` takes a leading `glyph` and a trailing `keycap`.
  `Keycap` and `KeyHint` draw the keys a page's foot names ("← → move, Return choose"), read out as one sentence.
  `Pinned` is the phone's strip at the foot, lifted over the page. `Glyph` adds the bin, the back chevron, minus,
  equals, the four arrows and Return, from `icons.svg`. `frame` adds `Letter` (§5.11: a letter of vellum 520 wide over
  the dimmed book, its title, its body, its answers on one row, the answer handed the row's modifier holding the
  keyboard as it opens; Esc puts it away) and `ESC`, `NumberKeys` (moved from `table` and grown to twelve: typed 1 to 9
  and 0 first, so a layout that types digits from other keys still picks by what it types, then the number row's keys
  by place, Minus and Equals among them), `movedByArrows` (the arrows move the keyboard's focus within a group) and
  `holdsTheKeyboard`'s `fromTheTop`, so a screen whose keys must work before anything in it was focused still steps
  from the bar first on Tab, as the shelf and the setup always did.
- **The setup** (`a-setup`). On a desktop, the open book: the adventure's cover in its plate on the left page, then its
  title, its levels and its blurb; on the right page each setting under its name, its options as tiles, the chosen one
  in deep oxblood with its words in foil, each tile with its seal numbered across all the settings (Pace's 1 to 3,
  Omens' 4 and 5), then at the foot Back (a text button with the chevron, read "Back to the adventures"), the keys'
  hint and Begin the adventure (filled). A setting's tiles are a group read out by its name, the arrows walk them, a
  tile's number key chooses it. On a tablet or a phone one page, Back at its top, the cover across it, the tiles one
  above another on a phone, and Begin pinned at its foot. The keyboard steps through the bar, each tile, Back, Begin
  (Back was before the tiles; it now follows the page's order, as the mock has it).
- **The saved games** (`a-saves`). A save is selected, then loaded: pressing a row, its number key, or the arrows
  reaching it selects it, Return on it loads it, and the left page shows the save selected (its painting in its plate,
  its adventure, who it shows, its scene and when it was kept) with Load this game (filled) and Delete (destructive).
  The right page lists the saves under Load a game, shelved under their adventures' titles, each adventure where its
  newest save falls, each row a tile with its seal, its scene's painting, its scene, and who it shows and when, the
  selected one in deep oxblood; Back and the keys' hint at the foot. A damaged save's row reads "Damaged save"; selected,
  its words say it can only be deleted, Load this game drawn not pressable. On a tablet or a phone one page, Back at
  the top, and Load and Delete pinned at the foot for the save selected. The holder keeps the selection (`select`,
  `SavesScreen.Listed.selected`), the newest save at first; once the save selected is deleted, the one that took its
  place in the list, or the one before where it was the last, or none.
- **Deleting** (`a-saves-delete`). Delete opens a letter, "Delete this save?", naming the save and saying a deleted
  save can't be brought back, with Keep it (the Esc keycap, holding the keyboard as it opens) and Delete (destructive,
  the bin). Kept, or put away, or refused, the keyboard's focus goes back to Delete; deleted, to the row that takes the
  save's place, or with none left to Back. `Confirmation` stays for the game page's two questions (R4's `a-confirm`).
- **The update** (`a-update`). A letter, "Re-roll 1.2.0 is ready": the saved games are kept, the game's folder is to be replaced, and the download's size in megabytes (`megabytes`, a million bytes, to the nearest, never none);
  Not now (the Esc keycap) and Download (filled, holding the keyboard as it opens). While the page opens,
  "Opening the download page", its words told when the reader is free, Cancel holding the keyboard and a press beside the
  letter putting nothing away; then "The download page is open in your browser." with OK; refused, "Not updated" with why and OK.
- **The shelf's keys.** Each card carries its seal, numbered across the pages on a desktop and down the list on a
  phone, to twelve; a card's number key picks it, on a desktop only while its page is open (a key never picks a card
  the player cannot see); the arrows walk the open page's cards, and the keys' hint stands under them. The filter keeps
  a number key to itself, so a digit typed there picks nothing. The cards stand in from the right page's margin by as
  far as their seals reach out, so a seal is never past the margin. Continue's plate shows the save's scene painting
  once the shelf has read it (`ShelfScreen.Continuing.painting`), the adventure's cover until then or where it has
  none (R1's "what the seam does not give").
- **What the seam does not give**, left out: the switch rows (§5.7; no setting is on or off, D&D's only one is its
  difficulty), the band under a setting telling what its option does (an `Option` has only its label), "on Normal" and
  the hero's level and hit points on a save's row (the card does not hold them), See what's new on the update (no
  notes address in the release), Make your hero as the setup's step (the UI cannot know a hero will be made; Begin the
  adventure stays), and the letter's 64% dim (Compose's dialog sets its dim only on the desktop; the platform's own
  dim stands everywhere).
- **Tests changed with the look.** `SavesTest`: pressing a save selects it, Load this game loads the save selected,
  Delete asks about it, a damaged save cannot be loaded, the letter's words; Back is read "Back to the menu".
  `SavesNavigationTest` loads with Load this game and finds a control by what it is read out as. `SetupTest`,
  `SetupRouteTest` and `FocusTest` read a tile with its seal ("Slow, 1"), and `FocusTest` steps through the tiles
  before Back. `PlayReadAloudTest`: of thirteen choices the first twelve carry their key's seal, 0, − and = among
  them. `NumberKeysTest` moved to `frame`, with zero picking the tenth, − and = the eleventh and twelfth, a hyphen
  the sixth key types still the sixth, and a key beside the row nothing. `SavesPicturesTest` loads the save that is no
  longer there with Load this game. The update's fixture reads "Re-roll 1.2.0 is ready".
- **New tests.** `SavesKeysTest` (a save's number key, the down arrow, Return loading, Keep it holding the keyboard,
  the focus after keep, after a delete and after the last), `SavesHolderTest` (shelved by adventure, the newest
  selected, a selection kept and moved on after a delete, none once the only save is gone), `SetupKeysTest` (number
  keys across settings, past the last, the arrows, each group named), `ShelfKeysTest` (a card's key, the seals read
  out, a later page's numbers, a key on a page not open, the filter keeping its keys), `ShelfSavesTest` (Continue's
  painting, none where the card names none), `UpdateOfferTest` (the saves kept and the size, Install holding the
  keyboard), `MegabytesTest`, `ContrastTest` (the destructive and text buttons, the foil and small print on the
  selected leather, the selected edge and check), `TouchTargetTest` (the saved games and the delete letter on a
  phone, the saved games on a desktop, the update on a phone). Pictures: `saves-delete-phone`, and every setup, saves,
  shelf and update picture retaken.
- **Mutation pass**, each planted alone and the tests named run: the tenth seal dropped, − and = swapped, a shelf's
  key picking off the open page, the setup's numbers starting again in each setting, the focus sent to Back after every
  delete, the selection after a delete always the first, the saves not shelved by adventure, Continue's painting not
  kept, the megabytes floored, a letter taking no first focus, Tab from a held screen going into it, Return on a row
  loading nothing, the arrows moving nothing, the download's size not told, the filter letting number keys through, a
  chosen tile not read as selected: each caught. One lived: the focus sent back to Delete after Keep it, since a
  letter put away gives the focus back to what opened it by itself; the code doing it twice was taken out. Then, with
  `R2ReadAloudTest` (the keys' hint read out as one sentence on the setup, the saved games and the shelf, the setup's
  Back read "Back to the adventures", the update being fetched told when the reader is free): the hint read out as
  nothing, the fetch's live region dropped, Back read as "Back": each caught.
- **What CI's first pictures showed, fixed.** The seal, square around its numeral, answered a row's question of how
  tall it wants to be with the width it was offered, so at the largest text the play page kept too much room for its
  choices and cut the scene's lines; its intrinsic sizes are its own side now (`SealTest`; planting the offered width
  back is caught). A desktop card's cover kept its full height when the page gave it less, and spilled over its title
  (seen with Continue beside the cards, the seals' inset leaving less room); the cover now shrinks both ways. A text
  button drew a hairline outline, a border of no width; it draws none, as `a-setup` shows. A selected save's seal is
  ringed in the page's colour on the leather, as a tile's is.
- **The validator's round.** A letter's answers stood in a row that never broke, so at the largest text on a phone
  Install and Delete were crushed to a letter's width; they now flow onto lines of their own where they do not fit side
  by side, never closer than a gap (`Letter`), held by two `TouchTargetTest` cases at the largest text and the pictures
  `saves-delete-phone-largest-text` and `update-offered-phone-largest-text`. A letter is named by its title
  (`paneTitle`). A save deleted is told ("… deleted.", `SavesScreen.Listed.deleted`), and so is "No saved games yet.",
  each a polite live region. The night pictures of the setup, the saved games, the letter about deleting and the
  update came in (`*-dark-desktop`). Tests the validator's mutants lived past were sharpened: the saves in
  `SavesKeysTest` are kept at different times, so each is read out apart; a desktop's second card picked by its key on
  the open page; a tablet's second row numbered after the first.
- **A seal's wax is not held to 3 to 1.** By night the wax on a vellum tile stands at under 3 to 1. The seal's number
  is what tells the key, and it is checked at AA on the wax by day and by night (`ContrastTest`); the disc itself is
  decoration, which WCAG 1.4.11 does not cover. So `ContrastTest` checks
  the number on the wax, not the wax on the tile.
- **Owed, taken and left.** R2 took: deleting a save with the restyled letter (the session layer's list), seals past
  nine with the arrows and Return (decision 18 C), and Continue's painting (R1's "what the seam does not give"). Left:
  U1's cards of uneven height in a tablet's row and the phone's leather plate breaking a title inside a word (both
  U1's owed list; R2 did not change the tablet's or the phone's shelf cards; both taken by R3b), and `SaveCard.steps`
  on a save's row (optional, the session layer's list).

### R3b in detail

R3b makes the screens before a run survive failures (gaps A7 and A8, audit T7), levels the shelf's rows, labels a
run's earlier autosave, and stops taking it up from losing the run's own. The play page's own failures are R3a's.

- **Failures told, with Try again.** `ShelfHolder`, `SetupHolder` and `SavesHolder` catch what a use case throws
  (`frame/told`, which lets a cancellation through) and show a `Notice`, the plain words with what was thrown folded
  under Details, as an assertive live region, with Try again (`NoticeLine`'s `onRetry`), filled, under the words and
  above Details, now a text button; on a tablet's or a phone's page Try again is pinned at its foot instead
  (`PinnedTryAgainTest`). Each failed state counts its tries (`attempt`) and its notice is drawn under that key, so a
  try that fails again is announced again. On a desktop the shelf's failure stands on the right page. The shelf failed
  (`ShelfScreen.Failed`) when listing the adventures or the saves throws: "The menu couldn't be opened", "The game
  couldn't read its adventures or saves. Try again, or restart the game.", Try again listing both afresh. The setup
  failed (`SetupScreen.Offer.Failed`) when asking for the settings throws: "This adventure couldn't be opened.", Try again
  opening it again; an adventure refused for its files is still
  `Refused`, with no Try again, since trying again would read the same files. The saved games failed
  (`SavesScreen.Failed`) when listing them throws: "That didn't work. Try again; Details says what went wrong.";
  deleting one that throws is told on the screen as "… couldn't be deleted." with what was thrown.
- **Busy, never dropped.** While the shelf lists, it says "One moment…", and the setup "Opening the book…", each a
  polite live region (`frame/Waiting`). While a save is deleted (`SavesScreen.Listed.busy`) Delete and Load this game
  are not pressable, Return on a row loads nothing, and no other delete is asked about. Begin and Load this game pressed twice begin or load the
  run once with no guard of their own (`OnePressTest`; `ui-decisions.md`, "Calls made building R3b"); that a run is
  being opened is for the play page to say (R3a).
- **Departures (rule 7):** the words show at once (`ui-decisions.md`, "Calls made building
  R3b"); a failure is told on the screen it happened on, which Kotlin has already navigated to; the saved games say
  "One moment…" while they are listed; a delete that throws says which save "couldn't be deleted."; a run's earlier
  autosave is labelled "Earlier autosave"; Try again stands before Details.
- **For R3a.** `NoticeLine(notice, modifier, onRetry)`, `told(failed, work)` and `Waiting(words, modifier)` keep their
  signatures; `NoticeLine` now draws Try again before Details and Details as a text button, which changed the
  update's refusal, the play page's notes and the saves' refusal as drawn. A screen that pins Try again on a phone
  hands `NoticeLine` no `onRetry` there.
- **Rows level.** On a desktop and a tablet each row of the shelf's cards is measured before it is drawn
  (`CardRow`): every card's words are measured unseen at the card's width, and every card takes the tallest words'
  room and the one cover size that leaves, so each card in a row has the same top, foot, cover top, cover height,
  cover inset and title top (`ShelfRowsTest`, beside Continue on a desktop, and on a tablet). A cover no longer
  leaves a strip of panel under it.
- **A plate's title.** Where a card has no cover, the leather plate sets its title a tenth smaller at a time, down
  to half its size, until the longest word fits (`Fitting.kt`), so "Lighthouse" is never broken (`FittingTest`, at
  every text size). The test measures the fitting itself: the plate reads its title once to the screen reader and
  hides its own text, so the plate's layout is held by the picture `shelf-plate-phone-largest-text`.
- **A run's earlier autosave.** `ListSaves` tells it (`ListedSave.Kept.earlierAutosave`); the saved games label it
  "Earlier autosave", and the shelf's Continue never picks it, though it is the newest (`ShelfSavesTest`).
  Taking it up swapped nothing before: playing on wrote the run's own autosave, the furthest the run had been
  played, over. `LoadRun` now swaps the two, each with its card: the run's own goes to the earlier one first, then
  the one taken up to the run's own (`LoadRunAutosaveTest`; `engine-slices.md`, section 55, T5).
- **New tests.** `ShelfFailuresTest`, `SetupFailuresTest`, `SavesFailuresTest` (the holders failing, trying again,
  a second press while listing, a delete that throws, busy while deleting), `FailedScreensTest` (each failure told
  assertively and mended by Try again, the refused setup with none, "One moment…" told politely), `OnePressTest`
  (Begin and Load this game pressed twice), `ShelfRowsTest`, `FittingTest`; `SetupTest` ("Opening the book…" told
  politely), `SavesTest` (nothing pressable while busy), `SavesKeysTest` (Return loading nothing while busy), `SavesHolderTest` and `ListSavesTest` (the earlier
  autosave), `ShelfSavesTest` (Continue passing it over), `LoadRunAutosaveTest` (the swap, playing on from it, and
  a swap whose first write is refused), `TouchTargetTest` (a failed shelf, setup and saved games on a phone).
  Pictures: `shelf-failed-*`, `setup-failed-*`, `saves-failed-*`, `saves-earlier-autosave-desktop`,
  `shelf-plate-phone-largest-text`, new; retaken from CI for the level rows or the waiting words: `shelf-desktop`,
  `shelf-tablet`, `shelf-dark-desktop`, `shelf-filter-desktop`, `shelf-saves-desktop`, `shelf-listing-desktop`,
  `shelf-listing-phone`, `drawer-desktop`, `sound-desktop` and the four `update-*-desktop` pictures over the shelf.
  On the tablet's shelf Mere Lane's cover has a dark band along its top and foot; it is in the picture's own
  pixels, not the card's.
- **Mutation pass**, each planted alone and the tests named run: taking up the earlier autosave copying nothing, its
  second write made whatever the first did, only its first half, the cards crossed; the earlier flag never set, or
  set on every autosave; the label ignoring it; Continue picking it; each holder's Try again guard dropped; the
  shelf's failure losing what was thrown; the saves' busy guard dropped, and Load this game pressable while busy;
  the notice's live region dropped, Try again never drawn, the waiting words' live region dropped; Return on a row loading while busy; a row's words
  given the shortest card's room; the plate's title never set smaller: each caught. Three lived and were killed by
  new tests: adventures listed after the saves failed turning the shelf back to listing (`ShelfFailuresTest`, the
  saves failing on a thread of their own while the adventures are held), the setup's Try again pressed twice
  opening it twice (`SetupFailuresTest`), and a save that could not be deleted leaving the screen busy
  (`SavesFailuresTest`). The navigation guard on Begin and Load this game lived and was taken out (above).
- **Fix round (validator).** On a phone Try again is pinned at the page's foot, not drawn near its top; in
  `NoticeLine` Try again comes before Details, now a text button; the shelf's failure moved to the desktop's right
  page; a try that fails again is announced again (`attempt`); a plate's title is never set below half its size (the
  last step clamped). New tests: `PinnedTryAgainTest`, `ToldTest` (a cancel is never told as a failure), each
  holder's try that fails again, `NoticeLineTest`'s order, `FittingTest`'s smallest size, and `ShelfRowsTest`'s
  margin between cards and a blurb that takes a second line at the card's words' width but not at the whole card's
  (`SLATE_ROOFS`). Mutants, each planted alone: Try again inline on a phone on each screen, the old order, each
  holder's attempt not counted, the cancel told, the clamp dropped, the gap dropped, the words measured at the whole
  card's width: each caught, the last only by the new blurb.
- **Left to R3a** (the play page, `PlayHolder`): starting or loading a run that throws in `begin()`, an answer, a
  save, a restart or an autosave that throws, and `Run.Opening`, which draws nothing yet.

### R3a in detail

R3a builds the bar's three states (§5.14), Rest on the bar, Undo, the phone's bottom bar and the game page's own
failures, on the owner's three answers (2026-12-11, above). It builds on C1's Menu: C1's page button that left the
game became the bar's Menu, whose Back to the menu leaves as C1's did, asking first while the run would be lost.

- **The bar** (`frame`). `TopBar(width, game, menuOpen, onMenu)` draws one of three states. Off a run: the game's name
  and Menu. While a hero is made (`GameBar.making`): Back, which takes back the last step while the session allows
  (`Session.undoable`) and otherwise leaves, and Menu; the step track between them is R5's, built. Through the rest of a run:
  the vitals, then on a desktop or tablet Rest, Party, Journal and Save, and Menu; a phone's bar keeps the vitals and
  Menu. `BarButton` is the recessed leather disc, a fingertip across, a gilt disc while what it opens is open (read out
  as "Open"), faded and read as unavailable where it has nothing to do, keeping its place. `GameBar` is what the bar
  shows of a run and where its presses go (`BarIntents`, which `PlayIntents` extends); `PlayScreen.bar` makes it, so
  the route and the tests make it alike.
- **The vitals** (`Vitals`). A pill sunk into the leather: the hero's medallion, name and the values of the figures the
  sheet keeps in view, read out as one ("Ash, Hit points 9 of 12, Armour class 16"), the figures left out whole where
  they would be cut short. Pressed, it opens the party's sheets.
- **The Menu** (`MenuItems`). One drawer on every width in place of the desktop's Sound and About and the phone's
  Settings. During a run: Undo last choice (Ctrl+Z, ⌘Z), Restart and Back to the menu; always: the text size a step
  down and up, the sound and About. During a run what is open over the page is the game screen's (`PlayScreen.Open`
  gains `Camp`, `Menu` and `More`), so the bar's drawers and the game's are never open together (audit 08-F3). Off a run
  the frame keeps the Menu, put away as each screen is shown. `BarDrawer` and the drawers kept outside any holder are
  gone.
- **Rest** (`Camp`). The bar's Rest, and More's on a phone, open the camp: a letter titled Make camp, "The party
  stops to rest.", each of `Session.rests` a numbered card with its label and small print, taken by press or number
  key (`PlayHolder.takeRest`, only while the camp is open and only a rest the page offers, given as its option through
  `AnswerDecision`), and Not now, which holds the keyboard, as Esc does. Where the scene offers none Rest is faded, read
  out as "Rest, none now", and still pressed: the letter is titled No rest now and says why.
- **Undo** (`PlayHolder.undo`, over `UndoAnswer` and `UndoAnswerService`). The Menu's Undo last choice, unavailable where
  `Session.undoable` is false, and Ctrl+Z. The session given back is shown and autosaved, and "Your last choice is
  undone." told politely (`PlayScreen.Note.Undone`), or the autosave's failure; a refusal is told in the session's
  words. Pressed in the Menu or More, it puts them away; a drawer open over the page stays.
- **The phone's bottom bar** (`BottomBar`). Leather, 56 tall above the system's navigation, with Story, Party, Journal
  and More, the one in view gold under a gold rule, each read by its name as a tab, selected or not; a place with
  nothing to show is faded and unavailable. Story puts away what is open. More holds Rest and Save. Map waits on U9.
- **The phone's page.** The choices stay in view in every scene, the lines scrolling above them and the bottom bar below
  (`PageRoomTest`). On Windows (`claude/kotlin-audit-ci`'s leg) a fight's last choice was cut off on a phone at the
  regular text: its fonts set the page a little taller, and the page had kept a fixed room under the painting (400sp)
  whatever the choices needed, so they scrolled. Locally the last choice stood 13 to 29dp from the foot, and at 115%
  text it was cut on every system. Now the painting of a one-page layout (`OnePage`) gives up what the page needs to
  show its heading, three lines and every choice whole, as the system's fonts measure them, never leaving it less than
  the reading room, and is left out (not composed) below its least; and the choices take all they need while the lines
  keep three lines, past the 60% share that capped them. The fight's choices stay whole up to 130% text
  (`PlayTest`'s "… where the text measures taller, the painting giving way"). Since the fix round the painting gives
  way only where that shows every choice: where they scroll anyway (a stall, a hero's making, a level's picks) it keeps
  its place and the page its reading room, now 400dp, since 400sp reached about 700dp at 175% and left blank paper.
- **Keys in one place** (`barKeys`). Ctrl or ⌘ with S saves, J opens or puts away the journal, I the party's sheets and
  Z takes back the last choice; with the text size's keys they are the frame's, read after whatever holds the keyboard
  (`onKeyEvent`), so a text field keeps its own Ctrl+Z, and read in a drawer drawn apart from the frame through
  `LocalShortcuts`. Play's, the journal's and the party drawer's own copies are gone; the page keeps its number keys,
  and the camp its own.
- **The play page's failures.** A start or a load that throws past what it tells is the notice a refused one is (This
  adventure couldn't be opened, or This save couldn't be opened, with what it threw under Details), with Try again
  (`playAgain`, which begins the run again as it was meant to) and Back to the menu; an answer that throws says "That
  didn't work. Try again; Details says what went wrong." and leaves the page as it was. A cancelled screen's job is never caught.
  After 300ms of work (`BUSY_AFTER`) the page says "Opening the book…" or "One moment…", politely.
- **A screen holding the keyboard lets it go only when the focus leaves it** (`holdsTheKeyboard`). With the shelf listed
  as it opened, the frame's hold was asked for while a word that it was unfocused was still on its way, which let the
  hold go before it was answered, so nothing held the keys and Ctrl with plus did nothing (`TextSizeKeysTest`, the
  shelf already listed).
- **The mixer's queue** (audit 08-F5). What the speakers' thread is asked to do is held in a channel of 256 that lets
  the oldest go, so a dead thread can no longer grow it without bound. Since audit T7 the desktop's speakers come back
  by themselves: a line that fails (a headset unplugged, the device changed) is let go, and the same thread asks Java
  for the system's line again each second while the speakers are open, feeding the same mixer, so the run's
  `Accompaniment` and what the holders hold of it stay as they were, following the system to its new device.
  Tests: `LineSpeakerTest`'s "a line that fails is let go and a new one is fed in its place", "while no line answers
  one is asked for again after each rest" and "speakers closed while they rest open no other line".
- **Drawers under the bar.** With the page's buttons gone, a drawer on a tablet or desktop opens at the top of the
  screen under the bar; the heading's measurement and every drawer's `top` went with them.
- **Tests.** Holder: `BarHolderTest` (the camp, the Menu and More one at a time, a rest taken only from the camp),
  `UndoHolderTest`, `PlayFailuresHolderTest` (the busy line, a start or load that throws, Try again, an answer that
  throws). UI: `BarTest` (the three states in order, Rest none now, Open, Save unavailable, the vitals, Back), `MenuTest`,
  `BottomBarTest`, `CampTest`, `PlayNotesTest` (Try again, the busy lines, Undone, an answer that failed, Ctrl+Z and the
  Menu's Undo), `MixerTest`'s queue, a phone's story scene in `PageRoomTest`, and the pictures of `BarPicturesTest` (the Menu on a desktop and a phone, the camp on both, no rest now, the phone's More, a choice taken back, an answer that failed, the game at work and a run that could not be begun on a phone); every picture with the bar changed. Changed on purpose: `FocusTest`
  (above), the text size's, the sound's, About's and the drawers' tests now through the Menu, the game screen's tests
  through the bar, and `SettingsTest` replaced by `MenuTest`. Fakes: `BrokenStarts`, `BrokenLoads`, `BrokenAnswers`,
  `HeldWorker`, `PressedOnTheBar`; the old road gains its rests and a forgiving walk that can be taken back.
- **The fix round** (after validation). A run is taken up only once its page, painting and music are ready, so a
  page that throws leaves Try again loading the save again (never starting afresh) and the next press answering the
  run in view. A use case's own cancellation, such as a timeout inside it, is told as a failure; only the screen's
  cancel cancels. A refused restart whose Try again throws names the adventure, not a save. The camp hands the keyboard
  back to the page as a drawer does, so the number keys and Tab work after Not now or Esc, and a letter reads Esc
  itself, as the platform's own Esc never reaches it in a test. The phone's More fades Rest as the bar does. With R3b
  on main the play page says its busy words through R3b's `Waiting` (still after 300ms, since a quick answer would
  flash them on every press), hands a refused run's Try again to `NoticeLine` on a desktop, before Details, and pins it
  at the page's foot on a tablet or a phone (`Pinned`), as the shelf, the setup and the saved games do. Its work tells
  what a use case throws through R3b's `told`; since `told` lets every cancellation through, the work then tells a
  cancellation too unless the screen itself was cancelled, so a use case's own would not leave the run opening for
  ever. Tests:
  `PlayFailuresHolderTest` (a save, autosave and restart that throw, a save waiting behind an answer that throws or
  that throws itself, a start cancelled with its screen, a start cancelled inside, a page that could not be read on a
  load and after an answer, a refused restart tried again), `FocusTest` (the camp put away by Not now and by Esc, a
  phone's journal sheet taking Ctrl+J), `BarTest` (the More's Rest), `PageRoomTest` (a phone's stall keeping its
  painting), `PinnedTryAgainTest` (a run that could not be begun, on a phone). The bar's keys went back to being read on the frame's own hold, where Compose hands a focused hold the keys
  of a reader laid after it as well as before. Fakes: `BrokenSaves`, `BrokenAutosaves`, `BrokenRestarts`, `CancelledStarts`,
  `Unreadable`, `UnreadableAnswers`; `HeldWorker` can be told to hold again.
- **Owed.** The vitals' hit-point bar and shield of the mocks (the seam gives each figure as words, and a bar would be a reckoning of the UI's own), the seam's own reason for no rest in a fight (one sentence covers every case today), each rest's hours
  apart from its name, its preview lines and its icon (S10's list), what a rest brought back, reopening the speakers
  after their thread dies, the step track in the bar while a hero is made (built with R5), the Sound folio's tabs (R4), and Play's
  questions as letters (`Confirmation` stays for leaving, starting again and ending early).

### R4 in detail

R4 draws the drawers and letters in option A's look (`a-sheet`, `a-journal`, `a-journal-rolls`, `a-sound`, `a-rest`,
`a-confirm`, `a-shop`) and builds their shared parts in `look`, each a file of its own: `Ribbons` (§5.9), `Cartouche`
(§5.5), `SwitchRow` (§5.7) and `BookSlider` (§5.8); the roll row (§5.17) is the journal's own (`RollList`). The owner
answered its four questions on 2026-12-12 (relayed by the coordinator): cartouches for every box now, the seam taught
shields later; the Menu keeps its title with the game's actions above two ribbons; the shop as drawn, a folio with
numbered wares; and the text size as a slider with A− and A+ at its ends.

- **Tokens.** `Scheme` adds `trackOff` from ART-DIRECTION §2.1 (#7D6E52 by day, #8A7A5C by night), the track of a
  switch that is off and the part of a slider not yet filled. `Glyph` adds the cross, the quiet and loud speakers, and
  the ambience, music, effects and narration icons from `icons.svg`.
- **The folio** (`Drawer`). On a tablet or desktop it covers the right half of the window, the right page, from under
  the bar to the foot (it was 360 wide and as tall as what it held), so the left page stays in view; on a phone it is
  the sheet it was. Its header is its title in the title face, then what the folio hangs from its top (its ribbons),
  going on to a line of their own where the two do not fit, and Close, a ringed cross read out as "Close" (its words
  are gone: tests find it by what it is read as), over a hairline. A folio that is the decision waited on has no Close
  (`closes`), and Back still puts it away.
- **Ribbons.** The party's sheets, the journal's Story, Rolls and Leads, the Menu's Sound & text and About and the
  stall's Buy and Sell are ribbons: the open one in the fill with cream words, the others on the band in the accent,
  each read out as a tab, selected or not, by the words it was before ("Leads, with new clues"). **New:** the left and
  right arrows, and Ctrl with Tab (Shift, back), open the ribbon beside and take the keyboard to it, round from the
  last to the first, where only the stall's tabs had arrows before.
- **The party's sheets** (`a-sheet`). A box section is drawn as cartouches, three to a row (six to a row on a folio
  broke Proficiency), each its label, its figure large and its note, read out as one, where it was three tiles to a
  row. Ribbons that outrun a narrow folio scroll sideways rather than break a name. A list's
  row stands on a hairline, its value in small print under its label rather than beside it, its answer a plain pill.
  **Waiting on the seam** (the owner's answer): the abilities as heater shields and Hit Points first, a separate slice
  after R4 teaching `Sheet.Section.Layout` a generic entry `DndView` sets. **Left out for want of the seam:** each item's
  icon (Print and Fill official sheet came with U11), and the two columns of gear and proficiencies.
- **The journal** (`a-journal`, `a-journal-rolls`). A scene in the story is its title in small capitals in the accent,
  set off by a rule down its leading side, the events plain. A roll is a row on a hairline: who rolled, in small
  capitals in the accent, and what was rolled, the arithmetic under them in small print, and how it came out, Success
  with a check in the colour of success or Failure with a cross in the muted ink, read out as before ("…, success").
  The text "✓" and "✗" are gone. **Left out for want of the seam:** the die and its total leading the row and the die's
  icon (the seam gives the arithmetic as words), a hit or a miss rather than success or failure, a foe's success in
  the accent (the seam does not say who is a foe), the chevron opening the working, Round heads, each event's icon, the
  filter chips (a damage roll's actor is who took it, so a filter by name would be wrong), and "Now" at the foot.
- **The Menu** (`a-sound`). It keeps its title, Menu. During a run its game actions (Load a game, Undo last choice,
  Restart, Back to the menu) stand at its top as before; then two ribbons, Sound & text (open first) and About. Which
  is open is the Menu's own, like a scroll, not the screen's state: the game never waits on it. **Changed:** About
  is a press away behind its ribbon, where it followed the sound. Sound & text: the volume on a slider with its share
  printed ("68%") between a quiet and a loud speaker, the arrows moving it 5 at a time (Material's slider moved it 1);
  Ambience, Music, Effects and Narration each a row that is a switch (read out as a switch, where it was a checkbox),
  on hairlines; the note on narration; then the text size as a slider of its five steps, its name and share printed
  ("Regular, 100%"), the arrows a step at a time, with A− and A+ at its ends under their names. **Left out:** the
  narrator's voice (nothing offers voices) and the preview band (the text size applies to the whole page at once).
- **The camp** (`a-rest`). The campfire over the letter, each rest a card with its key's seal on its corner, its label
  in small capitals over its small print, and Not now with the Esc keycap. **Left out (S10's list):** each rest's hours,
  its icon and its preview lines.
- **The questions** (`a-confirm`). `Confirmation` is a `Letter` now, not Material's dialog: its question is its
  title, what comes of it the body under it (so Play hands each question in two parts, the one change to `Play.kt`
  beside the stall's), Keep playing on the leading side with the Esc keycap, holding the keyboard as it opens, and the
  other answer destructive on the trailing side. **Changed:** Keep playing was the filled answer and the other plain.
- **The stall** (`a-shop`). The stall is a folio over the page, titled by the merchant, where it stood in place of the
  choices: the Buy and Sell ribbons, the purse with its coin, each ware a row on a hairline with its number key's seal,
  its name, what it does and its note, its price and its button, and Done trading with the Esc keycap at its foot.
  **Changed** (the owner's answer): a ware's number key, 1 to 9, 0, − and =, trades it on the open tab, one that
  cannot be traded taking nothing; Esc and the platform's back leave the stall (Done trading, the stall's way out),
  where Esc asked to leave the adventure; Leave reads "Done trading" ("Done trading with Tam the Peddler"); the open
  ribbon takes the keyboard as the stall opens, so its number keys work at once; and the folio gives way while the
  bar opens the party's sheets, the journal or the Menu over it, one folio at a time. On a phone the stall's sheet does not
  hide at a tap above it or a swipe down (the validator's finding: either left the stall); Back still leaves it. A ware that cannot be traded
  keeps its button, not pressable, so its note is read where the keyboard reaches it, where the mock shows the note
  alone. **Left out:** Buying for (the seam has no buyer to choose) and the toast after a trade (§5.12, no slice yet).
- **Left out of the materials pass** R1 offered: the paper's fibre, the focus ring's glow and the drop cap's rule.
  None is needed for a screen to read.
- **Tests changed with the look.** `ConfirmationTest` (the question and its body, Keep playing holding the keyboard,
  Esc keeping), tests that pressed Close by its words find it by what it is read as, `DrawerTest` (the folio covers the
  right page), `JournalRollsTest` (the row's words), `StallTest` (the button's words, Done trading, the purse), and every
  picture with a drawer or a letter.

### Seam shields in detail

The slice after R4 that teaches the seam what R4 drew without (the owner, 2026-12-12: "Yes, widen it"). It takes
every item R4 left out for want of the seam, the phone's ribbons, and the stall's place on a phone. Each item is built,
blocked on rules work the other Mac owns, or left out by a decision, as the ledger at its foot says.

- **The seam.** `Sheet.Section.Layout` gains `Shields`. `Sheet.Row` gains `icon`, `Line` gains `icon` and `round`,
  `Roll` gains `kept` (the die that counted, its sides and face), `foe`, `round`, and the outcomes `Hit` and `Miss`.
  `Icon`, a closed set of pictures (hit, miss, spell, success, failure, short and long rest, weapon, armour, potion,
  gear), names what a rule system pictures; the UI draws each with its own glyph. `Rest` is a rest in full: its name,
  how long it takes, its picture and a line for each of the party. `SystemView` gains `icon`, `round` and `rest`, each
  defaulted to none, and `Session` gains `camp`, each rest the view shows in full by its option. `BoundTable` puts a
  line's picture and the round it happened in on each line and roll; `BoundSession` reads the camp off the scene's rests.
- **The abilities as shields, Hit Points first** (`a-sheet`). `DndView` lays the abilities out as `Shields`: six
  heater shields side by side, each its label, its modifier large and its score under it, read out as one (`Shield` in
  `look`). The combat section starts with Hit Points, then Armor Class. **Deliberate difference** (the owner's answer
  to R4's question, as `a-sheet` draws it): the recorded views in
  `testing/dnd-views` are changed to match.
- **The shields moved up** (the owner, 2026-12-12: "Yes, move them up"). The abilities stand right under the combat
  section, as `a-sheet` draws them, no longer after the equipment; a desktop's columns now pair equipment with saving
  throws and skills with senses.
- **Each thing carried pictured.** An equipment row is pictured as a weapon, as armour (a shield too), as a potion (an
  item that heals) or as other gear, the picture before its label. The mock's separate ranged picture is not drawn:
  a bow is a weapon.
- **Two columns on a desktop's sheet.** On a desktop two lists or marks one after the other stand side by side in two
  columns (saving throws beside skills, senses beside attacks); cartouches and shields keep the folio's width; a phone
  or tablet keeps one column. **Deliberate difference** from `a-sheet`, which pairs gear with a proficiencies list the
  seam does not have: the pairing follows the sections' order, never a rule system's names.
- **The journal** (`a-journal`, `a-journal-rolls`). A roll's row leads with the d20 picture and the face that counted,
  then who rolled and what, the arithmetic, and how it came out; an attack reads "hit" or "miss" with its picture, a
  check or save "success" or "failure"; a foe's success or hit is in the accent, the party's in the colour of success,
  any failure or miss muted. A death save is kept too. A fight's rolls are headed "Round N" where the round changes, in
  the rolls and in the story. Each event in the story carries its picture where the view gives one (an attack's hit,
  miss or spell, a check's or save's success or failure, a death save's), and the story ends with "Now" and the scene's
  title at its foot. A damage roll has no die to lead it: the event keeps only its amount.
- **The camp** (`a-rest`). A rest the view shows in full is a card with its picture, its name in small capitals and how
  long it takes at the trailing side, its small print, and under a rule what it would come to for each living member,
  the player first: a short rest "Ash, 14 of 20 HP and 2 of 2 Hit Dice (d10)", a long rest "Wren, back to 15 HP and 3
  of 3 spell slots" (every slot, as the sheet counts them), the long rest's hours as "wait 16 hours, then 8" within a
  day of the last. In a fight going on the camp says it is the fight that keeps the party from resting, where it gave
  every reason.
- **The toast after a trade** (`a-shop`, §5.12). A ware traded is told at the stall, under its ribbons, with a tick, in
  the words the rule system told the trade in ("Corin Vale buys Dagger for 2 gp."), read out as it comes, with Undo
  where the run takes the answer back. Leaving the stall is no trade. **Deliberate difference:** the mock floats it
  under the bar and words it "Bought a dagger, 38 gp left"; the purse is already printed on the stall, and the words
  are the core's.
- **The phone's ribbons.** On a phone a folio's ribbons are drawn small (`LocalSmallRibbons`), so a party of four
  keeps its fourth ribbon clear of Close.
- **The stall on a phone** (the owner's answer, "Let them through"). The stall lies in the page's place under the bar,
  with no scrim, so the bar's Party, Journal and Menu stay in reach; one opened draws its drawer over the stall, which
  hides while it is over it and comes back when it is put away, with nothing sent. A tap or a swipe still never leaves
  the stall; Done trading, Esc and Back do.
- **R4's validator's mutants.** The switch's knob carries its tick while on (`SwitchRowTest`); a desktop's folio runs
  to the window's foot (`DrawerTest`). Success and failure swapped in colour is not caught: no test reads a colour, and
  the screenshots hold it.
- **Ledger of R4's omissions.** Built: the shields and Hit Points first, each item's picture, the two columns, the
  die and total leading a roll, the die's picture, hit and miss, a foe's success in the accent, Round heads, each
  event's picture, "Now", the rests' hours, previews and pictures, the toast. **Blocked on rules work** (held for the
  other Mac): Buying for (a purchase has no buyer: the stall's frame and the trade event name none), the chevron
  opening a roll's working (a roll's event keeps only its natural, total and target, not the bonuses that made it), a
  damage roll's dice and picture (the damage event keeps its amount, type and critical only, and names its taker, not
  who rolled), and so the filter chips (a damage roll's actor is who took it). **Left for U11:** Print and Fill
  official sheet (a print port and a PDF library, and the official sheet's PDF lives with the books). **Left out by
  decision:** the narrator's voice (decision 11) and the text size's preview band.
- **Mutation pass.** 28 defects planted, one at a time, each run against the tests that should catch it. Caught: the
  small ribbons off on a phone, the old modal stall on a phone (both stall tests), the knob's tick gone, the folio short
  of the foot, the abilities laid out as boxes and Armor Class first (the recorded views), attacks read as success or
  failure, no die kept, nobody a foe, a spell pictured as a hit, lines or rolls without their round, no Now, no round
  heads, a long rest that never waits, spell slots left out, a dead member previewed (caught once its test was added),
  the camp's preview not drawn, leaving the stall told as a trade, two columns on every width or on none, the fight's
  reason ignored, a potion pictured as gear, a row's picture not drawn, and Undo offered where the run cannot take the
  trade back (caught once its test was added). A shield drawn as a cartouche survived at first (same place, same words) and is caught
  since each shield is counted. Survived, held by the screenshots alone: a foe's success in the party's colour (no
  test reads a colour).
- **Tests changed with the look.** `RollsTest` and `rolls.json` (attacks read hit or miss), `RecordedViewTest` (the
  same), `JournalRollsTest` (hit or miss in the words read out), the four recorded sheets (shields, Hit Points first),
  the stall's phone tests (the bar in reach), and every picture with a sheet, a roll, the story, the camp or the stall.
  `SeamPicturesTest` draws what the recordings do not hold, at both sizes: a sheet's pictured gear, its abilities on
  their shields (scrolled to, drawn with their own shade, since the platform's shadow of a drawn shape fell as a box), a fight's rolls,
  its story, the camp in full and a trade told.

### R5 in detail

The last restyle slice (the owner, 2026-12-12): making a hero and levelling up in option A's look, with the hero's
name field that S8 owed. Mocks: `a-ways-in`, `a-question`, `a-ready-heroes`, `a-species`, `a-class`, `a-class-phone`,
`a-abilities`, `a-skills`, `a-review`, `a-level-up`.

- **The seam.** `Creation.Group.Layout` gains `Segmented`, a few ways of doing the step side by side as one control;
  D&D's "How to set your scores" is one. `DndView` gives the hero card's abilities as the sheet's shields give them, the
  modifier as the value and the score as its note ("+3" over "17", where it gave "17 (+3)"), and gives the seven steps
  of building a hero at the ways in too, each still to do and none a link, so the track stands in the bar from the
  start. The recorded views in `testing/dnd-views` are changed to match (`creation-*.json`).
- **The step track in the bar** (§5.14, `frame`'s `StepTrack`). While a hero is made the bar holds Back, the steps and
  Menu. On a desktop the steps run along it in small capitals, a dash between: one done after a gold check, the current
  one in the leather's ink after a gold dot, one to come muted (`Scheme.leatherMuted`) after an open ring. Only a step
  done is a link back to it, as §5.14 draws (the owner, 2026-12-13; R5 first built every step with an answer as one,
  as U8c's step buttons were); each is read out with its title and "Done", "Current step" or "To do". Too long for the bar, the track scrolls. On a tablet or phone the current step's title
  over "Step 4 of 7", read out as one. **Deliberate difference:** U8c named no step's number; the phone's bar has room
  for one line of title only, and the count is a place in the list, which the UI reckons from the list's length.
- **Back from past the ways in.** With a way in looked through or a question answered, the bar's Back (and Esc) looks
  at every way in again, answering nothing; there it takes back the last step or leaves, as R3a built. A phone's Back
  button or gesture does just what the bar's Back does (the owner, 2026-12-13); Esc on a desktop looks at the ways in
  again from past them and else leaves, as it did. The "All the
  ways in" and "Another answer" buttons are gone: Back stands for the first, and the question's other answers stay in
  view beside the heroes for the chosen one, which is drawn in foil.
- **The page while a hero is made.** The step heads the page alone: no running head, scene title or scene lines, as
  every mock draws it; the refusal of the last answer is kept above it. On a tablet or phone no painting stands above
  the hero, as `a-class-phone` draws it. **Deliberate difference** from U8c, which drew
  the step under the scene's words.
- **Tiles with the selected foil** (§5.3). Every pick is a `BookCard`: the oxblood leather with its foil check when the
  hero has it, read out as a checkbox (`BookCard.checks`), its label in foil, a star while it is suggested and not
  taken (read out "Suggested"), a line of summary on a chip, and a Details button where it has more to say. Ways in,
  ready heroes, answers and a level's picks are tiles too. Species, class, background and a question's answers run
  three to a row on a desktop or tablet and two on a phone; the ready heroes and a level's picks two to a row (one on a
  phone); the ways in and the heroes for an answer one to a row.
- **Inline details** (§5.3). The pick the hero has in a group of cards opens under its row: a gold tie under its column,
  then a vellum panel with its summary and its detail folded to six lines, More and Less where it runs longer, the
  keys that move and choose, and the way on, which is drawn there in place of the foot of the step. Chips, ready heroes
  and a level's picks keep their details in the drawer (`ChoiceDetails`, `PickDetails`).
- **The ways the scores are set** (`a-abilities`) are a segmented pill, each way read out as selected or not.
- **Steppers** (§5.6). Each score on a hairline: its label and note, a round minus, the value large, a round plus, each
  a fingertip across, a sign at the end of the range dashed and read out as not pressable. With the keyboard on a row
  the left and right arrows lower and raise it (the up and down arrows move between rows).
- **The hero card** (`a-species`). A medallion with the hero's initial, the title and subtitle, the main numbers as
  cartouches, the abilities on six shields (three to a row in a narrow column), and "What the hero brings" on
  hairlines. Folded above the step on a tablet or phone, its chevron read out as "Your hero", shown or hidden.
- **The review** (`a-review`). Each thing chosen is one row that goes to its step, read out "Change Background, Sage",
  a chevron at its end, where U8c had a Change button beside it.
- **Undo on the sheet.** Once the ways in are behind, Undo stands beside the step's heading, a text button taking back
  the last step through `UndoAnswer`, read out as not pressable where the session forbids it.
- **The number keys** (`creation`'s `Keyed`). A step of making or growing a character now numbers its tiles with
  seals, in the order they are drawn, grid by grid while every tile so far is within the twelve keys: the ways in (a
  way that asks or lists heroes looked through, one that answers at once given), a question's answers, the answers
  and the heroes for one, or the step's picks and each group unfolded that is not segmented; a chip the hero has is
  numbered and its key does nothing, as a press does nothing. A level's picks are numbered the same and chosen as its
  choices are. **Deliberate difference** from U8c and U8d, where no number key reached a step of making a hero or a
  level's picks.
- **The hero's name** (S8, built). A one-line field under the intro on the name step, holding the name the hero goes
  by, labelled with the step's label, no longer than its length. Return or a phone keyboard's Done gives it; Esc
  leaves the field. The way on with a name typed gives the name first and then the way on, in turn
  (`CreationIntents.name`). The text is trimmed and sent after the asked prefix; an empty field, or the name the hero
  already goes by, gives nothing. The phone keyboard capitalises words, does not correct and suggests nothing; the step
  scrolls, so the field stays in view above it. A step with a name field carries no seals, so its digits are typed.
- **Questions for the owner** (each built as recommended, easy to change; 1 to 3 answered 2026-12-13):
  1. A ready hero or a level's pick: one press takes it (built) or a press selects it and "Play Bruni" or "Prepare
     Sanctuary" confirms, as the mocks draw. Answered: one press, as built.
  2. A step still to come that has an answer: a link along the track (built, as U8c's buttons were) or done steps
     only, as §5.14 draws. Answered: done steps only, built in the follow-ups below.
  3. A pick's details on a phone: inline under its row (built) or in a bottom sheet, as `a-class-phone` draws.
     Answered: inline, as built.
  4. The pictures of a class, species, play style or way in: left out (built), or a closed set of `Icon`s named by
     what they picture, never by a rule system's names. Answered (the owner, 2026-12-13, "Later slice"): pictures, in a
     slice of their own, built in "Creation pictures in detail" below.
- **Ledger of what the mocks hold and R5 leaves out.** **Blocked on rules work** (held for the other Mac): the "2 of 2
  chosen" count over a group of chips and the tiles drawn locked at the limit (the seam gives no limit), a detail's
  structured rows (the detail is one text), a level-up's party summary and "reaches level 2" line, and the big
  points-left number (the steppers' note carries it as words). **Left out by decision:** the stepper's − and = keys
  (they are the 11th and 12th number keys), a held sign repeating, Play and Change for a ready hero (question 1).
  **Built since:** the pictures (question 4), in "Creation pictures in detail". **Left for CI's limits:** the phone
  picture with its soft keyboard up, which the test window cannot draw; the name step with a name typed stands in for
  it.
- **Tests changed with the look.** `BuildStepTest` (the star in place of the badge, the review's rows), `WaysInTest`
  (the buttons gone, the answers kept in view), `MakingOnThePageTest` (shields, the step alone on the page, a number key
  giving the pick its seal shows), `NewLevelOnThePageTest` (a number key choosing a level's pick), `BarTest` (the steps
  in the bar, Back to the ways in), `RecordedCreationTest` and the recorded views (shields, the segmented scores, the
  steps at the ways in). New: `StepTrackTest`, `KeyedTest`, `NamingHolderTest`, `StepControlsTest`, and the name step
  with a name typed at both sizes in `CreationPicturesTest`.
- **Validator's round.** 22 defects planted; six lived and each has a test now: Esc going back to the ways in with the
  Menu open, Back at the ways in looking at them again rather than leaving, the name's keyboard action not Done, the
  way the scores are set given again when pressed, the refusal dropped above the step, and a thirteenth key
  (`StepKeysOnThePageTest`, new, with the name's digits and Esc on the game screen; `BarTest`, `StepControlsTest`,
  `KeyedTest`).
- **Follow-ups** (the owner's answers and the validator's findings, 2026-12-13). A phone's Back while a hero is made
  does what the bar's Back does (`PlayRoute`, `GameBar.back`; the owner's second answer, "Take the step back"): from
  past the ways in it looks at them again, at a later step it takes back the last step while the session allows, and
  only with nothing to take back it leaves, asking first where the run would be lost. Esc on a desktop is unchanged: it
  looks at the ways in again from past them and else leaves, never taking a step back, so the game screen now takes Esc
  itself while a hero is made, once the page and the name's field have let it go (`Play`'s `onLeave`), as the desktop's
  Esc reaches the platform's back only when nothing on the screen took it. Only steps done are links along the track.
  The name typed and not yet given is the game screen's (`PlayScreen.typed`, kept by `CreationIntents.type`, forgotten
  with the next page and kept through a refusal), so a step gone to along the bar gives it first, as the way on does.
  Compose's keyboard options turn off correction and not the suggestions, and no `KeyboardType` turns them off but the
  password ones, so on Android the field asks for none itself (`WithoutSuggestions`, the platform's
  `TYPE_TEXT_FLAG_NO_SUGGESTIONS`, set over Compose's flags; a desktop has none to turn off; not checked on a device).
  The field keeps a name to `TextAnswer`'s 40 UTF-16 units, the length the domain counts, never
  cutting a character in two (`TextAnswer.cut`), so an emoji counts two and one straddling the limit is left out whole;
  counting by characters would be a change to the kernel, and a sequence joined by a
  zero-width joiner is never a name, the joiner being a format character. The CI job `kotlin` may run 45 minutes. Tests:
  `PhoneBackWhileMakingTest` and `NameLengthTest`, new; `StepTrackTest`, `BarTest`, `NamingHolderTest`,
  `StepControlsTest`, `StepKeysOnThePageTest` and `PlayRouteTest` changed. 22 mutants planted; three lived and each has
  a test now: the platform's back taking a choice back during the story, and Esc leaving with the Menu open or with no
  hero being made. The owner's decision (2026-12-13): a desktop's Esc never takes a step back while a hero is made; a
  keyboard player takes one back by Tab to the step's Undo or the bar's Back and Enter.
- **Follow-ups' validator.** Esc still took a step back on a desktop where nothing on the page had the keyboard (the
  bar's Back focused, or a second Esc after one left the name's field), as the window hands an Esc no control took to
  the platform's back, which while a hero is made does what the bar's Back does. The composition root now says whether
  its back takes steps (`ReRoll`'s and `PlayRoute`'s `backTakesSteps`, false on a desktop, whose back is Esc): where
  not, past the ways in it looks at them again and else leaves, asking first. `DesktopKeysWhileMakingTest`, new, presses
  Esc as the window hands it on (`PlatformBack.pressEscInTheWindow`: to the screen first, to the platform's back only
  where nothing took it) and reaches Undo and the bar's Back by Tab. 13 mutants planted; two lived: a desktop's Esc past the
  ways in leaving when the bar's Back has the keyboard, which has a test now, and the game screen leaving on Esc's
  release rather than its press, equivalent, as an Esc the screen did not take leaves through the platform's back. Not checked: the Android keyboard's suggestions, on a device.

### Creation pictures in detail

The owner's answer to R5's question 4 (2026-12-13, "Later slice"): the tiles of making a hero wear small pictures, as
`a-ways-in`, `a-question`, `a-ready-heroes`, `a-species`, `a-class` and `a-class-phone` draw them. Presentation only: no
rule changes; the mocks' `icons.svg` is the source of every drawing.

- **The seam.** `Icon` gains 30 pictures, each named for what it shows, never for what a rule system means by it:
  `Figures`, `Quill`, `Anvil`; `SwordAndShield`, `Bullseye`, `Wand`, `Mask`, `HeartInHand`; `Axe`, `Lute`, `Sun`,
  `Sprout`, `CrossedSwords`, `Lotus`, `Helm`, `Bow`, `Dagger`, `Spiral`, `Eye`, `PointedHat`; `Wing`, `DragonHead`,
  `Beard`, `Leaf`, `Mushroom`, `StandingStone`, `Clover`, `Laurel`, `Tusks`, `Horns`. `Creation.Choice`,
  `Creation.Door` and `Creation.Question.Answer` gain `icon`, defaulted to none, so a rule system that names none (d6,
  which draws no making at all) and every step that names none (backgrounds, scores, skills, a level's picks) look as
  before.
- **D&D's pictures** (`DndView`, `creation`'s `Pictures`, by content name as the classes' pitches are, so a book's
  species and classes are pictured as the shipped ones; one with no drawing has none). The ways in: a ready hero
  `Figures`, a question `Quill`, building one `Anvil`. The play styles: up close `SwordAndShield`, from afar `Bullseye`,
  with magic `Wand`, sneaky `Mask`, helping friends `HeartInHand`. The classes: barbarian `Axe`, bard `Lute`, cleric
  `Sun`, druid `Sprout`, fighter `CrossedSwords`, monk `Lotus`, paladin `Helm`, ranger `Bow`, rogue `Dagger`, sorcerer
  `Spiral`, warlock `Eye`, wizard `PointedHat`. The species: aasimar `Wing`, dragonborn `DragonHead`, dwarf `Beard`,
  elf `Leaf`, gnome `Mushroom`, goliath `StandingStone`, halfling `Clover`, human `Laurel`, orc `Tusks`, tiefling
  `Horns`. A ready hero and a pregen wear their class's picture, as `a-ready-heroes` draws them, wherever they stand.
- **The drawing.** Each is a `Glyph` of the book's family, ported from `icons.svg` (circles as arcs, mirrored halves
  written out), drawn at 24dp, its grid, so its lines fall crisp (`Sizes.tilePicture`), before the tile's words and
  centred on them (`creation`'s `Pictured`), in the accent's ink, or in foil on the chosen leather; read out as
  nothing, the tile's name being read. A pictured tile's margins are a little narrower (12dp at the start, the
  drawing having its own air, and just clear of the foil check at the end), so "Dragonborn" keeps its line whole in
  a desktop's three columns in the title face, which is never set under 20 (CI's first pictures broke it mid-word;
  shrinking the name to fit was tried and refused for that rule). The seals, number keys and touch targets are
  unchanged.
- **The recorded views.** `creation-ways-in`, `creation-species` and `creation-class` carry each tile's picture, the
  one field a recording keeps only where there is one, so every other recording reads as before; the live session is
  compared with them as before.
- **Tests.** `PicturesTest` (dnd-view: every class and species by name, and one with no drawing), the recorded ways in,
  species and class compared with the live session (`RecordedMomentsTest`, `RecordedHeroBuiltTest`: every door, answer,
  ready hero, pregen, species and class pictured, a background not), `RecordedCreationTest` (the reader),
  `CreationTest` (a tile no system pictures has none), `TilePicturesTest` (a way in, an answer and a pick drawn with
  their pictures, a tile with none without, and the picture read out as nothing), and every picture of the ways in,
  the question, the heroes, the species and the class at both sizes.
- **Validator's round.** 15 defects planted; three lived. A swap of one picture for another in the UI's `Icon` to
  `Glyph` mapping (horns drawn as tusks) has a test now (`TilePictureGlyphsTest`, each tile picture drawn by the
  drawing of the same name). A pictured tile's margins and the picture's foil on a chosen tile are held by the
  screenshots alone, as the look is.
- **Owner questions** (each built as recommended, easy to change):
  1. The heroes an answer leads to: with their class's picture (built, recommended: one hero tile looks the same
     wherever it stands, as `a-ready-heroes` draws it), or bare, as `a-question` draws them.
  2. A picture on a background's tile: none (built, recommended: no mock draws one), or one each, from the same set.
  3. The pictures' size: 24dp on every width (built, recommended: the drawings' own grid), or larger on a phone, as
     `a-class-phone` draws them, at the cost of the label's room in a two-column row.

### #391 L-a in detail: a lost attack re-targeted on the board, and the fight's lines on a phone's sheet

From #391's "A lost attack re-targeted (#357)" bullets, under #357's approved design; no new screen.

- **Re-targeting on the board** (dnd-view `board/Spots.kt`, `Aims.kt`, `Fights.kt`). Asked where a lost attack goes
  (`ChooseRetarget`), each foe it may go to answers on the square it stands on: a spot with its option, said as the list
  words it, costing nothing, and landing on that square alone (`area`), as an area aimed does. So the board washes the
  candidates' squares, a click (or Enter under the cursor) on one sends the attack there at once, a first tap by touch
  shows it with Confirm on the sheet and a second takes it, and the hero's token is not dragged onto one. The option
  list is unchanged, for the keyboard. Each candidate's token already held its option (`Aims.of`, from #357 slice B);
  `Aims.targets` now names the candidates too, so a foe the attack cannot go to says "<name> is out of the attack's
  reach." rather than "You have no attack left this turn", with no word of moving closer, since nobody moves before it
  goes. `targetOf` reads a turn's choices only, so it is not where a re-target is aimed. `ChooseLeap`, which the
  brief named as the model, is still answered in the list alone.
- **The fight's lines on a phone's sheet** (ui-compose `table/Play.kt`'s `Leaf`). On a phone or a tablet in a fight the
  sheet heads with the pick bar and whose turn it is, then the system's words for what happened since the last answer
  (a lost attack's line among them), then the refusal and the actions. The scene's own words, which the page repeats on
  every answer of the fight and which the board's room cannot spare, stay in the journal's story, as before. The lines
  keep at least two event lines of room and scroll (`FIGHT_LINES`); the actions take the rest, laid out by the page's
  `StoryAndChoices` as the desktop's panel is. With a line told, the lowered sheet shows the first action whole and the
  second only in part above End turn (it scrolls, and the handle pulls the sheet up); with none, the first two show
  whole as before.
- Tests: dnd-view `RetargetAimsTest` (7); ui-compose `RetargetOnTheBoardTest` (5), `PlayFightHolderTest` (one more),
  `FightSheetTest` (three more, and the scene's words still left to the journal with a line told); pictures in
  `FightPicturesTest`: `fight-retarget-desktop`, `fight-retarget-pointed-desktop`, `fight-retarget-phone`,
  `fight-retarget-tapped-phone`, `fight-lost-attack-phone`.

### #416 slice 1 in detail: the look tokens and the type scale

The owner's shared look system from #416 (2026-12-24), the look alone: same screens, same structure, no port change.
The core idea it serves: the player plays their own hero among AI-driven companions, so gold marks what is theirs.

- **Colour roles** (`look/Scheme.kt`, by day and in the dark). Ink for every word, heading and seal. Gold leaf for what
  is the player's own, chosen or gained, as ornament and never as words: `edge` (the gold rule, outlines, chosen edges,
  gold checks and marks, 3:1 on every page ground), `foil`, the gilt and brass, and `wash` (gold over the page: a chosen
  slip, a quiet button pressed). Red (`danger`, `dangerWash`) for danger and blood alone. Retired: `accent`, `label`,
  `fill`, `fillPressed`, `fillEdge`, `accentInk`, `success`, the four `selected*` and the three `wax*`; new:
  `inkPressed`. `cardEdge` now stands out at 3:1 from the page, its deep edge and the slip (#416's card-edge line).
- **Type** (`look/BookType.kt`, `TypeScale`). Four sizes: 14 Scaly Sans (labels in bold, small print), 18 Bookinsanity
  (what is read, choices, buttons, a tile's name in bold), 28 and 48 Nodesto (section and screen titles), and a phone's
  screen title at 36. Every one of Material's slots is set, so none falls back to Material's own face. Mr Eaves and the
  Scaly Sans Caps leave the play screens; `Faces` keeps them for the printed sheet alone (`Printed`, out of scope). The
  drop cap stays two lines tall, at 48. The 96 hero numeral waits for level-up's layout (#416 slice 4), its first reader.
- **Rhythm** (`look/Sizes.kt`). Every space between things is 8, 16, 24 or 40: `apart` 12 to 16, `pagePad` 48 to 40,
  `phoneMargin` 20 to 16, `letterPad` 32 to 24, `capGap` 4 to 8. The book's own geometry (its cover, bar, seals,
  medallions) is a size, not a space, and keeps its measure.
- **Buttons** (`look/ButtonLook.kt`, `BookButton`). Two looks, at least 48dp tall, corners of 6: `Primary`, filled ink
  with its words in the page's colour, and `Quiet`, ink words in a 1.5dp gold rule. Words in the book face at 18, no
  capitals. Filled became Primary; Plain, Text and Destructive became Quiet, a destructive one (`BookButton(destructive = true)`) writing its words in `danger` (owner, #416); Leather had no reader on main and went.
- **Seals and dice.** A seal is an ink disc with its number in the page's colour. An ordinary roll's die is the cover's
  dark with gold numbers; the highest and lowest faces keep gilt and leather.

How each use was re-mapped, by meaning ("the player's own, chosen or gained?" gold; "danger?" red; otherwise ink):

| Use | Was | Now |
|---|---|---|
| Titles, headings, a tile's or card's name, a group's label, the running head, actors in the rolls, the journal's scenes | `accent`, `label` (oxblood, brown; small caps) | ink |
| Icons beside words (rests, class marks, close, unfold, dice, lock, chevrons, sound) | `accent`, `label` | ink |
| Quiet button, drawer's close, stepper, pick group's pill: outline | `label` | `edge` |
| A chosen tile or save row (`BookCard`) | oxblood leather, foil words and check | gold `wash`, 2dp `edge`, gold check, ink words |
| A chosen pick's picture, the quill of the one choosing, done and saved checks, a hit's mark | `foil`, `accent`, `success` | `edge` |
| A gain ("+5"), a hit's word | `success` | ink |
| A foe's hit in the rolls, a foe first seen, an area spell's squares, "Ends the adventure" | `accent` | `danger` |
| The economy dots and the movement bar of the player's turn | ink / `label`; navy `Battle.ally` | `edge` while unspent; spent a `muted` ring |
| A target chosen on the board | `selected` | ring in `edge`; its count an ink badge |
| The open ribbon, the chosen segment, the Current pill, the journal's round badge | `fill` + `accentInk` | ink + page colour |
| A switch on, a slider's filled track, the tie under an opened pick, a drag handle | `accent`, `fill`, `label` | `edge` |
| A slider's thumb, the notice line, refusals, a ware's note | `accent` | ink |
| The Store's refused field (edge, label, why) and its unread-store notice (edge, glyph): a refusal, not danger | `danger` | ink |
| The phone bottom bar's selected tab label | `gold` | `leatherInk`; the glyph and rule stay gold |
| A button that deletes, removes or ends the adventure (`Destructive`) | danger's words and edge | `Quiet` with its words in `danger` (owner's answer on #416): Delete, Remove and the Confirmation's leaving answer; never a third look |
| The attack's caption across the board | Mr Eaves 17 | the book face at 18, so it wraps as before |

Counts: 48 reads of `accent` and 24 of the `label` role (the other `.label`s are data) re-mapped: 54 to ink (20 of
them by dropping the colour for the type's own, now ink), 2 to `muted` (a spent turn's mark), 13 to gold and 3 to red,
with `Battle`'s two area washes, read off `accent`, to red as well. The 29 `titleSmall` uses (Mr Eaves) and the 17
`labelMedium` (Scaly Sans Caps) now set Scaly Sans bold through the type; the 8 labels that borrowed the button's
capitals (`labelLarge`: the board's slips, a cue's slip, the dice's word, the next-fight chip, the rolls' round and
outcome, the journal's Now) take `titleSmall`.

- Tests: `ContrastTest` re-cut for the roles (text 4.5:1, graphics 3:1, both schemes, on parchment, the page's centre
  and edge, panel, slip, chosen slip); `TypeScaleTest` (every slot in the four sizes, the title face never under 28, no
  small capitals, no style in gold or red); `RhythmTest`; `ButtonLookTest` (two looks, their fill, edge and words, a destructive quiet button's words in `danger` and an ordinary one's in ink); `ContrastTest` also holds the red words on the page, its edge, a letter, and pressed;
  `OwnLookTest`, reading the UI's source: outside `look/` no colour or size written out, no type sized by hand but on a
  token, a die and a shrunk title, and no button of Material's; and anywhere, `look/` too, no words in gold: no text,
  text style, style copy or content colour given a gold role (`edge`, `foil`, `cardEdge`, `wash`, `gold`, `brass*`,
  `gilt*`) or a local value set from one, read to the call's closing bracket. Changed with the look: `ConfirmationTest` (the leaving
  answer is a quiet button, its words in `danger`, the keeping one's not), `StoryLinesTest` (the drop cap, now ink, is marked in the test's
  own colour to tell its pixels from the lines'), `TextSizeTest` (the heading's first line is measured, since the 48
  title wraps at the largest text). Every golden re-recorded.
### #391 objects: an attack on a map object in the rolls, and its wound words

From #391's "Map objects (#356)" bullets; no new screen and no port change.

- **Rolls against an object** (dnd-view `roll/Rolls.kt`). `RollReported.Against.Object` is listed as a creature's attack
  is: the action against the object's name ("Longsword → the supply cart"), the math against its Armor Class ("12 + 5 =
  17 vs AC 15", with ", natural 1" or ", natural 20" where the die decided it), a hit or a miss, the d20 that counted.
  The hero's own lands on the roll strip as any roll the hero throws does (`Thrown`). `ObjectDamaged` is a "Damage
  taken" row under the object's name, with its amount alone (the event keeps no type and no critical) and never a
  foe's; `ObjectDestroyed` lists no roll, as a creature's fall lists none. The object's name is `Names.objectOf`'s, its
  map's `name` when it has one.
- **Wound words for objects** (dnd-view `choice/SmallPrint.kt`). The small print of a smash says how broken the object
  looks in #356's Q3 words, "unhurt", "hurt" and "badly hurt", not a creature's "wounded" and "bloodied"; at 0 Hit
  Points it is "destroyed", though a destroyed object is not offered.
- **Left for later.** The cues for objects (`cue/Cues.kt`) and aiming Smash on the map (`board/Aims.kt` `targetOf`) wait
  on #356 S3e: `Board.things` is not on the port, so the board draws no object yet.
- **Pictures.** None: no shipped map has objects, so no recorded view reaches a roll against one, and the roll strip
  and Rolls tab draw it with the code they draw any roll with.
- Tests: dnd-view `ObjectRollsTest` (6, one of them the rules playing Hollis Brand's smash at the cart and the view
  listing what came of it), `ObjectWordsTest` (two more).

### #321 An adventure's licence and the narration notices

From #321 and the owner's ruling of 2026-12-25 (a real `licence` field, an SPDX id, not reused `attribution:` text).

- **The manifest's `licence`** (content-yaml `ManifestReader`, `Spdx.kt`). An adventure may name its licence as an SPDX
  licence expression: ids joined by `AND`, `OR` or `WITH`, in balanced parentheses. Anything else is a flaw ("must be an
  SPDX licence expression such as GPL-3.0-or-later"); a list, map or null is told its shape. Only the shape is checked,
  not the SPDX licence list (`shortcut:` in `Spdx.kt`). A rules plugin names its licence in its `attribution`, as the
  SRD's asks, so `licence` there is an unknown key. A missing `licence` is null.
- **About** (content-yaml `CreditLines.kt`). An adventure's credits are its attribution, then "This adventure is licensed
  under <licence>. Its art and sounds keep their own licences.", then its pictures and sounds. goblin-ambush and
  haunted-house name `GPL-3.0-or-later` and no attribution.
- **checkPack** (content-yaml `CheckPack.kt`, `PackFinding.NoLicence`, owner's ruling of 2026-12-25). A shipped
  adventure that names no `licence` is an issue; a `distribution: private` adventure is exempt, and its About shows no
  licence line while it names none. Done: the book adventures are private, so checkPack over the books stays at 0.
- **Notices** (`reroll-tools/notices`, `Narration.kt`). `THIRD_PARTY_NOTICES.md` lists every narration clip the shipped
  adventures carry, with its voice, its model (Kokoro-82M), the model's licence (Apache-2.0) and source; `checkNotices` keeps it current and the
  desktop's `BundledNoticesTest` holds it to the clips the installers carry.
- Tests: `ManifestKeptTest` (2), `ManifestShapeTest` (2 more, and 2 shapes), `ShippedPluginsTest`, `PluginCreditsTest`
  (1), `LicenceCheckTest` (2), `ShippedCreditsTest`, the notices tests and `BundledNoticesTest`.
- **Edge cases** (the five lines left on #321). A blank `attribution` (`""`, `"   "`) is a flaw ("must not be blank")
  for every kind of plugin, so About never shows an empty credit. A `licence` is kept trimmed. `Spdx.kt` takes `WITH`
  only after a licence's id, never after a closing parenthesis, and then exactly one exception id (no parenthesis, no
  second `WITH`, no `+`); and it accepts `DocumentRef-<id>:LicenseRef-<id>`, a licence another SPDX document defines,
  while a `DocumentRef-` naming anything but a `LicenseRef-` is a flaw. Each clip's entry in `narration/index.yaml`
  records its `model`, which the narration tool writes for each clip it reads (`NARRATION_MODEL`) and an Ogg clip
  listed beside an mp3 takes from it; the notices credit each clip to its own model, by the licence and source they
  hold for that model, and refuse a clip its index does not list with a model, or one read by a model they do not
  credit. The shipped indexes record Kokoro-82M for every clip. Tests: `ManifestCreditTest` (6), `NarrationNoticesTest`
  (3), `NarrationTest` (2 more), `NarrationFilesTest` (1 more).

### #416 (b) safer routes on the board: the shorter way that provokes

On lane85b's port (`Combat.Board.Spot.shorter: Way?`), owner-approved shape; no port, engine or rules change.

- **Default.** A click on a square, a second tap on touch, Enter on the board's cursor and Confirm on the sheet take the
  safe way (`Spot.answers`), as before.
- **The shorter way's button** (`board/ShorterWay.kt`). Where the square pointed at, tapped once or under the cursor has
  a shorter way, a button stands beside it: `Way.cost`, the hatch a square giving an Opportunity Attack is marked with,
  and `×N` when it gives more than one. A fingertip at least either way, read out as `Way.said`, it sends `Way.answers`
  (as `Spot.shorterWay`, which `PlayHolder.walk` takes beside the board's own spots). It stands after the square, or
  before it where that runs off the board, past the cost's slip where the slip reaches beside the square (small phone
  squares), always inside the board's frame, so on a phone never under the sheet. A touch board's zoom row keeps clear
  of it as of the slip (`zoomRowAt`'s `shown`). It is not shown while the hero's token is dragged. It stays while the mouse leaves the square for it, and goes as another square is pointed at or a tap lands elsewhere.
- **Drag.** The hero's token dragged across a square only `shorter.route` crosses, not the safe route, takes the shorter
  way; any other drag the safe way.
- **Drawing** (`Pointing.kt` `drawRoute`). The shorter route is dotted in `riskyRoute`, under the safe route's dashes
  (red where it provokes), so the two read apart without colour. Tapping a line chooses nothing: a tap goes to its square.
  By candlelight, where the red is pale, each dot is ringed dark (`Scheme.routeHalo`) so it stands out at 3:1 from the
  light map; by day there is no ring, the dark red itself standing out at 3:1 or more.
- **Keyboard and phone list.** Unchanged: lane85b lists `K10 (25 ft, the shorter way, gives an Opportunity Attack)` right
  after the safe option. The Legend gains "Shorter way, gives a foe an Opportunity Attack" (a dotted line) only where a
  spot has a shorter way.
- Tests: `ShorterWayTest` (click, second tap, the button on desktop and phone, its name, size and place, no button on a
  one-way square, drags along each way, no button while dragging, the legend line both ways, `shorterWayAt` with and
  without the slip, `×N` only past one), `ShorterRouteDrawnTest` (pixels: round dots three widths apart in the risky red,
  the dark ring in the dark and none by day, the legend's dotted sample), `ZoomRowPlaceTest` (the row clear of the
  button), `ContrastTest` (the dots at 3:1 beside them by day and in the dark), and `PlayFightHolderTest`'s walk of the
  shorter way.

### #416 the bar's buttons named by their words

From #416's high line (mock `docs/ui-mocks/polish-audit/01b-bar-button-labels.png`): the bar's buttons were glyphs only,
named by a tooltip and a screen reader alone. No port change.

- **Where the words go** (`frame/WordPlace.kt`, chosen by `TopBar`). The bar tries each way in turn on a copy it
  measures and never places: every word beside its glyph, else under it, else the glyphs alone, and draws the first
  whose whole row (the vitals, the steps of making a hero or the game's name, then the buttons) fits its width. So the
  words never take the room of what stands beside them: the vitals keep their figures by their labels (`Vitals` asked
  for its whole width with no bound), and the step being made stays in view. The same rule holds at every width: a
  wide desktop sets them beside, a tablet under, and a phone's Menu, the only button on its top bar, beside where it
  has room; at 175% the narrowest desktop and a phone fall back to the glyphs. There the glyph is the short form of
  "Text must fit" (`docs/ui-mocks/no-slop/PLAN.md`): each button with its word given way shows its name in a tip, as a
  button with a key shows its name and key, under the pointer, while it has the keyboard, or for a second and a half
  once a fingertip is held on it (its long press, offered only there). Narrower padding does not
  win the room: at `Sizes.near` a side the five words still do not fit at 840dp and 175%, and with none they touch
  the ring.
- **The button** (`frame/BarButton.kt`). Beside: `Sizes.margin` at the sides and `Sizes.near` between, a fingertip
  tall. Under: `Sizes.margin` at the sides and `Sizes.near` above and below, so the word stays clear of the stadium's
  curved ring. `labelMedium` on one line in the button's own ink (the leather's ink, or the leather on the gilt of an
  open drawer, never gold words), faded with its glyph where the button is unavailable.
- **Words.** Rest, Party, Journal, Save and Menu, and Back while a hero is made. Save shows "Save" and is still read
  out as "Save the game"; each button is read out by its name as before, the word adding nothing a screen reader hears.
- **Unlike the mock**, the words are in the theme's `labelMedium`, as the phone's bar at the foot names its buttons,
  not letter-spaced small caps: `look` has no small-caps label (`BookType`'s `labelLarge` is a book button's words).
- Tests: `BarWordsTest` (the words drawn, read from the word itself; beside a desktop's glyphs and a fingertip tall at
  the largest text; Journal's the widest; under a tablet's glyphs; clear of the ring both ways; Save's faded once the
  story has ended; the words giving way on the narrowest desktop and on a phone at the largest text, and the vitals
  keeping their labelled figures there; a button whose word gave way named in a tip under the pointer and while it has
  the keyboard, its key with it where it takes one, and while held under a fingertip, put away after a while; no long
  press where the words are shown; one showing its word and taking no key showing no tip; a phone's Menu named where it
  has room; Back and Menu named while a hero is made and the step being made in view at the largest text; Menu named off
  a run; nothing cut or under a fingertip). Every screen whose bar changes has its golden recorded again.

### #391 terrain and light: shallow water and dim light drawn apart, and bright light in the legend

From #391's "Board terrain and light" bullets (the #390 review); ui-compose only, no new view member.

- **Water and dim light told apart by pattern** (`board/Squares.kt`, `look/Battle.kt`). Both were a grey-looking wash,
  shallow water `Battle.water` and dim light `Battle.dim`, so on a phone or in greyscale they read alike. Each keeps
  its wash and gains a pattern of its own:
  - **Shallow water** is crossed by wavy ripples (`Scheme.ripple`), `Battle.hatch` apart, rising and falling
    `Battle.rippleHeight`, each a hatch long: the party's deep blue on the day's parchment, lifted halfway to the ink on
    the night's, where the deep blue would sink. Their waves are in step from the board's left edge, so a row of water
    squares ripples as one line and the waves stay put as the board is panned. Like the hatch, they keep their size on
    the screen as the board zooms.
  - **Dim light** is stippled with dots (`Battle.stipple` apart, `Battle.dot` across, each row set off by half) in the
    page's ink (`Scheme.stippled`), so they read on the day's and the night's parchment.
  - Lines across for water and dots for dim tell them apart without colour, in greyscale too, on the bare parchment
    and over a battle map; the legend's swatch is the same drawing over one square. Deep water, darkness and bright
    light keep their washes, which differ in strength from these.
- **Bright light in the legend** (`board/Legend.kt`). A light's `Lit` squares are named "Bright light" (`LIT`), only
  while the board has them. The light is listed brightest first, so bright light stands beside dim light, then
  darkness; the other marks keep the ground's order.
- **Tests**: `WaterAndDimSquareTest` (7) draws each square alone at 4x and reads its pixels: water's marks, in
  greyscale, are six ripples, each running the whole square and rising and falling; panned by part of a wave, the
  square draws the same; its ripples stand out from the wash by WCAG's 3:1 for a graphical object on the day's and the
  night's parchment. Dim light's marks are dots, at least 72, each narrower than the space between them, each row set
  off by half from the one above, together covering under a quarter of the square, which reads as its soft shade. `LegendTest` (8, 2 more): bright light named with lit squares and not before, and the
  order water, bright light, dim light. Mutants, each killed: no ripples, no stipple, ripples for dim, stipple for water,
  ripples half across, waves tied to the screen, flat ripples, rows of dots aligned, fat dots, a faint ripple, the
  night's ripple not lifted, bright light never named, always named, and the ground's plain order.
- **Pictures** (`FightPicturesTest`): `fight-light-and-water-desktop` and `-phone`, the wizard's Light on a bare grid
  with a strip of dim light down its east edge and a pool of shallow water past it. No shipped map has water or dim
  light yet, so the fixture (`theLightBesideDimAndWater`) adds those squares to the recorded `combat-lit` board. The
  phone's is fitted whole, as it opens zoomed on the hero; a phone's sheet has no legend, as before. Changed, for the
  legend's "Bright light" alone: `fight-lit-desktop` and `fight-no-attack-left-desktop`. No other golden has water
  or dim light.

## 7. Ownership and parallel work

- **This Mac** runs the engine slices 26 to 31 and the U slices in the order of the diagram: U0 now; 28 beside 26
  (28 needs only 23), then 27 and 29, so the first playable build (U2) comes right after 29. 30 and 31 can follow the
  shell slices, since no screen needs the bot.
- **The D&D Mac** runs D13 to D30 and owes `DndRecords`, `adapters/output/dnd-view` and the D&D root (4.3). It can build
  `dnd-view` member by member as U7 to U9 define the `shown` types, against the recorded fixtures.
- **Shared hot spots**: `Session` and `BoundTable` (U7, U8, U9 and the D&D Mac), the composition roots, `CLAUDE.md`
  and `architecture.md`. A slice that edits one claims it as `architecture.md` 7.2 says.

## 8. Proposed rules for `CLAUDE.md` (UI code)

Added to `CLAUDE.md` ("UI code") by U0, after the owner answered decisions 1 to 5 and 15 (2026-12-07), with
what U0 settled: the width class's breakpoints, the Android compile, and how a screenshot baseline is accepted. The
proposal as it was:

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
> - Every screen has a phone layout as well as a desktop one, chosen by the width class.
> - The UI's code is shared (`commonMain`): no desktop window, AWT, Java sound, `java.io.File` or `java.util.prefs`
>   in it. Sound, files and preferences go through ports or `expect`/`actual`; only `reroll-app/desktop` holds desktop code.
> - kotlinx-serialization appears in `adapters/input/ui-compose` only if the navigation library's typed routes need
>   it, as the adapter's own choice; the architecture check allows it there and nowhere else in the UI.
> - Every control is reachable by touch (a target of at least 48dp, nothing only on hover or right-click) and by
>   keyboard in a sensible order, has a screen-reader label and a visible focus ring, and text meets WCAG AA
>   contrast.
> - Tests: holder tests and Compose UI tests by rule 9, with hand-written fakes of `Session` and the ports; a
>   screenshot test for each screen state a slice builds. Screenshot baselines come from Linux CI only.
> - A UI slice sends the owner each new or changed screen beside its reference in `docs/ui-reference/`.
> - Nothing depends on one OS: no system voices, no native-only API without an equivalent on the other platforms
>   (macOS, Windows and Linux now, Android and iOS later).

## 9. Tracker body for #239

To paste over the issue's body:

```markdown
Tracks the player-facing half of the Kotlin game: a Compose Multiplatform app, desktop first and mobile compatible from the start (shared code, a phone layout, touch first-class), so
an Android and iOS port can follow the desktop release. Plan: `docs/ui-slices.md`; owner decisions: `docs/ui-decisions.md`; the reference
screens with a critique: `docs/ui-reference/`.

- [x] Plan the UI slices against the application layer's use cases
- [x] Owner answers decisions 1 to 15 (`ui-decisions.md`), 2026-12-07; follow-ups: the spikes for 9 (done: our own Compose die) and 11 (done: re-decided, our own sound port with each platform's Opus decoder), and the updater's design for 14
- [x] U0 The look and the frame, in shared code with a phone layout
- [x] U1 Menu and setup: cards with covers, a filter past a handful, the setup screen (`SettingsFor`, `ReadPicture`)
- [x] U2 The game screen: a d6 adventure in a window — first playable build (U2a), and its polish (U2b: decision 7's painting, quiet transitions, a two-line drop cap, the window's title, the choices in view on a phone); the ending's tally moves to U10, the window's size kept to U5
- [x] U3 Saves: save, load, continue, autosave, delete, restart ("U3 in detail")
- [x] U4 The journal, notices and errors: Story and Leads in a drawer (Ctrl+J), and the notice line ("U4 in detail")
- [x] U5 Sound (our own port, Ogg Opus), ambience, music, effects, narration clips, the Sound drawer, preferences and the dark scheme ("U5 in detail")
- [x] U6 Installers for macOS, Windows and Linux, and free automatic updates ("U6 in detail"; the release key is the owner's to make)
- [x] U7 The shown seam: `SystemView`, log lines, grouped choices, sheets (after 31); the drawing landed with U2
- [ ] U8 D&D's screens against recorded data: sheets, creation, card, shop, camp, level-up, rolls
- [ ] U9 The board against recorded data: map, tokens, move by click, tap or drag, actions, die (our own Compose die), keyboard
- [ ] U10 D&D in the window — parity with the reference set (needs D13–D30, D29's file adapter, `DndRecords`, `dnd-view`, the D&D root)
- [ ] U11 Library, store, content folder, printing
- [ ] U12 Parity sweep and the black-box gate
- [ ] R1 to R5 The restyle to option A (decisions 16 to 18): R1, R2, R3a, R3b, R4 and R5 built ("R1 in detail" to "R5 in detail"), with what R4 left out for want of the seam built after it ("Seam shields in detail")
- [x] N0 No-slop slice 0 (text must fit): the fit check slice 2's `ActionRowsTest` had is lifted to `fixtures/Fit.kt` (`textsThatDoNotFit`), which reads every placed text and tells it cut short with an ellipsis, cut off past its lines or below, a line wider than its box, cut off by a clip other than a scrolling surface's or the board's frame, out of the window where nothing scrolls it, or over another text of its own pane (a drawer lies over the page by design; the hero card, a pane for the screen reader only, sits beside the page and is no layer); `FitCheckTest` proves each check can fail. The stress fixture is `longer()` and `LONG_NAMES` (the mocks' `fit/check.js` list) and `RecordedView.of(name, stressed = true)`; `FitTest` draws every screen (shelf, setup, ways in, ready heroes, species, hero card, story, fight and spells, board slip, reaction prompt, the journal's three tabs, sheet, saves, store, stall, library, Menu, About, camp, level up) on a desktop and a phone at 100% and 175% text. The screens that clip today are `@Ignore`d with their reason, each a line on #416. Its one survivor, a line wider than its box, no input reaches: Compose breaks a too-long word, and a text that may not wrap is read back through the semantics laid out wrapped, so it is told cut off below instead; the check stays for a Compose that reads it back unwrapped. Validation found the pane rule hid a hero card drawn over the page (mutant Q3, survived); the rule now leaves the hero card out, and `FitCheckTest` tells a text over it
- [x] N1 No-slop slice 1 (decisions D1 and D3 of the no-slop plan): reading surfaces flat and straight (the folio casts no shadow, the story's choices are flat lines on hairlines, the moment over them lies flat, the leads are lines, not cards), and the ruled page (`look/Ruled.kt`: `ruled()`, `onRule()`, `ruled(style)`), whose rules are a reading line apart and carry every baseline of the journal's story, rolls and leads, at every size of type and text size; `OwnLookTest` refuses a tilt, a shadow, an elevation, a lifted slip or an overlap on a reading surface. The story's event row and a roll's die (`Kept`) keep `onRule` though no test can tell it gone: their words are exactly one rule tall and start on a rule already (the die's face is set as large as the roll's words, and its 20 dp picture is shorter than a rule down to text at 0.77 of its size, below any phone's or computer's smallest setting), so each guards only a row a later change makes taller
- [x] N2 No-slop slice 2 (decision D1): a fight's actions are flat numbered rows on the DM's screen, the one row (`Choice`, `CHOICE_ROW`) the reaction prompt, the spells and the story's choices share; a row shows the choice's label and small print as the view gives them, and the seal of its number key only where keys are named (`LocalKeyNames`), so a phone names none and gives the words the room; the seal is flat ink, the desktop's panel and the phone's sheet lie flat beside the board under a hairline, and the turn's end at the sheet's foot lies flat on it (no `Pinned` lift); `OwnLookTest` guards `Battlefield.kt`, `AimedAt.kt`, `PickBar.kt` and `Seal.kt` and refuses `Pinned` on a reading surface; `ActionRowsTest` proves the rows fit, words neither overflowing nor overlapping, with the no-slop stress names at desktop and phone size and at 100% and 175% text. The view carries no reach or range for an option, and its damage and bonus only inside the small print's words, so the rows show no column of their own for them. `DmScreenHairlinesTest` reads the hairlines under the sheet and beside the panel, and the foot's hairline and padding, from the pixels on every machine (it kills the validator's v05, v06, v09 and v16, which the CI goldens alone had caught)
- [x] N0a Fit fixes (#416, the seven spots slice 0 found): `FitTest`'s 34 ignored tests are on again, all 88 pass. A medallion's letter is sized from its disc (`LETTER_SHARE` of it, in `Medallion`), not the player's text size, so the bar's, the hero card's and the level-up list's letters never outgrow their circles; a token's initials are fitted (`TextAutoSize`) to `Battle.INITIAL_SHARE` of the disc its rings leave, the same size at any text size, down to a speck on a token its rings all but fill (`TokenInitialsTest`). A pick's line under its label wraps and the tile grows, so a ready hero's line and a spell's small print show whole. A pick's details fold to the whole paragraphs that end within their six lines, the first at least, never a paragraph cut short (`DetailsFoldTest`). A cover plate's title is lettered as at the book's own text size (`atTheBooksSize`), set smaller until it fits down the plate as well as across, its lines closing up as it shrinks, and left off a plate too small for it even so (`FittingTest`). In the real game the shelf's shipped adventures have cover pictures, so a plate's title is reached only by an adventure without one; the desktop shelf at 175% draws its covers small but whole. Mutants: 13 plus three controls, all killed after four survivors of the first batch got a test each (the fold's first-paragraph fallback, the plate's height check, the plate lettered at the player's size, the lines kept apart as a title shrinks).
- [x] N2b Phones name no key on any screen: `Seal` itself draws nothing where no key is named (`LocalKeyNames` null), so the saves, Tam's stall, the Store's list and every numbered `BookCard` (ways in, camp, shelf, setup, picks) give the seal's room to the words on a phone, as the DM screen's rows already did; the number keys still pick on a desktop. `SavesTest`, `StallTest`, `StoreTest` and `BookCardSealTest` show a seal with key names and none without; `SealOnAPhoneTest` proves a phone's seal takes no room at all (no placeholder, the 11th and 12th keys too) and leaves no ring on a card's corner, from its size and its pixels, and the saves', stall's and Store's words start where a phone gives them, with no room kept for a seal
- [x] N3 Fight rows' columns (#416, UI half; the port's `Choice.figures` and `ChoiceGroup.note` come from the D&D track): a choice with `figures` is drawn as a fight row, the number seal where keys are named, the action's name, its reach · effect under it, and its odds at the trailing edge, written by `written` as "+4", "−1" or "DC 13 Dex" (no other sums, no parsing, no hit-chance word); a foe's row, its odds null, leaves that column empty; a choice without figures (a tactic, a story's choice, a reaction) is drawn exactly as N2 draws it. The row's `detail`, now only what sits behind the tap, shows while the row is hovered or focused, or while its own disclosure is opened: a fingertip's target apart from the row's press (`MORE_ABOUT` and the name, read as `DETAIL_HIDDEN` or `DETAIL_SHOWN`), whose press chooses nothing. A screen reader reads the row's full label, then its figures. A group's heading carries its note ("Level 1 spells · 2 slots"), kept when `PlayScreen` narrows the groups to a picked fighter. `ActionRowsTest` checks the odds' writing, the columns, the unchanged row, the hidden detail and its disclosure, the foe's row, the note, no key named on a phone, and the fit with the stress names at desktop and phone size and 100% and 175% text; the recorded fight views carry the D&D track's figures, so the tests and the fight goldens draw real rows; tests that found a fight row by its label find it by the name it is drawn with (`shownAs`), and those that counted a board's words or a token's read-out leave the rows out. Goldens `fight-figures-desktop` and `fight-figures-phone` (a row's detail opened). Where two rows of a turn share a name, the D&D track gives each its `aim` (the label's own words after the name, such as "lowest HP first" or "Corin Vale (8 HP)"), drawn after the name in smaller type and wrapping after it if need be, so the three Magic Missile rows and the two Mage Armor rows read apart; a row without an aim shows its name alone. The row's open detail is kept by its option, so another action drawn in its place starts closed; the seal tops the row and the odds share the name's baseline however tall the opened detail makes it; the disclosure's focus ring is drawn inside its target. `ActionRowsMoreTest` (the validator's) checks a name-only row, a row with no detail has no disclosure, the disclosure's role and turning mark, the note on its own group only, a figured row that ends the adventure, the hidden detail left out of the read-out, and a replaced row starting closed.
- [ ] N3s No-slop slice 3 (D10, D11, D13): seats and portrait tokens. The shown `Sheet` gains the owner-approved `health: Sheet.Health(current, max)?` (#416, slice 3 PORT A), its `share` the bar's fill, which D&D fills from the actor's Hit Points and maximum. The party under the plate sits in `Seats` (`table/Seats.kt`): the player's own seat, the first of the party, in the middle as the a-fight mock seats it (`seated`: the companions' earlier half, rounded up, to its left, so with three companions the player sits third), rimmed in gilt with a larger portrait and "you"; each seat names its member by the first word of their name (`shortForm`, the whole name on hover or a long press and to a screen reader), with a bar of hit points (gilt for the player's own, ink for a companion's, never red) over the sheet's first figure; a phone's story page seats the party at its foot, without portraits, but while a hero is made or a level's pick is. In a fight the seats take the turn order's place (the owner, 2026-12-27, after the a-fight mock): they sit under the board, each tagged with its place in the turn order as an outlined ordinal (`board/TurnTag.kt`, "1st", "2nd"…, filled with ink, never gold, on the turn's own) and read out with it, and the fighters with no seat, the foes, stand in a slim column at the board's right edge with their own tags (`TurnColumn`); `TurnOrder` is gone. A token's ring of health is gold only for the player's own token, parchment for a companion's and red for a foe's, and the one whose turn it is wears an ink ring (not gilt), so gold stays the player's. Tokens already fill one square from the encounter's squares (D11). The SRD rules plugin ships a game-icons.net silhouette for each of its twelve classes (CC BY 3.0, credited in its `assets/credits.json`), indexed by class with no species; `ClassPictures.of` falls back to the first picture of the class alone after the class's own, so a hero with no portrait and no book art for their class is shown by their class's icon. D&D shows an actor by one likeness on its sheet and its token alike (`likenessOf`: its pregen's portrait, else its monster's token, else the picture of its class and species, book art first), so a seat and its token match and initials are only the last fallback (the owner, 2026-12-27, replacing the earlier initials-on-tokens decision).

- [x] N10 Path preview's reach warning (#416, decision D12; the port member owner-approved): a square to walk to carries the system's words for the foes the party sees that its default walk gives an Opportunity Attack (`Combat.Board.Spot.warning`, D&D's `Walking.warning`: "Leaving the reach of Goblin Warrior: it may strike you", several named "A, B and C: they may strike you", none where it gives none, a hidden foe never named), drawn as a second line of the board's slip under the walk's cost, so it is read before the walk is taken by touch as by the mouse; on a phone Confirm already says the walk gives an Opportunity Attack, so the sheet's foot does not repeat the warning (the orchestrator's review). The slip is at most the frame's width less a gap each side, its words wrapping inside it, and moved in from the sides to stay inside the frame (`slipAt`). It stands on the first side of the square, over, under, left, right, that lies inside the frame and covers neither a token nor the zoom buttons where they stand before it is shown; else the first that covers no zoom button; else over or under as before (`slipPlace`, after the dice pill's `pillAt`). On a phone's small board a two-line slip past the goblin chief fits only over its square, where it grazes his token. No mock draws the warning (a-fight.png and p-fight.png show only the cost); the slip keeps the cost's look and adds the warning under it in the body's small type

- [x] N6 No-slop slice 6 (decisions D6 and D8, owner-approved with its ENGINE and PORT parts): a foe's Armor Class and a check's DC stay behind the DM's screen, and odds are told in words. Behaviour changed on purpose, for D6: the journal's roll rows (`Roll.math`) end at the total ("14 + 5 = 19", ", natural 20" kept), never " vs AC 15", " vs DC 12" or a death save's " vs 10"; the story's roll lines read "rolled 12, total 15, success." without "against DC 15" or "against AC 15"; Hide, Break free, Stabilize and Escape name their skill and no DC (a Grapple's and a Shove's DC is the player's own and stays, as do the player's own bonuses, spell save DC and Armor Class); the small print of Hide, Study and Stabilize names no DC, and an object on the map is told only by how broken it looks ("Hurt"), its AC gone; `Combat.Fighter.armour` is removed from the port with its line under "Aimed at", as nothing may show a foe's AC (Study's learned AC in its roll line stays, for slice 7). For D8 the engine works out each choice's chance on a party member's turn (`Odds`, `DndState.oddsOf`: an attack's `hitChance` with its likely edge, a single-target save spell's failed save, a Hide, Stabilize, Study, Escape or Break free check's `checkChance` with the edge `rollCheck` gives it, a Grapple's or Shove's failed save) and hands the band, likely above 60 in 100, a long shot below 40, else even odds; none for a foe, an area, several targets, a scroll, a feature or an object. The port carries it as `ChoiceGroup.Choice.band`; the UI writes it after a fight row's reach · effect ("thrown, 20 ft · 1d4+2 · even odds", as the mock), under a plain row's label, and in the row's read-out, while the player's "Odds in words" switch (Menu › At the table, kept as `odds-in-words` in the preferences, never a save) is on, as it is by default. "You need N" at dramatic moments is slice 12.
  A door forced has no odds: forcing it is a check against its `forceDc`, but whether and how its odds are shown waits for the owner (#416, "forcing a door").

Owed by other tracks: slice 26 keeps the keys only the UI reads (title, blurb, art, ambience, scene titles); slice 28's
format holds a save's card, and runs beside 26 so the first playable build comes right after 29; the D&D track owes
`DndRecords`, `adapters/output/dnd-view` and the D&D composition root; the Kotlin narration tool is built
(`./gradlew :reroll-tools:cli:narrate`).

Constraints: it must not depend on any one OS (Android and iOS included, for the
port); the look stays a Player's Handbook
page (parchment, the Solbera fonts, a leather top bar), improved where the reference screens are weak; every player action
goes through decisions and events, never hidden UI state. Each UI slice ships with screenshots of the screens it
builds or changes, beside the reference screens.
```

### #416 Character art: the books' art indexes, people's portraits on medallions and tokens

Owner decision 2026-12-25 (book adventures show the book's own character art, today's fallback kept); the port member
`Sheet.picture` owner-approved 2026-12-25.

- **The art index format.** An art index is a JSON (or YAML) list of entries, each a map of a `file`, a picture beside
  the index, and, any of them or none: a `kind` (`portrait`, `scene`, `map`, …, read by no game code), a `monster` (one
  content id: the monster's token), a `face` (`x`, `y`, `size`, numbers; below), and lists of names: `subjects`, `cover`
  (plugin ids), `chapter` (`<adventure>:<scene>`), `items` (content ids), `treasure`, and `people`, the persons the
  picture portrays, each `<adventure>:npc/<id>` or `<book>:pregen/<id>`. An entry that is a `portrait` may still name a
  `monster`: tokens never read `kind`. One id belongs in one entry; one picture may carry several ids. An index damaged
  in any entry gives nothing.
  - **The face** (owner-approved 2026-12-28). `face` is the square of the picture a token shows in its disc: `x` and `y`
    its middle, as shares of the picture's width and height, and `size` its side, as a share of the **width**, whatever
    the picture's shape. It holds the whole head, hat, horns and all, with the neck or shoulders under it: the head
    about half to two thirds of the square, since the disc cuts the square's corners off. Several entries may name one
    picture, each with its own face, as two monsters painted together. Content-yaml reads it with the entry's picture as
    one value, `Likeness` (`port/input/picture`: a `path` and a `Likeness.Face` or none), so whichever index wins the
    picture brings its own face, or none, never the losing index's; tokens, `people` and class pictures alike carry it
    through `ContentWords` and dnd-view's `likenessOf` to `Combat.Fighter.picture`. `Token` draws that square on the board
    and in the turn column (`squareIn`): one that reaches past the picture's edge is moved inside it, and one larger than
    its shorter side is as large as that side. With no face a token shows the picture's middle, as before. A face whose
    numbers cannot be one (`x` or `y` outside 0 to 1, `size` not above 0 or over 1) is left out, its picture kept, and
    the check tells it (`NotAFace`). The sheets' and the seats' medallions, the first-sight plate and the ready heroes'
    cards show the picture as they did, the face not used there. The shipped goblins give no face: each is drawn to fill
    its picture, and a closer square would cut off the crown that tells the chief from his warriors.
  - **Who borrows no picture** (owner decision 2026-12-27). An adventure's own index may also hold an entry with no
    `file` and one key alone, `noBorrowedPicture`: a list of those whom the picture of the monster whose stats they use
    does not show. Each is an npc of that adventure (`tale:npc/mill-keeper`), who then does not take their `statsId`
    monster's token as a portrait, or a fighter by its id in a fight, `<encounter>:<monster>-<n>`
    (`bridge-fight:ogre-1`: the first ogre that encounter fields), whose token is not its monster's. Every other fighter
    of that monster keeps the picture, and a picture `people` gives the npc still wins. A listed fighter is drawn as a
    plain head and shoulders (`Combat.Fighter.silhouette`, `Glyph.Silhouette`), the number its name ends in on a badge
    touching its lower left from outside, clear of the health ring, so two of a kind stay apart (`numberOf`), where
    one that only has no picture shows its initials, and its kind is left off the first-sight plate unless an unlisted
    one of its kind is there. A book's
    index is never read for the key, and the check tells one that holds it (`BookIndexBorrowers`), an npc that is none of
    the adventure's (`NoSuchNpc`) and a fighter none of its encounters fields (`NoSuchFighter`).
- **Where indexes are read** (content-yaml `yaml.art`). A plugin's own `assets/index.json`, and now the books' own,
  `<root>/assets/<book>/index.json` under every root that holds a plugin of the run (`bookIndexes`). Tokens and people
  come from the run's plugins first, the last to load first, then the books' indexes in name order; the first to name an
  id keeps it. Covers and chapter plates still come from plugin indexes alone.
- **Portraits** (`Content.Read.portraits`). Each person's picture: their `people` picture; else, for an npc whose
  `statsId` is a monster, that monster's token; else none. `ContentWords.portrait` hands it to dnd-view.
- **What shows it.** dnd-view fills `Sheet.picture` with the portrait of the pregen a party member plays as, and draws a
  pregen's token by its portrait before any monster token (`board/Tokens.kt`). The UI reads the party's pictures with
  the page's pieces; the party row under the plate and the bar's medallion (`GameBar.portrait`) show the picture inside
  the brass rim, clipped to the disc, and the initial, unchanged, where there is none or it cannot be read. No npc has a
  medallion on any screen yet, so the npc steps of the order reach no screen.
- **The ready heroes** (owner-approved 2026-12-26, port member `Creation.Choice.picture`). Behind "Pick a ready hero",
  a pregen's card carries its portrait (`WaysIn`, the same `ContentWords.portrait` as `Sheet.picture`); a hero of a
  class carries none. The holder reads the cards' pictures with the page's pieces, and the tile draws a read portrait in
  a medallion in place of its class's picture, which stays where there is none or it cannot be read; the tile is read
  out by its name, as before.
- **Class art** (owner decision 2026-12-26; port member `Creation.Hero.picture`, coordinator-approved). An art index
  entry may name `classes` and `species` (content ids, a class or species by each of its ids, as `phb:` and `srd52:`)
  and `primary: true`, the one picture that is its class's own. Content-yaml reads them, in the order tokens read the
  indexes, as `ClassPictures` (`Content.Read.classPictures`); `ContentWords.classPicture(class, species)` gives a
  picture of both, the primary among several, else the first; else the class's primary; else none. A species alone
  gives nothing, and no book names a book: a run with no such index, as the shipped SRD game, is unchanged.
  - A party member's `Sheet.picture` is their pregen's portrait, else the picture of their first class and species.
  - A ready hero's card: a pregen's portrait, else its class and species'; a ready hero of a class, its class and
    suggested species'. A class's card on the sheet: the class's primary (no species asked).
  - The hero being made: from the class's part on, the picture of its class and species in its medallion; on the
    species' part before it, its initial, since the class there is only the one suggested.
  - The UI reads the hero's and its picks' pictures with the page's pieces; a card's read picture stands in a
    medallion where its glyph was, and the hero's in its medallion where its initial was.
- **Left out.** The moment cards' members (`Card.Member`) carry no picture, so their medallions keep the initial;
  giving them one needs a port member of its own. Board tokens keep their order (a pregen's portrait, then a monster's
  token): a hero's class picture is not drawn as a token. A portrait picker for the hero being made is a later slice. Item pictures are read and
  checked only.
- **The check** (content-yaml `yaml.check`, `BookArtCheck`, and `ArtCheck` for plugin indexes). Each book's index is a
  list of pictures (`BookIndexNotAList`), each a file beside it (`BookIndexPictureMissing`, `BookIndexNotAPicture`);
  its monsters, items and pregens are content some run loads (`BookIndexNotLoaded`), its npcs some adventure's
  (`NoSuchNpc`, read as ManifestCheck reads them); and no id is in two of its entries (`ShownTwice`). A plugin's own
  index is held to the same people and two-entry rules.

### #416 Shelf cards: the cover is the card's ground

The owner's line on #416 ("Shelf cards"): the cover should be the whole of the card's background. Each adventure's card
now draws its cover over the whole card, cut to fill it (`ContentScale.Crop`), with a band of it clear above the words
and the words written over it on a veil at the card's foot (`Scheme.scrim`, the vellum at 90%, read by `ContrastTest`
over a black, a grey and a white cover in both schemes: ink 8.6:1 or more, the levels' muted 5.1:1 or more). A row's
cards keep one band height and one room for their words, as before, so a row stands level; the band is the card's width
at five to six on a tablet or a desktop, as the cover was, and two wide to one tall across a phone's card, where the
cover had been a small picture beside the words. A card with no cover keeps the leather plate with its title in the
band and its words on the card itself, with no veil.
