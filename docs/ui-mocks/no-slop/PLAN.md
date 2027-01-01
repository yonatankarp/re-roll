# No-slop UI: principles, decisions, build plan

**Status: final for slices 0–5** (owner, 2026-12-25), which start now on the UI track. Slices 6–19 still wait for the owner's OK on their ENGINE and PORT parts.

Mocks only so far; no game code changed. Pictures are in this folder (shipped content only; book-based mocks are private and stay out of the repo).

## Principles

1. **The table, not a tool.** The screen shows a D&D table: the map lies on it, the DM speaks from behind a screen, and your friends sit at its edge. Nothing on screen is there only because the app could put it there.
2. **One thing to look at.** Every moment has one focal point: the map in a fight, the page in a story, the die while it rolls. Everything else waits in a drawer, a tab or a seat.
3. **Real objects only where a table has them.** The map, the scene painting, the seats and the ready heroes are objects. What you read is a flat, straight page. No stacks of cards, no tilted panels.
4. **Type that sits on its rules.** On a ruled page, the line height equals the rule spacing and every baseline sits on a rule.
5. **Show only what your character knows.** Your bonuses, your AC and your spell save DC are yours to see. A foe's AC and a check's DC stay behind the DM's screen. You learn them by playing, and the table remembers what you learned.
6. **Say it like a DM.** Results are sentences ("The dagger finds the chief."), questions name you ("Corin, what do you do?"), and odds are words ("likely"). Numbers come second and stay small.
7. **Colour carries meaning, and never alone.** Ink is for words, gold for what is yours or chosen, and red for danger only. There is no green. Every coloured cue also has a shape or a word.
8. **Motion explains.** The die lands, your bonus joins it, and the total counts up. Animation shows where a number came from. With less motion turned on, the end frame shows at once.
9. **Icons are drawn by hand and mean something.** Use game-icons.net silhouettes (CC BY 3.0, credited) or the book's own art, inked on paper. No generic UI glyphs and no home-made blobs.
10. **The phone gets the same table.** The same pieces, stacked: the map on top, the DM's screen under it, the seats above the tabs. Touch everywhere, and keys are named only through KeyNames.

## Decisions the owner made (2026-12-24 to 12-25)

Each line says how the owner decided. Slices below cite them by number.

- **D1 · Flat surfaces.** The card style went too far. Reading surfaces are flat and straight, and fight actions are a list on the DM's screen, not dealt cards. Objects stay only for the map, the painting, the seats and the ready heroes. *(owner feedback)*
- **D2 · The game's own thrown die for every roll:** attacks, story checks, saves, death saves, Hit Dice and level-up HP. No felt dice tray. *(owner feedback)*
- **D3 · Text on ruled pages snaps to the rules.** *(owner feedback)*
- **D4 · Dice result as a sentence.** A pill under the die carries one line in the DM's voice, coloured by outcome:
  - hit: light paper with a gold tick;
  - miss: grey;
  - harm to one of you: red;
  - critical: gold edge and glow.

  No green, and no AC. *(owner chose option C, then "no green")*
- **D5 · The total rises out of the roll.** The die lands on its natural number, the bonus flies in, and the face counts up to the total, with "13 + 6" small beside it. *(owner asked for it)*
  - *Changed by the owner, 2026-12-27, on slice 4's pictures:* the die keeps its natural number; the bonus flies in and the sum beside the die counts up to the total ("13 + 6 = 19"), which the pill then carries. A d20 face showing the total read as a die that cannot be.
- **D6 · Hidden AC and DC.** Only the character's own numbers show. Never a foe's AC or a check's DC, disguised or not ("needs 7" is a leak). *(owner, via coordinator)*
- **D7 · Announced targets at dramatic moments.** The DM says "You need a 15." when the moment calls for it. Engine rules pick the moments, and the adventure data can also mark a check to announce (an id-level flag, never book text). *(owner)*
- **D8 · Odds in words:** "likely", "even odds" or "a long shot", with an "Odds in words" switch under Settings › At the table, on by default. *(owner, via coordinator)*
- **D9 · What you know.** A foe's note records what the party has learned: "a 15 hit it · a 9 missed". *(owner, via coordinator)*
- **D10 · Portraits and HP bars.** Seats show a portrait, a name and an HP bar with numbers. Tokens wear the portrait, with a ring that shows HP. *(owner asked for it)*
- **D11 · Tokens fill one square,** placed from the encounter's [column, row] data. *(coordinator, from the books check)*
- **D12 · Five patterns borrowed from BG3** (borrowing its ideas, not its look): action pips, path preview with a reach warning, area preview that marks allies, condition marks on portraits and tokens, and companion reactions. *(owner: "mock all 5")*
- **D13 · Icons from game-icons.net.** *(owner approved the download)*, including the action pips: crossed swords for the action, a lightning arc for the bonus action, a deflecting shield for the reaction and a boot for movement.
- **D14 · Book adventures wear the book's own character art** (NPCs, monsters, pregens) as avatars and tokens. Icons are the fallback. *(owner)*
- **D15 · Conditions change the token itself.** Not only a corner mark:
  - blindfold for blinded;
  - lying flat for prone;
  - faint and dashed for invisible;
  - grey for incapacitated, paralyzed and petrified;
  - a rope to the grappler for grappled;
  - chains for restrained;
  - a violet wash for poisoned;
  - stars for stunned;
  - a gold halo for concentrating;
  - and so on for the rest.

  Several at once: the strongest look wins, and the rest are marks on the rim. Hovering or long-pressing names the condition and its source. Foes get the same treatments. *(owner asked)*
