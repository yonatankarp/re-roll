# Re-roll in Kotlin: UI decisions for the owner

Section 1 of [`ui-slices.md`](ui-slices.md), the UI plan, on its own so it can be read in one sitting.

**The options as screens**: the overview pictures in `ui-mocks/` (`d6-overview.png`, `d7-`, `d9-`, `d10-`, `d13-`) show decisions 6, 7, 9, 10 and 13 drawn
as real moments of play, desktop and phone, side by side.

Each block below is one choice for the owner: what is being decided, two or three options in plain words, and a
recommendation. They are ordered by how early each one blocks work. Answer with a letter each (or "recommended").
All fifteen are answered (the owner, 2026-12-07), so U0, which needed decisions 1 to 5 and 15, can start. Three
answers leave work before their slice builds: a spike for 9 (U2 or U9) and for 11 (U5), and the updater's design
for 14 (U6).
Improvements that are plainly better and not a matter of taste need no answer: they are listed in section 3 of
[`ui-slices.md`](ui-slices.md).

Every decision was weighed again for phones and tablets (the "mobile compatible" rule below). Each one ends with a
**Mobile** line that says what that changed, or that nothing did. Where a recommendation moved, the line says so.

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

## Answer sheet

| # | Decision | Options | Recommended | Needed by |
|---|---|---|---|---|
| 1 | The UI toolkit | A Compose Multiplatform · B a web page in a window · C JavaFX | **Decided: A** (owner, 2026-12-07) | U0 |
| 2 | How UI slices are checked | A behaviour tests and screenshot tests · B behaviour tests only · C by hand | **Decided: A** (owner, 2026-12-07) | U0 |
| 3 | How a screen holds its state | A one state a screen, events up · B each widget asks the game · C a reducer framework | **Decided: A** (owner, 2026-12-07) | U0 |
| 4 | Moving between screens | A our own small stack · B Compose's navigation library · C a third-party library | **Decided: B** (owner, 2026-12-07) | U0 |
| 5 | Building the look | A Material underneath, parchment on top · B our own widgets from scratch | **Decided: A** (owner, 2026-12-07) | U0 |
| 6 | Screen sizes | A one layout that scales · B a layout for each width: phone, tablet, desktop · C full screen first | **Decided: B** (owner, 2026-12-07) | U1 |
| 7 | The game screen's layout | A a single column · B an open book, two pages (one on a phone) · C a stage with a dock below | **Decided: B** (owner, 2026-12-07) | U2 |
| 8 | Playing by keyboard | A today's keys · B today's keys and the whole board by keyboard · C B and screen-reader parity | **Decided: B** (owner, 2026-12-07) | U2, U9 |
| 9 | Motion and dice | A quiet transitions, a flat animated die · B rich, a 3D die · C no motion | **Decided: B**, the die our own Compose die after the trial (owner, 2026-12-07) | U2, U9 |
| 10 | Where the journal and sheets live | A drawers (sheets from below on a phone), made better · B a side rail always there · C full pages of a book | **Decided: A** (owner, 2026-12-07) | U4, U8 |
| 11 | Sound and narration | A our own sound port, clips only · B a multiplatform audio library, clips only · C A and narration made on the device · D no sound at first | **Re-decided: A**, Ogg Opus decoded by each platform (owner, 2026-12-07, after the audio trials; was B) | U5 |
| 12 | How D&D's views reach the UI | A generic views any system fills · B generic views, the board drawn by a D&D UI module | **Decided: A** (owner, 2026-12-07) | U7 |
| 13 | The board and the actions in a fight | A today's grouped buttons · B the full action list, numbered · C an action bar under the map | **Decided: B** (owner, 2026-12-07) | U9 |
| 14 | Packaging and signing | A the desktop installers, built on each OS · B a packaging service that cross-builds and updates | **Decided: A** (owner, 2026-12-07) | U6 |
| 15 | Checking for desktop-only code | A an Android build from U0, compile only · B Android and iOS builds from U0 · C desktop only until the port | **Decided: A** (owner, 2026-12-07) | U0 |
| 16 | The look | A the Player's Handbook look designed for Compose · B Material 3 with fantasy colours · C today's screens | **Decided: A**, rich as an app: leather, gilt, vellum and wax seals, the depth from material and light (owner, 2026-12-09). The standard is `ui-mocks/ART-DIRECTION.md` | U2 |
| 17 | Fights | A the map on the book's left page (7B) · B a fold-out battle map across both pages | **Decided: B** on desktop, like a virtual tabletop with a turn tracker and the action list in a folio; the book folds it away when the fight ends (owner, 2026-12-09). Replaces 7B's map page for fights | U9 |
| 18 | Number keys in grids of more than 9 | A arrows and Return only · B number keys only · C both | **Decided: C**: arrows and Return always work, and 1–9, 0, −, = are shortcuts shown on the seals (owner, 2026-12-09) | U2 |

