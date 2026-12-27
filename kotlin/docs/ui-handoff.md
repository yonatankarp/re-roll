# Kotlin UI: handoff (2026-12-27)

This is where the Compose UI stands when the UI orchestrator hands over. Read it with [`ui-slices.md`](ui-slices.md), which has the plan and every slice's notes, and [`ui-decisions.md`](ui-decisions.md), which has the first fifteen owner decisions. Open UI work lives as checklist lines on GitHub: #416 (polish and no-slop), #391 (UI follow-ups) and #284 (the live fight). This file names no line that is not there.

## Standing owner decisions

They come on top of `ui-decisions.md` and the UI rules in the root `CLAUDE.md`. Each was relayed by the coordinator between 2026-12-23 and 2026-12-26.

**Look and direction**
- **Core idea:** you play as yourself, one hero at a table whose other people are AI driven. Every screen centres on the player's own hero, and companions are people, never sheets to manage. The party drawer shows the own hero only; `Session.party` is not narrowed.
- **The shared system** (no-slop direction A):
  - ink text;
  - gold only for what is yours, chosen or gained, and red only for danger;
  - type sizes 14/18/28/48, plus one 96 numeral;
  - one primary button (filled ink) and one quiet one (outline).
- **Directions by screen:** Story A "Painting first"; Fight A "The DM's beat"; Level up A "A page for the moment", phone included.
- **No-slop slices:**
  - Build them in order, one branch each, and reuse the existing thrown die (never write a new one).
  - Slices 6 to 19 wait for the owner.
  - Every slice needs real-view before and after pictures, desktop and phone.
- **Pictures for the owner** come from the real game or CI goldens, in the light theme only, and never from staged screens.
- **Terrain and light** (`claude/ui-terrain-light`) are on hold until the polish pass sets bolder directions. Shallow water and dim light must differ by more than colour.

**Port shapes approved** (any new shown-port member needs the owner first, through the coordinator)
- `Sheet.health: Health(current, max)?`, with HP bars on the story painting.
- `Roll` gains `bonus`, `critical` and an optional `attack(weapon, target)`. `Choice` gains `bonus` and `line`. `Roll` also gains `total` and `target`.
- **Fight rows:**
  - `Choice.figures: Figures(name, reach, odds: Bonus|Save, effect, aim: String?)`. The aim is the target or variant in the game's words, null when the row is already unique.
  - `ChoiceGroup.note` gives "2 slots" on the spell group.
  - A foe's to-hit and DC stay hidden, a weapon reads "Scimitar ×2", and upcast numbers sit at the slot. There is no "likely" word.
- `Card.Member.step: Step?` (`Done`, `Choosing`) for the level-up pick card.
- `Sheet.nextFight` gives the "next fight" chip.
- **Character art:**
  - The pictures: `Sheet.picture`, `Creation.Choice.picture` and `Creation.Hero.picture: PicturePath?`.
  - **Fallback order:** the hero's own portrait, then the PHB art for class and species, then class alone, then the class icon. It is picked from index tags, never from file names.
  - Board tokens keep their initials. A multiclass hero uses its first class, and going back to the species step shows the initial.
- **Level-up HP:**
  - The setting `levelUpHp` sits beside Difficulty: "Hit Points at level up", with Average (default), Roll and Ask each time.
  - Ask's choices are "Take the average (N)" and "Roll the Hit Die".

**Rules of play shown**
- A target's AC and DC stay hidden. The DM announces "you need N" only at dramatic moments.
- `meleeReach` is plain reach, never a threat ring. Only `provokedBy` judges a walk.
- **Safer routes:** the default walk takes the route with the fewest Opportunity Attacks, and the shorter route that provokes is a second route with its cost. The player takes it with a 48 dp cost-label button, or by click or drag on the map. Nothing needs hover.
- **The B7 drawer:**
  - It is titled "From the book" and shows only read-aloud boxes, numbered "1", "2" and so on. A section heading never reaches the player, not even in accessible names.
  - "Esc closes" shows on desktop only.
  - The button hides when every box is already in the scene's text, whole words only.

**Process the owner set**
- Merge on the local gate (full check, and checkPack on fresh books with 0 issues), and ignore `ci.yml`. Goldens are recorded only by `record-screenshots.yml` on the branch.
- **One heavy Gradle job on the Mac at a time,** across all tracks, under the shared gate lock. No GitHub polling loops.
- Validators for UI branches run in the cloud where possible.
- **Mutants:**
  - A surviving mutant that a test can kill gets that test before landing.
  - A mutant that only a golden kills counts as a survivor and needs a local pixel test.

## Done

On `main` as of dfb675e4, every slice in `ui-slices.md` marked as landed, including:
- #284's live fight, through S7;
- Rested and Level up!, with the level-up pick card and the level-up HP setting;
- the library and terms (U11b);
- the Store and printing;
- the top bar HP;
- no-slop slices 0, 1, 2 and 5;
- phone seals, fight rows, character art, the B7 drawer, the no-repeat button and the fit fixes.

## What remains

All of it is on #416 or #391 as an open line:
- **no-slop slices:**
  - 3: seats with portraits and HP bars, and portrait tokens with an HP ring;
  - 4: the dice result pill and count-up.
- **portrait pick at creation:** the save shape goes to the coordinator first and the mocks to the owner first;
- **polish:**
  - the flat resting d6 tilt and the phone die over text;
  - the Library's SRD chevron;
  - the open fit lines (shelf blurb and "Dragonborn" at 175%, the stale fold after a width change, the initials' lower bound, line height read as sp);
- **terrain and light:** shallow water against dim light, and the legend entry for Lit;
- **item pictures:** with their ArtCheck extension;
- **#391 leftovers:** object cues, aiming Smash on the map, the legendary tag at the board's edge, and a foe arriving or leaving;
- **other work:**
  - U11c;
  - the About credit for the SRD library;
  - a real notes page;
  - the `PlayedOnTheDesktopTest` time limit.

## File boundaries with the rules track

- **Shared files:** `OwnLines.kt`, `Rolls.kt`, `Cues.kt` and `Aims.kt` in dnd-view are edited by both tracks. Agree with the rules orchestrator before a slice touches them, and land one track's change at a time.
- **Roll:** changes to `Roll` are additive only. Add a defaulted member and never rename or reorder.
- **Port shapes:** the rules track builds engine and view-model fields (for example `Figures`, the readAloud view, safer routes in `DndFrame.Move.shorter`). The UI builds the Compose side on top. A joint slice lands both halves back to back.

## Open rules dependencies

- **#391:** the board draws no objects yet, so the object cues and aiming Smash on the map wait on it. The object's 0 HP word is in `SmallPrint.kt`.
- **Escape DCs:** the "Break free" and "Escape …'s grapple" labels still show a foe's escape DC (`TurnWords.kt`). This is a rules-track fix under the hidden-DC rule.
- **Underwater ranges:** under water, the fight row still shows a ranged weapon's long range.
- **The safest-route toll:** it counts a reach left twice as two tolls (rules track).
- **The bot:** it has no flag for `levelUpHp`.

## Branches

- **`claude/ui-terrain-light`:** pushed and held (see above). Its validator's FAIL (the ripple phase follows the screen, plus three test gaps) is to be fixed on the branch before it lands.
- **Nothing else:** no other UI or cloud-review branch is open. Both reviewer branches from the last landings are deleted.
