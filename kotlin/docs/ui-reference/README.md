# Today's app: reference screens

Screens of the TypeScript app (`npm run ui`, Chromium, a 1280 by 800 window), taken in December 2026 from `main` at
`5765cab` with the shipped adventures only (`plugins/adventures`, and the golden saves in `tests/fixtures/saves`).
No `books/` was present.

They are the starting point for the Kotlin UI, not the visual target. Each one lists what the player can do there,
which the Kotlin screen must keep (behaviour and content parity), and a short critique: what works and what looks or
feels poor. The fixes are in [`../ui-decisions.md`](../ui-decisions.md) (where the fix is a matter of taste) and in
[`../ui-slices.md`](../ui-slices.md), section 3 (where it plainly isn't).

Every Kotlin UI slice shows its screens beside the matching ones here, as "before" and "after".

Notes on the set:

- **d6 has no screens here.** The old app lists only `plugins/`, and d6 has no UI in it. The first Kotlin slices play
  d6 adventures, so their "before" is the same shell screen as seen in the D&D adventure.
- **Saves loaded from the golden files** (`40` to `48`) show a red warning in the top bar, because the fixture saves
  are older than the content. A player who loads an old save sees the same line.
- **Not captured:** a defeat (in six tries, on Hard and from the death-saves golden save, the party won every time; it is the ending screen, `33`, titled
  "You have died" or "Your party has fallen"); the library of books (it needs `books/`); a dead end (no shipped scene
  can dead-end); narration playing (it downloads a voice model).

**Phones and tablets.** The Kotlin UI targets desktop first but must also work on phones and tablets by touch
(`../ui-decisions.md`, "Already decided"). Today's app was made for a mouse in a wide window, and the critique below
also reads for touch. Where it touches phones:

- **Small targets.** The text size buttons in the bar (`01`), "All the ways in" (`06`), "Not now" (`15`), the
  steppers (`32`) and the board's squares at full zoom-out (`21`) are well under a fingertip's 48dp.
- **Hover-only information.** The token's label shows on hover and hides part of its menu (`23`); the path to a
  square, a foe's reach and a spell's area show only while the pointer is over the board. A phone has no hover, so a
  tap must show them.
- **Mouse words.** "Click a square to move" (`20`) and "click, or press Enter" (`24`) mean nothing on a phone.
- **Width.** At 820 wide the bar already wraps and the actions drop out of sight (`26`); a phone is half that width.
  The scene picture that pushes the choices off the screen (`09`, `41`, `49`) is worse on a phone held upright.
- **Full-height drawers** (`08`, `11`, `12`) become sheets from the bottom on a phone.

Today's app has no separate settings screen: the run's settings are on the setup screen (`03`, `04`), and the
app's own are the Sound and Dice panels (`13`, `14`) and the text size buttons in the top bar.

## Every file

- `01-menu.webp`: Main menu: the shelf of adventures, the filter, the leather top bar with text size.
- `02-menu-filter-empty.webp`: Main menu with a filter that matches nothing.
- `03-setup.webp`: Setup of Ambush on the Old Road: the difficulty cards, Normal chosen.
- `04-setup-variant-rules.webp`: Setup with the variant rules unfolded.
- `05-creation-ways-in.webp`: Character creation: the three ways in.
- `06-creation-question.webp`: Character creation: the question that suggests a hero.
- `07-creation-ready-heroes.webp`: Character creation: the ready heroes.
- `08-creation-hero-details.webp`: Character creation: a ready hero's details in a drawer.
- `09-game-scene.webp`: The game screen: the first scene, its painting, text and two choices.
- `10-game-menu.webp`: The game screen with the Menu open.
- `11-character-sheet.webp`: The character sheet drawer, Hollis Brand's tab.
- `12-journal.webp`: The journal's Story tab at the first scene.
- `12-journal-leads.webp`: The journal's Leads tab, empty.
- `12-journal-rolls.webp`: The journal's Rolls tab in the middle of a fight.
- `12-journal-story-mid-fight.webp`: The journal's Story tab in the middle of a fight.
- `13-sound-panel.webp`: The Sound panel.
- `14-dice-panel.webp`: The Dice panel: the dice skins.
- `15-rest.webp`: The camp, opened from the top bar's Rest at the first scene.
- `16-save-game.webp`: Just after Save game: the screen unchanged but for "✓ Saved" in the bar.
- `17-ends-early-confirm.webp`: The confirmation before a choice that ends the adventure early.
- `19-art-plate.webp`: A foe's first sight laid over the page, with Alert's question behind it.
- `20-before-fight.webp`: Alert's question: swap Initiative with an ally, the map beside it.
- `21-fight-start.webp`: The board at the hero's first turn: map, tokens, log, the turn's buttons.
- `22-fight-moved.webp`: The board after the hero moved by clicking a lit square.
- `23-fight-token-menu.webp`: The hero's token menu on the map.
- `24-fight-foe-clicked.webp`: An attack on a foe: the 3D d20 waits for a click or Enter.
- `26-fight-narrow.webp`: The same fight in a window 820 wide.
- `27-menu-with-saves.webp`: Main menu once a run is saved: Continue and Load a game.
- `28-load-screen.webp`: Load a game: an autosave and a manual save.
- `30-build-species.webp`: Build it myself: Species, with the hero card.
- `31-build-abilities.webp`: Build it myself: Abilities, the standard array.
- `31-build-background.webp`: Build it myself: Background.
- `31-build-class.webp`: Build it myself: Class.
- `31-build-name.webp`: Build it myself: Name.
- `31-build-review.webp`: Build it myself: Review, with a Change button per part.
- `31-build-skills.webp`: Build it myself: Skills and spells.
- `32-build-point-buy.webp`: Build it myself: point buy with steppers.
- `33-ending.webp`: An ending: Back to the Village, Play again.
- `39-load-screen-golden.webp`: Load a game with one save from the golden files.
- `40-level-up.webp`: Levelling up, loaded from a save: choose a spell.
- `41-shop.webp`: The peddler's shop: Buy and Sell tabs under the camp scene.
- `42-loaded-save-warning.webp`: A loaded save: the red content warning in the top bar, one choice.
- `43-rest-in-progress.webp`: A short rest in progress: finish resting or change gear.
- `44-mid-combat.webp`: A fight loaded from a save, on the bare grid: the hero's turn.
- `45-death-saves.webp`: The hero dying on the bare grid: roll a death saving throw.
- `45b-dying-on-the-board.webp`: The hero dying on the battle map, the log beside it.
- `46-reaction.webp`: A reaction on the bare grid: Shield or take the hit.
- `46b-reaction-on-the-board.webp`: A reaction on the battle map.
- `47-mid-creation.webp`: The older creation flow, loaded part-way from a save.
- `48-haunted-house.webp`: The House on Mere Lane, loaded from a save: a scene with a check.
- `49-after-level-up.webp`: After the level-up: the camp scene with its choices.
- `50-camp.webp`: The camp from the top bar's Rest, after the level-up.
- `51-level-up-after-fight.webp`: After a won fight on Hard: the party levels up, choose a skill.
- `52-setup-haunted-house.webp`: Setup of The House on Mere Lane.

## Menu and setup

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](01-menu.webp) `01-menu` | pick an adventure, filter by title, change text size | Painted covers feel like books on a shelf. The bar is clearly a game's, not an app's. | Two small cards stranded in the top left of a wide empty page. The title under each card is in tiny caps and wraps. "Shipped (2)" is a word for developers. There is no blurb, length or level on a card, so the player picks by picture alone. |
| ![](02-menu-filter-empty.webp) `02-menu-filter-empty` | see that a filter matched nothing | It says so in words. | A filter for two adventures is clutter; it earns its place only with many. |
| ![](03-setup.webp) `03-setup` | choose the difficulty, then begin | Three cards with plain words; the chosen one is clear; one strong "Begin" button. | The banner picture is cropped to a dark smear. The variant rules hide under a small triangle. "Menu" here means "back", unlike the game's Menu. |
| ![](04-setup-variant-rules.webp) `04-setup-variant-rules` | turn variant rules on or off | Off by default, folded away. | Switches with no word on what each rule changes. |
| ![](52-setup-haunted-house.webp) `52-setup-haunted-house` | the same, for the second adventure | Same layout for every adventure. | Same issues. |