## Decision 1. The UI toolkit

**Decided: A** (the owner, 2026-12-07). Compose Multiplatform, desktop first.

What we build the screens with. The Kotlin rewrite's `CLAUDE.md` already names Compose Multiplatform; this confirms
it.

- **A. Compose Multiplatform, desktop first.** Kotlin all the way down, the same language as the game, one build. A
  real desktop window on macOS, Windows and Linux. Everything is drawn by us, so the parchment look is fully ours.
  The same screens run on Android, where Compose is Google's own toolkit, and on iOS, which JetBrains declared stable
  in Compose Multiplatform 1.8.0 (May 2025). Costs: today's CSS is redrawn by hand; the desktop app ships its own
  Java runtime (about 80 to 120 MB). Phones need no Java runtime from us.
- **B. Keep a web page in a window** (today's HTML and CSS in an embedded browser). Reuses today's look, but keeps
  two languages (Kotlin for the game, TypeScript or Kotlin compiled to JavaScript for the page) and a bridge between
  them, plus a browser engine bundled or one per OS. If the game itself were later run inside the page, its file
  reads would have to become asynchronous, a large change to the core. On phones the page would sit in each phone's
  web view, as Tauri 2 does it, and the bridge would have to be built and kept on every platform.
- **C. JavaFX.** A mature Java desktop toolkit, but its look is old-fashioned to restyle, and it is not Kotlin-first.
  It reaches phones only through a third-party toolchain (Gluon), not a route Google or Apple support.

**Recommended: A.** One language, one build, no browser, and the look is entirely in our hands.

**Mobile:** makes A stronger. It is the only option whose same screens run on phones without a second toolkit or a
bridge. Recommendation unchanged.

## Decision 2. How UI slices are checked

**Decided: A** (the owner, 2026-12-07). Behaviour tests and screenshot tests, each screen at a desktop and at a phone
size.

The owner wants to see screens, not read code. Something must check each slice before the owner does.

- **A. Behaviour tests and screenshot tests.** Tests drive each screen (click or tap a choice, press a key) against a
  fake game and check what happens; screenshot tests render each screen and compare it with a committed picture, so
  a change to a screen shows up as a picture diff. Each screen is rendered at a desktop size and at a phone size, on
  the desktop, with no phone or emulator needed. Baselines are made on Linux in CI only (fonts render differently per
  OS), as today's `visual.e2e.ts` does. A validator agent judges a slice from these, and the owner gets the pictures.
  Costs: twice the pictures to look at and keep.
- **B. Behaviour tests only.** Cheaper, but a broken layout passes, and a phone layout nobody looks at breaks first.
- **C. By hand.** The owner becomes the test suite.

**Recommended: A.**

**Mobile:** each screen gets a phone-size picture beside its desktop one. Recommendation unchanged.

## Decision 3. How a screen holds its state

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

**The pattern as built** (the owner, 2026-12-07, built in U3a). MVVM with unidirectional data flow:

- Each screen's holder is an androidx `ViewModel` (`lifecycle-viewmodel-compose`, the Multiplatform build), created
  per navigation entry with `viewModel { … }` in the screen's route, so it outlives a recreation and the back stack:
  the shelf is listed once however often it is shown again, and a run survives the window being rebuilt.
- One immutable screen state goes out, as a `StateFlow`; intent methods come in (`PlayIntents` for the game screen),
  each deciding what is taken. What is open over a screen (a drawer, a question) is part of its state, never the
  composable's, so a press and a key meet the same rule.
- The holder reaches the engine only through the application's input ports, on a worker dispatcher, and works in
  `viewModelScope`. Its scope is a test seam: the route hands it one on the composition's dispatcher (`holderScope`,
  since the desktop has no `Dispatchers.Main`), a test a `TestScope`.
- No UI-level MVI log or reducer, and no repository layer: the use cases are the only way to the game, and the saves
  (U3) are its memory.