- **D16 · Five patterns borrowed from Foundry VTT** (its ideas, not its look): *(owner: "mock all 5")*
  - fog of war and light, where the map shows only what the party has seen and each token sees by its light;
  - map pins, where the book's area markers open that area's notes;
  - target first, where tapping a foe marks it and the action list shows the odds against it;
  - doors on the map that open, can be listened at or forced;
  - roll lines that unfold to show your own dice and bonuses.

- **D17 · Direction A, "At the Table", is the base.** *(owner, via coordinator, 2026-12-25)*
- **D18 · Rose for charmed and violet for poisoned are allowed,** always together with their shape (a heart, a drop). They join ink, gold and red. *(owner, via coordinator)*
- **D19 · Screen-only slices start now on the UI track,** using the game's existing die library, not a new one. *(owner, via coordinator)*

Not yet decided:
- **A portrait set for heroes the player creates.**

## Text must fit (owner, 2026-12-25)

Some mock text did not fit its box. From now on the mocks prove that text fits, and the game's goldens are checked against the same long text.

Every text slot uses one of three rules. Nothing is cut off without a rule saying so, and type never shrinks below its size step.
- **Wrap and grow:** prose, the DM's lines, choices, roll lines and notes wrap and push the box taller. Their surface scrolls if it has to.
- **Short form:** a name or label in a tight slot (a seat, a token tag, the pip labels, the rail) uses a short form: a first name, or a short spell name from the data. Hovering or long-pressing shows the full form.
- **Ellipsis, last resort:** only where neither of the other two works, and always with the full text on hover or long-press. Numbers (HP, feet, totals) never shorten.

How to check:
- **Mocks:** `no-slop/fit/check.js` runs in headless Chrome. It lists every piece of text that is cut inside its own box, clipped by a container, off the page, or drawn over other text, and outlines each one. `fit/all.sh` runs it on every mock, normally and with `?stress`, which swaps in long names and spell names (the list is in check.js). The report goes to `fit/report.txt`.
- **The game:** the same long strings become a shared test fixture. See slice 0.

## Build plan for the UI track

Slices land in order. **ENGINE** marks a change to the rules engine and **PORT** a change to what the engine hands the UI; both need the owner's OK before work starts. A slice with neither touches only the Compose UI. Each slice ends with goldens of the real screen at desktop and phone size.

0. **Fit check on the goldens, before slices 1–5:**
   - Add a stress fixture with the same long names as `fit/check.js`.
   - Compose UI tests render each screen at desktop size, phone size, and text size A+.
   - The tests fail when any `Text` overflows visually (its `TextLayoutResult` overflows) or when two text nodes overlap.
   - Add stress goldens next to the normal ones, so each slice's goldens can be compared with its mock.

   Test fixtures only, no ENGINE or PORT change. One open question: a `shortName` in hero and NPC data would be a data field. Until then, the short form is the first word of the name. *(owner, "text must fit")*