## Character creation

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](05-creation-ways-in.webp) `05-creation-ways-in` | pick a ready hero, answer a question, or build one | Three doors with one line each: a good first choice for a new player. | The same picture is shown again, small, with "Choose your character." and "Who will you play?" saying the same thing twice. The Rest button is already in the bar though no game has begun. |
| ![](06-creation-question.webp) `06-creation-question` | say how they like to play, to get a suggestion | Friendly words. | Five cards in a 4 + 1 grid; "All the ways in" is a small, easy-to-miss back button. |
| ![](07-creation-ready-heroes.webp) `07-creation-ready-heroes` | pick one of the ready heroes | Each card has a name and a line. | Sixteen cards in two styles: the four pregens with a "Details" strip and twelve others with prose; the list runs off the screen with no grouping. No portraits, though the cards are made for them. |
| ![](08-creation-hero-details.webp) `08-creation-hero-details` | read a hero's details in a drawer | Doesn't leave the page. | A full-height drawer for three lines; the rest is empty. |
| ![](30-build-species.webp) `30-build-species`, `31-build-*`, `32-build-point-buy` | build a hero step by step: species, class, background, abilities, skills and spells, name, review; point buy; undo | The hero card stays in view and updates; every step starts on a sound pick; the review lets the player jump back. | The forest picture keeps taking a third of the screen on every step. The seven step tabs wrap onto two lines, with uneven underlines. The current pick (Fighter) scrolls off-screen on the class step. Steppers: the "+" is greyed but looks like a box, not a button. |
| ![](47-mid-creation.webp) `47-mid-creation` | the older creation flow, loaded from a save | Same summary card idea. | A second, different creation design lives beside the first; the Kotlin UI keeps one. |