## Decision 4. Moving between screens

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

## Decision 5. Building the look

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

## Decision 6. Screen sizes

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
  phone build. Text size can be raised and lowered, as today.
- **C. Full screen first**, like a console game, with a window as an option. On phones every app is full screen
  anyway, so this only answers the desktop question and still needs B's layouts for phones.

**Recommended: B**, starting windowed at 1280 by 800 on desktop, remembering the last size.

**Mobile:** changed the content of B. It was "a wide and a narrow layout, folding to one column below about 1000
pixels, with a minimum window of 800 by 600". It is now three widths in dp, and the desktop window may go as narrow
as a phone. The letter recommended is the same.

**The phone bar** (the owner, 2026-12-08: "one button on phones, sound at most one click away"). On a phone, Sound
and About share one bar button, Settings. It opens a single drawer with the Sound panel at its top, ready to use at
once, and About below it, reached by scrolling. Desktop and tablet keep their separate Sound and About buttons. This
was asked for because, at the largest text size on a phone, four buttons left no room for the game's name. Built in
U5's fix round (`ui-slices.md`, "U5 in detail"). Since R3a every width has one Menu in its place, holding the text
size, the sound at its top and About below ("Calls made building R3a", below).

## Decision 7. The game screen's layout

**Decided: B, the open book** (the owner, 2026-12-07, after seeing the mocks). One thing for U2 that the mocks
showed: the book's left page is tall and the shipped paintings are wide, so the page shows only their middle third.
U2 either gives each scene picture a tall crop or shows the wide picture at the top of the page with the scene's
title or its first lines under it, and screenshots both on a real scene before choosing.

**U2 tried both on the old road's paintings** (wide, 16:9 or so, on a left page about 500 by 700dp): the painting
cut to fill the page, and the painting whole across the top of the page. Whole, it fills the top third and leaves
the rest of the page bare, since the game has nothing of the scene's to put under it yet (no session gives a
scene's title while it is under way, and its first lines are already on the right page). U2 cuts it to fill the page,
a tall crop from the middle. The owner may still choose the other once they see the two pictures; it is one line of
`Painting`.

