# Verification: Kotlin: keep the story and manifest fields only the UI reads

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 09:44:14 UTC | full check | build | passed | 0 | 148.8s |
| 2 | 2026-12-21 14:43:30 UTC | full check | build | passed | 0 | 250.2s |
| 3 | 2026-12-21 15:26:05 UTC | full check | build | failed | 1 | 73.7s |
| 4 | 2026-12-21 15:40:22 UTC | full check | build | failed | 1 | 94.2s |
| 5 | 2026-12-21 17:34:18 UTC | full check | build | failed | 1 | 59.2s |
| 6 | 2026-12-21 18:58:47 UTC | full check | build | passed | 0 | 117.1s |

## Run 1

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test`

End of the output:

```
[22m[2m)[22m[33m 1958[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/crafting.test.ts [2m([22m[2m3 tests[22m[2m)[22m[33m 1874[2mms[22m[39m
   [32m✓[39m crafting, downtime and spell preparation (#175) [2m(3)[22m
     [33m[2m✓[22m[39m replicates a plan its level allows where the party can rest, the oldest vanishing past the cap[33m 1868[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-class-choices.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 7[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-twins.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 1922[2mms[22m[39m
   [32m✓[39m SRD copies [2m(2)[22m
     [33m[2m✓[22m[39m play their encoding in the shipped adventures[33m 1921[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/buffs-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [32m✓[39m [30m[42m unit [49m[39m tests/kokoro-files.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 40[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/granted-options-books.test.ts [2m([22m[2m3 tests[22m[2m | [22m[33m3 skipped[39m[2m)[22m
 [32m✓[39m [30m[42m unit [49m[39m tests/dice-3d.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 8[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/variant-rules.test.ts [2m([22m[2m5 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 2026[2mms[22m[39m
   [32m✓[39m variant rules (#190) [2m(5)[22m
     [33m[2m✓[22m[39m keeps the rules a run turns on in its state, and none when it turns none on[33m 2000[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/travel.test.ts [2m([22m[2m3 tests[22m[2m)[22m[33m 1967[2mms[22m[39m
   [32m✓[39m travel, shelters and wards between scenes (#152) [2m(3)[22m
     [33m[2m✓[22m[39m gets the party away from a fight it may flee, and does nothing where it may not[33m 1960[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/event-payloads.test.ts [2m([22m[2m86 tests[22m[2m)[22m[33m 6250[2mms[22m[39m
   [32m✓[39m every D&D event payload its schema accepts [2m(86)[22m
     [33m[2m✓[22m[39m dnd5.5e:characterChosen folds into a valid state[33m 827[2mms[22m[39m
     [33m[2m✓[22m[39m dnd5.5e:combatStarted folds into a valid state[33m 888[2mms[22m[39m
     [33m[2m✓[22m[39m dnd5.5e:treasureFound folds into a valid state[33m 304[2mms[22m[39m
     [33m[2m✓[22m[39m dnd5.5e:gearChanged folds into a valid state[33m 382[2mms[22m[39m
     [33m[2m✓[22m[39m dnd5.5e:summoned folds into a valid state[33m 489[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/social-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/shape-changing-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/charm-books.test.ts [2m([22m[2m3 tests[22m[2m | [22m[33m3 skipped[39m[2m)[22m
 [32m✓[39m [30m[42m unit [49m[39m tests/properties.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 1964[2mms[22m[39m
   [32m✓[39m D&D state [2m(2)[22m
     [33m[2m✓[22m[39m a save of any run loads back to the same state (with seed=20261112)[33m 1857[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/older-entries.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 1946[2mms[22m[39m
   [32m✓[39m older books' entries (#182) [2m(4)[22m
     [33m[2m✓[22m[39m raises any two abilities, or any three by 1, for a background listing all six[33m 1928[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/older-entries-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
(node:96794) ExperimentalWarning: localStorage is not available because --localstorage-file was not provided.
(Use `node --trace-warnings ...` to show where the warning was created)
 [32m✓[39m [30m[42m unit [49m[39m tests/sound-credits.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/multiattack-uses.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 30[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/llama-client.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 38[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/cli.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 4428[2mms[22m[39m
   [32m✓[39m book tool command lines [2m(4)[22m
     [33m[2m✓[22m[39m import shows its usage, and splits a source into entries[33m 1734[2mms[22m[39m
     [33m[2m✓[22m[39m import:world writes nothing where there are no books[33m 931[2mms[22m[39m
     [33m[2m✓[22m[39m narrate lists the adventures, and refuses a voice it hasn't[33m 1310[2mms[22m[39m
     [33m[2m✓[22m[39m store:pack writes a package's zip and the store's index[33m 451[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/terrain-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/reused-spells-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [32m✓[39m [30m[42m unit [49m[39m tests/precedence.test.ts [2m([22m[2m8 tests[22m[2m)[22m[33m 14609[2mms[22m[39m
   [32m✓[39m content precedence [2m(8)[22m
     [33m[2m✓[22m[39m ranks the PHB over the SRD, and the SRD over a 2014 book[33m 2154[2mms[22m[39m
     [33m[2m✓[22m[39m lets an adventure's precedence win for its own run[33m 3598[2mms[22m[39m
     [33m[2m✓[22m[39m gives the same order whatever order the files are found in[33m 3106[2mms[22m[39m
     [33m[2m✓[22m[39m reports a precedence that names an unloaded plugin, or sits on a rules plugin[33m 990[2mms[22m[39m
     [33m[2m✓[22m[39m still loads a save made before precedence[33m 1859[2mms[22m[39m
     [33m[2m✓[22m[39m keeps goblin-ambush's content in id order[33m 1364[2mms[22m[39m
     [33m[2m✓[22m[39m keeps haunted-house's content in id order[33m 1528[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dice.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 14[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/boundaries.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 234[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/system.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 5[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/check-bundle.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 55[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/feat-campaign.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 2126[2mms[22m[39m
   [32m✓[39m campaign prerequisites [2m(2)[22m
     [33m[2m✓[22m[39m offers a feat that needs a campaign only in an adventure set there[33m 2125[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/tauri-files.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 5[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/fill-read-aloud.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 16[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/illusions-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/summons-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [32m✓[39m [30m[42m unit [49m[39m tests/markdown.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/board.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/semver.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 3[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/skills.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/frame-kinds.test.ts [2m([22m[2m1 test[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/desktop.test.ts [2m([22m[2m60 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 51540[2mms[22m[39m
   [32m✓[39m playing through the shell's session [2m(25)[22m
     [33m[2m✓[22m[39m starts with the chosen difficulty and keeps it through a save and a restart[33m 3388[2mms[22m[39m
     [33m[2m✓[22m[39m undoes the last choice on Story, and the same choice rolls the same dice again[33m 2608[2mms[22m[39m
     [33m[2m✓[22m[39m offers no undo on Normal or Hard[33m 4238[2mms[22m[39m
     [33m[2m✓[22m[39m makes a character on the sheet, with Back on Normal only while making it[33m 2884[2mms[22m[39m
     [33m[2m✓[22m[39m asks before a story choice that ends the adventure while another carries on[33m 2034[2mms[22m[39m
     [33m[2m✓[22m[39m keeps the clues found as leads, and the rolls made, from the events[33m 2054[2mms[22m[39m
     [33m[2m✓[22m[39m plays a fight, saves mid-fight, loads and reaches an end[33m 4177[2mms[22m[39m
     [33m[2m✓[22m[39m tells a dead character from a fallen party and from a win[33m 5200[2mms[22m[39m
     [33m[2m✓[22m[39m keeps an earlier run's autosave when a new run starts[33m 1849[2mms[22m[39m
     [32m✓[39m save slots [2m(2)[22m
       [33m[2m✓[22m[39m keeps manual saves beside the autosave, newest first, and Continue takes the newest[33m 2048[2mms[22m[39m
       [33m[2m✓[22m[39m loads saves from before save cards, and fills in their details[33m 3884[2mms[22m[39m
     [33m[2m✓[22m[39m shows the shipped adventures' own art and credits with no books[33m 3739[2mms[22m[39m
     [33m[2m✓[22m[39m finds a monster's picture by name and ignores art that isn't an image[33m 1948[2mms[22m[39m
     [33m[2m✓[22m[39m finds chapter, item and coin pictures, a monster's through subjects, a save's cover, and a book's cover for the rest[33m 2049[2mms[22m[39m
     [33m[2m✓[22m[39m offers rests at the campfire, apart from the scene's choices[33m 1566[2mms[22m[39m
     [33m[2m✓[22m[39m finds nothing to recover after resting at full health[33m 3943[2mms[22m[39m
     [33m[2m✓[22m[39m groups a character's combat options and explains them[33m 1956[2mms[22m[39m
     [33m[2m✓[22m[39m names the caster of a spell that never rolls, before its effect[33m 1691[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/session-cache.test.ts [2m([22m[2m3 tests[22m[2m)[22m[33m 6972[2mms[22m[39m
   [32m✓[39m the session's loaded content [2m(1)[22m
     [33m[2m✓[22m[39m is reused until a plugin's files change[33m 4068[2mms[22m[39m
   [32m✓[39m the menu [2m(2)[22m
     [33m[2m✓[22m[39m still lists everything when an adventure.yaml is malformed[33m 1563[2mms[22m[39m
     [33m[2m✓[22m[39m lists saves from their details without reading each save[33m 1337[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd52-summons.test.ts [2m([22m[2m1 test[22m[2m)[22m[33m 1557[2mms[22m[39m
   [32m✓[39m srd52's summons [2m(1)[22m
     [33m[2m✓[22m[39m name only srd52 entries that load[33m 1556[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/play-cli.test.ts [2m([22m[2m2 tests[22m[2m)[22m[33m 4640[2mms[22m[39m
   [32m✓[39m the play CLI's script protocol [2m(2)[22m
     [33m[2m✓[22m[39m prints the opening screen and one versioned line per command[33m 2696[2mms[22m[39m
     [33m[2m✓[22m[39m exits 1 on a bad command, printing the error with the screen[33m 1940[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-classes.test.ts [2m([22m[2m13 tests[22m[2m)[22m[33m 3986[2mms[22m[39m
   [32m✓[39m SRD 5.2 classes without books [2m(13)[22m
     [33m[2m✓[22m[39m barbarian levels from 1 to 20 through the real level-up decisions[33m 305[2mms[22m[39m
     [33m[2m✓[22m[39m cleric levels from 1 to 20 through the real level-up decisions[33m 301[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/headless.test.ts [2m([22m[2m13 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 35343[2mms[22m[39m
   [32m✓[39m headless play of goblin-ambush [2m(4)[22m
     [33m[2m✓[22m[39m plays a fight, treasure, equipping, a rest, a save and load, an ending and a restart[33m 12097[2mms[22m[39m
     [33m[2m✓[22m[39m chooses only what is on screen[33m 4315[2mms[22m[39m
     [33m[2m✓[22m[39m casts Bless on targets picked one by one, and a save replays them[33m 3874[2mms[22m[39m
     [33m[2m✓[22m[39m keeps a sheet's hinted buttons, disabled, while the fight doesn't offer them[33m 1879[2mms[22m[39m
   [32m✓[39m headless random play of every adventure [2m(9)[22m
     [33m[2m✓[22m[39m finishes goblin-ambush with seed headless-0[33m 2043[2mms[22m[39m
     [33m[2m✓[22m[39m finishes goblin-ambush with seed headless-1[33m 2284[2mms[22m[39m
     [33m[2m✓[22m[39m finishes goblin-ambush with seed headless-2[33m 2396[2mms[22m[39m
     [33m[2m✓[22m[39m finishes goblin-ambush with seed headless-3[33m 2278[2mms[22m[39m
     [33m[2m✓[22m[39m finishes haunted-house with seed headless-0[33m 1066[2mms[22m[39m
     [33m[2m✓[22m[39m finishes haunted-house with seed headless-1[33m 950[2mms[22m[39m
     [33m[2m✓[22m[39m finishes haunted-house with seed headless-2[33m 1028[2mms[22m[39m
     [33m[2m✓[22m[39m finishes haunted-house with seed headless-3[33m 1111[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/golden-saves.test.ts [2m([22m[2m17 tests[22m[2m)[22m[33m 19132[2mms[22m[39m
   [32m✓[39m golden saves [2m(15)[22m
     [33m[2m✓[22m[39m after-loot loads, folds to its snapshot and plays on[33m 2098[2mms[22m[39m
     [33m[2m✓[22m[39m camp-potion loads, folds to its snapshot and plays on[33m 1712[2mms[22m[39m
     [33m[2m✓[22m[39m death-saves loads, folds to its snapshot and plays on[33m 1675[2mms[22m[39m
     [33m[2m✓[22m[39m haunted-house-dread loads, folds to its snapshot and plays on[33m 1537[2mms[22m[39m
     [33m[2m✓[22m[39m haunted-house loads, folds to its snapshot and plays on[33m 1461[2mms[22m[39m
     [33m[2m✓[22m[39m level-up loads, folds to its snapshot and plays on[33m 1379[2mms[22m[39m
     [33m[2m✓[22m[39m long-rest loads, folds to its snapshot and plays on[33m 1371[2mms[22m[39m
     [33m[2m✓[22m[39m mid-combat loads, folds to its snapshot and plays on[33m 1430[2mms[22m[39m
     [33m[2m✓[22m[39m mid-creation loads, folds to its snapshot and plays on[33m 1242[2mms[22m[39m
     [33m[2m✓[22m[39m mid-rest loads, folds to its snapshot and plays on[33m 1035[2mms[22m[39m
     [33m[2m✓[22m[39m shop loads, folds to its snapshot and plays on[33m 874[2mms[22m[39m
     [33m[2m✓[22m[39m wizard-reaction loads, folds to its snapshot and plays on[33m 795[2mms[22m[39m
     [33m[2m✓[22m[39m loads a save holding an effect tied to a dead caster's turn, and clears it as that turn is passed over[33m 819[2mms[22m[39m
     [33m[2m✓[22m[39m refuses at load a save whose waiting step the rules no longer know[33m 881[2mms[22m[39m
     [33m[2m✓[22m[39m refuses at load a waiting step whose payload no longer fits[33m 822[2mms[22m[39m

[2m Test Files [22m [1m[32m131 passed[39m[22m[2m | [22m[33m25 skipped[39m[90m (156)[39m
[2m      Tests [22m [1m[32m2162 passed[39m[22m[2m | [22m[33m176 skipped[39m[90m (2338)[39m
[2m   Start at [22m 10:43:13
[2m   Duration [22m 60.66s[2m (tests 76%, import 12%, transform 8%, setup 3%)[22m

```

## Run 2

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test`

End of the output:

```
49m[39m tests/charm.test.ts [2m([22m[2m10 tests[22m[2m)[22m[33m 4713[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/feat-spells.test.ts [2m([22m[2m7 tests[22m[2m)[22m[33m 4778[2mms[22m[39m
   [32m✓[39m spell-table feats [2m(7)[22m
     [33m[2m✓[22m[39m casts a feat's spells with the ability chosen for it, the one it raised, or the one of the feat it follows[33m 4677[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/movement-r3.test.ts [2m([22m[2m5 tests[22m[2m)[22m[33m 4767[2mms[22m[39m
   [32m✓[39m swimming and water [2m(3)[22m
     [33m[2m✓[22m[39m costs a walker double in water, but not a swimmer or one walking on it[33m 4692[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/condition-rules.test.ts [2m([22m[2m10 tests[22m[2m)[22m[33m 4162[2mms[22m[39m
   [32m✓[39m condition rules (#214) [2m(10)[22m
     [33m[2m✓[22m[39m makes a Prone creature crawl, at 1 extra foot for each foot[33m 4071[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/random-tables.test.ts [2m([22m[2m8 tests[22m[2m)[22m[33m 3340[2mms[22m[39m
   [32m✓[39m random tables and open-ended effects (#177) [2m(8)[22m
     [33m[2m✓[22m[39m surges on a d20 of 20 after a slot spell of its class, once a turn, and rolls the table[33m 3248[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/variant-rules.test.ts [2m([22m[2m5 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 3231[2mms[22m[39m
   [32m✓[39m variant rules (#190) [2m(5)[22m
     [33m[2m✓[22m[39m keeps the rules a run turns on in its state, and none when it turns none on[33m 3216[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/grapple-drag.test.ts [2m([22m[2m6 tests[22m[2m)[22m[33m 3286[2mms[22m[39m
   [32m✓[39m dragging a grappled creature [2m(3)[22m
     [33m[2m✓[22m[39m costs double out of the hold's reach, and farther only by letting go[33m 3242[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/boundaries.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 67[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/travel.test.ts [2m([22m[2m3 tests[22m[2m)[22m[33m 3035[2mms[22m[39m
   [32m✓[39m travel, shelters and wards between scenes (#152) [2m(3)[22m
     [33m[2m✓[22m[39m gets the party away from a fight it may flee, and does nothing where it may not[33m 3028[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/social.test.ts [2m([22m[2m5 tests[22m[2m)[22m[33m 3118[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/store-pack.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 382[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/engine.test.ts [2m([22m[2m69 tests[22m[2m)[22m[33m 2126[2mms[22m[39m
   [32m✓[39m the test bot [2m(7)[22m
     [33m[2m✓[22m[39m any seed gives a replayable run (with seed=20261112)[33m 1086[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/webp.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 245[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/older-entries.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 2930[2mms[22m[39m
   [32m✓[39m older books' entries (#182) [2m(4)[22m
     [33m[2m✓[22m[39m raises any two abilities, or any three by 1, for a background listing all six[33m 2913[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/node-storage.test.ts [2m([22m[2m9 tests[22m[2m)[22m[32m 276[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-twins.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 3041[2mms[22m[39m
   [32m✓[39m SRD copies [2m(2)[22m
     [33m[2m✓[22m[39m play their encoding in the shipped adventures[33m 3041[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/loader.test.ts [2m([22m[2m78 tests[22m[2m)[22m[32m 297[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/crafting.test.ts [2m([22m[2m3 tests[22m[2m)[22m[33m 3035[2mms[22m[39m
   [32m✓[39m crafting, downtime and spell preparation (#175) [2m(3)[22m
     [33m[2m✓[22m[39m replicates a plan its level allows where the party can rest, the oldest vanishing past the cap[33m 3031[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/trust-boundaries.test.ts [2m([22m[2m17 tests[22m[2m)[22m[32m 206[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-oneoffs.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 242[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/check-bundle.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 178[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/kokoro-files.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 124[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd52-summons.test.ts [2m([22m[2m1 test[22m[2m)[22m[33m 2930[2mms[22m[39m
   [32m✓[39m srd52's summons [2m(1)[22m
     [33m[2m✓[22m[39m name only srd52 entries that load[33m 2924[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-monster-actions.test.ts [2m([22m[2m43 tests[22m[2m)[22m[33m 311[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/llama-client.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 30[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/coverage.test.ts [2m([22m[2m16 tests[22m[2m)[22m[32m 44[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-older-books.test.ts [2m([22m[2m31 tests[22m[2m)[22m[32m 65[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-items.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 40[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-books.test.ts [2m([22m[2m16 tests[22m[2m)[22m[32m 140[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/save-kinds.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 23[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/multiattack-uses.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 13[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/plugin-install.test.ts [2m([22m[2m9 tests[22m[2m)[22m[32m 104[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/srd-data.test.ts [2m([22m[2m16 tests[22m[2m)[22m[33m 444[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/fill-read-aloud.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 8[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dice.test.ts [2m([22m[2m10 tests[22m[2m)[22m[32m 40[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/dice-3d.test.ts [2m([22m[2m7 tests[22m[2m)[22m[32m 8[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/run-job.test.ts [2m([22m[2m11 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/store.test.ts [2m([22m[2m9 tests[22m[2m)[22m[32m 11[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/rulings.test.ts [2m([22m[2m13 tests[22m[2m)[22m[32m 8[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/system.test.ts [2m([22m[2m12 tests[22m[2m)[22m[32m 16[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/tauri-files.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 5[2mms[22m[39m
(node:46476) ExperimentalWarning: localStorage is not available because --localstorage-file was not provided.
(Use `node --trace-warnings ...` to show where the warning was created)
 [32m✓[39m [30m[42m unit [49m[39m tests/sound-credits.test.ts [2m([22m[2m4 tests[22m[2m)[22m[32m 6[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/read-aloud.test.ts [2m([22m[2m15 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/cues.test.ts [2m([22m[2m8 tests[22m[2m)[22m[32m 83[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/markdown.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/families.test.ts [2m([22m[2m6 tests[22m[2m)[22m[32m 10[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/semver.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/world.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 10[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/board.test.ts [2m([22m[2m2 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/sound.test.ts [2m([22m[2m18 tests[22m[2m)[22m[32m 9[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/properties.test.ts [2m([22m[2m4 tests[22m[2m)[22m[33m 4357[2mms[22m[39m
   [32m✓[39m D&D state [2m(2)[22m
     [33m[2m✓[22m[39m a save of any run loads back to the same state (with seed=20261112)[33m 4166[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/import-class-choices.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 10[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/desktop.test.ts [2m([22m[2m60 tests[22m[2m | [22m[33m1 skipped[39m[2m)[22m[33m 90003[2mms[22m[39m
   [32m✓[39m the content endpoint [2m(7)[22m
     [33m[2m✓[22m[39m keeps at most a few reads in flight, so a whole book loads in a browser[33m 421[2mms[22m[39m
   [32m✓[39m playing through the shell's session [2m(25)[22m
     [33m[2m✓[22m[39m starts with the chosen difficulty and keeps it through a save and a restart[33m 6381[2mms[22m[39m
     [33m[2m✓[22m[39m undoes the last choice on Story, and the same choice rolls the same dice again[33m 4496[2mms[22m[39m
     [33m[2m✓[22m[39m offers no undo on Normal or Hard[33m 6228[2mms[22m[39m
     [33m[2m✓[22m[39m makes a character on the sheet, with Back on Normal only while making it[33m 3839[2mms[22m[39m
     [33m[2m✓[22m[39m asks before a story choice that ends the adventure while another carries on[33m 3490[2mms[22m[39m
     [33m[2m✓[22m[39m keeps the clues found as leads, and the rolls made, from the events[33m 3153[2mms[22m[39m
     [33m[2m✓[22m[39m plays a fight, saves mid-fight, loads and reaches an end[33m 6299[2mms[22m[39m
     [33m[2m✓[22m[39m tells a dead character from a fallen party and from a win[33m 8507[2mms[22m[39m
     [33m[2m✓[22m[39m keeps an earlier run's autosave when a new run starts[33m 3545[2mms[22m[39m
     [32m✓[39m save slots [2m(2)[22m
       [33m[2m✓[22m[39m keeps manual saves beside the autosave, newest first, and Continue takes the newest[33m 2986[2mms[22m[39m
       [33m[2m✓[22m[39m loads saves from before save cards, and fills in their details[33m 7300[2mms[22m[39m
     [33m[2m✓[22m[39m shows the shipped adventures' own art and credits with no books[33m 7274[2mms[22m[39m
     [33m[2m✓[22m[39m finds a monster's picture by name and ignores art that isn't an image[33m 4222[2mms[22m[39m
     [33m[2m✓[22m[39m finds chapter, item and coin pictures, a monster's through subjects, a save's cover, and a book's cover for the rest[33m 3926[2mms[22m[39m
     [33m[2m✓[22m[39m offers rests at the campfire, apart from the scene's choices[33m 3634[2mms[22m[39m
     [33m[2m✓[22m[39m finds nothing to recover after resting at full health[33m 7834[2mms[22m[39m
     [33m[2m✓[22m[39m groups a character's combat options and explains them[33m 2820[2mms[22m[39m
     [33m[2m✓[22m[39m names the caster of a spell that never rolls, before its effect[33m 3414[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/frame-kinds.test.ts [2m([22m[2m1 test[22m[2m)[22m[32m 4[2mms[22m[39m
 [32m✓[39m [30m[42m unit [49m[39m tests/skills.test.ts [2m([22m[2m3 tests[22m[2m)[22m[32m 2[2mms[22m[39m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/ability-check-books.test.ts [2m([22m[2m6 tests[22m[2m | [22m[33m6 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/builder-grants-books.test.ts [2m([22m[2m7 tests[22m[2m | [22m[33m7 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/buffs-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/auras-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/companions-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/explore-books.test.ts [2m([22m[2m8 tests[22m[2m | [22m[33m8 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/charm-books.test.ts [2m([22m[2m3 tests[22m[2m | [22m[33m3 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/combat-extras-books.test.ts [2m([22m[2m5 tests[22m[2m | [22m[33m5 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/familiar-feats.test.ts [2m([22m[2m1 test[22m[2m | [22m[33m1 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/feat-spells-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/granted-options-books.test.ts [2m([22m[2m3 tests[22m[2m | [22m[33m3 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/magic-item-books.test.ts [2m([22m[2m29 tests[22m[2m | [22m[33m29 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/illusions-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/older-entries-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/reactions-defence-books.test.ts [2m([22m[2m5 tests[22m[2m | [22m[33m5 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/reused-spells-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/senses-movement-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/resource-pools-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/shape-changing-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/social-books.test.ts [2m([22m[2m4 tests[22m[2m | [22m[33m4 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/spell-features-books.test.ts [2m([22m[2m6 tests[22m[2m | [22m[33m6 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/strike-options-books.test.ts [2m([22m[2m16 tests[22m[2m | [22m[33m16 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/weapon-riders-books.test.ts [2m([22m[2m18 tests[22m[2m | [22m[33m18 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/terrain-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m
 [2m[90m↓[39m[22m [30m[42m unit [49m[39m tests/summons-books.test.ts [2m([22m[2m2 tests[22m[2m | [22m[33m2 skipped[39m[2m)[22m

[2m Test Files [22m [1m[32m131 passed[39m[22m[2m | [22m[33m25 skipped[39m[90m (156)[39m
[2m      Tests [22m [1m[32m2162 passed[39m[22m[2m | [22m[33m176 skipped[39m[90m (2338)[39m
[2m   Start at [22m 15:41:54
[2m   Duration [22m 95.73s[2m (tests 79%, import 12%, transform 5%, setup 4%)[22m

```

## Run 3

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books
```

## Run 4

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books
```

## Run 5

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 4.actions.0.activation.resolution.onHit.1: Unrecognized key: "immuneWith"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 4.actions.0.activation.resolution.onHit.2: Unrecognized key: "immuneWith"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 43.actions.1.activation.resolution.onFail.1: Unrecognized key: "immuneWith"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 176.actions.1.activation.resolution.onFail.1: Unrecognized key: "immuneWith"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 176.actions.1.activation.resolution.onFail.2: Unrecognized key: "immuneWith"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 197.legendary.actions.1.activation.targeting: Invalid input
[srd52] plugins/rules/srd52/monsters/srd.yaml: 271.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 280.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
15 issues
Library coverage: no books
```

## Run 6

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test && ./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

End of the output:

```
bat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.school: necromancy is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.cost.2.gold: gold is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.creatureTypes: creatureTypes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.diedWithin: diedWithin is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.targeting.dead: dead is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.resolution.effects.0: reincarnate is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.activation.outOfCombat: outOfCombat is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 322.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet

> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests UP-TO-DATE
> Task :reroll-app:headless:check UP-TO-DATE
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar UP-TO-DATE
> Task :reroll-tools:importer-dnd:compileTestKotlin
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-tools:importer-dnd:test UP-TO-DATE
> Task :reroll-tools:importer-dnd:check UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:check UP-TO-DATE
> Task :reroll-tools:architecture:test UP-TO-DATE
> Task :reroll-tools:architecture:check UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:allTests UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check
> Task :reroll-plugins:dnd:compileTestKotlinJvm
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses
> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:allTests UP-TO-DATE
> Task :reroll-plugins:dnd:check UP-TO-DATE

BUILD SUCCESSFUL in 52s
179 actionable tasks: 79 executed, 100 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; macOS entry runs here
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run ui:build, cargo clippy --locked, cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, cargo fetches crates from crates.io/static.crates.io, not on the allowed list
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest with Linux baselines
- `npm run test:soak, npm run bot:check` (ci.yml / nightly; nightly, manual): different OS, pinned to ubuntu-latest
- `npx tauri build --debug` (ci.yml / bundle (ubuntu, windows, macos); weekly, manual): network, needs crates.io and bundler downloads; weekly only