## The game screen

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](09-game-scene.webp) `09-game-scene` | read the scene, choose by click or number key | Big picture, drop cap, numbered choices: it reads like a book. The hero's HP and AC are always in the bar. | Nothing says which choice is a check and what it risks beyond "[Perception]" in brackets. "You are playing Hollis Brand" is small grey italics. The picture pushes the choices to the bottom of the window. |
| ![](10-game-menu.webp) `10-game-menu` | save, load, restart, sound, dice, main menu | All in one place, with shortcuts shown. | Six boxed buttons that look like choices in the story. Save and load are hidden in a menu, though they matter more than Dice. |
| ![](16-save-game.webp) `16-save-game` | save | Quick. | No visible feedback beyond a faint "✓ Saved" in the bar; the screen looks unchanged. |
| ![](17-ends-early-confirm.webp) `17-ends-early-confirm` | confirm a choice that ends the adventure early | Asks in plain words, inline, with the safe choice easy to find. | The danger button is the big filled one; the safe "Keep playing" is the small one. |
| ![](15-rest.webp) `15-rest`, ![](50-camp.webp) `50-camp` | rest: short or long, or not now | The campfire is a lovely, atmospheric moment. | Offered at the very first scene, at full health, where it makes no sense. "Not now" is a small underlined link on a dark page. |
| ![](43-rest-in-progress.webp) `43-rest-in-progress` | finish resting or change gear | Short and clear. | The status line ("You rest with 20 of 20 HP…") is styled like a heading. |
| ![](49-after-level-up.webp) `49-after-level-up`, ![](51-level-up-after-fight.webp) `51-level-up-after-fight`, `40-level-up` | see a level gained; choose a skill or a spell | Cards with a line each. | "Level up!" is a thin line in the log, an easy-to-miss moment that should be a celebration. The scene picture again pushes the choice below the fold. |
| ![](41-shop.webp) `41-shop` | buy and sell at a merchant | Tabs, a purse, prices on buttons, "Not enough gold" said. | The shop sits under a full-size scene picture, so most of it is below the window. |
| ![](42-loaded-save-warning.webp) `42-loaded-save-warning` | play on from a loaded save | The game carries on. | A red line about "plugins" in developer words, in the top bar, for the whole session. |
| ![](48-haunted-house.webp) `48-haunted-house` | the second adventure's scenes | The same reading layout. | As `09`. |