**The painting, decided (the owner, 2026-12-07): crop to fill the left page, with a sharpness fallback.** U2b builds
it. The painting is cut to fill the left page unless that would enlarge it more than 1.5 times in the screen's own
pixels: the page's size in pixels against the painting's (`fillsSharply` in `ui.table`), so a denser screen enlarges
the same painting more. Past that, the painting is shown whole at the top of the left page, centred, and the scene's
title under it as a plate's caption, over a gold rule. Whole, it is as large as the page leaves it once the caption has
its room, so a tall painting fits the page's height as a wide one fits its width, and it is never enlarged past the
same 1.5 times either, so it stays as sharp as a cropped one: a small painting on a dense screen is drawn narrower than
the page rather than blurred across it (U2b's fix round). The caption is the scene's while the story goes on; at an
ending the right page's heading already names it, so the left page has none. The owner judged from the comparison
shots in U2's scratch folder (`u2-shots/decision7/`: the crop and the whole painting on the road and in the fight).

*R1's fix round (2026-12-11), approved by the owner on 2026-12-11 (relayed by the coordinator):* the fallback no longer shows the painting whole. Past
1.5 times it is cut to as much of the page as it fills within that limit (`sharpRoom`), as option A's ART-DIRECTION §3
has it, so the left page does not end in bare paper; the sharpness rule stands. `ui-slices.md`, R1's fix round, has
the numbers.

- **What it means for the shipped paintings.** Most are 1200 by 672; the desktop's left page at 1280 by 800 is about
  507 by 700dp, so the height decides: enlarged 1.04 times at one pixel to a dp (cropped), 1.56 at one and a half
  (a 150% Windows screen: whole) and 2.08 at two (a Retina Mac: whole). On a dense screen almost every painting is
  shown whole, and the crop is what a 1x screen sees. The old road's `road.webp` is 597 by 334 and is shown whole even
  at 1x (2.1 times); a larger copy is a separate content task, not done here. Whole, it spans the page at 1x (0.85
  times) and at 2x is drawn 1.5 times, 448dp of the page's 507.
- **Why the scene's title under it, not the party at a glance.** The party's hit points already live in the top bar
  (decision 10) and its sheets in the drawer, so a second view of them on the left page shows nothing the moment
  needs; and a d6 run, or any party of one, would leave it near empty. The scene's title is what the reference page
  (`09`) heads its picture with, names where the story stands, and is new on the page. It is the scene's own title, or
  its name read as words when it writes none, as the old game named scenes (`Session.sceneTitle`, engine section 45);
  the same title names the window (`Adventure — Scene`).
- **Only the left page.** A tablet's or a phone's painting across the top keeps its crop to the band: the band is
  already at the top, and showing it whole would only change its height. On a phone of three pixels to a dp the
  road's band is enlarged about twice; that is left as it is, and noted for the mobile port.

The screen the player spends nearly all their time on. Today the picture pushes the choices below the window
(`09`, `41`, `49`), and fights switch to a different layout (`21`).

- **A. A single column, tidied.** Picture, text, choices, top to bottom; in a fight, map on the left, choices on the
  right. On a phone: the same column, but the picture must shrink to a band, or today's flaw (choices pushed off the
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

## Decision 8. Playing by keyboard

**Decided: B, "plus support for touch screens etc"** (the owner, 2026-12-07). Touch is already first-class under the
mobile rule; this makes it explicit for the board. Every board action done by keyboard also has a touch form: a tap
on a square or a foe previews what would happen, and a second tap or Confirm does it; a drag on the hero's token
moves it; two fingers pinch to zoom.

Today: number keys pick a choice, Enter throws a waiting die, Esc closes, Ctrl+J opens the journal, Ctrl+S saves.

Whatever is chosen here, touch is the main way to play on phones and tablets: every action can be done by tap or
drag. The keyboard is an addition for desktop players (and tablets with a keyboard), never the only way to do
something.

- **A. Today's keys.**
- **B. Today's keys, and the whole board by keyboard.** Arrow keys move a cursor over the squares, Enter acts on the
  square under it, Tab steps through the tokens. A desktop player never needs the mouse.
- **C. B, and the same for screen readers.** Every square and token announced. Compose's screen-reader support is good
  on macOS and Windows and limited on Linux, so this costs more and is uneven across systems. On phones it would use
  Android's TalkBack and iOS's VoiceOver; how well Compose supports VoiceOver is not checked.

**Recommended: B.** Screen-reader labels are still given to every control (see "Improvements" in the plan); full
announcements of the board can follow if wanted.

**Mobile:** makes touch the primary input on phones and tablets; the keys stay for desktop. Recommendation unchanged.

## Decision 9. Motion and dice

**The die: our own Compose die** (the owner, 2026-12-07, after the die trial; option 1 of the three it showed). A d20
drawn in 3D by our own code on a Compose canvas, in shared code with no library: it runs wherever Compose runs, on
desktop, Android and iOS alike, adds no library to the app, and its licence is ours. The trial also tried a 3D engine
embedded in Compose (Filament) and a roll rendered ahead of time in Blender and played back as frames. U9 builds the
die; nothing of the trial's code is in the repository yet. The setting to turn motion down, and following the
system's own "reduce motion" setting, still hold.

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

Today: pages fade, tokens walk, and a 3D d20 rolls on the map (`24`).

- **A. Quiet transitions and a flat animated die.** Scenes fade or turn like a page (about a quarter of a second),
  tokens slide, the die is a drawn d20 that spins and lands on its number. Cheap, smooth on every computer and on
  modest phones.
- **B. Rich: a 3D die and card flips.** Closest to today's die. Compose has no 3D, so the die is a pre-rendered
  animation or a separate 3D library: more weight and work, and on a phone more battery, heat and app size.
- **C. No motion.** Fastest to build; feels flat, against the "UI direction".

**Recommended: A**, with an option to turn motion down for players who prefer it, and following the system's own
"reduce motion" setting where the platform has one.

**Mobile:** makes A stronger (phones are slower and run on battery). Recommendation unchanged.

## Decision 10. Where the journal and sheets live

**Decided: A** (the owner, 2026-12-07). Drawers made better, sheets from below on a phone, the party's HP in the top
bar.

Today both are full-height drawers over the page (`11`, `12`) that dim the story and are mostly empty.

- **A. Drawers, as today, made better.** A narrower drawer that does not dim the story, sized to its content, with
  tabs for Story, Rolls and Leads, and the party's sheets as tabs; Ctrl+J and a key for the sheet on desktop. On a
  phone the drawer becomes a sheet that comes up from the bottom (half or full height, swiped down to close), the
  usual place for one on phones.
- **B. A side rail always there.** A thin strip on the right with the party's portraits and HP; clicking one opens its
  sheet in the rail. Always in view, but it takes room from the two pages, and on a phone there is no room beside the
  one page at all, so it would need a different form there anyway.
- **C. Full pages of the book.** The journal and the sheet are pages the player turns to, replacing the scene. Very
  bookish, and it works on a phone as full screens; the story is out of sight while reading them.

**Recommended: A**, with the party's HP kept in the top bar as today.

**Mobile:** rules B out on phones and gives A its phone form, the sheet from below. Recommendation unchanged.

**As built (U4, and its fix round, the coordinator, 2026-12-08).** On a desktop or tablet a drawer opens at the right
below the game screen's heading row (since R3a, below the bar, where those buttons now are), over the page and
undimmed, so Party, Journal, Menu (since C1), Save and Restart stay in view and pressable while it is open: each drawer's own button puts it away, the other's opens in its place, Save saves with it
open and Restart asks in its place. Its title, Close and tabs stay in place and only what is below them scrolls. On a
phone the sheet from below opens at its full height, not half, and its button does not toggle it (the sheet's scrim
takes the tap; Close, back, a swipe down and the scrim close it). `ui-slices.md`'s "U4 in detail" says more.

## Decision 11. Sound and narration

**Re-decided: A, our own sound port, with each platform's own decoder** (the owner, 2026-12-07, after the U5
spike's two trials). Narration stays clip-only.

- **One format.** The sound assets and the content format use Ogg Opus, and nothing else.
- **Ours:** the mixer, the speaker output on each platform (`expect`/`actual`), and one small Ogg demuxer in shared
  code (`commonMain`).
- **Decoding, by platform.** Desktop (JVM): Concentus, the BSD-licensed Java port of libopus, its upstream source
  vendored into the repository as a third-party module with its licence, not the orphaned
  `io.github.jaredmdobson:concentus` jar. Android: `MediaExtractor` and `MediaCodec`, which decode Opus from API 21.
  iOS: our demuxer feeding `AudioConverter` with the public `kAudioFormatOpus`.
- **Why.** KiteAudio (Apache and BSD, pure Kotlin) worked in the first trial, but it is four months old with one main
  maintainer. The platform decoders are kept by Apple and Google, and Concentus is a port of the reference library
  under the same terms.
- **Evidence.** The second trial matched libopus 1.6.1 on desktop and on the iOS 27 simulator: the largest
  difference on a page 0.0057, the RMS difference 2.7e-4, and the frame counts exact.
- **Owed to U5 and the mobile work:** a real iPhone, and the oldest iOS that works; Android at runtime, minding that
  `MediaCodec` may apply the codec delay itself, so pre-skip is not trimmed twice; the converter's priming read from
  its prime info, not the 120 frames seen on the simulator; CRC checks and chained Ogg streams.
- U5 builds it; the trials' code is not in the repository.
- **Built in U5** (`ui-slices.md`, "U5 in detail"): the demuxer with its CRC checks, pre-skip and end trim, the mixer,
  the desktop's Concentus decoder and `SourceDataLine` speaker; the shipped narration converted to Ogg Opus once,
  beside its MP3s. **Still owed**: Android's and iOS's decoders and speakers (their `actual`s say plainly they play
  nothing yet), with the runtime checks above; the same one-time conversion of the private books repository's
  sounds, there; chained Ogg streams (a stream chained after the first is not read); a fight's music and the
  level-up, rest and shop sounds, with their screens (U9, U10).

What was decided before the spike, kept as history:

**Decided: B, ideally** (the owner, 2026-12-07): a multiplatform audio library, narration from recorded clips only;
"if not possible we'd rethink". What followed from it:

- U5 starts with a spike that tries the candidates in a build: Gadulka, Soundscape, and any newer one found by then.
  A candidate passes if it plays from bytes; plays OGG, or there is a plan for OGG; runs on desktop with no JavaFX;
  runs on Android and iOS; and is maintained.
- If none passes, the owner decides again. A, our own sound port, is the fallback to put to them; it is not decided.
- Narration is clip-only either way, so the Kotlin narration tool is still owed before the old app goes (#240). Built
  since: `./gradlew :reroll-tools:cli:narrate`.

Today: ambience, music and effects (OGG, M4A and MP3 files; the shipped adventures hold about as many OGG as M4A),
and narration that is either a recorded clip or made on the device by a downloaded voice model.

Two facts shape this decision for phones. Java's own sound (the plan's old option A) exists only in desktop Java:
Android does not have it and iOS does not run Java. And each phone has its own player (Android's media player,
Apple's AVFoundation). As far as we know Apple's player does not play OGG files, so for iOS those files would be
converted to M4A or decoded by our own code. That is to be checked when the port starts.

- **A. A sound port of our own; narration from recorded clips only.** The screens ask one shared question, "play
  this sound"; each platform answers with its own player (Kotlin's `expect`/`actual`). Desktop now: Java's audio,
  with small decoders written in Java, no native parts, the same on every desktop system. Android and iOS: their own
  players, written when the port starts. Narration plays the clips an adventure ships (`narration/`). What the player
  loses against today: a scene without a clip is not read aloud (today the app reads it with the voice model), and
  the narrator picker offers only the voices clips were recorded in (the shipped clips are one voice, `af_heart`).
  Costs: one small player for each platform to keep, and the OGG question on iOS.
- **B. A multiplatform audio library; narration from recorded clips only.** Less code of ours, if a good one exists.
  Found in December 2026, none tried in a build: Gadulka (1.14.0) plays on Android, iOS and desktop, but uses JavaFX
  on desktop (a large extra runtime that, as far as we know, does not play OGG either) and its examples play from an
  address, while our sounds arrive as bytes; Soundscape (0.4.0) lists Android, iOS and desktop, but is young (5 stars
  on GitHub, last active about six months ago). Neither is one we would rely on yet.
- **C. A, and narration made on the device too.** The voice model runs inside the app, as today. On desktop, about
  100 MB more (downloaded once), and one more native runtime to keep working on three systems. On a phone it is far
  harder: a model that size competes for the phone's memory and battery, and the runtime and the part that turns
  words into sounds must each be built for Android and for iOS.
- **D. No sound at first**, added later.

**Recommended: A.** Every shipped scene already has a recorded clip, and a book adventure gets its clips once, ahead
of time, from the narration tool. That tool was TypeScript then (`npm run narrate`), to go
with the old app (#240; Kotlin's `narrate` replaced it), so with A a Kotlin narration tool is owed before then (the plan's section 4.3), or no new clips are made
after it.

**Mobile:** changed the recommendation. It was "Java's own audio", which works on desktop only. It is now our own
sound port, with Java's audio behind it on desktop and each phone's own player added at the port. Option B is new;
the old C (no sound at first) is now D. Clip-only narration is still recommended, more firmly, since narration made
on the device is far harder on a phone.

## Decision 12. How D&D's views reach the UI

**Decided: A** (the owner, 2026-12-07). Generic views any system fills.

The sheet, the board, the shop, the treasure card and character creation are D&D's. The UI cannot read D&D's state
(already decided), so D&D describes them in generic terms and the UI draws them.

- **A. Generic views any system fills.** Sheets as sections of rows and tiles, the board as a grid of squares with
  tokens, walls and highlighted squares, creation as steps of cards: the same idea as today's TypeScript. The UI
  module never names D&D.
- **B. Generic views, but the board drawn by a D&D UI module.** The same as A, except that a separate D&D module draws
  the board, so it can show D&D-only things (cover, areas of spells) in its own way. One more module.

**Recommended: A.** D&D is the only system with a board; B can be done later if a second system ever needs a
different board.

**Mobile:** unchanged by mobile.

## Decision 13. The board and the actions in a fight

**Decided: B** (the owner, 2026-12-07). The full action list, numbered. The owner notes that the plan is to allow
free-text input later, so this may be rethought then: decision 13 is to be looked at again when free-text input is
planned.

Today the turn's actions hide behind three buttons (Attacks, Actions, Other, in `21`), and the hero's token opens a
menu on the map (`23`).

On touch, whichever option is chosen: fingers are fatter than a mouse pointer, and there is no hover. So a square
on the map is at least 48dp once zoomed (two fingers pinch to zoom); a drag that starts on the hero's token moves
it, and a drag anywhere else moves the map; a tap on a square or a foe shows what would happen (the path to a
square, a foe's reach, a spell's area: today shown on hover), and a second tap or a Confirm button does it.

- **A. Today's grouped buttons**, tidied. On a phone three buttons save room, but they still hide the actions.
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

## Decision 14. Packaging and signing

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

## Decision 15. Checking for desktop-only code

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

## Calls made building R2, approved by the owner

R2 (`ui-slices.md`, "R2 in detail") drew the setup, the saved games and the update in option A's look. Where a mock
or ART-DIRECTION left a choice, it took these; the owner approved them all on 2026-12-11 (relayed by the coordinator),
the parts left out to stay out until the engine gives what they show.

- **A save is selected, then loaded.** The mock's left page shows one save at a time with Load and Delete, so a press
  on a row selects it and Return or Load this game loads it, where U3 loaded on the press. Number keys select.
- **Install is the letter's preferred answer** and holds the keyboard as it opens, as `a-update` draws it. U6 made Not
  now the prominent one; Esc and a press beside the letter still mean not now.
- **A number key picks only what is shown.** On a desktop's shelf a card's key picks it only while its page is open;
  the seals still count across the pages, so each card keeps its number.
- **New colours.** `danger`, the selected oxblood's stops and `foil` came in with R2 from ART-DIRECTION §2.1, since R1
  had none for §5.1 and §5.3; every pair is in `ContrastTest`.
- **Left out for want of the seam**: the setup's switch rows and its option descriptions, "on Normal" and the hero's
  level on a save's row, See what's new, and Make your hero (Begin the adventure stays).
- **A seal's wax is decoration.** By night the wax on a vellum tile is under 3 to 1 against it; the number on the wax
  is what tells the key and is checked at AA, so the disc is not held to WCAG 1.4.11.
- **A seal is read after the card's words.** A tile, a card or a save's row is read as what it says and then its
  key's number ("Slow, 1"), so the words come first and the number is there for who wants it.
- **The old `Confirmation` stays for Play's two questions** (leaving and starting again). R2 drew `Letter` for the
  saves and the update; Play's questions are R3's, and moving them now would change pictures R2 does not own.

## Calls made building R3a, from the owner's answers

The owner answered R3's three questions on 2026-12-11 ("Yes, all three", relayed by the coordinator): take the bar as
drawn, add Rest to it, and keep the choices in view on every phone page. R3a (`ui-slices.md`, "R3a in detail") built
them; where the mocks or ART-DIRECTION left a choice, it took these.

- **One Menu on every width.** A−, A+, Sound and About moved behind the bar's Menu, on the shelf as in a run, so the
  phone's Settings and the desktop's Sound and About buttons are gone. During a run the Menu also holds Undo last
  choice, Restart and Back to the menu, as the old game's game menu held Undo, Restart and Main menu; gap C2 put Load
  a game first among them, as the old game's Load game came before Undo. The drawer is
  titled Menu; R4's `a-sound` folio with its tabs is still to come.
- **The keyboard's order changed on purpose.** On the game screen the page holds the keyboard as each page comes, the
  first Tab reaches the first choice, and after the choices come the bar's vitals, Rest, Party, Journal, Save and Menu
  (`FocusTest`). On the shelf and the setup the bar's Menu is the first stop.
- **Rest is faded, not unavailable, where the scene offers none,** and still pressed: it opens a letter that says why
  ("No rest now"). The brief said disabled with its reason; a disabled control cannot be pressed to hear the reason, and
  tooltips are hover-only, so this follows the old game's campfire, which was dimmed and still told why. A screen
  reader hears "Rest, none now" (`BarTest`). The reason is one sentence for every case ("The party can rest only where
  it's safe to stop, never in a fight, and once in a scene."), since the seam says no more than that there is no rest;
  a reason of its own for a fight is owed to the seam. **The owner kept this on 2026-12-11** after R3a's validation:
  Rest stays faded and pressable, opening "No rest now", as built. The phone's More draws its Rest the same way.
- **Undo lives in the Menu,** with Ctrl+Z (⌘Z), not on the bar: no mock draws it on the game's bar and the old game kept
  it in its menu. It is unavailable, never hidden, where the session says the last choice cannot be taken back, and
  Ctrl+Z there tells the session's reason. After an undo the run is autosaved and "Your last choice is undone." is
  said politely, the old game's words. While a hero is made, the bar's Back takes back the last step where the session
  allows, and otherwise leaves.
- **The bar's drawers and the game's are one.** During a run what is open over the page, the bar's Menu and the phone's
  More among it, is the game screen's state, so opening one puts the other away (audit 08-F3). Off a run the Menu is the
  frame's own, put away as each screen is shown.
- **The bar's keys are read in one place.** Ctrl or ⌘ with S, J, I, Z and L (the saves, gap C2), and the text size's keys, are the frame's,
  read after whatever holds the keyboard has had them, so a text field keeps its own Ctrl+Z; drawers drawn apart from
  the frame, a phone's sheets, read the same keys. The page keeps its number keys.
- **The phone's bottom bar** has Story, Party, Journal and More; Map waits for U9's fights. More holds Rest and Save.
  Each place is read by its name alone, as the bar's buttons are, and the one in view is selected.
- **The phone's page keeps the choices in view** in story scenes as in fights: the lines scroll above them, never the
  whole page (U2b's way, now for every scene). The painting gives way first, but only where that shows every choice: it
  gives up what the heading, three lines and every choice need as the system's fonts measure them, so a system whose
  fonts set taller (Windows) keeps every choice whole too. Where the choices scroll anyway (a stall, a hero's making, a
  level's picks), the painting keeps its place, as ART-DIRECTION §3 and §6.4 put it in view at a scene's start, and the
  page keeps its reading room (`Sizes.readingRoom`, now 400dp, so it no longer grows with the text into blank paper).
- **The vitals** are a pill of the leather: the hero's medallion, name and the values of the figures the sheet keeps in
  view, read out with their labels, the figures left out whole where they would be cut short. Pressed, they open the
  party's sheets.
- **The play page's failures.** A run that could not be begun or taken up shows the notice with Try again and Back to the
  menu, also when a use case throws past what it tells; an answer that throws says "That didn't work. Try again; Details
  says what went wrong." (the old game's words) and leaves the page to be tried again. After 300ms of work the page
  says "Opening the book…" or "One moment…", politely, as the old game's overlay did.

## Calls made building R3b, waiting on the owner

R3b (`ui-slices.md`, "R3b in detail") made the screens before a run survive failures, levelled the shelf's rows and
labelled a run's earlier autosave. Where the brief left a choice, it took these:

- **Try again: under the words on a desktop, pinned on a phone.** A notice whose failure can be tried again is handed
  `onRetry`, and draws Try again, filled, under its words, with Details below it as a text button and the details
  unfolded under that; one that cannot (an adventure refused for its files) is handed none. On a tablet's or a phone's
  one page, the failed shelf, setup and saved games hand `NoticeLine` no `onRetry` and pin Try again at the page's
  foot instead (`Pinned`), where Begin, Continue and Load this game stand on the same screens (ART-DIRECTION §5.19,
  the checklist's item 14). The old game put Try again last, after Details; the step to take comes first here.
- **A try that fails again is told again.** Each failed state counts the tries before it (`attempt`), and the screen
  draws its notice under that key, so a Try again that fails at once is a new failure, announced again, never the
  same state set twice.
- **The shelf's failure stands on the right page** on a desktop, where the adventures it could not read would
  stand, as the setup's and the saved games' do.
- **The old game's words, at once.** The shelf, the setup and the saved games say what the old game said when it
  could not read the adventures or saves, open the book or do what was asked. The words a screen says while it reads
  ("One moment…", "Opening the book…") show as soon as it starts, where the old game waited 300 ms before an overlay,
  so a slow disk is never a blank page for a moment and a quick one shows the words for a frame.
- **No guard on Begin and Load this game.** Pressed twice before a frame is drawn, each navigates twice, but the first
  play page is popped before it is ever drawn, so the run is begun or loaded once; after a frame the screen left is
  out of the tree and cannot be pressed. A guard taking the press only from the screen in front was written and
  taken out again, since no test could tell it was there (`OnePressTest` passes without it). Showing that a run is
  being opened is the play page's (R3a).
- **A run's earlier autosave is a flag on the listed save** (`ListedSave.Kept.earlierAutosave`), not a third kind on
  its card: the card is written before the save is known to be the earlier one, and is the same card moved.
- **Taking up the earlier autosave swaps the two**, each with its card, rather than refusing to write and leaving the
  next answer to write over the run's own autosave (`engine-slices.md`, section 55, T5).
- **A row of cards is measured before it is drawn.** Each card's words are measured unseen at the card's width, and
  every card of the row takes the tallest words' room and the cover that leaves, so covers, titles and feet stand
  level whatever each card's blurb runs to.
- **A plate's title is set smaller, not broken.** Where its longest word does not fit across the plate, the title is
  set a tenth smaller at a time, down to half its size.