1. **Flat look and rule snapping,** on direction A. Drop the tilt and stacking from reading surfaces, and add a ruled-text helper so the journal and notes sit on their rules. *(D1, D3, D17)*
2. **Actions as a list on the DM's screen.** Replace the dealt cards in a fight with numbered rows: name, reach, damage and your bonus. The reaction prompt and the spell sub-list use the same rows. *(D1)*
3. **Seats with portraits and HP bars,** and portrait tokens with an HP ring, one square each. **PORT** if heroes have no portrait field today (they have only a name and initials). Shipped heroes get game-icons portraits, credited through the notices pipeline. *(D10, D11, D13)*
4. **Dice result pill and the count-up,** drawn with the existing die library. Outcome sentences come from a written pool keyed by outcome, attacker, weapon and target; a language model can take them over later. A "less motion" path shows the end frame. **PORT**, to check: the view needs the attacker, weapon, target and outcome of each roll. *(D4, D5, D19)*
5. **The thrown die for every roll** (checks, saves, death saves, Hit Dice, level-up HP), from the existing die library. **PORT**, to check: every roll, not only attacks, must reach the UI as an event. *(D2, D19)*
6. **Hide AC and DC, and show odds as words,** plus the Settings switch. **ENGINE + PORT**: the engine works out the chance and hands the UI a band (likely, even odds, a long shot) instead of any target number. Remove every target number from the view. *(D6, D8)*
7. **What you know.** **ENGINE + PORT + save**: party knowledge per foe (rolls that hit, rolls that missed), kept in the save and shown in the foe's note. *(D9)*
8. **Action pips.** The action, bonus action and reaction pips plus the movement gauge sit in your seat. **PORT**, to check: the action economy left this turn. *(D12, D13)*
9. **Conditions on seats and tokens:** a mark in the seat with rounds left, and the token's own look for each condition. **PORT**, to check: conditions with durations and their sources ("Grappled by F1"). *(D12, D15)*
10. **Path preview** with cost in feet and a warning when leaving a foe's reach. **ENGINE + PORT**: the cost of a path and a reach check. It needs walls in the map data (Croaker Cave declares none). *(D12)*
11. **Area preview**: the template on the map, who it catches, and allies marked. **ENGINE + PORT**: the targets inside a template for a given aim. *(D12)*
12. **Announced targets.** **ENGINE + data schema + checkPack**: stakes rules, plus an `announce` flag on checks in the adventure data. *(D7)*
13. **Companion reactions** ("Bram approves"). **ENGINE + save**: approval state per companion. The lines come from a pool now and from a language model later. *(D12)*
14. **Book character art.** **Books track + data schema + checkPack**: the save-book import keeps each character's art, and NPC and monster entries gain an art id. The UI shows the book art and falls back to icons. *(D14)*

15. **Target first.** Tap a foe to target it, and the action list shows odds against that target. **PORT**: odds for a chosen target (with slice 6). *(D16, D8)*
16. **Roll lines that unfold:** the sentence first, then your own d20, bonuses and damage dice on tap. **PORT**, to check: the parts of each roll, with the target's numbers left out. *(D16, D6)*
17. **Map pins.** The book's area markers become pins that open what the party knows of that area. **ENGINE + save**: which areas the party has visited. **Data schema + checkPack**: pin positions per area, ids and coordinates only, never book text. *(D16)*
18. **Fog of war and light.** The map hides what no one has seen, and each token sees by its light (bright, dim, darkvision). **ENGINE + PORT + save**: line of sight against walls, light sources, and the explored area kept in the save. It needs walls in the map data. *(D16)*
19. **Doors on the map:** open, listen, force, and locked doors. **ENGINE + PORT**: doors as wall segments with a state, and the checks to listen or force. **Data schema + checkPack**: door positions in the battle map, never book text. *(D16)*
    - *Built, smallest version (2026-12-27):* a door is a battle map object that fills its squares (`door: open|closed|locked`, `forceDc`; the reader refuses a door that does not fill). Its squares are wall only while it is shut. The player alone opens or shuts a door within 5 feet once a turn, free, as a free object interaction, but never on someone in the doorway, and forces a locked one with the action, a Strength (Athletics) check against `forceDc` whose DC the label hides. A door can still be broken like any object. Companions and monsters never use doors, since the policies don't pick them. Left out: listening, picking locks, and a door's state kept between fights (owner). The goblin ambush's roadside map gains a shut gate across the south-east gap in the pines (owner, 2026-12-27: shipped maps may gain doors), and the rearguard's map, the same road, the same gate (owner, 2026-12-28). The rearguard's gate shuts L11 and M11, where the recorded fight from seed u8a could walk: this game's own recording after the reroll (`kotlin-after-359/goblin-ambush/combat-struck.json`) is patched to show it, and the old game's views in `testing/dnd-views` stay as recorded, headless's `comparableFights` setting the gate's squares aside on both sides. The board draws a shut door as a thick slab outlined in ink across its doorway, a locked one with a lock ringed on it, and an open one as a leaf turned on its hinge at each outer end of the doorway, inside the door's squares, with the faint arc it swung through; by touch the zoom row keeps clear of doors as it does of tokens.

Slices 0 to 5 can start now: they touch only the UI, or only need checks of what the port already carries. Slices 6 to 19 wait for the owner's OK on their engine and port parts.