## Drawers and panels

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](11-character-sheet.webp) `11-character-sheet` | read each party member's sheet, stow or equip, print, fill the official PDF | Tiles for the numbers players look for first; tabs per party member. | Buttons scattered in a ragged row (Print, Fill official sheet, Close) at three heights. Equipment comes before Abilities. "Senses" floats centred. The drawer covers the story but the dimmed page behind gives nothing. |
| ![](12-journal.webp) `12-journal`, `12-journal-story-mid-fight` | reread the story so far | The story kept as it was told. | One short line in a full-height panel; an unexplained "About" fold. |
| ![](12-journal-rolls.webp) `12-journal-rolls` | see every roll, with its maths and whether it hit | Dense, honest, grouped by turn, ticks and crosses. | Readable, but a wall: no dice faces, no colour for crits or damage. |
| ![](12-journal-leads.webp) `12-journal-leads` | see the clues found | The empty state says what will be here. | Same empty full-height panel. |
| ![](13-sound-panel.webp) `13-sound-panel` | set volume, ambience, music, effects, narration and voice | Plain checkboxes, a note on the download. | Fine; the narrator's voice list shows even when narration is off. |
| ![](14-dice-panel.webp) `14-dice-panel` | pick a dice skin | Nice previews. | Browser radio buttons beside the previews look out of place. |

## Fights on the board

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](19-art-plate.webp) `19-art-plate` | meet a foe: its picture over the page | A good dramatic beat. | It covers a decision (Alert's swap) that the player must then find behind it. |
| ![](20-before-fight.webp) `20-before-fight` | swap Initiative with an ally (Alert) | Choices on the right, map on the left. | The map's caption says "Click a square to move" while no move is possible. |
| ![](21-fight-start.webp) `21-fight-start` | move by clicking or dragging a lit square; open the turn's actions | A handsome map; tokens with initials; the log beside it. | Actions hide behind three pill buttons (Attacks, Actions, Other), so a new player can't see what they can do. Turn order is folded away. The scene text runs full-width above the map in a different layout from the story screen. The log's "Why?" link is cryptic. |
| ![](22-fight-moved.webp) `22-fight-moved` | see the move | The token walks. | Nothing marks where the hero came from or how much movement is left. |
| ![](23-fight-token-menu.webp) `23-fight-token-menu` | act from the hero's own token | Acting on the map, as intended. | The menu covers the hero and its neighbours; "Leave the fight" is half hidden under the hover label. |
| ![](24-fight-foe-clicked.webp) `24-fight-foe-clicked` | attack a foe by clicking it, then throw the d20 | The 3D die on the map is a real moment of play. | The prompt ("click, or press Enter") is in tiny caps at the map's edge. The side panel goes empty while the die waits. |
| ![](26-fight-narrow.webp) `26-fight-narrow` | the same in a narrow window | It still fits. | The bar's buttons wrap onto two rows; the action list is pushed below the map, out of sight. |
| ![](44-mid-combat.webp) `44-mid-combat`, ![](46-reaction.webp) `46-reaction`, `46b-reaction-on-the-board` | act, react (Shield or take the hit) | Plain choices. | The board without a battle map is a bare grid. "Click a square to move" stays up during a reaction. |
| ![](45-death-saves.webp) `45-death-saves`, `45b-dying-on-the-board` | roll death saves | "Dying" in red in the bar. | No count of successes and failures in view; the moment has no drama. |

## Saves and endings

| Screen | The player can | Works | Poor |
|---|---|---|---|
| ![](27-menu-with-saves.webp) `27-menu-with-saves` | continue the last run or open the saves | Continue is offered first. | Nothing of note. |
| ![](28-load-screen.webp) `28-load-screen`, `39-load-screen-golden` | load or delete a save; an autosave beside the manual saves | Each card says who, where, difficulty and when; delete asks twice. | The hero line wraps in small caps; autosave and manual saves look alike; Delete sits where the eye lands first. |
| ![](33-ending.webp) `33-ending` | see the ending; play again or go back to the menu | A big painting and a title. | The ending title and buttons are at the bottom edge of the window; no tally of what happened is in view. |
