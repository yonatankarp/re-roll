# Kotlin rewrite: the D&D 5.5e track (slices D1 to D30)

This file is the source of truth for the D&D track: edit it here, each session under its own slices' sections.
Scripts named below (`oracle-dnd-*.ts`, `mutate-dnd*.py`, `gen-dnd-*.py`) lived in the session scratchpad of the
machine that ran them and are not in the repository.

Read-only design at first. Replaces placeholder slices 17 to 26 of
`kotlin-slices.md` (the engine track; its slices are called
"E<n>" below, e.g. E9 is the registry).

How this was read. Read fully by me: `engine/kernel/system.ts`, `plugins/systems/dnd5.5e/core/index.ts`,
`core/rules.ts`, every Kotlin file under `kotlin/kernel/.../system`, `D6System` and its types, the story port
(`Rules`, `StoryFrame`, `RunFrame`, `Choice`, `EncounterOutcomes`), the engine plan up to section 3 and its headings.
Surveyed by four read-only sub-agents (their coverage notes are repeated in section 6 as risks): schemas + stats +
character files; the combat spine and spatial helpers; effects + reactions + add-on subsystems; between-fights
rules + `state.ts` + tests + shipped data. NOT read line by line: the 96 leaf-effect, 262 passive and 103 modifier
variants, `stats/character.ts` past line ~420, `worth.ts`, `leaf.ts` 910-1830, `areas.ts`, `school.ts`, test
bodies. Nothing under any `books/` was opened. Oracle probe that proves the method works:
`oracle-dnd-probe.ts` (run with `node <file>.ts` under Node 26,
which strips types itself; there is no `tsx` in the worktree and none is needed).

Naming rule (owner): an id value class is nested in the type it identifies and named `Id` (`Spell.Id`,
`Monster.Id`, `CharacterClass.Id`), `@JvmInline value class Id(val value: String)`, validated, `toString()` = value.
The same holds for any value object that belongs to exactly one type: nested and named without the owner's prefix
(`Spell.Level`, `Weapon.Property`, `Actor.DeathSaves`, `Activation.Cost`). A value object several types share
(`AbilityScore`, `DamageType`, `DiceExpression`, `Size`, `CreatureType`, `Duration`, `Dc`, `Coins`, `Level`) or with no
owner stays top-level. Kernel/story ids are written in their future form here: `Encounter.Id`, `Scene.Id`,
`Actor.Id` (today `EncounterId`, `SceneId`, `ActorId`), `Option.Id`, `Outcome.Key`.

---

## 1. Inventory of the TS plugin

`plugins/systems/dnd5.5e/` is 86.8k lines: `core/` about 77k, `ui/` about 9.7k.

| Area | Files | Lines | What it does | Depends on |
|---|---|---|---|---|
| System definition | `core/index.ts` | 760 | `defineSystem`: 40-odd content kinds, 26 story effects/predicates, 105 frame kinds, settings, `createRun`, `resolveCheck`, `startEncounter`, `nextDecision`, `rests`, `sceneEntered`, `sceneActions`, `decidePolicy`, `tactical`. Wraps every frame in `withReveal` (fog) | everything |
| Content schemas | `schemas.ts`, `schemas/*` (20) | 6.7k | zod shapes of every content kind. Three big unions: `LeafEffect` 96 kinds, `Passive` 262, `Modifier` 103. `Resolution` = automatic / attack / save. `Formula` (12 term kinds), `Amount`, `Damage`, `ScaleStep` (5), `Targeting` (self / creatures / area, 7 shapes), `Check` (4 shapes), `ChoiceDef` (10), `ChoiceAnswer` (11), `Item` (6 types) | `#sdk` only. Order: basics → dice → modifiers → effects → activation → passives → features → entry kinds |
| Plain rules | `rules.ts`, `multiclass.ts`, `carry.ts`, `wounds.ts`, `multiattack-uses.ts`, `feature-rules.ts` | ~450 | `rollD20`, `finalDamage`, `halved`, `concentrationDc`, slot table, carrying, health words | schemas only. Pure |
| Derived statistics | `stats.ts`, `stats/*` (22) | 6.0k | `deriveStats(actor, access): Stats` (memoized): `characterStats` (one 1,100-line function), `monsterStats`, `summonStats`, abilities, AC, weapons, spell lists, formulas, dice, scaling, item numbers, spell rewrites | schemas, `state.ts` (Actor), and cyclically `metamagic`, `invocations`, `weapon-riders`, `cast-options`, `zones`, `combat/queries`, `environment`, `sight` |
| State and reducer | `state.ts` | 2.9k | `DndState`, `Actor` (about 60 fields), `ActiveEffect`, 86 event kinds, `applyDndEvent` = `settleSides(settleSummons(settleForms(applyOne)))`, turn advance, damage, death saves, end of combat, rest and time folding | schemas, `forms.ts` (cycle) |
| Space | `grid.ts`, `targeting.ts`, `sight.ts`, `fog.ts`, `zones.ts` | 2.8k | squares, distance, reachability (Dijkstra), cover (corner to corner), area shapes, light and senses, fog of war, zone geometry and zone modifiers | `grid`/`targeting` pure; the rest need state + content; `grid↔zones`, `sight↔zones` cycles |
| Combat spine | `combat.ts`, `combat/{start,turn,decisions,options,actions,movement,queries,ids,anchor,strikes,casting,durations}.ts` | 7.2k | start of fight, initiative, turn menu, action payment, movement, opportunity attacks, end of turn, end of combat | state, stats, effects, reactions (cycles) |
| Attack | `combat/attack.ts`, `combat/attack/*` (21) | 5.0k | attack roll, hit test, crit, reactions to a roll or hit, smites, mastery, miss riders, projectiles, concentration save | spine, effects, reactions |
| Effect resolution | `combat/effects.ts`, `combat/effects/*` (20) | 7.3k | `resolveAction` (automatic / save / attack), `leafEvents` (one exhaustive switch), `dealEvents` (damage order), `rollSave`, costs, targets, healing, zero HP, spell zones | one strongly connected component with reactions, areas, school, queries, legendary |
| Reactions and zones in play | `combat/reactions.ts`, `areas.ts`, `school.ts`, `counter.ts`, `dispel.ts` | 6.2k | moments (`react` frames), roll reactions, damage hooks, spell hooks, tables; zone ticks and entry; casting riders; Counterspell; Dispel | effects |
| Add-on combat subsystems | `combat/{summon,companions,familiar,mounts,grapple,swallow,falling,water,fear,confusion,madness,duel,heads,trade,wish,weapon-spell,ranged-smite,spell-riders,form-choice,damage-choice,check-choice}.ts`, `legendary.ts`, `forms.ts` | 5.6k | each a special case; none is a clean leaf (the spine calls into all of them) | spine, effects |
| Turn options | `actions.ts`, `actions/*` (13), `tactics.ts` | 3.3k | Dash, Dodge, Disengage, Hide, Help, Shove, Grapple, Study, Search, item use, bonus attacks, weapon mastery, `tacticalPolicy` | spine |
| Policy | `policy.ts`, `actions/policy.ts`, `worth.ts` | 2.9k | monsters by fixed rules, the party by a worth judge (`makeJudge`), gear and build policies. Rolls no dice (`AVERAGE`) | nearly everything |
| Class rules | `class-options.ts`, `class-rules.ts`, `trait-rules.ts`, `metamagic.ts`, `invocations.ts`, `weapon-riders.ts`, `cast-options.ts`, `movement-modes.ts` | 3.9k | in-fight class and species hooks | stats, spine |
| Characters | `character.ts`, `character-sheet.ts`, `swap.ts`, `grant.ts`, `reincarnate.ts`, `variants.ts`, `variant-rules.ts`, `tools.ts` | 4.6k | step-by-step creation, one-sheet creation (point buy), level-up, XP, companions' builds, re-picking answers, story-granted options | stats, content |
| Between fights | `rest.ts`, `gear.ts`, `shop.ts`, `camp.ts`, `scene.ts`, `explore.ts`, `environment.ts` | 4.4k | rests, treasure and gear, shop, casting between fights, scene damage and gold, scene checks, environment and disease | stats, effects |
| Import tooling | `import/*` (16) | 9.9k | HTML parsers for book pages | used by CLI only, plus `slugOf` (dispel) and `legendaryOf` (legendary) at run time |
| Tooling | `lint.ts`, `glossary.ts` | 400 | check-pack lint (built, T22: `lintEntry`, `engine-slices.md` section 57); UI term linking | — |
| UI | `ui/*` | 9.7k | board, dice, sound, creation and sheet views | out of scope (section 5.4) |

### Not to be ported

| TS | Why |
|---|---|
| `import/*`, `htmlParsers`, `importKinds`, `libraryKind` | Import tooling; never returns to the game seam (engine plan agrees). `slugOf` is 5 lines, re-written where Dispel needs it |
| `legendary.ts` `legendOf` fallback that parses legendary/lair actions out of `monster.text` | Exists for stat blocks imported before the structured fields. The adapter requires the structured fields; D-late slice reads only them. If shipped `srd52` still has text-only legendary monsters this becomes a content fix, not code (open question Q7) |
| `lint.ts`, `lint` hook | check-pack tooling: built, T22 (`lintEntry` in dnd-files, read by `dndCheck`; `engine-slices.md` section 57) |
| `glossary.ts` | UI data, no mechanics |
| `FRAME_KINDS`, `EVENT_SCHEMAS`, `frame()`, `dndEvent()`, `NS` string registries | Replaced by sealed `DndFrame`, `DndEvent` (engine plan 0.1) |
| `combat/ids.ts` `encodeOption`/`parseOption` and every id that policy parses back | Replaced by typed choices (section 2, S6). The "must not change" rule was for saves |
| Every "older saves" branch: hidden full-health potion option, hidden `create` option, optional `hadDisadvantage`, a creature with no square being in everyone's reach, `distanceFeet(null,…) = 0`, fights with no fog, `ActiveEffect.lasts`, `EffectEnded` with no `casterId`, items with versions counting as their first, creation `order` default, choices "never asked so old saves replay", swaps offered as scene actions for save reasons | Saves are a clean break |
| `combat/water.ts` `underwater` fight flag | Set by no encounter since #216; only older saves reach it. `UNDERWATER_PASSIVES` used by `environment.ts` stays with the environment slice |
| 2014-only: `SubclassSchema.edition`, 6-ability backgrounds with no feat, optional tool `ability`, the 2014 trap threat level, Sight Rot `penalty`, `DiseaseRecord.dc` (Cackle Fever 2014), `editionOf`/2014 precedence rank | The game plays 2024 only; a 2014 entry with a 2024 version is reference text. See Q5 for the two variant rules whose ids are `basic-rules-2014` |
| Module-level caches (`deriveStats` WeakMaps, `fog.ts` Maps, `legendOf`, `circleOptions`, `walksOf`, `auraBuilds`) and `saves.ts` `let echoing` | Hidden state in the domain. Recompute; memoize later only on a measured need, behind a value the caller holds |
| Dead: `bestSpeed`; types `ClassSwaps`, `DungeonFeature`, `CharacterOption`; barrel re-exports with no consumer (`FinishMoveSchema`, `LingeringSchema`, `MoveSchema`, `runAfterTurnStart`, `runAimArea`, `runMove`, `runPickTargets`, `downedEvents`, `incapacitatedEvents`); duplicate `ForetoldSchema`/`ForetoldUsedSchema` | Unused |
| `tactical(decision)` regex | Only the bot reads it. Returns in D30 as a typed question on the decision, if the bot still needs it |

---

## 2. Seam fit

### 2.1 Mapping

| Kotlin generic | D&D type | Notes |
|---|---|---|
| `State` | `DndState` | actors, combat (nullable), gold, difficulty, ambient, since-long-rest… grows per slice |
| `AnyCheck` | `DndCheck` (sealed: `Skill`, `Ability`, `Tool`, `Feature`) | TS `CheckSchema`'s four shapes |
| `AnyEncounter` | `DndEncounter` | id, monsters with counts, battlemap, loot, lair, sunlight |
| `OwnFrame` | `DndFrame` (sealed, ~100 at the end) | one class per TS frame kind that survives |
| `Effect` | `DndEffect` (sealed, 24) | `grantInspiration`, `awardXp`, `levelUp`, `shortRest`, `longRest`, `treasure`, `shop`, … |
| `Predicate` | `DndPredicate` (sealed, 3) | `HasInspiration`, `HasGold`, `Understands` |
| outcomes | `success`, `failure` | no groups |

The D&D module depends on **kernel only**. It never needs `story`: the story reaches it through its own `Rules`
port, which the run layer implements over `GameSystem`.

### 2.2 Proposed seam changes (for the engine track)

Each is "which type, what member, why". S1 to S4 block the first D slice that implements `GameSystem` (D13);
everything before D13 needs none of them.

**S1. Handlers must see the state.** `GameSystem.decideCheck(asked, dice)`, `startEncounter(encounter)`,
`runFrame(frame, dice)`, `applyEffect(effect)`, `decidePolicy(decision)` take no `State`. d6 got away with it
because its handlers read nothing. Every D&D handler reads the state (a check is the player's character's bonus;
an attack is two actors' statistics). Proposed signatures:
`decideCheck(asked, state, dice)`, `startEncounter(encounter, options, state, dice)`,
`runFrame(frame, state, dice)`, `applyEffect(effect, state, dice)`, `decidePolicy(decision, state)`.
`applyEffect` needs `dice` too (treasure rolls, scene damage, hit dice). `startEncounter` needs `dice` (initiative).
The story's `Rules.apply(effect)` is unchanged: whoever implements it closes over state and dice.

**S2. `startEncounter` needs the adventure's plans for how it may end.** Add kernel
`EncounterOptions(canFlee, defeatContinues, standOffWins)` (already owed by E8) as a parameter. D&D stores all
three in the fight and they decide how it ends.

**S3. The ways an encounter ends, and the other shared events D&D emits.** `NarrativeEvent` today has
`ActorDefeated`, `EncounterStarted`, `EncounterEnded` (won only), `GmOpportunity`. D&D emits and the engine reads:
`EncounterEnded(encounter, outcome: Victory | Defeat | Flee)`, `PartyDefeated`, `ActorDowned(actor)`,
`LevelGained(actor)`. All four are already in the engine plan's "returns in" table (E8, E11, "D&D slices");
this confirms the D slices that first emit them: D14 (`EncounterEnded` outcomes, `PartyDefeated`), D17
(`ActorDowned`), D25 (`LevelGained`). `ItemGained`/`ItemLost`: TS D&D never emits them (grep finds none in core);
do not add them for D&D.

**S4. The system must be given the run's content, and the cleanest way is at construction.** TS passes
`content(id)`/`contentIds()` into every call. Proposal: the kernel gains no content parameter anywhere. Instead a
system is built for a run from that run's content: `class DndSystem(rulebook: Rulebook) : GameSystem<…>`, and the
registry (E9) is handed a factory by the composition root. The kernel then needs one small type, a
`fun interface SystemFactory<C> { fun forRun(content: C): GameSystem<…> }` or simply a lambda in `app`. Why: (a) the
kernel cannot name `Rulebook`, and an untyped `Content.entry(id): ContentEntry?` would force a cast in every D&D
lookup (rule 3); (b) `holds(predicate, state)` and `nextDecision(state)` need content too (`understands`, the turn
menu) and would otherwise each grow a parameter. Consequence for d6: `object D6System` stays as it is (it reads no
content today). `SystemDefinition` (id, sdk, outcomes, content kinds) stays static and separate, which it already is.

**S5. `applyEvent` is too wide.** `applyEvent(state, event: SystemEvent)` accepts any system's events and the
shared narrative ones, so a D&D reducer written as `when (event)` needs an `else` (rule 3). Proposal: a seventh type
parameter `OwnEvent : SystemEvent`; `applyEvent(state: State, event: OwnEvent)`; and results that keep the two
families apart without a cast, e.g. `SystemResult<out E>(events: List<Occurrence<E>>, frames)` with
`sealed interface Occurrence<out E> { class Told(val event: NarrativeEvent); class Own<E>(val event: E) }`.
The exact shape is the engine track's; the requirement is: the D&D reducer is handed only `DndEvent`, and the order
of narrative and own events in one result is kept (the TS log is one ordered list). The TS D&D reducer has no case
for any narrative event (grep of `state.ts`), so it never needs them.

**S6. A decision must carry what is being asked, typed.** TS policy parses the decision id prefix
(`dnd5.5e:turn:…`), splits option ids on `|` and reads `decision.resume.payload`. In Kotlin `Decision.resume` is
private and `decidePolicy` gets a `Decision` it cannot look inside without a cast. Proposal:
`class Decision<out R : Resume>(id, actor, prompt, options, val resume: R)`, an eighth type parameter
`OwnResume : Resume` on `GameSystem`, `decidePolicy(decision: Decision<OwnResume>, state)`, and
`nextDecision(state): Decision<OwnResume>?`. D&D's `DndResume` is then a sealed type (`TurnOf(actor, choices)`,
`MoveTo(actor, squares)`, `PickTargets(…)`, `Reaction(…)`, `BuildStep(…)` …) whose members hold the typed choices;
`answered(Option.Id)` finds the choice by the id the resume itself generated. This deletes `encodeOption`/
`parseOption` and every prefix test. The engine holds `Decision<*>` for story decisions and never sends those to a
system. If the engine track prefers not to make `Decision` generic, the alternative is a
`SystemDecision<R>` beside the story's own decision type; either works for D&D.

**S7. `Decision.policy`.** A flag "the system's policy answers this even though the actor is the player" (TS
`policy: true`, set by `controlledChoice` while a foe controls the player's character). The turn loop (E11) reads
it. Needed by the charm/dominate slice (D-late), not before; listed so E11 leaves room.

**S8. Typed text answers.** Creation's name step lets the player type. Owed by the engine plan to "slice 21"
(`Decision.text`, `TextAnswer`). D&D needs it in D26 (creation) and can ship D26 with suggested names only if it
has not landed; say which when D26 starts. Built: `engine-slices.md` section 54, and "S8 in D&D" after D26b below.

**S9. Run setup.** `RunSetup(party: List<Actor.Id>, dice)` is too narrow: D&D needs each member's name and role
(player or companion; a companion is built with a random class not yet taken) and the chosen settings (difficulty,
variant rules). Add `PartyMember(id, name, role)` and `settings` with `SystemSetting` (both already owed by E10).
`SystemSetting.Option.undo` (Story difficulty lets the player take back a choice) is read by the session layer,
not by D&D: the session track adds it.

**S10. Between-scene hooks.** Three optional members (engine plan E-old-18): `rests(state): List<RestOption<Effect>>`,
`sceneActions(state, here: SceneHere<AnyCheck>): List<SceneAction<Effect>>`, `sceneEntered(state): List<OwnEvent>`.
Typed where TS had names: a rest or scene action carries the `Effect` value itself, not an effect name plus args.
`SceneHere(checks: List<AnyCheck>, fights: Boolean)`. `SceneAction.hidden` is dropped (saves compat). Needed by
D23 (rests), D22 (gear from the sheet), D-late (camp casting, swaps).

**S11. Asking in the middle of a step (`context.ask`).** Ten call sites, all "may the player use a reaction/pick a
square/pick an option" deep inside a save or damage computation (`playerTakes` in reactions, guards, roll
reactions, Spell Turning, Feather Fall; `successTeleport`; leaf `choose`). TS throws `Asked`, the engine sets the
step aside and re-runs it with the same dice and the answers so far. Without `ask` (tests, bots) the reaction is
simply taken or the first option used. Recommendation: **do not build it until the reactions slices (D-late)**;
every slice up to milestone B behaves as TS does with no `ask`, which is exactly what the TS bot plays. When it is
built, keep the replay design (E-old-17) but typed and without exceptions as API: `runFrame(frame, state, dice,
asker: Asker)` where `Asker.ask(question): Option.Id` is supplied by the engine. The alternative (rewriting ten
deep computations as continuation frames) changes dice order and is a far larger port risk. Owner decision Q2.

**S12. Precedence hook.** The registry (E9) needs D&D's ranking of plugins when entries of one name collide
(`phb`, `monster-manual`, `dmg`, others, then `srd52`). A member on `SystemDefinition`:
`precedence: (PluginId) -> Int` (lower first). The 2014 rank and `edition` hook are not ported.

**Too wide today, harmless, leave:** `SystemDefinition.kinds` (names for saves) — D&D passes none until the save
adapter (E15) reads them; listing ~200 kinds before that would break rule 5. `contentKinds: Map<String, ContentKind>`
— D&D lists a kind in the slice that first models it.

**Tightening already in the kernel that D&D must meet:** option ids unique within a decision. TS D&D can repeat
one (two identical items to pick up use an index, so probably none do); typed choices make ids generated, so
uniqueness is by construction.

---

## 3. Slices

Module `kotlin/reroll-plugins/dnd` (target layout), package root `com.yonatankarp.reroll.dnd`, sub-packages by concept
(`ability`, `dice`, `damage`, `grid`, `content`, `character`, `creature`, `state`, `combat`, `system`). One concept
per file. No dependency but `kernel`.

Rules that hold for every slice (not repeated below):
- **Per-slice loop** as the engine track: oracle script first (`scratchpad/oracle-dnd-<n>.ts`, run with Node 26
  against the worktree's TS source, output kept as `oracle-dnd-<n>.out`), then types and tests, `./gradlew
  :reroll-plugins:dnd:check`, mutation pass, validator.
- **Content in tests** is hand-built Kotlin fixtures in `commonTest` (`Srd.kt`: the goblin warrior, the four
  pregens' class levels, a longsword…), numbers transcribed from shipped `plugins/rules/srd52` YAML (CC-BY, shipped).
  The oracle loads the same entries through TS `loadAdventure("goblin-ambush")`. No YAML is read by D&D tests.
- **Driving frames in tests** without the engine: a hand-written `settle(system, state, frames, dice, answers)` in
  `commonTest` that runs frames, folds events and answers decisions, exactly as TS `tests/feat-fixtures.ts`
  `settle` does. So no D slice before D30 waits for the engine's turn loop.
- **Dice order is behaviour.** Kotlin dice are bit-identical to TS for a seed, so tests compare whole outcomes for
  a seed AND for scripted dice (`ScriptedDice(rolls)`, a hand-written fake like TS `scripted`). A handler that
  draws in a different order than TS fails its seeded test.
- **Variants arrive with their reader.** The three unions (96/262/103) are never ported as a block. A slice adds
  the sealed variants its own code interprets, and a burn-down list (section 5.3) tracks the rest.
- **Value objects**: `parse` → null, `of` = `requireNotNull(parse)`; ids nested (`Monster.Id`).
- **Deliberate differences that apply everywhere** (recorded once): typed frames/events/choices instead of kinds,
  payloads and id codecs; no older-save or 2014 branch; no module caches; money in copper as an `Int`.

### Phase 1: pure rules, kernel as it is today (start now)

**D1. Abilities, skills, proficiency, levels.** Size S.
Scope: the six abilities, the eighteen skills and the ability each uses, ability scores and their modifier,
proficiency bonus by level, character level and the XP table.
TS: `schemas/basics.ts` (abilities, skills, `SKILL_ABILITIES`), `stats/abilities.ts` (`abilityModifier`,
`proficiencyBonus`, `bestMentalAbility`), `character.ts` (`XP_FOR_LEVEL`, `levelForXp`).
Types: `enum Ability`; `enum Skill(val ability: Ability)`; `value class AbilityScore` (1..30; `modifier`);
`class AbilityScores` (one score per ability, cannot miss one; `best(of: Set<Ability>)`); `value class Level`
(1..20; `proficiencyBonus`); `value class Xp` (>= 0; `level`).
Depends: kernel only (uses nothing of it yet).
Oracle: the three functions over every valid input; `SKILL_ABILITIES` printed.
Edge cases: modifier of odd scores below 10 rounds down (9 → -1, 1 → -5); 30 → +10; proficiency steps at 5, 9,
13, 17; XP exactly on a threshold, one below, above the level-20 threshold; `bestMentalAbility` tie order.

Deviations (D1 as built, branch `claude/kotlin-dnd`; oracle `oracle-dnd-d1.ts`/`.out`, mutants `mutate-dnd-d1.py`):
- Packages by part of the rules (owner's rule 11): `ability` (`Ability`, `Ability.Score`, `AbilityScores`, `Skill`) and
  `progression` (`Level`, `Xp`). Neither reads the other.
- `Ability.Score` is nested (the owner's nesting example), not a top-level `AbilityScore`. Its `modifier` is an `Int`:
  no `Ability.Modifier` type, since nothing would read one.
- `AbilityScores.bestMental()` instead of `best(of: Set<Ability>)`: TS has only `bestMentalAbility`, so a set would
  have no oracle and no reader. D5's `bestAbilityMod` can widen it.
- Deliberate differences from TS: a score outside 1..30, a level outside 1..20 and negative XP cannot be built; TS's
  functions take any number (`proficiencyBonus(21)` is 7, `levelForXp(-1)` is 0). A monster's proficiency bonus (by
  CR, up to +9) therefore cannot come from `Level`: D8 holds it as the stat block's own number.
- Abilities and skills are named by their enum names; TS ids (`str`, `animalHandling`) are the YAML adapter's.

Owed by later slices (from the D1 to D3 review):
- Content with an ability score of 0 or above 30 must go through `Ability.Score.parse` in the adapter and be
  reported, never through `of`.
- The slice that consumes `DamageTaken.Healed` (D17) must emit nothing for `Healed(0)`: TS yields no events for `-0`.
- The slice that ports `worth.ts`/`fog.ts` needs a per-fight share type that rounds as JavaScript does (a half goes
  up): `Difficulty.partyShare`'s `(a + 1) / 3` and `(3a + 1) / 2` hold only for a third and for half again.
- `Die` holds the seven sizes the shipped rules data uses. The private books could not be checked for other sizes
  (d2 and d3 exist in some D&D material): the slice that loads book content finds out, through the adapter's finding
  for a die `parse` refuses.

**D2. Dice expressions and the d20 test.** Size S.
Scope: `NdM` notation, rolling it (with the critical-hit multiplier on the dice count), and the d20 with
Advantage/Disadvantage, reroll-ones and the third die.
TS: `schemas/dice.ts` (`DiceSchema`), `stats/dice.ts` (`diceCount`, `rollDiceNotation`, `rerollingOnes`),
`rules.ts` (`rollD20`).
Types: `data class DiceExpression(count, sides)` with `parse`/`of` (both >= 1, no leading zero); `enum Edge
{ None, Advantage, Disadvantage }` with `Edge.of(advantage: Boolean, disadvantage: Boolean)` (both cancel);
`data class D20Roll(natural, rolls)`; `fun Dice.d20(edge, rerollOnes, thirdDie): D20Roll`;
`fun DiceExpression.roll(dice, times): Int`.
Depends: kernel `Dice`.
Oracle: `rollD20` and `rollDiceNotation` under `createDice(rngFromSeed(seed))` for 20 seeds per option set.
Edge cases: both edges cancel and draw ONE die; Advantage with third die draws three; reroll-ones rerolls each die
once and keeps a second 1; `0d6`, `1d0`, `d6`, `01d6`, `1d6+1` refused; multiplier 2 doubles dice, not the total.

Deviations (D2 as built; oracle `oracle-dnd-d2.ts`/`.out`, mutants `mutate-dnd-d2.py`): package `dice`, reads the kernel's `Dice` only.
- `D20Roll` is a plain class with an internal constructor, not a data class: only `Dice.d20` builds one, so it cannot
  hold a `natural` that is not among its `rolls`.
- `d20(edge, rerollOnes, thirdDie)` and `roll(dice, times)` have no default arguments: no main code would read one.
- Deliberate differences from TS: `roll` refuses `times` below 1 (TS rolls nothing and gives 0; nothing asks for it);
  `parse` refuses a count or sides beyond an `Int` (TS has no largest number). Both pinned by tests.
- Not ported here: `rerollingOnes` (its only reader is `rollAmount`, D5) and `diceCount` (it is
  `DiceExpression.count`).
- One mutant survives and is equivalent on the JVM, the only target: `\d` for `[0-9]` (both ASCII-only there).

After review: `roll` refuses more dice than an `Int` holds (`count * times`, checked as a `Long`) instead of
overflowing to no dice at all; TS would roll every one. A deliberate difference, on the smaller surface (`parse`
still reads `2147483647d1`). The mutant `<` for `<=` on that bound survives: killing it means rolling 2,147,483,647
dice. The dice are summed with `sumOf` over `1..n`, which draws in the same order as the loop did.

Closed die sizes (owner's decision; oracle `oracle-dnd-d2-die.ts`/`.out`, mutants `mutate-dnd-d2-die.py`):
- `enum class Die(val sides: Int) { D4, D6, D8, D10, D12, D20, D100 }`, top-level in `dice`, and
  `DiceExpression(count, die: Die)`. `Dice.d20` rolls `Die.D20`. Draw order and every oracle row for the seven sizes
  are unchanged.
- Deliberate difference from TS, whose `DiceSchema` takes any positive size: a die of another size (a d7, a d377)
  cannot be built. The seven are exactly the sizes the shipped rules data names (counted over
  `plugins/**/*.yaml|yml|json`: d4, d6, d8, d10, d12, d20, d100 and no other). `parse` gives null for any other size
  (`1d1`, `1d2`, `1d3`, `1d7`, `1d377`) as it does for text it cannot read, and `of` throws.
- For later slices: content naming another die size must reach the domain through `parse` and become a typed
  finding in the YAML adapter (the `NotPlayedYet` route), never an exception. Adding a size is one enum entry plus
  its oracle rows.
- Test rows replaced, since their size is no longer a die: parse rows `1d1`, `9d9`, `2147483647d1` (now `3d8`,
  `12d12`, `2147483647d4`, plus one row for each of the seven) and `1d2147483647` (now in the refused table); the
  seeded `1d1` rows, times 1 to 3 (now `1d8` and `2d12`, times 1 to 3). "A die with no sides cannot be built" is
  gone with the `Int` it guarded.
- Not every size TS rolls is an `NdM` die, and `Die` is only for those that are. What later slices must do:
  - `core/combat/effects/rolled-actions.ts:30,82` rolls `of.length` (one more with `twiceOnTop`) and writes it to
    the `dieRolled` event's `die`. The schema allows a list of 2 or more, so a d2, d3, d5 or d7 is legal there
    (shipped data reaches 8). That is picking one of N options, not a die from the set: its slice rolls through the
    kernel's `Dice.roll(Int)` and must not use `Die`.
  - `core/stats/dice.ts:57-63` (`scaledDice`) takes the larger of two scaling values (`dieSize`, `dieAtLeast`);
    shipped values are 6, 8, 10 and 12. It needs a `Die` looked up from an `Int`: a `Die.parse(sides)`-style factory
    giving null, added by the slice that first reads it (there is none today, since nothing would read it).
  - Sizes read as plain numbers (`scaling[...] ?? 6`, `superiorityDie`, the ward's `die`, `table.die`,
    `passive.die`, `everyDie`, `hurtDie`) and `hitDie: d8` (no count, so `DiceExpression.parse` refuses it) need the
    same lookup.
  - Pick-rolls such as `roll(species.length)` stay on `Dice.roll(Int)`.
- `DieTest` pins the set itself (4, 6, 8, 10, 12, 20, 100 in order): before it, an added `D30(30)` or `D16(16)`
  survived every test.
- Mutation: 31 mutants, 30 killed. The survivor is equivalent: `findLast` for `find` over the entries (no two dice
  share a size).

**D3. Damage and what a creature does with it.** Size S.
Scope: damage types, Resistance/Vulnerability/Immunity/absorption/flat adjustments in SRD order, halving,
the Concentration DC, the death-save outcome, the difficulty's share of damage to the party, wound words.
TS: `schemas/basics.ts` (damage types), `rules.ts` (`finalDamage`, `halved`, `concentrationDc`), `state.ts`
(`deathSaveOutcome`, `DIFFICULTIES`), `combat/effects/damage.ts` (`DAMAGE_TO_PARTY`, the `max(1, round(x*mult))`
rule), `wounds.ts` (`wounds`).
Types: `enum DamageType` (13); `class DamageResponse(adjustments, resistances, vulnerabilities, immunities,
absorbs)` with `fun taken(amount, type): DamageTaken` (`sealed`: `Hurt(amount)`, `Healed(amount)` — TS returns a
negative number for absorption); `enum Difficulty { Story, Normal, Hard }` with `partyShare(amount)`;
`sealed interface DeathSave { Revived; Success; Failures(count) }` from `DeathSave.of(natural, total)`;
`enum Wounds`.
Depends: nothing.
Oracle: each function over a table (confirmed by the probe: 7 fire with Resistance and Vulnerability → 6;
adjustment -10 → 0; absorbed → heals 7; Concentration DC 10, 10, 11, 30, 30 for damage 1, 19, 22, 61, 100).
Edge cases: adjustment below zero floors at 0 before Resistance; Resistance then Vulnerability, not the reverse
(7 → 6, not 7); immunity beats everything but absorption; Story share of 1 damage stays 1; death save natural 20,
natural 1 (two failures), total exactly 10 and 9.

Deviations (D3 as built; oracle `oracle-dnd-d3.ts`/`.out`, mutants `mutate-dnd-d3.py`, generator `gen-dnd-d3.py`):
- Packages: `damage` (`DamageType`, `DamageResponse`, `DamageTaken`, `halved`, `concentrationDc`), `difficulty`
  (`Difficulty`), `health` (`DeathSave`, `Wounds`). None reads another.
- `halved` and `concentrationDc` are top-level functions giving an `Int`; `Dc` arrives with D13.
- Absorbing no damage, or less than none, is `Healed(0)`. TS returns `-0`, which its caller does not count as
  negative, so it goes down the damage path and comes to nothing there. Either way nothing happens.
- `DamageResponse`'s five parts are all required (the test fixture has the defaults).
- `Difficulty.partyShare` works in whole numbers (`(a + 1) / 3`, `(3a + 1) / 2`) instead of TS's
  `round(a * share)`: Kotlin's `round` sends a half to the even number and JavaScript's sends it up. Equal on every
  oracle row (1..40, 99..101, 1000, 1001). It is not told the target's side (D17 asks only for the party) and knows
  nothing of a fight's lowered share (`combat.damageToParty`, `worth.ts`/`fog.ts`): the slice that ports that needs a
  share that is not the enum's.
- `scaledForParty` is not exported, so the oracle repeats its one line over the exported `damageToParty`.
- `DeathSave.Failures(count)` takes only 1 or 2. `natural` and `total` stay plain `Int`s, as in TS.
- `Wounds` are enum names, not strings; `healthNote` (UI text over `deriveStats`) is not ported.
- One mutant survives and is equivalent: `hp > maxHp / 2` for `hp * 2 > maxHp` (the same for whole numbers).

**D4a. The grid: squares, distance, placement, reachable squares.** Size M.
Scope: a square, feet between squares, the default two-sided layout, placing on a map with start squares, the
nearest open square, and which squares a mover can reach for a number of feet (difficult terrain, walls, corner
cutting, occupied squares, squeezing).
TS: `grid.ts` (`distanceFeet`, `rangeFeet`, `squareKey`/`parseSquare`, `placeSides`, `placeOnMap`, `nearestOpen`,
`wallSet`, `cutsCorner`, `openedCorners`, `reachableSquares` without the jump option).
Types: `data class Square(x, y)` (`parse("x,y")`; `feetTo`); `value class Feet` (multiple of 5? TS allows any
int — keep `Int >= 0`); `class GridSize(width, height)` (>= 1); `class Walls` (set of squares + opened corners);
`data class Reach(square, feet, path)`; `class Terrain(difficult: Set<Square>)` (grows in D4b/D28);
`fun reachable(start, feet, grid, walls, blocked, occupied, terrain): List<Reach>`; `Placement.sides(…)`,
`Placement.onMap(…)`.
Depends: nothing.
Oracle: each function on the goblin-ambush road map's wall codes (shipped) and on small hand grids.
Edge cases: diagonal = 5 ft (Chebyshev); diagonal between two walls is cut unless the corner is opened; difficult
costs double and an odd remainder strands the mover; an occupied square can be passed (ally) but not stopped on —
confirm which in the oracle; result order (TS order is the Dijkstra visit order; the Kotlin list must match because
policy picks "first"); 7 party members wrap to a second row; more creatures than start squares fall back to
`nearestOpen`.
Deliberate difference: a creature always has a square (the null-square branches are saves compat).

Deviations (D4a as built; oracle `oracle-dnd-d4a.ts`/`.out`, generator `gen-dnd-d4a.py`, mutants `mutate-dnd-d4a.py`):
package `grid`, reads the kernel's `ActorId` and no other package.
- `Square(x, y)` cannot be left of or above the grid (TS: any numbers; its neighbours are bounds-checked after they
  are built). It has no `parse` and no text key: in TS the key is what a set holds, here the `Square` is. Reading
  "x,y" text is the adapter's.
- No `Feet` type: feet are an `Int`, as TS, and a negative allowance reaches nothing. "Any distance" (TS `Infinity`,
  used only by the corner opening) is `Int.MAX_VALUE` inside `Walls.opening`.
- No `Terrain` class yet: `reachable` takes `difficult: Set<Square>`. `Terrain` arrives with its second field (D4b).
- `Walls(squares, openCorners)` with nested `Walls.Corner` (the point where four squares meet, x and y at least 1),
  not a set of text keys with `open:` entries. `Walls.cutsCorner(from, to)` takes the neighbour stepped to, not
  `dx, dy`. `Walls.opening(squares, grid, party, foes)` is `openedCorners` and gives the `Walls`; its corners are a
  set, so the order TS lists them in is not kept (nothing reads it).
- As in TS, walls do not block by themselves: `reachable` is told `blocked` apart (pinned by the `W` rows).
- `reachable` has `squeeze` but not `jump` (plan) nor `cost` (Plant Growth's, with its zone slice). Without `cost` a
  square is never reached more cheaply after it was queued, so TS's "reached more cheaply since" skip and its skip
  of the step that stays put are dead here and not written; the slice that adds `cost` must bring the first back.
- `placeOnMap` is `GridSize.place(ids, starts, taken)`: it gives the positions and changes nothing, so the caller
  adds them to `taken` before placing the other side (TS adds to the caller's set). As TS, a creature with no room
  gets no square; D14 decides what a fight does with that (the plan's "a creature always has a square").
- `Placement` is only what `Placement.sides` gives (grid and positions), built by nothing else.
- `rangeFeet` ("touch" 5, "self" 0) is not here: it arrives with D8's targeting, where a range is first held.
- Deliberate difference: a grid is at least 1 by 1.
- Mutation: 148 mutants, then the 15 survivors again after 11 new oracle rows (`mutate-dnd-d4a-b.py`). Nine stayed
  alive; eight are equivalent and one was not (corrected below): `nearestOpen` not marking its start as seen (it is looked at twice, still taken); a
  creature past the listed starts wrapping round to an earlier one (always taken by then); a pinch found with one of its two walls only (with one
  wall the diagonal is walkable, so both squares are in the region or neither); `cutsCorner` with its squares
  swapped (symmetric); "already costed" for "not cheaper" and keeping the first way in (a square is never reached
  more cheaply later, see above); and `(width - 2n) / 2` for `(width - (2n - 1)) / 2` (the width is always even).
  Mutants that never end (a corner opened for ever, a search that revisits) were stopped after a minute and counted
  as killed.
- Corrected after review: "stopping at the first creature with no room" is NOT equivalent. With starts
  `9,9 0,0 9,9` on a 3 by 3 grid and `9,9` taken, the first creature has no room and the second still takes `0,0`.
  Pinned, with a start off the grid taken as listed, a displaced creature taking the last listed start, a corner cut
  into a difficult square, and a start that is blocked or outside the grid (`mutate-dnd-d4a-c.py`: 11 of 12 killed;
  the survivor is `out.isEmpty()` for the no-progress guard, which is what the guard equals while the code is right).
- Kept as TS: `nearestOpen` gives its start back when that is open even off the grid, and `place` takes a listed
  start off the grid, so both can give squares outside the grid. `reachable` walks out of a blocked start and in
  from a start just outside.
- `Reach` is built only by `reachable` (internal constructor). `Walls.cutsCorner` is internal and refuses a step
  that is not to a neighbouring square. `Walls.opening` returns when a round opens nothing new, so a mistake there
  ends instead of hanging.
- Accepted limits: `Square.feetTo` wraps past 429 million squares apart, and a roll's total past an `Int` (some
  billion faces); neither is reachable from a map or a stat block.
- For D14: TS writes `openCorners` into the fight-started payload as an ordered array (`combat/start.ts`); here they
  are a set, so D14 either pins an order or records that the payload's order may differ. `Walls` gets `equals`, with
  a test, in the slice that first puts walls in state.

**D4b. The grid: cover and areas.** Size M.
Scope: cover between two squares by the corner-to-corner method, lines, and whether a point is in an area
(sphere, cube, emanation, ring, wall, cone, line).
TS: `grid.ts` (`coverBetween`, `alongLine`, `lineFrom`, `inArea`, map codes `# ~ h t d x` via `codeKeys`),
`targeting.ts` (`aimSquares`, `covers`, `caughtBy`, `directionName`; NOT `aimScore`/`nextPick`, which are policy, D20).
Types: `sealed interface Cover { None; Half; ThreeQuarters; Total }` with `acBonus`; `sealed interface Area.Shape`
(seven, each with its size invariant); `class Area(shape, origin, aim)` with `contains(square)`; `class
Battlemap(grid, walls, half, threeQuarters, difficult, dim, dark, partyStarts, monsterStarts)` built by
`Battlemap.of(rows: List<String>)` → sealed result with typed findings (ragged rows, unknown code, too few starts).
Depends: D4a.
Oracle: `coverBetween` and `inArea` over grids of points printed as ASCII maps; `BattlemapSchema` on malformed rows.
Edge cases: creatures give half cover only; total cover when no corner sees any corner; a cone's width at its far
end; a self-range cube pushed out along the aim; a line of width 5 vs 10; a ring excludes its centre.

Deviations (D4b as built; oracle `oracle-dnd-d4b.ts`/`.out`, generator `gen-dnd-d4b.py`, mutants
`mutate-dnd-d4b.py`): still package `grid`, which reads the kernel's `ActorId` and no other package.
- `Cover` is an enum (`None`, `Half`, `ThreeQuarters`, `Total`, in that order, so the greater cover is the greater
  value) with `acBonus`, not a sealed interface: it is a closed set with no data. `Total` adds 0, as TS `coverBonus`.
- New `Terrain(grid, walls, difficult, half, threeQuarters)`: the ground a fight is on. `reachable` moved onto it
  (D4a's top-level function is gone) and `cover(from, to, creatures)` is `coverBetween`. A mover's `blocked` and
  `occupied` squares stay parameters, since they differ for each mover; the difficult and cover squares can no
  longer be passed in the wrong place. Zones that add walls, cover or difficult ground (later slices) build a
  `Terrain` with them added.
- `Area` is built by `Area.aimedAt(shape, origin, aim)` or `Area.fromSelf(shape, origin, toward)` (TS `covers` with
  range "self": a cube's middle is pushed out one square for each 10 feet of its side) and answers `square in area`
  (TS `inArea`). Its middle is kept as two `Int`s, not a `Square`, because a pushed-out cube by the map's edge is
  centred off the grid. `Area.Shape` is sealed, seven shapes, each size at least 5 feet (TS: any number; every
  shipped size is a multiple of 5 from 5 up). A wall's and a line's `width` is always given, 5 for the plain one (TS:
  optional, 10 or more when written).
- Only the "across" half of `lineFrom` is here (a wall's ends), inside `Area`; the blast from the caster (Gust of
  Wind's zone) comes with its zone slice. `alongLine` is likewise private to the wall.
- Rounding in the wall's ends is JavaScript's (a half goes up): `floor(x + 0.5)`, not Kotlin's `round`.
- `aimSquares` is `GridSize.aimsAround(origin)` (range self: the neighbours, clockwise from north) and
  `GridSize.aimsWithin(origin, feet)`; which one applies is the targeting's range, D8/D21. `directionName` is
  `Direction.between(origin, aim)`: an enum of eight, null for a square that is no neighbour (TS: ""). Its English
  names ("North-east") are the UI's.
- `caughtBy` is not here: it needs actors and a targeting's side (D21). `rangeFeet` still waits for D8.
- `placeOnMap` is now `Placement.onMap(grid, ids, starts, taken)` (it was `GridSize.place` in D4a), and
  `Battlemap.place(party, monsters)` does what `combat/start.ts` does with it: the party first, then the monsters, on
  what the walls and the party leave. `GridSize` keeps the grid's own questions (`contains`, `nearestOpen`, aims).
- `Battlemap.of(columns, rows, codes, party, monsters)` gives `Result.Built` or `Result.Refused(findings)`, the
  findings typed and in the order `BattlemapSchema` reports its issues: columns, rows, each row's unknown code, a
  side with no start, the row count, each row's length, each start off the map or in a wall, the monsters out of the
  party's reach. Not carried over: the image, its size and crop (the picture is the UI's and the adapter's), and
  `light`. The codes `d`, `x` and `w` are read as open ground and not kept: dim light, darkness and water arrive
  with the slices that read them (sight, water). "Fewer monster starts than monsters" is the encounter's check (D14).
- A `Battlemap` holds its `Terrain` and the two sides' starts, and is built only by `of`. The walls' corners are
  opened when a fight starts (`Walls.opening`, D14 composes it with the positions `place` gives).
- Kept as TS: cover is counted with no walls "near" as no wall cover at all, even from or into a wall square; a
  creature or cover square on either end gives nothing.
- Mutation: 178 mutants (`mutate-dnd-d4b.py`), then the survivors and five that had not compiled again after new
  oracle rows (`mutate-dnd-d4b-b.py`). Six stay alive and are equivalent. In the segment test: leaving out the
  early "parallel to this edge and outside it" return, or taking "on the edge" as outside too, and leaving out the
  "clipped to nothing" return, since in each case the clipped middle is then not strictly inside the square. In a
  cone or line: either half of "aimed at the caster's own square, or the caster's own square is asked about" alone
  (the other half, or the not-a-number that dividing by a zero length gives, already answers no), and `>=` for `>`
  at the far end (a point is never exactly half a square past the length: that needs a whole number to equal a
  half). The pinch test's `gcd` is pinned by a map found by search (`search-gcd.ts`).

After review (D4b):
- Deliberate difference: `Battlemap.of` asks whether the party can walk to the monsters only of a map 2 to 60
  squares each way. TS walks a map of the wrong size too (and may add "can't walk" to its issues); here squares past
  the written rows count as open, so a map declared far too big would be walked until memory ran out.
- `Terrain.opening(party, foes)` is `openedCorners` (it was `Walls.opening`): it gives the ground with the corners
  opened, so `Walls` no longer builds a `Terrain`. `Reach` is `Terrain.Reach`. `Placement.onMap` is internal: only
  `Battlemap.place` calls it. `Battlemap.Result.Built` and `Refused` are built only by `of`.
- `Area.fromSelf(shape, origin, toward: Direction)`: an area from its caster is aimed at a neighbour, which is all
  TS `aimSquares` ever offers for range "self", so a far `toward` cannot be written. The oracle's rows that aimed
  such an area at a far square are now rows aimed at range (the same answer for every shape but a cube).
- Kept as TS: a `Terrain` holds whatever squares it is given, on the grid or not; those off it are never asked
  about (pinned in `TerrainTest`).
- Counts, corrected: the tables hold 288 area grids and 52 map verdicts.
- `Terrain.opening` starts from the walls as drawn, whatever corners the ground it is asked of had opened (TS has
  no such input); pinned.
- Mutation on what the fixes touched (`mutate-dnd-d4b-c.py`, then `-d.py`): 29 mutants, 25 killed at first (one of
  them never ended and was stopped), the other four after new tests; none survives. The fake `ScriptedDice` is
  mutated too, since every scripted test trusts it.

Owed by later slices (from the D4b review):
- Zones ship `radius: 0` (five times in `plugins/rules/srd52/spells/core.yaml`) and `inZone` (`zones.ts`) is the
  same sphere and ring geometry. The zone slice cannot reuse `Area.Shape.Sphere`/`Ring` while they refuse a size
  under 5 feet: it either relaxes that to 0 for the shapes a zone uses, with oracle rows at 0, or gives zones their
  own shape. It also needs `alongLine`, now private inside `Area`'s wall, and the "blast" half of `lineFrom`.
- Decided: `Battlemap.of` stays in the domain for now, because it is the map's only constructor and five of its
  eight findings are the domain's rules (the size, a side with no start, a start off the map or in a wall, monsters
  out of reach). ~~Reading the `#.~htdxw` alphabet is adapter-shaped, and its three findings (`UnknownCode`,
  `WrongRowCount`, `WrongRowLength`) are about the written form. When the YAML adapter slice lands, the alphabet and
  those three findings move there, and `Battlemap.of` takes the size and typed sets of squares (walls, difficult,
  half, three-quarters) in place of rows of codes; the five domain findings and their order stay.~~ Settled by T2
  part 4: `MapRows` in `dnd-files`, `Battlemap.Marks` in the rules.
- When sight, fog or zones land, split the package: `grid` (`Square`, `GridSize`, `Direction`), `grid.ground`
  (`Walls`, `Terrain`, `Terrain.Reach`, `Cover`), `grid.area` (`Area`), `grid.battlemap` (`Battlemap`, `Placement`),
  with battlemap reading ground, ground reading grid, and area reading grid, and nothing the other way.
  Done before D29 (the split commit): as the note says, and the types it predates placed by what reads them: `Light`
  and `LongJump` in `grid.ground` (the terrain reads both), `Picture` in `grid.battlemap` (only the map reads it). The
  grid tests moved with their subjects; `MapFixture` and `Move` stay in the test package `grid`, since tests of all
  four read them. Nothing in main code reads `grid.area` yet.

D1 to D4b are built on `claude/kotlin-dnd`. D5 onward is another session's, on a branch cut from it.

Owed (D5 to D8): the survey, oracle, generator and mutant scripts their deviations and tests name (`survey-dnd-d*`,
`oracle-dnd-d*`, `gen-dnd-d6*`, `mutate-dnd-d*`) were run from a scratchpad on the other machine and are not
committed, so the expected values in those tests cannot be regenerated from this repository as it stands.

**D5. Formulas and amounts.** Size M.
Scope: the content's arithmetic: a formula (base + terms, with a minimum) evaluated against a creature's numbers,
and an amount (dice + formula bonus, reroll-ones, half dice, highest) rolled.
TS: `schemas/dice.ts` (`FormulaSchema`, `AmountSchema`), `stats/formulas.ts` (`evaluateFormula`, `atSlotLevel`),
`stats/dice.ts` (`rollAmount`, `scaledDice`).
Types: `sealed interface Formula.Term` — only the kinds a shipped level-1-to-3 SRD pregen feature, SRD weapon or goblin
uses (expected: `AbilityMod`, `Proficiency`, `ClassLevel`, `Level`, `Scaling`, `SpellMod`; confirm by grepping
`srd52` YAML in the oracle step; the rest join the burn-down list); `class Formula(base, terms, min)`;
`interface Numbers` (what a formula may read: ability modifiers, proficiency, level, class levels, scaling values,
spell ability) — implemented by `Stats` in D9; `class Amount(dice, bonus, …)`; `fun Amount.roll(numbers, dice,
times): Int`.
Depends: D1, D2.
Oracle: `evaluateFormula`/`rollAmount` with a hand-built `Stats` literal.
Edge cases: `min` applied after the sum; `classLevel` half rounded down vs `roundUp`; half dice rounds up; a
critical doubles dice but not the bonus; an amount with no dice.

Deviations (D5 as built, branch `claude/kotlin-dnd-rules`; survey `survey-dnd-d5.mjs`/`.out`, oracle
`oracle-dnd-d5.ts`/`.out`, mutants `mutate-dnd-d5.py`/`.out`):
- Package `formula` (`Formula`, `Formula.Term`, `Numbers`, `Amount`, `ScalingKey`). It reads `ability`
  (`AbilityScores` for a modifier) and `dice` (`DiceExpression`), and the kernel's `ContentId` and `Dice`; nothing
  reads it back.
- The term kinds come from the survey, which walks every formula in what the fighter, rogue, cleric and wizard gain at
  levels 1 to 3 (their SRD subclasses' level 3 too), the pregens' feats (Alert, Defense, Savage Attacker), the human
  traits, the SRD weapons (38 entries of type weapon, counted by the survey) and the goblin-ambush monsters. Spells
  are outside this survey: the pregens' spells are D9b's, which owes `spellMod` (Cure Wounds, Healing Word). Five
  kinds are used, and only these are modelled:
  `Scaling` (Second Wind, Action Surge, Channel Divinity uses), `ClassLevel` (Second Wind; Preserve Life five times
  over; Arcane Recovery half rounded up), `AbilityMod` (Divine Order, Divine Spark), `SpellSaveDc` without its own
  ability (Channel Divinity's saves) and `Proficiency` (Alert). Weapons hold plain dice and no formula; the goblins'
  bonuses are a bare base. The plan's `Level` and `SpellMod` have no such use and are not here; `SpellSaveDc` is.
- `ClassLevel(characterClass, portion, times)`: `Portion` is `Whole` or `HalfRoundedUp`, the two that are used. Half
  rounded down (TS `half` without `roundUp`, Rally) has no use, so the plan's edge case "half rounded down" is not
  played. `times` is always given and at least 1 (TS: optional, 2 or more when written).
- The class is the kernel's `ContentId`, since no `CharacterClass.Id` exists yet. D7 may retype it.
- `Numbers` holds only what the five terms and an amount read: `abilities`, `proficiency` (an `Int`, since a
  monster's comes from its stat block), `spellSaveDc` (the number itself: TS `spellSaveDc`, with its item bonus and
  spellcasting ability, is D9b's to port), `classLevel(id)` (0 for none) and `scaling(key)` (null for none). The
  term reads a missing key as 0, while an amount's dice count reads it as the printed count, as TS does: Divine Spark
  with no `divineSpark` rolls 1d8.
- `ScalingKey` is a value class shared by `Term.Scaling` and `Amount.Rolled`, `[a-z][A-Za-z0-9]*`. Every key in a
  class's or subclass's scaling table in srd52 matches it, and so do `spellDc` and `spellLevel`, which companions
  read (`keys-dnd-d5.mjs`/`.out`). One shipped key does not: Sear Undead's `diceCount: mod:wis` (cleric level 5),
  which TS fills from `mod:<ability>` entries it adds for each ability, at least 1 (`stats/character.ts`). It is
  refused for now; the slice that plays Sear Undead owes those keys, either widening `ScalingKey` or giving the dice
  count an ability-modifier form. Deliberate difference: TS takes any text.
- `Amount(rolled, bonus)` with `Amount.Rolled(expression, countFrom)`, so a scaled count cannot exist without dice
  (TS: `diceCount` without `dice` is read and ignored). Only `dice`, `diceCount` and `bonus` are used. Not here and
  on the burn-down: `dieSize`, `dieAtLeast`, `reroll`, `rerollOnes`, `halfDice`, `highest`, `explode` and `times`, with
  `rerollingOnes`, `rollRerolling` and `rollExploding`, and `atSlotLevel`, which only serves the `slotLevel` term. So
  the plan's edge case "half dice rounds up" is not played either. `scaledDice` lives inside `Amount.Rolled`; D24b's
  Sneak Attack (the rogue's class features) is its next reader.
- A scaled count below 1 rolls no dice and the bonus stands alone, as TS (`0d8`); `DiceExpression` cannot hold 0
  dice, so this path draws nothing. Pinned on seeded rows with the count at 0 and -1.
- Deliberate differences from TS: an amount with neither dice nor a bonus cannot be built (TS reads `{}` as 0), and
  `Amount.roll` refuses `times` below 1 even for a bonus alone, as D2's `roll` does.
- `Formula` has no default arguments and keeps its parts private: only `evaluate` reads them. Its terms are stored as
  a copy.
- Mutation: 29 mutants, all killed. None equivalent.
- After review: `times != 0` for `times >= 1` survived in both `ClassLevel` and `Amount.roll`; now pinned with -1 and
  `Int.MIN_VALUE`, and for dice with a bonus at 0 and -1. The proficiency and spell save DC tests now run each term
  with a base and a minimum, so the expected differs from the input. The round's mutation (`mutate-dnd-d5.py`, output
  `mutate-dnd-d5-r1.out`) reran all 29 plus these two and `:` let into a key: 32 mutants, all killed.
- Burn-down (formula terms): `level`, `bestAbilityMod` (D1's `bestMental` stays narrow until it has a reader),
  `spellMod` (Cure Wounds and Healing Word, D9b), `spellSaveDc` with an ability (a feat's spells), `abilityScore`,
  `maxHp`, `dealt`, `slotLevel`, and `classLevel` halved and rounded down. Sacred Flame and Sleep use `spellSaveDc` and
  Mage Armor `abilityMod`, both already here.

**D6. Equipment: weapons, armour, shields, and Armor Class.** Size M.
Scope: the three item types a level-1 character wears or wields, weapon proficiency, the attack a weapon gives,
and AC from armour, shield and Dexterity.
TS: `schemas/items.ts` (weapon, armor, shield parts only), `stats/weapons.ts` (`weaponProficient`,
`weaponActivation`, `unarmedStrike`, `plainWeapon`), `stats/armor-class.ts` (`ownAc`, `bestAc` for plain armour),
`shop.ts` cost unit.
Types: `sealed interface Item { val id: Item.Id; val name; val cost: Coins?; val weight }` with `Weapon`
(category, damage `Damage`, properties `Set<Weapon.Property>`, mastery, range), `Armor` (type, base, dex cap,
strength, stealth disadvantage), `Shield(bonus)`; `enum Weapon.Property` (10); `enum Weapon.Mastery` (8);
`value class Coins` (copper, >= 0; `parse` of the YAML gp number is the adapter's); `class Damage(amount, type)`;
`value class ArmorClass`.
Depends: D1, D2, D3, D5.
Oracle: `weaponActivation` and `bestAc` for each SRD weapon/armour the four pregens carry.
Edge cases: finesse takes the better of STR/DEX; versatile; thrown range; heavy armour ignores DEX; medium caps
at +2; a shield without armour; unarmed strike = 1 + STR mod (confirm); not proficient → no proficiency bonus.

Deviations (D6 as built, branch `claude/kotlin-dnd-rules`; survey `survey-dnd-d6.mjs`/`.out`, oracle
`oracle-dnd-d6.ts`/`.out`, fixture generator `gen-dnd-d6.mjs`, table generator `gen-dnd-d6-tables.py`, mutants
`mutate-dnd-d6.py`/`.out`):
- Package `equipment` (`Weapon`, `Armor`, `Shield`, `WeaponTraining`, `ArmorTraining`, `armorClass`). It reads
  `ability`, `dice`, `damage` and `formula`; nothing reads it. `Damage(amount, type)` is in `damage`, which now reads
  `formula`. TS `largerDie` is a private function beside the weapon, its only reader.
- No `Item`, `Item.Id`, name, `Coins` cost, weight or `Weapon.Mastery` yet: nothing in D6 reads them. The Rulebook's
  lookups (D9a) bring the item and its id, the shop slice the cost, the carrying slice the weight, the mastery slice
  `Mastery`. Armour's `strength` (speed, D9a) and `stealthDisadvantage` (checks) wait for their readers likewise.
  No `ArmorClass` value class: the Armor Class is an `Int`, as TS. Nothing in D6 reads one back, and it has no
  floor to guard (made-up armour of base 1 at Dexterity 8 gives 0 in TS too); D8, where a monster's printed AC and an
  attack roll meet it, decides whether a type earns its place.
- `Weapon.Property` holds the six D6 reads: Ammunition, Finesse, Reach, Thrown and Versatile in the attack, Light in
  the Rogue's training. Heavy, Loading and Two-Handed are on the burn-down; the fixture leaves them out.
- `Weapon.attack(abilities, proficient, twoHanded)` is TS `weaponActivation` with no magic: no `damageBonus`,
  `itemBonus`, `classIds`/`classAbility`, riders or extra damage. It gives a `Weapon.Attack` (ability, proficient,
  range, normal range, `Damage`) rather than an `Activation`, which D8 builds; TS's `reach: true` targeting flag is
  not kept (the range is 10 then) until a reader needs it. `Weapon.thrown` is `thrownActivation` with no passives (no
  phb:feat/sharpshooter, no phb:feat/thrown-weapon-fighting) and no magic throw. `Weapon.unarmedStrike` drops TS's `unarmed: true` flag
  (its readers are Martial Arts and dmg:item/wraps-of-unarmed-power).
- Deliberate differences: a weapon has a range exactly when it has Ammunition or Thrown (TS: optional, and an
  Ammunition weapon without one reaches 80 feet), and a range is at least 5 feet with the long range at least the
  normal one (TS: each at least 5). No shipped weapon breaks either rule (`survey-dnd-d6.out`). Armour's base and a
  shield's bonus are at least 1 and a Dexterity cap at least 0 (TS: any whole number); every shipped entry meets them
  (same survey).
- `Armor.Dexterity` is `Ignored`, `Added` or `AddedUpTo(max)` (TS `addDex` and `maxDex`). The Armor Class takes one
  armour or none (TS takes the bases of all worn armour); `armorDexMax` passives, `acFormula`s and flat bonuses wait
  for D9a. A shield adds its bonus only with training in shields, as TS.
- Training is plain input, as agreed with D7: `WeaponTraining(categories, martialOnlyWith)` is one class's
  `weapons` and `martialWeaponProperties` (TS `weaponProficient`; an empty limit is refused, as the schema's
  `min(1)`; a limit without the martial category is kept and ignored, as TS). `ArmorTraining(types, shields)` is a
  class's `armor` list, and `covers(armor)` is the per-armour half of TS `untrainedArmor` (without `anyTraining`, a
  magic armour's). D9a unions them over classes and feats.
- Oracle: Armor Class and untrained armour come from `deriveStats` on pregen actors (rogue, cleric, wizard, and the
  fighter with Archery in place of Defense, whose +1 is a passive) at six Dexterity scores in twenty pairings of
  pregen and dress: 120 rows. Attacks come from `weaponActivation` for all 38 SRD weapons at four sets of scores, each one-handed,
  two-handed and not proficient, compared by rolling their damage on seeds; and from `deriveStats` for the pregens'
  own weapon actions, which the tests rebuild from `WeaponTraining.covers` and "two hands unless a shield is held".
- The merge of `claude/kotlin-dnd` gave `DiceExpression` a `Die` in place of its sides; `Amount.Rolled` is fixed here.
- Mutation: 50 mutants. One survived (armour giving less than 10 plus Dexterity raised to it) and was killed by new
  oracle rows: ring mail and hide armour at Dexterity 18 and 20. None equivalent.
- After review: the smallest values that build are tested in use (armour of base 1, a Dexterity cap of 0, a +1
  shield, ranges of 5/5 and 5/20, all made up and run through TS `deriveStats` or `weaponActivation`), and made-up
  Versatile weapons with every die and with 2d6 and 3d10 show each die grows and the count stays. The weapon's own
  damage is `Weapon.BaseDamage` (it was `Weapon.Damage`, beside `damage.Damage`). The four classes' trainings are one
  fixture, `SrdTraining`. Mutation again (`mutate-dnd-d6-r1.out`): 59 mutants over the changed code and the
  validator's five survivors, all killed.

**D7. Classes, species, backgrounds and a character's build.** Size M.
Scope: the content a build names, the build itself (its base scores, origin and per-level answers), and what
follows from it without any feature: final ability scores, hit points, class levels, saving-throw and skill
proficiencies, spell slots (single class and the multiclass table).
TS: `schemas/classes.ts`, `species.ts`, `backgrounds.ts`, `characters.ts` (`CharacterBuild`, the answer kinds a
pregen uses), `stats/abilities.ts` (`buildAbilities`), `multiclass.ts` (`multiclassSlots`), the maxHp line of
`stats/character.ts`, `character.ts` (`levelEntry` hit-point rule).
Types: `class CharacterClass` (`Id`, hit die, primary abilities, saves, weapon/armour training, spellcasting
ability, levels: grants, choices, slots, scaling); `class Species` (`Id`, size, speed, traits); `class Background`
(`Id`, three abilities, feat, skills); `enum Size`; `class CharacterBuild` built by `CharacterBuild.of(…)` →
sealed result with typed findings (no level, a class with no data for a level, an increase outside the
background's abilities, more than +2 on one score); `sealed interface CharacterBuild.Answer` (only the kinds read here: `Skills`,
`Abilities`, `Subclass`; others with their slice); `class SpellSlots`.
Depends: D1.
Oracle: `buildAbilities`, `multiclassSlots`, and `deriveStats(...).{abilities,maxHp,slots,classLevels,savingThrows,
skills}` for the four pregens at their level and after TS `levelTo` 2 and 3.
Edge cases: an increase capped at 20 (30 with `max: 30`), never lowering; level-1 hit points are the die maximum,
later levels die/2 + 1; CON modifier applies to every level; slots for one caster come from the class, for two or
more from the table (full / half rounded up / third rounded down); fewer than two casters → the class's own.

Deviations (D7 as built, branch `claude/kotlin-dnd-rules-d7`; oracle `oracle-dnd-d7.ts`/`.out`, run with
`RE_ROLL_ROOTS=plugins` from the worktree; mutants `mutate-dnd-d7.py`):
- Packages: `character` (`CharacterClass`, `Background`, `CharacterBuild`) reads `ability`, `dice`, `progression` and
  `spellcasting`; `spellcasting` (`SpellSlots`) reads `progression` only. `CharacterClass.HitDie` is the closed set
  of four (TS `z.enum(["d6","d8","d10","d12"])`), each carrying its `Die` rather than a number of sides (rule 12);
  `dice` reads only the kernel, so there is no cycle.
- Only what a build reads is modelled. `CharacterClass` is `Id` (over the kernel's `ContentId`), `HitDie`, saving
  throws, its `levels` (each level it has data for, with the slots it gives there) and `pactMagic`. Not here: primary abilities (no reader), weapon and
  armour training (owed to D9a, which feeds D6's `WeaponTraining`/`ArmorTraining` from the classes), spellcasting
  ability (D9b), grants and choices (D9a), scaling (D9a, through D5's `Numbers`), swaps, tools, spell list.
  `Background` is its three abilities and up to two skills: no `Id` (nothing looks one up before D9a's `Rulebook`),
  feat (D9a), tool or choices. `Species` and `Size` are not here at all: nothing a build derives reads them (speed
  and traits are D9a's, size D8's), so the build names no species yet.
- Answer kinds: `Skills` and `Abilities` only. `Skills` has no expertise flag (the rogue's expertise answer still
  makes its skills proficient; expertise is D9a's). `Subclass` is left out: no SRD subclass gives slots, so nothing
  here reads it; it arrives with subclass grants (D9a), together with TS `casterLevel`'s "a third, rounded down"
  branch for slots from a subclass (phb:subclass/fighter-eldritch-knight, phb:subclass/rogue-arcane-trickster, which are book content). `Abilities.Cap` is
  `Twenty` or `Thirty` (TS `max: 30` or nothing).
- `CharacterBuild.of(base, background, increase, levels)` takes the content itself, not ids, since there is no
  `Rulebook` until D9a. It gives `Built` or `Refused(findings)`, in this order: `NoLevels`, `TooManyLevels`, each
  background increase out of 1..2 then each outside the background (in ability order), then per level
  `NoLevelData` and that level's answered increases out of 1..2. The build holds what it derives (`abilities`,
  `maxHp`, `classLevels`, `savingThrows`, `skills`, `spellSlots`), worked out once when built.
- Deliberate differences from TS:
  - Hit points come from the rule, not from a stored `hitPointGain`: the die maximum at character level 1, half the
    die plus one after (TS `levelEntry`, its only writer into a build; `placeholderEntry` is never saved). Every
    oracle build holds exactly those numbers.
  - An increase outside the background's abilities is refused. TS's schema takes it (only creation offers the
    background's three).
  - More than 20 levels is refused (`Level` is 1 to 20 since D1). TS throws only when a class has no data for its
    21st level; 11 levels of one class and 10 of another would play there.
  - A level with no class data is a finding, where `deriveStats` throws. Past 20 levels, only the first 20 are asked.
- Kept as TS: hit points have no floor (a wizard 3 with CON 1 has -1); saving throws are the first class's only;
  skills are the background's and every skills answer, as a set (TS's order is not kept: nothing reads it); slots
  are the last level's that gave any, unless two or more casters are on the table; a caster counts its whole level
  when its slots are the table's row at that level, else half rounded up when they are any row of the table (so a
  Paladin 1 counts as full, as TS), else nothing, which leaves the table unused.
- `Level.value` is public now (D1 kept it private): the slot table needs the number.
- `SpellSlots` holds at most nine spell levels (TS: any length; no class has more). `Background` takes exactly three
  abilities (TS: three or six; the six are 2014 backgrounds, which the no-2014 rule leaves out) and zero to two
  skills, as TS.
- D5's `Term.ClassLevel` and `Numbers.classLevel` still take a `ContentId`; retyping them to `CharacterClass.Id`
  would make `formula` read `character` with no reader here, so it is left to D9a, where `Stats` implements
  `Numbers`. (T2 part 5: `Character` implements `Numbers`; the retyping is not done, by the coordinator's call, see T2.)
- Mutation: 41 mutants, all killed, none equivalent.

After review (D7, round 1):
- Pact Magic is a class's `pactMagic` flag. TS decides it from the class's grants (any level granting a feature whose
  id ends in `pact-magic`); grants are D9a's, so the adapter sets the flag until then, and D9a may derive it. Such a
  class is no caster for the multiclass table but its slots still count as the last level's that gave any, as TS:
  cleric 1 and warlock 2 have `[2]`, cleric 1, wizard 1 and warlock 2 have `[3]` (oracle rows).
- `CharacterClass.slots` is now `levels`. Slot tables shared by tests live in the spellcasting test fixtures.
- Mutation on the changes (`mutate-dnd-d7-b.py`): 10 mutants, the validator's two survivors among them; 9 killed at
  first, the tenth (a class without slots counted as a caster) after a new oracle row (cleric 1, fighter 1,
  wizard 1). None survives.

After review (D7, round 2): new oracle rows where the last slots any level gave differ from the last caster's
(cleric 1 and warlock 3 `[0,2]`, paladin 2 and warlock 1 `[1]`, sorcerer 1 and warlock 5 `[0,0,2]`), one answer out
of range on two abilities, and a class with data for levels 1 and 3 only taken twice (TS `levels.find`).
`mutate-dnd-d7-d.py`: the validator's three survivors and two more, all killed.

Owed by later slices (from D7):
- The `Subclass` answer and TS `casterLevel`'s third rounded down for slots from a subclass (phb:subclass/fighter-eldritch-knight,
  phb:subclass/rogue-arcane-trickster): no srd52 subclass has slots, so nothing here reads either. D9a brings the answer with subclass grants,
  and the third with the first subclass that has slots, with oracle rows.
- What features change in these numbers (D9a): `scoreIncrease` passives (scores past 20), `skillProficiency` and
  `allSkills`, `saveProficiency` and feats that add saves (Resilient), and a `tools` answer naming a skill.

**D8. Monsters and what they can do.** Size M.
Scope: a stat block, the model of an activation as far as a plain attack needs it (cost, creature targeting,
attack resolution with damage), and a monster's derived statistics and known actions.
TS: `schemas/monsters.ts`, `schemas/activation.ts` + `schemas/effects.ts` (only `cost` action/bonus/reaction,
`targeting.creatures`, `resolution.attack` with `flatBonus`/weapon/spell types and `damage`), `stats/monsters.ts`
(`monsterStats` for a plain stat block), `stats/model.ts` (`Stats`, `KnownAction` — the fields read so far),
`stats/bonuses.ts` (`attackBonus`), `multiattack-uses.ts`.
Types: `class Monster` (`Id`, AC, hp, speed, size, abilities, proficiency, saves, initiative, creature type,
actions, multiattack); `enum CreatureType` (14); `class Activation(cost, targeting, resolution)`; `sealed
interface Activation.Cost`; `sealed interface Activation.Targeting` (`Creatures(count, range, side)` now); `sealed interface Activation.Resolution`
(`Attack(kind, bonus, damage, onHit)` now; `Save`, `Automatic` in D21); `class KnownAction` (`Id`, name,
activation); `class Stats` (the derived numbers; implements D5 `Numbers`).
Depends: D1 to D6.
Oracle: `deriveStats` of a monster actor for `srd52:monster/goblin-warrior`, `goblin-ambush:monster/chief`,
`commoner`, and two with Multiattack; `attackBonus`.
Edge cases: a flat attack bonus vs a computed one; initiative printed vs DEX; multiattack text with "two X and one
Y"; a monster with no actions.
Note: passives (`packTactics` etc.) are NOT modelled here; each arrives with the slice that reads it.

Deviations (D8 as built, branch `claude/kotlin-dnd-rules`; survey `survey-dnd-d8.mjs`/`.out`, oracle
`oracle-dnd-d8.ts`/`.out`, mutants `mutate-dnd-d8.py`/`.out`):
- Packages: `action` (`Attack`, `KnownAction`), `creature` (`Stats`), `monster` (`Monster`). `action`
  reads `damage`; `creature` reads `ability`, `action` and `formula`; `monster` reads `ability`, `action` and
  `creature`. Nothing reads `monster`.
- What D8 computes, and so models: a stat block's numbers (`Monster.stats()`), the Armor Class as TS `bestAc` gives a
  monster (the better of the printed AC and 10 plus Dexterity, since a monster has no armour types), each printed
  action known by its place (TS `monster:<index>`, here `KnownAction.Id.Printed(index)`), the attack bonus, and the
  damage rolled with the stat block's numbers (`Stats` implements D5's `Numbers`: 8 plus proficiency as the spell
  save DC, since a monster casts with no ability; no class levels; no scaling).
- `Monster(armorClass, hp, abilities, proficiency, multiattack, actions, text)`. Every other stat block field has
  no reader in D8 and is on the burn-down with the slice that reads it: speed and speeds, initiative (D14; 110 of the
  333 shipped stat blocks print an initiative that is not their Dexterity modifier), saves (D13), size, creature
  type, passives and features (their slices), shapes, legendary and lair actions, `perDay`/`recharge`/`rolled`.
  No `id` and no `Monster.Id`: nothing in D8 reads either (rule 5). They arrive with the first reader, D9a's
  `Rulebook.monster(id)` or D10's `Actor.Source.Monster(Monster.Id)`, wrapping the kernel's `ContentId` as D7's
  `CharacterClass.Id` does, without checking its kind (TS doesn't).
- Hit Points are at least 1 (the schema's `min(1)`). The printed AC and the proficiency bonus take any whole number,
  as TS (a printed AC of `Int.MIN_VALUE` gives 10 plus Dexterity, pinned; a proficiency bonus of -1 is kept and gives
  a save DC of 7, pinned). Hit Points are the printed ones whatever the Constitution (1 at Constitution 30, pinned).
- An action is an `Attack(bonus, damage)`: the flat bonus to hit and at least one `Damage`. All 460 shipped monster
  attacks print a `flatBonus` (1 to 30), so TS `attackBonus`'s computed branch (proficiency plus an ability, item
  bonuses, a spell's ability) has no monster user; it arrives with D9a's weapon attacks. Exhaustion and ordeal
  (which `attackBonus` takes off) are an actor's and arrive with the actor slices; `Stats` here comes from the stat
  block alone. Monster damage bonuses are a bare base (no shipped attack adds a term).
- No `Activation` yet: the plan's cost, targeting (count, range, side) and resolution kinds (weapon/spell type,
  `onHit`) have no reader until the attack slice (D13), which brings them; `rangeFeet` waits with targeting. A stat
  block whose actions are not all plain attacks (a save, a reaction, a self-targeted action) cannot be built yet; the
  YAML adapter reports it as not played yet.
- Corrected after review: the first survey took a schema default (`onHit: []`, `onMiss: []`, `bonus.add: []`) for a
  field it could not hold. Read as absent, 124 shipped stat blocks hold only plain attacks (all of them costing an
  action), 28 of them with `multiattack` above 1, and 26 of those print a Multiattack sentence (counts 2 to 5); the
  other two (Apparatus of the Crab, Avatar of Death) print none (`survey-dnd-d8.out`, lines ROUND1).
- So `Monster` holds the Multiattack's count (at least 1, the schema's `min(1)`), each action's name, and the
  printed `text`, and `Stats` carries `multiattack` and `routines`: TS `multiattackRoutines`, ported as the pure
  function it is (`monster/MultiattackRoutines.kt`, the same regular expressions, case rules and fills), giving for
  each chosen attack the attacks it makes, or null without a sentence. Its routines were checked
  against TS `deriveStats` on all 28 and on made-up texts (`oracle-dnd-d8.ts`). Only attacks costing exactly an action join a routine in TS; every shipped plain attack costs an action,
  and `Monster` holds no cost yet, so the check is not written (the cost slice, D13, brings it back). Prose is read in
  the domain for now, as `Battlemap.of`'s map codes are: the YAML adapter slice may move it there and hand `Monster`
  its routines. Whitespace is collapsed with the JVM's ASCII `\s` where JavaScript's also takes Unicode spaces; none
  of the 26 texts holds one (survey). TS `multiattackUses` (the non-attack actions a routine uses) has no user while
  every action is an attack, and waits for the first non-attack action. A hydra's living heads and `passiveAttacks`
  (which can raise the count) are an actor's and a passive's; a fresh hydra's count equals its printed 5, pinned.
- `KnownAction(id, attack)` has no name (nothing reads one; the UI's); the name lives on `Monster.Action`, where the
  Multiattack sentence reads it. `Stats` keeps the lists it is given without copying: its constructor is internal and
  only `Monster.stats()` builds one, from lists it has just made.
- Owed by D9a: `action.Attack` (a stat block's printed bonus and damage) and `equipment.Weapon.Attack` (D6's weapon
  attack: ability, proficiency, range, damage) are two attack models; D9a, which turns a character's weapons into
  known actions, reconciles them.
- The adapter must keep every printed action in order, since the ids are their places.
- `ArmorClass` (deferred from D6): it stays an `Int`. D8 computes one inside `Monster.stats()` and nothing compares it
  with anything; there is no floor to guard (shipped ACs run 5 to 25, a made-up one of `Int.MIN_VALUE` is accepted by
  TS, and D6's made-up armour gave 0). D13, where an attack roll meets it, decides whether a type earns its place.
- Oracle: TS `deriveStats` of monster actors for the goblin warrior, the goblin-ambush chief (the two monsters its
  encounters field), the commoner, Apparatus of the Crab, Avatar of Death and Giant Fly (no actions), and six
  made-up stat blocks fed through TS content (printed AC beaten by Dexterity, a tie, the lowest AC, 1 Hit Point,
  proficiency 0 and 9, the largest Hit Points, flat bonuses 1, 30 and -3, a bonus-only damage, two kinds of damage).
- Mutation: 24 mutants, all killed. None equivalent.
- After review, mutation again (`mutate-dnd-d8.py`, `mutate-dnd-d8-r1.out`, `-r1b.out`): 46 mutants over `Monster`,
  `Stats` and the routines. Seven survived the first run and were killed by new made-up texts (a full stop with no
  space after it, six of an attack, a count in capitals, no room for the others, more named than the count with
  others left, names in another case) and by a list passed straight to `Monster`. One is equivalent: dropping "the
  chosen attack is among the fixed ones" from "fixed ones and nothing left to fill", since a chosen attack in its
  clause and not fixed is among the free ones, which are then not empty.
- Rules update (rule 7, 9 and 12, after the engine track's D5 to D8 review): the merge follows upstream and drops
  `Monster.Id` (no reader). The round-1 tests are rewritten as scenarios named by behaviour, with no reference to
  the TypeScript in any `.kt`. The generated fixture of 28 stat blocks and the generated routine table are gone. The
  routines are pinned by `MultiattackRoutinesTest` (one Bite and three Claws, a ranged copy used in any combination,
  an "or" between counts, more counted than the Multiattack makes with and without another named, no room left, six
  of an attack, counts and names in any case, a name only as a whole word, a name ending in a sign) and
  `MultiattackSentenceTest` (no text, the heading only as written, a full stop with no space after it, a sentence
  over lines and spaces), on the shipped Xorn and Guard Captain (their printed text kept from their actions on) and
  made-up beasts; every expected routine is TS's for the same text (`oracle-dnd-d8.ts`, rows `MULTI`). Each test was
  kept only where it alone kills a planted defect (`mutate-dnd-d8-who.py`, outputs `who-a.out` to `who-c.out`): the
  black bear, the scout, "an attack the sentence does not name is made once", "a sentence naming no attack", "more
  counted than the count are all made", "names in any case" (merged with counts) and "the sentence may end the text"
  killed nothing the others did not, and went. `Stats`'s own numbers are pinned in `creature/StatsTest`, its spell
  save DC at proficiency -1, 0 and 9. Mutation over the rewritten tests: 49 mutants, 48 killed, the one equivalent as
  above.
- Validator round 2: five survivors of the validator's own mutants are killed by scenarios TS answers the same way
  (`oracle-dnd-d8.ts`, rows `r2-`): an "or" between counts capitalised, an "or" with no comma before it, three
  others filling the room in turn from the chosen one, an attack named in two routines taking the first, a tab after
  the heading; a sixth (the sentence read greedily to the last full stop) by "the sentence ends at its first full stop
  followed by a space". An action's name is refused only when empty, as the schema's `min(1)` (it was refused when
  blank, which TS takes). The validator's 33 mutants (`mutate-dnd-d8-val.py`, the validator's script pointed at this
  worktree) are all killed but one equivalent: lower-casing the names handed to the routines, since every name is
  matched without regard to case and the ranged copy compares two names changed alike.
- Tidy after round 4: an action named only by a space is built and keeps its name (pinned). Two of the validator's
  mutants survive and are equivalent on every shipped text: taking a clause by "the first that names the attack
  freely, else the first that counts it" instead of "the first that counts or names it" differs only when one attack
  is counted in one routine and named freely in another, which none of the 26 shipped sentences does; and letting
  the space after a count word be missing (`"($NUMBERS) ?"`) differs only for a count word glued to a name.

**D9a. A character's statistics: martial level 1 to 3.** Size M.
Scope: `Stats` for a character: abilities, proficiency, AC from worn gear, speed, saves, skills, weapon actions
with proficiency, for the SRD fighter and rogue pregens through level 3, with the features those levels grant
modelled only as far as they change a number here.
TS: `stats/character.ts` (the non-spell path), `stats/derive.ts` (dispatch only), `stats/features.ts`
(`collectFeatureData` for grants), `schemas/features.ts` (name, passives, resources, activations — fields read),
`state.ts` (`equipped`, `effectiveBuild` minus swaps/reincarnation).
Types: `class Feature` (`Id`, passives, activations, resources); `sealed interface Passive` (first variants, named
in the oracle step by listing what fighter/rogue levels 1-3 grant in `srd52`); `class ResourceDef`; `class
Rulebook` — the run's content as D&D reads it: typed lookups (`item(id)`, `monster(id)`, `characterClass(id)`…),
ids in precedence order; built by `Rulebook.of(entries…)` → sealed result with typed findings for a reference to
nothing (what TS `references` checked).
Depends: D1 to D8.
Oracle: full `deriveStats` JSON for the two pregens at levels 1, 2, 3 (TS `levelTo` from `tests/class-features.ts`).
Edge cases: expertise doubles proficiency; two-weapon and versatile actions listed once each; armour without
training (`untrainedArmor`); an unequipped (stowed) weapon gives no action.

Deviations (D9a as built, branch `claude/kotlin-dnd-rules`; oracle `oracle-dnd-d9a.ts`/`.out` run from the worktree,
mutants `mutate-dnd-d9a.py`, outputs `mutate-dnd-d9a-*.out`):
- What the oracle shows: TS `deriveStats` of the fighter and rogue pregens (Human, their gear, levels 2 and 3 spliced
  on with the subclass answer at 3) at levels 1, 2 and 3, and an ablation that empties each feature's passives in turn
  and compares the fields this slice owns (abilities, proficiency, AC, speed, saves, skills, expertise, untrained
  armour, the weapon and unarmed actions with their bonus and damage). Of 55 feature-and-level pairs, only Defense
  changes any of them (+1 AC in armour, at each of the fighter's levels); the other 52 change nothing. Levels 2 and 3
  of either class grant nothing that moves these numbers.
- Packages: new `feature` (`Feature`, `Feat`, `Passive`), reading nothing. `character` gains `Character`,
  `Equipped` (nested as `Character.Equipped` since the fix round below) and `Species` and now reads `action`, `equipment` and `feature` as well. No cycle.
- `Passive` has one variant, `ArmorClassInArmor(bonus)` (TS `modifier: bonus to ac, armor: any`), the only passive
  the ablation shows moving a number here. `Feature(passives)` and `Feat(grants)` hold only what reaches it: the
  fighter's Fighting Style answer names the Defense feat, which grants the Defense feature. No `Feature.Id`,
  activations or `ResourceDef`: Second Wind, Action Surge, Alert, Steady Aim and their pools change no number here
  and arrive with the slice that plays features' actions; initiative (Alert), resources, scaling, the passives
  list, Remarkable Athlete, Second-Story Work and the rest likewise. No `Rulebook`: nothing in D9a resolves an id
  (the build takes its content, as D7's does); it arrives with the first lookup by id, the YAML adapter or D14.
- `CharacterBuild.Answer` gains `Expertise(skills)` (TS `skills` with `expertise: true`: those skills are proficient
  too) and `Feats(feats)`. The build gives `expertise`, `passives` (what the features of every feat answered do) and
  `classes` (each class once, in the order first taken). Class grants, species traits and the background's feat give
  no passive here, so they are not modelled; nor is the `Subclass` answer (Champion and Thief at level 3 change
  nothing here). "Expertise doubles the proficiency bonus" is the check bonus, not a number of the sheet: it waits for
  the checks slice, which reads `expertise`.
- `CharacterClass` gains `weaponTraining` and `armorTraining` (D6's types, from the class's `weapons`,
  `martialWeaponProperties` and `armor`). The character is proficient with a weapon when any class covers it, and
  trained with an armour type or shields when any class is (`ArmorTraining.plus`), as TS unions every class's.
- `Character(build, species, equipped)` is the character as it plays. It gives:
  - `proficiency`: the bonus at the sum of all class levels.
  - `armorClass`: D6's `armorClass` over the best of the armours worn (10 plus Dexterity without any) with the best
    shield held, plus `ArmorClassInArmor` bonuses while any armour is worn. TS takes the best base and the best
    shield the same way (pinned with two armours and two shields).
  - `untrainedArmor`: any armour worn of a type the classes together don't train.
  - `speed`: the species' speed, 10 less when any armour worn asks more Strength than the score (`Armor.strength`,
    owed by D6), never below 0. Carrying weight (TS `encumberedSpeed`, capacity 15 times Strength) is not here:
    items have no weight yet, and no pregen comes near its capacity; it arrives with the carrying slice.
  - `actions`: each weapon to hand once (two daggers give one), in the order given, its throw right after it, then
    the Unarmed Strike; a weapon is swung in both hands unless a shield is held, trained in shields or not.
  Abilities, Hit Points, saving throws, skills and expertise are the build's.
- D8's two attack models are reconciled the D8 way: a weapon's `Weapon.Attack` becomes an `action.Attack(bonus,
  damage)`, the bonus being the proficiency bonus when proficient plus the ability's modifier (TS `attackBonus`'s
  computed branch, no item bonuses, exhaustion or ordeal). Range and normal range stay on `Weapon.Attack`: targeting
  is not yet on a known action (D13 brings it for monsters and characters alike). `KnownAction.Id` gains
  `Wielded(weapon)`, `Thrown(weapon)` and `UnarmedStrike` (TS `weapon:<item>`, `throw:<item>`, `unarmed-strike`).
  Feature actions, which TS lists between the weapons and the Unarmed Strike, are not here.
- `Character.Equipped` is what is on and to hand: `Wielded(id, weapon)`, `Worn(armor)`, `Held(shield)`. Stowing is the
  inventory's (TS `equipped`, the inventory without the stowed, one copy per stowed entry): the caller hands over
  what is equipped. Gear that is no weapon, armour or shield (thieves' tools) is not handed over.
- `Species(speed)`: the walking speed only; traits arrive with the first trait that moves a number.
- ~~The character does not implement D5's `Numbers` (a character's class levels and scaling would need the class
  scaling tables, and `ScalingKey` refuses TS's `mod:<ability>` keys); its weapons' damage reads only ability
  modifiers.~~ Settled by T2 part 5: `Character` implements `Numbers`. `Term.ClassLevel` keeps its `ContentId`: retyping it to `CharacterClass.Id` would make `formula` read
  `character`, a cycle, and its one reader (Second Wind) is a feature action not played here. Both settled: the retyping is not done, by the coordinator's call (T2 part 5).
- `Armor.strength` (owed by D6) is a last parameter, null when the armour asks no Strength; ~~it defaults to null so
  the D6 tests the engine track is reworking need no change~~ (its default settled by T2 part 3: none). Only chain mail asks Strength in
  the shipped srd52 equipment (13).
- Test fixtures: `CharacterClass` fixtures carry every transcribed class's weapon and armour training; the fighter
  pregen answers Defense, the rogue pregen answers its expertise as `Expertise`. D7's `Pregens.kt`, `Srd.kt` and
  `BuildFixture.kt` changed for that; `CharacterBuildTest` (being reworked upstream) did not.
- Tests are scenarios on the fighter and rogue: armour class, armour training, speed, proficiency, weapon actions,
  and the build's expertise, feats and classes. Each test kills at least one planted defect; four that killed none
  went (a shield without training, which D6 pins; the rogue's leather; trained armour not untrained; the species'
  speed). Mutation: 29 mutants, all killed, none equivalent.
- After review (D9a, round 1; the validator's 41 mutants in `mutate-dnd-d9a-val.py`, pointed at this worktree, and
  its oracle rows `val-dnd-d9a-oracle2.out`/`oracle3.out`, checked against `oracle-dnd-d9a.ts`, rows `R1`):
  - A feature counts once however often it is granted (TS gathers features as a set): Defense answered at levels 1
    and 2 gives 17 in chain mail, not 18. So `Feature` gains its `Id` (the kernel's `ContentId`), which the build's
    `passives` dedupe by. `Feat(grant)` holds at most one feature: every srd52 feat grants none or one (18 one, 2
    none), so the list shape went (rule 5).
  - Every best-of, any and first question is tested with the deciding element first, in the middle and last: the
    best armour, the best shield, untrained armour and armour too heavy (`CharacterBestOfTest`), and the classes'
    training whichever class comes first (fighter then rogue, rogue then fighter).
  - New scenarios: a fighter 1 and rogue 3 still at proficiency +2; the rogue's spear beside a shield it isn't
    trained with (both d6, a shield held keeps the weapon in one hand whatever the training); a trident thrown
    without training (-1, d8); Defense answered at level 2 only, and after Alert in the same answer; expertise
    answered on a later class's level; two weapons alike but of different content listed apart; the fighter and the
    rogue at level 3.
  - `Armor.strength` is an `Ability.Score?` (rule 12). The answers' and the feature's lists are pinned as copies.
    `Character` no longer keeps what it is handed: every number is worked out as it is built, so a stored copy had
    no reader (the validator's last mutant, aliasing it, is gone with it).
  - Tests name actions by their typed ids, not by printed strings, and each asserts one behaviour.
  - Mutation: the validator's 41 mutants all killed by D9a's own test classes but the one whose line is gone; my own
    29 all killed.
- Owed by later slices (from D9a: what D5 to D8 handed it and it did not deliver):
  - `Item` and `Item.Id`, the Rulebook's lookups by id with `Background.Id` and `Monster.Id`: the YAML adapter slice
    or D14, whichever first resolves an id.
  - `armorDexMax` passives, `acFormula`s (Mage Armor, Unarmored Defense) and other flat AC bonuses: the slice that plays
    the first feature or effect granting one (D21 for Mage Armor). Unarmored Defense: done ("Unarmored Defense",
    2026-12-12).
  - Armour and weapon training from feats (phb:feat/lightly-armored, phb:feat/moderately-armored, phb:feat/heavily-armored, phb:feat/martial-weapon-training): the slice
    that models those feats.
  - Armour training from a class feature: Divine Order's Protector, which trains a cleric with heavy armour, is not
    modelled. The old engine's cleric with no answer to Divine Order is trained in chain mail and casts in it; the
    cleric pregen answers Thaumaturge, so the pregens match. Owed to D24's cleric slice, which plays the cleric's
    level 1 features, with the variant answer that picks Protector.
  - D7's list: `scoreIncrease` passives (scores past 20), `skillProficiency` and `allSkills`, `saveProficiency` and
    Resilient, the `tools` answer naming a skill, deriving `pactMagic` from the class's grants, and `casterLevel`'s
    third rounded down for subclass slots: each with the first content that needs it (an Epic Boon, a Skilled feat,
    Resilient, a warlock run, phb:subclass/fighter-eldritch-knight or phb:subclass/rogue-arcane-trickster).
  - D5: ~~`Term.ClassLevel` on `CharacterClass.Id` and a character implementing `Numbers`~~ (settled by T2 part 5; the
    retyping is not done, by the coordinator's call)
    (class scaling tables, `mod:<ability>` keys): the slice that plays feature actions (Second Wind first). Sneak Attack as `scaledDice`'s
    reader: D24b, the rogue's class features (it was once owed to the slice that plays extra damage on a hit).
  - D8: targeting and range on known actions, and the two attack models' remaining difference (a weapon's ability
    and proficiency): D13.
  - ~~`Armor.strength`'s default of null, kept only so the engine track's reworked D6 tests needed no change: removed
    when those tests next change.~~ Settled by T2 part 3.
  - The `Subclass` answer: the slice that plays the first subclass feature changing a number (a subclass's spells or
    features in D21, or the Champion's Improved Critical with the attack roll, D13). The background's feat (Savage
    Attacker for the Soldier, Alert for the Criminal's Versatile pick aside): the slice that models feats a build
    takes without answering them, with the Rulebook's lookup of a background by id.
- Tidy after round 2: Defense before Alert in one answer counts too (the validator's survivor, the last feat of an
  answer read alone); the two tests asserting a pair are split; `Feature.Id` prints nothing (no reader).

Review findings from the engine track: `Species(speed)` accepts a negative speed, kept as TS (its schema takes any
integer and no shipped species has one); `Equipped`, read only by `Character`, could nest as `Character.Equipped`
(rule 10, judgement): done in the fix round below.

Fix round after the merge of `9070256` (reviewer findings): `Equipped` is nested as `Character.Equipped` (rule 10).
`CharacterBuildFeaturesTest`'s class order uses rogue, fighter, fighter, whose first-taken order is not its last-taken
one, so listing the classes from the last level back (the reviewer's survivor) fails; the expected order is still
first taken. Before, 14 of D9a's 15 mutants killed; after, 15.

**D9b. A character's statistics: spellcasters level 1 to 3.** Size M.
Scope: spells as content, spell attack bonus and save DC, known/prepared spells from build answers, cantrip
scaling tier, and spell actions for the SRD cleric and wizard pregens through level 3.
TS: `schemas/spells.ts`, `stats/spell-lists.ts` (class spells, answers), `stats/bonuses.ts` (`spellAttackBonus`,
`spellSaveDc`), `stats/scaling.ts` (`cantripTier`, `scaleActivation` for `addDice`), the spell path of
`stats/character.ts`.
Types: `class Spell` (`Id`, `Level`, `School`, classes, duration, activation, upcast, cantrip scaling);
`enum Spell.School`; `value class Spell.Level` (0..9); `sealed interface Duration` (shared with effects, top-level); `sealed interface ScaleStep` (`AddDice` now); `CharacterBuild.Answer.Spells`.
Depends: D9a. (Its activations' `Save`/`Automatic` resolutions are only *held* here; D21 interprets them. If the
validator reads that as "a type its slice doesn't use", move `Activation.Resolution.Save/Automatic` to D21 and let D9b list
only attack cantrips and slot counts; decide when the slice starts.)
Oracle: `deriveStats` for cleric and wizard pregens at 1, 2, 3: `slots`, `spellAbility`, action ids, save DC.
Edge cases: cantrip dice at level 5 boundary (tier function tested to 17 even if the pregens stop at 3); a spell
on two class lists; prepared count; a ritual.

Deviations (D9b as built, branch `claude/kotlin-dnd-rules`; oracle `oracle-dnd-d9b.ts`/`.out` run from the worktree,
mutants `mutate-dnd-d9b.py`, outputs `mutate-dnd-d9b*.out`):
- Decided at the start (Q10, rule 5): no `Activation.Resolution.Save`/`Automatic` is held. Of the pregens' spells
  through level 3, only those that make a spell attack are modelled: Fire Bolt and Ray of Frost (wizard cantrips),
  Guiding Bolt (cleric 1) and Acid Arrow (the wizard's level 3 pick here). Sacred Flame and Sleep (saves), Guidance,
  Light, Bless, Cure Wounds, Healing Word, Shield of Faith, Aid, Lesser Restoration (the Life Domain's), Magic
  Missile, Shield, Mage Armor and Comprehend Languages are owed to D21, which interprets saves and automatic effects;
  the YAML adapter reports them as not played yet until then. So `spellMod` (Cure Wounds, Healing Word) is still
  owed, now to D21, and Mage Armor's Armor Class with it.
- `Spell(id, level, dice, type, upgrade)` in `spellcasting`: the damage a hit deals and, for a cantrip, the dice it
  adds at each tier (TS `cantrip.perTier.addDice`). `Spell.Level` is 0 to 9; `Spell.Id` wraps the kernel's
  `ContentId`. Not here: school, classes ("a spell on two class lists"), duration, casting time, ritual, range
  (targeting, D13) and a higher slot's dice (`upcast`, with casting from a slot); none has a reader. Deliberate
  difference: only a cantrip may carry an upgrade (TS reads `cantrip` on a cantrip only and ignores it elsewhere).
- `CantripTier` is the closed set of four (TS `cantripTier`, 0 to 3), at the character's level with all its classes
  counted. A cantrip's dice grow by the upgrade's dice once for each tier, but only when the upgrade rolls the same
  die (TS `addDice`; pinned with a made-up 1d10 cantrip adding 1d6, which stays 1d10, and one of 1d6 adding 2d6,
  which is 3d6 at level 5).
- `CharacterClass` gains `spellcastingAbility` (TS `spellcasting.ability`; no srd52 subclass casts). The character's
  `spellAbility` is that of the casting class with the most levels, the first taken of equals (TS sorts its classes
  by level, a stable sort); `spellSaveDc` is 8 plus the proficiency bonus and that modifier, `spellAttackBonus` the
  proficiency bonus and that modifier (no item bonuses yet). A character with no casting class who knows a spell
  casts it with the best of Intelligence, Wisdom and Charisma (TS `bestMentalAbility`, D1's `bestMental`); one who
  knows none has no ability and keeps the bare 8 plus proficiency. "Knows" means here the attack spells answered:
  a character whose only spells are not played yet has none until D21 brings them.
- `CharacterBuild.Answer.Spells(spells)`; the build gives `spells`, once each in the order answered. The character
  casts each after the Unarmed Strike (TS lists spells after its other actions; feature actions, between, are still
  not here), at plus its spell attack bonus, and casts none while wearing armour it isn't trained with (TS skips the
  spells then).
- Not read: the prepared count (TS's `preparedSpells` scaling limits creation, not the sheet), rituals, the Subclass
  answer (the Life Domain's spells are not attacks; the Evoker's level 3 features change no number here), and TS's
  `mod:<ability>` scaling keys (no spell attack through level 3 reads one).
- Fixtures: the cleric and wizard pregens answer their attack spells, the wizard's level 2 Scholar answer is now
  `Expertise(Arcana)`, and the wizard runs to level 5 (two levels with no answers) for the cantrip tier. Every class
  fixture carries its spellcasting ability from srd52.
- Tests: `CantripTierTest`, `SpellTest`, `CharacterSpellcastingTest`, `CharacterSpellActionsTest`. Mutation: 27
  mutants, every one killed by these four classes alone; one survived the first run (an upgrade's count read as 1)
  and the made-up 2d6 upgrade killed it. Each test kills at least one mutant; none killed nothing.
- After review (D9b, round 1; the validator's mutants `val-dnd-d9b-mutate.py`, copied as `mutate-dnd-d9b-val.py`
  and pointed at this worktree, its oracle `val-dnd-d9b-oracle.out`, and my rows `R1` in `oracle-dnd-d9b.out`):
  - The best-mental fallback above is ported (the first build claimed a character with no casting class has none).
  - New scenarios: a cantrip's tier counts every class's levels (one Fighter then four Wizard levels cast Fire Bolt
    at 2d10); a cantrip's damage at all four tiers (Fire Bolt 1d10 to 4d10, made-up 2d8 adding 1d8 to 5d8 and 1d6
    adding 2d6 to 7d6); a casting class behind a non-casting class with more levels still gives the ability; the
    cleric at level 3 and the wizard's Acid Arrow at level 3. The test restating `CantripTier`'s numbers went.
  - Made-up spells take `test:` ids; spell actions are picked by type, not by printed name; the wizard fixture's level
    4 takes its Ability Score Improvement (+2 Strength), as the run does.
  - A spell action is only its attack and the damage of a hit until later slices bring the rest. Dropped for now:
    Ray of Frost's -10 feet of speed on a hit and Guiding Bolt's Advantage on the next attack (modifier effects,
    D21); Acid Arrow's 2d4 at the end of the target's next turn and half damage on a miss (miss and later riders,
    D35); the slot Guiding Bolt and Acid Arrow spend and a higher slot's dice (casting from slots and upcast, D21a).
  - The plan's `sealed interface ScaleStep` (`AddDice`) is a nullable `upgrade: DiceExpression` on `Spell`: a cantrip's
    tier adds dice and nothing else does yet; a sealed type arrives with the second kind of step.
  - Mutation: the validator's 30 mutants and its control (a D9a constant, which only D9a's tests may kill) in round 1,
    40 and the control in round 2: every one but the control killed by D9b's own test classes; my own 27 all killed.
- Tidy after round 2: the unused printed-action helper in the test fixtures went; the fallback test's expected
  value is typed.

Review findings from the engine track, all resolved by D9b's validator round 1 and tidy: the best-mental fallback
for a character with spells but no casting class is ported; spell actions are matched by type, not by printed text;
the test that restated the tier enum is gone.

### Phase 2: state and its events, kernel as it is today (start after D3; parallel with D4 to D9)

Fix round after the merge of `9070256` (reviewer findings): `CharacterSpellcastingTest` asks one question per test
(the ability, the spell save DC, the spell attack bonus or Fire Bolt's bonus), with the character built under
`// Given`; a multiclass's DC is kept beside its ability, since a modifier read from another class's ability would
leave the ability right. `SpellTest` names the four cantrip tiers instead of reading the enum's order. All 20 of
D9b's mutants killed before and after.

**D10. Actors, hit points and dying.** Size M.
Scope: the D&D state aggregate and its first events: an actor (identity, side, source, hp, temp hp, death saves,
position), and folding damage, healing, temporary hit points, death saves and stabilising.
TS: `state.ts`: `ActorSchema` (identity, hp/death fields), `StateSchema` (`actors`, `difficulty`), `freshActor`,
`applyDamage`, `applyDeathSave`, `isDown`, `isDead`, `isStable`, `unconscious`, the reducer cases `damaged`,
`healed`, `tempHpGained`, `deathSaveRolled`, `stabilized`, `hpSet`.
Types: `class Actor` (`Actor.Id` is the kernel's; `side: Actor.Side`; `source: sealed Actor.Source { Character(build),
Monster(Monster.Id) }`; `hp`, `tempHp`, `deathSaves: Actor.DeathSaves(successes 0..3, failures 0..3)`); `class DndState
: SystemState` with `apply(event: DndEvent): DndState`; `sealed interface DndEvent : SystemEvent` (`Damaged(actor,
amount, critical, massive)`, `Healed(actor, amount)`, `TempHpGained`, `DeathSaveRolled(natural, total)`,
`Stabilized`).
Depends: D3; kernel. (`Source.Character` needs D7's build; if D7 is not done, start with `Monster` only.)
Oracle: `applyDndEvent` on hand-built states, state printed after each event.
Edge cases: temp hp absorbs first; damage while down adds a failure, two on a critical; massive damage sets three
failures; damage un-stabilises; healing from 0 clears death saves; temp hp keeps the larger, never adds; three
successes stabilise; natural 20 revives at 1 hp; hp never below 0 nor above max (max comes from `Stats`: the
event carries the capped amount, per "payloads carry outcomes").

Deviations (D10 as built, branch `claude/kotlin-dnd-rules-d7`; oracle `oracle-dnd-d10.ts`/`.out`, generator
`gen-dnd-d10.py`, mutants `mutate-dnd-d10.py`):
- Package `state` (`Actor`, `DndEvent`, `DndState`), reading `health` (`DeathSave`) and the kernel's `ActorId`,
  `SystemState` and `SystemEvent`, all used as they are: no seam change was needed.
- Only what the five events fold is modelled. `Actor` is `id` (the kernel's `ActorId`), `side`, `hp`, `tempHp` and
  `deathSaves`. Not here: `source` (nothing folded here reads it; `Character(build)` and `Monster(Monster.Id)` come
  with the slice that first reads one, D14 or D9a, and D8's `Monster.Id`), `position` (movement), `name` (the UI's),
  and the state's `difficulty` (D17 reads it). `freshActor` is not here either: no event here adds an actor, so a
  `DndState` is built from its actors (the slice that adds them, D14's fight start or the character choice, brings
  it). `hpSet` (a creature splitting in two keeps half its Hit Points, `combat/reactions.ts`) comes with that reaction. `unconscious` is left out: it
  adds the Unconscious condition to `isDown`, so it comes with conditions (D11).
- `isDown` is 0 Hit Points, `isDead` 0 Hit Points and an enemy or three failures, `isStable` as TS. TS's other
  branches (an effect that keeps a creature fighting at 0, exhaustion 6, summons, called monsters and familiars)
  come with their slices.
- Deliberate differences from TS:
  - Death save counts stop at three. TS counts on (a natural 1 at two failures makes four, a stable character's
    success makes four). The rules' readers play the same: `isDead` and `isStable` ask for three or more,
    `combat/actions.ts` adds a roll's failures and compares with three, and `actions/policy.ts` sorts by failures only
    among the dying (`dyingNow`, under three). The sheets differ: `ui/print-sheet.ts` `ticks` draws one dot per
    count, so TS can print four to six, and `ui/official-sheet.ts` ticks boxes while the index is under the count
    (the same at three or more). Pinned by the tests where failures or successes stop at three (`DamageTest`,
    `DeathSaveTest`). The slice that brings `fightingOn` with `delayDeath`
    (xanathars-guide:feature/barbarian-path-of-the-zealot-rage-beyond-death) must revisit the 0 to 3 bounds: TS keeps counting failures past three while the creature
    fights on.
  - `Healed` carries the amount already kept under the maximum (TS carries `amount` and `max` and caps in the
    reducer), as the plan says. TS can lower Hit Points above a lowered maximum by healing; that needs
    `maxHpReduced`, which is not here.
  - Hit Points and Temporary Hit Points are never below 0, and an event's amount never below 0 (TS: any integer).
  - `Damaged` has no damage type: nothing folded reads it.
  - `DeathSaveRolled.counts` is a face of the d20, 1 to 20, and the event refuses any other (TS: any integer).
    Nothing rolls a d20 off its faces, and a feature that turns a roll into another (Survivor's 18 counting as a 20)
    still names a face. It stays an `Int` with a `require`, not a type of its own: `D20Roll.natural` (D2) and
    `DeathSave.of` (D3) read the same face as an `Int`, so a face type is one change across D2, D3 and D10 together.
    It is owed by D16 (the attack roll), the next slice to read a d20 face.
- Owed by later slices, folded by the old engine's reducer and not here: `damaged` also ends the effects that end on
  damage (`endsOnDamage`) or with the Temporary Hit Points (`endsWithTempHp`), owed by D11 and moved to D21 (D11 models no ending), and clears the fight's
  calm count (`combat.calmRounds`) unless only Temporary Hit Points took the damage, owed by D14; `healed` also drops
  the time a creature has lain dead (`deadHours`, `reposed`, `dust`, `deadRounds`), owed by D43 (time for the dead).
- Kept as TS: an event for an actor not in the state fails (`checkNotNull`, TS throws "Unknown actor"): the rules
  only make events for their own actors, so it is a fault, not an outcome. Massive damage sets three failures even
  above 0 Hit Points or on an enemy; healing by 0 clears death saves; `Stabilized` sets three successes even above 0.
  A dying enemy takes no failure from damage, but a death save rolled for one still counts (TS's reducer does not
  ask the side).
- `DeathSaveRolled(counts, total)` applies D3's `DeathSave.of`, as TS's reducer does; `counts` is the roll the d20
  counts as (TS `counts ?? natural`). The natural roll itself is the log's, not the state's.
- Healing past `Int.MAX_VALUE` Hit Points fails (`check`) instead of wrapping round.
- Mutation: 35 mutants, 33 killed at first; one more after a new oracle row (a stable character taking massive
  damage loses its successes too). One survives and is equivalent: adding the hit's failures on top of massive
  damage's three, which the cap at three leaves at three.

After review (D10, round 1): seven oracle rows for starting states the table lacked (a stable actor with one or two
failures taking damage restarts at the hit's failures; healing while up clears death saves; `Stabilized` on a dead
party member makes it stable; a natural 20 above 0 Hit Points sets 1; an enemy at 0 and a dead party member revive
on a natural 20). Damage asks whether the actor was at 0 Hit Points (TS `wasDown`), not `isDown`, which will grow.
`mutate-dnd-d10-b.py`: the validator's six survivors and fresh mutants on the changed code, every one killed.

Engine-track rework (on `claude/kotlin-dnd` after merging `b821bc3`, then its validator round 1 and a round 2
PASS): the same rows as one test per step in `DamageTest`, `DamageWhileDownTest`, `DeathSavingThrowTest`,
`HealingTest`, `TemporaryHitPointsTest`, `StabilisingTest` and `DndStateTest`, with `ActorTest` cut to 14 rows. It gave
way to the rules branch's rework when the two met (below). Of its round 1 findings, the merged fixtures already write three
successes and failures as 3 rather than `MOST`; massive damage the Temporary Hit Points take in full (10 Hit Points and
5 temporary, 3 massive: 2 temporary and three failures) and stabilising a goblin at 0 with one failure (three
successes, none) had no test in the merged tests, and the fix round below adds them.

Rules update (D10, after the sharpened rules 7 and 9): the generated 38-scenario table (`gen-dnd-d10.py`) and the
36-row status table are gone. Their rows are now 60 tests named by behaviour in files by event (`DamageTest`,
`HealingTest`, `TemporaryHitPointsTest`, `DeathSaveTest`, `StabilizedTest`), `DownDeadAndStableTest` and the
structural `ActorTest`, `DndEventTest` and `DndStateTest`, built from named fixtures (`hero`, `foe`, `aDyingHero`,
`aStableHero`, `Actor.after`). Every expected value is still a row of `oracle-dnd-d10.ts`'s output; no `.kt` file
names the TypeScript. Rows were kept by what they catch: `mutate-dnd-d10-c.py` runs the 68 D10 mutants (the first
two passes' and 22 more that tell rows apart) and records which tests kill each. Every kept test kills at least one;
28 are the only test that kills some mutant, and the other 32 each pin a starting state (side, above or at 0, stable
or not, with temporary Hit Points) that the oracle and the round 1 review asked for. Fifteen rows were dropped (exactly
absorbed damage, no damage while up, damage below 0, a plain hit while dying, healing while up without death saves,
healing to the maximum, gaining Temporary Hit Points from none or while dying or the same or none, death saves of
exactly 10 and 9, the valid death-save bounds, one creature leaving another alone, and a state left as it was). The
one survivor is the equivalent one recorded above.

After review (D10, round 3): the drop went too far. The kill matrix above was taken against the whole module's tests,
so some mutants it showed as caught were caught only by D11's tests; run against D10's nine test classes alone
(`mutate-dnd-d10-r3.py`, the validator's 60 mutants), five dropped behaviours had no test. They are back, each a
row of `oracle-dnd-d10.ts` ("round 3"): a stable creature's failed death save still counts and leaves it stable;
events on one creature leave another as it was (a state of two); Temporary Hit Points from none, and while dying;
healing keeps Temporary Hit Points. A creature dead of three failures has its own fixture (`aHeroDeadOfFailures`).
Against D10's classes only, 59 of the 60 mutants are killed. The survivor zeroes Temporary Hit Points when damage
gets past them or uses them up exactly; that is what subtracting what they absorbed already gives (equivalent).
A slice's mutants are now counted against that slice's own tests only.

Two reworks met (merge of `claude/kotlin-dnd` into `claude/kotlin-dnd-rules`, after D12): the engine track reworked
D10's tests for rule 9 from the version at `b821bc3` (`DamageWhileDownTest`, `DeathSavingThrowTest`,
`StabilisingTest` and fixtures `aFighterAt`, `aDyingFighter`), while the rules branch had already reworked them from the
same rows (above) and passed four validator rounds counted against D10's own test classes. The rules branch's rework is
kept, because it is the later one, holds the five behaviours its round 3 restored, and D11's and D12's tests build on
its fixtures (`hero`, `foe`, `aDyingHero`, `aStableHero`, `aHeroDeadOfFailures`); the engine track's three extra files
are dropped, and its `DamageTest`, `HealingTest`, `TemporaryHitPointsTest`, `ActorTest`, `DndStateTest` and
`StateFixture` give way to the rules branch's. Kept from the engine track: `DeathSaveRolled` refusing a `counts` off the
d20 (the deviation above), with its two tests (every face accepted; 0 and 21 refused, and an `Int.MIN_VALUE` row
the fix round below drops as catching nothing more) moved into
the rules branch's `DndEventTest`.

Fix round after the merge of `9070256` (reviewer findings): the two scenarios owed from the engine track's round 1
are back, in `MassiveDamageTest` (the five massive-damage tests moved out of `DamageTest`, which would have passed 300
lines, and the one where the Temporary Hit Points take it all) and `StabilizedTest` (an enemy at 0 with one failure).
`DndStateTest`'s other creature carries death saves, an effect and Exhaustion, and its sameness test is three (equal,
same hash, different creatures). `DownDeadAndStableTest` asks one question per test (13 of the old 21 answers: each
question at 0 and above it, the party's counts at their edges, and an enemy); `DndEventTest` and `ActorTest` test one event or one field per test, without the `Int.MIN_VALUE` rows. The
package list in `settings.gradle.kts` has `state` reading `dice` too. Of D10's 31 mutants (16 the reviewer's, 15 our
own), 26 were killed before; after, 30. The survivors killed now: massive damage only past the Temporary Hit Points,
`Stabilized` for the party only, and an event resetting another creature's death saves or its effects. The one left is
the equivalent one above (zeroing Temporary Hit Points once damage gets past them).

Unified tests (D10, on `claude/kotlin-dnd-rules` at `a1a3e48`, after the rules 7 and 9 rework met on both branches): both branches had reworked the generated
38-scenario table and the 36-row status table into named tests, the rules branch into files by event with fixtures `hero`,
`foe`, `aDyingHero`, `aStableHero` and `aHeroDeadOfFailures` (four validator rounds), the engine track into files by
subject with `aFighterAt`, `aDyingFighter` and the like (one validator round, which wrote three successes and three
failures as 3 rather than `MOST` and added two scenarios from the old engine). One suite replaces both, on the rules
branch's fixtures, which D11's and D12's tests build on: 98 tests in `DamageTest` (a creature that is up, temporary Hit
Points, massive damage), `DamageWhileDownTest` (dying, stable and dead), `HealingTest`, `TemporaryHitPointsTest`,
`DeathSaveTest`, `StabilizedTest`, `DownDeadAndStableTest` (one of down, dead or stable per test), `ActorTest` (one
field per test), `DndEventTest` (one event per test) and `DndStateTest` (one behaviour and one event per test), none
over 201 lines. Taken from the engine track: massive damage the Temporary Hit Points take in full still fails three
death saves; stabilising an enemy at 0; damage the Temporary Hit Points take exactly; no damage while up; damage of
exactly the Hit Points left (from 1, which also tells `wasDown` from "at 1 or less") and past them; an enemy dropped to
0 failing nothing; a party member with three failures dead when damage drops it to 0; a second hit while dying; a death
save totalling exactly 10; gaining as many Temporary Hit Points as held; an event leaving the state it was applied to
as it was; and the split of the status, actor, event and state tests. Dropped as the same start and event as a test
kept: plain and critical hits on a dead creature (as failures stopping at three and a dead creature keeping its
successes), no damage without a critical while dying (as with one), a natural 1 at two failures with a success, 9 on a
stable creature with a failure, a second success, healing while up, and 0 Temporary Hit Points while holding some. The rules
branch's two-event "drop to 0, then a hit" and five-event "another creature left alone" are one event each now, with
stabilising leaving another creature alone a test of its own; the `Int.MIN_VALUE` rows are gone. Every expected value
is a line of `oracle-dnd-d10u.ts`; where the oracle counts four failures or successes, the test expects three (the
deviation above). Mutants are counted against D10's ten test classes only (`mutate-dnd-d10u.py`, 82): the validators'
66 from the rules branch, the engine track's survivors (massive damage asking for damage past the Temporary Hit Points,
`Stabilized` for the party only, `MOST` 4) and checks (`counts` bounds, `wasDown` asking the side), one fresh mutant per
scenario taken over, and a control only D11's tests catch. 79 killed; the control survives as it should; two are
equivalent: zeroing Temporary Hit Points when damage gets past them or uses them up exactly (what subtracting what
they absorbed already gives), and `wasDown` asking the side (read only where the side is asked already).

Reconciled (merge of `claude/kotlin-dnd-rules` at `a1a3e48` into `claude/kotlin-dnd`, after the fix round above):
the rules branch, now the only writer of D13 to D28, made its unified suite from `5e9b332`, before that fix round, so
the two met again. The unified suite is the base and is kept whole; `MassiveDamageTest` goes, its six tests being
`DamageTest`'s under the same names and bodies. Three scenarios only this branch had are ported with their values
unchanged (the old engine's): a party member with three successes and three failures is dead, and an enemy at 0 with
three successes is dead (`DownDeadAndStableTest`); and the other creature in `DndStateTest`'s `an event changes only
its own creature` carries death saves, an effect and Exhaustion besides its Temporary Hit Points, as this branch's
five-event test had it. The unified suite brought two this branch lacked: refusing the Hit Points before the
Temporary Hit Points, and the successes before the failures, when both are wrong. `a1a3e48` changed no main code and
none of D9a's, D9b's, D11's or D12's files, so the fix round's changes there stay (`Character.Equipped` nested, the
split tests). D9a's class order test with rogue, fighter, fighter misses a build listing its classes in the order
last taken, which the old rogue, fighter, rogue caught, so both are tests now. Mutation in a clone, 80 mutants (25 of
`Actor.kt`, 38 of `DndState.kt`, 9 of `DndEvent.kt`, 6 of `Character.kt`, 2 of `CharacterBuild.kt`), D10's counted
against D10's test classes only and D9's against the module: `4e741b0` killed 73, `a1a3e48` 71, the reconciled tree
76, the union of both. Left: two equivalent (massive damage adding three failures to a count capped at three; a
success on a Stable creature, whose successes are capped at three already) and two that only D11's
`ActorSamenessTest` kills (sameness ignoring the Temporary Hit Points or the death saves).

D9a, D9b, D10 validator round (on `claude/kotlin-dnd` after the reconciliation above; the validator's oracle
`oracle-d9.ts`, `oracle-d10.ts` and its mutants re-run in a clone, against the module's tests):
- D10: the reconciliation kept only `Damaged` and `Stabilized` of the five-event "another creature left alone" test,
  so an event resetting another creature's death saves on healing (c38), or zeroing its Temporary Hit Points on
  gaining them or on a death save (c39), survived. `DndStateTest` now has one test per event (`Healed`,
  `TempHpGained`, `DeathSaveRolled`) against a foe with Temporary Hit Points 2, death saves 1 and 2, Prone and
  Exhaustion 1 (`aFoeWithEverythingToLose`, in `StateFixture`), and `StabilizedTest`'s scenario uses that foe too;
  the old engine leaves the other creature as it was in every row. c38 and c39 are killed. Equality and hash of
  states in either order are two tests again, as the fix round after `9070256` had them.
- D9b: armour the character is not trained with stops only its spells. The rogue in chain mail keeps its shortsword
  and Unarmed Strike and walks 20 feet (Strength 8 against chain mail's 13; oracle row A6), and the cleric in chain
  mail keeps only its Unarmed Strike (B11). The mutants moving the Unarmed Strike under the armour check (b22),
  dropping the weapons in untrained armour (b23) and setting speed to 0 in it (a26) are killed. The four tests that
  asserted a bonus and dice together are nine, one behaviour each (the level 5 one as the bonus, a cantrip's next
  tier and a levelled spell's own dice). The spell actions are picked as those after the Unarmed Strike, not by
  type. `SpellTest`'s `Int.MIN_VALUE` and `Int.MAX_VALUE` rows stay: each is the only row that catches a defect,
  reading the level as a byte (`Int.MIN_VALUE` becomes 0) and adding 1 before the upper bound (`Int.MAX_VALUE`
  overflows); without them both survive.
- D12 (rule 3): the gold a `TreasureFound` adds is a branch of `DndState.apply`'s `when`, not a type test with an
  `else`; no behaviour changed. Mutants adding nothing for found treasure, or dropping or doubling the purse on any
  other event about a creature, are killed by `PartyGoldTest`.
- `DownDeadAndStableTest`'s stable party member is named for its two failures.

**D11. Conditions, active effects and their durations.** Size M.
Scope: the fourteen conditions, an effect on an actor (a condition or a modifier, from a source and a caster, with
when it ends), what conditions imply (incapacitated, speed 0, can't heal), exhaustion, and folding
`effectAdded`/`effectEnded`/`conditionRemoved`/`exhaustionChanged`.
TS: `schemas/basics.ts` (conditions), `state.ts` (`ActiveEffectSchema` core fields, `EndsSchema`, `hasCondition`,
`INCAPACITATING`, `cannotHeal`, `exhaustionEvents`, reducer cases), `combat/effects/lasting.ts` (`effectEnds`,
`lingersFor`), `stats/bonuses.ts` (`exhaustionOf`), `stats/resistances.ts` (`immuneToCondition`).
Types: `enum Condition` (14); `class ActiveEffect(source, caster, what: sealed { Has(condition), Changes(modifier) },
ends: ActiveEffect.Ends?)`; `enum ActiveEffect.Ends`; `sealed interface Modifier` (first variants: only those a D13-to-D21 reader uses —
expected `Bonus`, `Advantage`/`Disadvantage` on a roll kind, `Resistance`; fixed in the oracle step);
`value class Actor.Exhaustion` (0..6); events `EffectAdded`, `EffectEnded`, `ConditionRemoved`, `ExhaustionChanged`.
Depends: D10.
Oracle: `applyDndEvent`, `hasCondition`, `effectEnds`, `lingersFor` tables.
Edge cases: the same condition from two sources ends only when both end; exhaustion 6 kills (`exhaustedToDeath`);
immunity to a condition means the event is never produced (so the test is on the producer, D21); `ends` for each
duration shape.
Owed from D10: `Damaged` ends the effects that end on damage (`endsOnDamage`), and those that end with the Temporary
Hit Points (`endsWithTempHp`) once damage leaves none. D11 as built models no ending (below), so this moves to D21, which
brings the effects spells leave.

Deviations (D11 as built, branch `claude/kotlin-dnd-rules-d7`; oracle `oracle-dnd-d11.ts`/`.out`, mutants
`mutate-dnd-d11.py`):
- Packages: `condition` (`Condition`, reading nothing) and `state` (`ActiveEffect`, `Modifier`, the new events, and
  `Actor.Exhaustion`), which now reads `condition` too. Tests follow the sharpened rules 7 and 9: sentences in
  backticks, scenarios from named fixtures (`conditionFrom`, `noHealingFrom`). Tables are kept only where the rows are
  one behaviour over a range of values: the fourteen conditions (`ConditionTest`), exhaustion's bounds and a run of
  changes (`ExhaustionTest`), and blank and non-blank source names (`ActiveEffectTest`). D10's state tests were
  reworked to the same rules (D10's "Unified tests").
- `Condition` is the fourteen, with `incapacitates` (TS `INCAPACITATING`) and `holdsInPlace` (Grappled, Restrained or
  incapacitating: the conditions TS `speedsLeft` stops movement for; its daze and no-square parts are the movement
  slice's). `Actor` answers `has(condition)`, `isIncapacitated`, `isHeldInPlace`, `isUnconscious` (TS `unconscious`,
  owed since D10: the condition or 0 Hit Points), `cannotHeal` (TS `cannotHeal`) and, in `isDead`, six levels of
  Exhaustion whatever the Hit Points.
- Only what this slice reads is modelled (rule 5 over the plan's "D13 to D21 readers"):
  - `ActiveEffect(source, caster, what)` with `What.Has(condition)` and `What.Changes(modifier)`. `Source` is a
    non-blank name (TS `sourceId`); no reader here needs it typed.
  - `Modifier` has one variant, `NoHealing`, which `cannotHeal` reads and Chill Touch ships with
    (`plugins/rules/srd52/spells/core.yaml`). `Bonus`, `Advantage`/`Disadvantage`, `Resistance` and the rest arrive
    with the slices that read them (D13 to D21).
  - No `ends`, `lasts`, `lingers`, `repeatSave` or any other ending field, and no `effectEnds` or `lingersFor`:
    nothing here reads an effect's ending. `ends` is read as turns start (`state.ts` `turnStarts`), when
    Concentration ends (`removeConcentration`) and by Dispel Magic (`combat/dispel.ts`); `lingers` as a fight ends
    (`state.ts` `outlasting`, `combat/turn.ts`) and by rests (`lingerLess`). Both functions also need D9b's
    `Duration`. `ends` and `effectEnds` come with D14 (turns start) and D21 (Concentration, the effects spells
    leave), `lingers` and `lingersFor` with D14 (a fight's end) and D23 (rests).
  - No `exhaustionOf`: its `exhausted` modifier (levels that last while an effect does) ships in no srd52 content,
    and its readers are `stats/character.ts` and `stats/monsters.ts` (D9a, D8's follow-up). No
    `immuneToCondition`: it reads a stat block's passives and its producers are D21's (as the plan says).
  - No `suppressed` (an Antimagic Field's held-off effects): its slice brings it to `EffectEnded`.
- Events: `EffectAdded` appends (the same effect twice is there twice), `EffectEnded(source, caster?)` ends every
  effect of the source, only that caster's when one is named, `ConditionRemoved` ends the condition whatever gave it,
  `ExhaustionChanged(levels)` keeps 0 to 6, and `ExhaustedToDeath` sets 0 Hit Points, no Temporary Hit Points, and
  three failures with no success (an enemy too). `Actor.exhaustionEvents(levels)` is TS `exhaustionEvents` without
  its `from` (the level already reached by earlier events of the same frame, which only the environment's repeated
  saves pass, `environment.ts`; it comes with that slice): the change,
  then death and the kernel's `NarrativeEvent.ActorDefeated` when it reaches the sixth level while alive. TS's "not
  already at six" clause is left out: a creature at six is dead, so "alive" already says it.
- Deliberate difference: `Actor.Exhaustion` is 0 to 6 by type, so a change by any `Int` is worked out in a `Long`
  and kept within it (TS: a JavaScript number, the same clamp).
- `Actor` is no longer a data class: its effects are stored as a copy, so it has its own `equals`, `hashCode`,
  `toString` and an internal `copy`.
- Mutation: 30 mutants (`mutate-dnd-d11.py`). 26 were killed at first; three more after new tests (an unconscious
  creature has no other condition; two creatures differing only in effects, or only in exhaustion, are not the same).
  The fourth was the redundant "not already at six" clause, now removed.

After review (D11, round 1):
- Merged onto the kernel's new packages: `Actor.exhaustionEvents` gives `Occurrence`s, the change and the death as
  the system's own events and the defeat as `NarrativeEvent.ActorDefeated`.
- `Exhaustion.None` is gone (no reader). `settings.gradle.kts` names `condition` and that `state` reads it.
- New oracle rows (`oracle-dnd-d11.ts`, "round 1"): effects stay through damage (also to 0), healing, Temporary Hit
  Points, a death save, stabilising, exhaustion and dying of it; a party member at six levels and 0 Hit Points with
  one failure is dead; several conditions with the one asked about in the middle; an enemy above 0 at five levels
  dies of one more (change, death, defeat).
- Every field of `Actor`'s hand-written `equals` has a test where only it differs (effects in another order, and an
  effect once against twice, are different creatures). Tests that asserted several questions at once are split, one
  question each.
- `mutate-dnd-d11-b.py` is the validator's 34 mutants on this code: 33 killed. The survivor leaves the effects out of
  `hashCode`; equal creatures still hash alike, so the contract holds and no behaviour changes (equivalent).
- Counted against D11's own eight test classes only (not D10's, which share the package): the validator's 34
  (`mutate-dnd-d11-own.py`) give the same 33 killed and the same equivalent survivor, and this slice's own
  (`mutate-dnd-d11-own-b.py`, the 27 whose code still exists) are all killed.

After review (D11, round 2): four oracle rows ("round 2"): an enemy at 0 Hit Points and a stable creature at 0 are
unconscious; a creature whose hold on healing came before another effect cannot heal; one stunned before it was
frightened is incapacitated. `mutate-dnd-d11-r2.py`, the validator's 47 mutants against D11's own test classes: 43
killed; two no longer match the code (their merged forms are among the rest); `hashCode` without the effects is the
equivalent survivor above; and damage taking one Hit Point more survives D11's classes because damage is D10's
behaviour, which D10's `DamageTest` catches.

After review (D11, round 3): every question over a creature's effects (`has`, `isIncapacitated`, `isHeldInPlace`,
`cannotHeal`, `isUnconscious`) has a test with the matching effect first, between two others, last, and given twice
(`QuestionsOverEffectsTest`, values from `oracle-dnd-d11.ts` "round 3"), and a creature at 0 Hit Points with
Temporary Hit Points is unconscious; the earlier one-off position tests are folded into it. `mutate-dnd-d11-r3.py`
runs the validator's round 3 mutants and, for each question, a first-only, a last-only and a count-of-one mutant,
against D11's own test classes: 62 killed. Three of the validator's no longer match the code (two use the text from
before the merge, and `hashCode` now also lists D12's fields; it was the equivalent survivor), and damage taking one
Hit Point more is D10's behaviour, caught by D10's `DamageTest`.

After review (D11, rounds 4 and 5): the questions over effects are covered along two more axes, each with an oracle
value (`oracle-dnd-d11.ts` "round 4"): the creature's state (at 0 Hit Points, stable, dead of its failures) and who
gave the effect (the creature itself, another caster alone), with two different matching conditions for
`isIncapacitated` (Stunned and Paralyzed) and `isHeldInPlace` (Grappled and Restrained); at 0 Hit Points without the
condition, `has(Unconscious)` and `isHeldInPlace` are false and the creature can heal. New event tests: dying of
exhaustion keeps the levels; a level of exhaustion leaves a dying creature's death saves; reaching six levels leaves
the Hit Points; an enemy above 0 at six levels is dead; an effect added to a dead creature is on it; ending a source
for another caster leaves the creature's own; a self-given Prone is removed; ending one source for a caster leaves
its other sources; a caster's two effects from one source both end; ending a source keeps the rest in order; and at
five levels the largest gain gives the change, the death and the defeat. Test names fixed ("an unconscious") and the
test's private vals are camelCase. `mutate-dnd-d11-r4.py` runs the validator's round 5 list (which holds round 4's)
and, for each question, `&& hp > 0`, `|| isDown`, caster-is-not-self and distinct-count-of-one mutants, against
D11's own test classes: 89 killed. Survivors: three no longer match the code (as in round 3) and one did not compile
(`Exhaustion.None`, gone); damage taking one Hit Point more is D10's; the validator's exhaustion change with the same
branch twice is equivalent by construction; and `(has(Unconscious) && hp > 0) || isDown` is equivalent, since at 0 Hit
Points `isDown` already answers.

Tidy (D11): `QuestionsOverEffectsTest` (51 tests, 696 lines) is split by question into `HasConditionTest`,
`IncapacitatedTest`, `HeldInPlaceTest`, `CannotHealTest` and `UnconsciousTest`, with no test changed; D11's classes
run the same 146 tests.

Tidy after the merge of `9070256`: Chill Touch's hold and its end, and a sixth level of Exhaustion and a fall back
to five, are each two tests. The reviewer's 14 D11 mutants are all killed before and after.

**D12. Resources, turn budget and inventory.** Size S.
Scope: what an actor has spent (spell slots, hit dice, feature pools), its action/bonus-action/reaction budget and
once-per-turn marks, what it carries, wears and has stowed, and the party's gold.
TS: `state.ts` (`budget`, `usedThisTurn`, `resourcesSpent`, `inventory`, `stowed`, `gold`; cases `budgetSpent`,
`resourceSpent`, `resourceRestored`, `oncePerTurnUsed`, `actionRegained`, `reactionRegained`, `treasureFound`,
`goldSpent`, `gearChanged`), `combat/queries.ts` (`canAfford`, `slotToSpend`).
Types: `class Actor.Budget(action, bonusAction, reaction)`; `sealed interface Resource.Key { Slot(level); HitDice;
Pool(ResourceDef.Id) }` (TS string keys `slot:N`); `class Actor.Spent`; `class Actor.Inventory` (multiset of `Item.Id`,
equipped/stowed); events as named. `Coins` from D6.
Depends: D6, D10.
Oracle: reducer cases; `canAfford`/`slotToSpend` with a hand `Stats`.
Edge cases: spending more than is left is a producer bug — the reducer clamps or throws? (pin down what TS does);
restoring "all"; gold in TS is gp floats rounded to 2 dp — Kotlin copper `Int` (deliberate difference; the test
compares after converting the oracle's value).

Deviations (D12 as built, branch `claude/kotlin-dnd-rules-d7`; oracle `oracle-dnd-d12.ts`/`.out`, mutants
`mutate-dnd-d12.py`):
- Packages: `treasure` (`Coins`, reading nothing) and `state`, which now reads it. `Actor` gains `budget`
  (`Actor.Budget` with `Part`), `usedThisTurn` (`Actor.TurnMark`s), `spent` (`Actor.Spent` over `Actor.Resource`s)
  and `inventory` (`Actor.Inventory`); `DndState` gains the party's `gold`.
- Events: `BudgetSpent(part)`, `ActionRegained`, `ReactionRegained`, `OncePerTurnUsed(mark)`, `ResourceSpent(resource,
  amount >= 1)`, `ResourceRestored(resource, All | Uses(count >= 1))`, `TreasureFound(gold, items, stowed)`,
  `GearChanged(stowed)` and `GoldSpent(gold)`. `DndEvent` now has `DndEvent.ToActor` for the events about one actor
  (all of them but `GoldSpent`, which is about the party), so `DndState.apply` asks for an actor only where there is
  one. An event for an actor not in the state still fails, as TS's does.
- What TS does, kept: the reducer never checks what is left. Spending adds without a maximum (the producer checks,
  with `canAfford`); restoring takes off at most what was spent and a resource with nothing left spent is not
  listed; restoring what was not spent changes nothing. Using a part of the turn already used, or regaining one not
  used, changes nothing. Found items are added after what is carried, duplicates and all; `GearChanged` replaces the
  stowed list and never checks it against what is carried. Once-a-turn marks are a list, duplicates and order kept:
  TS readers count them (`combat/attack/hit-saves.ts`) and take the last of a kind (`combat/attack/smite.ts`).
- Only what this slice reads is modelled:
  - `Actor.Resource` and `Actor.TurnMark` are non-blank names, not the plan's sealed `Resource.Key { Slot; HitDice;
    Pool }`: TS keys are an open set (`slot:N`, `hitDice`, every pool's own id, and keys such as `splits`), and
    nothing here tells one kind from another. The slice that first reads a key's kind (spell slots in D21 through
    `slotToSpend`, Hit Dice in D23) brings typed keys.
  - No `canAfford` or `slotToSpend`: they need an activation's costs, a spell's level and `Stats`' slots and resource
    maximums, none of which exist yet (D9b, D16, D21). They come with D16 (an attack's cost) and D21 (spells).
  - Items are the kernel's `ContentId`s: there is no item type to nest an `Item.Id` in yet (D6 built `Weapon`,
    `Armor` and `Shield` without ids). `Coins` is new here; D6 has none.
  - No attunement: `GearChanged` carries only the stowed items. `attuned` is read by magic items (`gear.ts`,
    `stats/character.ts`, `stats/abilities.ts`), which come with D36. No `traded` (the shop, D22) and no `equipped`
    (what is carried and not stowed, read by D9a's statistics).
  - The budget's `label` (a reaction taken on its own, shown in the log) is the UI's.
- Deliberate differences from TS:
  - Money is `Coins`, whole copper pieces in an `Int`, not gold pieces as a float rounded to hundredths. Found gold is
    whole gold pieces in TS, so `gold(10)` is 1000 copper. A cost on the 0.01 gp grid converts exactly (2.5 gp is 250
    copper, 0.01 gp 1 copper). A cost off that grid does not: TS subtracts the float and rounds what is left to the
    hundredth, so from a purse of 10 gp a cost of 1/3 gp spends 33 copper, 2/3 spends 67, 0.005 spends 1 (9.995 is
    just below the half as a float), 0.015 spends 1, 0.025 spends 2, and 1/3 three times leaves 9.01 gp
    (`oracle-dnd-d12.ts` "round 1"). The producers that turn a gold cost into `Coins` (`combat/effects/costs.ts`,
    D21, and a scene's fare in `scene.ts`, D13) owe this rule. Spending more than the purse holds empties it, as
    TS's `max(0, ...)`.
  - The party with no gold yet holds `Coins.None` (TS: no `gold` field until the first).
  - A spent count, and coins, past `Int.MAX_VALUE` fail instead of losing precision.
  - A resource or a turn mark with a blank name cannot be built (TS takes any string, `""` too), and found gold can't
    be negative (`Coins`; TS's schema takes any integer).
- Mutation: 36 mutants, counted by D12's own tests only (its six new test classes, and its six tests in
  `ActorSamenessTest` and `DndStateTest` picked by name), all killed.

After review (D12, round 1): new tests (values from `oracle-dnd-d12.ts` "round 1"): an event about a creature leaves
the purse; the Bonus Action and the Reaction already used stay used; regaining an action not used changes nothing;
stowing an item not carried stows it; `Restoring.Uses(0)` is refused; restoring a resource not spent is split into
all and some; what was spent, a find's stowed items and the creatures' items and marks are kept as given and compared
in order with duplicates; finds and gear changes that stow different items are not the same. `mutate-dnd-d12-r1.py`
(the validator's 35 mutants, against D12's tests only): all killed, the control mutant surviving as it should.

Owed by later slices (from D12):
- `canAfford` and `slotToSpend`: D16 (an attack's cost) and D21 (spells and their slots), once activations have costs
  and `Stats` has slots and resource maximums.
- Typed resource keys (`Resource.Key { Slot; HitDice; Pool }`): the slice that first reads a key's kind (D21 for
  spell slots, D23 for Hit Dice).
- `Item.Id`: the slice that brings an item type (D22), replacing the kernel `ContentId`s in `Actor.Inventory` and
  `TreasureFound`.
- `traded` (buying and selling): D22. Attunement: D36.
- Turning a fractional gold cost into `Coins` with TS's rounding (above): D21 and D13. There is no single copper rule
  to port: the float artefacts depend on the purse, so a cost of 0.005 gp spends 1 copper from 10 gp but none from 1
  gp or 100 gp (`oracle-dnd-d12.ts` "round 2"). Those slices either reproduce TS's float arithmetic or record the
  difference.

After review (D12, round 2): damage leaves what a creature has spent, carries, did once this turn and has used of its
turn (`TurnAndGearThroughOtherEventsTest`, oracle "round 2"); creatures stowing the same items in another order, or
an item once and twice, are not the same. `mutate-dnd-d12-r2.py` (the validator's 48 mutants with D12's new tests named,
against D12's own tests): all killed, the control mutant surviving as it should.

After review (D12, round 3): the two "damage leaves" tests for what is carried and what was done once this turn hold a
stowed item and repeated, ordered marks (oracle "round 3"); the validator's #49 and #51 (`mutate-dnd-d12-r3.py`)
are killed by D12's own tests.

### Phase 3: the system (needs seam changes S1 to S5; S6 before D20)

Tidy after the merge of `9070256`: restoring all of a resource is two tests, none of it spent and the others as they
were. The reviewer's 15 D12 mutants are all killed before and after.

**D13. `DndSystem`: a run, choosing a pregen, inspiration, scene checks.** Size M.
Scope: the first thing that implements `GameSystem`: definition (id `dnd5.5e`, outcomes success/failure, the
content kinds modelled so far), difficulty setting, `createRun` (the player with no character yet), the
choose-character decision over pregens and `CharacterChosen`, `GrantInspiration`/`HasInspiration`, and
`decideCheck` for skill and ability checks.
TS: `index.ts` (`createRun` player branch, `characterChosen` frame, `characterActor`, `pregenBuild` "fullest class
by name", `resolveCheck`, inspiration effect/predicate), `combat/decisions.ts` (the `chooseCharacter` decision),
`schemas/characters.ts` (`PregenSchema`), `explore.ts` (`sceneCheck` skill/ability path), `actions/checks.ts`
(`abilityCheck`), `stats/bonuses.ts` (`checkBonus`).
Types: `class DndSystem(rulebook) : GameSystem<…>`; `class Pregen` (`Id`, name, hero, build, equipment);
`sealed interface DndCheck : Check` (`Skill(skill, dc, ability?)`, `Ability(ability, dc)`; `Tool`/`Feature` with
D22/D-late); `value class Dc` (>= 0? TS min — pin down); `sealed interface DndFrame : SystemFrame`
(`CharacterChosen(pregen)`); `sealed interface DndEffect`/`DndPredicate` first members; events `CharacterChosen`,
`InspirationGranted`, `RollReported`.
Depends: D7, D9a/b, D10 to D12; kernel S1, S4, S5, S9 (settings part).
Oracle: `dnd55e.createRun`, `nextDecision`, the `characterChosen` frame, `resolveCheck` for seeds 0..19 with each
pregen (perception DC 12 and athletics DC 13, the two shipped checks), `tests/ability-checks.test.ts` cases that
run on shipped data.
Edge cases: no character yet → the only decision is choosing one; a failed check emits `GmOpportunity`, a passed
one does not; a pregen's class replaced by the same-named class of a higher-precedence plugin; inspiration already
held; a check by a character with Disadvantage from a condition (D11).
Deliberate difference: companions are NOT built here (TS `createRun` builds them with `buildCompanion`); they
arrive in D26 with creation. Until then a run with companions is refused by `createRun` with a typed finding, not
silently changed. (If the engine's first D&D run needs companions earlier, pull the `autoPlay` half of D26 forward.)

Deviations (D13 as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d13.ts`/`.out` run from the
worktree, mutants `mutate-dnd-d13.py`, outputs `mutate-dnd-d13-*.out`):
- Step 0: every seam D13 needs is in the kernel as it is. S1 (handlers get state and dice), S4 (`DndSystem(rulebook)`,
  no kernel change), S5 (`OwnEvent`, `Occurrence.Told`/`Own`), S6 (`Decision<F, R>`, `OwnResume`) and S9
  (`RunSetup.Member.Role`, settings by `SystemSetting.Id`). No kernel or testing file changed. Encounters are D14's,
  so `AnyEncounter` is `Nothing` and `startEncounter` can't be called.
- Packages: new `check` (`Dc`, `DndCheck`; reads `ability`) and `system` (`DndSystem`, `DndFrame`, `DndEffect`,
  `DndPredicate`, `ChooseCharacter`, `Rulebook`, the ability check; reads `ability`, `character`, `check`,
  `condition`, `dice`, `difficulty`, `state`). `character` gains `Pregen`; `state` now reads `character` (the build an
  actor plays), `check` (`Dc` in `RollReported`) and `difficulty`. No cycle.
- What the oracle shows (TS `createRun`, `nextDecision`, the `characterChosen` frame, `grantInspiration`,
  `hasInspiration`, `resolveCheck` on seeds `check-0` to `check-19` for each pregen on perception DC 12, athletics DC 13
  and persuasion DC 10, the same for the fighter and rogue Poisoned, Frightened, both, Prone, Blinded and at 1, 2 and 5
  levels of Exhaustion, scripted faces, plain ability checks, and the test hero of `tests/ability-checks.test.ts`):
  a pregen's check is one d20 plus the ability's modifier, the proficiency bonus with a skill it has (twice that with
  expertise) and 2 less for each level of Exhaustion; Disadvantage from Poisoned or Frightened (out of a fight
  `frightenedInSight` is true for any Frightened effect); of the pregens' gear only armour touches a check (corrected
  in round 1, below), and none of their features or background tools (no aid, tool, edge, floor or reroll applies to the three shipped checks). A failure adds
  `gmOpportunity` after the roll, a success nothing. No natural 1 or 20 rule. A total can be below 0.
- `DndSystem(rulebook)`: definition `dnd5.5e` 1.0.0, SDK `^1`, outcomes `success`/`failure`, one setting
  (`difficulty`: story, normal, hard; normal by default). `createRun` gives each party member a fresh actor (party, 1
  Hit Point, no build) and the difficulty chosen; an unknown or missing choice plays as normal, which is what TS's
  absent difficulty reads as (`state.difficulty ?? "normal"`). `nextDecision` asks the player to choose a character
  while it has no build, and nothing otherwise (no player, or a chosen character). The `CharacterChosen` frame gives
  `CharacterChosen(player, build, equipment, the build's maximum Hit Points)`; the fold sets the build and Hit Points,
  replaces what is carried and keeps what was stowed and Heroic Inspiration (as TS). `GrantInspiration` gives
  `InspirationGranted(player)` even when it is already held; `HasInspiration` is false with no player.
- `Rulebook` is only the pregens, in the content's order, which is the choice's order (TS lists them in `contentIds`
  order). `Rulebook.of` refuses content with no pregen (no character could ever be had until creation, D26) and each id
  given twice (the choice's options would clash). A pregen holds its build already resolved, so "a pregen's class
  replaced by the same-named class of a higher-precedence plugin" (TS `pregenBuild`'s "fullest class") is the YAML
  adapter's and the registry's (S12), not D&D's: the adapter hands over the build with the class that plays.
- `Pregen(id, name, build, equipment)`: no `hero` (the character's own name), since `Actor` has no name and nothing
  reads one; no species, since nothing here reads speed or traits. `DndCheck` is `OfSkill(skill, dc)` and
  `OfAbility(ability, dc)` (the plan's `Skill`/`Ability` names would shadow the enums). The skill's optional paired
  `ability` is not here: it means something only with the basic-rules-2014:variant-rule/skills-with-different-abilities variant rule (without it,
  TS makes a paired check that ability's plain check), and variant rules are D45's. `Tool` and `Feature` checks come
  with D22 and the dungeon-features slice.
- `Actor` gains `build` (null for the player before choosing) and `heroicInspiration`, and `DndState` gains
  `difficulty`, the last with a default; the first two had defaults too until round 1 (below). `CharacterBuild` has
  no value equality, so actors compare builds by identity. `CharacterBuild` now gives the character's `level` and `proficiency`, which `Character`
  and the check both read.
- Events: `CharacterChosen(actor, build, inventory, hp >= 1)`, `InspirationGranted(actor)`, and `RollReported(actor,
  natural 1 to 20, total, dc)` with `success` as `total >= dc`. `RollReported` is the log's: it folds to the same
  state and is not an event about an actor, so one for a creature not in the state changes nothing (TS has no reducer
  case for it). Its `against` (always "check" here) and `label` (UI text) are left out; D16 brings `against` with the
  attack roll.
- Deliberate differences from TS:
  - `Dc` is 1 or more; TS's schema takes any integer, and 0 or below would succeed on any roll a character without
    Exhaustion makes. No shipped check has one.
  - A party with a companion is refused by `createRun` with an `IllegalArgumentException`, never started without the
    companion. The kernel's `createRun` returns a plain state, so there is no seam for a typed refusal; a factory the
    engine never calls would have no reader. Owed: a typed result from `createRun` (E10) or companions built (D26),
    whichever comes first.
  - `decidePolicy` fails on the choice of character: only the player answers it (TS's policy throws on it too, as
    the player has no build to read).
  - The choice offers only the pregens: TS also offers "Create a new character" (hidden), a "Ready hero" per class and
    "Build a hero yourself", which are creation's (D26). It is not `revisable` (the session layer's, with creation).
- `DndState.difficulty` has no reader in main code yet: the run takes the setting as it starts, as TS's `createRun`
  does, a D13 test fails if it is lost, and D17 (the party's share of damage) is its first reader.
- The one case of `tests/ability-checks.test.ts` that runs on shipped data (its test hero without traits, athletics DC
  15 on a 5) is the same sum as the fighter pregen's athletics check (Strength 17, trained through its background), so
  it has no test of its own; the others need made-up features this slice does not model.
- Tests: 91 in fourteen classes, scenarios from named fixtures (`SRD_FIGHTER` and the other pregens, `aNewRun`,
  `aRunAs`, `theFighter(conditions, exhaustion)`), each seeded case on the seed the oracle names with the dice drawn.
- Mutation: 71 mutants against D13's own test classes only (`system.*`, `DcTest`, `PregenTest`,
  `CharacterChosenTest`, `RollReportedTest`, `CharacterOnActorTest`); the control (D4's Story share) survives as it
  should, and all 70 others are killed. One survived the first run (a roll reported dropping the difficulty) and the
  roll-reported test now starts from a state with gold and Hard difficulty. The script records which tests fail for
  each mutant: every one of the 91 kills at least one.

Owed by later slices (from D13):
- A typed refusal of a party with companions: E10 (`createRun` returning a result, an engine-track decision, issue
  #243) or D26 (companions built). A typed check with no caller would have no reader, so none is built here.
- Frightened's "source in sight" in a fight: D16, with sight.
- TS `pregenBuild`'s "fullest class by name" (a pregen's class replaced by the same-named class of a
  higher-precedence plugin): the YAML adapter and the registry (S12). A skill paired with another ability: the content
  adapter makes it that ability's plain check while the basic-rules-2014:variant-rule/skills-with-different-abilities variant rule is off, and D45
  plays it when on.
- Fighter's Tactical Mind (level 2: a failed check spends Second Wind for 1d10 more, TS `rescuedCheck`): the slice
  that plays features' uses. No D13 test fails a check above level 1 for that reason.
- The rest of TS's check pipeline, each with the content that needs it: Advantage and Disadvantage modifiers on checks
  (`hasFlag`, zones), tool checks and tool proficiency (D22), scene aids and chance items, `with` (whom a check is made
  with), Halfling Luck's rerolled ones, phb:feat/lucky, Reliable Talent and score floors, Jack of All Trades, check bonuses and
  dice from effects (Guidance, Bless), other rescues, Help, once-only bonuses and natural-one passives.
- Passed on, not done here (each was assigned to D13 before the plan was cut this way): D8's action cost and D9a's
  targeting and range on known actions, the `ArmorClass` type decision, and the Champion's Improved Critical: D16,
  with the attack roll. `concentrationDc` and spell save DCs as a `Dc`: D17 and D21, their first readers. D12's
  fractional gold rounding for a scene's fare: the slice that ports scene effects. `Background.Id` and the
  Rulebook's other lookups by id: the YAML adapter, which resolves ids; `Monster.Id`: D14.
- The player's name (`RunSetup.Member.name`, the pregen's `hero`), the choice's creation options and `revisable`,
  `contentKinds` (empty until the content adapter reads them), and variant rule settings: the UI, D26, E14 and D45.

After review (D13, round 1; the validator's oracle and mutants `val-dnd-d13-*`, my rows `R1` in `oracle-dnd-d13.ts`,
mutants `mutate-dnd-d13.py` outputs `mutate-dnd-d13-r2*.out`; merged onto the reconciled D10 suite first):
- Armour now plays in a check, as TS's: Disadvantage on a Stealth check in armour that hampers stealth (TS
  `STEALTH_DISADVANTAGE`, from the item's `stealthDisadvantage`), and on a Strength or Dexterity check, with a skill or
  plain, in armour of a type no class of the character trains (TS `untrainedArmor`). A plain Dexterity check in chain
  mail is not hampered; both at once still roll two d20s. The first build missed the first (22 of the validator's 1600
  seeded checks differed: the fighter in chain mail and the cleric in scale mail sneaking) and wrongly left the second
  owed.
  - `Armor` gains `hampersStealth` (owed since D6, now read); the fixtures carry it for every srd52 armour (chain mail,
    scale mail, half plate, padded, plate, ring mail and splint).
  - `Rulebook.of(pregens, armour)`: the armour among the run's items by id. What is worn is what is carried less one
    copy for each item stowed (TS `equipped`), looked up there; two chain mails with one stowed still hamper.
  - `CharacterBuild` gives `untrainedIn(armour)` over its classes' training together, which `Character.untrainedArmor`
    now reads too, so the rule is written once.
- Checks above level 1: the fighter and the rogue at level 5 (+3, and the rogue's expertise +6) on perception,
  athletics and stealth, rows `R1 level5`; each succeeds, since a failing check by the fighter brings in Tactical Mind
  (owed above).
- `Actor.build` and `heroicInspiration` have no defaults any more: every actor is built with both said, the state test
  fixture and the fresh player included. `DndState.difficulty` keeps its default.
- `createRun`'s KDoc says it throws for a party with a companion and why; no typed check is built (above).
- `settings.gradle.kts` says `state` reads `dice` and `system` reads `equipment`; `docs/architecture.md` draws `check`
  and `system` and their edges, and its generated parts and `docs/classes` are regenerated.
- The two fault tests are named as faults.
- Tests: 112 in sixteen classes (`ArmourCheckTest` and `LevelFiveCheckTest` new; the rulebook's armour lookups in
  `RulebookTest`; the round's rule 9 fixes: no literal in an assert, no expected value made by the code under test,
  throwing cases with `assertFailsWith`).
- Mutation, against D13's own test classes only: my 86 (`mutate-dnd-d13.py`, the 71 before and 15 for this round,
  outputs `mutate-dnd-d13-r2*.out`), every one killed but the control (D4's Story share); the validator's 49
  (`mutate-dnd-d13-val.py`, its list pointed at this worktree, output `mutate-dnd-d13-val-r2.out`), every one killed
  but its control (a wall bound), its three survivors (the proficiency bonus or a skill's share of it fixed at 2,
  expertise as 2 more) among them. Every one of the 112 tests kills at least one mutant.

After review (D13, review round; the other Mac's review of D13 to D18b, oracle `oracle-dnd-review.ts`/`.out`, mutants
`mutate-dnd-review.py` with `mut-review-d13.json`):
- Untrained armour hampers only Strength and Dexterity checks: the wizard in chain mail makes a plain Constitution,
  Intelligence and Charisma check on one d20 (seed check-0: 19, totals 21, 22 and 19), as TS's. The rows are one
  table in `ArmourCheckTest`; Wisdom was already pinned by the Perception check.
- Deliberate difference, owed to D24c: Divine Order's Thaumaturge is not played. The srd52 cleric pregen answers it,
  and in TS it adds the Wisdom modifier (at least 1) to Arcana and Religion checks; the Kotlin cleric fixture leaves the
  answer out and a character's check bonus reads no feature. On a natural 8 against DC 12 the old engine's cleric
  makes Religion 12 (a success) and Arcana 10 (a failure); the Kotlin cleric makes 9 and 7, both failures. History,
  with no bonus, is 7 in both. It shows wherever the cleric makes either check: a scene's check, and in TS a fight's
  Study of a creature (an Arcana check for the goblin warrior), which Kotlin does not offer yet. Not played here
  because it is not small: no class feature of a character's own class reaches its build yet (only feats and
  subclasses do), so it needs class-level grants, a variant answer in every `when` over a build's answers, a new
  passive in every `when` over passives, and the Thaumaturge's own cantrip choice. That is D24c's scope, which D9a
  already handed Divine Order's other variant, Protector.
- The settle passes (engine plan, "For the D&D track"): TS runs `settleSides(settleSummons(settleForms(...)))` after
  every event, a narrative one included. Kotlin has none of the three yet, since nothing they settle (control of
  another creature, summons, shapes) is modelled; `DndState.apply` settles nothing. Decision: when they come, they
  settle once after each of the system's own events, in TS's order (forms, then summons, then sides), and not to a fixed
  point. Where TS runs a second pass on a later narrative event, Kotlin lags until the next own event: a chained-control
  state (A controls B, B controls C) can settle one own event later than in TS. Once per own event keeps a run of own
  events equal to TS's step by step, which a fixed point would not; the lag never happens in shipped play (the
  engine track's validator probed 5,772 states). The slices that bring them carry this: summons (D37), forms (D38)
  and charm and control (D41); each adds its own pass with its test, at its place in TS's order (forms, summons,
  sides).
- Tests: one table test in `ArmourCheckTest` (three rows).
- Mutation, against D13's check test classes (`ArmourCheckTest`, `CheckEdgeTest`, `SceneCheckTest`,
  `LevelFiveCheckTest`, `CheckBeforeChoosingTest`): 6 and a control, all 6 killed (each of Constitution, Intelligence,
  Wisdom and Charisma added to the hampered abilities, the review's Constitution among them; Strength and Dexterity
  each taken out).


**D14. A fight begins, turns pass, a fight ends.** Size M (large M; split off "ending" if it runs long).
Scope: the encounter, starting combat (monsters become actors, initiative, order, placement on a map or in two
rows, the three encounter options), the turn decision with only Pass, ending a turn, advancing to the next
(skipping the dead and stable), and the ways a fight ends with the shared events for each.
TS: `schemas/encounters.ts`, `combat/start.ts` (`startCombat` minus surprise, familiars, lair, wards),
`combat/decisions.ts` (`nextDndDecision` turn + death-save decisions), `combat/turn.ts` (`runEndTurn`,
`runAdvanceTurn`, `runCheckCombatEnd`, `fightOver`, `STAND_OFF_ROUNDS`), `combat/queries.ts` (`combatEnded`,
`currentActor`, `allies`, `enemies`), `combat/actions.ts` (`deathSaveEvents`), `state.ts` (`combatStarted`,
`turnAdvanced`, `combatEnded`; `advanceTurn`, `turnStarts`, `endCombat`, `settleSides` trivial case).
Types: `class DndEncounter : Encounter` (monsters with counts >= 1, battlemap, loot); `class Combat` (encounter,
order, index, round, grid, walls, terrain, options); `sealed interface DndResume : Resume` (`TurnOf`, `DeathSave`);
`sealed interface TurnChoice` (`Pass`, later members per slice); frames `TakeAction`, `EndTurn`, `AdvanceTurn`,
`CheckCombatEnd`; events `CombatStarted` (carries order and positions: outcomes, not the rolls), `TurnAdvanced`,
`CombatEnded`.
Depends: D4a/b, D8, D10 to D13; kernel S2, S3.
Oracle: `startCombat` for the two shipped encounters with seeds 0..9 (order, positions); a scripted fight of
passes to a stand-off; death-save decisions to death and to stability; each ending.
Edge cases: initiative ties keep listing order; monster ids `<encounter>:<slug>-<n>`; a stand-off after 10 calm
rounds ends as flee when `canFlee && !standOffWins`, else as a win with no loot; the player dead is always
`PartyDefeated`; the party down with the player alive and `defeatContinues` is `EncounterEnded(Defeat)`; downed
party members get up at 1 hp after a won fight; the dead and the stable are skipped; round increments at wrap.
Owed from D10: `Damaged` clears the fight's calm count (`calmRounds`) unless only Temporary Hit Points took it.

Deviations (D14a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d14.ts`/`.out` and
`d14-probe.ts` run from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d14.py`, outputs
`mutate-dnd-d14-*.out`):
- Split: the slice ran long, so as the plan allows "ending" is D14b: `CheckCombatEnd` and how a fight ends (victory,
  defeat, `defeatContinues`, `PartyDefeated`, the stand-off with its calm rounds and D10's owed `Damaged` rule), the
  fold as a fight ends (the downed get up at 1 Hit Point, monsters go), loot, and the encounter options in
  `CombatStarted`, which only the ending reads. D14a is the start, the turns and Death Saving Throws. No kernel file
  changed (the engine track has since added `NarrativeEvent.PartyDefeated` itself; D14b reads it).
- What the oracle shows (TS `startEncounter` for both shipped encounters with each pregen on seeds `start-0` to
  `start-9`, both without their map, initiative on scripted faces with conditions, Exhaustion, ties and a made-up
  stat block whose printed Initiative is not its Dexterity, turns of passes through rounds, `turnAdvanced` over the
  dead and the stable, the decisions of a fight, and Death Saving Throws scripted and seeded with an ally standing):
  - The events are `encounterStarted` then `combatStarted` (TS also gives `squaresSeen`, the fog of war, below), and
    one d20 is rolled for each fighter, two with an edge, the party first in state order, then the monsters as
    listed. Advantage while Invisible, Disadvantage while Incapacitated (TS `hasCondition`, so 0 Hit Points alone
    gives none); poisoned, prone or dying change nothing. Ties keep the listing order.
  - A character's Initiative is its Dexterity modifier plus its proficiency bonus with Alert, less 2 for each level
    of Exhaustion. Alert comes from the Versatile answer (fighter, cleric, wizard) or the Criminal background (the
    rogue: +5). A monster's is its printed Initiative.
  - Monster ids are `<encounter>:<monster's name>-<n>`, counted within each line of the encounter
    (`rearguard:goblin-warrior-1`, `rearguard:chief-1`), each at its stat block's Hit Points.
  - The turn decision is `dnd5.5e:turn:<id>:<round>:<a><b><feet moved>`, the dying's `dnd5.5e:deathSave:<id>:<round>`
    (a Stable creature whose turn it is still gets it). Ending a turn gives `turnAdvanced` and nothing else on the
    plain path; the next one in the order who is neither dead (an enemy at 0, three failures, six levels of
    Exhaustion) nor Stable gets the turn, at most once round (with everyone dead it comes back where it was, a round
    on), and gets its whole budget and no once-a-turn marks.
- Built: `encounter` package with `DndEncounter(id, fielded, battlemap?)`, built by `of` with typed findings (no
  monster; fewer monster starts than monsters, the check D4b left to the encounter); `Combat` in `state` (part of the
  aggregate: encounter, order, index, round, where everyone stood); events `CombatStarted(encounter, monsters,
  order, placement)` and `TurnAdvanced`; `DndResume` (sealed, `ChooseCharacter` and `TurnOf(actor, choices)`), the enum
  `TurnChoice` (`Pass`, `DeathSave`), frames `TakeAction(actor, choice)` and `EndTurn`; the Death Saving Throw
  (`DeathSaveRolled`, and `ActorDefeated` on a third failure that does not revive); the policy takes a turn's first
  choice. `Monster` gains its printed `initiative` (owed since D8), `Rulebook` its monsters by content id,
  `Background` its feat (owed since D9a: "the background's feat, with the slice that models feats a build takes
  without answering them"), `Passive.ProficiencyToInitiative` (Alert) and `CharacterBuild.initiative`.
- Deliberate differences and choices:
  - No names: a creature is named by its id in prompts ("Round 1: player's turn (12 HP).", "player is dying."). TS
    uses the actor's name ("Goblin Warrior 2", the pregen's hero); `Actor` has no name (D13), and names are the UI's.
  - A turn offers only Pass (and a dying creature only its Death Saving Throw): the turn's other options arrive with
    their slices (Move D15, attacks D16, tactics and features later). The feet moved in the id is always 0 until D15.
  - Not built, each with its reader: `damageToParty` (the fight's share of damage weighed as it starts, D17, with
    `worth.ts`); the fog of war (`squaresSeen`, the UI's and the sight slice's); the terrain, walls and opened corners
    in the fight (D15, which first reads them; D4a's "`Walls` gets `equals` in the slice that first puts walls in
    state" moves with them); `Monster.Id` on a monster actor (D16, the attack reading its stat block); an effect's
    `ends` as a turn starts (no producer before D21); the `AdvanceTurn` frame (nothing reaches it on the plain path);
    surprise, familiars, companions, lair actions, wards, initiative dice and rerolls, Alert's Initiative Swap (it
    needs a willing ally, so a companion, D26), innate conditions, and the turn-start rules (`turnStartEvents` and
    the rest of `runAdvanceTurn`'s list), each with its slice.
  - A creature the map has no room for gets no square, as TS (D4a's open question): it is in the fight without one.
  - A monster id already in the run is a fault (the state refuses two actors under one id) where TS overwrites; a
    fight's monsters are new and D14b's ending takes them out.
  - `DndState.combat` is a last parameter with a default, as `difficulty`, so the states built before a fight began
    stay as they were.
- Tests: 83 in nine classes (`FightStartTest`, `InitiativeTest`, `TurnDecisionTest`, `TakingTurnsTest`,
  `DeathSavingTest`, `DndEncounterTest`, `TurnAdvancedTest`, `CombatTest`, `CharacterInitiativeTest`), scenarios from
  named fixtures (`ROADSIDE_FIGHT`, `REARGUARD_FIGHT` on D4a's road map, `aFight`, `fighter`, `goblin`, and `played`,
  which plays a fight as the engine will: the player's first option, the policy for everyone else, frames run in
  order). D9a's feature test now expects Alert after Defense in the fighter's passives, and the pregen fixtures take
  Alert where they answer it.
- Mutation: 66 mutants against D14's own test classes only, the control (D4's Story share) surviving and all 65
  others killed. The script lists the tests each mutant fails: every one of the 83 kills at least one (eleven
  mutants were added to make sure of that; one test, the cleric's Initiative, killed nothing and went).

Owed by later slices (from D14a):
- D14b: everything listed under "Split" above, with the encounter options in `CombatStarted` and `Combat`.
- D15: the fight's terrain, walls and opened corners (`Battlemap.terrain`, `Terrain.opening` with the positions), and
  `Walls` equality; feet moved in the turn's id and a creature's `moved`.
- D16: `Monster.Id` on a monster actor; the turn's attack options. D17: the fight's damage share at its start.
- D21: effects ending as a turn starts (`ends`). D26: Alert's Initiative Swap and companions' Initiative.
- The policy beyond the first choice (tactics, D20); surprise and the rest of the start's riders with their slices.

After review (D14a, review round; the other Mac's review of D13 to D18b, oracle `oracle-dnd-review.ts`/`.out`, mutants
`mutate-dnd-review.py` with `mut-review-d14a.json`):
- An encounter fielding monsters of one name on two lines (the same monster twice, or two plugins' monsters of one
  name) is refused with a typed `DndEncounter.Finding.NameFieldedTwice(name)`, each name once in the order first
  fielded, after `NoMonsters` and before `TooFewStarts`. Deliberate difference: TS names a monster's creatures by the
  last part of its id and the number on its line (`start.ts`), so the second line's creatures take the first line's
  ids; the oracle shows the order `player, twice:goblin-warrior-1, twice:goblin-warrior-2, twice:goblin-warrior-1`
  with 3 actors, one goblin taking two turns and the third goblin never fielded. The first Kotlin build gave both
  creatures one id and the fold threw "Two actors share an id". Refusing it as written is the rule 2 answer; no
  shipped encounter does it.
- Tests: three in `DndEncounterTest`.
- Mutation, against `DndEncounterTest`, `FightStartTest` and `InitiativeTest`: 5 distinct and a control, all killed
  (no check, two lines not enough, by content id instead of name, names sorted, one finding per line); a sixth, the
  check skipped, repeats the first.

Deviations (D14b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d14b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d14b.py`, outputs `mutate-dnd-d14b-*.out`):
- Merged `origin/claude/kotlin-dnd` first (engine slices 16 and 17, and the kernel's `NarrativeEvent.PartyDefeated`,
  which the engine track added itself); D14b reads that event as it is and changes no kernel file.
- What the oracle shows (TS `startEncounter` with each set of options on the rearguard, a fight of passes to its
  stand-off under each set, `damaged` against a fight's calm, `checkCombatEnd` in eleven fights set up by hand and
  one more for the round 1 survivor, `combatEnded` folded, and a Death Saving Throw followed by the frames it gives):
  - The fight keeps `canFlee`, `standOffWins` and `defeatContinues` and the loot. Each round begun counts a calm
    round; damage past what Temporary Hit Points take breaks the calm. When the turn passes into a fight's tenth calm
    round in a row (from round 10 into 11, with no one hurt), the events are `turnAdvanced`, the encounter ended
    (fled with a way out that is not only the story's retreat, else won) and `combatEnded`, with no loot.
  - `checkCombatEnd`: the player dead (whatever else stands) or the whole party down with a foe standing gives
    `partyDefeated` alone, the fight left as it is; but the party down with the player alive and a defeat to carry
    on from ends it as lost. No foe standing (the party down too) is a win, and the loot is found after it:
    `treasureFound` for the player, its weapons, armour and shields stowed.
  - `combatEnded` leaves only the party: each with its whole turn, no once-a-turn marks and no effect, up at 1 Hit
    Point from 0 unless dead, with its Death Saving Throws cleared unless dead. Purse and difficulty stay.
  - A Death Saving Throw is followed by `checkCombatEnd`, then the end of the turn.
- Built: `DndEncounter.Loot(gold, items)` (references after the monsters); `Combat` gains `options`, `loot` and
  `calmRounds`, as does `CombatStarted` (options and loot); event `CombatEnded`; frame `CheckCombatEnd`; the stand-off
  in the end of a turn (looking at the state after the turn passes, as TS does); `Rulebook.isGear` over the armour
  and the weapons and shields it is given (TS `WORN_TYPES`, by the item's type).
- Not built, each with its reader: the gear step after the loot (TS `gearStep`, choosing what to wear, D22);
  `gainRolls` (an item's pools rolled as it is found, D36); `breathAgainEvents` (water, its slice); effects that
  outlast a fight (`lingers`, D23 with rests, and effects a foe left, its slices): with none modelled every effect
  ends with the fight, as TS's own path for an effect with no `lingers`; thrown weapons gathered (D16 or the
  throwing slice); familiars', companions' and retinues' Hit Points kept (their slices); a sealed creature counting as
  beaten, a controlled one's side, and a familiar that can't fight on alone (their slices).
- Tests: 39 new (`FightEndTest` 12, `StandOffTest` 4, `FightEndFoldTest` 6, `CalmRoundsTest` 7, and in
  `FightStartTest`, `DndEncounterTest`, `RulebookTest` and `CombatTest` the options, loot, gear and sameness), and
  `DeathSavingTest` now expects the check after each throw and the party defeated when the player dies.
- Mutation: 52 mutants against D14b's test classes (those nine), the control surviving and all 51 others killed; two
  survived the first run (the whole party down with every foe down, and loot apart only in its items) and the tests
  named above were added for them. Every new test kills at least one.

Owed by later slices (from D14b):
- D22: the gear step after loot is found. D36: an item's pools rolled as it is found. D23: effects that linger past
  a fight. The checks of whether a fight is over after attacks (D16, D17), where TS asks it after every action.

After review (D14b, review round; the other Mac's review of D13 to D18b, mutants `mutate-dnd-review.py` with
`mut-review-d14b.json` to `-3.json`):
- Every `DndFrame` and `DndResume` compares by value (engine plan section 23), so a decision asked twice of one state
  is the same decision, its resume included, and a replay of one run compares equal within one rulebook. `DndFrame.CharacterChosen` and
  `MissedAttack` (D16's) are data classes; `TurnOf`, `ChooseCharacter` and `MoveTo` (D15's), which copy what they are
  given, have `equals`, `hashCode` and `toString` over their properties, as `Actor` does. `Terrain.Reach`, which
  `MoveTo` holds, compares by value too and keeps its own copy of its path.
- A `Pregen` compares by its id alone: the rulebook holds one pregen for each id, and its `CharacterBuild` has no
  value equality (it would need its classes, species, background, feats and spells to have it too, none of which any
  other reader compares). A pregen built twice under one id is the same pregen.
- Owed: `CharacterBuild` has no value equality, so `Actor` and `DndEvent.CharacterChosen` compare a build by identity
  and two runs whose rulebooks were built separately compare unequal; it goes to whichever slice first compares
  across two loads of the content (the YAML adapter or resuming a save).
- Tests: `DecisionSamenessTest` (10), `PregenSamenessTest` (2), `ReachSamenessTest` (4). No oracle: TS compares
  plain data by value throughout, which is what this round gives the Kotlin.
- Mutation, against the sameness tests and the decisions' own (`ChooseCharacterTest`, `TurnDecisionTest`,
  `CharacterChosenFrameTest`, `MovingTurnTest`, `InspirationRerollTest`): 20 and a control, all 20 killed (each
  `equals` by identity, each property left out, each `hashCode` by identity, each data class made plain). Two (a move
  ignoring its reaches, a reach ignoring its path) survived the first run and were killed by new tests.

**D15. Moving.** Size M.
Scope: speed and feet left this turn, the Move choice and its square decision, moving along a path, difficult
terrain from the map, and other creatures' squares.
TS: `combat/movement.ts` (`runMove`, `runFinishMove`, minus opportunity attacks and bring-along),
`combat/queries.ts` (`speedLeft`, `moveSquares`), `tactics.ts` (`walkSpeed`, `speedOf` plain case), `sight.ts`
(`terrainOf`, `difficultSquares`), `state.ts` (`moved` case), `actions/after-move.ts` (the plain path).
Types: `DndResume.MoveTo(actor, reaches)`; `TurnChoice.Move`; frames `Move`, `FinishMove`, `AfterMove`; event
`Moved(actor, to, feet)`.
Depends: D14.
Oracle: `moveSquares` on the road map for each start square; a move then the next turn decision (TS re-asks the
turn with a new id; Kotlin re-asks with the choices that remain).
Edge cases: prone/grappled/zero-speed conditions (D11) give no Move; moving through an ally but not ending there;
`stay`; feet already moved carry into the next Move the same turn.

Deviations (D15 as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d15.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d15.py`, outputs `mutate-dnd-d15-*.out`):
- What the oracle shows (TS `moveSquares` for the fighter on each start square of the road map, a goblin, prone,
  grappled, restrained, stunned, with feet moved, frightened, and on open ground with allies, foes, dead, stunned and
  dying creatures in the way; the turn decision, the `moveTo` decision and its order, a move and the turn after it,
  staying, and the start's terrain):
  - A creature moves its speed less the feet it has moved this turn, none while grappled, restrained or
    incapacitated (D11's `isHeldInPlace`); prone, it crawls at double the cost. A character's speed is its species'
    less 10 in armour it is too weak for (D9a's rule), a monster's its stat block's walking speed.
  - It can't enter walls nor the squares of creatures it can't pass: it passes allies, creatures at 0 Hit Points
    and Incapacitated ones, a foe's square costing double; it can't stop on any creature's square; the dead are not
    in the way. Frightened, it won't end a move nearer a living creature in the fight whose fear is on it.
  - Every creature can Long Jump over difficult terrain in a straight line (TS `jumpOf`: its Strength score in feet
    after a 10-foot run-up, half standing), landing on the first square past it, its way skipping the squares it
    jumped (the brambles beside the road show it).
  - The turn offers "Move (N ft left)" before "End your turn" while there is somewhere to go; its id carries the feet
    moved. Moving asks `dnd5.5e:moveTo:<id>:<moved>`, squares beside the nearest standing foe first, then the
    cheapest, each "I4 (30 ft)", then "Stay where you are". A move gives `moved(actor, to, feet)` and then whether the
    fight is over; staying gives nothing, and the turn is asked again with what is left. The moved feet go back to 0
    as the creature's own turn starts. Neither shipped map opens a wall corner at the start.
- Built: `TurnChoice` is now sealed (`Pass`, `DeathSave`, `Move(feetLeft)`, whose option carries the feet); resume
  `MoveTo(actor, reaches)`; frames `Move(actor, to)` and `Stay(actor)`; event `Moved(actor, to, feet)`. `Combat` keeps
  the fight's `terrain` (the map's, with the corners opened at the start, D4b's `Terrain.opening`; open ground of the
  placement's size without a map) and the feet each creature has moved, and `Moved` moves its square in the
  placement. `Walls` and `Terrain` gain equality (owed since D4a; corners are a set, so their order is not kept, as D4a
  recorded) and `Terrain.withDifficult`. `Terrain.reachable` takes a `LongJump?` and, with jumps, skips a square
  reached more cheaply since it was queued (the step D4a left out until something could reach a square cheaper later).
  `CharacterBuild` now holds the character's `species` and gives `speedIn(armour)`, which `Character.speed` reads too
  (`Character` no longer takes a species). `Monster` gains its walking `speed` and `Monster.Id`; a monster actor keeps
  its stat block's id (`Actor.monster`, owed since D8 and D14a), and `Rulebook` looks monsters up by it.
- Deliberate differences and choices:
  - The feet moved live in the fight (`Combat.moved`), not on the actor: they mean something only in a fight and end
    with it, as TS's reset at the start and end of a fight does.
  - Not built, each with its reader: opportunity attacks, the reactions to a creature entering or leaving reach and
    the `FinishMove`/`AfterMove` steps they need (the plan's frames; on the plain path nothing stops or follows a move,
    so the move is one frame); dragging what is grappled; other speeds (fly, swim, climb), water, Dash and the other
    tactics, mounts, squeezing, sizes (a creature two sizes apart, Tiny, swarms, sharing a space), zones and their
    barriers and costs (`cost`), leashes (phb:spell/compelled-duel), Winter Strider and the like, the fog of war (the squares
    are ordered by every standing foe, where TS orders a party member's by the foes the party sees), and damage from
    the ground walked through.
  - The policy ends a creature's turn when it may rather than take the first choice: where to move is the tactics'
    (D20); a monster's move, if ever asked, takes the first square.
  - Squares are named with the column's letter round A to Z and the row from 1, as TS's `squareName`.
- Tests: 56 in four classes (`MoveSquaresTest`, `MovingTurnTest`, `MovedTest`, `GroundSamenessTest`); the expected
  squares are the oracle's lists, transcribed whole in `RoadReaches.kt`. D14's fixtures follow: the player ends its
  turn in `played`, fights carry their ground, and the chief keeps its own stat block.
- Mutation: 62 mutants against D15's own test classes, the control (D4's Story share) surviving; 59 killed, two
  equivalent: dropping the "reached more cheaply since" skip (a square's cheaper reach is always gone on from before
  its dearer one, in a lower bucket, so the dearer visit sets nothing) and landing a leap of one square (a leap starts
  only at a difficult square, so its first square is never one to land on). Three survived the first runs and were
  killed by new tests (the downed and the incapacitated in the way, a dead goblin not counted as the nearest foe, the
  moved feet in the move decision's id); every test kills at least one mutant, and one that killed none (open ground)
  went.

Owed by later slices (from D15):
- Opportunity attacks and reactions to movement, with `FinishMove` and `AfterMove` (D-late reactions; D16 brings the
  attack they make). Dash and the other tactics (their slice). Sizes, squeezing and the other movement modes (their
  slices). Zones' costs and barriers (`Terrain.reachable`'s `cost`, D21 with the zones). The fog of war's ordering of
  squares by the foes the party sees (the sight slice).

After review (D15, review round; the other Mac's review of D13 to D18b, oracle `oracle-dnd-review.ts`/`.out`, mutants
`mutate-dnd-review.py` with `mut-review-d15.json`):
- Exhaustion now lowers speed, as TS's `deriveStats`: 5 feet a level, for characters and monsters, never below 0.
  `walkingSpeed` takes it off, so moving, Dash and standing up (half of it) all follow, and Slowed comes off after.
  The first build left it out: the fighter at Exhaustion 2 was offered 30 feet to move and to dash, the old engine 20.
  D18a's and D18b's tests set no Exhaustion on a creature that moves, so none of their numbers changed.
- Where to move: the foes are those in the Initiative order (TS `enemies`), and one with no square stands 0 feet from
  every square (TS `distanceFeet` of a missing square), so then the squares come by cost alone. The first build
  measured every creature with a square, in the order or not, and skipped one with none.
- `LongJump`'s guard on each of its three distances is tested.
- Tests: `ExhaustedMovingTest` (7), `MoveOrderTest` (3), `LongJumpTest` (4).
- Mutation, against D15's test classes (`MovingTurnTest`, `MoveSquaresTest`, `MoveOrderTest`, `LongJumpTest`,
  `ExhaustedMovingTest`, `FinishMoveTest`, `StandUpTest`): 12 and a control, all 12 killed, the review's two among
  them (no Exhaustion on speed; the running jump unchecked).

**D16. The attack roll.** Size M.
Scope: an attack choice against a target in reach or range, paying its cost, the d20 with the Advantage and
Disadvantage sources that conditions, cover and range give, the hit test (natural 20, natural 1, AC + cover),
and the report of the roll. No damage yet beyond handing a hit to D17.
TS: `combat/actions.ts` (`runTakeAction` attack path, `castAction` cost path for an attack), `combat/effects/
costs.ts` (budget only), `combat/queries.ts` (`reaches`, `meleeReach`, `inReach`, `findAction`, `attackRoutine`),
`combat/attack/attack-roll.ts` (`runAttackRoll`: the `judge`, edge collection — only condition/cover/long-range/
adjacent-foe sources), `combat/attack/attack-kind.ts`, `sight.ts` (`coverFor`, `coverBonus`), `state.ts`
(`forAttacker`, `budgetSpent`).
Types: `TurnChoice.Use(action, target)`; frame `AttackRoll(attacker, target, action)`; `class AttackOutcome`
(sealed `Miss`, `Hit(critical)`); event `RollReported(actor, against, natural, total, target, success)`.
Depends: D15 (reach uses positions), D11.
Oracle: `runAttackRoll` through TS `settle` with scripted d20s: goblin vs each pregen and back, at each cover.
Edge cases: natural 1 misses even if the total hits; natural 20 hits and crits whatever the AC; exactly AC hits;
ranged attack with a foe adjacent → Disadvantage; target prone: Advantage within 5 ft, Disadvantage beyond;
attacker blinded/poisoned/restrained; unseen target; long range; total cover gives no option at all; both
edges cancel however many of each.
Owed from D10: a d20 face type, read by `RollReported.natural`, `D20Roll.natural` (D2), `DeathSave.of` (D3) and
`DeathSaveRolled.counts` (D10), which take an `Int` checked to 1..20 until then.

Deviations (D16a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d16a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d16a.py`, outputs `mutate-dnd-d16a-*.out`):
- Split, as agreed with the coordinator: D16a is targeting on known actions, the `AttackRoll` frame and what it
  reports; D16b is the turn's `Use(action, target)` choice, its cost and what follows a hit up to D17.
- What the oracle shows (TS `attackRoll` run directly on fights set up by hand, scripted d20s with the count drawn,
  and seeds `attack-0` to `attack-5`): the goblin at each pregen and each pregen's weapons and spells at the goblin;
  natural 1 and 20 against a made-up Armor Class of 30 and the Avatar of Death's +30; Exhaustion; cover of each kind and
  creatures between; a foe beside a ranged attacker (in or out of the order, down, Incapacitated, Prone, an ally); long
  range; every condition on either side; Frightened sources in sight, dead, behind a wall or three-quarters cover,
  without a square, itself, absent, for attacks and for checks in a fight; Grappled by the target among others; edges
  cancelling; the re-aim at a downed target; creatures with no square; Improved Critical and made-up subclasses
  widening it; gear stowed. The plain path's result is one `rollReported`, then `applyHit` on a hit and nothing on a
  miss.
- Built:
  - `action.Attack` gains `range: Attack.Range(feet, normal?)`: 5 feet at least, a long range only past its normal
    one, melee out to 10 feet (TS `meleeReach`; no shipped weapon needs the `reach` flag apart from that). A character's
    comes from its weapon (`Weapon.Attack`'s range and normal range) or spell (`Spell.range`, new, 5 for a touch); a
    stat block's from its printed range. No srd52 monster prints a `normalRange`, so a goblin's shortbow reaches 80 feet
    with no long range. Targeting's `side` and `creatures` are not modelled: every attack modelled targets one enemy.
  - `Rulebook.of(pregens, armour, weapons, shields, monsters)`: typed weapons and shields in place of the `held` ids,
    so a character actor's `Character` is built in a fight from the gear at hand (`system/Statistics.kt`: what is
    carried less one copy for each item stowed, written once, also for the armour worn); `knownActions`,
    `armorClass` and `criticalFrom` read a character's or a stat block's.
  - `DndFrame.AttackRoll(attacker, action, target)` and `attackRoll`: no fight, or a downed or dead attacker, does
    nothing; a downed target is passed over for the attacker's first foe still standing in the Initiative order
    (TS `aimAt`), and with none no attack is made. So Advantage and the automatic Critical Hit on an Unconscious target
    reach only one with the condition above 0 Hit Points. Edges: Invisible attacker, Blinded, Paralyzed, Petrified,
    Restrained, Stunned or Unconscious target, Prone target within 5 feet give Advantage; a ranged attack with a foe in
    the order beside the attacker that is neither down nor Incapacitated, past the normal range, a Prone target beyond
    5 feet, Grappled by anyone but the target, Poisoned, Prone or Restrained attacker, Frightened in sight, Blinded
    attacker and Invisible target give Disadvantage. Total: d20, the attack's bonus, 2 less for each level of
    Exhaustion (a stat block's flat bonus too). Armor Class plus cover (`coverAgainst`: the ground's, half from each
    living creature between, the attacker and target left out; melee too). A natural 1 misses; a d20 at or above the
    attacker's critical range hits as a Critical Hit; a hit from within 5 feet on a Paralyzed or Unconscious target is
    one too, whatever the weapon.
  - `frightenedInSight` (`system/Sight.kt`) replaces "any Frightened" in the ability check too (D13's owed "source in
    sight in a fight"). TS's "a fear from the creature itself always counts" is not written: in Kotlin the creature's
    own square never has Total Cover from itself, so the clause changes nothing (the mutant that drops it is
    equivalent, and the clause went).
  - `RollReported(actor, natural, total, against)`, `against` being `Check(dc)` or `Attack(target, armorClass,
    outcome)`, with `AttackOutcome` (`Miss`, `Hit(critical)`) in `state`. Deliberate difference: TS's report carries
    `success` and leaves `critical` to the hit's payload; here the outcome is on the report, so what follows (D16b)
    reads it from the log. `label` is the UI's.
  - D10's owed d20 face type: `dice.D20Face` (1 to 20, ordered, `ONE` and `TWENTY`), read by `D20Roll.natural` and
    `rolls`, `DeathSave.of`, `DeathSaveRolled.counts` and `RollReported.natural`. `health` and `feature` now read
    `dice`.
  - Improved Critical (owed since D9a/D13): `Passive.CriticalRange(from)`, `Subclass(grants by level)` and
    `CharacterBuild.Answer.Subclass`; a subclass grants its features up to its own class's level, in the order listed,
    after the feats'. The fighter pregen fixture answers Champion at level 3. The critical range is the lowest of any
    (TS applies it to every attack, not weapons alone, as here). Remarkable Athlete, granted beside it, is not modelled:
    its Initiative Advantage and Athletics Advantage are owed (below).
- Decided: Armor Class stays an `Int` (D6/D8 left it to here). It has no bound to guard (a made-up AC of any whole
  number plays in TS), is only added to and compared, and `Dc` (1 or more) is the wrong type for it.
- Kept as TS: a creature with no square stands 0 feet from everyone (TS `distanceFeet` of a missing square), so it is
  beside every foe and every foe is beside it; cover with either end missing is none.
- Deliberate differences: the wizard's Shield reaction to a hit (TS asks it) is not offered, Shield being D21's; the
  fighter's and rogue's weapon mastery on a miss (`masteryMiss`) is D19's.
- Tests: 152 new, 143 in fifteen new classes (`AttackRoll*Test` nine, `FrightenedInSightTest`, `CriticalRangeTest`,
  `CharacterBuildSubclassTest`, `CharacterAttackRangeTest`, `AttackRangeTest`, `D20FaceTest`) and nine in
  `RollReportedTest`, `RulebookTest` and `SpellTest`, on fixtures `anArena`, `thePlayer`, `aGoblin`, `anAlly`, `given`
  and the ironclad. Earlier slices' files changed for the new types: the d20 face in D2/D3/D10/D13/D14 tests, `Attack`'s
  range in D8's monster fixtures, the rulebook's gear in `RunFixture`, `RulebookTest` and `InitiativeTest`.
- Mutation: 90 mutants against D16a's own test classes, the control (D4's Story share) surviving and all 89 others
  killed; one more (the self-fear clause above) was equivalent and its code removed. Every new test kills at least one.

Owed by later slices (from D16a):
- D16b: the turn's attack choice over targets in reach or range (Total Cover gives none), the action cost from the
  budget (`canAfford`, D8/D12), handing a hit on, the check of whether the fight is over after an attack (D14b), and
  Heroic Inspiration's reroll of the player's missed attack (TS offers it as a decision after the report).
- D19: weapon mastery on a hit or miss. D21: Shield and other reactions to a hit, attack modifiers from effects (Bless,
  Guiding Bolt's Advantage), `meleeAc` bonuses. The sight slice: light, darkness, Darkvision, Blindsight and Truesight
  (until then "unseen" is only Blinded and Invisible). Remarkable Athlete's Initiative and Athletics Advantage: the slice
  that plays level 3 in a run (D25) or the check pipeline's Advantage modifiers, whichever comes first.

Deviations (D16b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d16b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d16b.py`, outputs `mutate-dnd-d16b-*.out`):
- What the oracle shows (TS `nextDecision` on fights set up by hand and on the roadside fight, `takeAction` with an
  attack answer and every frame it gives run in turn, and the Heroic Inspiration question with each answer):
  - The turn offers, before Move and the end of the turn, each action the creature can afford at each foe in the
    order still standing, in reach or range, not behind Total Cover and not one that has it Charmed: action by
    action in the order known, foe by foe, as `<action>|<target>` labelled with the target's Hit Points (the party) or
    wounds (a foe). An Incapacitated creature is offered only the end of its turn; one with its action spent, no attack.
  - An attack spends the action (`budgetSpent`), then queues `attackRoll`, `checkCombatEnd` and `afterAction`. A hit
    queues `applyHit` (D17); a miss with nothing that answers it queues nothing.
  - The player missing while holding Heroic Inspiration is asked `dnd5.5e:inspiration:player` after the report:
    reroll (`inspirationSpent`, then the attack again, at the creature the attack went to) or keep the miss
    (nothing). No other creature is asked. The policy rerolls. It is a decision of the turn, not S11's `ask`.
- Built: `TurnChoice.Use(action, target, looks)` with `Looks` (`HitPoints`, `Hurt(Wounds)`: D3's `Wounds` gets its
  reader); `KnownAction.Cost` (`Action`, `ActionAndSpellSlot`; owed by D8), a levelled spell costing a slot;
  `Spell.isCantrip`; the offer (`system/Attacking.kt`); `TakeAction(Use)` spending the action and running the attack
  and the fight-over check (owed by D14b); `MissedAttack` resume, frames `Reroll` and `KeepTheMiss`, event
  `InspirationSpent`.
- Deliberate differences and choices:
  - Labels name the action by its key and the target by its id (`weapon:srd52:item/longsword: goblin (unhurt)`), as
    D14a named creatures: names are the UI's.
  - Not offered until their slices: a levelled spell attack, which spends a slot (Guiding Bolt, Acid Arrow; D21a with
    casting from slots, the `castLeveled`/`slotSpent` marks and upcasting), and a throw, whose weapon lands where it
    was thrown (`throwWeapon`, picking up, D18). The once-a-turn marks TS writes for features that wait on them
    (`castAction` for phb:feature/bard-college-of-valor-battle-magic, `light:` for the Light property's extra attack) come with those features.
  - `afterAction` is D17's (what keeps a creature acting and ends a turn with nothing left); the turn is simply asked
    again here. The hit is handed on through the report's outcome, which D17's `ApplyHit` reads; no frame is queued
    for it yet. Weapon mastery after a hit or miss (`masteryHit`, `masteryMiss`) is D19's.
  - The policy still ends a creature's turn when it may: choosing an attack and its target is the tactics' (D20), so
    a monster attacks only once D20 lands. Second Wind, tactics (Dash, Dodge, Disengage, Study, Grapple, Shove,
    Ready, Hide, Escape) and the fog of war's known foes are their slices'.
- Earlier slices' tests changed for the attacks now offered: D14's `TurnDecisionTest` (creatures with no square stand
  0 feet apart, so they may attack) and D15's `MovingTurnTest` (the roadside fighter may shoot both goblins), each
  with the oracle's options.
- Tests: 41 new in `AttackChoiceTest` (24), `AttackTurnTest` (7), `InspirationRerollTest` (9) and
  `InspirationSpentTest` (1), plus the six updated above.
- Mutation: 53 mutants, the control (D4's Story share) surviving and all 52 others killed by D16b's own new test
  classes; one survived the first run (allies offered as targets) and `an ally beside the fighter is no target` killed
  it. Every new test kills at least one; one that killed nothing (inspiration spent leaving another creature) went.

Owed by later slices (from D16b):
- D17: `ApplyHit` after a hit (reading the report's outcome), `afterAction`, multiattack follow-ups. D18: throws and
  picking up. D19: mastery. D20: the policy choosing attacks and targets. D21a: levelled spell attacks with their
  slots.

**D17. Dealing damage, dropping to 0, and the after-action.** Size M.
Scope: rolling a hit's damage (critical doubles dice), the order a creature's defences apply, the difficulty's
share for the party, the damaged event, downed vs defeated, the Concentration save, multiattack follow-ups, and
ending the turn when nothing more can be done.
TS: `combat/attack/hit.ts` (`runApplyHit`, `landHit` plain path), `combat/effects/damage.ts` (`dealEvents`,
`damageEvents`, `scaledForParty`, `takenEvents` plain path), `combat/effects/zero-hp.ts` (plain path),
`combat/effects/concentration.ts`, `combat/attack/concentration.ts`, `stats/resistances.ts` (`damageResponses`
from stat block and effects), `combat/effects/multiattack.ts`, `combat/actions.ts` (`runUseAction`),
`combat/turn.ts` (`runAfterAction`), `index.ts` (`afterAction`, `keepsActing`).
Types: frames `ApplyHit`, `ConcentrationSave`, `UseAction`, `AfterAction`; events use D10's `Damaged`; narrative
`ActorDowned`, `ActorDefeated`; `class Hit(amount, type)`.
Depends: D16.
Oracle: `dealEvents` with scripted dice for resisted/vulnerable/immune targets at each difficulty; a full scripted
round goblin vs fighter; the two shipped encounters played with a fixed script to the end.
Edge cases: an enemy at 0 is defeated, a party member is downed; massive damage (remaining >= max hp) kills
outright; Story difficulty: `max(1, round(x/3))` and only for the party; Concentration DC `max(10, half)` capped 30;
two damage parts with different types resisted separately; the turn ends by itself when no action is affordable
and no square reachable.
After D17 the two shipped encounters can be fought by plain attackers. That is the first thing worth showing.

Deviations (D17a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d17a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d17a.py`, outputs `mutate-dnd-d17a-*.out`):
- Split: D17a is a hit dealt (`ApplyHit`); D17b is what follows the action (`afterAction`, ending a turn with nothing
  left, multiattack's further attacks, and the shipped encounters played to their end); Sneak Attack is D24b's, the
  rogue's class features.
- What the oracle shows (TS `applyHit` run on fights set up by hand with scripted and seeded dice, made-up stat
  blocks for defences and parts through the content, the attack roll's hit payload, and the shipped fights' start):
  - A hit rolls each part's dice, all of them twice over on a Critical Hit. A stat block's `extraDamage` "when
    advantage" (the goblin warrior's 1d4) is rolled first, only when the roll kept Advantage, and added to the first
    part. Savage Attacker (the fighter's Soldier feat, the rogue's Versatile feat) marks `savage-attacker` once a turn
    and rolls a weapon's first part twice, keeping the higher; it is spent on an Unarmed Strike too (no longer: see
    #261 N2, Savage Attacker skips the Unarmed Strike), and never on a spell. Each part counts at least 0; parts of one type are added and dealt once, type by type in the order listed.
  - Each type meets the target's defences (D3's `DamageResponse`; Petrified adds Resistance to all), absorbed damage
    heals up to the maximum unless the creature can't heal, then a party member takes the share (`max(1,
    round(x * share))`), then `damaged(amount, critical, massive)`. An enemy dropping from above 0 is
    `actorDefeated`; a party member dropping is `actorDowned`, or `actorDefeated` with `massive` when what is left over
    past Temporary Hit Points and Hit Points is at least its maximum (reckoned per type, after the share).
  - `applyHit` queues `checkCombatEnd` (and `masteryHit`, D19); after a fight has ended a later check does nothing.
- Merged `origin/claude/kotlin-dnd` (engine slices 18 to 21): `domain/run`'s turn settles on `PartyDefeated` only, and
  its fold of narrative events (`Game`) treats `ActorDowned` as changing nothing, as it does `PartyDefeated`.
- Built: the kernel's `NarrativeEvent.ActorDowned(actor)` (owner's exception, its first emitter), folded as changing
  nothing in `domain/run`'s `Game` like `PartyDefeated`, with `ActorDownedTest` in the kernel, `GameSystemEventsTest`
  told it too, and the story test fixture's fold; `DndFrame.ApplyHit(attacker, action, target, critical, edge)`, queued
  by the attack roll on a hit at whoever the attack went to with the edge it kept (D16b had left the hit on the report
  alone; the extra die needs the edge, so a frame carries it); `system/Hit.kt` (`hit`, `dealt`); `Monster`'s
  `damageResponse` and `advantageDamage` (a stat block's printed resistance, vulnerability, immunity and absorb
  passives, and its `extraDamage` "when advantage"); `DamageResponse.None` and `resistingAll`; `Passive.SavageAttacker`;
  the character's damage `Numbers` (`Actor.numbers`), a stopgap reading the build's abilities and proficiency with no
  class scaling (D5/D9a still owe a full one, with Second Wind); `Actor.maxHp` and `damageResponse`.
- Deliberate differences and choices:
  - A spell attack is told from a weapon attack by its `Cast` id (only weapons and spells make a character's attacks).
  - The fight's own share is carried as an outcome, agreed with the coordinator: `CombatStarted` and `Combat` hold a
    `PartyShare?` (`difficulty.PartyShare`, a fraction above 0; null for the difficulty's), kept as turns pass,
    creatures move and take damage, and a party member's damage is `max(1, round(x * share))` with JavaScript's
    rounding (a half goes up: `floor(x * share + 0.5)`), the party only. `Difficulty` now holds its share (1/3, 1, 3/2)
    and `partyShare` reads it; D3's whole-number forms give way to the same rounding. Known divergence of fight start:
    TS weighs the share as a fight starts (`worth.ts` `damageToPartyFor`, from `makeJudge(...).pressure`, the tactics'
    threat model) and lowers it in every shipped fight for every pregen and difficulty (roadside: fighter
    0.15/0.6/0.75 on Story/Normal/Hard, rogue 0.059/0.236/0.295); Kotlin's fight start leaves it null, the
    difficulty's base, until D20 ports the judge. D17b's replay of the shipped encounters injects TS's starting share.
  - Not played on a hit, each with its slice: Sneak Attack and the rogue's other extra dice (D24b), weapon mastery
    (`masteryHit`, D19), riders such as Ray of Frost's speed and Guiding Bolt's Advantage (D21), Concentration saves
    (no effect needs Concentration yet; D21, with `concentrationDc` as a `Dc`), and everything TS's `landHit` and
    `dealEvents` check that no modelled creature has (Undead Fortitude, Relentless Endurance, Warding Bond, reactions
    to damage).
  - The rogue fixture now answers its Versatile feat, Savage Attacker, which the earlier fixture left out as reading
    nothing; the build's passives list it first for the fighter, from its background.
- Tests: 82 new in `HitDamageTest` (17), `HitDroppingTest` (17), `HitShareTest` (11), `HitDefencesTest` (9),
  `HitHandedOnTest` (7), `HitPartsTest` (9), `HitSeededTest` (2), `PartyShareTest` (6) and `CombatTest` (3 on the
  share), and `ActorDownedTest` (2) in the kernel. D16b's
  `AttackTurnTest` and `InspirationRerollTest`, and D9a's and D16a's passive lists, now expect the hit dealt and Savage
  Attacker.
- Mutation: 56 mutants against D17a's own test classes (12 on the share), the control (D15's run-up) surviving; 54
  killed and one equivalent: Savage Attacker on every part of an attack, since no character attack modelled has more than one part.
  Two more in the kernel and the run's fold (an `ActorDowned` alike for any actor; being told one clearing the stack),
  both killed by `ActorDownedTest` and `GameSystemEventsTest`. Every new test kills at least one.

Owed by later slices (from D17a):
- D20: the fight's own damage share weighed as it starts (`worth.ts` `damageToPartyFor`, from
  `makeJudge(...).pressure`), written into `CombatStarted.partyShare` where Kotlin's fight start now writes null. D17b: `afterAction`, multiattack. D24b: Sneak Attack. D19: mastery. D21: riders,
  Concentration.

Deviations (D17b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d17b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d17b.py`, outputs `mutate-dnd-d17b-*.out`). The fight's own
share of the party's damage is not D17b's work: it was carried from D17a's follow-up (`11c30fbf`, recorded under D17a),
and D17b's replays read it as it is:
- What the oracle shows (TS `takeAction` with one attack chosen for the Xorn, the Guard Captain, the Apparatus of the
  Crab, a goblin and the fighter; `afterAction` on fights set up by hand; and both shipped encounters played to their
  end by a fixed script):
  - One attack chosen spends the action and queues every attack its stat block's Multiattack makes, all at the
    creature chosen (the routine its sentence prints for that attack, else its count of it; a character's one), then
    `checkCombatEnd`, then `afterAction`.
  - `afterAction` lets the turn go on while the creature is up and not Incapacitated and can afford something (an
    action left and something costing one) or move; otherwise the turn of whoever's turn it is ends (once the fight is
    over, ending a turn does nothing).
- Built:
  - `DndFrame.AfterAction(actor)`; `Actor.routineOf` (D8's `Stats.routines` and `multiattack` get their reader).
  - `ShippedFightReplayTest`: the roadside fight on Normal and Story and the rearguard on Normal and Hard, played by a
    fixed script with the cleric pregen (the first attack at a foe on offer, else a Death Saving Throw, else the end of
    the turn), each starting on seed start-0 with TS's weighed share injected into the fight and playing on its own
    seed; every roll, damage, defeat, turn and the end of the fight equal TS's, line for line (`ShippedFightReplays.kt`,
    the oracle's logs). The cleric is the pregen whose turns no unported rule touches: the fighter's and the rogue's
    hits set off weapon mastery (TS `masteryHit`: the longsword's Sap gives the goblin Disadvantage on its next attack,
    the shortbow's Vex the fighter Advantage on its next, so their dice part from TS's at the first hit; D19), the
    rogue's Sneak Attack is D24b's, and the wizard's Shield is a reaction. The fighter replays with D19.
- Deliberate differences and choices:
  - A turn TS keeps open by what Kotlin does not model yet ends in Kotlin: the fighter's Second Wind and the cleric's
    Healing Word (Bonus Action features and spells), the goblins' Nimble Escape (`bonusTactics`, D18), and Bonus
    Action attacks (`keepsActing`, two-weapon fighting). The replays answer TS's extra turn decisions with the end of
    the turn, which gives the same events.
  - A levelled spell costing a slot counts as nothing to afford (slots are D21a's); every creature that knows one
    knows something costing only an action too.
  - Extra Attack (a character's several attacks from level 5) is not played: a character makes one.
  - A Multiattack's other actions (TS `multiattackUses`, queued as `useAction` after the attacks) wait for the first
    stat block whose actions are not all attacks: every one modelled is.
  - The Concentration save stays owed to D21: no effect needs Concentration yet.
- The stopgap character `Numbers` of D17a reads the build's abilities and proficiency and the class levels, and gives
  no class scaling (`scaling` is always null). Its readers still to come: Sneak Attack's `sneakAttackD6` (D24b), Second
  Wind's `secondWind` uses and its fighter level, Action Surge's and Channel Divinity's uses (the slice that plays
  feature actions), Divine Spark's `divineSpark` dice (D24, the cleric), Arcane Recovery's wizard level (D23 with
  rests), the `mod:<ability>` keys (Sear Undead), and companions' `spellDc` and `spellLevel` (D26). Each needs the
  class's scaling table, which `CharacterClass` does not hold yet; D24 brings class grants and scaling with the
  classes' own features.
- Tests: 23 new in `AfterActionTest` (11), `MultiattackTurnTest` (8) and `ShippedFightReplayTest` (4); D16b's
  `AttackTurnTest` now expects the after-action queued.
- Mutation: 13 mutants against D17b's own test classes (`AfterActionTest`, `MultiattackTurnTest`,
  `ShippedFightReplayTest`, `AttackTurnTest`), the control (D15's run-up) surviving; all 12 others killed, one after a
  new test (a giant fly, with no action to take, ends its turn with its action left). A guard for an after-action
  outside a fight went: the end of a turn already does nothing then, so it was equivalent.

Owed by later slices (from D17b):
- D24b: Sneak Attack, with class grants and scaling (D24). D19: the fighter's replays, once mastery is played. D18:
  Nimble Escape and the other bonus tactics keeping a turn open; Bonus Action attacks.
  D21: Concentration saves. The feature-actions slice: Second Wind and Healing Word keeping a turn open. Extra Attack:
  the level-up slice (D25).

**D18. Opportunity attacks and the common actions.** Size M.
Scope: leaving a foe's reach provokes; Dash, Disengage, Dodge, Help, Hide (the plain DC 15 form), Stabilise,
Stand up; picking up and the Flee choice with its escape.
TS: `combat/movement.ts` (`provokers`, `opportunity`), `actions/options.ts` (`tacticOptions`, `withTactics`),
`actions/run.ts` (`runTactic` for these), `actions/ids.ts`, `actions/hide.ts`, `actions/common.ts`, `tactics.ts`
(`dodging`, `hasTactic`, `bonusDashFeet`), `legendary.ts` (`runFlee`, `fleeOptions`).
Types: `enum Tactic`; `TurnChoice.Tactic(…)`, `TurnChoice.Flee`; `ActiveEffect.what` gains `Tactic`; frames
`Escape`; events reuse.
Depends: D17.
Oracle: `tacticOptions` for player vs monster vs companion; each tactic through `settle`; `provokers` on paths.
Edge cases: Disengage stops provoking; a reaction already spent; monsters get the reduced set; Dodge gives
attackers Disadvantage only while the dodger can see them and is not incapacitated; fleeing provokes from each foe
in reach, then ends the encounter as fled.

Deviations (D18a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d18a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d18a.py`, outputs `mutate-dnd-d18a-a.out` to `-d.out`):
- Split: D18a is leaving a foe's reach (Opportunity Attacks on a walk), the tactics that roll nothing (Dash, Disengage,
  Dodge, with the action and as a stat block's Bonus Action), standing up, effects lasting until the caster's next
  turn, and the Flee choice with its escape. D18b is Help (and Stabilise), Hide (DC 15, Nimble Escape's Bonus Action
  Hide, the reveal on attacking, no Opportunity Attack against the hidden), and throws landing on the ground with
  picking them up (owed by D16b).
- What the oracle shows (TS `nextDecision` with `withTactics` on fights set up by hand, `takeAction` with each tactic,
  `move`, `finishMove`, `escape`, `afterAction`, `attackRoll` at a dodger, the fold of `turnAdvanced`, `moveSquares`'
  paths, and flees and walks played out on scripted dice):
  - The turn lists its attacks, Move, the tactics, Flee, then the end of the turn. The tactics: Stand up while Prone
    with half its speed (rounded up to the square) left, or with no square; then each tactic its Bonus Action allows,
    in the order Dash, Disengage, Dodge whatever order the stat block names them in (Dash while it can move and is not
    Grappled or Restrained, Disengage and Dodge unless already marked); then with its action, Dash (as above) and
    Dodge; and for the player alone Disengage (TS's `full` gate: every other creature is played by the tactics, which
    never take it). Nothing for a creature down or Incapacitated. Flee is the player's alone, where the story lets the
    party run, counting the foes that have it in reach ("Flee the fight (1 opportunity attack)").
  - A tactic spends its part of the turn and marks the creature (`tactic`, until the caster's next turn) under the
    option's id; a Dodge with the action then queues `checkCombatEnd` and `afterAction`, the others nothing. Standing
    up removes Prone and spends half the speed where it stands (nothing with no square). Each Dash adds the speed again.
  - Attacks at a creature marked Dodge have Disadvantage while it is neither Grappled, Restrained nor Incapacitated
    and has a speed; there is no check of whether it sees the attacker.
  - A walk provokes each foe, in the order, whose reach some step of the walk's path leaves (the path is the cheapest
    one `moveSquares` finds, which may keep out of a reach): the foe spends its Reaction and attacks with the first
    action it knows that is not a spell and reaches 10 feet or less, of those whose reach is left. None once the mover
    is marked Disengage or is Invisible, and none from a foe down, Incapacitated, Blinded, with no Reaction or with no
    square. Then `finishMove` moves it unless it is down or dead (also dead of Exhaustion), the fight is over, or it has
    no movement left for a walk that costs some; then `checkCombatEnd`.
  - Fleeing spends the Reaction of each foe with the player in reach (one with no square: every foe with a square) and
    queues their attacks, `checkCombatEnd`, then `escape`: the fight ends as fled, or with the player down its turn
    ends; after the fight, nothing.
  - After an action the turn also goes on while the creature has its Bonus Action and a stat block's Bonus Action
    tactic, whether or not one is on offer (the goblins' Nimble Escape).
  - As a turn starts, an effect lasting until its caster's next turn ends when the caster is the one whose turn it is,
    or its place in the order was passed over (dead or Stable), or, as a round begins, it has no place in the order.
- Built: `action.Tactic` (`Dash`, `Disengage`, `Dodge`); `ActiveEffect.lasts` (`UntilCastersNextTurn`, `UntilEnded`)
  and `What.Took(tactic)`, the fold ending them (`DndState.advanced`); `Actor.took`; `Monster.bonusTactics` (the
  goblin warrior's Nimble Escape gives `Disengage`; Hide is D18b's); `TurnChoice` `StandUp`, `Dash`, `Disengage`,
  `Dodge` (each with a `Spending`), `Flee`; frames `FinishMove` and `Escape`; `system/Tactics.kt` (the offer, standing
  up, taking a tactic, `dodging`), `system/OpportunityAttacks.kt` (provokers on a walk and on fleeing), `fled`;
  `Move` now queues the attacks, `FinishMove` and `checkCombatEnd`; the attack roll reads `dodging`; `keepsActing`
  reads the Bonus Action tactics; `feetLeft` adds each Dash.
- Deliberate differences and choices:
  - No S11 `ask`: every Opportunity Attack is made unasked, the player's too, as TS makes them; a player's miss with
    Heroic Inspiration still asks its reroll in the middle of the walk.
  - Not offered yet, though TS offers them (filtered from the oracle's lists in every test): the player's Study of each
    foe, Grapple and Shove of a foe beside it, Ready of each melee action, and Second Wind; Help and Hide where they
    apply (D18b); escaping a grapple (D19).
  - A character's Bonus Action tactics (Cunning Action, rogue 2) are not read: every pregen is level 1, and
    `bonusTactics` reads only a stat block until D24 brings class features. Dash's extra feet (`dashBonus`, a half
    Bonus Action Dash) come with the content that has them.
  - Not played on a walk, each with its slice: Sentinel, phb:feat/war-caster's spell, xanathars-guide:feature/fighter-cavalier-vigilant-defender, phb:feat/polearm-master's
    entering reach, sword-coast-guide:feature/rogue-swashbuckler-fancy-footwork, xanathars-guide:feature/fighter-cavalier-hold-the-line, mounts and dragging, height, light and Blindsight (a Blinded foe
    never sees the mover; no light is modelled, so `seeing` never says none), `noOpportunityAttacks` and `unprovoking`,
    the hidden mover (D18b), and the wizard's Shield sparing its Unarmed Strike (D18b, once its dagger can be thrown
    away). TS's `afterMove` frame (nothing on the plain path) and `tacticEnds` (nothing modelled ends as a creature
    acts) are not queued. Dodge's Advantage on Dexterity saves waits for saves (D21).
  - The plan's edge case "Dodge only while the dodger can see them" is not TS's rule: TS's `dodging` checks no sight,
    and Kotlin follows TS.
  - The turn's id is TS's, so standing up with no square leaves it unchanged, as in TS. The run only checks an answer
    against the decision waiting now (`Stepping.refusal`), so a repeated id is harmless.
  - Bonus Action attacks keeping a turn open, which D17b handed to D18, go to D19 with `bonus-attacks.ts` (the Light
    and Nick off-hand attack): no level 1 pregen can make one (the oracle's turns offer no `tactic:offhand`).
- Earlier slices' tests changed: the turn's options now hold the tactics in D14's `TurnDecisionTest` (2), D16b's
  `AttackChoiceTest` (22, one renamed) and D15's `MovingTurnTest` (6, three renamed; the move now queues
  `FinishMove`); `ChooseCharacterTest` names the two new frames; stat blocks made in tests name their Bonus Action
  tactics and effects their duration; D17b's `AfterActionTest` shares `ACTION_SPENT`.
- Tests: 127 new in `TacticChoiceTest` (12), `BonusTacticChoiceTest` (4), `StandUpTest` (10), `TacticTakenTest` (8),
  `DodgingTest` (11), `OpportunityAttackTest` (17), `OpportunityAttackerTest` (7), `FinishMoveTest` (8),
  `FleeChoiceTest` (14), `FleeTest` (9), `OpportunityAttackPlayedTest` (8), `AfterTacticsTest` (9) and
  `EffectsLastingTest` (10).
- Mutation: 79 mutants against D18a's own test classes, the control (D15's run-up) surviving; 76 killed and two
  equivalent: letting a spell be an Opportunity Attack (no modelled spell attack reaches 10 feet or less) and counting
  one place more as passed over (the extra place is the one whose turn starts, whose marks end anyway). Every new test
  kills at least one; a goblin dashing (as the fighter's Dash) and a goblin at 0 finishing no walk (as the fighter
  down) went, and the shortbow goblin's walk now leaves the shortbow's range.

Owed by later slices (from D18a):
- D18b: Help and Stabilise, Hide (with Nimble Escape's Bonus Action Hide, the reveal and no Opportunity Attack against
  the hidden), throws and picking up, the wizard's Shield sparing its Unarmed Strike. D19: Grapple, Shove, escaping a
  grapple, Bonus Action attacks keeping a turn open. D20: the policy taking tactics (standing up first, a Dash toward a
  foe, Dodge, fleeing). D21: Dodge's Advantage on Dexterity saves. D24: characters' Bonus Action tactics (Cunning
  Action). D27: Study and Search. The reactions slice: Ready, asking the player before its Opportunity Attack (S11),
  Sentinel, phb:feat/war-caster, phb:feat/polearm-master and the other reactions to movement.

Deviations (D18b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d18b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d18b.py`, outputs `mutate-dnd-d18b-a.out` to `-c.out`):
- What the oracle shows (TS `nextDecision` on fights set up by hand, with Study, Grapple, Shove, Ready, Search, escapes
  and Second Wind filtered and listed apart; `takeAction` with Hide, Help, stabilising, throwing and picking up;
  `attackRoll` from hiding and at a helped creature; `throwWeapon`; the fold of `weaponThrown`, `itemPickedUp` and
  `combatEnded`; a throw played out):
  - Hide (the plain DC 15 form) is offered to a creature not already hidden when each foe still standing is Blinded or
    sees it only from behind at least Three-Quarters Cover (no foe standing: always): the player with its action after
    Disengage, a goblin with Nimble Escape's Bonus Action after its Disengage. It spends that part of the turn, then a
    Stealth check (a monster's is its ability's modifier, less 2 a level of Exhaustion); a success adds Invisible and
    the hidden mark, both under `tactic:hide` and lasting until ended; then `checkCombatEnd` and `afterAction` either
    way. A hidden creature provokes no Opportunity Attack, and its attack roll ends `tactic:hide`'s effects once
    reported, hit or miss, after any Help it spends.
  - Help is the player's: with an ally still standing, each foe still standing within 5 feet ("Help an ally attack
    goblin"), then each ally standing within 5 feet ("Help ally with a check"). Anyone with its action may make a
    dying ally within 5 feet Stable ("Stabilize ally (Medicine, DC 10)", after Dodge); all three are `tactic:help|<id>`.
    Help on a foe gives Advantage on the next attack against it, by anyone, until the helper's next turn; every such
    effect ends after that roll (two helps, two endings). Help on an ally gives Advantage on its checks; its next check
    ends the help. Stabilising is a Wisdom (Medicine) check against DC 10, `stabilized` on a success. Each then queues
    `checkCombatEnd` and `afterAction`. A miss that asks the player whether to reroll with Heroic Inspiration spends
    neither a Help nor the hiding.
  - A throw is offered as an attack after the weapon's swing. Taking it spends the action and queues the roll, then
    `throwWeapon`, then `checkCombatEnd` and `afterAction`. `throwWeapon` lets the weapon go (only one still at hand,
    not stowed) onto the target's square, else the thrower's, else 0,0. Once a turn, for free, a creature (monsters
    too) may pick up a weapon lying within 5 feet (`pickUp|<place>`, after its attacks, before Move); it goes to hand
    and marks the turn `pickedUp`. As the fight ends, what lies about goes back to whoever threw it.
- Built: `Tactic.Hide` (the goblin warrior's Nimble Escape now gives `Disengage` and `Hide`); `Modifier`
  `OpenToTheNextAttack` and `AdvantageOnChecks`; `Combat.dropped` (`Combat.Dropped`, kept as turns pass and creatures
  move); events `WeaponThrown` and `ItemPickedUp` (with its turn `MARK`), folded as above and on `CombatEnded`;
  `TurnChoice` `Hide`, `HelpAttack`, `HelpCheck`, `Stabilise`, `PickUp`; frame `ThrowWeapon`; `system/Hiding.kt`,
  `system/Helping.kt`, `system/PickingUp.kt`; the ability check (`rollCheck`) now made by any creature, a monster from
  its stat block, with Advantage from an effect, and `checkedInAFight` ending the Help it used; the attack roll's
  `spent` events; the offer of throws (D16b had left them out).
- Deliberate differences and choices:
  - Labels name the creature and the item by id, as D14a and D16b decided ("Pick up srd52:item/dagger").
  - A monster's check reads no skills: the stat blocks modelled print none (the goblin warrior's Stealth is its
    Dexterity), so `Monster` holds no skills until a stat block that prints them is played.
  - Not played: a character's Bonus Action Hide (Cunning Action, D24), phb:feat/skulker's and the Cloak of Elvenkind's edges,
    Naturally Stealthy (no pregen is a halfling), dmg:item/nature-s-mantle, light and darkness (`seeing` none, `lightAt`), the
    hidden mark's Stealth total (read only by Search, D27, and Supreme Sneak), heroes-of-faerun:feat/emerald-enclave-fledgling's swap, heroes-of-faerun:background/harper's ranges and
    riders, arcana-unleashed:feat/arcane-undertaker, Bonus Action Help, Returning weapons, phb:feature/fighter-eldritch-knight-war-bond's summoning, and the Light
    property's `light:` turn mark a throw or stab writes (with the Light property's extra attack, D19). The monsters'
    Search, which TS offers once a party member is hidden, is D27's.
  - The wizard with no dagger at hand makes an Opportunity Attack with its Unarmed Strike, where TS spares it for its
    Reaction's other use, Shield. Shield is a reaction these rules do not play yet; the reactions slice brings both.
- Earlier slices' tests changed: D16b's `AttackChoiceTest` (the wizard's throw, renamed; Hide behind Three-Quarters
  Cover; Help for the ally beside the fighter); `ChooseCharacterTest` and `ShippedFightReplayTest` name the new frame
  and events; every `Combat` built in tests holds its dropped weapons; `SrdMonsters` gives the goblin warrior Hide.
- Tests: 76 new in `HideChoiceTest` (12), `HideTakenTest` (9), `HiddenTest` (8), `HelpChoiceTest` (11),
  `HelpTakenTest` (7), `HelpedAttackTest` (7), `ThrowTest` (8), `PickUpTest` (7) and `ThrownWeaponsTest` (7), and
  one in `CombatTest` (dropped weapons in a fight's equality). Then 24 more, for D18a and D18b alike, putting the
  element that decides each any, all or first question first, in the middle and last: `MarksAmongOtherEffectsTest`
  (11: a Dodge, Disengage, hidden, Dash mark, an opening and a help for checks behind or between other effects),
  `HelpAmongAlliesTest` (5: the dying ally, and the one ally standing, among three), three foes in `HideChoiceTest`,
  a shortbow, scimitar and glaive in `OpportunityAttackerTest` (2), three weapons lying about in `PickUpTest` (2) and
  three goblins in `FleeChoiceTest` (1).
- Mutation: 64 mutants against D18b's own test classes (and `CombatTest`), the control (D15's run-up) surviving; all
  63 others killed. Two survived the first run and were killed by new tests (a hidden rogue at a helped goblin, for the
  order of the endings; a dagger 10 feet off, for the reach of picking up), and every new test kills at least one (a
  dagger 20 feet off went, as the 10-foot one's). Then 21 positional mutants (`mutate-dnd-d18b-positions.py`), each
  question asked of only its first or only its last element (the marks, the openings, the help for checks, the foes
  hidden from, a foe's actions and the foes in the order for Opportunity Attacks, the weapons lying about, the allies
  to stabilise and the friends that make Help worth it), the control surviving and all 20 others killed by the
  positional tests.

Owed by later slices (from D18b):
- D19: the Light property's extra attack and its `light:` mark. D20: the policy picking up for the party, hiding and
  stabilising as TS's tactics do. D24: Cunning Action's Bonus Action Hide. D27: Search, the hidden mark's Stealth total,
  light and darkness for hiding. The reactions slice: Shield, sparing the wizard's Unarmed Strike.

After review (D18b, review round; the other Mac's review of D13 to D18b, oracle `oracle-dnd-review.ts`/`.out`, mutants
`mutate-dnd-review.py` with `mut-review-d18b.json` and `-2.json`):
- Declining the Heroic Inspiration reroll ends the Help on the target, as TS's `inspiration` frame does on `keep`; it
  still does not give a hider away. D19a had already made keeping the miss spend the target's openings (with the
  attacker's next-attack effects); this round adds the review's case end to end: the helped goblin on 6,5, the inspired
  fighter on 5,5 with the longsword, d20s 2 and 3, the player declining.
- A thrown weapon lying where it landed stays there when a creature moves, when the turn passes and when someone is
  hurt (TS's reducers keep `combat.dropped` through `moved`, `turnAdvanced` and `damaged`); none of the three was
  tested.
- Tests: one in `HelpedAttackTest`, three in `ThrownWeaponsTest`.
- Mutation, against D18b's test classes (help, hiding, throwing, picking up, the reroll): 6 and a control, all 6
  killed, the review's two among them (keeping the miss spending nothing; moving dropping the weapons lying about).
  Two (the turn passing, the calm broken) survived the first run and were killed by the new tests.

After review (D13 to D18b, review round: fixtures, architecture and notes; the review's items 11 and 12 and its notes,
none of which changes what the rules do):
- Monster fixtures as shipped: the xorn is immune to poison and dashes with its Bonus Action (its Charge, as the srd52
  YAML's `bonusTactics: [dash]`); the Apparatus of the Crab is immune to poison and psychic damage, the Avatar of
  Death to necrotic and poison. No expected value read them; every test still passes.
- `docs/architecture.md`: the game core row names `claude/kotlin-dnd-rules` (D1 to D19b) beside `claude/kotlin-dnd`
  (D1 to D12); section 3.5 is as of D19b and draws `state -> action` (`Actor` and `ActiveEffect` read `Tactic`) and
  `state -> ability` (`DndEvent` reads `Ability`, since D19b's saves); `settings.gradle.kts` says so too. The
  generated parts and `docs/classes` are regenerated.
- Rule 5: `Difficulty.partyShare` had no reader in main code since the fight's own share came in (D17a); it went, and
  `DifficultyTest` reads the difficulty's `share`.
- Rule 3: `KnownAction.Id` answers `isSpell` and `thrownWeapon` with an exhaustive `when`, which Savage Attacker,
  Opportunity Attacks and throwing read instead of `!is Cast` and `filterIsInstance<Thrown>`. Mutation against the
  hit, Opportunity Attack, throw and turn tests: 4 and a control, all 4 killed.
- `DamageResponse.taken` has its KDoc back; `DndSystem`'s Dodge result is on one line.
- Rule 9: the two tests that tested two things are split (where to move answered with a square and with stay; edges
  cancelling and a paralyzed target hit critically, the first row new from the oracle: 10, total 15, a hit on one d20);
  the dash test asks for the farthest square, 60 feet, instead of a count of 322 squares (both the oracle's); the two
  `PartyShareTest` refusals name their expected null; "DC" is spelt out in a test name. `AttackChoiceTest` gives who
  may be attacked to a new `AttackTargetsTest` (8 tests), and `CombatTest` its sameness cases to `CombatSamenessTest`
  (14), so each file is under 300 lines.

**D19. Grapple, Shove and weapon mastery.** Size M.
Scope: the Unarmed Strike options (grapple, shove prone/away) with their save DC, escaping, and the eight weapon
masteries on a hit or miss.
TS: `actions/contests.ts` (`saveDc`, `betterSave`, `pushEvents`), `combat/grapple.ts`, `grid.ts` (`pushTo`),
`actions/mastery.ts` (`runMasteryHit`, `runMasteryMiss`), `tactics.ts` (`masteryOf`, `weaponOf`), `actions/
bonus-attacks.ts` (Light/Nick off-hand attack).
Types: frames `MasteryHit`, `MasteryMiss`; `Modifier`/`ActiveEffect` gain what Sap, Slow, Vex, Topple need.
Depends: D18, D6.
Oracle: each mastery through `settle` with a fighter pregen; `saveDc`; `pushTo` against walls.
Edge cases: Graze damage on a miss equals the ability modifier and can't be raised; Push needs Large or smaller;
Topple's save DC; Nick once per turn; a grappled creature's speed 0 and the grappler dragging (half speed).

Deviations (D19a as built, branch `claude/kotlin-dnd-rules-d13`; oracles `oracle-dnd-d19a.ts`/`.out` and
`oracle-dnd-d19a-replays.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d19a.py`,
outputs `mutate-dnd-d19a-a.out` to `-c.out`):
- Split: D19a is weapon mastery as the pregens play it (Sap, Vex, Nick), the effects on a creature's next attack and
  their durations, and the fighter's replays D17b owed. D19b: saving throws with Topple, and Slow, Graze, Push and
  Cleave. D19c: Grapple, Shove and escaping, dragging, and the Light and Nick off-hand attack (the Bonus Action attacks
  D18 handed on).
- What the oracle shows (TS `applyHit`, `masteryHit`, `attackRoll`, `inspiration` kept, the fold of `turnAdvanced`, and
  the shipped fights scripted to their end with the fighter):
  - A hit with a weapon the character mastered (by its `weaponMastery` answer; a throw is the weapon's too) queues
    `masteryHit` with the damage the hit dealt, before `checkCombatEnd`; an Unarmed Strike, a monster's attack or a
    weapon not mastered queue none.
  - Sap: a target still up gets Disadvantage on its next attack (`mastery:sap`, until the attacker's next turn), not
    while any creature's Sap is still on it. Vex: on a hit that dealt damage (a target dropped counts), the attacker
    gets Advantage on its next attack, until the end of its next turn, not while its own Vex is unused. Nick adds
    nothing to a hit.
  - An attack roll has Advantage or Disadvantage from these and ends each of them on the attacker, in the order they
    came, before the target's openings (D18b), hit or miss; not while the player is asked to reroll a miss. Keeping
    that miss ends them then, and the target's openings too (D18b had kept the miss as nothing: corrected here), though
    not the attacker's hiding.
  - An effect lasting until the end of its caster's next turn becomes, as that turn starts, one lasting until the end of
    the caster's turn, and ends as it ends; both also end when the caster's place is passed over.
  - The fighter's four replays (roadside on Normal and Story, rearguard on Normal and Hard, TS's weighed share
    injected) play line for line as TS's.
- Built: `Weapon.Mastery` (`Nick`, `Sap`, `Vex`) and `Weapon.mastery`; `CharacterBuild.Answer.WeaponMastery` and
  `masteredWeapons`; `Modifier` `AdvantageOnItsNextAttack` and `DisadvantageOnItsNextAttack`; `ActiveEffect.Lasts`
  `UntilCastersNextTurnEnds` and `UntilCastersTurnEnds`, folded as above; frame `MasteryHit`; `KeepTheMiss` now names
  its target; `system/Mastery.kt`; `FighterFightReplays.kt`, and `Replay` names its pregen.
- Deliberate differences and choices:
  - A miss queues no `masteryMiss`: on a miss only Graze does anything, and it is D19b's.
  - A weapon is mastered by its content id, where TS matches names (a magic weapon's base weapon, not modelled).
  - Tactical Master's choice of property and phb:feature/barbarian-path-of-the-world-tree-battering-roots' extra mastery are not played (no pregen has them).
  - Weapons whose mastery is not played yet (Cleave, Graze, Push, Slow, Topple) hold none in the test fixtures.
- Earlier slices' tests changed: D17a's `HitHandedOnTest` and D16b's `AttackTurnTest` expect the longsword's mastery;
  every weapon made in tests names its mastery; the pregen fixtures answer their weapon masteries;
  `ChooseCharacterTest` names the new frame; `ShippedFightReplayTest` plays either pregen.
- Tests: 44 new in `MasteryHitTest` (12), `MasteryQueuedTest` (9), `NextAttackTest` (12), `VexLastingTest` (6) and
  four fighter replays in `ShippedFightReplayTest`; the deciding effect sits first, after or between others where a
  question reads a creature's effects.
- Mutation: 39 mutants against D19a's own test classes, the control (D15's run-up) surviving and all 38 others killed;
  one keeping test that killed none went.

Owed by later slices (from D19a):
- D19b: saving throws, Topple, Slow, Graze (with `masteryMiss`), Push and Cleave. D19c: Grapple, Shove, escaping,
  dragging, the Light and Nick off-hand attack.

Deviations (D19b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d19b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d19b.py`, outputs `mutate-dnd-d19b-a.out` to `-c.out`):
- What the oracle shows (TS `rollSave`, `masteryHit` and `masteryMiss` with the fighter made to master other SRD weapons,
  `attackRoll` and `applyHit` with `noModifier`, and turns of Slowed goblins):
  - A saving throw is one d20 plus the ability's modifier, the proficiency bonus with a save the character's first class
    gives (a monster's stat block prints none here), and 2 less a level of Exhaustion, saved at the DC. A Strength or
    Dexterity save fails without a roll while Paralyzed, Petrified, Stunned or Unconscious (at 0 Hit Points too, not
    while only Incapacitated). A Dexterity save has Advantage while Dodging and Disadvantage while Restrained; Poisoned,
    Frightened, armour and Help for checks change nothing.
  - Topple: a target still up and not Prone saves Constitution against 8 plus the weapon's ability modifier and the
    proficiency bonus (the fighter's Strength: DC 13), or falls Prone until something ends it (`mastery:topple`).
  - Slow: a hit that dealt damage gives a target still up and not Slowed already (by anyone) `slowed` until the
    attacker's next turn. A Slowed creature walks 10 feet slower, however often, never below 0: it moves and dashes that
    much less and dodges only while it can still walk; standing up still costs half its own speed.
  - Graze: every miss with a mastered weapon is followed by `masteryMiss`; Graze deals a target still up the weapon's
    ability modifier, when above 0, as damage of its type, then `checkCombatEnd`.
  - Push: a target still up goes 10 feet straight away from the attacker (each axis by its sign), stopping before the
    grid's edge, a wall, a living creature's square or a slip between two walls; `moved` with 0 feet.
  - Cleave: once a turn (`mastery:cleave`), a melee hit is followed by an attack without the modifier at the foe still
    standing with the fewest Hit Points (the first in the order among equals) within 5 feet of the target and in the
    weapon's reach; the target itself may have dropped. An attack without the modifier deals none of the ability
    modifier above 0 with its first damage, its dice still doubled on a Critical Hit.
- Built: `system/SavingThrow.kt` (`rollSave` and `SavingThrow`, a piece of its own for D21's saves to reuse);
  `RollReported.Against.Save(ability, dc)`; the other five `Weapon.Mastery` entries; `Modifier.Slowed` and
  `walkSpeed`; `Terrain.pushed`; `Weapon.abilityFor` made public; frame `MasteryMiss`; `withoutModifier` on
  `AttackRoll`, `ApplyHit`, `Reroll` and `MissedAttack`; `MasteryPlayed`, `masteryMiss` and `weaponModifier`.
- Deliberate differences and choices:
  - TS logs a save twice (`saveRolled`, then `saveReported` naming what it was against); Kotlin keeps one
    `RollReported`. A save failed without a roll leaves no event, where TS's `saveReported` says it failed.
  - Push applies to every target: sizes are not modelled (TS pushes only a target Large or smaller; every modelled stat
    block is). Braced and held-in-place targets (`braced`, `heldInPlace`) wait for the effects that make them.
  - A monster's save proficiencies, Legendary Resistance, Bless and the other save bonuses, and rerolls of saves wait
    for D21 and the stat blocks that print them.
- Earlier slices' tests changed: D16b's `InspirationRerollTest` expects the longsword's mastery after a second miss;
  `ChooseCharacterTest` and `ShippedFightReplayTest` name the new frame and the save; every SRD weapon in the
  fixtures names its mastery; `TacticFixture`'s made-up goblins are shared.
- Tests: 77 new in `SavingThrowTest` (10), `SavingThrowFailedOutrightTest` (13), `ToppleAndSlowTest` (11),
  `SlowedTest` (8), `GrazeTest` (7), `PushTest` (14) and `CleaveTest` (14).
- Mutation: 73 mutants against D19b's own test classes, the control (D15's run-up) surviving; 70 killed and two
  equivalent: a slowed speed going below 0 (every reader treats a speed of 0 or less alike) and leaving the modifier out
  of every damage part (no weapon has more than one). One survived the first run (pushed off the far edge of the grid)
  and was killed by a new test.

Owed by later slices (from D19b):
- D19c: Grapple, Shove, escaping, dragging, the Light and Nick off-hand attack. D21: the rest of saving throws (monster
  proficiencies, bonuses, Legendary Resistance, rerolls). Sizes: Push's Large-or-smaller limit.

Deviations (D19c as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d19c.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d19c.py`, outputs `mutate-dnd-d19c-a.out` and `-b.out`):
- Split: D19c is Grapple, Shove, escaping a grapple, grapples ending as the fight is looked at, and the off-hand
  attack after a Light weapon (with Nick and Two-Weapon Fighting). Dragging a grappled creature (the grappler's half
  speed, where each dragged creature ends up, Opportunity Attacks sparing what is dragged) is D19d's.
- What the oracle shows (TS `nextDecision`, `takeAction` with each choice, `checkCombatEnd` on held creatures,
  `afterAction`):
  - The player alone grapples and shoves, last of its tactics: each foe still standing within 5 feet, in the order,
    grappled unless the player holds it already, shoved Prone unless Prone, shoved 5 feet away where it can go
    ("Grapple goblin (DC 13)"; the DC is 8, the Strength modifier and the proficiency bonus). The target saves with
    the better of its Strength and Dexterity (Strength on a tie); a failure leaves it Grappled (`tactic:grapple`) or
    Prone (`tactic:shove`) until ended, or pushes it 5 feet as D19b's Push does. Then `checkCombatEnd` and
    `afterAction`.
  - Anyone with its action may escape each grapple holding it (one for each grappler and source), after Dodge and
    Stabilise: Athletics or Acrobatics, whichever it adds more to (Athletics on a tie), against 8, the grappler's
    Strength modifier and proficiency bonus (10 with the grappler gone); a success ends that grapple.
  - As the fight is looked at, before whether it is over, each grapple on a creature in the order ends whose grappler
    is gone, down or Incapacitated, or more than 5 feet away (no square: 0 feet).
  - An attack with a Light weapon marks the turn `light:<action>`. Then, once a turn (`offhand`), another Light melee
    weapon, or a second of the same at hand, may attack a foe still standing in its reach, after standing up and
    before the Bonus Action tactics, for the Bonus Action or free once a turn (`mastery:nick`) with a weapon whose Nick
    the character mastered ("Off-hand ...: goblin (unhurt), with Nick"); it deals no damage from the ability modifier
    unless the character has Two-Weapon Fighting. An off-hand attack to make keeps the turn open after the action.
- Built: `TurnChoice` `Grapple`, `Shove` (`How`: `Prone`, `Away`), `Escape`, `OffHand`; `system/Grappling.kt`
  (`grapples`, `escapeDc`, `unarmedDc`, the offers, `grappled`, `shoved`, `escaped`, `releasedGrapples`, `pushedTo`,
  which D19b's Push now shares); `system/OffHand.kt`; `Passive.TwoWeaponFighting`; `saveBonus` and `checkBonus` as
  pieces of their own; the turn's Light marks on an attack.
- Deliberate differences and choices:
  - Two-Weapon Fighting is read as a passive its feat grants (`Passive.TwoWeaponFighting`), where TS reads the feat's
    id; the content adapter grants it.
  - Sizes are not modelled, so a Grapple or Shove may target any foe (TS: no more than one size larger; every modelled
    stat block is). A monster grapple's printed escape DC and reach wait for stat blocks whose actions grapple.
  - Not played: phb:feat/dual-wielder, phb:feat/crossbow-expert's light crossbow, phb:feat/polearm-master's extra attack, phb:feat/great-weapon-master's extra attack, the Attack action's traded attacks
    (`strike`), Powerful Build's and the like's Advantage to escape, Freedom of Movement's slip.
- Earlier slices' tests changed: the player's turns beside a foe now end with grappling and shoving
  (`AttackChoiceTest`, `TurnDecisionTest`, `MovingTurnTest`, `StandUpTest`, `TacticChoiceTest`, `FleeChoiceTest`,
  `HelpChoiceTest`, `HelpAmongAlliesTest`, `HideChoiceTest`), a grappled creature's with its escape, and D18b's
  `ThrowTest` expects the dagger's Light mark; `THE_PLAYERS_TACTICS_HELD` went.
- Cleave settled (the D19b reports disagreed): its second attack goes to the foe with the fewest current Hit Points,
  the most hurt (TS sorts by `hp` ascending; `oracle-dnd-d19c-cleave.out`). `CleaveTest` pins it with two goblins
  differing only in Hit Points, the hurt one last and, new here, first in the order.
- Tests: 54 new in `GrappleChoiceTest` (9), `GrappleTakenTest` (9), `EscapeTest` (7), `GrappleReleaseTest` (10) and
  `OffHandTest` (19), and one more in `CleaveTest`.
- Mutation: 52 mutants against D19c's own test classes, the control (D15's run-up) surviving; 50 killed and one
  equivalent: Acrobatics winning a tie, which gives the same total (the report keeps only the DC). Two survived the
  first run and were killed by new tests (a goblin as strong as it is quick; a longsword at hand), and every new test
  kills at least one.

Owed by later slices (from D19c):
- D19d: dragging a grappled creature. D20: the policy grappling, shoving, escaping and attacking off-hand as TS's
  tactics do. Sizes: the Grapple and Shove size limit. The stat blocks that grapple: their escape DC and reach.

Deviations (D19d as built, branch `claude/kotlin-dnd-rules-d13`; oracles `oracle-dnd-d19d.ts`/`.out` and
`oracle-dnd-d19d-extra.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d19d.py`,
outputs `mutate-dnd-d19d-a.out` to `-d.out`):
- What the oracle shows (TS `moveSquares`, `dragSquares`, `dragEvents`, the `move` and `finishMove` frames and the move
  options in `combat/queries.ts`, `combat/movement.ts` and `combat/actions.ts`):
  - A grappler's walks are its plain walks, each replaced in place when it ends more than 5 feet from any creature it
    holds (each living creature with a square and a grapple whose caster is the grappler, as the actors are listed,
    not by the turn order) and the doubled search reaches it: then the walk takes the doubled search's feet and way, at
    2 per foot (3 when Prone, where a plain walk crawls at 2). Where the doubled search can't reach, or a held creature
    has no room, the plain walk stays, and the grapple ends as the fight is looked at (D19c).
  - Each held creature, in turn, goes to the first of the squares the walk crossed, the last first, then the start,
    then the squares around the end (rows top to bottom, each left to right) nearest it first, that is free and within
    5 feet of the end. Free means no wall, not the end, and no living creature other than those being dragged; the
    grappler's start is free; each placed creature takes its square.
  - The move offers "F7 (10 ft, dragging goblin)", the names joined by " and ". A dragged creature makes no Opportunity
    Attack; one let go does. The walk finishes with the walker's move, then each dragged creature it still holds (any
    grapple whose caster it is) moved to its square spending no feet.
  - Exhaustion's and an earlier move's lost feet come off the movement before it is halved: two levels drag 10 feet,
    a Dash drags 30. A goblin holding a dying fighter drags it (only the dead are left).
- Built: `Walk` (`reach`, `dragged`, `Walk.Dragged`), which `squaresToMove`, `MoveTo` and `FinishMove` (an optional
  `dragged`) carry; `system/Dragging.kt` (`heldIn`, `dragging`, `draggedAlong`); `provokedByWalking` takes the walk.
- Deliberate differences and choices:
  - Sizes are not modelled (D19c), so a drag always costs double: TS drags a Tiny creature, or one two sizes smaller,
    at the plain cost, and so does a creature with Abduct. A grapple holds 5 feet, as only the Unarmed Strike grapples.
  - Monsters never grapple in play yet (no modelled stat block's action grapples), so the monsters' policy never drags;
    the rules for a monster's walk drag what it holds all the same.
  - `Walk.Dragged` is nested in `Walk`, whose creatures it names; `FinishMove` only carries a walk's list on.
  - Not played: a mount carrying its rider's drag, phb:spell/compelled-duel's leash, swimming, flying and climbing walks.
- Earlier slices' tests changed only to read the walk's `reach` (`MoveFixture`, `ExhaustedMovingTest`,
  `TacticTakenTest`).
- Tests: 40 new in `DraggingTest` (16), `DragPlacementTest` (10) and `DraggedMoveTest` (14). A goblin held by
  three grapplers, the fighter's grapple first, second and last, is dragged and comes along (the oracle agrees).
- Mutation: 42 mutants against D19d's own test classes, the control (D15's run-up) surviving; 38 killed, six of
  them after new tests (the fighter's grapple only first or only last of a goblin's grapples, when walking and when
  finishing; the second goblin's tie between the row above and the column beside; a goblin beside the
  end staying put) and a mutant rewritten to compile. Three equivalent: the drag taking the plain walk's way (both are
  cheapest ways on the same ground, and the oracle finds no drag whose way differs in 235 across four fights), the
  doubled search's guard for no feet (the search finds nothing anyway), and the trail not reversed (on a cheapest
  walk only the last square crossed, or the start for one step, lies within 5 feet of the end).

Owed by later slices (from D19d):
- Sizes: the drag at the plain cost for a Tiny creature or one two sizes smaller, and Abduct. The stat blocks that
  grapple: their hold's reach (`holdFeet`) and the monsters' policy dragging what they hold.
- Sizes, owed to the slice that loads monsters from content (nothing in Kotlin does yet; the stat blocks are built in
  code): srd52 has 35 Huge, 15 Gargantuan and 25 Tiny monsters, and its loader reports each size it cannot play as a
  typed `NotPlayedYet` finding until sizes are modelled, since Push, Shove and Grapple's size limits and a Tiny
  creature's drag cost differ from what is played now.

After review (D19, review round; the other Mac's second review, items 5 to 8, oracles `oracle-dnd-review2-5.ts`/`.out`
and `oracle-dnd-review2-7.ts`/`.out`, mutants `mutate-dnd-review2-c.py`/`.out`):
- A dead creature takes no room where a dragged one is put; nothing tested it. New case: the fighter on 5,5 holding a
  goblin on 5,4, a dead goblin on 5,7, walls on 4,6, 4,7, 6,6 and 6,7, the fighter walking to 5,8: the goblin is
  dragged onto 5,7 (`DragPlacementTest`).
- The escape from a grapple whose grappler is gone from the run reads "Escape the grapple (Athletics or Acrobatics,
  DC 10)", as TS's label does; `TurnChoice.Escape` carries whether the grappler is `present` (`GrappleChoiceTest`).
- Exhaustive `when` in place of `filterIsInstance` over sealed types in `damageTo` (`Hit.kt`) and the monster's attack
  (`MonsterPolicy.kt`). Other `filterIsInstance` calls over sealed types remain in later slices' code (passives,
  modifiers, answers, `FinishedTurn`), outside this review.
- `Actor.TurnMark` is sealed: `Named` (the marks known by name) and `LightAttack(action)`, the typed mark the off-hand
  attack reads instead of a "light:" prefix on a name. `FinishMove` keeps its own copy of what it drags
  (`FinishMoveTest`).
- `OffHandTest` split into `OffHandOfferTest`, `OffHandAttackTest` and `OffHandFixture`; `EscapeTest`'s rogue test is
  named for the one thing it checks.
- Mutation: 9 mutants and a control (the control surviving): 8 killed, the review's among them (a dead creature taking
  room, the grappler always named, the dragged list not copied). One equivalent: `damageTo` counting damage to anyone,
  since a hit's events only ever damage its target.

**D20. Policy: how monsters and the party play.** Size L → split.
 - **D20a. Monster policy.** Size M. The fixed rules: heal under half, area, a slot spell, else attack the
   lowest-hp target not behind three-quarters cover; stepping toward a target; first-option rules for simple
   decisions. TS: `policy.ts` (`choosePolicy` monster path, `stepToward`, `reachesFrom`, `moveOf`), `targeting.ts`
   (`aimScore`, `nextPick`), `actions/policy.ts` (`tacticalPolicy` ordering). Needs kernel S6.
 - **D20b. The party's judge.** Size M-L; re-cut after reading `worth.ts` (1,643 lines, not read line by line).
   `makeJudge`, `partyChoice`, `AVERAGE` dice, `damageToPartyFor`. Split by what is judged (attacks; healing;
   area and control) if it is L.
Types: `class Policy` internals; `object AverageDice : Dice`.
Depends: D18 (D19 for mastery preference); S6.
Oracle: `decidePolicy` on recorded positions: for a seed, play the shipped encounter in TS with policy for every
actor and log (decision, answer); Kotlin must give the same answers. This is the strongest fidelity test of the
track: any drift anywhere earlier shows here.
Edge cases: flee when foes' hp > 3x allies'; ties broken by listing order; a target behind cover skipped; no
dice drawn by policy (assert the dice state is unchanged).

Owed from D17a: the fight's own share of the party's damage, weighed as it starts (TS `worth.ts` `damageToPartyFor`,
from `makeJudge(...).pressure`), written into `CombatStarted.partyShare`, where Kotlin's fight start writes null (the
difficulty's base share) until then. TS lowers it in every shipped fight.

Deviations (D20a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d20a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d20a.py`, output `mutate-dnd-d20a-final.out`):
- Split: D20a is the monsters' policy: their turns and where they move. Only the player is never asked the policy
  (`run.turn.Policy`), and every party member besides it is a companion played by the party's judge, so the party's
  path (`partyChoice`, `approach`, picking up, stabilising a dying friend, the off-hand attack, Cunning Action) goes to
  D20b with `worth.ts`. Until then a party member the rules play ends its turn where it may, as before. Fleeing is
  offered to the player alone, which the policy never plays, so it waits for whatever plays the player (a bot).
  An enemy at 0 Hit Points is dead and its turns are passed over, so a monster is never asked for a Death Saving
  Throw.
- What the oracle shows (TS `decidePolicy` through `tacticalPolicy` and `choosePolicy`'s monster path, and `stepToward`,
  on fights set up by hand and on the shipped fights played with the player scripted and the monsters on the policy):
  - A monster stands up first when Prone. Then it attacks: the foe not behind three-quarters cover (`coverFor` of 5)
    first, then the fewest Hit Points, then the longest Multiattack routine, the first offered among equals (a stable
    sort over the options as listed).
  - With nothing to attack and its action left, it moves when `stepToward` finds a square, and takes its Bonus Action
    Dash instead when, from that square, no attack would reach a foe (`reachesFrom`). Otherwise: a Bonus Action Hide,
    then walking on after a Dash, then the first escape, then a Dash with the action when it has no movement left and a
    foe stands, then a Dodge with a foe within 5 feet, then the end of the turn.
  - `stepToward`: the reach is its farthest attack's; a square's gap to a foe is 0 in reach with a line, the walk less
    the reach out of reach, and the whole walk in reach but behind Total Cover; the walk goes round walls and through
    difficult terrain ignoring creatures, and is the straight distance on ground with no walls. Of the squares that
    beat where it stands, the closest, then (reach over 10 feet) the most cover from all foes summed, then off
    difficult terrain, then the fewest feet, in the order the squares are found. A move asked of a monster answers that
    square or stays.
  - The policy draws no dice: every policy test runs on dice that fail the test if drawn.
- Built: `system/MonsterPolicy.kt` (`monsterTurn`, `monsterMove`), `system/StepToward.kt` (`stepToward`,
  `reachesFrom`), `coverBetween` in `Sight.kt` (which `coverAgainst` now uses), `Terrain.isDifficult` and
  `Terrain.walksFrom`, `MoveTo.toward`; `decidePolicy` sends a monster's turn and move to them.
- Not played, as no modelled content reaches it (every Kotlin action is an attack costing the action): healing under
  half, area attacks and breath weapons, slot spells, Concentration, the judge's `weighed` attacks (saves on a hit),
  raising corpses, shape shifts, Bonus Action primers and other self-targeted extras, Multiattack extras such as
  Constrict, teleports and leaps, traded attacks, legendary and lair actions, zones' harm, heights, Search, the escape
  from a grapple that does more than hold, familiars, and moving through walls or squeezing (the walk to a foe always
  goes round walls).
- Earlier tests changed: `FightFixture.played` now has everyone end its turn where it may (the stand-off, turn and
  Death Saving Throw tests it serves only end turns); `TurnDecisionTest`'s policy test is an ally's turn; D14's
  `MovingTurnTest` lost the monster that passed rather than move. The shipped replays' helpers moved to
  `ReplayFixture.kt`, where `replayed` also plays the monsters on the policy.
- Tests: 57 new in `MonsterTargetTest` (12), `MonsterMovingTurnTest` (15), `StepTowardTest` (17), `MonsterTacticTest`
  (7) and `PolicyFightReplayTest` (6), the last comparing every answer and move of six shipped fights with the oracle's.
  Each choice of the best or the first is tested with the deciding element first, in the middle and last where it can
  be: the target, the nearest foe, the foe beside a dodger, the grapple escaped.
- Mutation: 43 mutants against these classes and `TurnDecisionTest`, the control (D15's run-up) surviving; 41 killed and
  one taken for equivalent: the gap without subtracting the reach. It is not, as the review round below shows: a square
  in reach behind Total Cover counts its whole walk, so the shift is not the same for every square. Nine survived the first runs and were killed by eight new tests (a target only the
  shorter routine reaches, no foe standing, a dying foe beside, a charmer 10 feet off, a glaive's reach, cover from a
  half-cover square, difficult ground in reach, and the square the thrower leaves).

Owed by later slices (from D20a):
- D20b: the party's policy and judge (above), with `damageToPartyFor` written into `CombatStarted.partyShare` and the
  replays' injected share becoming the computed one. A bot playing the player: fleeing when the foes outlast the party. The slices that model heals, areas, slot spells, reactions and the
  rest above: their branches of the monster policy.

After review (D20a, review round; the other Mac's second review, item 1, oracle `oracle-dnd-review2-1.ts`/`.out`):
- A monster's action that ends the fight queues its `AfterAction` behind `CheckCombatEnd`; in a fight the story carries
  on from after a defeat the fight's end removes the monsters, and `AfterAction` looked the monster up and threw. It now
  does nothing once the fight is over, as TS's `runAfterAction` returns nothing without `state.combat`. The other frames
  that can run after a fight's end were checked and already stop or find nothing: `AttackRoll`, `ThrowWeapon`,
  `FinishMove`, `Escape`, `MasteryMiss`, `TurnEndDamage` (a creature gone; a party member still there takes its tick,
  as TS's `lingeringTick` does), `EndTurn` and `FinishTurn`; `ConcentrationSave`, `MasteryHit` and the darts run before
  the fight is looked at.
- Test: `MonsterEndsTheFightTest`, the wizard at 2 Hit Points beside a goblin warrior on `run-1` (a 20, 9 damage):
  the goblin's action played through to the fight's end and nothing after. `anArena` takes the fight's options.
- Mutation: dropping the check throws in that test (the review's crash).

After review (D20a to D23, review round; the other Mac's second review, items 9 to 12, oracle
`oracle-dnd-review2-9.ts`/`.out`, mutants `mutate-dnd-review2-d.py`/`.out`):
- The gap of a square out of reach is the walk less the reach, and of one in reach behind Total Cover the whole walk;
  leaving out the subtraction changes the square chosen. Case (`StepTowardTest`): the thrower goblin (Javelin, 30 feet)
  on 10,2, the fighter on 5,11, walls on 2 to 8 of row 9 and 9 to 15 of row 10, difficult terrain on 6,13, half cover
  on 9,6 and 13,5, three-quarters cover on 1,3: it steps to 6,4 (the mutant: 4,6).
- D36 owes attuning at a Short Rest (item 10), recorded under D23's owed items.
- The fixtures `withPlayer`, `withGold` and `joinedBy` rebuild the run with every field it has, `sinceLongRest`,
  `shopBought`, `surprise`, `revealed` and `xp` among them.
- Notes: rule terms in test names are lower case ("spend its d10 hit die"); the policy replays are split by fight and
  pregen (`PolicyRearguardFighterReplays` and the like); `shortRestPolicy` has its own file; a stock entry with no cost
  reads "has no cost; give it a price in the stock", as TS's does.
- Mutation: 3 mutants and a control (the control surviving), all killed: the gap keeping the reach, the shop's
  message, and the Short Rest policy never changing gear.
- Rule 3 sweep: every `filterIsInstance`, `is` check and cast over a sealed type in the plugin's main code (passives,
  modifiers, turn choices, answers, picks, events) is an exhaustive `when`; the policies find a kind of turn choice by
  `ChoiceKind`. Behaviour unchanged, every test passing as before.

Deviations (D20b as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d20b.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d20b.py`, outputs `mutate-dnd-d20b-a.out` to `-e.out`):
- Split: D20b is the judge's threat and pressure and the share of damage a fight starts at (`worth.ts` `makeJudge`'s
  `threat` and `pressure`, `damageToPartyFor`, `MOST_PRESSURE`, and `combat/start.ts` writing it). D20c is the party's
  policy: `partyChoice`, `approach`, picking up, stabilising, the off-hand attack, Cunning Action, the rest of the
  judge (`worth`, `freeThreat`, `hardestRound`, `horizon`, `slotPrice`, `dodgeWorth`, `damageWorth`), and the bot
  fleeing D20a owes.
- What the oracle shows (TS `makeJudge(...).threat`, `.pressure` and `damageToPartyFor` on fights set up by hand, and
  `startEncounter` on the shipped fights with each pregen at each difficulty):
  - A creature's threat: of each action costing the action that harms, its routine's average damage on each of its
    first six foes still standing in the Initiative order, summed and divided by their number; the best such action;
    a foe's times the party's share (the fight's, else the difficulty's). Average damage is the chance to hit, on a d20
    with the judge's edge (`withEdge`), times each damage part's average (dice at their middle face) as the target
    takes it (`finalDamage`, Resistance rounding the half down, never below 0 per part), with a stat block's extra dice
    on Advantage added past the target's defences, all times 1.05 for Critical Hits. The chance is (21 less the Armor
    Class plus the bonus, which carries Exhaustion's penalty) over 20, kept within 0.05 and 0.95.
  - The judge's edge: Advantage from the attacker's Vex, the target opened by Help, an Invisible attacker, a Blinded
    target, a target Paralyzed, Petrified, Restrained, Stunned or Unconscious (the conditions only), or a Prone target
    close (within 5 feet, or any melee attack reaching 5 feet, as it steps beside); Disadvantage from a ranged attack
    with a foe standing and not Incapacitated within 5 feet, a Dodging target, a grapple by another, a Prone target
    not close, Sap, an attacker Frightened, Poisoned, Prone, Restrained or Blinded, or an Invisible target.
  - Pressure: the foes' Hit Points over the party's threat (at least 1), over the party's Hit Points over the foes'
    threat (at least 1), the latter at least 0.5. The share: the party not down (none: the difficulty's), the player's
    frailty (the party's Hit Points over the player's times their number, at least 1, unless the player is down), and
    past the difficulty's most (story 0.2, normal 0.8, hard 1) the share falls to the difficulty's times the most over
    the pressure; at or under it the fight keeps the difficulty's. Weighed once on the fight just started.
  - Every shipped fight with the fighter or the cleric starts lowered, at the shares the replays were recorded at.
- Built: `system/Threat.kt` (`threat`), `system/LikelyEdge.kt`, `system/Pressure.kt`, `system/WeighedShare.kt`,
  `DamageResponse.takenOnAverage`, `Difficulty.mostPressure`; fight start writes the weighed share into
  `CombatStarted.partyShare`; `grappledAwayFrom` is shared with the attack roll. The replays no longer inject a share:
  `ReplayShareTest` checks that each fight begins at the share its replay was recorded at, and the replays play on it.
- Deliberate differences and choices:
  - The plan's `object AverageDice : Dice` can't exist (Kotlin's dice give whole numbers); averages come from
    `Amount.doubledAverage`, halved.
  - Not played, as no modelled content reaches it: save and area damage (the darts of Magic Missile came with
    D21b), Sneak Attack (not modelled at all; TS counts it for a rogue with an ally beside the target), riders and
    damage bonuses, on-hit saves, a prone-on-hit routine, monster-manual:monster/beholder's rays and
    their holds, legendary actions, pack tactics, Steady Aim, zones and flags beyond Vex, Sap and Help, familiars, and
    fog (TS weighs only the foes the party sees, and lowers the share again as the fog lifts).
  - A levelled spell always counts as affordable: no levelled spell is cast yet, so no slot is ever spent.
  - The edge's branches past fight start (Vex, Sap, Help, Dodge, the conditions) are built and tested whole although
    fight start is their only reader today; D20c's judge reads them in the middle of a fight.
- Earlier slices' tests changed: three `FightStartTest` starts now expect their weighed shares (the oracle's 0.6, 0.48
  and 0.6), `aStart` takes a share, `HitShareTest`'s private `at` gave way to `JudgeFixture`'s, and `ReplayFixture`'s
  `aFightBegun` takes a replay and begins the fight as the rules do.
- Tests: 75 new in `ThreatAttackerEdgeTest` (18), `ThreatTargetEdgeTest` (15), `ThreatDamageTest` (19),
  `ThreatFoesTest` (7), `WeighedShareTest` (15) and `ReplayShareTest` (1, a row per replay). Each expected value is the
  oracle's double, compared exactly. The best action is tested first (the longsword), in the middle (a spear goblin's
  scimitar at a prone fighter) and last (the Unarmed Strike at a goblin resisting slashing); the six foes weighed with
  the deciding foe first, sixth and seventh; the foe crowding an archer first, in the middle and last of three. The made-up archer and pike keep the goblin warrior's 1d4, so their
  oracle copies keep its passives where Advantage comes in.
- Mutation: 66 mutants against these classes, `ReplayShareTest` and `FightStartTest`, the control (D15's run-up)
  surviving; all 65 others killed (the two at fight start by `ReplayShareTest` too), seven of them after new tests (a
  pike's 10-foot reach at a prone fighter, an archer beside its own ally, the party's and the foes' threat floored at
  1, a fight pressed exactly to normal's most, and the foe crowding an archer first or in the middle).

Owed by later slices (from D20b):
- D20c: the party's policy and the rest of the judge (above), and a bot playing the player that flees when the foes
  outlast the party. The slices that model Sneak Attack, saves and areas, legendary actions and fog: their part of the
  threat. D21: a levelled spell counted only while a slot is left.

Deviations (D20c as built, branch `claude/kotlin-dnd-rules-d13`; oracles `oracle-dnd-d20c.ts`/`.out` (fights set up by
hand, run with an argument per section) and `oracle-dnd-d20c-replays.ts`/`.out` (the shipped fights with everyone on
`decidePolicy`), run from the worktree with `RE_ROLL_ROOTS=plugins`; replays written by `gen-dnd-d20c-replays.py`;
mutants `mutate-dnd-d20c.py`, output `mutate-dnd-d20c-final.out`):
- Not split: D20c is the whole party path, so there is no D20d. A party member's turn and move (`partyTurn`,
  `partyMove`), the player's too when a bot asks the policy for it, which is what the owed fleeing bot needed: the
  flight rule lives in the policy, and a bot only has to call `decidePolicy` for the player's decisions.
- What the oracle shows (TS `tacticalPolicy` over `choosePolicy`'s party path, `partyChoice`, `approach`, and
  `makeJudge(...).worth` and `.dodgeWorth`):
  - The turn: stand up; flee (offered to the player alone) when the foes still standing have more than three times the
    side's Hit Points; pick up a weapon in reach; Move when `approach` finds a square; else the weighed choice; else Move
    when `stepToward` finds a square; else Pass. Every tactic but the Dodge action is left out of that, then the shared
    finish: a dying friend is made Stable instead of Pass, Move or an attack (the player first, then the most failed
    saves, the first among equals; a friend with none only instead of Pass), never instead of Dodge, a potion, a
    feature or picking up; a Bonus Action Dash before a walk that won't reach; then the choice, or a Bonus Action Hide,
    the off-hand attack at the foe with the fewest Hit Points, walking on after a Dash, the first escape, Dash with no
    movement left, Dodge beside a foe, Pass. The monsters' turn now ends through the same finish.
  - The weighed choice: of attacks, potions, features and Dodge worth more than 0, a free one (Action Surge) first, then
    the best for the Bonus Action (Second Wind, a potion), then the best for the action, the first listed among equals.
  - Worth: an attack is its likely damage as a share of the foe's Hit Points (at most all of them) times the foe's threat
    (at least a quarter of the mean foe's), three quarters for an Unarmed Strike by a creature that has mastered a
    weapon, less a tenth of its reference for a thrown weapon with another like it at hand, half for the last. Healing
    (Second Wind's dice and level, a potion's) keeps up to the room left: (risk times value times 2 for the player, plus
    a twentieth of value) times the share of maximum Hit Points kept, risk being 1.25 less Hit Points over the worst
    foe's sure round (every attack hitting), within 0 and 1, value the target's threat or half the mean foe's; nothing
    while something stops it healing. Action Surge is the rate times the actor's threat. A use costs 0.15 of the
    reference, a potion 0.3; the reference is the rate (the mean foe's threat over the mean foe's Hit Points) times the
    most of 1, the free threat (weapons and cantrips) and half the threat. Dodge, only for the party's lowest with its
    action left, keeps four tenths of the threat of every foe not Incapacitated that reaches it from where it stands or
    a square it can move to.
  - `approach`: none beside a foe that is not Incapacitated, or without the action; of the action's attacks at every
    foe, those worth more than 1.2 times the best from here, best first; the first square by feet (the order found among
    equals) from which a melee attack reaches, or a ranged one with no awake foe within 5 feet, and not through Total
    Cover; else `stepToward` that foe at that attack's reach.
  - The six all-policy replays (the fighter on roadside and rearguard at each difficulty) match TS answer for answer.
- Built: `system/Judge.kt`, `system/PartyPolicy.kt`, `system/Approach.kt`, `system/FinishedTurn.kt` (the finish both
  sides share, taken out of `monsterTurn`), `Reckoning` in `Threat.kt` (`likelyDamage` now internal), `Toward` and the
  `toward` argument of `stepToward`, `foesInReach` out of `attacks`; `decidePolicy` sends a party member's turn and move
  to the party's rules.
- Deliberate differences and choices:
  - Not played, as no modelled content reaches it: slots in the weighed choice (TS plans the Action and Bonus Action so
    only one spends a slot, keeps a healer's last slot, halves a lasting spell when shaky, skips a second
    Concentration), `slotPrice`, `horizon` and lasting effects, healing or raising another (only the actor heals
    itself, so `healWorth` for a downed friend and `hurtWorth` on a friend are not built), areas, picked targets,
    familiars, shapes, primers, the strike and after-hit decisions and `damageWorth`, zones' harm and layered walls,
    the search step under fog, heights, and a choice aimed at the dying friend itself (heals).
  - `approach` does not multiply by the routine's size: a character makes one attack until Extra Attack.
  - Left out as never changing an answer here: TS's best of all on a turn that is not fresh (a turn offers only what is
    left of it, so the free, Bonus Action, action order gives the same), Action Surge's worth 0 with the action left
    (it is offered only once the action is spent), flight's standing filter (a creature down has no Hit Points), and
    the death save first (a dying creature is offered nothing else).
  - The free threat counts what costs only the action, as TS's does; casters' threats still differ from TS by spells not
    modelled (the cleric's Sacred Flame, the wizard's Magic Missile), so the cleric's potion test is checked against the
    oracle's cleric with Sacred Flame swapped for Resistance, which deals nothing.
  - A party move asked with the action spent and no Dash: TS's `stepToward` finds no affordable attack and stays, Kotlin's
    steps. The policy never asks it: it moves only with its action left, or after a Dash, where both step alike.
  - Cleric and wizard companions play otherwise than TS until their spells are (D21): TS heals, blesses and casts
    Sacred Flame or Magic Missile. A rogue's attacks differ by Sneak Attack (D24b). The tests and replays use fighters,
    a rogue only bare-handed.
- With D24b and D21a merged in before the final check (the coordinator's call), D20c also plays what they owed it:
  - Cunning Action: the shared finish's Bonus Action Dash (when walking alone won't reach a foe) and Hide (with nothing
    chosen); a party member that has Dashed steps by `stepToward` first, before `approach` (TS `dashTarget`), which
    matters once a Bonus Action Dash leaves the action free. Disengage is never chosen, as in TS.
  - Steady Aim weighed as TS weighs its two effects for one round: a quarter of the rogue's threat for its next attack's
    Advantage while it has the action, less three tenths for standing still, each over the fight's likely length
    (`horizon`: the foes' Hit Points over the party's threat, within 1 and 4). It is never worth taking, in TS or here;
    the check that it already holds the rogue is left out, as it is offered only before it is used.
  - Sneak Attack's dice (their average) in `likelyDamage` where the hit would deal them by the likely edge, so in the
    judge's worth and in every threat, as TS's `extraDice`.
  - Spell slots: a levelled spell's worth is its damage at the slot's level (Guiding Bolt's upcast die) less `slotPrice`
    (0.6 less 0.6 times the pressure, within 0.03 and 0.5) per level, times the reference; one is chosen only on a fresh
    turn, and when it is the best for the action it comes before the Bonus Action, as TS plans the two so the slot goes
    first. A cantrip is never a slot.
  - Not played: a healer keeping its last slot (TS `lastSlot`), since no healing spell is modelled (D21b), so a Kotlin
    cleric may spend its last slot on Guiding Bolt where TS keeps it; Guiding Bolt's Advantage for the next attack
    (D21b), so its worth is its damage alone: the oracle checks the spell tests with that rider taken off
    (`--plain-bolt`), with the cleric's Sacred Flame, Bless, Cure Wounds and Healing Word taken off its build, and at
    level 3 with Channel Divinity spent (not modelled, D24c); the Fire Bolt wizard's oracle drops Ray of Frost's slowing
    and Magic Missile, neither modelled.
- Earlier slices' tests changed: `TurnDecisionTest`'s ally (nothing to hand, no squares) now strikes bare-handed, as the
  oracle does; `ReplayFixture.replayed` takes a `Playing` (by the script, monsters by policy, everyone by policy)
  instead of a Boolean.
- Tests: 124 new in `PartyAttackTest` (14), `PartyHealingTest` (14), `PartyDodgeTest` (7), `PartyTurnTest` (11),
  `PartyStabiliseTest` (15), `PartyOffHandTest` (5), `PartyFleeingTest` (10), `PartyMoveTest` (19), `PartyRogueTest`
  (14), `PartySpellTest` (9) and `PartyFightReplayTest` (6, with `PartyRoadsideReplays` and `PartyRearguardReplays`); fixtures in `PartyFixture.kt`
  (a companion in its pregen's gear, made-up swordsman, harmless and ghost goblins). Fourteen compare the judge's worth
  with the oracle's double exactly. The best target, the hurt goblin walked to, the dying friend helped and the off-hand
  target are each tested first, in the middle and last; every policy test runs on dice that fail if drawn.
- Mutation: 81 mutants against these classes and `TurnDecisionTest`, the control (D15's run-up) surviving; all 80 others
  killed (the last 16 for D24b's and D21a's parts, four of them after new tests: the horizon at 4 and at 1, a wizard's
  Fire Bolt with its Bonus Action spent, and walking on toward the nearer goblin after a Dash). Of the first run's 13 survivors, ten were killed by new tests (a blow capped at the foe's Hit Points, a
  harmless goblin, the player's Second Wind, a rogue that deals nothing drinking, staying engaged beside a hurt goblin's
  better target, the longsword-only walk to the middle goblin, stepping toward the hurt goblin over the nearer, a ghost
  nothing hurts, a cornered companion dodging beside the dying player, difficult squares before a goblin) and three
  were redundant code, removed (above); the death save first went the same way on a second run.

Owed by later slices (from D20c):
- D21b: a healer keeping its last slot (`lastSlot`) once a healing spell is known; Guiding Bolt's Advantage in its worth
  (`effectWorth` for a modifier on a foe); healing others, Concentration, areas and picks, Bonus Action spells in the
  slot plan, and lasting effects in the judge. D24c: Channel Divinity in the cleric's threat and choices.
- The bot adapter: answer the player's decisions with `decidePolicy`. Fog (D28): the judge and the flight rule weigh only
  the foes the party sees.

Deviations (D20c follow-up, stabilising, after D25b on local branch `claude/kotlin-dnd-rules-lane2`; oracle
`oracle-dnd-d25b.ts`/`.out` cases AW3, AW6, SB1, SB2 and SB5; mutants 56 to 59 of `mutate-dnd-d25b.py`, output
`mutate-dnd-d25b-7.out`):
- Stabilising (TS `actions/policy.ts`): a dying friend in reach is made Stable instead of the chosen option only when that
  option is not aimed at the dying one and ends the turn, moves or spends the action. `FinishedTurn` gave way for every
  attack and spell cast; now a spell cast with the Bonus Action is kept (Healing Word on the dying player, or on the hurt
  player while another friend lies dying), and so is one aimed at the dying friend (Cure Wounds on it). A spell cast with
  the action on others (Aid's pick, Bless, a foe) still gives way, as does every attack (each spends the action; none is
  aimed at a friend). D25b made features follow the same rule. Shipped and policy replays are unchanged.
- Tests: 5 new in `PartyStabiliseSpellTest`, every answer from the oracle. Mutation: 4 mutants, all killed (one after the
  test of Healing Word on the player with another friend dying), the control surviving.

**D21. Spells and saves: paying, targeting, resolving.** Size L → split.
 - **D21a. Spell slots and upcasting.** Size M. As built (below): slots, the upcast choices and their dice, for the two
   levelled spell attacks D9b models. TS: `combat/effects/costs.ts`, `combat/queries.ts` (`upcastSlots`,
   `withUpcasts`).
 - **D21b. Spells that strike without a roll, and picking their targets.** Size M. The automatic resolution branch
   for the content that reaches it (Magic Missile's darts, Bless's creatures), the pick-targets decision with its
   resume and frame, `targetCount` with upcast, the leaf effect Bless needs (a `modifier` of `bonus` to attack rolls
   and saves) and starting Concentration as far as recasting needs it. TS: `combat/actions.ts` (`pickFrame`,
   `runPickTargets`, `castAction` for these spells), `combat/attack/projectile.ts`, `combat/effects/resolution.ts`
   (the automatic branch, `beginConcentration`), `combat/effects/targets.ts` (`resolveTargets` for creatures),
   `combat/queries.ts` (`targetCount`, `inReach`, `rollBonus`), `targeting.ts` (`pickOptions`), `worth.ts` (the
   threat of darts). Types: `Spell.Resolution.Automatic`, `PickTargets` (a `DndResume`), frames `ChooseTargets`,
   `CastAt`, `Dart`; events `ConcentrationStarted`, `ConcentrationEnded`.
 - **D21c. Saves, areas and the rest of the leaf effects.** Size M. `rollSave` for spells (the plain path is D19c's),
   the save branch's damage scaling (full / half / none, the pure `scaled`), shared damage rolled once, aim-area and
   who an area catches (cover, walls), the leaf effects the pregens' other level 1-3 spells use (`heal`, `tempHp`,
   `applyCondition`), and the rest of Concentration (the save on damage, ending when the caster drops, a spell's
   duration running out). TS: `combat/effects/saves.ts`, `combat/effects/resolution.ts` (the save branch),
   `combat/effects/leaf.ts` (those cases), `combat/effects/healing.ts`, `combat/effects/lasting.ts`,
   `combat/durations.ts` (`expiredEvents`, `lastsFor`), `combat/actions.ts` (`runAimArea`), `combat/queries.ts`
   (`aimsFor`), `targeting.ts` (`caughtBy`), `state.ts` (`removeConcentration`). Types: `Activation.Resolution.Save`,
   `DndResume.AimArea` and its frame, `Activation.Targeting.Area/Self`; event `SaveRolled`.
 - **D21d. Sleep, areas, conditions and the rest of Concentration.** Size M. Split from D21c as built (below): aim-area
   and who an area catches past cover and walls, with Sleep; `applyCondition` with its repeated save, second failure
   and being shaken awake; `endsOnDamage` and `endsWithTempHp`; the rest of Concentration (the save on damage, ending
   when the caster drops or is Incapacitated, Bless's minute); Mage Armor and Shield; Acid Arrow's later damage and its
   half on a miss.
 - **D21e. Mage Armor, Shield and Acid Arrow's rider.** Size S. Split from D21d as built (below): Mage Armor's Armor
   Class, Shield as a reaction taken unasked, Acid Arrow's later damage and its half on a miss, each with the party's
   worth of it; Shield of Faith and Aid if the pregens' level-ups play them by then.
Depends: D17, D9b, D11.
Oracle: each SRD spell the cleric and wizard pregens have at levels 1 to 3, cast through `settle` with scripted
dice at two slot levels; `tests/healing.test.ts`, the shipped-data cases of `tests/areas.test.ts`.
Edge cases: half damage rounds down; one damage roll shared by all targets; a save with cover bonus; a new
Concentration spell ends the old one; healing capped at the room left; healing a downed ally clears death saves;
upcast adds dice; a cantrip costs no slot; no slot left → not offered.

Deviations (D21a as built, local branch `claude/kotlin-dnd-rules-lane2`; oracle `oracle-dnd-d21a.ts`/`.out` run from
the worktree, mutants `mutate-dnd-d21a.py` with `mutants-d21a-*.json`, output `mutate-dnd-d21a.out`):
- Scope decided at the start (rule 5): only spell slots and upcasting are built, end to end, for the two levelled spell
  attacks D9b models (Guiding Bolt, Acid Arrow). No modelled content reaches pick-targets or aim-area: the first spells
  that would are Bless and Magic Missile (several targets or darts, automatic resolution) and Sleep (an area, a save),
  all D21b's. So `DndResume.PickTargets`, `AimArea`, their frames, `Activation.Targeting.Area/Self`, `targetCount`,
  `aimsFor`, `pickOptions` and who an area catches past cover and walls (`resolveTargets`' area branch, `caughtBy`)
  move to D21b, with the spells that first need them. Also no `Activation` type: D9b keeps a spell as its attack.
- The offer (TS `turnOptions` for a single target): a levelled spell is offered while a slot of its level or higher is
  left (TS `canAfford` through `slotToSpend`), first at every foe with no slot named (cast with the lowest slot left
  that will do), then for each higher slot left at every foe again, with `|N` on the option id and ` (level N slot)`
  on its label. Higher slots are offered only when the spell has upcast dice (TS `upcastSlots`), even dice of another
  die that add nothing (a made-up 1d8 on a 4d6 spell, as TS does).
- Casting spends the action, then `ResourceSpent(slot:N)` (TS `payCosts` order); the slot is fixed then and carried
  as `slot: Spell.Level?` by `TurnChoice.Use`, `AttackRoll`, `ApplyHit`, `MissedAttack` and `Reroll` (TS `slotLevel`),
  so a reroll and a hit use the slot spent, not the next one left. One type names a spell's level and the level it
  is cast at, rather than `Actor.Resource.SpellSlot` (1 to 9): `spellcasting` cannot see `state` (that would be a
  cycle), and `Spell.damageWith` takes it; a slot below the spell's level is refused there. A hit deals `Spell.damageWith(slot)`: the upcast
  dice once for each level above the spell's own, only when they roll the same die (TS `addDice`). A critical hit
  doubles them with the rest.
- Not written: the `slotSpent` and `castLeveled` marks (TS `oncePerTurnUsed`). Their readers are one slot a turn
  (TS `canAfford`, between an Action and a Bonus Action spell) and Quickened Spell. Neither can be reached: every
  levelled spell modelled costs the action, and D24a's surged action casts no spell. `castAction` stays owed as D16b
  left it.
- `Spell` gains `level` (public), `upcast` (only on a levelled spell: a cantrip has no slot, a deliberate check) and
  `damageWith`; `Spell.Level` is comparable and also names the level of a slot; `SpellSlots.levelsLeft`. Slot rules in
  `system/SpellSlotsLeft.kt`: `canAfford`, `spellOf`, `slotToSpend`, `upcastSlots`, `slotFor`. The party's companions
  keep passing (their policy is D20c's), and monsters know no levelled spell, so no policy change.
- D20b's owed item: threat counts a levelled spell only while a slot is left for it (TS `canAfford` with a whole
  turn), at its own level's damage. `keepsActing` reads the same `canAfford`; that is not observable, since every
  creature that knows a levelled spell knows something costing only an action, so its mutant survives (explained).
- Earlier slices' tests changed: `AttackChoiceTest`'s "a spell that spends a slot is not offered" now expects the
  cleric's Guiding Bolt; `clericPregen` goes to level 5 and takes the levelled spell it knows.
- Tests: 48 new in `SpellSlotOfferTest` (18), `SpellSlotCastTest` (14), `ThreatSlotsTest` (3), `SpellUpcastTest` (6)
  and `SpellSlotsLeftTest` (7). The lowest slot left is tested first (a fresh caster), in the middle (levels 1 and 3
  spent) and last (Acid Arrow with level 2 spent); a spent level first, in the middle and last. `levelsLeft` has no TS
  counterpart; its expected levels are those of the oracle's level 5 cleric offers (level 2 spent offers 3, level 3
  spent offers 2, levels 1 and 3 spent offer only the lowest slot left).
- Mutation: 33 mutants against those classes and `AttackChoiceTest`, plus the control (a long rest keeping slots,
  which only D23's tests may kill): 32 killed, the control and `keepsActing` (above) surviving.

Owed by later slices (from D21a):
- D21b: pick-targets and aim-area with their resumes and frames, `targetCount`, `aimsFor`, `pickOptions` and who an
  area catches past cover and walls (above), with Bless, Magic Missile and Sleep; the `slotSpent` and `castLeveled`
  marks with the first Bonus Action spell (Healing Word, which also keeps a turn open, D17b and D24a's hand-on);
  Guiding Bolt's Advantage and Acid Arrow's later damage as before (D9b).
- D20c: the party's policy choosing a spell, a slot and targets; the judge's price of a slot (TS `slotPrice`).
- Every other item earlier blocks owe to plain "D21" is D21b's: effects ending as a turn starts (D11, D13, D14),
  `concentrationDc` and Concentration saves (D17), the rest of saving throws (D19c), Dodge's Advantage on Dexterity
  saves (D18), Mage Armor's Armor Class and `spellMod` (D9b), riders and modifier effects such as Bless and Shield
  (D16b, D17), `immuneToCondition`'s producers (D13), and the threat of save, automatic and area damage such as Magic
  Missile's (D20b). A spell's gold cost turned into `Coins` (D12, D22) is D21b's if one of its spells costs gold
  (none of the pregens' spells through level 3 does), else the first slice that plays one.
Owed from D10, by way of D11 (which models no ending): `Damaged` ends the effects that end on damage
(`endsOnDamage`), and those that end with the Temporary Hit Points (`endsWithTempHp`) once damage leaves none, with
the effects spells leave and their `ends`.


Deviations (D21b as built, local branch `claude/kotlin-dnd-rules-lane2`; oracle `oracle-dnd-d21b.ts`/`.out` run from
the worktree, mutants `mutate-dnd-d21b.py` with `mutants-d21b-*.json`, output `mutate-dnd-d21b.out`):
- Scope (rule 5): Magic Missile and Bless, the pregens' only spells through level 3 that strike without a roll and need
  no save, heal or condition. `Spell` now `resolves` as `Resolution.Attack` (the spell attack D9b and D21a built: dice,
  upgrade, upcast dice) or `Resolution.Automatic` (the side it strikes, darts or creatures and how many, a dart's
  damage, the bonuses given, and `moreTargets` for each higher slot level, TS `addTargets`). Darts deal damage and
  leave nothing; creatures get bonuses and take no damage, since no played spell does both. `Spell.upcasts` replaces
  `upcast` in `upcastSlots`. Such spells are not `KnownAction`s, which stay attacks as D9b left them:
  `Character.spells` lists what a character can cast (nothing in armour it isn't trained with).
- The offer (TS `turnOptions`, targeted branch): while the action and a slot are left and something is in reach, for
  the slot it would spend and then each higher slot left: darts all at each foe, `pick` and `all`; creatures `pick`
  only. The unnamed slot counts targets with the lowest slot left (four darts with the level 1 slots spent). TS's
  count of 1 (a click on one creature) reaches no modelled automatic spell, so is not built. Who is in reach (TS
  `inReach`): foes standing that don't have the caster Charmed, or its own side with itself and the dying but not the
  dead, within range and not behind Total Cover. Spell options keep their known order: the turn lists the weapon and
  stat block attacks with drinks and features as before, then each spell in the order answered.
- Picking (TS `pickFrame`, `runPickTargets`, `pickOptions`): `ChooseTargets` asks, its resume `PickTargets` offers
  `cast` once one is picked (with darts only once all are aimed), `+id` while there is room (darts any number at one,
  creatures once each), `-id` taking back the last of it picked, and `back`, which runs `ChooseSomethingElse` and so
  returns to the turn. The decision id and prompt are TS's with the spell's key for its name; options name creatures
  by id. Nothing is spent while picking.
- Casting (TS `castAction`): the action, the slot, then the caster's hiding given away (TS `castRevealEvents`). Darts:
  one `Dart` frame each, then whether the fight is over and what follows the action. A dart aimed at a creature already
  down goes to the first foe still standing in the order (TS `aimAt`); `all` finds, at each dart, the standing foe with
  the fewest Hit Points that is no charmer and not behind Total Cover, the first of equals; with none standing it rolls
  nothing. Its 1d4 + 1 is dealt as any damage is. Bless: Concentration ended if any, then begun on the spell (its key
  as the source), then each target given each bonus, attack rolls first, lasting `WhileConcentrating`.
- Not written: TS's `slotSpent`, `castAction` and `castLeveled` marks (`oncePerTurnUsed`) on each cast. No reader can
  be reached yet: every modelled levelled spell costs the action, the first Bonus Action spell (Healing Word) is a
  heal and D21c's, and Quickened Spell is not modelled. Nor Shield turning Magic Missile aside, Sanctuary, spell
  immunity, or walls between caster and target past cover (TS `walledApart`).
- Concentration, as far as recasting needs it (begun here, as the coordinator allowed): `Actor.concentratingOn`,
  `ConcentrationStarted`, and `ConcentrationEnded`, which ends the caster's `WhileConcentrating` effects on every
  creature; the fight's end clears it (TS `combatEnded`), and turns never end such an effect. Left to D21c: the save on
  damage, ending when the caster drops or is Incapacitated, Bless's minute (TS ends it as the caster's turn of round
  11 starts; `Lasts` counts no rounds) and dropping `concentratingOn` once nothing it keeps up is left.
- Bless's bonus (TS `rollBonus`): `dice.RollBonus` and `Modifier.Adds`; `rolledBonus` rolls each source's dice once,
  in the order the effects came, after the d20 (after both on Advantage), on attack rolls, saving throws and Death
  Saving Throws. TS's filters (weapon only, skill, tool, ability, Concentration saves), `attacksAgainst`, `subtract`
  and passive bonuses: no modelled content.
- Threat (D20b's owed part; TS `roundDamage` with `expectedDamage`'s automatic case): a spell with darts the caster has
  a slot for counts a dart's average as each of the first six foes takes it, averaged over them, times its darts at its
  own level, with no hit chance and no Critical Hits. Bless counts nothing (TS `harms`: no damage). D20b's "the
  wizard's threat differs" is gone: the wizard's threat is TS's (10.5 with a slot, 2.3625 without) and its shipped
  fights begin at TS's share (roadside 0.44755244755244755, rearguard 0.35804195804195804, both on Normal). No wizard
  replay exists, so `ReplayShareTest` gains no row; `ThreatDartsTest` checks those two fight starts.
- After D20c's party policy (merged into this slice; oracle `oracle-dnd-d21b-policy.ts`/`.out`): a party member the
  rules play weighs these spells as TS's judge does (`worth.ts` `worth`, `worthOn`, `spread`, `effectWorth` for a
  `bonus` modifier). All the darts at one creature are worth the damage they take of it; chosen one by one or at the
  weakest, darts go to the creature worth most until it would drop (at a dart's average past its defences), then the
  next. Bless is worth, on each creature it would bless, 0.12 of the greater of that creature's round and half an
  average foe's, for each of its two bonuses, nothing where the caster's own Bless already holds it, on the creatures
  worth most; less the slot's price either way. Choosing one by one is not weighed when the caster would pick no one.
  In the plan of the turn (TS `partyChoice`): a cast spends the action and, levelled, a slot; a spell that begins
  Concentration is passed over while what the caster concentrates on still holds a creature that is not down, and is
  worth half to a caster under two fifths of its Hit Points. Picking (TS `pickPolicy`, `nextPick`): the next pick is
  the creature in reach nearest to dropping once the darts aimed at it strike (any again for darts; for creatures each
  once, and none any caster's Bless already holds), and once all would drop the one with least to spare; with no one
  to add it casts, else turns back. The stabilising rule treats a cast as any action. `Reckoning.Free` leaves out a
  spell with darts that spends a slot. D20c's `PartySpellTest` now uses a cleric knowing Guiding Bolt as its only
  levelled spell, as D20c's oracle did; Guiding Bolt's own worth still lacks its Advantage rider (D20c's deviation).
  The six all-policy replays and the six party replays pass unchanged.
- Earlier slices' tests changed: the cleric fixture knows Bless before its attack spell and the wizard Magic Missile at
  level 1, as the pregens answer them, so `AttackChoiceTest` (three tests renamed) and `DrinkOfferedTest` list those
  options; `SpellTest`, `SpellUpcastTest` and `SrdSpells` build spell attacks through `spellAttack`, and a short range
  now reads "A spell reaches at least 5 feet"; `ChooseCharacterTest` and `ReplayFixture` name the new frames and
  events. The replays and `ReplayShareTest` pass unchanged.
- Tests: 126 new in `MagicMissileOfferTest` (11), `BlessOfferTest` (4), `PickTargetsTest` (22),
  `PickTargetsSamenessTest` (6), `MagicMissileCastTest` (14), `BlessCastTest` (8), `BlessedRollTest` (9),
  `ThreatDartsTest` (6), `SpellAutomaticTest` (15), `ConcentrationTest` (7) and `PartyCastTest` (24). The weakest foe
  for `all` is tested first in the order (equals), last (two goblins), past a charmer and past Total Cover; a dart at a downed target with the first standing foe not the weakest.
- Mutation: 55 mutants against those classes, `AttackChoiceTest` and `DrinkOfferedTest`, plus the control (D22's shop
  refusing an item at exactly the gold left, which only D22's tests may kill): all 55 killed, three after new tests (a
  dart at a downed goblin among three, a bonus to saves alone on an attack roll, a bonus to attacks alone on a save),
  and three on value equality by `PickTargetsSamenessTest`; the control survives. Then 18 on the party's casting
  against `PartyCastTest`, `PickTargetsTest`, `PartySpellTest`, `ThreatDartsTest` and the policy replays, all killed,
  four after new tests (no one left to bless, Bless on an ally weaker than half an average foe, a Bless held only by a
  downed ally).

Owed by later slices (from D21b):
- D21c: saves, aim-area and Sleep, who an area catches past cover and walls (and `walledApart` for any spell), `heal`,
  `tempHp`, `applyCondition`, the rest of Concentration (above), Healing Word with the `slotSpent` mark and one slot a
  turn (`castLeveled` with Quickened Spell, whenever it plays; `castAction` as D16b left it). Every item D21a owed to
  plain "D21" other than Bless is D21c's: effects ending as a turn starts (D11, D13, D14), `concentrationDc` and
  Concentration saves (D17), the rest of saving throws (D19c), Dodge's Advantage on Dexterity saves (D18), Mage
  Armor's Armor Class and `spellMod` (D9b), riders and modifier effects such as Shield (D16b, D17), with Shield turning
  Magic Missile aside, `immuneToCondition`'s producers (D13), the threat of save and area damage (D20b), a spell's gold
  cost (D12, D22) if one of its spells costs gold, and D10's `Damaged` ending the effects that end on damage.
- D20c's leftovers, now D21c's: a healer keeping its last slot (TS `lastSlot`, once a healing spell is known), and
  Guiding Bolt's Advantage rider in its worth (`effectWorth` for a modifier on a foe). (A companion choosing a spell, a
  slot and its targets, which D21a owed D20c, is played here, above.)
- Still owed from D21a and D9b, not reached by D21b's two spells, now D21c's: Guiding Bolt's Advantage on the next
  attack at its target, Acid Arrow's 2d4 at the end of the target's next turn and its half damage on a miss, and
  Healing Word keeping a turn open (D17b and D24a's hand-on).

Deviations (D21c as built, local branch `claude/kotlin-dnd-rules-lane2`; oracles `oracle-dnd-d21c.ts`/`.out` and
`oracle-dnd-d21c-policy.ts`/`.out`, with `oracle-dnd-d21c-realcleric.ts`/`.out` (D21b's policy cases with the real
cleric) run from the worktree with `RE_ROLL_ROOTS=plugins`; mutants `mutate-dnd-d21c.py` with `mutants-d21c-b*.json`,
output `mutate-dnd-d21c.out`):
- Split by content, not by mechanism as first suggested: areas play only for Sleep, which also needs `applyCondition`
  with a repeated save, a second failure, being shaken awake, `endsOnDamage` and Concentration, so all of that is
  D21d's. D21c plays the cleric pregen's other spells: Sacred Flame (a save), Cure Wounds and Healing Word (`heal`,
  Healing Word a Bonus Action), Guiding Bolt's rider, the turn's one slot, and the party's healer.
- Not built (rule 5), for the coordinator: half and full damage on a save and one damage roll shared by several
  targets (TS `scaled`, `rollSharedDamage`; half and the one roll since built by D24e). No played content reaches them: the pregens' spells through level 3 save
  only in Sacred Flame (one foe, nothing on a success) and Sleep (no damage), and the shipped monsters make no save
  attacks. `Resolution.Save` therefore deals its damage on a failure and none on a success. Nor `tempHp` (no pregen spell
  through level 3 gives Temporary Hit Points, so D10's `endsWithTempHp` still has no producer), nor the `castAction` and
  `castLeveled` marks (their readers, phb:feature/bard-college-of-valor-battle-magic and Quickened Spell, are not modelled).
- TS's `saveRolled` is D19c's `RollReported` with `Against.Save`; no new event.
- Model: `Spell.castingTime` (`CastingTime.Action`, `BonusAction`); `Spell.Side` and `Spell.Targets` move up from
  `Automatic`, as a save spell strikes too; `Resolution.Save` (ability, dice, type, a cantrip's upgrade);
  `Automatic.healing` (`Healing`: dice plus the caster's spellcasting modifier, and dice of the same die for each higher
  slot level; a creature spell gives bonuses or healing, never both); `Attack.onHit` (`OnHit.OpenToTheNextAttack`, an
  enum as `spellcasting` cannot see `state`'s `Modifier`); `Character.spellModifier` made public, read through
  `Actor.spellModifier`. `rollSave` takes the target's cover, added to a Dexterity save only (TS `rollSave`'s `cover`).
- The offer (TS `turnOptions`): a spell striking one creature is a click on each creature in reach (TS `count === 1`),
  for each slot as before; Sacred Flame at each foe in reach, the healing spells at each of the caster's side in reach,
  the dying included and the dead not. A spell is offered while the part of the turn its casting time spends is left.
- Casting (TS `castAction`, `payCosts`): the part of the turn, the slot, then in a fight the turn's `slotSpent` mark, then
  the caster's hiding given away. The mark is written for every slot spent, spell attacks and Bless and Magic Missile
  too (their tests now expect it). While it is set no levelled spell can be cast, offered or counted in the threat (TS
  `canAfford`, whose threat keeps the turn's marks). Sacred Flame rolls its damage at the caster's tier first, whether
  or not it lands, then the target saves against the spell save DC, a Dexterity save with its cover from the caster:
  Sacred Flame's text ignores Half and Three-Quarters Cover, but its content says nothing of it and TS adds the cover, so
  it is added here too. Healing (TS leaf `heal`): the dice and the caster's modifier, capped at the room left under the
  maximum (a dying creature's from 0), reported even when 0; nothing, and no dice, on a creature that can't heal. The
  healed amount is kept at 0 or more (TS could report less with a negative modifier; `Healed` can't be negative).
- The turn goes on after acting while a spell can be cast now (TS `runAfterAction`'s `canAfford` over every action), so
  Healing Word keeps a turn open after the action, unless the turn's slot is spent or none is left.
- Guiding Bolt's hit leaves `OpenToTheNextAttack` on its target, from the spell, until the end of the caster's next
  turn, after the damage (and after a defeat it causes); the next attack spends it as Help's opening is spent.
- Threat (D20b's owed part, TS `expectedDamage`'s save case): a save spell counts its tier's average as the foe takes it,
  times the chance the save fails, `(21 + save bonus - DC) / 20` kept to 0..1 (every time when sure), over the foes
  weighed. The real cleric with both slots spent now threatens Sacred Flame's 2.25, not the mace's 2.12625.
- Party policy (D20c's leftovers; TS `partyChoice`, `worth.ts`): the action and the Bonus Action are planned together,
  the two pairs compared with the first winning a tie, the action taken first when it spends the slot. A healer with one
  slot left (TS `lastSlot`: any levelled healing spell known) spends it only on healing. A slot is still spent only on a
  fresh turn, so a cleric with its action spent passes rather than cast Healing Word, as TS does. Healing is worth, on
  one down, the greater of its round and half an average foe's, twice for the player; on one standing, what it keeps it
  standing through at the average heal (dice at `(sides + 1) / 2` and the caster's modifier). Sacred Flame is worth the
  share of the foe's Hit Points it likely takes. Guiding Bolt adds its rider (TS `effectWorth` for `advantage` on
  `attacksAgainst`): its hit chance times 0.15 of the greater of the target's round and an average foe's, over the
  fight's likely rounds, nothing where the caster's own bolt already holds the target. Left out as unreachable or
  equivalent: TS `healWorth`'s guards for the dead and for no healing (no dead creature is offered healing, and every
  heal is positive) and `partyChoice`'s branch for a turn not fresh (such a turn offers only one of its two halves, so
  the plans pick the same).
- Earlier slices' tests changed: `clericPregen` knows Sacred Flame (a `cantrips` parameter) and Bless, Cure Wounds,
  Healing Word and Guiding Bolt, as the pregen answers them (its other cantrips don't play). `PartySpellTest` moved to
  that real pregen with TS's real answers (`oracle-dnd-d21c-policy.out` R1 to R5b, W1 to W3b): fresh it blesses, with
  its Bonus Action spent or at a goblin on 3 it casts Sacred Flame, hurt it casts Cure Wounds before the potion, the
  bolt is worth 0.8056237071093753 (0.9751145301562503 pressed, 1.2033346668750002 with a level 2 slot, as TS with
  Channel Divinity spent, which is not modelled), and the pressed level 3 cleric heals itself with a level 2 slot.
  `PartyCastTest`'s three Bless choices for a shaky or downed-held caster use a cleric knowing only Bless and Guiding
  Bolt, as D21b's oracle did (`aClericKnowingOnlyBlessAndGuidingBolt`); its other values move to the real cleric
  (`oracle-dnd-d21c-realcleric.out`), with three new tests for what the real cleric does there (it heals). Also
  `PartyHealingTest`'s potion worth, `ThreatSlotsTest`, `AttackChoiceTest`'s cleric offers (and `GuidingBoltRiderTest`'s
  mace hit of 5 is the oracle's), the slot mark in
  `BlessCastTest`, `MagicMissileCastTest` and `SpellSlotCastTest`, and `SpellAutomaticTest`'s messages. Every replay,
  six of them the cleric's, passes unchanged.
- Dodge's Advantage on Dexterity saves (D18's owed item) plays here: Sacred Flame's save goes through `rollSave`, which
  already gives it; `SacredFlameTest` checks both d20s are drawn after the d8, the higher first or last.
- Tests: 74 new in `SacredFlameTest` (10), `HealingSpellOfferTest` (10), `HealingSpellCastTest` (11),
  `HealingWordTurnTest` (3), `GuidingBoltRiderTest` (3), `PartyHealTest` (15), `SaveCoverTest` (4), `SpellHealingTest`
  (6), `SpellSaveTest` (4), and in `PartySpellTest` (4), `PartyCastTest` (3) and `ThreatSlotsTest` (1). Each any/first
  question has its deciding element first and later: the bolt's own opening alone and behind the cleric's Help, and the
  healing spell before and after Guiding Bolt in what a cleric knows; the last slot at level 1 and as a level 2 slot.
- Mutation: 49 mutants against those classes and the changed earlier ones, plus the control (D22's shop refusing an
  item at exactly the gold left): 42 of the first 44 killed at once, and the two survivors (the rider's worth where the
  bolt already holds the target, a heal's average die) killed by new tests (`PartySpellTest`'s goblins its own and
  another's bolt opened, `PartyHealTest`'s Healing Word worth on the player at 2); then 5 more on the rider's source and
  position and on the last slot's count and healer, all killed; the control survives.

Owed by later slices (from D21c):
- D21d, as listed above, with Sleep's edges (creatures that don't sleep), `walledApart` for any spell, Shield turning
  Magic Missile aside, effects ending as a turn starts and a spell's duration running out (D11, D13, D14),
  `concentrationDc` and the Concentration save (D17), the rest of saving throws (Sleep's Wisdom saves and their
  repeats; D19c's plain path and Sacred Flame's are built), `immuneToCondition`'s producers (D13), and the threat and
  worth of area spells.
- Still unreached: a spell's gold cost turned into `Coins` (D12, D22), as no pregen spell through level 3 costs gold.
- D24e: half damage on a save and one damage roll for every target (built there). Whichever slice first plays them:
  full damage on a save; `tempHp` and D10's `endsWithTempHp`; the `castAction` and `castLeveled` marks (phb:feature/bard-college-of-valor-battle-magic, Quickened Spell);
  Ray of Frost's slow, Spare the Dying (`stabilize`), Guidance (a bonus to checks) and Light (a zone, D28); a healing
  worth for raising the dead.
- D24c: Channel Divinity in the cleric's threat and choices (the level 3 oracle cases spend it to match).

Deviations (D21d as built, local branch `claude/kotlin-dnd-rules-lane2`; oracles `oracle-dnd-d21d.ts`/`.out`,
`oracle-dnd-d21d-offers.ts`/`.out` and `oracle-dnd-d21d-policy.ts`/`.out` run from the worktree with
`RE_ROLL_ROOTS=plugins`; mutants `mutate-dnd-d21d.py` with `mutants-d21d-c*.json`, output `mutate-dnd-d21d.out`):
- Scope: Sleep with its area and its condition, the rest of Concentration, Bless's minute, and the party's worth of
  Sleep. Mage Armor, Shield and Acid Arrow's rider are split off to D21e. The wizard pregen fixture now knows Sleep
  (`wizardPregen`), so its offers gain `spell:srd52:spell/sleep|aim` after Magic Missile and before Acid Arrow
  (`AttackChoiceTest`, `DrinkOfferedTest`, `MagicMissileOfferTest`, from `oracle-dnd-d21d-offers.out`).
- Model: `Spell.concentration` (the most minutes a spell held with Concentration lasts; Bless and Sleep 1, required
  exactly when what it leaves lasts). `Resolution.Save` now holds `onFail` (`OnFail.Damages`, Sacred Flame's dice;
  `OnFail.Afflicts(condition, worse)`, Sleep's) and an optional `area` (`Save.Sphere(radius)`). `ActiveEffect` gains
  `runsOut` (`RunsOut(actor, round)`, TS `lasts` with `at: start`, the only kind a played spell makes),
  `endsOnDamage`, `shaken` (TS `shake`) and `repeats` (`RepeatedSave(ability, dc, worse)`, TS `repeatSave` with
  `secondFailure`, which Sleep always has together). No new event: TS `saveRolled` is `RollReported` with
  `Against.Save`, and the repeat save, waking and the worse condition are `EffectEnded` and `EffectAdded`.
- Durations (TS `lastsFor`, `expiredEvents` at a turn's start): ten rounds a minute, running out as the caster's turn
  in that round starts, or as any later round starts once its turn was passed over. TS names the creature whose turn
  it is rather than the caster; they are the same for every cast played (no reaction casts yet). The fold of
  `TurnAdvanced` ends them as it ends the other durations, rather than with `EffectEnded` events (since T15 step 4 the
  rules log that ending with `EffectRanOut`, still untold). Bless's effects now
  carry it (`blessedBy`'s default, `BlessCastTest`); Concentration is kept once they run out, as TS keeps it.
- Areas (TS `turnOptions`' area branch, `aimFrame`, `runAimArea`, `aimsFor`, `caughtBy`, `aimScore`, `describeCaught`,
  `resolveTargets`' area branch): offered as `|aim` while the slot and the action are left and a foe is in reach, as
  any spell aimed at foes; then `DndFrame.AimingArea` asks (`AimArea`, a `DndResume`) every square within range on the
  map, row by row, the squares catching the most foes the party knows of first (the fog: an unseen foe is neither
  named nor counted), labelled "F2: catches g1 and g2" or "catches nobody", and back. The answer runs
  `DndFrame.CastInArea`. Creatures are named by id, as D21b's picks are. The policy (TS's aim answer) takes the first
  square that catches a foe, else back. Left out as unreachable: a caster with no square (TS aims at the whole side),
  areas aimed by direction, the caster's own side (Sleep's `choice` catches only foes), the score of a downed foe
  (a foe at 0 Hit Points is dead and out of the pool) and Total Cover from the sphere's centre (a sphere of 5 feet
  reaches only the squares beside its centre, which no wall square can cover wholly; a goblin walled off from the
  caster is still caught, as in TS). `walledApart` needs zones, sealed creatures or winds, none played.
- Casting Sleep (TS `castAction`, the save branch of `resolveAction`, leaf `applyCondition`): the action, the slot, the
  turn's slot mark and hiding given away; Concentration ended if any and begun on Sleep; then each foe caught, alive and
  within 5 feet of the square in the Initiative order, seen or not, makes its Wisdom save (cover added to Dexterity
  only, so none); a failure leaves Incapacitated, while concentrating and a minute at most, ended by damage or a shake,
  saved against again. Not modelled, none reachable: the creature types that never sleep (no shipped monster is an elf,
  construct or undead), condition immunities, Legendary Resistance and the other rescues of a save.
- Afflictions (TS `runFinishTurn`'s repeated saves, `shakeable`, `shakeEvents`, the Damaged reducer): at the end of
  its turn the sleeper saves again (`savedAgain`, before `TurnAdvanced`): a success ends Sleep's effects on it, a
  failure ends them and adds Unconscious with no `runsOut` and no more saves, ended by Concentration, damage or a shake
  as before (TS's worse effect keeps `endsOnDamage` from `secondFailure` and `shake` from the first; Sleep has both).
  TS's guards for a creature down, a fresh effect (`FRESH`), several effects of one source and a worse condition it is
  immune to are left out: an enemy down is dead, Sleep is cast on the wizard's turn, a recast ends the old one first,
  and no goblin is immune. Any damage above 0 ends the effects that end on damage (the fold of `Damaged`). With its
  action a creature may shake an ally within 5 feet held by such an effect (`TurnChoice.Shake`, "Shake g1 out of it",
  offered after Dodge as TS does), ending each such effect. No policy chooses it: TS's monster policy shoots or
  strikes instead (oracle K4), and no foe can put the party to sleep.
- Concentration (TS `concentrationFrame`, `runConcentrationSave`, `concentrationDc`): a hit that hurts a concentrating
  creature is followed by `DndFrame.ConcentrationSave` (DC half the damage dealt, rounded down, 10 to 30), before the
  hit's mastery and the look at the fight. The damage is what the party member takes after the difficulty's share, as
  TS's `dealt`; no shipped hit gets past the floor of 10 either way, so no test tells them apart. A creature down by then loses it with no roll; else a Constitution save,
  Bless's die added, loses it on a failure. Only `ApplyHit` raises it: only the party concentrates, and nothing else
  hurts the party (no foe casts, darts and Sacred Flame strike foes, masteries are the party's). Left out: Mage
  Slayer's Disadvantage, arcana-unleashed:feat/boon-of-the-iron-mind, phb:feat/war-caster and the arcana-unleashed:item/ring-of-dedicated-focus. Losing Concentration to a
  condition (TS `focusLost`) has no producer: nothing the foes do Incapacitates the party.
- Party (TS `worth`'s `AIM_AREA` branch, `worthOn`'s save case, `effectWorth`'s `applyCondition`, `saveChance`): Sleep
  is worth, aimed as the policy aims it, for each foe caught the chance its save fails times 0.9 of the greater of its
  round and a quarter of an average foe's, lasting a round (it ends on damage) over the fight's likely rounds; nothing
  on a foe already Incapacitated by name (an Unconscious one still counts, as TS's `hasCondition` reads the name), less
  the slot's price. `saveChance` is now shared with the threat of a save. It begins Concentration, so it is not weighed
  while what the caster concentrates on holds a foe up (`concentrates` now reads `Spell.concentration`). Its threat is
  0, as TS counts only damage. Every oracle case has Magic Missile beat it (2.598 against 2.235 for three goblins in a
  row). Not built, unreachable: Magic Resistance's Advantage on the save, and a harmful area catching friends.
- Not built (rule 5), for the coordinator: half and full damage on a save and one damage roll shared by several
  targets (half and the one roll since built by D24e), `tempHp` and `endsWithTempHp`, and the `castAction` and `castLeveled` marks. No shipped monster makes a
  save attack (the adventures field only goblin warriors and commoners), no pregen spell through level 3 deals save
  damage to several or gives Temporary Hit Points (Aid raises the maximum), and the marks' readers (phb:feature/bard-college-of-valor-battle-magic,
  Quickened Spell) are not modelled.
- Tests: 63 new in `SleepCastTest` (8), `SleepAimTest` (11), `SleepingTest` (19), `ConcentrationSaveTest` (12) and
  `PartySleepTest` (13), and the offers in three earlier tests; `wizardPregen` takes the `levelled` spells it knows. The
  aim is tested with the best square first and the dead and unseen goblins left out; the worth with the goblin already
  asleep first, in the middle and last, and a harmless goblin second; Sleep among a goblin's effects first and last
  (Prone before it) for the shake, waking and the save at the end of its turn; Concentration held and let go for a
  wizard knowing only Sleep, which casts it on three goblins in a row (`oracle-dnd-d21d-policy.out` S13 to S15).
- Mutation, counted by D21d's five classes and the four earlier ones it changed (`AttackChoiceTest`,
  `DrinkOfferedTest`, `MagicMissileOfferTest`, `BlessCastTest`) only: 51 mutants and the control (D22's shop refusing
  an item at exactly the gold left), which survives. An earlier run found two survivors that showed unreachable code,
  removed (a downed foe's score and worth: a foe at 0 Hit Points is dead and out of the pool), and four killed by new
  tests (shaking an awake ally, a shake ending only Sleep, the frames after a hit on a creature not concentrating, a
  harmless goblin's quarter of an average foe). On the final run 48 are killed, one that no longer applied was rewritten
  and killed, and Concentration not read by the party's policy was killed by the wizard knowing only Sleep. One is
  explained: a save raised on 0 damage, as a hit always hurts a concentrating party member.

Owed by later slices (from D21d):
- D21e: Mage Armor (an Armor Class of 13 and the Dexterity modifier while unarmoured, 8 hours) and its worth; Shield as
  a reaction to being hit, +5 Armor Class until the caster's next turn starts, taken unasked as the player's other
  reactions are, and its worth; Acid Arrow's 2d4 at the end of the target's next turn and its half damage on a miss;
  Shield of Faith and Aid, and the wizard's Comprehend Languages, if the pregens' level-ups learn them by then (D25).
- Still unreached, whichever slice first plays them: Sleep's creature types that never sleep, condition immunities
  (D13's `immuneToCondition`), Total Cover inside an area larger than 5 feet, the turn's creature rather than the caster
  in `runsOut` (a reaction cast), Concentration lost to a condition (`focusLost`), and the items above.

Deviations (D21e as built, local branch `claude/kotlin-dnd-rules-lane2`; oracles `oracle-dnd-d21e.ts`/`.out` and
`oracle-dnd-d21e-policy.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`; mutants `mutate-dnd-d21e.py` with
`mutants-d21e-*.json`, output `mutate-dnd-d21e.out`):
- Scope: Mage Armor, Shield and Acid Arrow's rider, with the party's worth of each. The wizard pregen fixture now knows
  Magic Missile, Shield, Sleep and Mage Armor (`WIZARD_LEVELLED`, the pregen's order), so its offers gain
  `spell:srd52:spell/mage-armor|player` after Sleep (`AttackChoiceTest` (two, one renamed), `DrinkOfferedTest`,
  `MagicMissileOfferTest`). No wizard is in any replay, and every replay and policy test passes unchanged. Shield of
  Faith, Aid and Comprehend Languages stay with D25, as no pregen fixture learns them yet.
- Model: `Spell.CastingTime.Reaction`; `Resolution.Automatic.ward` (`Ward.BaseArmorClass(base)`, 10 or more, Mage
  Armor's 13; `Ward.RaisedArmorClass(bonus)`, 1 or more, Shield's 5), creatures struck without darts given exactly one
  of bonuses, healing or a ward; `Resolution.Attack.onHit` is now sealed (`OpenToTheNextAttack`,
  `DamageAtItsTurnEnd(dice, type)`) and `Attack.halvesOnAMiss`; `Spell.laterDamageWith(slot)` adds the upcast dice to
  the later damage as to the hit (TS `scaling.ts`'s `lingeringDamage`). Modifiers `ArmorClassBase`, `ArmorClassBonus`
  and `DamageAtTurnEnd(dice, type)`; `ActiveEffect.modifier`. Frames `TurnEndDamage(actor, source)` and `FinishTurn`;
  `ApplyMiss` carries the slot. `equipment.armorClass` takes the unarmoured base (10 by default).
- Armor Class (TS `bestAc`): a character wearing no armour takes the better of its own and each base an effect gives
  (13 plus Dexterity, the shield's bonus as ever); in armour the base is ignored (the rogue in leather keeps 14); then
  each raise is added. TS adds a raise once per source; no source played leaves two raises on one creature (a second
  Shield needs a Reaction the first's turn gives back only as it ends), so the sum is plain (its mutant was equivalent).
  Corrected by #261 item 13 below: two clerics' Shield of Faith on one creature are two raises from one source, and
  Armor Class now counts a source once.
  The attack roll, the threat and the gear policy all read it, so foes' threat and every worth follow a ward (TS too).
- Mage Armor (TS `castAction`, leaf `modifier`): offered and cast as Cure Wounds is, a touch at each of the caster's side
  in reach, the dying included, armoured or already warded or not (TS checks neither), no higher slot offered. It
  spends the action, the slot and the turn's slot mark, gives the caster's hiding away, begins no Concentration (a Sleep
  held stays held), and leaves `ArmorClassBase(13)` lasting until ended. TS writes 8 hours (round + 4800) and its fight's
  end clears a friend's long spell; the fight ends long before, and the fold of the fight's end clears it here, so no
  `runsOut` is written. TS's `castAction` and `castLeveled` marks stay unwritten as before.
- Shield (TS `reactionFor`, `runAfterReaction`, `recheckHit`): when an attack roll hits a creature that knows a spell
  cast with the Reaction raising its Armor Class, with its Reaction, a slot of any level and no Incapacitating condition,
  not on a Critical Hit, and the total (the report's, against the Armor Class with cover) is below that Armor Class
  and the raise, it is cast: the Reaction, the lowest slot left (a level 2 one once level 1 is spent), then
  `ArmorClassBonus(5)` until the caster's next turn starts. The turn's slot mark neither stops it nor is written (TS
  `canAfford` checks the mark only for a spell cast on its user's own turn), and no hiding is given away. The roll stays
  reported as a hit, and the attack then misses: what a miss sets off follows (nothing for a goblin's), no damage die
  is drawn. Deliberate difference, as the plan said: TS asks the player (`dnd5.5e:reaction:player`, "Take the hit");
  here it is taken unasked whenever it turns the hit, which is what TS's policy answers for a companion and a bot, so
  companions match TS exactly. TS's `isDown` guard is left out: an attack at a creature down goes to the first foe
  still standing, so no warded creature is ever down. Shield turning Magic Missile aside: no foe casts it. Shield has
  no worth: TS gives a reaction none, and its policy always takes it. Its targets (one of the caster's side within 5
  feet, TS `self`) are never read, as a spell cast with the Reaction is never offered on a turn; it wards its caster.
  It writes no `runsOut` (it lasts until the caster's next turn starts), so D21d's item about the turn's creature in
  `runsOut` for a reaction cast stays unreached.
- D18b's owed item (TS `movement.ts`): a creature that knows a spell cast with the Reaction makes no Opportunity Attack
  with a bare Unarmed Strike (the wizard with nothing to hand), whether or not it has a slot left, as TS.
- Acid Arrow's hit (TS `onHit` modifier `lingeringDamage`): after the damage, even a defeat, it leaves
  `DamageAtTurnEnd(2d4 Acid)` (3d4 with a level 3 slot), never doubled by a Critical Hit, until the end of the caster's
  next turn. Its miss (TS `runApplyMiss`, `missDamage: half`): half the slot's dice all told, rounded down, through
  `ApplyMiss` as Potent Cantrip's; a miss kept after Heroic Inspiration is offered deals nothing, as TS.
- Turn's end (TS `endOfTurn`, `lingeringFrames`, `runLingeringTick`): for a creature not dead, one `TurnEndDamage` frame
  for each source of such damage on it, then `FinishTurn` (the repeated saves, the turn passing and the stand-off, as
  `EndTurn` did). A tick rolls the dice, deals them as any damage, ends every effect from that source on the creature,
  then looks at the fight: a goblin dropped by its acid with another standing lets the turn pass; the last one dropped
  ends the fight and no turn passes. The acid comes before the repeated save, so a sleeper's acid wakes it first (an
  acid-immune sleeper loses the acid unhurt and then saves). Left out: TS's save against a tick, `near`, the caster's
  mastered dice and the Concentration save after one (only foes take acid; no foe concentrates), a tick on a creature
  dead by then (the frame is queued only for a creature alive, and only one source plays).
- Party (TS `worth.ts`): Acid Arrow's rider is worth its hit chance times what three quarters of the later dice's
  average, as the target takes it, are as a share of its Hit Points (TS `modifierWorth` `lingeringDamage` with a span of
  one round); nothing where the caster's own acid already burns it, but counted where another's does. The threat and
  likely damage ignore the rider and the half on a miss, as TS. Mage Armor is worth a twentieth of an average foe's
  round (TS `acFormula`, lasting the fight), nothing where the caster's own already holds the creature, less the slot's
  price; never worth the slot in any oracle case (-0.583 for a level 1 wizard before a goblin), so the companion still
  casts Magic Missile. A ward raised with the Reaction is never weighed (it is never offered on a turn).
- Tests: 79 new in `MageArmorOfferTest` (8), `MageArmorCastTest` (9), `ShieldReactionTest` (17), `ShieldWardTest` (5),
  `AcidArrowHitTest` (4), `AcidArrowMissTest` (5), `AcidArrowTurnEndTest` (8), `PartyWardTest` (6), `PartyAcidTest` (8),
  `SpellWardTest` (7) and `OpportunityAttackerTest` (2); `SpellAutomaticTest` (one renamed) and `SpellHealingTest` take
  the new message; `MADE_UP_GOBLINS` gains an acid-immune goblin. The reaction's edges: a total of 12 (the Armor Class),
  14, 16 and 17 (five above), a Critical Hit below 17 (a goblin worn out by Exhaustion), the Reaction, slots, the slot
  mark and Incapacitated, cover added, and a hit redirected from a downed ally.
- Mutation, counted by D21e's own classes and the earlier ones it changed: 58 mutants and the control (D22's shop
  refusing an item at exactly the gold left), which survives. 53 killed, six after new tests (the worn-out goblin's
  Critical Hit, the rogue in leather, half cover, the redirected hit, the acid-immune sleeper and the dead goblin's turn);
  two equivalent (a base replacing a better Armor Class, never better unarmoured; the last reaction spell first, as the
  wizard knows one); three showed unreachable code, removed (Shield's `isDown`, a tick's second dead check, the raise
  once per source). Taken before the fast-forward to D24e (d793c2a8); the five in the files that merge touched (the
  half on a miss three times, the ward's cast twice) were run again after it, all killed, the control surviving.
  `PotentCantrip.kt` is now `HalfDamage.kt`, holding D24e's half on a save beside the half on a miss.

Owed by later slices (from D21e):
- D25: Shield of Faith, Aid and Comprehend Languages once the pregens' level-ups learn them; the `castAction` and
  `castLeveled` marks as before.
- Whichever slice first plays them: asking the player before a reaction (S11 or a decision, as TS does for Shield);
  Shield turning Magic Missile aside; two casters' acid or raises on one creature; a save, `near` or mastered dice on
  damage at a turn's end, and the Concentration save after it; Mage Armor's 8 hours outside a fight.

**D22. Treasure, gear, potions and the shop.** Size M.
Scope: the `treasure` effect and the gear decision after it (equip, stow), drinking a potion in and out of a
fight, the shop (stock, prices, discount, buying and selling), `HasGold`/`SpendGold`.
TS: `gear.ts` (`treasure`, `gearOptions`, `changed`, `gearStep`/`gearAnswer`, `drink`, `useItem`; not attunement,
replicate, study, coat, store-spell), `shop.ts` (all), `scene.ts` (`spendGold`, `hasGold`), `schemas/items.ts`
(gear with healing; magic item only as "has no price"), `policy.ts` (`gearPolicy`).
Types: `Item.Gear`; `class Loot(gold, items, goldEach)`; `class Shop(merchant, stock, discount 0..100)`; effects
`Treasure`, `Shop`, `SpendGold`, `Drink`; predicate `HasGold`; frames `GearStep`, `ShopStep`, `UseItem`; events
`TreasureFound`, `GearChanged`, `Traded`, `ItemUsed`, `GoldSpent`.
Depends: D12, D13 (D17 for drinking in a fight). Scene actions from the sheet need S10.
Oracle: goblin-ambush's two shops and its treasure, each option answered; `buyPriceCp`/`sellPriceCp` tables;
`tests/shop.test.ts`, `tests/gear.test.ts` shipped cases.
Edge cases: a discount applies to non-magic items only; a magic item cannot be sold; limited stock runs out
(`shopBought`); can't afford → not offered; `goldEach` times living characters; spending capped at what the party
has; the answer is re-checked against the options offered.
Note: the Ring of Protection in the rearguard loot needs attunement to matter. Attunement is D-late (magic items);
until then the ring is found and carried and does nothing — record as an owed item, and check with the oracle
that TS also needs an attune step before it counts (it does: `canAttune`).

Deviations (D22 as built, on lane 2; oracle `oracle-dnd-d22.ts`, its sections named below):
- Built: `equipment.Item(name, cost?, healing?)` with `resale` (half the cost rounded down, null at nothing);
  `Rulebook.of` takes every item (`items`, empty unless given) and answers `item(id)`; `treasure.Coins` gains `times`,
  ordering and `toString` as TS's `coins` ("12 gp, 5 sp", "0 gp"); package `shop`: `Merchant` (a non-blank name, the
  key what was sold is kept under) and `Shop(merchant, stock, discount 0..100)` with `Shop.Stock(item, price?,
  quantity >= 1?)` and `priceOf` (stock price else the item's cost, less the discount, rounded half up, in `Long`);
  effects `Treasure(gold, items, goldEach)`, `SpendGold`, `VisitShop` (the plan's `Shop`, renamed so it does not
  shadow the class) and `Drink`; predicate `HasGold`; frames `GearStep(step, gold, items)`, `Equip`, `CarryOn`,
  `ShopStep(step, shop)`, `Buy`, `Sell`, `LeaveShop`; resumes `GearChoice` and `ShopChoice`; events `Traded` and
  `ItemUsed`; `DndState.shopBought`; `TurnChoice.Drink`; `Amount.doubledAverage`.
- The fight's loot (D14b's owed gear step) is followed by the gear step: `fightOver` now returns the whole result,
  the `TreasureFound` and next the `GearStep`, as TS's `checkCombatEnd` calls `treasure` ("a won fight's loot").
- Deliberate differences from TS:
  - One flat `Item`, not the plan's `Item.Gear` beside a magic item: the shipped Potion of Healing is a `magicItem`
    with a cost and healing, and nothing this slice reads tells gear from a magic item. The plan's edge case "a
    discount applies to non-magic items only" is not TS: the merchant's `discount` takes off every price, the potion's
    too ("buy prices": 2.5 gp at 20% off is 2 gp); only the party's own discount (TS `partyDiscount`, `shopDiscount`
    passives such as phb:feat/crafter) spares magic items, and no shipped content has one, so it is not modelled. "A magic item
    cannot be sold" is "an item with no cost fetches nothing" (`sellPriceCp`), which `resale` keeps.
  - A stock price is `Coins`. TS takes gold pieces as a float and rounds `price * 100` (0.005 gp is 1 copper, 12.345
    gp is 1235): that conversion is the content adapter's.
  - The gear step after a find offers only `equip:`, as TS's `found` step does (it never offers `stow:` nor
    attunement). Stowing and the gear step with nothing found are read only by the sheet (S10) and the short rest's
    gear option: D23.
  - Fractional gold: `spendGold` and `hasGold` take whole gold pieces from 1 (zod `int().min(1)`), and every purse
    TS can reach sits on the copper grid, where its `round(x * 100) / 100` is exact ("gold folded": 9.99 gp sells for
    1 copper to 10 gp and buys for 999 copper to 0.01 gp; 123456.78 gp less 100000 is 23456.78). So D12's and D13's
    owed rounding for a scene's fare does not arise and is closed; `Coins` cannot hold an off-grid amount. D21's
    costs (`combat/effects/costs.ts`) stay owed. `SpendGold` and `HasGold` take any amount above none, as `Coins`;
    whole gold pieces are the adapter's to give.
  - The policy leaves a shop. TS's bot never asks its policy at a shop: a shop decision is not among its `tactical`
    ones, so the bot picks an option at random (`engine/tools/bot.ts`). Asked directly, TS's `decidePolicy` falls
    through to its turn policy and takes the last option ("policy": it sells the shield the fighter wears).
  - Drinking in a fight emits `ItemUsed` with the healing, not through a `UseItem` frame: TS's frame exists so darts
    and rolls that look the action up again find the item; a potion's events come out in the same order either way.
  - A potion at full health is not offered (TS offers it hidden, for older saves; saves are a clean break). The turn
    still waits on it, as TS's `runAfterAction` counts any affordable action: a wizard at full health with its
    action spent and a potion at hand is asked, with only the end of its turn to choose ("a wizard's turn").
  - The answer to a gear step is checked against the options offered by the decision (the kernel's `Decision`);
    TS's `gearAnswer` does not check it (an `equip:` of a ring not offered still stows). The shop re-checks a
    purchase or sale against what is on offer when it runs, as TS's `shopAnswer` does.
- Order the potion comes in a turn's options: where it was come by among the weapons at hand, before the Unarmed
  Strike and spells (TS lists a character's actions by its distinct items at hand, potions and weapons alike).
  TS's Second Wind sits between them, which comes with D24a.
- Tests: 143 new (`TradedTest` 8, `ItemUsedTest` 3, `CoinsToldTest` 1, `CoinsTimesTest` 6, `ItemTest` 4,
  `MerchantTest` 3, `ShopPriceTest` 7, `ShopTest` 5, `TreasureTest` 10, `FoundGearTest` 12, `EquipTest` 8,
  `GearPolicyTest` 17, `DrinkTest` 9, `DrinkOfferedTest` 8, `DrinkInFightTest` 10, `ShopWaresTest` 11, `TradingTest`
  11, `PurseTest` 6, `LootGearTest` 4), all values from the oracle. The shared rulebook of the tests now has every
  item (`SrdItems.catalogue`), so the rearguard replay plays its gear step; its log is unchanged.
- Mutation (`mutate-dnd-d22.py`, outputs `mutate-dnd-d22-*.out`, the final run `-f1` to `-f3`): 81 mutants against
  D22's 19 test classes, the control (D14b's stand-off rounds) surviving as it should, 79 killed, one equivalent. The
  first run of the first 78 killed 71: one did not compile and was replaced, and of the five survivors four were
  killed by tests added for them (gold for each member and an enemy character; the gear step's gold after
  `goldEach`; gear in the pack from an earlier find; two dice that average more than one larger die). The equivalent
  one: "a better weapon at a worse Armor Class" can't arise from one item put on, since armour never changes a
  weapon's hit and a weapon never changes the Armor Class. The best weapon at hand is tested with the deciding weapon first, last and
  weakest (mutants 78 to 80). Putting on a shield stows the shield worn, which with the one SRD shield can't be told
  from keeping it.

After review (D22, value equality): every frame and resume D22 adds compares by value, so a seed replayed twice gives
equal logs: `GearChoice` and `ShopChoice` gain `equals` (the frames, `Shop` and the offers already had it).
`SameAskedTwiceTest` (5): the same find's gear step and the same wares asked twice are equal, and the same answer is
the same frame; another discount or another find is not. Each of the two `equals` removed fails it.

Owed by later slices (from D22):
- ~~S10 (scene actions from the sheet)~~: built with S10 (`sceneGearActions`, `ChangeGear`).
- D23: `stow:` and the gear step with nothing found (the short rest's gear option).
- D36: attunement (its smallest part built with S10: attuning at rest, the limit, AC and save bonuses; the Ring of Protection is found and carried and does nothing; TS also needs the attune step
  before its +1 counts, "the ring of protection": AC 19 carried, 20 attuned), curses that bind an item (`boundTo`,
  which hides a sale and a stow), an item's pools rolled as it is found or bought (`gainRolls`).
- `Item.Id` (owed by D12): still the kernel's `ContentId`. The rename touches `Actor.Inventory`, the events, the
  encounter's loot and the pregens, files the combat lane edits at the same time: a decision for the coordinator,
  once both lanes are integrated.
- The party's own shop discount (`partyDiscount`, phb:feat/crafter): with the slice that plays that feat's passive.
- Tool checks and tool proficiency (passed on by D13): no shipped adventure has a tool check; D42 (tools).
- Content checks of the items a treasure or a shop names (TS `checking loot`): the YAML adapter.
- `Rulebook.of`'s `items` defaults to none so the rulebooks built before D22 stay as they were, but a rulebook with no
  items fails the first gear step after a find or any shop (`itemNamed`): the YAML adapter, which gives every item,
  or the integration drops the default.

**D23. Rests.** Size M.
Scope: which rests are on offer, a short rest (spending Hit Dice by decision, companions spending theirs), a long
rest, what each gives back, and the hours that pass.
TS: `rest.ts` (`availableRests`, `shortRestStep`/`Answer`, `companionsSpend`, `finishRest`, `recovered`,
`rechargeAmount`), `trait-rules.ts` (`hitDieRoll`, `hitDieHealing` plain), `state.ts` (`rested`, `restFinished`,
`timePassed` basic folding, `REST_HOURS`).
Types: effects `ShortRest`, `LongRest`; frames `ShortRestStep`, `CompanionsSpend`, `FinishRest`; events `Rested`
(carries what was recovered — the outcome), `RestFinished`, `TimePassed`.
Depends: D12, D13; kernel S10 (`rests`).
Oracle: `recovered` for each pregen's resources; a short rest with scripted hit dice; a long rest from a hurt,
spent state; `tests/hit-points.test.ts` shipped cases.
Edge cases: a hit die heals die + CON, at least 1; a long rest gives back half the hit dice (pin the rounding in
the oracle); no rest in a fight; long rest heals to full and lowers exhaustion by one; the 24-hour wait label.

Deviations (D23 as built, on lane 2, stacked on D22; oracle `oracle-dnd-d23.ts`, its sections named below):
- Built without the rest offer (S10's `rests` is not in the kernel yet): effects `ShortRest` and `LongRest`; frames
  `ShortRestStep`, `SpendHitDie`, `GearWhileResting`, `CompanionsSpend`, `FinishRest(rest)`, and the gear step at
  rest `GearAtRest(step)` with `Stow` (D22's owed `stow:`); resume `ShortRestChoice(die?, gear)`; events
  `Rested(actor, rest, maxHp, spent)` and `RestFinished(rest, hours)`; `DndState.sinceLongRest`; package `rest` with
  `Rest { Short(1 hour), Long(8) }`; `CharacterBuild.hitDice` (in the order the levels were taken); and the rest
  policy (spend while it may, then change gear when a change makes the character better, then finish).
- D12's owed typed resource keys: `Actor.Resource` is sealed, `HitDice`, `SpellSlot(level 1..9)` and `Pool(name)`,
  parsed from the names the content gives (`hitDice`, `slot:N`, anything else); `of`, `parse` and `toString` keep
  D12's names, so its tests stand. A `slot:0` or `slot:10` is a pool, as TS keys only ever name slots 1 to 9.
- D22's gear step is now two moments under `DndFrame.ChoosingGear`: `GearStep` (a find) and `GearAtRest`.
  `GearChoice` holds `GearChoice.Change.Equip` and `Stow`; `Equip` and `Stow` carry the moment they ask again. The
  file `FoundGear.kt` became `Treasure.kt` and `ChangingGear.kt`. At rest each item offers putting on, then
  stowing, item by item in the order first carried ("the gear step with nothing found").
- Human Resourceful: a long rest gives each member a feature names Heroic Inspiration (TS `restInspiration`, the
  `human-traits` feature every SRD pregen has: "finishing a rest", two `inspirationGranted`). `Species` gains its
  `traits` (features, empty unless given), the build's passives take them first, as TS does, and
  `Passive.InspirationAfterRest(rest)` is the self-only variant the human plays. D9b's two tests that list the
  fighter's passives now start with it, and the shared `HUMAN` test species has the trait.
- Deliberate differences from TS:
  - The gear step at rest is told "Change your gear.": TS adds "You are attuned to N of 3 items.", which is D36's.
  - What a rest gives back is a long rest's Hit Dice and spell slots; a feature's own uses come back by its resource
    definition's recharges (TS `resourceDefs`, "recovered": Second Wind one on a short rest, all on a long one;
    Arcane Recovery's slots on the wizard's short rest), which no Kotlin feature has yet: D24a (Second Wind), D24d
    (Arcane Recovery). Pact Magic's short-rest slots: with the first Pact Magic class. Until then a short rest gives
    nothing back and a pool stays spent through a long rest.
  - The plan's "a long rest gives back half the hit dice" is not TS: the oracle gives back all ("recovered":
    `hitDice` is cleared on a long rest).
  - No `TimePassed`: its producers are a scene's hour (S10 `sceneEntered`) and the environment (D42), and what it
    folds, a dead member's hours and effects that linger, has no reader yet. Effects that linger past a fight (D11's
    owed `lingers`, D14b's) can't exist: every effect ends with the fight and nothing adds one outside it, so a rest
    has none to end; the slice that brings an effect outlasting a fight brings `lingers` and what rests do to it.
  - No rest in a fight and the 24-hour wait's label belong to the offer (S10); `sinceLongRest` is what the wait
    will read ("hours since the last long rest").
  - Not modelled, each with its slice: phb:feat/chef's meal, Sewer Plague's halved dice and a disease's hampered rest (D42),
    regeneration over the hour, temporary Hit Points or inspiration for allies as a rest ends, astarions-book:feat/vampire-s-plaything's item,
    phb:feature/wizard-diviner-portent, familiars and companions found again (D26), shorter long rests (`restHours`, Trance), Memorize Spell's
    swaps, a long rest's `keepHp` and `exhaustionFloor` (D42). No SRD pregen has any of them.
- Tests: 68 new (`RestedTest` 6, `SinceLongRestTest` 2, `ResourceKindsTest` 5, `ShortRestStepTest` 13, `HitDieTest`
  11, `CompanionsSpendTest` 8, `FinishRestTest` 5, `GearAtRestTest` 9, `RestPolicyTest` 6, and 3 in
  `SameAskedTwiceTest`: the short rest and the gear at rest compare by value), every value from the oracle.
- Mutation (`mutate-dnd-d23.py`, outputs `mutate-dnd-d23-*.out`): 56 mutants against D23's test classes, the control
  (D22's resale rounding) surviving as it should, all 55 others killed. One survived the first run, the Hit Die
  rolled always being the first: scripted dice can't tell a d8 from a d10, so a test on seeded dice was added.

Owed by later slices (from D23):
- ~~S10: the rest offer and the sheet's gear actions~~: built (S10 in D&D, below).
- Feature recharges at rests (D24a Second Wind, D24d Arcane Recovery), and Pact Magic's short-rest slots.
- `TimePassed`, lingering effects ended by rests, and a dead member's hours: their slices (S10, D42, the slice of the
  first effect that outlasts a fight).
- Spells or features that give a short rest's benefits (TS `shortRestFor`, `givenDice`): their slices.
- D36 (from the other Mac's second review, item 10): a carried magic item that needs attunement and is not attuned (the
  rearguard's Ring of Protection) changes the Short Rest. TS offers finish or gear and lets the character attune it;
  Kotlin's `hasGearToPutOn` (`ChangingGear.kt`) counts only things to put on, so it skips the choice. Built with S10:
  `hasGearToChange`.

**S10 in D&D: the rests offered, the camp's gear, and the smallest attunement.** Built on `claude/kotlin-rests` with the
engine's S10 (`engine-slices.md`, section 53). Oracle: the old game's traces of seed `u8a` through the camp (the short
rest, the gear, attuning the Ring of Protection, done, finish), seed `s10f` (a short rest spending Hit Dice) and `s10f`
with `rest:long`.
- `DndSystem.rests` (`restsBetweenChoices`): none in a fight; otherwise "Short rest (1 hour)", small print "Spend Hit
  Dice to heal", and "Long rest (8 hours)", or "Long rest (wait N hour(s), then 8)" less than a day after the last one
  (read from `sinceLongRest`), small print "Restore HP, Hit Dice and spell slots". The wait is told, not added to the
  rest's hours, as the old game did. The rests' small print is `DndView`'s, keyed by the offered id and only for an
  option the decision marks a rest.
- `DndSystem.sceneActions` (`sceneGearActions`): outside a fight, once the hero has a build, one change of gear for
  each item, as its sheet row's one answer (put on before stowing, in the order carried), attuning and ending an
  attunement only where the scene leaves time to rest (`needsRest`); and a potion to drink while the hero is hurt. The
  effect `DndEffect.ChangeGear(change)` makes the change and asks nothing more.
- Attunement, the smallest the recordings need (D36's first part): an item's `attunement` and its `bonuses` to Armor
  Class and saving throws are read from content (`EquipmentFile`); `Actor.attuned`, folded from `GearChanged.attuned`;
  the gear step at rest offers `attune:` (limit 3, `ATTUNEMENT_LIMIT`) and `unattune:` after the gear, and is told
  "Change your gear. You are attuned to N of 3 items." (D23's owed prompt); a found item is never attuned in the find's
  gear step, as before. An item at hand adds its bonus, when it needs no attunement or is attuned (`itemBonus`): the
  Ring of Protection gives AC and every save +1 only while attuned. The short rest offers the gear to a character that
  could only attune (D23's owed item 10, `hasGearToChange`). The rest policy attunes to what it can and never ends an
  attunement.
- The sheet: an Attunement row "N of 3" after Carrying when an item is attuned or attunable; an attunable item's row
  says "Attuned" or "Not attuned" and answers "Attune" or "End attunement", hinted "Attune where the party can rest",
  or "Already attuned to 3 items" at the limit; a companion's offers nothing.
- Deliberate differences, each with its owner:
  - A potion at full health is never offered between choices (settled with U10); the recorded camp keeps it hidden
    among the options, which the comparisons leave out.
  - Not played yet, each reported `NotPlayedYet` where content holds it or with its slice: curses that bind an item
    (`boundTo`), who may attune (`attuneBy`), an attunement's save, an item's passives and extra attunement slots
    (D36); bonuses to attack, damage, spell attack, spell DC, checks and proficiency, and bonuses with a condition
    (`unarmored`, `class`, `weapons`) (D36).
  - Camp casting (`cast:<actor>:spell:…`, the companions' Guidance and rituals) and swapping answers: D43. D&D's
    `sceneEntered` (a dead member's hours, the scene's hour): D43 and D42.
  - The familiars a long rest finds again (`familiarFound`): D37. ~~A companion's name in the long rest's words~~: built
    with S8 ("Sera finishes a long rest.").
- Saves: `every-dnd-kind.json` is written anew, as each slice that adds kinds does: the new kinds, and the dying
  cleric's actor record gains `attuned` (two items), as it gained the effects added since the first golden save. The
  first golden save, `every-dnd-kind-as-first-saved.json`, is unchanged and still reads, with no `attuned`.
- A dying character's Death Saving Throw adds what its magic items add to every save, as the old game's did: the
  attuned ring turns a natural 9 into a success at 10 (`AttunementTest`; fix round).
- Proved: `DiceRolledOnDndTest` replays `u8a` through the camp's five answers, every die each answer rolls the old
  game's (the camp draws none), the camp's decisions, their prompts ("You are attuned to 1 of 3 items." at
  `dnd5.5e:gear:5:1`), options and events answer by answer; `RestedOnDndTest` (5) the
  short rest's Hit Dice on `s10f`, its prompts and options, the finish's events, and the long rest's.
- Turned on: `RecordedMomentsTest`'s short rest's choices and the rolls' count (moved from the awaited tests), and
  four new comparisons, the hero's and the companions' sheets while the gear is changed and after the rest, but for
  what is not played (`UNPLAYED_AT_THE_CAMP`: Alert's swap, reading a scroll, Guidance, D43);
  `DndBlackBoxPartsTest`'s rest-and-sheet log and smart-hard-bot-0's party (the ring's AC now agrees).
- Still waiting, each an ignored test naming its owner: the fight's sheets in every row (Alert, Lay On Hands, Giant
  Ancestry, Hunter's Mark, Powerful Build, a scroll, the story's spells), the camp's sheets in every row (D43, a
  scroll), and the companions' names in the rolls (S8; S8 removed the name mapping, so `RecordedMomentsTest`'s
  every-roll comparison now checks them and the awaited copy is gone).
- Tests: `AttunementTest` (10), `BetweenChoicesTest` (8), `GearAtRestTest`'s prompts, `EquipmentReadTest` (2),
  `EquipmentNotPlayedTest` (2), the save fixtures (every new kind), `AttunementRowsTest` (5), `RestChoicesTest` (2).

**D24. Class features of the SRD pregens, levels 1 to 3.** Size L → one slice per class (each S-M):
D24a fighter (Second Wind, Action Surge, fighting style, level-3 subclass), D24b rogue (Sneak Attack, Cunning
Action, Expertise, subclass), D24c cleric (Divine Order's Thaumaturge, Channel Divinity, subclass), D24d wizard (Arcane Recovery, ritual
casting, subclass), and D24e, a follow-up to D24c: half damage on a save, one damage roll for every target, Divine
Spark's sparks at foes, and Preserve Life if it fits. Exact contents are fixed in each slice's oracle step by listing the features `srd52` grants
those levels and the passive/leaf/modifier kinds they use.
TS: `class-rules.ts`, `combat/strikes.ts` (`sneakDice`), `trait-rules.ts`, the matching `Passive` cases in
`stats/character.ts` and `combat/attack/*`.
Depends: D19 (fighter, rogue), D21 (cleric, wizard), D23 (recharges).
Oracle: `tests/class-features.test.ts` (its non-book half), `tests/srd-classes.test.ts`, per-feature `settle` runs.
Edge cases: per feature; always "once per turn", "recharges on", and "can't be used while" rules.
Owed from D17 to D24b: Sneak Attack's dice on a hit (TS `extraFits` `advantageOrAlly`: Advantage, or an ally standing
and not Incapacitated within 5 feet of the target and no Disadvantage; a Finesse or ranged weapon; once a turn), with
class grants and the class scaling `sneakAttackD6` that the stopgap character `Numbers` of D17a lacks, and the rogue
through a shipped fight replayed as D17b replays the cleric.

Deviations (D24a as built, the fighter through level 3, on lane 2; oracle `oracle-dnd-d24a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d24a.py`, final output `mutate-dnd-d24a-f.out`):
- What srd52 grants the fighter at levels 1 to 3 and what each plays as: Fighting Style (the Defense feat answered, D9a),
  Second Wind, Weapon Mastery (D19), Action Surge and Tactical Mind at 2, the subclass at 3, and the Champion's
  Improved Critical (D16a) and Remarkable Athlete. Fighting Style, Weapon Mastery and the subclass feature itself grant
  nothing a rule reads, so the test fixtures leave them out of the class's grants.
- Built: `CharacterClass` gains its `grants` and `scaling` by level (`grantsAt`, `scalingAt`); `CharacterBuild` gains
  `features` (each once, in the order first granted: the species' traits, the background's feat, then level by level the
  class's grants at that class level, then the feats answered there and the subclass's features) and `scaling` (each key
  as the last level taken that names it says, TS `{...scaling, ...levelData.scaling}`); `passives` are now the features'.
  The character's `Numbers.scaling` reads the build's (D17a's stopgap gave none): the owed class scaling for Second Wind
  and Action Surge. `Feature` gains `name`, `uses` (`Feature.Uses`: the `Pool`, a non-blank name shared with Tactical Mind,
  the most as a formula, `Recharge` `One` or `All` by rest) and `activation` (`Feature.Activation`: `Cost` `BonusAction` or `Free`, `Effect` `Heal(amount)` or
  `ExtraAction`); `Feature.Id` prints its content id. `TurnChoice.UseFeature` (option `feature:<id>:0|<user>`, labelled
  with the name) and `system/FeatureUse.kt`. Passives `InitiativeAdvantage`, `AdvantageOnChecks(skill)` and
  `RescuedCheck(dice, pool)`.
- Second Wind: offered while a use is left and the Bonus Action is, at full health too (TS offers it and spends the use
  for a Healed of 0); taking it spends the Bonus Action, then a use, then heals 1d10 plus the Fighter level kept to the
  room left, and nothing is rolled while something stops healing; then `CheckCombatEnd` and `AfterAction`.
- Action Surge: offered while a use is left, the action is spent and the turn has no `surged` mark; it spends a use,
  regains the action and marks the turn (TS `extraAction`), then the same frames. A fighter with one Fighter level among
  others has none (scaling 0).
- Order of a turn's options (owed by D22): feature uses come after every item at hand (weapons, throws and potions by
  where each item came) and before the Unarmed Strike and spells, in the order the character has the features.
- `keepsActing`: a feature the creature can use keeps its turn open (TS `runAfterAction` counts any affordable action),
  so a level 1 fighter's turn goes on after its attack while Second Wind is left, at full health too.
- Rests (owed by D23): `Rested` carries what is still spent after each feature's recharges: a Short Rest gives back one
  use of Second Wind and all of Action Surge, a Long Rest all of both; `Spent.afterRest` takes the features' uses.
- Tactical Mind (owed by D13): a failed check, in a scene or in a fight (Hide, Escape and Stabilise alike, as TS), gets
  1d10 when a use of Second Wind is left and a 10 could make it; the d10 is added to the total either way, and the use
  is spent (before the report) only when the check now succeeds. `rollCheck` returns a `RolledCheck` (the use spent, if
  any, and the report).
- Remarkable Athlete (owed by D16a): Initiative with Advantage (two d20s for that character, in the party's place in the
  draw order) and Athletics checks with Advantage, cancelled by Disadvantage as any other; escaping a grapple with
  Athletics has it too.
- Earlier slices' tests changed: every turn-option list of a fighter (and of the ally built on its build) now holds
  Second Wind where TS lists it (D14 to D22's oracles filtered it out and listed it apart): `AttackChoiceTest`,
  `AttackTargetsTest`, `AttackTurnTest`, `DrinkOfferedTest` (two tests renamed for it), `FleeChoiceTest`,
  `GrappleChoiceTest`, `HelpAmongAlliesTest`, `HelpChoiceTest`, `HideChoiceTest`, `MarksAmongOtherEffectsTest`,
  `MovingTurnTest`, `OffHandTest`, `StandUpTest`, `TacticChoiceTest`, `TacticTakenTest`, `TurnDecisionTest`;
  `CharacterBuildSubclassTest`'s champion passives add Tactical Mind's and Remarkable Athlete's (TS's order);
  `ResourceKindsTest` passes no feature uses to `afterRest`. Every `Feature` made in tests names itself. The shipped and
  policy replays are unchanged: their script and the party's policy end a turn TS keeps open for Second Wind.
- Deliberate differences and choices:
  - The fighter offers nothing after a surge that TS forbids: TS bars a spell's Magic action on the surged action, and no
    character plays both a Fighter level 2 and a spell yet; it comes with the first such build (a multiclass, D44).
  - Alert's activation (TS lists `feature:alert:0` with no cost, never offered) is not modelled.
  - `Term.ClassLevel` keeps its `ContentId` (owed since D5/D9a): retyping it to `CharacterClass.Id` would make `formula`
    read `character`, a cycle; Second Wind's heal reads the Fighter level through it as it is.
  - A rescue's dice are those printed: no scaled rescue die (project-lamordia:feature/reborn-knowledge-from-a-past-life) is played.
- Tests: 74 new in `CharacterBuildGrantsTest` (10), `FeatureUsesTest` (1), `PoolTest` (2), `FeatureUseOfferedTest`
  (14), `SecondWindTest` (9), `ActionSurgeTest` (4), `FeatureTurnEndTest` (5), `FeatureRechargeTest` (6),
  `TacticalMindTest` (13) and `RemarkableAthleteTest` (10), every value from the oracle.
- Mutation: 45 mutants against D24a's own test classes, the control (D22's resale rounding) surviving and all 44 others
  killed; one did not compile at first and was rewritten.

Owed by later slices (from D24a):
- D20b: a companion fighter's Second Wind and Action Surge by the party's policy (the policy still ends a turn where it
  may, so no companion uses a feature).
- The first build with a Fighter level 2 and a spell: no Magic action on the surged action (TS `SURGED` and
  `spellLevel`).
- D25: the subclass and Fighting Style answers as level-up choices; Tactical Shift and Extra Attack at level 5.
- Remarkable Athlete's move after a Critical Hit: TS does not give it either (its shortcut).
- Passed on from the blocks that owed "the slice that plays features' uses" or "the feature-actions slice": Healing
  Word keeping a turn open (D17b): D21a, with slots; Channel Divinity's uses, Divine Spark's dice and the
  `mod:<ability>` scaling keys of Sear Undead (D17a): D24c; Arcane Recovery's wizard level (D17a, D23): D24d; Steady
  Aim, Second-Story Work and Cunning Action's Bonus Action tactics (D9a, D18a): D24b. ~~The character's `Numbers` is
  still the stopgap object in `system/Statistics.kt`, now reading the build's scaling; a character type implementing
  it stays owed~~ (settled by T2 part 5: `Character` implements it) with `Term.ClassLevel` on `CharacterClass.Id` (D5,
  D9a), which is not done, by the coordinator's call (T2 part 5).

Deviations (D24b as built, the rogue through level 3, on lane 2; oracles `oracle-dnd-d24b.ts`/`.out` and
`oracle-dnd-d24b-replays.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d24b.py`,
outputs `mutate-dnd-d24b-1.out` to `-3.out`):
- What srd52 grants the rogue at levels 1 to 3 and what each plays as: Expertise (played since D9a: the answer doubles
  the proficiency bonus, the rogue's Stealth +7 in `HideTakenTest`), Sneak Attack, Thieves' Cant (a language), Weapon
  Mastery (D19), Cunning Action at 2, Steady Aim and the subclass at 3, and the Thief's Fast Hands and Second-Story Work.
  The test fixtures' Rogue grants Sneak Attack, Cunning Action and Steady Aim, with `sneakAttackD6` by level (1, 1, 2,
  ... 10), and the Thief grants Second-Story Work; Expertise, Thieves' Cant, Weapon Mastery, the subclass feature and
  Fast Hands grant nothing a rule reads and are left out, as D24a left out Fighting Style.
- Built: `Passive.SneakAttack(dice)` (an `Amount.Rolled` counted from `sneakAttackD6`, `scaledDice`'s owed reader) and
  `Passive.BonusTactics(tactics)`, `Passive.ClimbSpeed` and `Passive.JumpsByDexterity`;
  `Feature.Activation.Effect.SteadyAim`; `Modifier.CannotMove`; `Terrain.withDifficultOnly`; `system/SneakAttack.kt`.
- Sneak Attack (owed by D17): on a hit with a weapon having Finesse or Ammunition (wielded or thrown; a thrown javelin or
  a handaxe never, an Unarmed Strike never), when the roll kept Advantage, or kept neither and an ally of the attacker
  in the fight's order, up and not Incapacitated (Prone or Grappled still count), stands within 5 feet of the target
  (one with no square counts as beside it, as TS's distance of 0). Its d6s are rolled first with any stat block's extra
  die, added to the first damage, twice over on a Critical Hit, and never rerolled by Savage Attacker; its mark comes
  before Savage Attacker's. Once a turn is TS's: the mark lasts until the rogue's own next turn begins, so a rogue that
  dealt it on its turn has none on an Opportunity Attack before then, and one that has not may deal it on another's
  turn. TS's hit carries the kept edge only (`hadAdvantage`, `hadDisadvantage` net), so a cancelled roll may still be
  opened by an ally, as Kotlin's net `Edge`.
- Cunning Action: a character's Bonus Action tactics are its features' `BonusTactics` (D18a read only stat blocks), so
  the level 2 rogue is offered Dash, Disengage and, when it may hide, Hide as a Bonus Action before the action's
  tactics, by D18's rules for each; its turn goes on while its Bonus Action is left (TS `canContinue`).
- Steady Aim: offered (option `feature:<id>:0|<user>`, after the items, as D24a orders features) while the Bonus Action
  is left and the rogue has not moved this turn; it spends the Bonus Action and adds, under the source
  `feature:srd52:feature/steady-aim:0`, Advantage on its next attack and `CannotMove`, both until its turn ends, then
  `CheckCombatEnd` and `AfterAction`. `CannotMove` makes the speed 0, so the rogue may neither move, Dash nor stand up,
  and a Dodge it takes does not count. The aimed attack ends both effects (they share a source, as TS), so the rogue may
  move again after it, as in TS.
- Second-Story Work (TS `jumpOf`, and `moveSquares` with a Climb Speed): the Long Jump goes by the higher of the
  Strength and Dexterity scores; and with a Climb Speed (equal to the speed) a creature also climbs, the map having no
  heights, so the map's difficult terrain costs it nothing extra while foes' squares still do, the jump applying to
  both. Each square is reached the cheaper way, walking on a tie, in the order walked and then the squares only
  climbed to (TS's map of the cheapest, walk first).
- Replays: `ShippedFightReplayTest` plays the four shipped fights with the rogue pregen (`RogueFightReplays.kt`), Sneak
  Attack and Vex playing on its hits, every line equal to TS's.
- Deliberate differences and choices:
  - Sneak Attack's mark is `sneak-attack`; TS's is `extra:<index>`, the passive's place in a list Kotlin does not keep.
    The replay oracle prints `sneak-attack` for it.
  - TS ends Steady Aim's effects at the turn's end with an `effectEnded`; Kotlin's turn advance ends them silently, as
    every effect lasting until its caster's turn ends (since T15 step 4 logged with an untold `EffectRanOut`).
  - Fast Hands is not played: no gear is used with an action yet (potions already take a Bonus Action). Thieves' Cant's
    language has no reader. A Climb Speed is read only for crossing difficult terrain: no square has a height or is
    climbed to, as in TS, and a climber up a wall (`aloftMode`) is not played.
- Tests: 71 new in `SneakAttackTest` (11), `SneakAttackWeaponsTest` (9), `SneakAttackAllyTest` (12),
  `SneakAttackTurnTest` (6), `CunningActionTest` (12), `SteadyAimTest` (11), `SecondStoryWorkTest` (6) and
  `ShippedFightReplayTest` (4), every value from the oracles (`oracle-dnd-d24b-jump*.ts` for Second-Story Work). `CharacterBuildGrantsTest`'s rogue-first build now has Sneak Attack after the background's
  feat, as TS orders it.
- Mutation: 44 mutants against D24b's own test classes, the control (D22's resale rounding) surviving and 41 killed, two
  after new tests (a fighter-thief jumping by its higher Strength; the Thief climbing and jumping in one move). One
  survived and its code went: Steady Aim's own bar on standing up, already barred by a speed of 0. One survives,
  explained: climbing without the jump. A move that climbs difficult terrain and then jumps a creature's square is
  matched at the same cost by a walk round the terrain on every map the tests build; the jump is kept for climbing, as
  TS passes it to every speed.

Owed by later slices (from D24b):
- D20b: a companion rogue's Cunning Action and Steady Aim by the party's policy (the policy still ends a turn where it
  may), and TS's tactics' weighing of Sneak Attack (`worth.ts` `extraFits`).
- Fast Hands (the first gear used with an action), Thieves' Cant (the first rule reading languages), and climbing as a
  height (the first map with heights).
- D25: the subclass answer as a level-up choice; Cunning Strike and Uncanny Dodge at level 5.

Deviations (D24d as built, the wizard through level 3, in worktree re-roll-dnd-d13; oracle `oracle-dnd-d24d.ts`/`.out` run
from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d24d.py`, outputs `mutate-dnd-d24d-1.full` to `-3.full`):
- What srd52 grants the wizard at levels 1 to 3 and what each plays as: Spellcasting (no passive; slots since D9b), Ritual
  Adept (`ritualAdept`), Arcane Recovery (`slotRecovery` and its `arcane-recovery` resource), Scholar at 2 (the
  `Expertise(Arcana)` answer, played since D9b's fixtures), the Wizard Subclass feature at 3 (nothing), and the Evoker's
  Evocation Savant (nothing: the spellbook is the whole list) and Potent Cantrip (`potentCantrip`). The test fixtures'
  Wizard grants Arcane Recovery at level 1, and `EVOKER` grants Potent Cantrip at 3; the rest are left out, as D24a left
  out Fighting Style. `wizardPregen` keeps no subclass answer (the earlier oracles built wizard 3 without one);
  `wizardPregenWith(EVOKER, n)` answers it.
- Built: `Passive.SlotRecovery(budget, pool)` and `Passive.PotentCantrip`; `system/SlotRecovery.kt` and
  `system/PotentCantrip.kt`; the frame `DndFrame.ApplyMiss(attacker, action, target)`.
- Arcane Recovery (owed by D17a and D23): as a Short Rest ends, after the features' recharges (TS `recovered`, then
  `recoverSlots`), each living member with a recovering feature whose use is left gets back spent slots from level 5 down
  to 1, as many of a level as fit, while their levels add up to no more than half its Wizard level rounded up; the use is
  spent only when a slot came back. The use comes back on a Long Rest. What is left spent goes in `Rested`, so no new
  event. A companion wizard recovers on the party's rest as the player does: TS recovers for every member in
  `runFinishRest` with the slots picked for them (its "highest that fit" shortcut), so nothing goes through the party
  policy and no decision is asked.
- Potent Cantrip: an attack roll that misses with a cantrip by a creature with the passive is followed, before any
  mastery, by `ApplyMiss`, which rolls the cantrip's damage at its tier as a hit would (no Critical), halves each damage
  rounded down, deals it as a hit's damage is dealt (defences, the party's share, downed or defeated), then asks whether
  the fight is over. A half of 0 deals nothing. A weapon or a levelled spell (the cleric-evoker's Guiding Bolt) deals
  nothing on a miss. The player with Heroic Inspiration is asked first; keeping the miss deals nothing (TS's
  `runInspiration` declined queues no miss frames), and a reroll that misses again deals the half. TS's tactics
  (`worth.ts`) never read `missDamage`, so the threat and the party's choices are unchanged.
- Deliberate differences and choices:
  - Ritual Adept is not played: TS reads it only between fights, in camp casting (`camp.ts` `ritualsOnHand`), which
    Kotlin does not have; a spell has no ritual tag yet either.
  - The half on a successful save (a save cantrip's `onSuccessDamage` none becoming half) is not played: no wizard
    cantrip through level 3 makes a save, and save damage is being reworked by D21d. A Cleric/Evoker's Sacred Flame would
    reach it.
  - The slots looked at are levels 5 down to 1, not up to the number of slot levels the character has (TS
    `min(5, slots.length)`): a slot of a level the character has none of is never spent, so the two agree.
  - `ApplyMiss` deals to the target as it is, with no check that it is dead (TS returns early): a target just missed
    can't be dead.
- Tests: 33 new in `ArcaneRecoveryTest` (20), `PotentCantripTest` (7) and `PotentCantripWhichMissesTest` (6), every value
  from the oracle. `ChooseCharacterTest`'s exhaustive `when` lists the new frame. No earlier test changed: no wizard test
  rested with a slot spent, and none missed with an Evoker.
- Mutation: 29 mutants against D24d's own test classes, the control (D22's resale rounding) surviving and 28 killed, two
  after new tests (recovery from what was spent before the recharges: a fighter-wizard's Second Wind; the half queued
  before the reroll is asked). One survives, explained: recovering after a Long Rest too, which leaves no slot spent.

Owed by later slices (from D24d):
- Camp casting (S10 `sceneActions`, D-late): Ritual Adept's rituals cast from the list without a slot.
- D24e: Potent Cantrip's half on a successful save (built there). Still owed: the Concentration save of a creature the
  half of a miss hurts.
- The slice that plays Acid Arrow's own half on a miss (D35, miss riders): it can share `ApplyMiss`.
- D25: the subclass answer as a level-up choice; Memorize Spell at level 5. D44: Sculpt Spells (`sculptor`) and the
  Evoker's later features.

Deviations (D24c as built, the cleric through level 3, in worktree re-roll-dnd-d13; part 1, Divine Order and Study;
oracle `oracle-dnd-d24c.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d24c.py`,
outputs `mutate-dnd-d24c-1.out` to `-3.out`):
- What srd52 grants the cleric at levels 1 to 3: Spellcasting (no passive; slots since D9b) and Divine Order at 1,
  Channel Divinity at 2 (its `cleric-channel-divinity` uses, the `channelDivinity` and `divineSpark` scaling, and five
  activations: Divine Spark's heal, its Radiant and Necrotic save damage, and Turn Undead), the Cleric Subclass feature
  at 3 (nothing), and the Life Domain's Disciple of Life (`spellHealing`), Life Domain Spells (Aid, Bless, Cure Wounds,
  Lesser Restoration always prepared) and Preserve Life (a Channel Divinity activation). Part 1 plays Divine Order; the
  test fixtures' Cleric grants it at level 1 and `clericPregen` answers Thaumaturge, as the pregen does (`order`
  overrides it, and a base `wisdom` parameter sets the score).
- Built: `Feature.Variant` (its passives), `Feature.variants` and `passivesWith(picked)`; `CharacterBuild.Answer.Variant`;
  passives `CheckBonus(skill, bonus)`, `MartialTraining` and `ArmorTraining(types)`; `Monster.creatureType`
  (`Monster.CreatureType`, the fourteen types, each with the skill a Study of it checks); `TurnChoice.Study(foe, skill)`
  (option `tactic:study|<foe>`, label `Study <foe> (<Skill>)`); `system/Studying.kt`.
- Divine Order (owed by D9a and D13, and the other Mac's review item 3): a feature with variants does what its own
  passives do, then each variant answered for it in the order the feature lists them, or its first when none is (TS
  `pickedVariants`), so a cleric answering nothing is a Protector. Protector trains with Heavy armour (joined to the
  classes' training, so chain mail no longer hampers) and every weapon (TS `trainedWith` with no flags: a longsword at
  +3 for the pregen's scores, not +1). Thaumaturge adds the Wisdom modifier, at least 1, to Arcana and Religion checks,
  read wherever a character's check bonus is (scene checks, a fight's checks, Study): on a natural 8 against DC 12 the
  cleric pregen now makes Religion 12, a success, and Arcana 10, as TS; Wisdom 10 and 8 still add 1. D13's deviation
  for it is closed.
- Thaumaturge's extra cantrip: the pregen answers Spare the Dying, but TS never offers it as an action (its `stabilize`
  effect is not one `doesSomething` counts, so the spell never reaches the actions), so it plays nothing there either.
  A cantrip choice is a plain `Answer.Spells`; nothing counts cantrips, and the fixture leaves Spare the Dying out as it
  does Guidance and Light.
- Study (left unplaced by D27): offered to the player with its action, after Hide and before Help, at each foe still
  standing that its side knows of (fog's `knownBy`), in the fight's order, hidden foes included; the skill is the foe's
  stat block's creature type's (Arcana for the goblin warrior, a Fey; Nature for beasts, oozes and plants; Religion for
  celestials, fiends and undead; History for giants and humanoids). Taking it spends the action, then one check of that
  skill against DC 15 (`checkedInAFight`: Poisoned gives Disadvantage, and a Help's Advantage is spent after the roll),
  then `CheckCombatEnd` and `AfterAction`. A hidden studier stays hidden. What is learned changes nothing the rules read,
  so only the roll is reported (TS's label carries the lore for the screen).
- Deliberate differences and choices:
  - TS offers Study to every creature; Kotlin offers it to the player alone, as it does Disengage, Hide and Help (the
    policies never take it, so no replay moves).
  - A character on the foes' side would be studied with History (TS: a species' Humanoid type); Kotlin's foes are
    monsters (a foe's looks already read its stat block), so the skill comes from the stat block only.
  - Not played, as no modelled content has them: Bonus Action Study, ravenloft-horrors-within:feat/sharp-eye's Advantage, seeing through a disguise
    (Investigation), studying an illusion or a phantasm, and reactions to a Study.
- Earlier slices' tests changed: every player's turn-option list with a foe standing now holds its Study options where
  TS lists them, 73 tests in `AttackChoiceTest`, `AttackTargetsTest`, `CunningActionTest`, `FleeChoiceTest`,
  `GrappleChoiceTest`, `HelpAmongAlliesTest`, `HelpChoiceTest`, `HideChoiceTest`, `MovingTurnTest`, `SearchChoiceTest`,
  `StandUpTest`, `SteadyAimTest`, `TacticChoiceTest` and `TurnDecisionTest` (`studyOption` in `TacticFixture`); every
  stat block made in tests names its creature type (the srd52 one, Fey for the made-up goblins). The shipped and policy
  replays are unchanged.
- Tests: 35 new in `DivineOrderTest` (8), `ThaumaturgeCheckTest` (5), `FeatureVariantsTest` (5), `StudyChoiceTest` (7),
  `StudyTakenTest` (9) and `CreatureTypeTest` (1), every value from the oracle. The picked variant is tested first, last
  and among others, with a variant of another feature picked.
- Mutation: 29 mutants against these classes, the control (D22's resale rounding) surviving and all 28 others killed,
  one after a new test (an ally beside the cleric is no one to study).

Deviations (D24c as built, part 2, Channel Divinity and the Life Domain; oracle `oracle-dnd-d24c-cd.ts`/`.out`, mutants
`mutate-dnd-d24c2.py`, output `mutate-dnd-d24c2-1.out`):
- Built: `Feature.Activation` gains `spends` (the pool of uses it spends, read in place of the feature's own `uses`),
  `label` (Channel Divinity's "Divine Spark", so the option reads "Channel Divinity (Divine Spark): ally (3 HP)"),
  `reaches` (`Reach.Itself`, or `Reach.Ally(feet)`: each creature of its side in reach) and `Cost.Action`;
  `TurnChoice.UseFeature` gains its `target` (option `feature:<id>:0|<target>`); passives `SlotHealing(bonus)` and
  `PreparedSpells(spells)`. The test fixtures' Cleric grants Channel Divinity at level 2 with the channelDivinity and
  divineSpark scaling at the levels the class table names them; `LIFE_DOMAIN` grants Disciple of Life and Life Domain
  Spells at 3 (`clericPregen`'s `domain`).
- Channel Divinity (owed by D17a and D20c): uses as the channelDivinity number (2 from level 2), one back on a Short
  Rest and all on a Long Rest (D24a's recharges). Divine Spark is offered with the action and a use left, the turn's
  slot mark no bar, at each creature of the cleric's side within 30 feet in the Initiative order, itself and the dying
  included, the dead and any behind Total Cover not, among the features (after the items, before the Unarmed Strike).
  Taking it spends the action, then a use, then gives away the cleric's hiding, then heals 1d8 for each of the
  divineSpark number plus the Wisdom modifier, worked out from the cleric, kept to the target's room (a dying one's
  from 0) and reported even at 0; nothing and no die for a creature that can't regain Hit Points.
- Hiding (a fix to D24a and D24b): TS gives a hidden creature away for every feature used, once its costs are paid and
  before the effect, so Second Wind, Action Surge and Steady Aim now end their user's Hide too (`FeatureHidingTest`).
- The party's choices (owed by D20c): Divine Spark is weighed as healing (TS `healWorth`) of the target by the
  cleric's average (dice at `(sides + 1) / 2` plus Wisdom), less 0.15 of the reference for the use, and planned as an
  action. With the player at 3 a fresh level 2 cleric casts Healing Word first and sparks with its action after; with
  its slots spent it sparks the player, or itself at 4, or the downed player; with no one hurt, or the player out of
  reach, or both uses spent, it calls down Sacred Flame. The values come from TS with Channel Divinity's other
  activations taken off its content (as D20c's oracle took off Guiding Bolt's rider), since they don't play here.
- Disciple of Life: a healing spell cast with a slot heals 2 more and the slot's level (Cure Wounds with a level 1 slot
  +3, level 2 +4, Healing Word too), added before the room caps it; Divine Spark is no spell and gets nothing. TS's
  `healWorth` reads the heal without it, so the policy is unchanged.
- Life Domain Spells: Bless and Cure Wounds are prepared from level 3, after the spells answered and each once.
- Earlier slices' tests changed: the cleric fixtures of levels 2 and up in `SpellSlotsFixture`, `PartySpellTest` and
  `PartyHealTest` now have Channel Divinity spent (`withChannelDivinitySpent`), as their oracles had it; every value
  stays. Feature fixtures name their activation's pool, label and reach.
- Deliberate differences and choices, for the coordinator:
  - Not played, for the coordinator: Divine Spark's Radiant and Necrotic sparks (a Constitution save for half damage,
    TS options `channel-divinity:1` and `:2` at each foe), since half damage on a save is still unbuilt (D21d, merged
    here, left it for the coordinator), and Turn Undead (`:3`, an emanation of 30 feet at Undead, Frightened and
    Incapacitated with `endsOnDamage` and a flight), which no shipped fight reaches (no shipped monster is Undead). They are not offered, so where TS's cleric with a use left and no
    one to heal sparks a foe (worth 1.2 against Sacred Flame's 0.49), Kotlin's casts Sacred Flame, and a cleric's
    threat leaves the sparks out (the reference of a cleric with uses left is a little lower than TS's: the spark on the
    player at 3 is 4.0173 here and 3.9930 in TS with them).
  - Not played, for the coordinator to place: Preserve Life (TS `preserve-life:0|pick`: a pick of up to 20 Bloodied
    creatures of the cleric's side within 30 feet, then five times the Cleric level shared out, the most room first, each
    up to half its maximum, spending a use of Channel Divinity), which needs the pick decision of D21b made for a
    feature, a `divided` heal and the policy's spread for it; Aid and Lesser Restoration from Life Domain Spells (TS
    offers Aid as a pick to the Life cleric; neither spell is modelled).
  - Sear Undead's `mod:wis` dice (owed by D17a) come at Cleric level 5: D25 or later.
- Tests: 45 new in `ChannelDivinityOfferTest` (11), `DivineSparkTest` (6), `FeatureHidingTest` (3),
  `ChannelDivinityRestTest` (3), `DiscipleOfLifeTest` (5), `LifeDomainSpellsTest` (4) and `PartyChannelDivinityTest`
  (13, four of them the judge's worth compared exactly with the oracle's). The creature sparked is tested first and
  last in the order, and a use left at one and at two.
- Mutation: 29 mutants against these classes, the control (D22's resale rounding) surviving and all 28 others killed.

Owed by later slices (from D24c):
- D24e: Divine Spark's Radiant and Necrotic sparks, with their threat and worth (built there). The first slice with an
  Undead foe: Turn Undead.
- Preserve Life, which D24e left owed (see its block). The slice that models Aid and Lesser Restoration: the Life
  cleric's always-prepared ones.
- D25: the Divine Order and domain answers as level-up choices; Sear Undead and the Life Domain's later spells.

Deviations (D24e as built, half damage on a save and Divine Spark's sparks, in worktree re-roll-dnd-d13; oracle
`oracle-dnd-d24e.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, with `oracle-dnd-d24c-cd.out`'s "full"
policy lines; mutants `mutate-dnd-d24e.py`, outputs `mutate-dnd-d24e-1.full` to `-3.full`):
- Built: `Feature.activations` (a list, in the content's order, in place of one `activation`; every fixture's `null`
  became an empty list), `Feature.Activation.Reach.Foe(feet)`, `Feature.Activation.Effect.SaveDamage(ability, damage)`,
  `TurnChoice.UseFeature.activation` (its index, read into the option `feature:<id>:<index>|<target>` and Steady Aim's
  source), `system/SavedDamage.kt` (`None`, `Half`: what a success keeps, rounded down, and on average), and
  `Actor.activationOf(use)` shared by the use, the judge and the policy. `DndSystem` is untouched.
- Save damage (owed by D21b, D21c and D21d): `savedAgainst` takes damage already rolled; a failure takes all of it, a
  success what `SavedDamage` keeps of each type, halved before the target's defences (a Radiant-resistant goblin saving
  against 7 takes 1), each dealt as a hit's damage is; a half of 0 deals nothing. A spell's damage is rolled once, at
  the caster's tier, before any target saves (TS `rollSharedDamage`). Full damage on a success is not built (rule 5):
  nothing Kotlin plays has `onSuccessDamage: full`.
- Potent Cantrip on a save (owed by D24d): a creature with it keeps half of its damaging cantrips on a successful save
  (TS `spell-changes.ts` turning `none` into `half`), in the cast, the threat and the judge's worth. The cleric turned
  Evoker's Sacred Flame (DC 9 from its Intelligence, as TS) deals 2 of a 5 on a save, nothing of a 1, and is worth
  0.6334453125 to the companion against a plain cleric's 0.4872656250000001.
- The sparks (owed by D24c): Channel Divinity's second and third ways, Radiant and Necrotic, as an action spending a use,
  at each foe within 30 feet still standing, that the cleric's side knows of, not behind Total Cover and not having the
  cleric Charmed (the spells' reach, now `inReach(caster, feet, side)`), all the Radiant ones before the Necrotic, after
  the healing ones, the turn's slot mark no bar. Taken: the action, the use, the hiding given away, 1d8 for each of the
  divineSpark number plus the Wisdom modifier rolled from the cleric, then a Constitution save against its spell save
  DC (no cover, no Dodge, both Dexterity's only), half on a success.
- Threat and worth: TS's `expectedDamage` save case, `(1 - saved) * dealt + saved * dealt / 2` (unrounded), in the
  threat of every save spell and spark, and in the judge's worth; a spark is worth `hurtWorth` less 0.15 of the
  reference for the use. The threat counts a spark while a use is left, whatever is left of the turn, never when free
  (it spends a use). The level 2 cleric's threat with uses left is 6.0 (Sacred Flame's 2.25 without them), so every
  value D24c recorded as "plain" now matches TS's "full" one: the spark on the player at 3 is worth 3.9929765625000013,
  on the player down 8.54555625, on itself at 4 1.5102626885981665. TS's `harms` and `cost.includes("action")` filters
  are not checked: every played save-damage way of a feature is an action at a foe.
- The party's choices: with no one hurt, or the hurt player out of reach, the cleric with a use left sparks the goblin
  (worth 1.201921875) where it called down Sacred Flame (0.4872656250000001); at a goblin resisting Radiant damage it
  takes the Necrotic spark (0.422296875 against 1.201921875); between two goblins the first in the order (a tie keeps
  the first); fresh slots still Bless.
- Not built, for the coordinator: Preserve Life. It needs D21b's pick decision (`ChooseTargets`, `PickTargets`, their
  frame and resume, and `DndSystem`'s routing) made to serve a feature, a heal of five times the Cleric level divided
  among the picks (the most room first, each up to half its maximum, Bloodied creatures of its side within 30 feet,
  up to 20), and the policy's spread and worth for it. TS's Life cleric at 3 with a use left picks it over everything
  (worth 4.998562500000001 with itself and the player Bloodied, 4.811062500000001 with the player alone), so a Kotlin
  Life cleric there takes its next best, which in TS's list is the spark on the player (3.9929765625000013). Lane 2 is changing `DndSystem` now, so it waits.
- Not reached: a save-damage roll against several targets (no played spell or feature makes one), and the
  Concentration save of a creature a spark hurts (no played foe concentrates).
- Earlier slices' tests changed: `PartyChannelDivinityTest`'s three exact worths move to TS's "full" values and its two
  Sacred Flame answers (no one hurt; the player out of reach) become the Radiant spark; `ChannelDivinityOfferTest` looks
  at the healing spark only; every feature fixture names its list of ways, and `UseFeature` its index. The shipped and
  policy replays are unchanged.
- Tests: 44 new in `SparkOfferTest` (11), `SparkTakenTest` (15), `PartySparkTest` (8), `PotentSaveTest` (5) and
  `ThreatSparkTest` (5), every value from the oracle. Radiant against Necrotic is tested with the deciding goblin's
  resistance making the later way win and with a tie keeping the first; the foe filters each with a foe left standing.
- Mutation: 32 mutants against these classes and the two changed ones, the control (D22's resale rounding) surviving
  and 30 killed. One survives, explained: Potent Cantrip without the cantrip check, as every played save spell is a
  cantrip (D24d's levelled Guiding Bolt test, in its own class, kills it through `halvesItsMiss`, which shares the check).

Owed by later slices (from D24e):
- The slice that makes the pick decision serve features: Preserve Life, as above, and the policy's choice of it.
- Whichever slice first plays them: full damage on a save; a save-damage roll against several targets (the roll is
  already once for all); the Concentration save of a creature a spark or a save's half hurts.

**D25. XP and levelling up.** Size M.
Scope: awarding XP, the `levelUp` effect, advancing the party one level at a time, the player's level-up choices
as decisions (the choice kinds levels 2 and 3 of the four SRD classes ask), companions levelling by policy.
TS: `character.ts` (`awardXp`, `levelUp`, `advanceParty`, `runBuildStep`/`buildAnswer` for class steps,
`classStep`, `levelChoices`, `choiceOptions`, `levelEntry`, `advanceEvents`, `autoPlay`/`pickStep`, `buildPolicy`).
Types: effects `AwardXp`, `LevelUp`; `sealed interface ChoiceDef` (the kinds reached); `class Draft`; `DndResume.
BuildStep`; frames `AdvanceParty`, `BuildStep`; events `XpAwarded`, `CharacterAdvanced`; narrative `LevelGained`.
Depends: D24 (so a new level's features play), D9.
Oracle: goblin-ambush's `levelUp` from each pregen with every option path at level 2; `buildPolicy` answers for
seeds; hp after.
Edge cases: a class with no data for the next level stays put; the dead do not advance; XP that crosses two
levels advances twice; hp rises by the gain and by a raised CON for all levels.

Deviations (D25a as built, XP, levelUp, advancing, the choices and companions, in worktree re-roll-dnd-d13; oracle
`oracle-dnd-d25.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, with `-truncated.out` (TRUNCATE=fighter)
and `-unfiltered.out` (UNFILTERED=1); mutants `mutate-dnd-d25.py`, outputs `mutate-dnd-d25-1.out` to `-5.out`):
- Kernel: `NarrativeEvent.LevelGained(actor)` added (owner-approved, as D17a added `ActorDowned`), with
  `kernel/event/LevelGainedTest`, and the exhaustive `when`s in `domain/run` `Game.kt`, its `GameSystemEventsTest`, the
  story's test `Fixtures.kt` and the dnd `ReplayFixture` told of it.
- What the oracle shows: goblin-ambush's `levelUp` from each pregen with every option path at level 2 and the first at
  level 3; `awardXp` across thresholds and two levels at once; milestone amounts at levels 1, 19 and 20; companions by
  the policy on seeds with every draw; downed, Stable, dead and exhausted allies; a class cut to two levels.
- The oracle filters the content to the spells and subclasses the Kotlin rules model, so the TS offers and the dice
  drawn over them equal Kotlin's. Unfiltered, the TS offers every class spell, "(story only)" ones last: the cleric's
  level 2 offers Bane to Shield of Faith, the wizard's Burning Hands onward. Kotlin offers only the spells its content
  models (D21e's Mage Armor and Shield included), so a cleric pregen's level 2 asks Shield of Faith and its level 3 Aid
  or Lesser Restoration (since D25b, levels), and the wizard pregen, which knows all four of its level 1 spells, is asked none at level 2. The
  decision remains the coordinator's whether spells the rules can't play should be offered as story-only picks.
- Where the data lives: the class carries what each level asks (`CharacterClass.choicesAt`, stated, as the content
  loader will later infer from grants and the `preparedSpells` table), its `subclasses` and its `spellList`, in the
  content's order. Three choice kinds are reached at levels 2 and 3 of the four classes: the subclass, one spell up to
  the highest slot at that class level, and Scholar's expertise among proficient skills. Each asks one pick, so there is
  no count (none above 1 is reached); a choice offering nothing is passed over, as with no subclass in the content.
- XP lives on `DndState.xp`, not on the player actor; `XpAwarded` carries only the amount.
- The next level is checked against the class's own level (`CharacterBuild.then` refuses `NoLevelData` or a 21st
  level), not the character's: the TS checks `levels.length + 1` of the last class, so a multiclass character is asked
  its subclass at rogue level 2 (oracle's multiclass section, which then folds to NaN hit points).
- Decision ids are `dnd5.5e:build:<actor>:<level>:<kind>-0` with the kinds `subclass`, `spells` and `expertise`: the TS
  names the stated Scholar choice `scholar`. Spells have no names yet, so a spell's option reads
  `srd52:spell/acid-arrow (level 2)` (TS "Acid Arrow (level 2)"); a skill's reads its name, as `Arcana`.
- A build now has value equality over what it is made of (scores, species, background, increase, levels), so a run
  replayed through the same `CharacterAdvanced` folds to an equal state.
- The draft is the answers so far (`DndFrame.BuildStep(actor, answered)`); the decision's resume (`LevelChoice`) gives
  the next `BuildStep` itself, so there is no answer frame. The policy picks `dice.below(picks)` among all picks, a lone
  one too: every modelled spell plays, so the TS's preference for spells that work picks among the same.
- Not modelled, unreached: feature items granted on a level (no srd52 feature has `items`), Constitution raised by a
  level (the first increase is at level 4: the fold recomputes every level's hit points from the build, so a raise counts
  for all levels once one is reached), options, variants and feats asked at a level, and a subclass's own choices.
- Tests: 54 new in `XpAwardTest` (4), `MilestoneTest` (5), `PlayerLevelUpTest` (6), `WizardLevelUpTest` (6),
  `PartyAdvanceTest` (6), `LevelPolicyTest` (5), `LevelOffersTest` (7), `CharacterBuildThenTest` (6),
  `LevelAdvancedTest` (4) and `LevelChoiceSamenessTest` (5), 3 more in `XpTest` and `LevelTest`, and the kernel's 2.
  Known spells left out first and last, Scholar's expert skill first.
- Mutation: 40 mutants against these classes, the control (a Short Rest label) surviving and 39 killed (the spell and
  policy ones run again after merging D21e's spells, `-6.out`; the build's equality, `-7.out`). One kill is by the test run failing: a level that forgets its earlier answers asks its second choice forever and runs out of memory.

Owed by later slices (from D25a):
- D25b: the spells and features the level-ups reach that earlier slices handed here (Shield of Faith, Aid, Lesser
  Restoration, Preserve Life and the rest; see its block).
- The content loader: inferring a class's choices from its grants and its `cantrips`/`preparedSpells` table, and the
  count of picks a choice asks once a level asks more than one.
- The first level-up slice past level 3: the Ability Score Improvement and feats as level choices, Constitution raised
  by one, options and variants asked at a level, and feature items granted on a level.

Deviations (D25b as built, the spells and features owed to D25, local branch `claude/kotlin-dnd-rules-lane2`; oracle
`oracle-dnd-d25b.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins`, and `oracle-dnd-d25b-levels.ts` (D25a's
oracle with `EXTRA=aid,lesser-restoration,shield-of-faith`, output `-levels.out`, unchanged output `-levels-base.out`);
mutants `mutate-dnd-d25b.py`, outputs `mutate-dnd-d25b-1.out` to `-5.out`):
- Scope: Preserve Life, Aid, Lesser Restoration and Shield of Faith, each with the party's worth, played with level 1 to 3
  clerics built by fixtures as D24 built them. `LIFE_DOMAIN` now grants Preserve Life after Disciple of Life and Life
  Domain Spells, and Life Domain Spells prepares Aid, Bless, Cure Wounds and Lesser Restoration (the content's order), so a
  Life cleric's spells end `..., Guiding Bolt, Aid, Lesser Restoration` as in TS (`LifeDomainSpellsTest`, two renamed).
  Shield of Faith is known by a fixture cleric that answers it after its other levelled spells; no pregen learns it.
- Picking for a feature (D21b's decision made to serve one, owed by D24c and D24e): `Picking` (`OfSpell(spell, slot)`,
  `OfFeature(feature, activation, name)`) names what is picked for in the decision (`key`, the TS id part) and its prompt
  and done option (`name`: a spell's key as before, a feature's name, "Cast Preserve Life (1 of 20)" as TS), and says what
  picking again and being done lead to. `PickTargets` holds a `Picking` in place of its spell and slot, and one function
  builds the decision for both (`pickDecision`), so the feature's id is `dnd5.5e:targets:player:1|feature:srd52:feature/
  preserve-life:0|20|<picked>`. New frames `ChooseFeatureTargets` and `UseFeatureOn` (value equality) keep the spell's
  `ChooseTargets`/`CastAt` as they were. `TurnChoice.UseFeature.target` became a sealed `Aim` (`Itself`, `At`, `Choose(count)`,
  option `|pick`, "Preserve Life: choose up to 20 targets"); `Feature.Activation.Reach.BloodiedAllies(feet, count)` and
  `Effect.SharedHeal(amount)`.
- Preserve Life (TS `sharedHealing`): offered once, with the action and a use of Channel Divinity, the turn's slot mark no
  bar, while a creature of the cleric's side within 30 feet, not behind Total Cover and not dead, is Bloodied (Hit Points
  times two at most the maximum: 6 of 12 and 8 of 17 are, 7 and 9 are not; the dying are), after Channel Divinity's ways.
  Taking it asks whom, before anything is paid; turning back pays nothing. Used: the action, the use, the hiding given
  away, then five times the Cleric level rolled once (no dice) and shared out, the most room first and the first picked of
  equals (a stable sort, as TS), each up to half its maximum rounded down (a dying one's from 0); each picked, in the order
  picked, regains its share when it has one and can regain Hit Points. The share of one that can't is lost all the same,
  as TS. Candidates are re-read when asked, so one healed past half drops out of later picks.
- Aid (TS leaf `modifier` maxHp, then `heal`): offered as a pick of up to three in reach (30 feet, the dying included);
  cast: the action, a level 2 slot, the turn's slot mark, the hiding, then for each picked in order `EffectAdded`
  (`Modifier.MaxHpBonus(5)`, lasting until the fight ends, as Mage Armor's 8 hours) and `Healed` of 5 plus Disciple of Life's
  2 and the slot's level, at most the room the raised maximum leaves (an unhurt ally of 12 regains 5); one that can't regain
  Hit Points is raised only. `Actor.maxHp` adds each source's raise once (TS: aided twice stays 17). The fight's end clears
  the raise and leaves the Hit Points above the maximum (29 of 24), as TS; no clamp (since T15 step 2 they fall to it). Its higher slots (TS `addBonus: 5`) are
  not modelled: no fixture cleric has a level 3 slot (rule 5). Aid counts as a healing spell for the last slot the party's
  healer keeps (TS `heals`: a `heal` leaf).
- Lesser Restoration (TS leaf `cure`, `cureFor`): a touch (5 feet) at each of the cleric's side, the dying included,
  whatever ails it, with the Bonus Action, a level 2 slot and the turn's slot mark; it ends the worst of its conditions
  the creature has (`Condition.worstFirst`, TS `WORST_FIRST`: Paralyzed before Blinded before Poisoned before Deafened),
  every effect giving it (`ConditionRemoved`), and nothing when it has none. Its disease is not modelled (no disease is).
- Shield of Faith: `Ward.HeldArmorClass(2)`, with the Bonus Action and a level 1 slot at each of the side within 60 feet:
  Concentration begun (ending any other, so a Bless ends), then `ArmorClassBonus(2)` while concentrating, running out ten
  minutes on (round 101). A spell holding a ward up needs Concentration (`Spell` refuses it without).
- `Automatic` gives exactly one of bonuses, healing, a ward, `Toughness(points)` or `Cure(conditions)`.
- The party (TS `worth.ts`): Preserve Life is weighed as TS does, each of the most it may heal (20) among the Bloodied in
  reach valued at all 15 Hit Points (`healWorth`, not divided, not capped at half), less 0.15 of the reference for the use:
  4.998562500000001 with itself at 8 and the player at 3, 4.811062500000001 with the player alone, so the Life cleric
  preserves life where it sparked the player; with the player down it is worth the spark's 8.54555625 and the spark,
  offered first, is taken. Its picks (TS `nextPick`): the one standing with the fewest Hit Points, then the dying, first in
  the order of equals. Aid: per creature, a twentieth of an average foe's round for the raise (TS `maxHp` bonus, nothing
  where the caster's own already raises it) and `healWorth` of 5 (no Disciple of Life, as TS); spread over its best three.
  Lesser Restoration: TS `CONDITION_WORTH` of the condition it would end (Paralyzed 1.2, Blinded 0.4, Poisoned 0.25,
  Deafened 0.1) times the greater of the creature's round and half an average foe's (`Judge.hampering` lists all fourteen
  as TS's table does, the ones TS leaves out at its 0.1). Shield of Faith: Bless's twelfth or so of the greater of the
  creature's round and half an average foe's, nothing where the caster's own already wards it.
- Not reached, so not built (rule 5): `tempHp` and `endsWithTempHp` (none of these spells gives Temporary Hit Points;
  2024 Aid raises the maximum), the `castAction` and `castLeveled` marks (their readers, phb:feature/bard-college-of-valor-battle-magic and Quickened Spell,
  are not modelled), full damage on a successful save (no modelled spell or feature has `onSuccessDamage: full`).
  Comprehend Languages does nothing in a fight or a scene the rules play. Remarkable Athlete (line 2018) was played by D24a.
- Stabilising (TS `actions/policy.ts`): a dying friend in reach is made Stable instead of the chosen option when that
  option is not aimed at the dying one and ends the turn, moves or spends the action. Kotlin's `FinishedTurn` gave way
  for any feature never, so a Life cleric preserved life with the player dying beside it where TS helps the player
  (oracle PW8 to PW10). Now a feature used with the action gives way unless it is aimed at the dying one: Preserve Life's
  pick and a spark at a foe do, a spark healing the dying one does not (PW3), and the bonus or free features never.
- Spells and attacks: see the D20c follow-up, which brought them to the same rule in a third commit.
- Levels (second commit, "D25b, levels", the coordinator's decision): the cleric class's `spellList` gains Aid, Lesser
  Restoration and Shield of Faith, so the cleric's level 2 asks Shield of Faith and its level 3 Aid or Lesser Restoration
  (TS offers both though Life Domain Spells then prepares them), and a companion cleric draws a die for each (oracle
  `oracle-dnd-d25b-levels.ts`, D25a's with `EXTRA=aid,lesser-restoration,shield-of-faith`, `-levels.out` against
  `-levels-base.out`). D25a's `PlayerLevelUpTest` takes the cleric's third level with Aid, its first option, and gains
  two tests (the second level's lone Shield of Faith; Aid or Lesser Restoration for a cleric knowing Shield of Faith);
  `LevelPolicyTest`'s companion whose level offers nothing is now the fighter, and a cleric companion draws Shield of
  Faith, then its subclass, then Aid (seed a) or Lesser Restoration (seed b).
- Earlier slices' tests changed: `PickTargetsTest`, `PickTargetsSamenessTest` (a `Picking`), `ChannelDivinityFixture`,
  `PartySparkTest`, `PartyChannelDivinityTest` (`Aim.At`), `ChooseCharacterTest` (the two frames),
  `SpellAutomaticTest`, `SpellHealingTest`, `SpellWardTest` (the one-gift message). Shipped and policy replays unchanged.
- Tests: 137 new in `PreserveLifeOfferTest` (18), `PreserveLifePickTest` (13), `PreserveLifeHealTest` (8),
  `PartyPreserveLifeTest` (23), `AidTest` (16), `LesserRestorationTest` (16), `ShieldOfFaithTest` (9),
  `PartyClericSpellsTest` (18) and `SpellGiftsTest` (16), every value from the oracle. The worst condition first, in the
  middle and last; the most room first, a tie and the pool running out at the middle pick; the Bloodied edge each side of
  half for an even and an odd maximum.
- Mutation, counted by these classes and `LifeDomainSpellsTest`, `PickTargetsTest`, `PickTargetsSamenessTest` only: 55
  mutants and the control (D22's resale rounding), which survives. All 55 killed, three after new tests (Lesser
  Restoration on an ally with nothing to hand facing the chief, whose round is below half an average foe's; Aid chosen
  with the last slot, three of the side hurt; Second Wind kept with a dying friend beside, as it spends no action). Left
  out as equivalent: the shared heal's `maxOf(0.0, …)` (a heal is never worth less than nothing), its ranking and the stop
  at 20 (no fight has 20 Bloodied), the feature key's way index (Preserve Life has one way) and the held ward in the
  Reaction's `raisedBy` (only a spell cast with the Reaction reaches it).

Owed by later slices (from D25b):
- Aid's higher slots once a cleric has a level 3 slot, Lesser
  Restoration's disease.
- Still unreached: `tempHp`/`endsWithTempHp`, the `castAction`/`castLeveled` marks, full damage on a successful save.

**D26. Creating a character.** Size L → split.
 - **D26a. Step-by-step creation and companions.** Size M. Origin steps (class, background, species, scores,
   increase), name, `finishedCharacter`, starting gear, `buildCompanion` in `createRun`. TS: `character.ts`
   (origin half), `tools.ts`. Needs S8 for typed names (or ships with suggested names), S9 for roles.
 - **D26b. The one-sheet creation and point buy.** Size M. TS: `character-sheet.ts`.
Depends: D25. Oracle: `tests/character.test.ts`, `tests/character-sheet.test.ts` shipped cases;
`tests/creation-details.test.ts` if present in the worktree.
Edge cases: point-buy budget 27 and cost table; standard array placed by class priority; a companion never takes
a class already taken; species-first order.

Deviations (D26a1 as built, companions made as a run starts, in worktree re-roll-dnd-d13; oracle `oracle-dnd-d26.ts`/`.out`
run from the worktree with `RE_ROLL_ROOTS=plugins N=40`, scoping dump `scope-dnd-d26.ts`; mutants `mutate-dnd-d26.py`,
outputs `mutate-dnd-d26-1.out` to `-5.out`, and `-6.out`, `-7.out` all again after merging D25b):
- Split by the coordinator: D26a was well past Size M. D26a1 is companions: the origin steps, the first level's picks
  of the four played classes, the finished character with its gear and tools, and `createRun` making them. D26a2, its
  own claimed slice, is the species' and origin feats' own choices (Skillful, Versatile and the feat it gives with that
  feat's choices, lineages, spellcasting ability) and all nine species. D26b is unchanged.
- Dropped, decided by the coordinator: the player's step-by-step creation, its species-first order and its name step.
  The TS reaches them only through the hidden "create" option, which section 1's table drops as an older-saves branch;
  the sheet's "Build a hero yourself" (D26b) replaces it. Species-first order goes to D26b if the sheet uses it, and
  is otherwise dropped. A companion is made class first, as the TS makes it, and is never asked a name.
- S8 has not landed (no `Decision.text`) and `Actor` has no name, so names are owed to S8, not added. S9 has: `createRun`
  reads each `RunSetup.Member.role`; `Member.name` stays unread. (S8 since: `Actor.name` holds `Member.name`.)
- What the oracle shows (TS `createRun` on seeds `comp-0` to `comp-39` with one companion, `five` with five, `first`
  with the companion listed first, `solo` with the player alone; `startingGear` for each class on five sets of scores,
  a martial class with no armour and a wizard one modifier more nimble than strong; `abilityPriority` of made-up
  classes; `choiceOptions` for the rogue's masteries and for fighting styles when Alert is one): a companion draws its
  class among those no companion before it took (among all once every class is taken; the player takes none), then a
  species and a background among all, then once below 1 for each of the five scores placed and once for the increase
  (each step prefers one option), then each pick of its first level among what it prefers when any is on offer, else
  among all. The standard array goes by the class's priority (primary abilities, the spellcasting ability, then
  Constitution, Dexterity, Wisdom, Charisma, Intelligence, Strength), the increase is +2 and +1 to the two background
  abilities first in it. It carries its starting gear, then its class's tools the content has, then its background's,
  each once, at its maximum Hit Points.
- Content filtered in the oracle to what the rules play: the four classes; halfling and orc, the species with no choices
  of their own and no trait that adds Hit Points (the dwarf's Dwarven Toughness does, and no passive plays it); the
  played spells; Defense and Two-Weapon Fighting as the fighting styles (Archery and Great Weapon Fighting are not
  played). With the dwarf and the seven other species in, every later die moves: D26a2's.
- Where the data lives: the class states its first level's choices (`Skills` and `Expertise` with counts, `Cantrips`,
  `Spells`, `WeaponMastery` with counts, `FightingStyle` with its feats, `Variant` of a feature), as D25a stated levels
  2 and 3; the content loader infers them later from the table's scaling and the grants. A choice has a `count`, and
  D25a's `Spells` and `Expertise` now carry it. The class gains its primary abilities (read only by `priority`) and its
  `tools`; a `Background` its `tool` as a content id: the TS matches a background's printed tool name across books
  (`toolByName`, keyed by name), which is the content adapter's to resolve. The `Rulebook` gains `classes`, `species`
  and `backgrounds` in the content's order (the TS keeps the first of each name, the run's precedence: the adapter's
  and the registry's, S12) and lends its weapons, armour and shields in order to the walk and the gear.
- One walk for both ways of making picks (`LevelPicks.kt`): a level's choices in order, each as many picks as it counts,
  what each offers counted against the character with the level's picks so far, a choice passed over at its first pick
  that offers nothing. D25a's level-ups now go through it, and the player's level-up decision gains which pick of the
  choice it is (`nth`: key `...:skills-1`, prompt "Choose a skill (2 of 4)."). Nothing in levels 2 and 3 asks a second
  pick, so D25a's decisions are unchanged.
- Expertise is offered among the skills the character is proficient in and has no expertise in yet, the level's own
  picks counted. Deliberately different from the TS, which counts only earlier levels' expertise, so a rogue's second
  expertise pick may repeat its first (seed `comp-27` takes Investigation twice): a TS bug, fixed in Kotlin by the
  owner's decision (follow-up "Kotlin dnd D26a1 follow-up: a skill can't take Expertise twice"); the TS fix is a
  separate decision on main. The second pick now draws among one fewer, so every rogue companion's fifth pick draw
  changes (`x/6` to `y/5`, the draws after it unchanged): with the halfling and the orc the seeds `comp-0`, `comp-2`,
  `comp-4`, `comp-8`, `comp-10`, `comp-11`, `comp-14`, `comp-20`, `comp-22`, `comp-27`, `comp-30`, `comp-32`,
  `comp-34`, `comp-36` and `five`; with every species also `comp-40`, `comp-41`, `comp-45`, `comp-47`, `comp-48`,
  `comp-53`, `comp-58` and `comp-59`. The ready rogue's sheet (D26b) recommends Stealth and Acrobatics, no longer
  Stealth twice, and its review offers 94 changes (105 with every species), the expertise swaps that repeated a skill
  gone. Expected values from the same oracles run with the TS offer patched in memory only (`node --import
  patch-expertise-once.mjs`, which also counts the level's picks of the same choice; repo TS untouched), into
  `fix-exp-<oracle>-after.out`, `oracle-dnd-d26a1-expertise.ts`/`.out` (D26b's oracle with its two scripted expertise
  changes moved to ones the fixed sheet offers: `insight|acrobatics`, and `insight|sleightOfHand` after the skill
  change) and `oracle-dnd-d26a1-expertise-offer.ts`/`.out` (a rogue's second expertise offer with its first taken
  first, in the middle and last). Only Expertise had the flaw: every other choice with a count (skills, cantrips,
  spells, masteries, fighting styles, variants, origin choices) already counted the level's own picks. Tests: the
  comp-0 and comp-27 rogues, the rogue draws in `CompanionDrawsTest` and `OriginDrawsTest`, three `OriginBuildTest`
  rogues, the ready rogue in `ReadyHeroTest` and `SheetOriginTest`, its expertise swaps and option count in
  `SheetOptionsTest`, and the two expertise changes in `SheetChangesTest` and `SheetDecisionTest` take the fixed values;
  three new `LevelOffersTest` cases. Mutation (`mutate-dnd-d26a1-expertise.py`/`.out`): the control survives; the
  exclusion removed, only earlier levels counted, and only the level's own counted are each killed.
- The policy prefers the weapons it would start with for a mastery, and a feature's first variant. The TS prefers the
  variant that boosts cantrips for a class with cantrips, else one that doesn't; no played variant boosts cantrips, so
  that is always the first (Protector). The TS lists spells that work first and prefers them; every played spell works,
  so that changes nothing. The player's level-up bot (`levelPolicy`) works out the same pick again to apply this.
- Answers are one per pick, as D25a's: the TS groups a choice's picks into one answer. What the build derives is equal.
- Starting gear as the TS: the melee weapon with the highest average damage plus twice the modifier it attacks with
  (no Two-Handed one beside a shield), the ranged one with the highest average, the armour of a trained type with the
  highest Armor Class if it beats 10 plus the Dexterity modifier, the first shield if trained, each costing at most
  7500 cp (no price counts as free), the first on a tie. `Weapon` gains `TwoHanded` and `averageDamage`. Feature items
  are not given: no srd52 feature has items (as D25a).
- Value equality where builds made apart must compare equal: `AbilityScores`, and the answers `Skills`, `Feats`,
  `WeaponMastery` and `Variant` (D25a's build equality held only for shared instances). `Feat` gains an id and
  `Feature.Variant` a name, for the options a level-up offers.
- `createRun` no longer refuses a party with a companion: D13's owed typed refusal is settled by making companions.
  With a companion and no class, species or background in the content, it fails a check, as the TS throws. `NoPregen`
  stays: the player still needs a pregen until D26b.
- D25b, merged before this commit, added Aid, Lesser Restoration and Shield of Faith to the cleric's list, so the
  oracle's filter plays them too and a cleric companion's four spells are drawn among five first level ones.
- Tests: 51 new in `CompanionBuildTest` (5), `CompanionDrawsTest` (4), `CompanionGearTest` (6), `PartyCompanionsTest`
  (5), `StartingGearTest` (9), `LevelChoicePromptTest` (7), `CharacterClassPriorityTest` (4), `FirstLevelOffersTest`
  (3), `AnswerSamenessTest` (4) and `AbilityScoresSamenessTest` (4); D13's refusal test removed, `LevelOffersTest` asks
  Scholar of the character going up.
- Mutation: 45 mutants against these classes only, the control (a Short Rest label) surviving and 44 killed. Seven
  survived the first run (the spellcasting ability in the priority, twice the modifier, the average's half, mastery
  limited to trained weapons, two answer equalities, a background's feat left out of fighting styles) and the
  priority, gear, offers and sameness tests above now kill them. Ties are tested with the first of equals deciding
  (the cleric's handaxe among the weapons that hit as hard), and mutants that take the last of ties are killed.

Owed by later slices (from D26a1):
- D26a2: the species' and origin feats' choices, the other seven species, Dwarven Toughness's Hit Points.
- D26b: the sheet and point buy, and species-first order if the sheet uses it.
- ~~S8: typed names, the player's and a companion's (`RunSetup.Member.name`, a pregen's `hero`)~~: built ("S8 in D&D").
- The content loader: inferring the first level's choices, a background's tool by name across books, a class's tools,
  the fighting style feats.
- Whichever slice first plays one: a variant that boosts cantrips (the policy's preference), a spell that does nothing
  (offered last, not preferred).

Deviations (D26a2 as built, the species' and origin feats' choices and all nine species, in worktree re-roll-dnd-d13;
oracles `oracle-dnd-d26a2.ts`/`.out` run from the worktree with `RE_ROLL_ROOTS=plugins N=60` and every species, the same
with `CLASSES=fighter SPECIES=elf N=1500` into `scan-elf-fighter.out`, with `SKILLED_ACOLYTE=1 SPECIES=elf` (the
acolyte's feat made Skilled) into `oracle-dnd-d26a2-skilled-acolyte.out`, and `oracle-dnd-d26a2-offers.ts`/`.out`; mutants
`mutate-dnd-d26a2.py`, outputs `mutate-dnd-d26a2-1.out` to `-4.out`):
- What the oracle shows: after its class's first level picks, a companion answers its species' choices in the order the
  species lists them, then its background's feat's, then those of each feat picked at a species' choice, each as many
  picks as it counts, one at a time, among what is still on offer. A choice offering nothing is passed over with no draw
  (seed `comp-95` on content of the fighter and the elf alone: an acolyte who took Perception and Survival has no Keen
  Senses skill left). These are asked at the character's first level only; D25a's level-ups never meet them.
- Offers and preferences: a skill choice offers its skills the character isn't proficient in (background, class picks
  and earlier origin picks counted); a lineage choice the options not picked, and a companion prefers those the rules
  play, every SRD one, so it draws among all; Versatile offers the origin feats in the content's order but those taken,
  the background's among them, five of six for each SRD background, and prefers Ability Score Improvement, which is no
  origin feat, so it draws among all; a spell ability choice offers every ability it lists and prefers the highest score
  after the background's increase, the first listed of equals, so it always draws among one. Magic Initiate's spells are
  picked between scenes, so a Magic Initiate feat asks nothing here; Skilled asks three skills.
- Where the data lives: `Species` and `Feat` gain `choices`, of `OriginChoice` (`Skills`, `Lineage` of features, `Feat`,
  `SpellAbility`). It sits in `feature` beside `Feat`, which it names, so `feature` and `character` stay without a cycle.
  Versatile's choice carries the origin feats in the content's order, as a fighting style choice carries its feats; the
  content loader builds that list from the feats of the origin category, a feat printed with versions (Magic Initiate)
  left out for its versions. The acolyte's and the sage's feats are now Magic Initiate (Cleric) and (Wizard) with their
  own ids, so Versatile's offer can leave out each background's own.
- Picks are their own sealed `OriginPick` (`Proficiency`, `Lineage`, `OriginFeat`, `SpellAbility`), not `Pick`: the
  player's level-up decision never offers them, so they need no option or prompt until D26b's sheet asks them. The build
  gains the answers `Lineage` (a feature the character then has, after its first level's class features, as the TS
  lists it) and `SpellAbility`; an origin feat is answered as `Feats` and a skill as `Skills`, one answer per pick.
- One walk (`walk` in `LevelPicks.kt`) now serves a level's class choices and the origin's: the feats' choices continue
  from the answer where the species' stopped.
- Spellcasting ability: the TS casts a lineage's spells with the ability chosen for them, each other spell with its
  class's, and gives a character without a casting class the best of Intelligence, Wisdom and Charisma. A Kotlin
  character keeps one: a casting class's, else the ability chosen for its species' spells, else the best of the three.
  Equal for every companion (it chooses its highest, which is its casting class's ability or the best of the three).
  It differs for a character made by hand that chooses below its best or another than its class's: a tiefling wizard
  choosing Charisma casts its legacy's Fire Bolt with Charisma in the TS and with Intelligence here. Owed to whichever
  slice first lets a character cast with two abilities (D26b's sheet can make such a character).
- A lineage's spells: only the infernal legacy's Fire Bolt is a played spell, kept as always known
  (`Passive.PreparedSpells`). Not modelled: Dancing Lights, Prestidigitation, Druidcraft, Minor Illusion, Speak with
  Animals, Mending, Poison Spray, Chill Touch, Thaumaturgy, every lineage's level 3 and 5 spells and their free casts,
  and the high elf's cantrip swap (between scenes).
- Readers added for what the species give: `Passive.Resistance` (a character's damage response now reads its features'
  Resistances, where it had none: a dwarf's Poison, a dragonborn ancestry's, a tiefling legacy's), `Passive.SpeedBonus`
  (the wood elf's 5 feet), `Passive.HitPointPerLevel` (Dwarven Toughness, read by `maxHp`, so level-ups gain it through
  `CharacterAdvanced`'s difference), and sight reads Darkvision from every feature, not only the species' traits (the
  drow's 120 feet). `DamageResponse` gains `resisting`, which `resistingAll` and a character's response go through. The
  TS keeps a trait's `seesInDarkness` as Devil's Sight beside the species' Darkvision it reads from a trait's name, and
  `darkvisionOf` sees the farther; Kotlin's one Darkvision is that farther range, and Devil's Sight's magical darkness is
  D28's. The orc fixture gains its Darkvision.
- Traits no rule reads yet, each owed to the slice that plays it: the dragonborn's Breath Weapon and Draconic Flight; the
  dwarf's Advantage on saves against Poisoned and Stonecunning; the elf's Advantage against Charmed, Trance and its
  immunity to Sleep; Gnomish Cunning; the goliath's giant ancestries (Cloud's Jaunt, Fire's Burn, Frost's Chill, Hill's
  Tumble, Stone's Endurance, Storm's Thunder), Large Form and Powerful Build; the halfling's Brave, Nimbleness, Luck and
  Naturally Stealthy; the orc's Adrenaline Rush and Relentless Endurance; the tiefling's Otherworldly Presence. Breath
  Weapon, Luck and Relentless Endurance change a fight's dice, so a run with such a companion leaves the TS at its first
  fight until they play.
- Not modelled: a Repeatable feat. Versatile never offers a feat taken again, where the TS offers Skilled again. No SRD
  background gives Skilled, so no companion meets it.
- The TS bug D26a1 flagged was kept here, then fixed in Kotlin by D26a1's follow-up (see D26a1's deviations).
- Tests: 47 new in `OriginDrawsTest` (10), `OriginBuildTest` (8), `OriginOffersTest` (10), `OriginPolicyTest` (7),
  `InfernalLegacyTest` (3), `SpeciesTraitsTest` (8) and `DwarvenToughnessTest` (1), on a rulebook of all nine species
  (`THE_RULES_WITH_EVERY_SPECIES`) beside D26a1's two, whose tests and dice stay as they were. No SRD background's feat
  asks anything as a character is made, so an elf with an acolyte whose feat is made Skilled tests that a background
  feat's choices come after the species' (`THE_RULES_WITH_SKILLED_ACOLYTE_ELVES`).
- Mutation: 33 mutants against these classes only, the control (a Short Rest label) surviving and 32 killed. A mutant
  asking a picked feat's choices before the background feat's can't be told apart: no content gives both a background
  feat and a picked feat with choices (Skilled could only be picked twice as a Repeatable feat, not modelled). Every first/middle/last question has its deciding element tested in each place: the background feat left out of
  Versatile (first, middle, next to last), the lineage already picked (first, middle, last), the spell ability preferred
  (each of the three, and ties of the first two, the last two and all three).

Owed by later slices (from D26a2):
- D26b: the sheet asks the origin choices (`nextOriginPick`) and words their options and prompts.
- Whichever slice first lets a character cast with more than one ability: a lineage's spells with the chosen one.
- The content loader: the origin feats list for Versatile, a feat's versions in place of the feat, `Repeatable`.
- Each slice that plays one: the traits and lineage spells listed above as not read.

Deviations (D26b as built, the one-sheet creation and point buy, in worktree re-roll-dnd-lane2; oracle
`oracle-dnd-d26b.ts` run from the worktree with `RE_ROLL_ROOTS=plugins`, content filtered as D26a1's, into
`oracle-dnd-d26b.out` (halfling and orc) and with `SPECIES` set to all nine into `oracle-dnd-d26b-every.out`; mutants
`mutate-dnd-d26b.py`, outputs `mutate-dnd-d26b-1.out` to `-4.out`):
- What the oracle shows (TS `startSheet`, `changeSheet`, `completeDraft`, `recommend`, `pointsSpent`, `validScores`,
  `heroOptions` and `finishedCharacter`; every change the Kotlin sheet offers applied by TS's `changeSheet` from nine
  sheets, each test's path of answers, and made-up backgrounds and class orders): beside the pregens the player may take
  a ready hero of each class (`ready:<class>`, opening on the review) or build one (`build`, opening on the species, as
  the fighter, else the first class). Every part starts on the recommendation: the class's species (cleric and rogue an
  elf, fighter a dwarf, wizard a human; else the first), the background whose abilities stand highest in the class's
  priority, weighed squared, +20 for a caster whose feat teaches spells, the first of equals, only one with a feat; its
  increase +2 and +1 by priority and the standard array by priority (the companion's own, now shared); each pick the
  one a newcomer gets most from (a weapon the class starts with, in gear order; spells and feats by a curated order of
  names; skills by the priority of their ability, then a curated order; a species' spellcasting ability its highest;
  else the first). The class's picks come first, then the species' and origin feats' (D26a2's walk). The sheet draws no
  dice. Accepting emits `CharacterChosen` with the build, starting gear and tools, at maximum Hit Points.
- Point buy: costs 0 to 9 for 8 to 15 (two a step past 13), a budget of 27, any score outside 8 to 15 unbuyable. The
  standard array allows only its six values, in any order. Switching method drops the scores for the class's
  recommendation, which costs exactly 27.
- Changes as TS makes them: a species, background (its increase dropped), method (its scores dropped), scores,
  increase or pick change keeps the part looked at and refills only what no longer fits; a class change drops scores
  and increase, and a species or background still on the old class's recommendation; picks the new class still offers
  are kept in the order taken, origin picks too (a rogue elf's Survival stays when it becomes a cleric). Next walks
  species, class, background, abilities, skills, name, review: species-first order plays, settling D26a1's owed item.
- No typed answers (S8 not landed, `Decision` takes only offered options), decided here: the sheet's one decision
  (`dnd5.5e:build:player:sheet`, "Make your hero.") offers every change the rules allow from where it stands, each in
  TS's answer grammar so the ids read alike: `next` before the review, `accept` always (TS hides it before the review;
  `Option.hidden` doesn't exist), `at:` each other part, each other species, class and background in the content's
  order, the other method, the scores one step away (each pair swapped on the standard array, whose six all differ;
  each ability up then down by 1 within the table and budget with points), the background's other increases, and for
  each pick, the class's then the origin's, each other option its choice offered at its first pick
  (`pick:<slot>=<whole list>`). Every sheet TS's typed answers reach is reached by a chain of these. A ready rogue's
  review offers 96 with the halfling and the orc, 107 with every species (94 and 105 since D26a1's expertise follow-up). A change not on offer is refused by the
  decision, so TS's "ignores a change the rules don't allow" has no Kotlin case, and completion takes the scores and
  increase a draft holds as given (the TS re-checks them for typed answers).
- Slot keys: a class choice's as the level-up decision keys it (`skills`, `weapon-mastery`, `variant:<feature>`); an
  origin choice's by its owner's name and kind (`elf-lineage`, `elf-skills`, `elf-spellcasting`, `human-skills`,
  `human-feat`, `skilled-skills`), where the TS uses the content's choice ids (`species-keen-senses`, `feat1-skilled`);
  Kotlin's `OriginChoice` has no id, and each species and feat asks at most one choice of each kind. Per species, so a
  new species carries none of the old one's picks, as in the TS. An origin choice never offers what it took (D26a2), so
  completion's "not taken yet" test is the class's only. This settles D26a2's owed origin choices on the sheet, worded
  by their options; a choice's prompt (TS `sheetSlots`'s, for the UI's card) waits for the UI.
- The sheet reaches D26a2's one-casting-ability difference from the player's own choice (`pick:tiefling-spellcasting=cha`
  for a tiefling wizard); the spell ability follow-up below plays it as the TS does.
- `SPELL_ORDER` and `FEAT_ORDER` keep only the played names, in TS's order (a later slice adding a spell or feat adds
  its name where TS lists it); `SPECIES_FOR` only the played classes'. Since D29e all three are the old game's in full.
- Names: `name:` and the name step's text, `HERO_NAMES` and `heroName` are S8's (`Actor` has no name; built with S8). Labels use
  content ids where TS uses names (class, species, background); the content adapter brings names.
- Model added: `Species.id`, `Background.id` (options name them), `Feat.teachesSpells` (TS matches the slug
  `magic-initiate`; set on the three Magic Initiate fixtures), `name` on `CharacterClass.Id`, `Spell.Id` and `Feat.Id`
  (the curated orders go by name). `ScoreMethod` (ability) holds the standard array, the cost table and the budget.
  `Rulebook.Finding.NoPregen` now refuses only content with no pregen and nothing to make a hero from; `ChooseCharacter`
  offers the heroes only then. The policy never answers the sheet, as with the pregens.
- Tests: 100 new in `ScoreMethodTest` (10), `ReadyHeroTest` (7), `HeroAcceptedTest` (9), `SheetClassChangeTest` (6),
  `SheetChangesTest` (12), `SheetOptionsTest` (12), `SheetDecisionTest` (8), `ChooseHeroTest` (9),
  `RecommendedBackgroundTest` (9), `RecommendedPickTest` (5) and `SheetOriginTest` (13, on every species); the refusal
  message in `ChooseCharacterTest` reads "Not a character on offer".
- Mutation: 75 mutants against these classes only, the control (a Short Rest label) surviving, 73 killed, and one
  equivalent: the standard array compared as a set (six scores whose set is the array's six distinct values are the
  array). Earlier rounds' survivors (worth not squared, feats by offer order, picks replacing every slot, a change moving
  to the review, sheet equality without picks or origin picks, an origin pick no longer offered kept) are killed by
  tests added for them; four were unreachable and their code removed (the scores and increase re-checked, swapping
  equal standard scores, an origin pick taken twice). A spellcasting ability taken from the last of equals is killed by
  the tests of the best first, last and tied. Best-of questions are tested with the deciding background first,
  middle and last, and the first of equals.

- Equality (follow-up commits "D26b, equality" and "D26b, equality and spell ability", mutants
  `mutate-dnd-d26b-equality.py`/`.out`): `CharacterClass`, `Species`, `Background` and `Feat` compare by id, as `Pregen`
  does, so the sheet's frames and decision replayed on the same content read again compare equal. Fixtures that reused
  an id for other content now have their own (`skilled-acolyte`, the sight tests' `sighted-dragonborn`, and the eleven
  test classes that shared `test:class/plain`, whose fixture now asks an id). Tests: 10 in `ContentSamenessTest`.
- Spell ability (settles D26a2's owed one-casting-ability difference, oracle `oracle-dnd-d26b-spell.ts`/`.out`): a spell
  its species' traits or lineage keep prepared is cast with the ability chosen for them, though its class knows it too
  (a tiefling wizard's Fire Bolt with Charisma at +2, as the TS); every other spell with its class's (a tiefling
  cleric's Guiding Bolt with Wisdom at +5 beside its Fire Bolt with Intelligence at +2). Only the spell attack reads it:
  no species spell the rules play asks a save or heals. Tests: 6 in `LegacySpellAbilityTest`. Mutation for both: 13
  mutants, the control surviving and 12 killed.

Owed by later slices (from D26b):
- ~~S8: the name step's typed name, `heroName`'s suggestion~~: built ("S8 in D&D", below). Typed changes (`scores:`
  and `pick:` lists in one go): not ported, a deliberate difference recorded there.
- The content adapter: class, species and background names for the labels; `Feat.teachesSpells` from the content.
- The UI: grouping the sheet's options by part, and hiding Accept before the review if wanted.

**S8 in D&D: the hero's name, ready heroes', pregens' and companions' names.** Built on `claude/kotlin-names` with
the engine half (`engine-slices.md` section 54); oracle scripts `oracle-s8.ts`, `oracle-s8-sheet.ts`,
`oracle-s8-swap.ts` and `oracle-s8-e2e.ts`, run from the worktree.
- What the old game did (oracle):
  - The sheet decision carries `text: {label: "Change", maxLength: 300}` on every part. A typed `name:<text>` is the
    name when the rest is trimmed, 1 to 40 characters and holds no control, format or unassigned character. Any other
    typed text the engine takes (a name too long, one with a space before it, an empty one, words that name no change)
    is answered and logged and the same sheet is asked again unchanged; text the engine refuses (a tab, over 300) is
    refused as an unknown option.
  - The name is kept through every later change (class, species, method), a second name replaces the first, and the
    hero begins under it. Unnamed, a hero goes by `HERO_NAMES` by its class's slug (Grenna Stormhide, Velis Ashsong,
    Aelar Dawnward, Mogra Thornroot, Bruni Ironhold, Kesh Emberpalm, Tamsin Hale, Wren Ashby, Sylas Quickstep, Nym
    Starfire, Kallista Vex, Edric Quill), else by species and class. A pregen goes by its `hero`, else its label.
  - The player is "You" until chosen; each companion goes by the name `rollCompanions` drew on the world dice
    before the system made the run (u8a: Tobin, Bram, Oren; u8b: Oren, Sera, Ivy; p1-0: Oren, Sera, Tobin; s10f: Sera,
    Bram, Oren). Kotlin's `Party` already drew those names in that place; D&D did not read them. No die is added.
  - The name step's view: intro "Call your hero anything you like." and `{label "Name", value draft.name ?? heroName,
    prefix "name:", maxLength 40}`; the hero card's title and the review's Name are `draft.name ?? heroName`; a ready
    hero's label is `heroName`.
- Built: `Actor.name` (the fold of `CharacterChosen` writes it, null included; `createRun` writes each member's),
  `CharacterChosen.name`, `Pregen.hero`, `Sheet.name` and `Draft.name`, `SheetChange.Name` (`name:` and the text,
  never offered, `TYPED = TextAnswer("Name", 40)`), the sheet decision's `text = TextAnswer("Change", 300)`,
  `MakeHero.answered` reading a typed name and turning any other typed text into `Look(at)` (the sheet unchanged), and
  `CharacterClass.heroName`. The view (`DndView`): `Names.of` reads `Actor.name` first (a pregen's hero, then a
  build's pregen, for saves made before names were kept), then, for a hero of a class with no hero's name, which is
  chosen under no name since the rules hold no content's words, its species and class ("Dwarf Cleric", as the old
  `heroName` fell back to; validator round, `NamelessHeroTest`), then the id; the greeting reads `CharacterChosen.name`;
  `HeroSheets` gives the hero card's title, the review's Name and `Creation.name` on the name part; `WaysIn` labels a
  ready hero by `heroName`. `DndEntry.hero` and `ContentWords.hero` are gone, their one reader moved to `Pregen.hero`.
- Deliberate difference: typed `scores:` and `pick:` lists are not parsed. The sheet here offers every change as an
  option (D26b), so the only text a player types is a name; a typed list is taken as words naming no change, and the
  sheet is asked again. The old game's review offered only `accept` with typed changes; here it offers every change.
- Saves: new and optional, each locked in `every-dnd-kind.json`: an actor's `name`, `characterChosen`'s `name`, a
  sheet's `name`, and the sheet change `name`. The first golden save reads as before (no names).
- Proved on the old dice: `DiceRolledOnDndTest` replays u8a through the camp and `RestedOnDndTest` s10f, unchanged but
  for the companions' names in the long rest's words; `PartyCompanionsTest` shows a companion's name draws nothing.
- Turned on: the recorded comparisons with no name mapping (`Compared`'s titles and greeting, `Recorded.kt`'s
  `namedAsRecorded`, `RecordedMomentsTest`'s ways in, `RecordedHeroBuiltTest`'s hero title and review Name). No pin in
  `DndBlackBoxPartsTest` moved. Alert's swap reads "Swap with Oren" as the old game's.

**D27. Surprise, hiding and searching.** Size S-M. The `surprise` effect and Disadvantage on initiative; Hide and
Search in full; unseen attackers. TS: `legendary.ts` (`surpriseEffects`), `combat/start.ts` (surprise),
`actions/hide.ts`, `fog.ts` (`unseenFoe`, `searchStep`). Depends: D18. Oracle: `tests/senses.test.ts` shipped cases.

Deviations (D27 as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d27.ts`/`.out` run from the worktree
with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d27.py`, outputs `mutate-dnd-d27-a.out` to `-e.out`):
- The oracle replaces `tests/senses.test.ts`, whose shipped cases are light, Blindsight and Truesight (D28's). It runs TS's
  `surprise` story effect and its fold, `startEncounter` on the roadside fight with each side caught on scripted d20s,
  `nextDecision` on fights set up by hand (Study, Grapple, Shove, Ready and features filtered), `takeAction` with Search
  and Hide, and `decidePolicy` for goblins and companions on ground of 100 by 100, beyond every attack's range.
- What the oracle shows:
  - The `surprise` effect names the side caught, the party or the enemies; the state keeps it, a later one replacing
    it, and the fight's start spends it. At the start that side rolls Initiative with Disadvantage, together with
    Incapacitated and against Invisible's Advantage (both at once roll one d20).
  - Hide keeps its Stealth total in the hidden mark.
  - Search (`tactic:search`, "Search for hidden foes (Perception)") is offered to anyone with its action, monsters and
    companions too, while a foe in the fight's order hid, standing or down; it comes after making a dying ally Stable
    and before escaping a grapple. Taking it spends the action, makes one Wisdom (Perception) check against the lowest
    total among the hidden foes, and ends `tactic:hide`'s effects on each foe, in the fight's order, whose total it
    reaches; then `checkCombatEnd` and `afterAction`.
  - The shared finish searches with nothing chosen, after escaping a grapple and before a Dash with the action, for a
    monster or a party member alike.
- Built: `DndEffect.Surprise` and `DndEvent.SurpriseSet` (both naming the caught `Actor.Side`), `DndState.surprise`
  (cleared by `CombatStarted`), the caught side's Disadvantage in `rolledInitiative`; `ActiveEffect.What.Hidden` (the
  hidden mark with its Stealth total as a `Dc`, in place of `Took(Tactic.Hide)`) read by `Actor.hiddenAt`;
  `CheckInAFight.total`; `TurnChoice.Search`, `system/Searching.kt` (`maySearch`, `searched`), and the Search step in
  `finishedTurn`.
- Deliberate differences and choices:
  - `combat.surprised` is not kept: nothing in the rules reads it (TS keeps it for the screen).
  - Search's DC is the lowest total with no floor of 15, as TS: every total is 15 or more, since only a success hides.
  - Not played, as no modelled content has them: Alarm's and a Faithful Hound's `alert` (the party not caught), Bonus
    Action Search, ravenloft-horrors-within:feat/sharp-eye and other `keen` checks, the Cloak of Elvenkind's second roll at Disadvantage, phb:feat/skulker,
    Naturally Stealthy, arcana-unleashed:feat/spell-subterfuge's `hideNow`, Haste's Hide, dmg:item/nature-s-mantle (`dimHide`), and Supreme Sneak's
    Stealth total on the attack and its Stealth Attack.
  - Study (handed to D27 by D18a) is not built. Its check only reports what is learned, and choosing the skill needs a
    monster's creature type, which `Monster` does not model; the srd52 cleric's Arcana also needs Divine Order (D24c).
    Left for the coordinator to place.
- Earlier slices' tests changed: `TacticFixture.hiding` takes the Stealth total (17 unless a test says otherwise),
  `HideTakenTest` expects each hider's total in its mark, and `ReplayFixture` names the new event.
- Tests: 55 new in `SurpriseTest` (10), `SurpriseSetTest` (5), `SearchChoiceTest` (13), `SearchTakenTest` (17) and
  `SearchPolicyTest` (10). The hidden foe Search is offered for, and the lowest total that sets the DC, are each tested
  first, in the middle and last.
- Mutation: 48 mutants and a control (D15's run-up), against these classes and `HideTakenTest`, `HideChoiceTest` and
  `HiddenTest`; the control survived and all 48 were killed. One survived the first run (Disadvantage on Initiative from
  surprise alone, dropping Incapacitated's) and was killed by a new test (a stunned fighter facing goblins caught
  unaware); one more, searching before the Bonus Action Hide, came with its test (a goblin that may hide).

Owed by later slices (from D27):
- D28: the fog's parts of hiding and searching: `unseenFoe`, the party's `searchStep` when it sees no foe, Search offered
  to the party only for a foe that hid where the party sees its square (`searchable`), Hide where a foe sees the hider's
  square not at all (`seeing` none in `hiddenFromAll`), and attackers and targets unseen in darkness (`unseenTarget`,
  `unseenAttacker`); until then unseen is only Blinded and Invisible.
- To be placed: Study of a foe (above).

**D28. Light, senses and the fog of war.** Size M.
Scope: light at a square, darkvision and other senses, what a viewer sees, the squares the party has revealed,
which foes each side knows about, and the reveal after every step (`withReveal`), including the reweighing of the
party's damage share that it does.
TS: `sight.ts` (`lightAt`, `sensesOf`, `seeing`, `blindedTo`), `fog.ts` (`fogged`, `partySight`, `knows`,
`knownFoes`, `revealedSquares`, `withReveal`), `state.ts` (`squaresSeen`, `damageShareLowered`).
Depends: D17. Needed before D30 because both shipped encounters have a battlemap, and a battlemap fight has fog,
which changes whom policy targets.
Oracle: `revealedSquares` on the road map from each start; `knownFoes` before and after moving; `tests/fog.test.ts`.
Edge cases: dim light and darkvision; a foe heard but unseen; revealed squares only grow; monsters know everything.
Deliberate difference: no `MAPS_KEPT` cache.

D28 is built in two commits: D28a, light and senses (`sight.ts`), and D28b, the fog of war (`fog.ts` and its readers).

Deviations (D28a as built, branch `claude/kotlin-dnd-rules-d13`; oracle `oracle-dnd-d28a.ts`/`.out` run from the
worktree with `RE_ROLL_ROOTS=plugins`, mutants `mutate-dnd-d28a.py`, outputs `mutate-dnd-d28a-a.out` to `-c.out`):
- The oracle runs TS's `lightAt`, `sensesOf`, `seeing`, `blindedTo` and `seesInvisible` on a fight set up by hand (30 by
  30, Dim Light down column 10, Darkness on every row from 15 down), the `attackRoll` frame on scripted d20s, `move`
  for Opportunity Attacks, `nextDecision` for Hide, and `makeJudge` threats, with goblin warriors made up to print
  Darkvision 60 ft., Blindsight 10 ft. or Truesight 30 ft. in their text.
- What the oracle shows:
  - A square is in Darkness where the map marks x, in Dim Light where it marks d, and in Bright Light elsewhere, out of
    a fight, and on no square at all.
  - A monster's senses are read from its text ("Darkvision 60 ft.", any case, the farthest of a sense printed twice); a
    character's Darkvision comes from its species' traits. The goblin warrior and the chief print no text, so no
    shipped monster has a sense, and every pregen is human.
  - A viewer sees a square in Bright or Dim Light however far, and one in Darkness only within its Blindsight,
    Truesight or Darkvision. Feet to or from no square are 0, so a viewer with no square sees in Darkness only with a
    sense, and no square at all is in Bright Light. Being Blinded is not part of seeing a square.
  - Blinded counts only beyond the viewer's Blindsight; Invisible only beyond its Blindsight and Truesight, never to
    itself.
  - An attack at a creature on a square the attacker doesn't see has Disadvantage, and one from a square the target
    doesn't see has Advantage, alongside Blinded and Invisible read through the senses. The judge reads Blinded and
    Invisible through the senses too, but not the light.
  - A foe makes an Opportunity Attack only on a mover it sees: not one Blinded beyond its Blindsight, not one the mover
    is Invisible to, and not one on a square too dark for it; each foe is asked apart.
  - Hide is offered when each foe standing is Blinded to the hider, sees it from behind at least Three-Quarters Cover,
    or doesn't see its square at all. Dim Light is seen, so it hides nothing.
- Built: `grid.Light`; `Terrain`'s squares in Dim Light and in Darkness (`Battlemap.of` reads d and x) and
  `Terrain.light`; `creature.Senses` (Darkvision, Blindsight, Truesight in feet); `Monster.senses` from its text;
  `Passive.Darkvision` on a species trait; in `system/Sight.kt`, `lightAt`, `Actor.senses`, `squareOf`, `sees`,
  `blindedTo` and `unseenInvisible`, read by the attack roll, `likelyEdge`, Opportunity Attacks and `mayHide`.
- Deliberate differences and choices:
  - `seeing`'s three answers become one yes or no (`sees`): nothing in the rules tells "clear" from "dim" (TS reads only
    "none"), so the third answer has no reader.
  - A map's own light (`light: dim` or `dark` for the whole map) is not built: no shipped map sets it and the battle map
    is read from codes. The content adapter adds it with the map's other fields.
  - A species' Darkvision is a typed passive, `Passive.Darkvision(feet)`, which the content adapter gives a trait
    named Darkvision (or one whose text starts with it), with its feet from the text or 60; TS reads the trait's name
    and text each time.
  - Not played, as no modelled content has them: zones (Darkness, Fog Cloud and the like, `obscuring`, `hazed`), light
    a creature or spell sheds (`lit`, `glows`, `shaded`, `revealed`), `sightLimit`, Devil's Sight, seeing one's own
    Darkness, X-ray vision, See Invisibility and True Seeing's effects, `outlined`, phb:feature/ranger-gloom-stalker-umbral-sight, the swallowed
    attacker's `inside`, `whereItWorks` and dmg:item/nature-s-mantle's `dimHide`, and senses from companions' text and from
    feats or items (phb:feat/blind-fighting, Goggles of Night).
- Earlier slices' code changed: Opportunity Attacks ask each foe whether it sees the mover, where Invisible was asked
  once for all; `mayHide` takes the rulebook. `SrdMonsters.goblinWarriorPrinting(text)` and
  `fighterPregen(count, species)` are new fixture seams.
- Tests: 92 new in `LightTest` (7), `SensesTest` (10), `PrintedSensesTest` (7), `SeeingTest` (12), `BlindedToTest`
  (11), `AttackInTheDarkTest` (8), `AttackSensesTest` (8), `MoverUnseenTest` (8), `HideInTheDarkTest` (10) and
  `ThreatSensesTest` (11). The foe with Darkvision that keeps the fighter from hiding is tested first, in the middle
  and last of three; the foe with Blindsight that provokes is first and second of two.
- Mutation: 49 mutants and a control (D15's run-up), against these classes; the control survived, as did one
  equivalent mutant (Dim Light checked before Darkness: a map gives a square one code, so no square is both). Four
  survived the first run and were killed by new tests: corners opened on dark ground (the ground's copy dropped its
  Darkness), a Darkvision goblin with no square, and a blinded goblin with Blindsight and a goblin facing an Invisible
  fighter in the judge's threat of the goblin.

Owed by D28b (from D28a): `sees` from another square than the viewer's (the fog's `seenFrom`), and every item of D27's
"Owed by later slices" about the fog.

Deviations (D28b as built, branch `claude/kotlin-dnd-rules-d13`; oracles `oracle-dnd-d28b.ts`/`.out` (the shipped
fights' start, walks on the road, and fights set up by hand in a fogged room of 12 by 7 with a wall down column 6 and a
door on row 3, lit or dark) and `oracle-dnd-d28b-replays.ts`/`.out` (D20c's six all-policy replays with the fog's events
counted), run from the worktree with `RE_ROLL_ROOTS=plugins`; mutants `mutate-dnd-d28b.py`, outputs
`mutate-dnd-d28b-a.out` and `-b.out`):
- What the oracle shows:
  - A fight is fogged when its map is cropped from a picture (TS: `combat.fog` and a `map` with its crop). The picture is
    named with its cell size (the crop over the squares, rounded with a half up) and the map's 0, 0 falls on the crop's
    corner in cells; both shipped encounters are drawn on `assets/road-map.webp` at 100 by 100, from its corner.
  - What the party sees: from each party member standing on the map, the squares found outward with no Total Cover
    from walls (walls count, only open squares lead on), and of them, with any Dim Light or Darkness on the map, those
    it sees by the light; then each foe on the map whose square is among them or that a line either way joins to a
    party member who sees its square, its square then counted seen. A foe that hid is seen only within a party
    member's Blindsight or Truesight. The monsters know everyone; so does the party with no fog.
  - Every frame, and the fight's start, ends by adding `squaresSeen` with the picture's cells the party sees for the
    first time once its events land (none with no events, none with no fog), and a party member's walk adds what it
    saw from each square of its path. The cells are kept from fight to fight: the rearguard after the roadside shows
    only 11,0.
  - When the party first sees one more foe, the share is weighed again at the difficulty's own share on the foes seen
    and `damageShareLowered` added only if lower by more than 1e-9.
  - Fog changes whom the rules aim at: the attacks and spells offered (`inReach`), Help, Grapple and Shove, the off-hand
    attack, Cleave's next foe, the order of squares to move to, `stepToward` and `approach`, the judge's foes, threat
    and crowding, the pressure the share is weighed on, flight, and the tactical finish's Dash and Dodge read only the
    foes the side knows of. A party member with no foe in sight steps toward the nearest square the party doesn't see
    (`searchStep`), and is offered Search only for a foe that hid where the party sees its square.
  - In the six all-policy replays fog changes no choice: every log is the same, and the party ends having seen 169
    cells of the road at the roadside and 170 at the rearguard. The other shipped-fight replays still match.
- Built: `grid.Picture` (`Id`, `Crop`, `of`), `Battlemap.picture`, `Combat.picture`, `CombatStarted.picture`,
  `DndState.revealed`, events `SquaresSeen` and `DamageShareLowered` and their folds, `Terrain.allBright`, and
  `system/Fog.kt` (`fogged`, `partySight`, `knownBy`, `revealing`, `reweighed`, `searchStep`), with `DndSystem` wrapping
  `runFrame` and `startEncounter` in `revealing`; `sees` takes the square it is asked from.
- Deliberate differences and choices:
  - Sight and fog live in `dnd.system` (`Sight.kt`, `Fog.kt`), not packages of their own: they read `Rulebook` and the
    stat blocks there, so their own package would make a cycle with `system`. The coordinator agreed (2026-12-07).
  - No caches (`MAPS_KEPT`, `sights`, `revealedSets`): sight is worked out each time (the six all-policy replays run
    in about 2 seconds). `knownBy` works the party's sight out once per question and hands back a test.
  - No `fog: true` flag beside the map: a fight is fogged exactly when its map has a picture, so the two can't
    disagree.
  - `squaresSeen` holds a set of cells, not a list in the order seen: nothing reads the order, and `revealed` is a set.
  - `unseenFoe` and `revealedSquares` (the screen's: the board, the turn order and the journal leave unseen foes out)
    are not built; `revealed` holds what `revealedSquares` reads. Tremorsense, X-ray vision and decoy images' eyes in
    `partySight`, zones and spells' walls in the line of sight, and Prismatic Wall's layers in `searchStep` are not
    played, as no modelled content has them.
  - The line either way in `inView` is kept though one mutant shows it changes nothing here: Total Cover from walls
    came out the same both ways on 300 random maps probed in TS (`probe2-d28b.ts`), so it is kept for maps with
    opened corners.
- Earlier slices' tests changed: the shipped encounters' fixtures carry the road's picture, so `FightStartTest`'s
  roadside and rearguard starts expect it and the cells seen; `aStart` takes them; `ReplayFixture` logs a share lowered
  and returns the run as well (`replayedRun`); `weighedAt`, `at` and `thatThePartyMayFlee` keep the picture and what was
  seen.
- Tests: 86 new in `PictureTest` (6), `FogStateTest` (9), `PartySightTest` (10), `FogInTheDarkTest` (4),
  `KnownFoesTest` (6), `SearchInTheFogTest` (5), `RevealTest` (12), `ShareReweighedTest` (7), `FogPolicyTest` (9),
  `SearchStepTest` (5), `FogJudgeTest` (7) and `ReplayFogTest` (6). Every expected value is the oracle's.
- Mutation: 51 mutants and a control (D15's run-up), against these classes and `FightStartTest`; the control survived,
  and so did the line either way in `inView` (above). Five survived the first run and were killed by new tests: a goblin
  seen down the room's top edge with its square, stepping on while seeing the same goblins, a goblin searching for a
  dying fighter that hid, a fight begun on a picture against one on none, and Help offered only against a goblin seen.

Owed by later slices (from D28):
- Done: before D29, when both lanes are quiet: the grid package split of D4a's note (`grid`, `grid.ground`, `grid.area`,
  `grid.battlemap`) as one mechanical commit; `dnd.system` keeps growing, and that split is the moment to lift a senses
  seam out of it so sight and fog can move to packages of their own.
  Built as one commit, behaviour unchanged. The seam is `sight.SensesOf`, one member, a creature's senses, which
  `Rulebook` implements by its old `Actor.senses(rulebook)` (now `system/CreatureSenses.kt`); every caller still passes
  the rulebook. `sight` holds all of old `Sight.kt` but that. `fog` holds the party's sight and who a side knows of
  (`PartySight`, `fogged`, `partySight`, `knownBy`, and `seenFrom`, now internal). What reads the rules' steps,
  movement and the share stays in `system`, since it reads `DndFrame`, `DndResume`, `squaresToMove` and `weighedShare`:
  `Stepped`, `revealing` with `reweighed` (`Revealing.kt`) and `searchStep` (`SearchStep.kt`). `SeeingTest` and
  `BlindedToTest` moved to the test package `sight`, `PartySightTest` and `KnownFoesTest` to `fog`; the rest of the fog
  and sight tests play whole steps of the system and stay in `system`.
- The YAML adapter: a battle map's `image` and `crop` into `Picture.of`, and a map's own `light` (D28a).
- The screen: `unseenFoe` and `revealedSquares` from `partySight` and `revealed`.
- To be placed: Study of a foe (D27), which reads the foes the side knows of.

**D29. Content kinds and references for the registry.** Size S.
Scope: `DndSystem.definition.contentKinds` complete for every kind modelled, the `precedence` hook (S12), and
`Rulebook.of` findings wired to what the registry reports. Mostly a check that D6-D26 each registered their kind.
Depends: E9 (registry) for the reader. Oracle: per-kind entry counts of TS `loadRun` for `srd52` + `goblin-ambush`.

Deviations (D29a as built; the plan's D29, oracle `oracle-dnd-d29a.ts`):
- `DndSystem.definition.contentKinds` names the ten kinds `plugins/dnd` models, each by its folder and the kind its
  ids carry (`ContentKinds.kt`): `classes` class, `subclasses` subclass, `species` species, `backgrounds` background,
  `feats` feat, `features` feature, `spells` spell, `equipment` item, `monsters` monster, `pregens` pregen. The TS
  declares 48 folders; the other 38 (tables, traps, glossary and lore kinds, and more) have no class here (rule 5).
- Not listed, and shipped in `srd52`: `conditions` (15 entries; TS reads them as glossary text, and play knows the
  conditions as the `Condition` enum) and `companions` (4; no class yet). The YAML reader refuses a folder the
  definition does not name (`Told.UnknownFolder`), so `srd52` cannot open under D&D until D29b settles them; see
  D29b. Coordinator decision owed: list them as kinds whose entries D29b reports as `NotPlayedYet`, or have the
  reader leave lore folders alone.
- The per-kind counts cannot be checked in `plugins/dnd`, which reads no files. The oracle's counts for `srd52` +
  `goblin-ambush` (TS `contentIds`, 1251 in all) are D29b's acceptance check: backgrounds 4, classes 12,
  companions 4, conditions 15, equipment 205, feats 20, features 294, monsters 333 (332 of `srd52`, 1 of
  `goblin-ambush`), pregens 4, species 9, spells 339, subclasses 12.
- The `precedence` hook (S12) is `precedence(plugin)` in `dnd.system` (`Precedence.kt`): phb 0, monster-manual 1,
  dmg 2, any other plugin 3 (an adventure too), srd52 4, as the oracle ranks them. S12 puts it on `SystemDefinition`,
  which has no such member and which this slice may not change; nothing in the engine reads a rank yet (the manifest
  reader checks a plugin's `precedence` list and drops it). So the hook is a plain function a behaviour test reads,
  for the registry or D29b to call. Coordinator decision owed: the kernel member S12 asks for, on the engine track.
  The 2014 rank (5) and the `edition` hook are not ported, as S12 says.
- `Rulebook.of`'s findings against the registry's: `PregenTwice` cannot come from loaded content, since `Pregen.Id`
  wraps a `ContentId` and the registry already refuses an id declared twice (`Library.Finding.DeclaredTwice`), and
  ids of two plugins never clash. It stays as the guard of the public factory. `NoPregen` is D&D's own; it reaches
  the player as a kernel `Issue` through D29b, which builds the rulebook from the library and words its findings
  as `ContentIssues` words the registry's. A reference to nothing is the registry's `UnknownReference` over D29b's
  decoded entries' `references`, so `Rulebook.of` gains no reference finding of its own.
- Tests: `DndDefinitionTest`'s empty-folders test became the folder-to-kind map; `PrecedenceTest` (6), each rank from
  the oracle and the five books met in an order that sorts every one. Mutation (`mutate-dnd-d29a.py`): 34 mutants and
  a control against `DndDefinitionTest` and `PrecedenceTest`; the control survived, 33 were killed, and one survived:
  checking the SRD after the leading books, which is equivalent since the SRD is none of them.

**D29b. DndFiles: D&D read from YAML.** Size M.
Scope: module `adapters/output/dnd-files` (owner: the D&D track), depending on `plugins/dnd`, `content-yaml` and
`adapters/output/save`; it holds `DndFiles` beside D29c's `DndRecords` (engine slice 32's validator round). `DndFiles`, D&D's `SystemFiles` and `StoryFiles`: each of D29a's content kinds decoded into its domain
class, an adventure's encounters, checks, effects and predicates into D&D's; an unplayed piece dropped and reported
as `NotPlayedYet` (Q3); the `Rulebook` built from the library in precedence order with its findings told as issues. That
order is the played adventure first, then the plugins its manifest's `precedence:` list names, then the rest by
D29a's `precedence` with ties by plugin id, and each plugin's entries by id; rank alone is not it (an adventure ranks
3, as any unnamed book). The manifest reader checks the `precedence:` list and drops it, so keeping it is owed by the
engine track. Settles the `conditions` and `companions` folders (D29a's deviations). Owed from D28: a
battle map's `image` and `crop` into `Picture.of`, and a map's own `light`. Worked example: `fixtures/system-d6-files`
(`D6Files`).
Depends: D29a; the engine's `content-yaml` (built, engine slices 25 to 27). Oracle: D29a's per-kind counts of TS `loadRun` for `srd52` +
`goblin-ambush`, and every shipped entry decoded or reported.

Deviations (D29b as built, part 1a, D29b1a; oracles `oracle-dnd-d29b.ts` (what every kind holds and every kind of
piece it uses), `oracle-dnd-d29b-keys.ts` (the keys each kind's schema knows), `oracle-dnd-d29b1a.ts` (the values read) and
`oracle-dnd-d29b1a-formula.ts` (the formulas' values), mutants `mutate-dnd-d29b1a.py`):
- Split, as the coordinator approved: D29b1 is `SystemFiles`, built in parts, each its own commit: D29b1a the module,
  `DndEntry`, `NotPlayedYet` and the reading of classes, subclasses, backgrounds and equipment; D29b1b features, feats
  and species; D29b1c spells; D29b1d monsters and pregens. D29b2 builds the `Rulebook` from the library, D29b3 is
  `StoryFiles`.
- Two engine seams are missing, raised with the engine track: `Decoded` is only read or refused, so a piece not played
  has no channel of its own, and `Library` cannot list its entries (nor does `YamlContentSource` hand its table the
  library), so no rulebook can be built from what is read. As the coordinator decided (option b), each `DndEntry`
  carries its own `notPlayed` list, so nothing is dropped unseen, and a later slice surfaces them once the library can
  be walked.
- `DndEntry` is the adapter's own sealed type, not a domain class: the rules' classes hold resolved graphs (a class its
  `Feature`s, `Subclass`es and `Spell`s), which one item of one file cannot build. An entry holds what the rules play of
  it, the domain's own values where they stand alone (`Item`, `Armor`, `Weapon`, `Shield`, `SpellSlots`,
  `WeaponTraining`, `ArmorTraining`, a class's `Choice`s) and other content by id, which are its `references`, so the
  library checks them. `ClassEntry`, `SubclassEntry`, `BackgroundEntry`, `EquipmentEntry` (an `Item` and the `Gear` it
  is: `Worn`, `Wielded` or `Held`) and `UnplayedEntry`.
- Until its part lands, an entry of a kind not read yet (species, feats, features, spells, monsters, pregens) is an
  `UnplayedEntry`, kept by id and told whole as not played, so `srd52` opens under D&D now. D29a's open question is
  settled the same way: `conditions` (kind `condition`) and `companions` (kind `companion`) are in `CONTENT_KINDS`, and
  their entries are `UnplayedEntry`s.
- Each key of an item is one of four: read into what plays, with typed flaws; one the content's schema knows and the
  rules do not play, told as `NotPlayedYet(at, piece)` with its place and left unchecked; descriptive text (`name`,
  `text`, `automation`) and the base keys (`playsAs`, `reprint`, `library`) checked and not kept; any other key refused
  (`UnknownKeys`). A value of a closed set the content knows and the rules do not play (a weapon's `heavy`, `loading`
  or `range` property, a choice's kind, a formula term's kind, Expertise in `any` skill) is told the same way, and the
  rest of the entry plays. An empty list or map writes nothing to play and is not told, as the old loader's defaults
  are empty.
- Deliberate differences, each a value the domain cannot hold, refused as a typed flaw where the old loader took it:
  a name of spaces only (`Blank`); a weapon with a range exactly when it is neither thrown nor fires ammunition, a long
  range shorter than the normal one, slots for more than nine spell levels, a background's ability given twice or more
  than two skills, an amount of neither dice nor a bonus, dice counted by a scaling number with no dice (`InvalidInput`,
  `Problem`'s nearest word, which this slice may not add to); a scaling number that is not whole. A choice told as not
  played is not asked, and a formula term not played is left out of its sum (Q3: the piece is dropped and told).
- What is read here and what the rules' fixtures hold differ where the rulebook works things out: a class's Cantrips,
  Spells, Subclass, Fighting Style and Variant choices and the Fighter's and Rogue's weapon masteries come from scaling
  numbers and features, and a class's grants keep every feature id, played or not; D29b2 derives them. A background's
  tool is kept by its name ("Gaming Set"), as the content writes it; D29b2 finds the item by name. A class's
  `pactMagic` is worked out here, from a level granting a feature whose id ends in `pact-magic`. An entry's `reprint`
  is checked and not kept; leaving reprinted entries out of what plays is D29b2's (srd52 has none).
- Tests (81): `ShippedContentTest` (1), every folder of `srd52` read through the adapter's own `readContent` with the
  counts of D29a's oracle (classes 12, subclasses 12, backgrounds 4, equipment 205, conditions 15, companions 4, feats
  20, features 294, monsters 332, pregens 4, species 9, spells 339); `EquipmentReadTest` (7), every weapon, armour, the
  shield, the catalogue's names and costs and the potion's healing against the rules' SRD fixtures, compared through
  what they do (`WeaponSeen`, `ArmorSeen`, worked out for `ACreature`); `EquipmentNotPlayedTest` (6),
  `EquipmentFlawsTest` (11), `BackgroundsTest` (10), `ClassesTest` (10, against `FIGHTER`, `ROGUE`, `CLERIC` and
  `WARLOCK`), `ClassesNotPlayedTest` (10), `ClassesFlawsTest` (9), `SubclassesTest` (5), `UnplayedKindsTest` (5),
  `FormulaTest` (7, each formula's value from the old evaluator). Entries are read through `readContent` from a
  storage holding the shipped SRD beside a small adventure, since content-yaml's YAML values cannot be built outside
  it. Mutation: 59 mutants and a control. The 56 on the module ran its whole test suite, every class of which is this slice's own; the three on `CONTENT_KINDS` ran
  `DndDefinitionTest`, `ShippedContentTest` and `UnplayedKindsTest` alone. The control survived and all 59 were
  killed, after four mutants were rewritten (three did not compile, one was equivalent) and two survivors were killed
  by new tests (a list read on past a bad item, telling a background's abilities twice; an empty map told).

Owed by later slices (from D29b1a):
- D29b1b to D29b1d: species, feats, features (their passives, activations, uses and variants), spells, monsters (each
  size not played told, as D19d owes) and pregens, each replacing its `UnplayedEntry`.
- D29b2: the `Rulebook` from the library, once the engine can list a library's entries in precedence order; the
  derived class choices above; a background's tool by name; reprinted entries left out; `NoPregen` told as an issue;
  every `NotPlayedYet` surfaced; content holding every class, species and background a pregen names (from D29c1).
- D29b3: `StoryFiles`, with D28's battle map `image`, `crop` and `light`; and `goblin-ambush`'s own entry (its one
  monster) read, which no test here reaches, since its story needs `StoryFiles`.
- Engine track: a channel for `NotPlayedYet` in `Decoded` and `Content.Read`; a library's entries in order, and the
  library handed to the table; a manifest's `precedence:` list kept.

Deviations (D29b as built, part 1b, D29b1b; oracles `oracle-dnd-d29b1b-keys.ts` (every key of each schema the three
folders use and every kind of each union), `oracle-dnd-d29b1b-values.ts` (the values of each closed set the played kinds
read), `oracle-dnd-d29b1b.ts` (each snippet the tests read, parsed by the old schemas: taken or refused, and what it
decodes to), with D29b1a's `oracle-dnd-d29b.ts entries` for the shipped entries; mutants `mutate-dnd-d29b1b.py`):
- Features, feats and species are read into `FeatureEntry`, `FeatEntry` and `SpeciesEntry`, replacing their
  `UnplayedEntry`. Every srd52 entry of the three folders reads (features 294, feats 20, species 9).
- `FeatureEntry` holds the name, the passives (the domain's `Passive`s), the uses (`Feature.Uses`), the activations
  (`Feature.Activation`s), the variants (`Feature.Variant`s) and the spells it always gives by level, by id (its
  `references`). `Passive.PreparedSpells` holds `Spell`s, so it is D29b2's, from these ids: only the played spells,
  as the infernal legacy's Fire Bolt alone in the fixture, and the level a class or character reaches.
- `KnownKinds` lists every kind of passive (262), modifier (103), leaf effect (97), resolution (3) and choice (10) the
  schemas know, from the keys oracle, so a kind of any book that is not played is told and only an unknown kind refused.
- Each shape the rules play is recognised exactly; any other key or value is told and the piece left out whole (a
  passive, an activation, a resource, a choice), so nothing plays other than as written. Where the old loader leaves a
  term out of a formula's sum (D29b1a's `FORMULA`), a passive or activation reading that formula is left out whole.
  The mapping: `modifier` `bonus` `to: ac` with a flat amount and `armor: any` is `ArmorClassInArmor`; `to: initiative`
  of the Proficiency Bonus alone `ProficiencyToInitiative`; `to: speed` flat `SpeedBonus`; `to: maxHp` of the
  character level alone `HitPointPerLevel` (the `level` term no formula plays); `to: checks` with a `skill`
  `CheckBonus`; `resistance` `Resistance`; `advantage` `on: checks` with `skills` one `AdvantageOnChecks` per skill, in
  the order written; `movementMode` `climb` `ClimbSpeed`; `savageAttacker`, `potentCantrip`, `martialTraining`,
  `initiativeAdvantage` as named; `restInspiration` one `InspirationAfterRest` per rest; `criticalRange` from 2 to 19;
  `seesInDarkness` `Darkvision`, at least 5 feet (Devil's Sight too: D26a2's one Darkvision is the farther range, its magical darkness
  D28's); `checkRescue` with `keep: true` `RescuedCheck`; `extraDamage` with `dice`, `diceCount`, `when:
  advantageOrAlly` and `oncePerTurn: true` `SneakAttack`; `bonusTactics`; `jump` by Dexterity after the usual 10-foot
  run-up `JumpsByDexterity`; `slotRecovery`; `spellHealing` with `perSlot` and `slot` `SlotHealing`; `armorTraining`.
  An activation plays when its cost is the action, the Bonus Action or neither with at most one pool, its targeting
  itself, one creature of its side or one foe within a range, or Bloodied allies up to a count (an area, a touch, more
  creatures told), and its resolution one of: one `heal` (`Heal`), one `heal` `divided` and `half` (`SharedHeal`), one
  `extraAction`, `unmoved` with Advantage on the next attack and no moving until the turn ends (`SteadyAim`), or a save
  against the spell save DC alone with one damage halved on a success (`SaveDamage`). A feature's one resource is its
  `Feature.Uses` (`on` a Short or Long Rest, 1 or `all`); several resources are told whole (six srd52 features).
- A passive written true for a flag (`bloodied: true`, `allies: true`) is told; false writes nothing to play and is not.
- Feats: `category` is `FeatEntry.Category` (origin, general, fighting style, epic boon, the four srd52 writes; dark
  gifts, dragonmarks and racial feats told, the category then null); `grants` kept by id, as a feat may grant several;
  `teachesSpells` worked out here from a choice of spells (owed by D26b to the content adapter; the old game matched the
  slug `magic-initiate`, the same feats in srd52), the spells choice itself told; the Ability Score Increase,
  `requires`, `prerequisite` and `spellAbility` told.
- Species and feats ask `OriginQuestion`s, the adapter's own drafts: `Asked` (the domain's `OriginChoice.Skills` or
  `SpellAbility`), `Lineage` (feature ids) and `OriginFeat` (category origin), which D29b2 resolves into
  `OriginChoice.Lineage` and `OriginChoice.Feat`. Expertise, swaps, a skill bonus, an option of more than one pick and a
  feat of another category are told and not asked. A species' `creatureType` is told, and its `size`, which must be
  one of the four, is told by its value.
- A bonus to Armor Class out of armour, or to every check, is told by what it is added to (`to`); a bonus of an amount
  played no other way, by its `amount`.
- Deliberate differences, each a value the domain cannot hold, refused where the old loader took it: a pool, an
  activation's label or a variant's id of spaces only (`Blank`), a reach of a range below 1 foot (`TooSmall`), and spells
  given from a level key that is not 1 to 20 (`InvalidKey`).
- What is read and the rules' fixtures differ where the rulebook works things out: Steady Aim's activation keeps its
  label "Steady Aim" (the fixture has none; the old game named it "Steady Aim (Steady Aim)"); a lineage's and Life
  Domain Spells' `PreparedSpells` come from `spells`; Alert's initiative swap, Stonecunning's tremorsense and Turn Undead
  are told; Two-Weapon Fighting grants no feature (the old game read the feat's id), so the fixture's passive is
  D29b2's; Magic Initiate's feature does nothing; the fighter's Fighting Style and Weapon Mastery features play nothing.
  Stonecunning's uses are read while its activation is told.
- Tests (105): `FeaturesTest` (18, fourteen fixture features, Life Domain Spells' level 3 spells, Magic Initiate's
  empty feature, and Channel Divinity's sparks and Turn Undead, compared through `FeatureSeen` for `ACreature`),
  `FeaturePassivesTest` (18), `FeaturePassiveKindsTest` (18), `FeatureActivationsTest` (14), `FeatureUsesTest` (7),
  `FeatureFlawsTest` (9), `FeatsTest` (9), `SpeciesTest` (8, every SRD species' speed, trait passives and questions
  against `EVERY_SRD_SPECIES`, each lineage's passives, and the size refused), `OriginQuestionsTest` (4). The oracle
  parses 57 snippets with the old schemas, the shapes of most tests' content and each edge the reader refuses: each
  read one is taken, and each refused one refused too, except the deliberate differences above. Mutation: a control and
  49 mutants, counted by these nine classes alone; the control survived and all 49 were killed, three after new tests
  (a flat bonus that ignores added terms, and the critical range's and darkvision's bounds).

Owed by later slices (from D29b1b):
- D29b2: `PreparedSpells` from a feature's `spells` (played spells only, by level); `OriginQuestion`s resolved into
  `OriginChoice`s (lineage features, the origin feats without Magic Initiate's printed base); a feat's grants into its
  one `Feature`; Two-Weapon Fighting's passive from its id; every `NotPlayedYet` surfaced.
- Each slice that plays one: the passive, modifier, effect and choice kinds told here.

Deviations (D29b as built, part 1c, D29b1c; oracles `oracle-dnd-d29b1c-keys.ts` (the keys of every schema a spell
uses beyond D29b1b's, and the closed sets of the bonus, advantage, lingering damage, armour formula, cure and heal),
`oracle-dnd-d29b1c.ts` with `oracle-dnd-d29b1c-snippets.json` (each spell the tests read, parsed by the old
`SpellSchema`: taken or refused), D29b1a's `oracle-dnd-d29b.ts entries` for the shipped spells' decoded values, and a
census of all 339 read (`census-d29b1c.out`); mutants `mutate-dnd-d29b1c.py`):
- Spells are read into `SpellEntry`, replacing their `UnplayedEntry`: its name, its `Spell.Level`, the classes that
  learn it by id (its `references`), and the domain's `Spell` when what it does is a shape the rules play, else none.
  Every srd52 spell reads (339). Spells refer to no other entry in what they play, so the `Spell` is built here.
- A spell plays from its `activation`: the cost's one part of the turn (`action`, `bonusAction`, or `reaction` with a
  trigger of `hitByAttack`) and the slot a levelled spell spends and a cantrip does not; the range in feet (`touch` 5,
  its caster alone 5, a whole number of 5 or more); whom it reaches (one foe for an attack or a save, a sphere of foes
  of the caster's choice for a save, `projectiles` darts at one foe, or creatures of a side or the caster for a gift);
  its resolution (a spell attack of dice alone of one type, what a hit leaves as Guiding Bolt's Advantage or Acid
  Arrow's later dice, half on a miss; a save against the spell save DC alone with one damage of dice and nothing on a
  success, or one `applyCondition` shaped as Sleep's; automatic darts of one `Damage`, or one gift: dice to attack
  rolls or saves under Concentration, healing of dice and the spellcasting modifier, a base Armor Class with
  Dexterity while unarmoured for minutes, Armor Class raised until the caster's next turn starts or under
  Concentration, a raised maximum healed by as much, or conditions cured); the cantrip's `perTier` dice, the
  upcast's dice (an attack, healing of the same die) or targets (darts, creatures); and the spell's Concentration
  minutes, which must be present exactly when what it leaves lasts. The spell's `castingTime` and `range` words are
  descriptive, checked and not kept.
- Two kinds of piece are told, as the earlier slices left them out: riders, told and left off while the spell plays
  (what a hit, a miss, a failed or a successful save leaves besides its damage or condition, as Ray of Frost's slow,
  Chill Touch's hold on healing, Vicious Mockery's Disadvantage; a save's `edges`, Sleep's creatures that do not sleep;
  Shield's `targetedBySpell`; what a cure ends besides conditions, Lesser Restoration's disease; an upcast or cantrip
  step the spell does not take, Aid's `addBonus`; a ritual, the components, the school by its value, `lasting`,
  `scene`, `granted`, `spheres`, `companion`, `familiar`), and pieces in what the spell does, told while the spell
  plays none (any other targeting, area, cost, trigger, resolution, effect kind, amount or duration, `castRounds`,
  `rolled`, a spell-level `outOfCombat`, and a spell with no `activation`, told whole as `spell`). Where read pieces do
  not fit together, the place told is the one that does not fit: `activation.targeting`, `activation.projectiles`,
  `activation.cost` (`slot`, `reaction`, `cost`), `upcast` (healing with no upcast of its die), `duration` or
  `duration.minutes`. A spell that does not play tells its upcast and cantrip steps too. This differs from D29b1b,
  where an activation with any piece not played is left out whole: the fixtures play these spells without their
  riders, so they are read the same way.
- The census: 22 spells play. The fifteen of the rules' fixtures (`SrdSpells.kt`: Fire Bolt, Ray of Frost, Guiding
  Bolt, Acid Arrow, Sacred Flame, Cure Wounds, Healing Word, Magic Missile, Bless, Sleep, Shield, Mage Armor, Aid,
  Lesser Restoration, Shield of Faith) read equal to them through `SpellSeen`; Mass Healing Word, Mass Cure Wounds,
  Poison Spray, Starry Wisp, Ray of Sickness, Vicious Mockery and Contagion play with their riders told (three checked
  against the old decoded values in `ShippedSpellsTest`). A spell attack at a touch is a melee spell attack, which the
  rules do not play apart from a ranged one (no Disadvantage from an adjacent foe, reach rather than range), so it is
  told at `activation.targeting.range` as `touch` and does not play: Chill Touch and Shocking Grasp, as the
  coordinator decided. Riders for spells were confirmed by the coordinator. The 24 that first played were
  compared field by field (level, range, part of the turn, Concentration, damage and type at the first two tiers and
  one slot up, save ability and radius, condition, side, targets, darts and healing dice) with the old decoded entries:
  no difference. Contagion's
  poisoning is a rider, so it plays as its damage alone. The pregens' Guidance, Light and Spare the Dying do not play
  (a bonus to checks, a zone, stabilising), each told.
- Deliberate differences: a heal with `full: true` leaves its amount unchecked (two srd52 spells write it empty, which
  D29b1a's `AMOUNT` refuses); a range, a sphere's radius or Concentration minutes that are not whole or under the least
  the domain holds are told, not refused. An upcast step with keys of two of the schema's shapes is read by its first
  key and its others told or refused where the old union refused it. A piece not played inside a told piece (a
  `lasting` activation, `scene`) is left unchecked, as D29b1a's not-played keys are.
- Tests (144): `SpellsTest` (15, the fixtures), `ShippedSpellsTest` (5), `SpellsNotPlayedTest` (6), `SpellEntryTest`
  (11), `SpellCastTest` (28), `SpellAttackReadTest` (13), `SpellSaveReadTest` (16), `SpellGiftReadTest` (28),
  `SpellStepsTest` (10), `SpellFlawsTest` (12); `UnplayedKindsTest`'s kind not read yet is now a monster. The oracle
  parses every snippet the tests read with the old `SpellSchema`: each read one is taken and each refused one refused.
  Mutation: a control and 57 mutants counted by these ten classes alone; the control survived and all 57 were killed,
  four after new tests (bonuses under Concentration and of rolls only, the deciding effect first, in the middle and
  last; a base Armor Class held under Concentration; dice added only every so many slots not taken). After the rebase
  onto D29b3, the two on bonuses were rewritten for the reader without type filters and killed again.

Owed by later slices (from D29b1c):
- D29b2: a class's spell list from the spells' `classes`, and only the spells that play (`SpellEntry.spell`) in the
  `Rulebook`; every `NotPlayedYet` surfaced.
- Each slice that plays one: the riders and the shapes told here (areas of every shape and side, saves for half,
  upcast saves, triggers, reactions to other things, multiple targets of an attack, durations, concentration attacks).

Deviations (D29b as built, part 1d, D29b1d; oracles `oracle-dnd-d29b1d.ts` (every monster of srd52 and goblin-ambush as
the old loader holds it, with what `deriveStats`, `sensesOf` and `damageResponses` make of each; `pregens` mode, the four
pregens), `oracle-dnd-d29b1d-parse.ts` over `d29b1d-snippets.txt` and `d29b1d-snippets-pregens.txt` (each snippet the
tests read, parsed by the old schemas), the survey `survey-d29b1d.py` and the comparison `compare-d29b1d.py` of a
throwaway dump of every read monster (`d29b1d/ZzDumpTest.kt.txt`, not committed) against the oracle; mutants
`mutate-dnd-d29b1d.py`):
- Monsters and pregens are read into `MonsterEntry` and `PregenEntry`, replacing their `UnplayedEntry`. Every srd52
  monster (332) and pregen (4) reads, and goblin-ambush's chief. No kind is left that is read as `UnplayedEntry` but
  conditions and companions.
- `MonsterEntry` holds the domain's own `Monster`, which names no other content, or null where the stat block cannot
  play as written. What is read: `ac`, `hp` (at least 1), the walking `speed`, `abilities`, `proficiency`, `initiative`,
  `creatureType` (in any case, as the old refine lower-cased it), `multiattack` (default 1), `text` kept whole (the
  routines and the senses read it), and from the passives: `modifier` resistance, vulnerability and immunity and
  `absorb` into one `DamageResponse`, `bonusTactics` into the tactics, and `extraDamage` with `dice` and `when:
  advantage` alone into `advantageDamage`. An action plays when it costs the action alone, targets one foe within a
  number of feet, and is an attack of `type: weapon` with a `flatBonus` and damage, nothing on a hit or a miss. Every
  other piece is told at its place: speeds other than walking, `saves`, `features`, `shapes`, `legendary`,
  `legendaryResistance`, `lairActions`, each passive kind and modifier kind not listed (conditionImmunity 330 times), a
  passive's `bloodied`, `while` and the rest, an action's `recharge`, `perDay`, `shapes` and `rolled`, a cost other than
  the action (a part told already, as `reaction`, is not told again as `cost`), targeting of an ally or oneself or more
  than one creature, a spell attack, a bonus worked out from an ability, an attack's `normalRange` (none shipped; the
  domain's `Attack.Range` could hold one, but checking it against the targeting's range is left for when one ships),
  and a second `extraDamage` with Advantage (the first is dealt).
- Action places: each action is known by its printed place (`KnownAction.Id.Printed`), and a Multiattack's routines
  count every attack that costs the action, so dropping an action can shift the ids of later ones (and the old game's,
  breaking trace parity, Q4) or change what a Multiattack makes. So a stat block is built only when the actions that
  play are its first ones, and, when any plays, no attack costing the action is left out; otherwise it is told whole
  (`NotPlayedYet("", "monster")`, beside each piece told) and `monster` is null. Of srd52's 332, 287 play and 45 are
  told whole (15 with an action that plays after one left out, 30 with an attack left out while another plays); the
  rule is not finer (only where a Multiattack sentence prints), since the adapter does not read the sentence.
  Coordinator decision owed: a `Monster.Action` that keeps its printed place would let those 45 play their attacks.
- Sizes: small, medium and large are read and play as now; tiny, huge and gargantuan are told by their value (25, 34
  and 15 in srd52, by the oracle; D19d wrote 35 Huge), since moving through a creature's space, Push and Shove's
  limits and a Tiny creature's drag differ for them against a Medium party. Large plays as Medium; the old game reads a
  Large size besides only for a monster's Hit Dice from its Hit Points (a passive not played) and hiding behind a
  larger creature (Naturally Stealthy, a species trait not played). Species tell every size (D29b1b), since a Small
  character's size changes what it moves through.
- Pregens: `PregenEntry` is a draft by id, as `CharacterBuild` holds resolved content: its name, base scores, species,
  background, background increase (1 or 2 per ability), each level's class, `hitPointGain` and picks, and its equipment;
  all of these are its `references`. The picks read are the six kinds the shipped pregens use: `skills` (with
  `expertise: true` an `Answer.Expertise`), `spells`, `feats`, `weaponMastery`, and one `variant` of a feature (by its
  id); `features`, `weapons`, `tools`, `subclass`, `abilities` and `spellAbility` picks are told by kind, and a pick's
  `feat`, `orExpertise`, `bonus`, `freeCast` and `ability`, and a second variant, are told and the pick left out. The
  pregen's `hero` (the character's own name) is told: nothing plays it (D13, S8). Since S8 it plays: `Pregen.hero`,
  the name the pregen's hero goes by, read silently.
- Deliberate differences, each a value the domain cannot hold or a word `Problem` lacks: an ability score outside 1 to
  30, a monster's or a pregen's (`TooSmall(1)`, `TooBig(30)`; the old schema took any whole number); a stat block with
  no `creatureType` (the old schema's was optional; `Monster` needs one); an attack reaching less than 5 feet
  (`TooSmall(5)` at the targeting; the old took any); a creature type the rules do not know told as `NotOneOf` the
  fourteen (the old "must be a creature type"); `expertise: false` as `NotOneOf("true")` (the old "Invalid input:
  expected true"); a pick of an unknown kind lists the kinds read first, then those told (the old order differs); a
  monster's, a pregen's or a variant's name of spaces only (`Blank`). An action's name is refused only when empty, as D8 kept.
- What is read and the rules' fixtures differ: the fixtures' texts start at the actions, so the xorn's printed
  Darkvision 60 is the oracle's, checked apart from the fixtures; the cleric's and wizard's fixtures keep only the picks
  a build reads, so their picks are checked against the oracle; `hitPointGain` is kept and not checked against the
  rule's Hit Points (D9a works them out).
- Every monster read against the oracle (`compare-d29b1d.py`): each of the 288 that play (with the chief) has the old
  game's Armor Class, Hit Points, proficiency, Initiative, walking speed, creature type, Multiattack, each action's
  place, bonus, reach and damage dice, the routines, the senses, the damage defences, the tactics and the Advantage
  dice, except the troll's and the giant seahorse's tactics (their `bonusTactics` move at half speed or safely, told);
  the 45 told whole are exactly those the oracle's actions put out of place.
- Shared files touched, a word each: `ActivationFile.kt`'s `CostPart` and `COST_PART` and `PassiveFile.kt`'s `TACTICS`
  became internal, read by the monster readers. `UnplayedKindsTest`'s case for a kind not read yet went, there being
  none, and `ShippedAdventureTest`'s chief now plays as `SrdMonsters.goblinChief`.
- Tests (73 new): `MonstersTest` (5: the seven SRD stat blocks the rules are tested with, three monsters' senses, the
  287 and 45, the 45 told whole, the told sizes), `MonsterActionsTest` (15), `MonsterPassivesTest` (10),
  `MonsterNotPlayedTest` (7), `MonsterFlawsTest` (11), `PregensTest` (10), `PregenAnswersTest` (9), `PregenFlawsTest`
  (6); `ShippedAdventureTest`'s chief rewritten. Every snippet is parsed by the old schemas: each is taken, and each refused
  one refused with the same words, but for the deliberate differences above. Mutation: a control and 64 mutants,
  counted by these classes alone; the control survived and all 64 were killed, four after new tests (an attack at an
  ally, one printing no bonus, one that also spends a use, a stat block naming nothing) and three after the cases that
  put the deciding action in the middle of those left out; one mutant was equivalent and its code went (a cost part
  is a turn or a pool, never both).

Owed by later slices (from D29b1d):
- ~~Coordinator decision: a `Monster.Action` keeping its printed place, so a stat block with an action left out before
  one that plays, or an attack left out, still plays (45 in srd52).~~ Done in M4 (owner's decision of 2026-12-19).
- D29b2: monsters into the `Rulebook` (only those whose `monster` is not null; an encounter fielding one told whole
  cannot play); each pregen's draft resolved into a `Pregen` (its picks into `CharacterBuild.Answer`s, a variant by
  id, the class that plays where a higher-precedence plugin names the same); a `hitPointGain` that differs from the
  rule's told; every `NotPlayedYet` surfaced.
- Each slice that plays one: the passives, speeds, sizes, saving throws, actions and picks told here; sizes with the
  slice that models them (D19d).

Deviations (D29b as built, part 3, D29b3; oracles `oracle-dnd-d29b3.ts` (D&D's effect and predicate names, every
system part of the shipped goblin-ambush as the old loader holds it, and the fog's picture key) and
`oracle-dnd-d29b3-parse.ts` over `d29b3-snippets-all.txt` (each snippet the tests read, parsed by the old schemas: taken
with its defaults, or refused with each issue at its place); mutants `mutate-dnd-d29b3.py`):
- `DndFiles` is D&D's `StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter>`, each part read in a file of its
  own: `StoryEffectFile` (grant inspiration, treasure, spend gold, shop, the two rests, surprise, award XP, level up,
  drink), `StoryPredicateFile` (has inspiration, has gold), `CheckFile`, `EncounterFile` with `BattlemapFile` and
  `LootFile`, `Gold` (an amount in gold pieces into `Coins`: whole ones times 100, a stock price rounded to the copper
  with a half up), and `StoryPart` (a part's `Found` into `Decoded`). Every part of goblin-ambush reads and its values
  match the old loader's and the rules' fixtures: its seven effects, its two checks, and the roadside and rearguard
  against `ROADSIDE_FIGHT` and `REARGUARD_FIGHT`, map with every start it writes, picture (`Picture.of` from `image` and `crop`, the key the fog
  uses, `assets/road-map.webp@100x100`) and loot. Its own monster, `goblin-ambush:monster/chief`, is still an
  `UnplayedEntry` until D29b1d. The other shipped D&D adventure, haunted-house, opens too, its one effect and one check
  matching. Neither uses a part the rules do not play.
- No channel for a part not played: `StoryFiles` hands the domain's own types to the system, so no part can carry a
  `notPlayed` list as a `DndEntry` does, and `Decoded` is only read or refused. Until the engine adds one (owed since
  D29b1a), a piece not played refuses its part with `InvalidInput` at the piece's place, so an adventure holding it does
  not open rather than play other than written: the thirteen effects the rules do not play (`castBetween`,
  `changeGear`, `coat`, `contagion`, `environment`, `grantOption`, `pickItemSkill`, `replicate`, `replicateMenu`,
  `sceneDamage`, `storeSpell`, `study`, `swap`) and the predicate `understands` whole, at the part; a dungeon feature's
  check and a check with a tool whole; a check's paired `ability`, `about` and `with`; an encounter's `lair: true` and
  `sunlight: true`; a map's own `light`, `dim` or `dark` (`bright`, as without one, writes nothing; D28's owed light).
  The reader keeps each as a `NotPlayedYet` and turns it into the flaw in one place (`StoryPart.refusal`), so the
  channel is a one-line change. Coordinator decision asked; this is the recommended option.
- A check is one of four shapes, as the old union: the first that reads well is taken; else the one shape whose flaws
  all leave it that shape (`Problem.stops` false) is told them; else the whole check is `Invalid input`. Checked against
  the old schema on each shape and edge.
- Deliberate differences, each a value the domain cannot hold or a word `Problem` lacks: a DC below 1 is refused
  (`TooSmall(1)`; the old schema took any whole number); a merchant, an encounter id or a map's image of spaces only
  (`Blank`); a potion
  drunk is a content id, and the effect's other keys refused (the old schema took any text and dropped other keys);
  gold above 21474836 gold pieces, the most `Coins` count, in treasure, loot, prices and gold asked for (`TooBig`); one
  monster fielded on two lines, the domain's `NameFieldedTwice` (`InvalidInput` at `monsters`); a loot or treasure item
  of another kind is `InvalidInput` (the old "must be an item id"), and text that is no content id is told only that;
  `sunlight: false` is `InvalidInput` (the old "expected true"); a start square of three numbers or more is
  `InvalidInput` (the old "Too big") and one that is no list "expected array" (the old "expected tuple"); the map's own
  checks are `InvalidInput` at the map (the crop past the picture's edge, the rows' count and lengths, a start off the
  map or in a wall, the party unable to reach a monster), a code no square has at `walls.<row>`, and too few monster
  starts `TooFew(monsters)` at `battlemap.monsters`. A map is checked as a whole only once every key of it reads, and an
  encounter only once its map reads, where the old schema also checked after flaws that do not stop (so `imageWidth: 0`
  with a crop past it told both); with an unknown key in a map, its rows and starts are told before the unknown key.
- `NoStoryParts`, the tests' stand-in for a system with no story parts, is gone: the shelf reads with `DndFiles`.
- Tests (68): `ShippedAdventureTest` (8, the shipped goblin-ambush opens, its effects, checks, encounters and maps,
  its own monster; haunted-house opens, its effect and check), `StoryEffectsTest` (13), `StoryEffectFlawsTest` (15), `ChecksTest` (8), `EncountersTest` (8),
  `BattlemapsTest` (10), `StoryPartsNotPlayedTest` (6). Parts are read through `readContent` with `RecordedParts`, a
  `StoryFiles` that keeps what `DndFiles` read well. Mutation: a control and 48 mutants, counted by these seven classes
  alone; the control survived and all 48 were killed, three after new tests (a price's bound, a crop past the picture's
  bottom, a side with no start told before the crop) and one rewritten so it compiled. Two guards that left a check or
  a map unread when a piece of it was not played were removed: with every such part refused they changed nothing.

Owed by later slices (from D29b3):
- Engine track: a channel for `NotPlayedYet` in `Decoded`, so a part not played can be told without refusing its
  adventure; then `StoryPart.refusal` hands it there.
- Each slice that plays one: the effects, predicate, check shapes and pieces told here; a map's own light (D28).
- D29b1d: goblin-ambush's chief read as a monster.

Deviations (D29b as built, part 2a, D29b2a: the not-played channel, the rulebook from the content, and the comparison
with the rules' fixtures; oracles `oracle-dnd-d29b2-choices.ts` (what TS `levelChoices` asks of every srd52 class at
every level, with no subclass and with each), `compare-d29b2-choices.py` against a throwaway dump of the Kotlin choices,
and `oracle-dnd-d29b2.ts` (eight small classes of an adventure beside the SRD, read by TS `loadRun`); mutants
`mutate-dnd-d29b2.py`):
- Split, as the coordinator allowed: D29b2a is the channel, the assembly and the comparison with the fixtures; D29b2b is
  a shipped fight replayed on the rulebook read from content.
- The channel (engine slice 33): `dnd.yaml.NotPlayedYet` and `DndEntry.notPlayed` are gone. Every entry reader gives
  `Decoded.Read(entry, pieces)`, and a condition or a companion is told whole by its kind as it is read. In a story,
  the coordinator's rule decides: a piece may be told and left off only when leaving it off takes away something apart
  (an extra action, a rider) and changes no number the rules work out for what plays; anything that would make a
  played roll, total or sight come out otherwise refuses its part. So an encounter's `lair` is told and the fight
  plays without its lair actions, where D29b3 refused it; a check's paired `ability` and its `with` (they change the
  total), its `about` (what deals with it helps the roll), an encounter's `sunlight` (sunlight sensitivity changes
  rolls) and a map's own `light`, dim or dark (the light everywhere its codes do not darken, which D28a does not model:
  it reads the dim and dark squares) stay refused, as pieces that refuse (`Found.refusing`, `Keys.refusingNotPlayed`,
  `Keys.refuseAt`). A part the rules cannot play at all stays refused too, named by what is not played (the thirteen
  effects, `understands`, a dungeon feature's check, a check with a tool). A part with a flaw is now refused for its
  flaws alone: the pieces not played beside them are no longer listed as `Invalid input` too, so its author reads
  fewer issues. Both shipped adventures still open (`ShippedAdventureTest`, `ShippedRulebookTest`). `DndFiles.rank` is D29a's `precedence`. The tests read entries through
  `RecordedEntries`, a `SystemFiles` that keeps the pieces each read entry was told with, so the earlier tests' `notPlayed`
  reads are unchanged; `NotPlayedToldTest` checks the pieces reach `Content.Read.notPlayed` at their item of their file.
  `Content.Read.notPlayed` is told by check-pack since T22 (`PackFinding.Piece`, `engine-slices.md` section 57); no UI list yet.
- The table callback is not built here. Slice 33's snippet makes `Opened.Ready(BoundTable(...))`, and `BoundTable` is
  `application/usecase`, which no adapter may name, and needs a `SystemView` D&D does not have yet (U7, `DndView`).
  So `dnd-files` gains the package `dnd.rulebook` with `assembled(entries, adventure)`, giving `Assembled.Built(rulebook)`
  or `Assembled.Refused(findings)`, and `Assembled.Refused.issues(adventure)`, the findings as kernel `Issue`s for
  `Opened.Refused`. D30's composition root calls both inside its callback beside `DndView`.
- What is put together, in the content's order (precedence, then id): features once each, by id, a feature's always
  prepared spells being those that play of the first level its `spells` names (see below); feats, each granting its one
  feature, Two-Weapon Fighting's from its name (it grants none; the rules play `Passive.TwoWeaponFighting`), a feat
  printed once and kept per spell list (Magic Initiate) offered by its versions only, as TS `namedContent`'s `versioned`
  test; classes with every feature granted, their scaling numbers, what each level asks (below), their subclasses, their
  spell lists (the spells that play whose `classes` name the class) and their tools, each an item; species with traits
  and choices (a lineage as its features, an origin feat as the origin feats that play); backgrounds with their feat and
  their tool, found by name among the tools as TS `toolByName` keys it (lower case, no apostrophes, no words in brackets
  after it); pregens by exact class id, a spell picked that does not play left out of the answer (and the answer when
  none plays, as the fixtures leave the cleric's Guidance out), a variant found by its id; every item, the armour,
  weapons and shields among them; every stat block that plays. The classes, species and backgrounds a hero is made of
  are the first the rules play of each printed name, as TS `namedContent`, so `ClassEntry`, `SpeciesEntry` and
  `BackgroundEntry` keep their `name`, and `FeatEntry` its `name` for the versioned test. A lookup by id finds every
  one the rules play, offered or not, as a save resolves through it: `Rulebook` gains `everyClass`, `everySpecies` and
  `everyBackground` (defaults: the offered lists), which `characterClass`, `species`, `background` and the save's
  `Picked` search (`HiddenContentSavedTest`: a hero of a class another of its name hides reads back).
- What each class level asks is TS `askedAt` for the kinds the rules play: the choices the level states, then, unless
  the level states one of the same id, any two skills at level 1, the subclass and a Fighting Style feat (unless the
  feature has variants) from the grants' ids, the masteries, cantrips and spells gained by the scaling numbers (spells
  only with a slot), and a variant for each feature granted with variants that `follows` no other. So `ClassEntry.AtLevel`
  keeps the ids of every choice it states (`stated`), `FeatureEntry` keeps its variants by id and whether it `follows`
  another (no longer told), and `EquipmentEntry` whether it is a `tool`. Against the oracle all 240 class levels of
  srd52 ask the same; left out, each a kind the rules do not model: a general feat (51 levels), an epic boon (12),
  invocations and metamagic (11), and seven stated spell choices told by D29b1a (arcana, signature spells, spell mastery).
  The barbarian's levels 1, 4 and 10 ask no mastery: the stated choice of melee masteries is told (D29b1a) and the
  gained one shares its id, so nothing plays other than written. Asked only with a subclass, and not here, since
  `CharacterClass.choicesAt` takes none: Lore's skills and Magical Discoveries, the Land's, Hunter's, Draconic's and
  Fiend's variants, the Champion's second style; and Magical Secrets widening a list.
- What keeps the content from playing is a typed `Assembled.Finding`: `NotPlayed(reference, from)` where an entry (or
  the adventure, `from` null) names something the rules do not play as what it is named for (a grant that is no
  feature, a tool or equipment that is no item, a class, species, background or feat that does not play, a variant its
  feature does not print, a monster the adventure names whose stat block is told whole, an entry of a kind not played);
  `BuildRefused(pregen, finding)` for a build `CharacterBuild.of` refuses; `OfTheRules(finding)` for `Rulebook.of`'s.
  Each entry is made once, played or not, so what keeps it from playing is found once and once more for each entry
  naming it. The library already refuses an id that names nothing (`UnknownReference`).
- Deliberate differences: a feat granting several features does not play (the domain's `Feat` holds one feature; none
  in srd52); a background whose increase goes to any ability is not offered (its `abilities` are told, D29b1a); a stated
  choice not played is not asked while the gained choice of its id is left out too (the barbarian above); the issues'
  words are new (the old game had no such check).
- A feature's always-prepared spells: `Passive.PreparedSpells` holds spells for every level, so the spells that play
  of the first level a feature's `spells` names are kept and later ones are left out: Life Domain Spells keeps Aid,
  Bless, Cure Wounds and Lesser Restoration as the fixture does, and a Life Domain cleric of level 5 or more does not
  have Mass Cure Wounds (which plays) always prepared. Accepted by the coordinator as owed: levels above 3 are D44's.
- What the content gives beyond the fixtures (they keep only what the rules read): the fighter's Fighting Style offers
  Archery, Defense, Great Weapon Fighting and Two-Weapon Fighting (the fixture two); each class grants every feature
  printed (Fighting Style, Weapon Mastery, Spellcasting and more, which play nothing), subclasses too (Fast Hands);
  spell lists hold every spell that plays (the cleric's Mass Cure Wounds, Contagion...); the abyssal legacy has Poison
  Spray always prepared (the fixture none); a species' traits keep their uses and names (Stonecunning's, Breath Weapon's).
  The rogue's Steady Aim keeps its label (D29b1b). The paladin's and ranger's fixtures have no primary abilities.
- Tests (56 new): `ShippedRulebookTest` (8: goblin-ambush and haunted-house play; the four pregens, their builds picked
  as the fixtures', the catalogue, the potion, armour, weapons and shield, the fielded stat blocks, a told one absent),
  `ShippedClassesTest` (9), `ShippedOriginsTest` (7), `ClassChoicesTest` (8, each from `oracle-dnd-d29b2.ts`),
  `AssemblyFindingsTest` (10), `BackgroundToolsTest` (3), `OfferedTest` (2), `FeatGrantsTest` (1), `IssuesTest` (4),
  `NotPlayedToldTest` (2), `RankTest` (1), `HiddenContentSavedTest` (1); `StoryPartsNotPlayedTest`'s lair and
  sunlight test became two, the lair told and sunlight refused. Mutation: a control and 43 mutants, counted by the rulebook tests and the channel's; the control
  survived and all 43 were killed, five after new tests (a lineage's passives in order, Skilled's question, a spell list
  holding only the class's, equipment that is no item, an issue under an entry of another plugin). After the
  coordinator's rulings, nine more (each refusing piece told, the refusing branch, lookups and picks among the offered
  only, hidden classes lost) were all killed, counting `HiddenContentSavedTest` too; `StoryPartsNotPlayedTest` holds
  the refusals and the lair told.

Owed by later slices (from D29b2a):
- D29b2b: a shipped fight replayed on the rulebook read from content gives the log it gives on the fixtures.
- D30: the table callback, `assembled(content.entries, adventure)` then `Opened.Ready(BoundTable(..., DndView))` or
  `Opened.Refused(refused.issues(id))`; where `Content.Read.notPlayed` is shown or counted (`check-pack`, built in T22, `engine-slices.md` section 57).
- D44: always-prepared spells of a feature's later levels.
- ~~A `hitPointGain` that differs from the rule's Hit Points, owed by D29b1d, is not told: the rules work Hit Points out
  for themselves and nothing reads the written gain; telling it needs a place for what the assembly finds that refuses
  nothing.~~ Coordinator's call (T2): not told for now. Only the assembly can compare the two, and telling it needs an
  engine change (`reroll-app`'s installed content); moved to D46, the lint.
- Reprinted entries left out of what plays, owed by D29b1a: `reprint` is checked and not kept, and srd52 and the
  shipped adventures have none. T2 pins today's behaviour (`ReprintPlayedTest`: a reprint is read as an id, one that
  is not an id is refused, and the entry still plays); leaving reprinted entries out of what plays is owed to the
  books slices, whose content has them.

Deviations (D29b as built, part 2b, D29b2b: shipped fights replayed on the rulebook read from content; the expected logs
are the TS oracle's of the earlier fight slices, `ShippedFightReplays.kt`, `FighterFightReplays.kt` and
`RogueFightReplays.kt`; mutants `mutate-dnd-d29b2b.py`):
- The replay fixture plays on a `PlayedOn`: rules, fights by name and pregens by name, `THE_FIXTURES` unless told
  otherwise (`aFightBegun`, `replayed`, `replayedRun`, and `fighting`'s rules). `LoadedFightReplayTest` reads
  goblin-ambush and srd52 as they ship, assembles the rulebook (`assembled`), takes the roadside and rearguard
  encounters as `DndFiles` read them (`RecordedParts`) and the four pregens from the rulebook, and plays the script.
  `adapters/output/dnd-files` now shares `FighterFightReplays.kt` and `RogueFightReplays.kt` too.
- Tests (8): the cleric's four scripted fights (roadside on Normal and Story, rearguard on Normal and Hard), the
  fighter's roadside on Normal (Sap and Vex), the rogue's roadside (Sneak Attack, Savage Attacker) and rearguard on
  Normal, each logging line for line what the TS oracle logged; and the rearguard on Hard played by the rules' policy
  for everyone, logging what it logs on the fixtures. No difference was found.
- Mutation: a control and 27 mutants in the assembly and the readers, counted by `LoadedFightReplayTest` alone; the
  control survived, 18 were killed (weapons, armour, shields or monsters lost, a pregen's spells, masteries or feats
  dropped, a background's feat, class grants, feature passives, a monster's Hit Points, Armor Class, Multiattack,
  attack bonus or Initiative, a weapon's properties, an armour's base, a start square flipped), and 9 survive by what
  the fights read: skills and Expertise picked, the cleric's Divine Order variant, the human's traits, a feature's
  uses and the order of its passives play no part in these fights; class scaling numbers are equivalent at level 1,
  where Sneak Attack's count falls back to its printed 1d6 and the script spends no Second Wind; every fielded line
  writes its count; nobody hides, so armour's stealth is not read. Initiative was killed at +20 (at +1 the order is
  unchanged).

Refactor (after D29, pattern audit: one reader kit): `DndFiles` and `D6Files` read their maps with the YAML adapter's
kit, `yaml.system` (`Keys`, `Values`, `Found`, `Reads`), which was D&D's own copy of d6's and is now the one both use;
the dice reader alone stays in `dnd.yaml` (`DICE`), since the kit names no rule system. Every flaw, its place and its
order are as before: d6's `Item` became `Keys` (a map read with the story's keys besides d6's leaves the rest, a
foe's `menace` is read as a required key and told), d6's empty text where a list of one foe or more belongs is still
told too short besides (`oneOrMore` in `D6Files`), and d6's whole numbers, always bounded below by 1, never reach the
kit's `BelowWhole`. The story files' reader (`yaml.adventure`'s `Read`) and the manifest reader keep their own, since
they tell their authors more at once (every bound broken, a length beside a wrong shape) or stop at a bad `kind`, and
the manifest reader's package is the one the kit reads.
Then each list of kinds or keys several readers share is one set (pattern audit, Registry): a class's, a feature's and
a variant's choices name `KnownKinds.choices`, and `KnownKeys` holds the keys of an activation, an amount's rolling, of
damage, a targeting of creatures, the `advantage` and `actionLimit` modifiers, a `modifier` effect, a passive
`modifier` and extra damage, each reader leaving out (`without`) those it reads itself, as a cast reads
`projectiles` for its darts; a `bonusTactics` passive is read once (`tactics`) for characters and monsters. What each
reader accepts, tells and refuses is as before, but for one order: a feature's choice of no kind the content knows
lists the kinds with `feat` third rather than last, as a class's does. The two left here for the owner (a `bonus`
modifier's keys, and an activation's `modifier` effect reading its duration its own way) were settled by #261 item 1,
one content format, below N3.

**D29c. DndRecords: D&D saved as records.** Size M.
Scope: `DndRecords`, D&D's `SystemRecords` (engine slice 32), in `adapters/output/dnd-files` beside `DndFiles`
(owner: the D&D track; a rule system's save mapping is an adapter, and no module under `plugins/` depends on one),
on `plugins/dnd` and `adapters/output/save`, never on `save-json`: five slots (state, frames, resumes, effects, events), each kind stored `Kinded` as `"dnd:<name>"` and
read through `Fields`; fields added later are optional; one golden save holding every kind; a save that cannot be
read is a `SaveFlaw`, never an exception. Worked example: `D6Records` (`fixtures.d6.save`).
Depends: D29a; the engine's `adapters/output/save` (built, engine slice 32). Oracle: a run of `goblin-ambush` saved and loaded to the same
state and decision, and the golden save read back whole.

Deviations (D29c as built, part 1, D29c1: all of `DndRecords`, with round trips):
- Split, as the coordinator approved: D29c1 is the whole `SystemRecords` (its five slots compile together) with
  round-trip tests through stored values; D29c2 is the golden save, the corrupt and unknown cases, and the replay check.
- First written against `SystemJson` with optional readers added inside `save-json`; that edit was dropped at the
  owner's word, and the code was ported name for name onto slice 32's seam (`Stored`, `Fields` and its `…OrNull`
  readers, `Kinded`), in `plugins/dnd-save` on `adapters/output/save` alone. After engine slice 32's validator
  round (a rule system's save mapping is an adapter) the module moved, unchanged, to `adapters/output/dnd-files`,
  package `dnd.save`.
- Built before it, its own commit: plugins/dnd gained public reads of what a save holds (`CharacterBuild`'s base,
  background, increase and levels; `Combat.moved`; `Terrain`'s and `Walls`' squares; `Actor.Spent.counts`;
  `Xp.value`; `ChooseCharacter`'s pregens and classes; `Rulebook`'s classes, species and backgrounds), validated
  factories (`Placement.parse`, squares on the grid; `Terrain.Reach.parse`, no cost below 0; `Rulebook.sheetOf`, the
  sheet the rules complete from its parts, none when the method does not allow the scores or a pick is not on offer;
  `Walk`'s constructor, which has nothing to check), lookups by id (`characterClass`, `species`, `background`,
  nullable as the rulebook's others are, read through `Fields.value` so a miss is a `Malformed` flaw), and value
  equality on `CharacterBuild.Answer.Abilities`, which the round trips found missing.
- Kinds are prefixed with the system's own id, so a frame is saved under `"dnd5.5e:applyHit"`, not `"dnd:applyHit"`.
- Content is stored by id and found again in the run's `Rulebook`: classes, species, backgrounds and pregens by the
  lookups, a monster's stat block checked to exist; a build's answers pick among everything the rulebook's classes,
  species and backgrounds offer (`Picked`), so a level taken later (`CharacterAdvanced`, `BuildStep`, `LevelChoice`)
  needs no class to read it. A variant is stored with the feature it is one of, since two may share a name. Items,
  spells and features in actions stay ids, as the domain keeps them.
- A sheet is stored as the parts it shows and read back through `Rulebook.sheetOf`, so the offers and answers it keeps
  internally are worked out again, never saved; a sheet the rules would not hold as stored is malformed.
- A nested alternative (an effect's `what`, a modifier, a turn choice, an answer, a pick...) is a record whose `is`
  names it; an optional value is left out when absent. A share of damage is stored as the text of its fraction, since
  `Stored` holds no fractions; it reads back as the very same number. Coins are stored as copper.
- Tests: `adapters/output/dnd-files` shares the D&D rules' test fixtures as jvmTest sources (SRD content, pregens, shipped
  fights and replays), all of them but those under `system` and `state`, of which only the seven that reach no
  internal are listed in its build file; `FightFixture.placed` now builds through `Placement.parse`. Round trips go
  through `StoredSaves`, so through `Fields.read`: `EveryKindSavedTest` (5) a state of every kind the state keeps and
  one of every frame, resume, story effect and event (`EVERY_*` fixtures, the golden save's content for D29c2);
  `StateSavedTest` (2) a fight as it begins and one played out by the policy. Plugin tests: `RulebookLookupTest` (12),
  `PlacementParseTest` (5), `ReachParseTest` (3), `SheetOfTest` (7), `BuildSamenessTest` (8), `AnswerSamenessTest` (+3).
- Mutation: 27 on the plugin API with controls (two survivors killed by new tests); 33 on `DndRecords` with a control,
  against the module's tests: five survived the first run and were killed by stronger fixtures (flags apart on an
  effect, each tactic spending what the default would not, a hero with picks and origin picks away from the
  recommendation). Two survive by design: a key renamed on both write and read (only a golden save sees a format
  change; D29c2), and a spell lookup that takes the last of one id (spells are unique by id in a rulebook).

Owed by later slices (from D29c1):
- D29c2: the golden save from the `EVERY_*` fixtures, written through `JsonSaveFormat(DndRecords)` in the tests as
  d6's is; corrupt and unknown cases (an unknown kind in each slot and nested alternative, a malformed field, an id the
  rulebook does not hold); the replay check, a seeded run saved, loaded and continued to the same log as an unbroken one.
- D29b: content must hold every class, species and background a pregen's build names in the rulebook's lists, since a
  saved build finds them there.

Deviations (D29c as built, part 2, D29c2: the golden save, damaged saves, and fights saved and played on):
- The golden save is `adapters/output/dnd-files/src/jvmTest/resources/every-dnd-kind.json`: `EVERY_KIND`, a save holding the
  state of every kind and one of every frame, question, story effect and event (`EVERY_*`), written through
  `JsonSaveFormat(DndRecords)` in the tests only, as d6's is; the module itself names no JSON. `DndSavedAsJsonTest`
  (2): the save is written as the golden, and the golden reads as the save. Only one `ChangeSheet` of each kind of change
  is in it, to keep it some 6,800 lines.
- `DamagedDndSaveTest` (13): an unknown kind in each of the four kinds' slots is `UnknownKind` where it stands; an
  unknown alternative of a nested record (`is`) is `Malformed` at its `is`; a field of another shape is `Malformed` at
  the field, and a value the rules refuse at the record that holds it; a pregen, a class, a species, a spell and a
  monster the content does not hold are each `Malformed` where they are named; a sheet whose scores its method does
  not allow is `Malformed` at the sheet.
- The replay check plays the shipped roadside fight on Normal and the rearguard fight on Hard by the rules' policy for
  everyone, step by step as a run does (the stack of steps and waiting decisions, the dice, the state), and saves the
  fight before each of its steps, stores and loads it, and plays it on: every one logs every answer and event the fight
  that never stopped logs, and ends in the same state, stack and dice (`ContinuedFightTest`, 3; the third checks the
  fight is saved at points where a question waits, so resumes are among what is played on). It is the system-level
  check: a run of `goblin-ambush` through the use cases waits for D29b's YAML, and is D30's.
- Test fixtures stay shared as sources, filtered in `adapters/output/dnd-files`' build file. Gradle's `java-test-fixtures` does
  not apply to a Kotlin Multiplatform module, and an associated compilation only joins compilations of one project. A
  fixtures module of its own (the SRD content, pregens and fights moved out of `plugins/dnd`'s tests, which would then
  depend on it) is the clean form, but it moves some thirty files both lanes edit now, and some of the fight fixtures
  read the rules' internals and could not move; it is owed for a quiet moment between lanes.
- Mutation: 11 on the codec against the module's tests with a control, all killed: three keys and names renamed on both
  write and read (killed by the golden alone, among them D29c1's survivor), a monster not checked, a pregen, a species,
  a class, a spell or a nested alternative falling back to the first, and an optional caster read as required; a
  twelfth, coins written as copper times one, is equivalent.

Owed by later slices (from D29c2):
- A fixtures module shared by `plugins/dnd` and `adapters/output/dnd-files` tests, when both lanes are quiet (above).
- D30: a run of `goblin-ambush` saved and loaded through the use cases, once D29b reads it from YAML.

**D29d. DndView: what D&D shows of its runs, and its difficulty as a setting.** Size M. Claimed by this machine.

`DndView`, D&D's `SystemView` (engine plan, section 42, "For the D&D track"), in a new module
`adapters/output/dnd-view` that depends on `plugins/dnd` and `application/port` only: the old `describe` as
`line(occurrence, before)`, `optionGroups` as `choices(pending, state)`, `sheets` as `party(state)`, and `playerDied`.
The rules name nothing (D14a, D16b, D26: "names are the UI's"), so the view words everything from typed data and two
lookups the run's content answers: `DndView(rulebook, words)`, where `ContentWords` gives an entry's name and a pregen's
hero. Labels the rules give are never parsed. The difficulty becomes a `SystemSetting` (engine plan, section 43, U1).
Split: D29d1 (the view without small print), D29d1b (proposed, for the coordinator to confirm: small print through a
text lookup, and the remaining decisions' words), D29d2 (the setting), D29d3 (the event fields and ids the view still
lacks).

Deviations (D29d1 as built, coordinator's decisions of 2026-12-07):
- Wiring: the view is built for each run from its `Rulebook` and its `ContentWords`, as `DndSystem` is, by D30's
  composition root in the table callback beside `Rulebook.of`; no engine signature changed. `ContentWords` is an
  interface of the view (`name(entry)`, `hero(pregen)`), so the composition root answers it from the run's
  `Content.Read`; Species and Background stay without names.
- Read from `plugins/dnd`, made public for the view (reads only): `Actor.armorClass`, `Actor.maxHp`, `Actor.spells`,
  `Monster.actions`, the `content` id of `Monster.Id`, `Pregen.Id`, `Spell.Id` and `CharacterClass.Id`, and
  `DndState.unseenFoe` (new, `dnd.fog`, with `UnseenFoeTest`).
- Names: a monster is its stat block's name, numbered by its place among the run's actors of the same stat block when
  there is more than one, which is the old numbering for every shipped fight (the old game numbered by the fielded
  line, so two lines of one monster in an encounter would differ; none ships). A character is the hero of the pregen
  its build is, or grew from by taking levels (same base, species, background and increase, its levels the pregen's
  and more), else the pregen's own name when it names no hero, else the actor's id. The old game kept the chosen name
  on the actor; until D29d3 gives the actor its pregen's id, a hero built on the sheet and a companion read as their
  ids (typed names are S8's).
- Lines the events cannot word yet, owed to D29d3: an attack roll names no weapon ("Hollis Brand attacks Goblin Warrior
  1: rolled ..." where the old line said "uses Shortbow on"), a check names no skill ("Check: rolled 14, total 16
  against DC 12, success." for "Perception check: ..."), damage has no type ("takes 7 damage"), a reaction taken on its
  own (phb:feat/interception) is not told, and a Death Saving Throw tells what the die counts as, not the natural roll.
- Not worded, as the rules have no such event or effect: the old lines for a form, a shape and its end, a zone, an area
  immunity, lethargy, an obstacle cleared, deception sensed, a tool missing, a die rolled, a turn repeated, a clue and a
  saving throw reported with its label; a scroll crumbling to dust (no item category yet).
- "Something unseen" is gone: the old `describe` named an unseen foe so only in lines it had already left out (any line
  about an unseen foe is left out unless done against the party, and the attack roll, the one line done against
  someone, names both sides plainly), so it could never show. The gate itself is kept; `UnseenFoeLinesTest` takes its
  expected values from the old gate's rule, with no oracle run, since the old fog needs a battle map built by hand.
- Found gold is worded as coins ("12 gp, 5 sp"); the old game's gold was whole gold pieces, which read the same.
- Experience is the party's (`DndState.xp`, D25), shown on the player's sheet; an ally's sheet shows 0 XP, as the old
  game's only earner was the player.
- A feature used is drawn under Other; the old game drew one that makes an attack roll under Attacks, which no feature
  use does yet.
- Sheets are the title, subtitle, HP and AC rows and the tags; sections, level, kind and a row's meter are U8's.
- The decisions D29d1 does not word yet (levelling, the hero's sheet, a missed attack, moving, picking targets, the
  shop, a short rest, aiming an area) show the rules' own labels, ids where the old game said names, until D29d1b;
  the text lookup for small print is not in `ContentWords` yet either, as nothing reads it before D29d1b.
- The view's options are compared with the old game's on what the rules offer: the old game also offered "Create a new
  character", Guidance, Light and the Ready tactic, which the rules do not yet.

Oracle: `<scratchpad>/d29d/oracle-dnd-d29d.ts` (`.out`): the old `describe`, `optionGroups`, `sheets` and
`playerDied` over four goblin-ambush fights played by a fixed script from the choice of a pregen (roadside and rearguard,
the cleric on Normal, the fighter on Story and Hard, seeds replay-0 to replay-3). The view's lines match line for line
but for the weapon and the damage type above, every decision's groups and labels match option for option on what the
rules offer, and every sheet matches. `<scratchpad>/d29d/oracle-dnd-d29d-events.ts` (`.out`): each event's line, the
sheets dying, stable, dead, marked, with experience, at the third level and beside an ally and a rival, the deaths, and
the headings of made-up turns. Names in the tests' `ShippedWords` were read from the shipped files through the old loader
(`names.ts`). `ShownFightLines.kt`'s two lists are the oracle's lines for those fights with the two substitutions above
(an attack's "uses <weapon> on" read as "attacks", damage without its type), checked line for line by a script.
`TurnWordsTest`'s labels for options the four fights never offer (help, shake, stabilize, pick up, grapple, shove,
escape, off-hand with Nick, flee, drink, a feature at a creature or several, a throw, an Unarmed Strike, a higher slot,
the darts and an area) were not run through the old game: they are the old option labels' templates
(`core/actions/options.ts`, `core/actions/bonus-attacks.ts`, `core/combat/decisions.ts` and the turn's own) with
names, the same templates the rules' labels were checked against with ids in D14 to D21.

Tests (`adapters/output/dnd-view`, 143, all in `jvmTest`, which shares `plugins/dnd`'s SRD and fight fixtures as sources
the way `dnd-files` does; plus `UnseenFoeTest`, 5, in `plugins/dnd`): `ShownFightTest` and `ShownFightChoicesTest` over
the four fights (whole fights' lines, the cleric's first turn under five headings, a goblin's turn, a turn with no action
left as a plain list, the gear found, every decision showing each of its options once and no other), `FightLinesTest`,
`EffectLinesTest`, `CharacterLinesTest`, `GoodsLinesTest`, `UnseenFoeLinesTest`, `TurnHeadingsTest`, `TurnWordsTest`,
`OtherChoicesTest`, `PartyTest`, `PlayerDiedTest`.

Mutation: `<scratchpad>/d29d/mutate-dnd-d29d.py` (`mutants.out`), 50 mutants and a control, each alone against the
view's tests (the two in `dnd.fog` against `UnseenFoeTest`): 47 killed at once; three lived and are killed by new tests
(a feature not counted as an action: `a turn whose only action is a feature is grouped with the rest`; an enemy with a
character given a sheet: `a rival playing a character has no sheet in the party`; every sheet showing the party's
experience: `an ally earns none of the experience shown on the heros sheet`). Each "first" and "any" question is
tested with the deciding element first, in the middle and last: the pregen a build is (the cleric, the fighter, the
wizard) and the one action that groups a turn.

Deviations (D29d1b as built, the words of the remaining decisions; the small print is split off as D29d1c):
- Every option the rules offer is worded by the view; the rules' own label is never shown. `Choices` looks each option
  up by id and fails loudly if it has no words. Outside a turn, `AskedWords` pairs each resume's options, in order,
  with words built from what the resume holds. `BuildWords` words a level's or the sheet's picks and the sheet's
  changes. Skills and the abilities' three letters are in `words/Abilities.kt`.
- Read from `plugins/dnd`, made public for the view (reads only): `Square.name` (a square as the map names it) and
  `Feat.Id.content`. `PickTargets` now lists what each option does (`offered`: done, add a candidate with the darts
  aimed at it, take one back, choose something else), and its options are built from that list. Both the rules'
  options and the view's words come from that one list, so the view does not copy its conditions.
- Names: a creature on the move, picked or dragged, by `Names.of`; a spell picked for, an item at the shop, a mastery
  weapon, a feat, a species, a class and a background by `ContentWords.name`; a subclass, a feature picked for, a
  lineage and a variant by the name their rules data carries (a `Feature.Variant` has no id).
- Sleight of Hand: the old level-up label wrote "Sleight Of Hand" (its label maker put a space before each capital).
  The view writes "Sleight of Hand", as the old sheet and turn words did. This is a deliberate difference.
- The sheet: the old game offered only Next and Begin as options and took every other change as typed text, so there
  are no old words for those. They are worded from the rules' own templates with names ("Species: Orc", "Class:
  Rogue", "Go to class", "Scores: STR 14, ...", "+2 STR, +1 CON", "Take Animal Handling, Perception", "Take High
  Elf", "Take Intelligence").
- Aiming an area: the square is worded by the view ("I6: ..."), but whom the area catches is still the phrase the
  rules build from the creatures' ids ("catches roadside:goblin-warrior-1 and roadside:goblin-warrior-2"; the old game
  said "catches Goblin Warrior 1 and Goblin Warrior 2"). `AimArea.Aim` holds that phrase and not the creatures, and a
  resume is stored in a save, so the ids are owed to D29d3. The old game also named the caster's own side caught
  ("and also you", "only your side"). The rules' area pool holds foes only, which is a rules difference and not the
  view's.
- The old game added " (story only)" to spells it could not play. The rules never offer such a spell, so the view
  never shows it.

Oracle: `<scratchpad>/d29d1b/oracle-dnd-d29d1b.ts` (the run harness) and `scenes.ts` (`oracle-dnd-d29d1b.out`): the old
`optionGroups` of each decision reached on seeded goblin-ambush runs. Moving is the cleric's first turn at the
roadside on replay-0, and so is Bless picked, added and taken back. Magic Missile's darts and Sleep's aim are the
wizard's first turn there. A miss with Heroic Inspiration is the fighter on replay-2. Tam's shop is reached with no
gold and with 30 gp, and a short rest by the fighter at 3 HP. The cleric, fighter, wizard and rogue are each levelled
with 900 XP, and the sheet is reached by building a hero. Every label of those decisions on what the rules offer
matches, but for the area's caught creatures, and every detail there is null. Kotlin reaches the same decisions
through `Playing`, a run played by hand in the tests. A throwaway test dumped them (`kotlin.out`), and `compare.py`
(`compare.out`) checked 293 labels by decision and option id, and their order, with no difference. The wizard's
Scholar pick is checked by eye, as the rules key it differently. Not run through the old game, and taken from its label
templates with names instead: the walk dragging a held goblin (built by hand), a feature picked for, a cantrip as a
level's pick, a rest with gear to change, and the choice of a character with no class to build from.

Tests (`adapters/output/dnd-view`, 23 new, 166 in all): `PickChoicesTest` (6), `MoveChoicesTest` (2),
`AskedBetweenFightsTest` (5), `LevelChoicesTest` (4), `SheetChoicesTest` (4), `AreaChoicesTest` (1), and one more in
`OtherChoicesTest`.

Mutation: `<scratchpad>/d29d1b/mutate-dnd-d29d1b.py` (`mutants.out`). 44 mutants and a control, each run alone
against the slice's own test classes. 41 were killed at once. Two lived and were killed by new tests: a Build option
offered with no class (`with no class to make a ready hero of only the pregens are offered`) and the gear word (`a
hero with no hit die left and gear to put on may finish or change gear`). One is equivalent: putting back the
`?: label` fallback changes nothing while every option has words, which `AskedWords`' size check makes sure of.

Deviations (D29d1c as built, each option's small print):
- The view words each option of a grouped turn's small print in `choice/SmallPrint.kt`: an attack's bonus to hit and
  its damage, each part's dice and bonus for the creature and its type ("+5 to hit, 1d8+3 slashing damage on a hit."),
  a save's DC, ability and damage ("DC 13 DEX save, 1d8 radiant damage on a failure."), "No roll needed." or an
  automatic spell's damage ("1d4+1 force damage, no roll."), then what each higher slot adds, then the content's own
  text, each a paragraph; and the fixed words of Dash, Disengage, Dodge, Hide, Search, Study, every Help (an ally's
  check and stabilizing too), Grapple, Shove, standing up and the off-hand attack. A tactic taken with a Bonus Action,
  shaking an ally, an escape, moving, picking up, fleeing, a death save and ending the turn have none, as in the old
  game. A plain list has none: the old game also gave a quick question's known actions their small print, but no
  decision of the rules but a turn offers an action (an opportunity attack is taken by the rules, not asked).
- The text lookup is `ContentWords.text(entry)`, the entry's rules text, null for an entry with none (every shipped
  weapon). A weapon's text is shown when it has one, as the old lookup did. Headless's `LibraryWords` (D30a) answers it
  with null for now, as `dnd-files` does not read an entry's `text` yet; owed below.
- Numbers are the action's at the spell's own level, a higher slot's option showing the same as the spell's own, as the
  old game did: the creature's known action for an attack (a cantrip's tier included), `saveDamageOf` for a save
  cantrip's tier, the caster's spell save DC.
- Read from `plugins/dnd`, made public for the view (reads only): `Actor.knownActions`, `Actor.numbers` (whose
  `spellSaveDc` is the DC), `Actor.saveDamageOf` (a save cantrip's damage at the caster's tier), the spell attack's
  `upcast` dice, `Healing.upcast`, `Feature.Id.content`, and on `Amount` two new reads, `diceFor` and `bonusFor`, the
  dice and bonus it comes to for a creature, which `Rolled`'s rolling now goes through (`AmountReadTest`, 6).
- A healing spell's higher slot: the old game said "Each slot level above 1 adds 2d4 damage." of Healing Word and Cure
  Wounds. The view says "adds 2d4 healing". This is a deliberate difference, a fixed bug.
- A feature's text: the old lookup asked for the feature's id with its activation's place still on it
  ("srd52:feature/second-wind:0"), found nothing, and showed only "No roll needed.". The view shows the feature's own
  text after its numbers. This is a deliberate difference, a fixed bug. Divine Spark at a foe is "DC 14 CON save, 1d8+3
  radiant damage on a failure, half on a success." as in the old game.
- Aid: the old game said "Each slot level above 2 adds 5 to its number."; the rules don't play Aid's higher slots, so
  the view says nothing of them. The old game's other upcast words (a radius, durations, slots at given levels, every
  so many levels, initial damage, Hit Point Dice) belong to spells the rules don't play and are not ported.
- A negative bonus is written "-1", as the old game did; no shipped character reaches one, so no test shows it.

Oracle: `<scratchpad>/d29d/oracle-dnd-d29d.out` (D29d1's four fights, whose details the old game already printed), and
in `<scratchpad>/d29d1c/`: `oracle-dnd-d29d1c.ts` (each pregen's first turn at the roadside), `oracle-dnd-d29d1c-turns.ts`
(made-up turns of the fighter's: every tactic, a potion, a quick question), `oracle-dnd-d29d1c-spells.ts` (made-up turns
of the cleric and wizard at levels 1, 5, 11 and 17, their builds grown by levels with no answers, as the Kotlin
pregens' are to the fifth but the wizard's Strength increase, which no tested number reads), `probe-feature.ts` (Divine
Spark's ways at a foe) and `texts.ts` (the shipped texts, generated into `ShippedTexts.kt`). A throwaway test dumped
the view's details over the four fights (`kotlin-fights.out`), and `compare.py` (`compare.out`) checked all 1146
options the old game also offered against the oracle, with the two fixes above applied to the old text: no difference.

Tests (`adapters/output/dnd-view`, 26 new): `AttackSmallPrintTest` (6), `SpellSmallPrintTest` (9),
`FeatureSmallPrintTest` (2), `TacticSmallPrintTest` (9); `ShownFightChoicesTest` now expects the cleric's first turn and
a goblin's with their small print. In `plugins/dnd`, `AmountReadTest` (6).

Mutation: `<scratchpad>/d29d1c/mutate-dnd-d29d1c.py` (`mutants.out`), 37 mutants and a control, each run alone against
the slice's own test classes (the `Amount` ones against the amount tests). 34 were killed at once. One lived and is
killed by a new test (a weapon's own text dropped: `a weapon with rules text of its own shows it under its numbers`);
one did not compile and was rewritten, then killed. One is equivalent: putting a healing spell's dice before its added
targets changes nothing, as no spell the rules play both heals and adds targets.

D29d2, the difficulty: no code. `DndSystem` already declares `difficulty` with Story, Normal and Hard, the old labels,
Normal by default. Owed to U10, when `detail` exists and the setup screen reads it: each option's words, from the old
setting ("Your party takes a third of the damage, less in a fight far beyond it, and you can undo your last choice. For
enjoying the story."; "The book's monsters as written. A fight far beyond your party hits it softer, so it stays
winnable."; "Your party takes half as much damage again, softened only in a fight it couldn't hope to win."), Story's
undo, and the variant rules the old setup listed after it.

Deviations (D29d3 as built, the event fields and ids the view needs):
- New fields, each optional and null by default, so a save written before reads as it was: `Damaged.type`,
  `BudgetSpent.spell` (the spell a Reaction was taken to cast on its own: Shield, from `Wards`; an Opportunity Attack's
  Reaction names none, as in the old game), `CharacterChosen.pregen` (null for a hero built on the sheet),
  `RollReported.Against.Check.made` (`Made`: `WithSkill`, `OfAbility`, `ToEscape`, and `ToStudy` with the foe) and
  `RollReported.Against.Attack.action` (the `KnownAction.Id`). `Actor.pregen` is folded from `CharacterChosen` and stored
  with the actor; a pregen id the content does not hold leaves the save unreadable there. `AimArea.Aim` holds the
  creatures caught (`caught`, ids) in place of the rules' phrase, and the rules' own option label is built from them.
  Storing `caught` in place of `catches` breaks the stored record's shape; the owner waived that for the Kotlin app
  (2026-12-08: nobody uses it yet, so breaking its saves is fine).
- The old game labelled rolls with strings; the rules keep ids and closed sets and the view words them: "<Skill> check",
  "Escape (<Skill>) check", a study that succeeds "<Skill> (<foe>: AC <n>) check", and an attack "<attacker> uses <the
  weapon, the spell, the stat block's action, Throw <weapon>, Unarmed Strike> on <target>". `Names.actionOf`, moved
  from `TurnWords`, names an action for both the turn's options and the roll's line. A Reaction cast on its own reads
  "<name> uses Shield.", and damage "takes 3 slashing damage".
- `DeathSaveRolled` gets no natural roll: its one emitter passes the natural roll as `counts` (the d20 there never
  rerolls), so a second field would always equal the first and nothing could read a difference; the line already shows
  the natural roll. Owed below, for the first feature that changes the die.
- A game saved before: a check without `made` reads "Check: ...", an attack without `action` "<attacker> attacks
  <target>", damage without `type` "takes 3 damage", a character with no pregen is named for the pregen its build is or
  grew from (D29d1's rule), and an aimed area's squares read as catching nobody (the old record kept only the rules'
  phrase, which is never parsed). The first golden save is kept as `every-dnd-kind-as-first-saved.json` and read by
  `DndSavedAsJsonTest` as `EVERY_KIND_AS_FIRST_SAVED`; `every-dnd-kind.json` is written anew, the old entries byte for
  byte as they were and one more of each new field after them (`EVERY_EVENT_TOLD_SINCE`, the cleric's pregen, the
  caught goblin).
- Deliberate differences: a plain ability check reads "Strength check" where the old label was the ability's code ("Str
  check"), and a skill of two words "Sleight of Hand check" where the old one ran it together ("SleightOfHand check"),
  as D29d1b did for the level-up words.
- A study's lore names Armor Class only. The old lore also listed the foe's vulnerabilities, resistances and
  immunities, which no shipped goblin-ambush monster has; reading them needs the rules' damage defences made public for
  the view. Owed below.
- Companions: no creature gets a character but by `CharacterChosen`, so the pregen is set there only.

Oracle: `<scratchpad>/d29d3/oracle-dnd-d29d3.ts` (`.out`): seeded goblin-ambush turns told by the old `describe`, with
each event's raw label, type and natural roll: the pregens' shortbows and the goblins' Shortbow, a thrown dagger, Fire
Bolt, Ray of Frost, Guiding Bolt, and Study by the fighter and the rogue. `oracle-dnd-d29d3-events.ts` (`.out`): the old
`describe` of hand-made events whose labels the old rules wrote as literals (Stealth, Perception, Medicine, Escape with
Athletics and with Acrobatics, a scene's ability check and two-word skill, a failed study, an Unarmed Strike, Shield's
Reaction and an unlabelled one, a death save, bludgeoning damage). `oracle-dnd-d29d3-pregen.ts` (a character named for
the name it was chosen under whatever its build) and `oracle-dnd-d29d3-caught.ts` (three caught). `ShownFightLines.kt`
now holds the old game's lines of D29d1's two fights as the oracle printed them, and the view matches them line for
line with no substitution. The damage types the rules' own tests now expect are their content's, checked against the
oracle's fights for the shortbow, the Shortbow, the dagger, Fire Bolt, Ray of Frost and Guiding Bolt.

Tests: in `plugins/dnd`, every test whose expected events hold an attack roll, a check, damage, Shield's Reaction or a
pregen chosen now expects the new field (the fixtures `reported`, `damagedBy` and `rolled` take it), and 3 new
(`CharacterChosenTest`, `ActorSamenessTest`). In `dnd-files`, `DndSavedAsJsonTest` reads the first golden save,
`DamagedDndSaveTest` refuses a pregen the content does not hold, and `EVERY_EVENT_TOLD_SINCE` goes through every round
trip. In `dnd-view`, `RolledLinesTest` (12), `PregenNamesTest` (2), `AreaChoicesTest` (3), and in `FightLinesTest` and
`CharacterLinesTest` the old wording kept as a save from before.

Mutation: `<scratchpad>/d29d3/mutate-dnd-d29d3.py` (`mutants.out`), 47 mutants and a control, each run alone against the
slice's own test classes in the rules, the save and the view. 44 were killed at once, one did not apply and was
rewritten, then killed, and two lived and are killed by new tests (an actor's equality ignoring its pregen: `two
creatures chosen as different pregens are not the same`; three caught joined by "and" alone: `a square catching three
goblins names the last after and`).

Deviations (D29d4 as built, each entry's rules text for the small print):
- `dnd-files` keeps the rules `text` its files print on the entries whose text the small print reads: `SpellEntry.text`
  and `FeatureEntry.text` (each file requires it), and `EquipmentEntry.text` for gear (optional there), a tool and a
  magic item; armour, a shield and a weapon read no text, so theirs is null. `DndEntry.text` (`EntryTexts.kt`) answers it
  for any entry, null for every other kind, and headless's `LibraryWords.text` answers from it.
- An empty gear text is read as none: the old details dropped an empty paragraph, where the view's paragraphs would
  leave a blank one. A text of spaces is kept, as the old details kept it.
- Feats, species, conditions and monsters print a text too, but no small print reads it (the old game showed a feat's,
  a species' and a feature's text while building a hero, which the view does not port yet, and never a monster action's:
  its stripped id named no entry with a text, as the 26 monster options of `d29d/oracle-dnd-d29d.out` show). So their
  entries keep none, and `DndEntry.text` is null for them; the slice that ports a hero's building small print adds them.
  The old sheet's sections (an item's, a feature's and a story gift's text under its row) need the engine's `Sheet` to
  hold sections, which it does not yet; that slice reads `DndEntry.text` too.
- The text is kept on the files' entries, not on the rules' `Item`, `Spell` or `Feature`: the rules never read prose.

Oracle: `<scratchpad>/d29d4/oracle-dnd-d29d4.ts` (`oracle-dnd-d29d4.out`): the text the old details read, an entry with
a name and a non-empty text, for a spread of shipped entries, and over every spell, feature and item a played run shows
(`prose.out`). A throwaway headless test played goblin-ambush through `dndAdventures` with the real `LibraryWords`, each
pregen under three seeds, answering as the D29d oracles do, and dumped every option's small print
(`kotlin-headless.out`); `compare.py` (`compare.out`) checked the 756 details whose action the old game also showed for
that pregen (`d29d/oracle-dnd-d29d.out`, `d29d1c/oracle-dnd-d29d1c.out`, with D29d1c's two deliberate differences
applied) and the prose of all 287 spell, feature and weapon options: no difference. No played run reached a potion; its
text is tested in `dnd-files` and its option in the view. A throwaway `dnd-files` test dumped the text of all 838 shipped
spells, features and items (`kotlin-texts.out`), compared with the oracle over the same ids (`oracle-all.out`): no
difference, block scalars, curly apostrophes and Markdown marks included.

Tests (`dnd-files`, `EntryTextsTest`, 11): a spell's, a feature's, a potion's, gear's and a tool's text as the oracle
gives it, a spell's curly apostrophes, a feature's text written as a block over several lines, gear with none, gear
with an empty text, gear with a space, and armour, a shield and a weapon with none. In `app/headless`,
`LibraryWordsTest` (2): goblin-ambush played through `dndAdventures`, the cleric's Sacred Flame and the fighter's
Second Wind on the first turn show the oracle's small print with the content's text.

Mutation: `<scratchpad>/d29d4/mutate-dnd-d29d4.py` (`mutants.out`), 29 mutants and a control, each run alone against
`EntryTextsTest` or, for the two in `LibraryWords` (no text, the name for the text), `LibraryWordsTest`: all 29
killed.

Owed by later slices (from D29d1):
- D29d1b: done, see its Deviations above.
- D29d1c: done, see its Deviations above. Its owed rules text is done by D29d4, see its Deviations above.
- D29d3: done, see its Deviations above. Owed from it: a study's lore beyond Armor Class (the foe's vulnerabilities,
  resistances and immunities), which needs the rules' damage defences read by the view; `DeathSaveRolled`'s natural roll,
  once a feature first turns a death save's d20 into another.
- D30: build `DndView(rulebook, words)` in the table callback, `ContentWords` answered from the run's content; the
  pregen's `hero` is read (`PregenFile` tells it as not played today). Check the D&D black-box cases' option order.

**D29e (U10a). DndView's live moments: the treasure card, the stall, the rolls, a level's picks, the ways in and each
sheet's sections.** Done on `claude/kotlin-u10-view`, for U10 (`ui-slices.md`, "U10a in detail"). `DndView` now answers
`card` (`card/Cards`), `shop` (`shop/Stalls`), `roll` (`roll/Rolls`), `creation` for the ways in (`creation/WaysIn`) and a
level's choice (`creation/Creations`, `creation/PickCards`), and each sheet's `sections` (`sheet/Sections`,
`sheet/EquipmentRows`). Proved against the recorded `testing/dnd-views/goblin-ambush` views from live sessions of seeds
u8a and u8b (`RecordedMomentsTest`, `RecordedHeroBuiltTest`, `RecordedMomentsAwaitedTest` in `reroll-app/headless`).

Model and words added:
- `ContentWords` gained `inPlay` (`words/InPlay`: In play, Partly in play, Text only), `size`, `weight` and `casting`
  (school, casting time, range); `LibraryWords` answers them from the run's library. A feat is in play as its granted
  features are: in full when each is, partly when any plays or it asks choices or raises a score of its own
  (`FeatEntry.ownRules`), else text only.
- dnd-files reads, beside what it already told as not played: a feature's `automation`, a species' `size` and text, a
  feat's text and `ownRules`, a spell's `school`, `castingTime` and `range`, an item's `weightLb` (`writtenText`,
  `writtenNumber`). The not-played findings are unchanged (`EntryFactsTest`).
- Plugin publics the view reads: `Weapon.baseDamage` (`BaseDamage.Rolled`, `Flat`), `Armor.base` and `dexterity`
  (`AddedUpTo.max`), `spellModifier`, `atHand`, `Actor.spellAbility`, `saveBonus`, `checkBonus`, `walkingSpeed`,
  `changes` (changing gear), `SpellSlots.counts`, `CharacterBuild.armorTraining` and `learnedSpells`,
  `CharacterClass.primaryAbilities`, `recommendedSpecies`. `SPECIES_FOR` now lists every class's suggested species (a
  ready hero of a class not played before shows the species its pictures do).

Settled:
- Step-back answers: `MakeHero` offers `at:<section>` for every part but the one looked at, so a step's own `at:` is not
  offered (the old sheet offered it and did nothing).
- Drink at full health: outside a fight, drinking is a scene's effect (S10) and never offered as `drink:<potion>`, and
  `Actor.drinks` leaves out a creature at full health. So the player's potion row always carries the `drink:` answer,
  hinted "Already at full health" at full Hit Points and "Drink between choices, or on your turn in a fight" otherwise,
  and the session draws it offered only when the decision offers it, which since S10 is between a scene's choices while
  the hero is hurt; a companion's potion
  carries no answer (`DrinkRowTest`).
- The party while a hero is made: none, as `Sheets.of` gives no sheet without a build.

Deviations:
- ~~A companion shows as `companion-N` in sheets and rolls until actors carry names (S8)~~: settled by S8, the
  mapping and the ignored test removed.
- ~~A ready hero is labelled by species and class~~: settled by S8, compared whole.
- Kotlin marks " (story only)" on every spell it does not cast (D30d), more than the old game did, and its story spells
  roll nothing and say nothing of a higher slot. The comparisons set aside each spell row whose shown detail rolls
  nothing where the recorded one differs; this hides any other difference on those rows.
- The companions' camp sheets compare since D30m (a variant's Fighting Style feat) landed, set aside as their fight
  sheets are (Alert, Lay On Hands twice, Oren's carrying), and for Paladin's Smite's free Divine Smite (D35), Turn
  Undead (D41), Fire's Burn (D44) and the ranger's free Hunter's Mark (D30j4 part 3b). A feature used in more than one
  way is listed under Attacks and actions by each way's name, "Channel Divinity (Divine Spark, Radiant)", as the old
  sheet did; before, each row bore the feature's name alone.
- The story-only set-aside is locked to the six rows it hides today (`RecordedMomentsTest`): Tobin's Divine Smite,
  Bram's Bane, Oren's Jump, Longstrider and Hunter's Mark in the fight, and Corin's Burning Hands at the camp; and the
  companions' five again at the camp.
- Rows not played here, left out of the comparisons by name (each an `Unplayed` entry, checked to name exactly its own
  recorded rows, so none hides more): Alert's Initiative Swap under Attacks and actions (the hero's, Bram's and
  Oren's), Lay On Hands (listed twice, word for word, on Tobin's old sheet; among the first turn's class features
  still to come, D30j4), Oren's Giant Ancestry (Fire's Burn, a species trait, D44); Hunter's Mark and its
  concentration tag (D30j4 part 3b, the free cast); Powerful Build's carrying (D45); Read Spell Scroll, Attunement and
  the Ring of Protection (D36); Bram's Guidance under Companions' help (S10). The camp's Shortbow row stays, and only
  whether its Stow is offered is set aside, since the camp offers no change of gear here (S10). Since S10 the camp's
  sheets compare with the gear's answers, Attunement and the ring, and only Alert, the scroll and Guidance (D43) are
  left out there ("S10 in D&D").
- A weapon's summary leaves out the properties not played (Heavy, Loading); gear and tools have an empty summary (no
  category is modelled); a subclass, mastery or variant pick card has no detail.
- The stall knows no party discount. Carrying ignores the Bag of Holding and Powerful Build: Oren's recorded row,
  "72 of 240 lb", counts Powerful Build, which this capacity does not, and the "Over capacity: Speed 5 feet" note
  goes with the plain capacity. Both belong to D45 (carrying and encumbrance).

Blocked, each an ignored test naming its cause:
- ~~`short-rest`, `sheet-changing-gear`, `camp-after-the-rest`~~ and `rolls.json`'s input count: turned on with S10.
  The hero's camp sheet in full waits on D43 and the scroll.

The hero sheet as a step of making a hero (`creation/HeroSheets`, `OriginGroups`, `PickGroups`, `Pitches`): the parts
along the top, each part's cards or chips, the steppers, the hero card from the hero the sheet makes (`made`, folded into
the run for its Armor Class and Speed), the review and the way on. All seven u8b parts compare (`RecordedHeroBuiltTest`),
set aside as follows, and a pick's answer is checked to be one the sheet offers:
- The part looked at offers no way to itself (as settled above); a chosen card or chip carries the change as it stands,
  which the sheet does not offer (the UI's chips are not pressable when chosen).
- ~~The hero's title and the review's Name go by species and class until heroes are named (S8)~~: settled by S8.
- Origin picks are keyed by the species' or feat's own slot (`elf-lineage` for the old `species-elven-lineage`,
  `elf-skills` for `species-keen-senses`, `elf-spellcasting` for `species-spellcasting`); the test maps the recorded
  keys and compares every pick's answer, class and origin, by id and in order.
- More spells fold away for the story only (D30d): the test moves the recorded choices folded here into the story
  group after their own, first there, as the rules offer the spells that act before those only told of
  (`actingFirst`), and locks which they are (five of the u8b wizard's cantrips and twenty of its spells).
- A background's tool is named by its entry ("Calligrapher’s Supplies", as the hero card's gear), not the old file's
  plain words.
- The review's Skills list skills only: the old one counted an elf's spellcasting ability ("Wis") as a skill, a
  class's variant chosen (the Cleric's Protector, the Druid's Magician) and each Expertise again (the Rogue's "Stealth,
  Stealth"). The variants stay out of "Spells & picks" too, as in the old review. `ReadyHeroesTest` compares every
  other row of each class's ready hero with the old game's.

Rules changed with it: `SPELL_ORDER` and `FEAT_ORDER` are now the old game's full orders, not only the names played when
D26 landed, since the recommended cantrips and spells of the u8b wizard differed (Acid Splash and Mage Armor for Shocking
Grasp and Thunderwave). A recommended spell is one that acts first, then by `SPELL_ORDER`, as the old game ranked them:
a ready Warlock learned Mage Hand, which is only told of, for Minor Illusion. `ReadyHeroesTest` checks all twelve
classes' spells and picks against the old game's. A pick on the sheet now drops the oldest one taken and comes last,
as the old sheet did (`swaps` in `SheetMaking`, and every chip's answer in `PickGroups`, a taken one's too), where a
new pick took the place of the first one taken, so after the first press only one pick could ever change; this holds
for origin slots too (Skilled has three). The sheet's options shrink with it (a ready rogue's review offers 61, not
94).

Saves (the owner's waiver for the Kotlin app before its first release): a `makeHero` resume stores the sheet's whole
list of changes, which this changes, and the every-kind fixtures' hero being made takes the last pick the sheet offers,
now another. No record's shape changes. Both golden saves, `every-dnd-kind.json` and
`every-dnd-kind-as-first-saved.json`, are written anew for it, since the fixtures they are compared with build that
hero from today's sheet; only the sheet's values differ, the hero's picks in its frames and state and the resume's
changes. The first golden save keeps its old shape: its two AimArea squares still hold `catches` (`"goblin"` and
`""`), the last test of a resume's "names none" path, while today's save writes `caught`. `SPECIES_FOR` lists all twelve classes; the ways-in comparison confirms the ready Barbarian as a
Goliath and the Bard as a Tiefling, which settles U10b's black-box finding of both shown as Dragonborn. Plugin publics
added for it: `made`, `recommendedPicks`, `firstClass`, `recommendedBackground`, `recommendedIncrease`,
`Background.increases`, `Sheet.offers` and `originOffers`, `ArmorTraining.types`, `WeaponTraining.categories`.

**D30. Headless: the smart bot plays `goblin-ambush` under D&D. MILESTONE B.** Size S (if everything before holds).
Depends: engine E9 to E16 (registry, run, turn loop, saves, YAML adapters, headless driver), the D&D content
adapter (section 5), D13 to D28.
Oracle: dice-trace parity with TS for N seeds (same seed and policy → the same rolls in the same order, to the
same ending); then the defeat rate inside the Normal band as the TS bot reports it.
Expectation to state plainly: full trace parity needs every rule the bot's run touches to be ported, including
ones no slice above names (a passive on a pregen feature, a potion rule). D30 is where those surface; budget a
gap-closing pass, each gap a small slice with its own oracle.

Split (coordinator, 2026-12-07): an engine commit first, then D30a (wiring, the random bot, the replay), D30b (the D&D
bot's flags and the system's tactics), D30c (parity, each gap its own commit), and the D&D black-box cases.

Deviations (engine commit before D30a, coordinator's option A):
- `installed` in `app/headless` takes the system's `definition` and a function of each run's id, adventure and content
  giving `Bound.Ready(system, records, view)` or `Bound.Refused(issues)`, instead of one fixed system, records and view:
  D&D's `DndSystem`, `DndRecords` and `DndView` are each built from the run's rulebook. d6's line gives the same three
  for every run, with its behaviour and tests unchanged. `InstalledTest` shows a refusal reaching `Opened.Refused`.

Deviations (D30a as built):
- `dndAdventures(storage, roots)` beside `d6Adventures`: `installed(storage, roots, DndSystem.DEFINITION, DndFiles,
  DndFiles)` whose function assembles the run's rulebook from `content.entries` (`assembled`) and binds
  `DndSystem(rulebook)`, `DndRecords(rulebook)` and `DndView(rulebook, LibraryWords(content.library))`, or refuses
  through `Assembled.Refused.issues(adventure)`. `DndSystem.DEFINITION` is public for it (the rest of the companion
  stays private).
- `ContentWords` is answered by `LibraryWords`, the run's library looked up by id, so a replacement answers for the
  entry it replaces: `DndEntry.name` (`dnd.yaml`'s `EntryNames.kt`: each played kind's `name`, an item's `item.name`,
  none for an `UnplayedEntry`) and `DndEntry.hero` (a pregen's, none for any other). For them `MonsterEntry` keeps its
  stat block's `name`, and `PregenFile` reads `hero` (optional words) into `PregenEntry.hero` instead of telling it as
  not played yet; a shipped pregen now plays all it holds (`PregensTest`).
- Line of sight is worked out once per square of a fight's ground (`Terrain.lineOfSight`, moved from `dnd.fog`, with a
  memo of the squares asked). Without it a goblin-ambush run took about 18 seconds, nearly all of it the party's
  policy asking what the party sees, square by square, for every creature it weighs; with it about 0.7. The old game
  kept what the party sees per state (`sights` in its fog) to the same end. The memo changes no answer; a lookup that
  loses a race between threads works the line out again.
- The random bot over D&D starts with no setting chosen, so on Normal. Its runs are not compared with the old bot's
  trace: the old character choice also offers "create", the guided builder D26a1 dropped, so a draw of 18 options
  lands elsewhere than one of 17 (D30c lists it). `RandomBotOnDndTest` plays forty runs from `bot-0` on and has every
  one end and replay alike to its save (`saved()`), with no failure. `DndAdventuresTest`: the character choice in
  the content's words, which match the recorded `smart-normal-bot-0` black-box screen's choices option for option
  (the old screen did not show "create"); the wizard shown as Corin Vale; an adventure with no pregen and nothing to
  make a hero from refused with D&D's issue.

Mutation (D30a): `<scratchpad>/d30/mutate-dnd-d30a.py` (`mutants-d30a.out`), 29 mutants and a control, each alone
against the tests named for its file (`DndAdventuresTest`, `InstalledTest`, `EntryNamesTest`, `PregensTest`, the fog
tests `PartySightTest`, `KnownFoesTest`, `UnseenFoeTest`): 28 killed. One lives and is equivalent: the sight memo
storing only its first square, which only works the rest out again each time.

Gap closed (D30, the hero's sheet and the tactical decisions, coordinator's decision 2):
- On the hero's sheet the policy begins the adventure as the sheet stands (`accept`), for a ready hero and for one
  built from nothing alike: the old policy accepted every sheet as "a sound, recommended build"
  (`<scratchpad>/d30/oracle-dnd-d30-build.ts`, `.out`: a ready rogue, a ready wizard and building yourself each answer
  `accept`). The choice of character stays refused by the policy, as the old one threw there too ("player has no
  character build"); it is never tactical, so a bot that plays sensibly never asks it.
- `DndSystem.isTactical(decision)`: the old `tactical`, by the decision's resume instead of its id's prefix; since the
  engine's seam (`GameSystem.tactical`), `DndSystem.tactical(decision, state, dice)` answers with the policy where it
  holds and null elsewhere. Tactical are
  a turn (a Death Saving Throw too), a move, picking targets, aiming an area, a missed attack's reroll, the sheet,
  levelling, and the gear after a find, at rest and in a Short Rest; not the choice of character, nor a shop (the old
  pattern names no `shop:`, so the old smart bot drew at random in a shop). Reactions, Heroic Inspiration and the
  other kinds the old pattern names have no decision here yet.
- Mutation: `<scratchpad>/d30/mutate-dnd-d30-policy.py` (`mutants-d30-policy.out`), 12 and a control against
  `TacticalTest` and `SheetDecisionTest`: all killed.

Deviations (D30b, the command line's part, coordinator's decisions 4 and 5; the engine's part is held for the owner):
- `--difficulty=<option>` is played: every run starts with that option for the setting `difficulty` (`RandomBot`'s
  `settings`, through `StartRun`), and a failed run's start is told with its settings
  (`{"kind":"start","settings":{"difficulty":"story"}}`), as the old command line wrote its inputs. A blank one
  chooses none, where the old one passed spaces on as the option; an empty one chooses none in both.
- `--rests` is played since S10: the bot takes the last rest a scene offers.
- `--avoid-endings` is played: the bot tries each choice through `Session.tried`, with the dice the answer would see,
  and drops those that end the adventure for up to 20 decisions in a scene.
- `--smart` is played through the engine's seam (engine plan, section 48): `RandomBot` asks `SuggestAnswer` with its
  own dice before each draw and takes the answer suggested, drawing nothing then, as the old bot took `decidePolicy`
  on a tactical decision instead of a draw; the rest are drawn as ever. `DndSystem.tactical` answers with the policy
  where `isTactical` holds and null elsewhere. `--check` stayed refused then (no defeat bands were set); gap T1 built it (engine plan, the bot's `smart`, `rests`, `avoidEndings`), and `DefeatBandsOnDndTest` plays haunted-house through it.
- `dndBot`, a second `main` in `app/headless` with its Gradle task, runs the same command line over the shipped D&D
  adventures (`dndAdventures`), and since the content roots over the books beside them, or the roots `RE_ROLL_ROOTS`
  names in their place (`ui-slices.md`, "Content roots"). `SmartBotOnDndTest`: twenty smart runs at each difficulty, no failure.
- Mutation (the smart part): `<scratchpad>/d30/mutate-dnd-d30b-smart.py` (`mutants-d30b-smart.out`), 7 and a control
  against the bot's tests and `TacticalTest`: all killed (`PlayingSmartTest`, `TacticalTest`'s two tactics tests).
- Mutation: `<scratchpad>/d30/mutate-dnd-d30b.py` (`mutants-d30b.out`), 13 and a control against the bot's tests:
  all killed (`CommandLineDifficultyTest`, `CommandLineArgumentsTest`).

D30c, parity (as measured, 2026-12-08). Oracles: `<scratchpad>/d30/oracle-dnd-d30-trace.ts` (each decision, the options
drawn among, the answer, the play dice after it; `ts-smart-{story,normal,hard}.out`), `oracle-dnd-d30-party.ts`
(each seed's companions, `ts-party.out`), `oracle-dnd-d30-companion.ts` (every draw making one companion,
`ts-companion.out`), and the old command line, `node app/cli/bot.ts 200 goblin-ambush --smart --difficulty=<d>` with
`RE_ROLL_ROOTS=plugins` (`ts-bot-report.out`); `compare-traces.py` compares traces.
- Defeat rates, 200 smart runs from `bot-0` (`dndBot`, `kt-bot-report.out`): Story 0 here and 0 in the old game, Normal
  1 and 1 (0.5%), Hard 9 (4.5%) against 1 (0.5%); every one inside the old bands (Story 0-10%, Normal 0-15%, Hard
  0-25%). Endings: Normal 87 safe road, 112 village, 1 fight here against 88, 111, 1.
- Trace parity: only runs that turn back to the village before any fight answer alike, and of those only where both
  draw the same character: `bot-27`, `bot-78` and `bot-127` on Normal, input for input (`SmartBotParityTest`). Drawing
  the character as the old list of 18 would (a test-only driver, not kept), 104 of the 186 runs that do not draw
  "create" matched step for step, the play dice too, every one ending at the village; every run with a fight differs.
- Gaps, by name, largest first; none is closed here (coordinator's decision owed on the first):
  1. Making a companion draws differently by class: the old game drew a companion's spells, cantrips, Weapon Mastery
     and Expertise among everything the content lists, the rulebook here among what the rules play (a sorcerer's
     cantrips among 3 for 11, spells among 5 for 20; a barbarian's and a ranger's Weapon Mastery not drawn at all,
     the old 1 then 28 and 12; a paladin's among 3 for 12; a rogue's Expertise among 5 for 6). The first companion
     matches, the second on differs in 175 of 200 runs, so every fight's dice differ. Barbarian, bard, cleric, druid,
     ranger, sorcerer and warlock companions shift the draws; fighter, monk, paladin's class picks, rogue and wizard do
     not (`ts-companion.out` against `kt-companion.out`).
  2. Alert's Initiative swap (the old `reaction:player:initiative`): 38 of 186 runs stop on it first (D31's family).
  3. Companions' features in a fight: Innate Sorcery, Rage and the Goliath's Hill Giant ancestry, which the old
     companions use on their first turn (D44's family).
  4. Turns whose options differ, so the policy picks otherwise: 13 (a spell such as Hex here or there), and one
     level-2 spell pick (Command for Shield of Faith).
  5. "Create a new character", the guided builder D26a1 dropped: 14 of 200 seeds draw it; the old list of 18 and this
     one of 17 also send most other draws to another character.
- Hard is harder here (4.5% against 0.5%), as gaps 1 and 3 leave the companions weaker.

D30d, making picks from the whole of a class's lists (as built, 2026-12-08). It closes most of D30c's gap 1, and on purpose
reverses D25a's "Kotlin offers only the spells its content models" and D29d1b's "the rules never offer such a spell, so
the view never shows it".
- A class's spell list holds every spell the content lists for it, in the content's order: a `Spell` the rules cast, or
  a `StorySpell` (id, level, whether it acts) they don't cast yet. Both are `ListedSpell`, which `Pick.LearnedSpell` and
  `Answer.Spells` now hold. A story spell is kept on the build and offered no more, but `CharacterBuild.spells` (what a
  character casts) holds only `Spell`s, so it is never cast or used. Saves store spells by id as before, and `Picked`
  finds story spells too, so no record changes and the golden save is untouched.
- Whether a spell acts is read from its file (`SpellActs.kt`): damage on its resolution, or an effect of a kind the old
  game counted (heal, modifier, zone and the rest of its list; exhaustion only when cleared; any condition but deafened
  and grappled). For all 339 shipped spells it equals the old game's `doesSomething` (`d30d/oracle-dnd-d30d-acts.ts`).
- Offers put the spells that act first, then those that only tell, as the old game did; a companion draws among those
  that act, cast by the rules or not, as the old game drew among its `prefer`.
- Labels: the rules and the view mark a story spell " (story only)". The old game marked the spells it couldn't play;
  here the mark is on those the Kotlin rules don't cast, so more spells carry it.
- A Weapon Mastery choice with `melee: true` (the Barbarian's) is now played: it offers weapons without Ammunition.
  Before, the whole choice was told and a barbarian companion mastered nothing. A resume stores `melee` only when true,
  read as false when absent, so older saves and the golden save still read.
- Measured (`d30d/`): companions made from `companion-0` to `-199` draw as the old game in 151 of 200; of the first 40,
  34 where D30c's 7 did. The rest: rogues 20, druids 17, warlocks 12.
  1. Rogue Expertise: the old game offers the skill just picked again for the second pick (it excluded only expertise
     from earlier levels), so it draws among 6 where this draws among 5. An old-engine bug, kept fixed here as a
     deliberate difference.
  2. Druid: the old game asks the Magician's extra cantrip (the variant's own `choices`), which this doesn't ask yet.
  3. Warlock: the old game asks an Eldritch Invocation (`option`) before the cantrips; not played here. Pact Magic's
     spells are not asked here either, as no Spells choice is inferred without slots in the table. Owed, with 2.
- Smart parity, 200 runs from `bot-0` with the old list of 18 drawing the character (the test-only driver of D30c):
  Story 106, Normal 105 (104 before), Hard 106 match step for step. Of those, the first with fights match now: Story
  `bot-150` and `bot-172`, Normal `bot-150` (its level-2 pick, Command, now offered), Hard `bot-20` and `bot-172`, each
  ending on the safe road; the rest end at the village. Every other run with a fight still differs (D30c's gaps 2 and
  3, and companions here that learned spells they don't cast). The real bot's matching Normal seeds are inferred
  unchanged at three, not measured: its character draw is unchanged and `SmartBotParityTest` still passes.
- The pregens' offers on the shipped content equal the old game's unfiltered ones: the cleric's and the wizard's level-2
  spells, every id in order (`ShippedLevelOffersTest` locks the cleric's). A pregen still keeps only the spells the
  rules cast (the wizard pregen's Light is dropped), so a later cantrip pick would offer Light again; owed with the
  pregens' unplayed picks.
- Defeats, 200 smart runs from `bot-0` (`dndBot`, `d30d/kt-bot-report.out`): Story 0, Normal 2 (1%), Hard 10 (5%),
  against the old 0, 1, 1; all inside the old bands.
- Mutation: `d30d/mutate-dnd-d30d.py` (`mutants-d30d-{1,2,3}.out`), 31 and a control against the slice's own tests: 30
  killed; one equivalent (a story spell can't be put among the spells cast, as the type holds only `Spell`s).

D30e, pregens keep the spells the rules don't cast (as built, 2026-12-08). Oracle `d30d/oracle-dnd-d30e-pregens.ts`
(`.out`): each pregen's spell answers as the old game reads them. A pregen's spells answer now keeps each spell the content
holds, those the rules don't cast as `StorySpell`s (`Shelf.listedSpell`, which the classes' lists use too), so the cleric
keeps Guidance, Light and Spare the Dying and the wizard Light, and a later pick doesn't offer them again; before, they
were dropped. They are never cast. Mutant: dropping them again (back to the played spells only) is killed by
`ShippedRulebookTest`'s two new tests.

Oracle (D30): `<scratchpad>/d30/oracle-dnd-d30.ts`, the old bot's loop traced on goblin-ambush (`RE_ROLL_ROOTS=plugins`):
each decision, its options marked as rests, scene actions or hidden, the option taken, the rolls, and the ending.
`random.out`, `smart.out` and `smart40.out` are its runs.

D30f, the D&D black-box cases (as built, 2026-12-08). `app/headless`'s jvmTest reads the cases of either pack
(`Case.of(pack, adventure, name)`) and plays the 17 D&D cases through the black box over `dndAdventures`, with each
use case wrapped so the test sees the session behind each screen (`SessionWatch`, `WatchedStart`, `WatchedAnswers`,
`WatchedLoads`, `WatchedCases`). Passing and kept: the D&D cases kept are those the corpus lists, under the runner's
contract (`DndBlackBoxCorpusTest`); every pick by place names the choice the recorded screen numbered there, in the
black box's numbering, in the view's drawing and as the box answered it (all such picks fall on the character choice,
where the three orders agree); and U7's check, on every screen of all 36 cases of both packs, that the view draws each
option of the decision once and no other (`ShownChoicesTest`, with a guard that the session checked is the one the
screen shows); and every command of every D&D case shows a screen, none stopping its case. No case is compared screen for
screen yet, since none matches past its first screen:
The counts below were measured at 2345dcc8, before D30d; the party line after it.
- Black box, engine (coordinator's decision owed): `Screen.choices` is `pending.options`, its labels and its order. D&D's
  raw labels are not the words shown (`Ready hero: srd52:class/barbarian` against `Ready hero: Barbarian`), so the
  first screen of all 17 cases differs on labels alone, and the recorded numbering is the view's: the shop lists
  Leave last in the recordings (`random-normal-bot-2`, steps 35 to 37) and first in both `pending` and `DndView`, and a
  fight turn's options are grouped by heading in the view and not in `pending` (63 screens). The fix belongs in
  `adapters/input/blackbox`: choices, `Pick.Place` and `Pick.Text` read from `session.choices`.
- Card and combat: every D&D screen records `shown.card` and `shown.combat`, which `Screen` lacks (U8, U9). Not read.
- Rests and sheet actions in scenes: built with S10, their small print compared (`DndBlackBoxPartsTest`). Before it, the recorded scene offers `rest:short`, `rest:long`, `stow:…`,
  `drink:…`, `attune:…` and rituals (`cast:<actor>:spell:…`); none is offered here, so their small print ("Spend Hit
  Dice to heal", "Restore HP, Hit Dice and spell slots", an item's text) has nothing to word. The rituals are D43's. The old
  screen also listed a gear decision's sheet actions a second time after its options.
- Small print owed, which the view could word from what exists (not built here, coordinator's decision): a
  shop's price (recorded label `Buy Dagger`, small print `2 gp`; here the price is in the label), a skill's ability at
  a level-up pick (`Arcana`, small print `Intelligence`).
- Prompts not worded: `Round 1: player's turn` against `Corin Vale's turn`, `Where does player aim
  spell:srd52:spell/sleep?` against `Where does Corin Vale aim Sleep?`.
- Party: since D30d the companions are made as recorded (`Goliath Ranger 1 · Soldier`), but titled by id
  (`companion-1` against `Sera`).
- A ready hero's confirmation offers `at:species`, `at:class`, `at:background` and `at:abilities`, which the old one did
  not.
- Fights: Alert's Initiative swap is not asked (D30c's gap 2), so the cases answering `decline` are refused and run out
  of step; the wizard's first turn lacks Light and the Ready action (`tactic:ready|…`).
- `answer-forms`, `not-a-choice`, `map-move`, `save-load-in-combat` and `rest-and-sheet` share the gaps above;
  `restart` plays the restart itself as recorded but for labels.
Mutation (D30f): `<scratchpad>/mutate-dnd-d30e.py` (`mutate-dnd-d30e.out`), 26 and a control against
`DndBlackBoxCorpusTest` and `ShownChoicesTest`, kills read from their test results: 23 killed, among them a view
dropping, doubling or reordering an option, the box counting places from 2, a refused answer or a load stopping the
case, and each watched use case left unwatched. 3 survive, explained: the view reading a fight turn's first group only
and the view never grouping (no case picks by place where the view draws more than one group; the view's own tests
check grouping), and an act answering only its first id (`map-move`'s act is not compared screen for screen, as no
case is yet).

D30h, D&D's own screen fixes from D30f's list (as built, 2026-12-08). Oracle `d30h/oracle-dnd-d30h.ts` (`.out`): the old
shell's shown choices at a shop and a level pick's small print for each skill.
- Shop: the view lays a stall out as the old shell drew it. What can be bought comes under "Buy", what can be sold under
  "Sell", each ware worded `Buy Dagger` with its price ("2 gp", "7 gp, 5 sp") as small print, and Leave comes last under
  no heading. A heading with nothing under it is left out. The decision still offers Leave first, so a player or bot
  that always takes the first option leaves. The black box numbers `pending`'s order, so a pick by place on a shop
  numbers differently in the box and the view. No case picks a shop by place, and the box's order is the engine Mac's
  call on #237.
- A level's skill pick, proficiency or expertise, shows the ability its checks use as small print ("Intelligence"). No
  other pick has small print yet.
- `RecordedSmallPrintTest` (app/headless) compares every recorded shop and skill pick where the run stands as recorded
  (same options offered) with the view's drawing: id, words and small print, in order. The two wizard Scholar picks
  match (`smart-story-bot-0` step 22, `smart-hard-bot-0` step 11). The corpus's one shop (`random-normal-bot-2`, steps
  35 to 37) isn't reached yet, because that run goes out of step at Alert's Initiative swap (D30g), so the view's tests
  check the shop until then. The comparison picks it up once the run reaches it.
- Owed, not D&D's to fix here (reported to the coordinator):
  1. Prompts naming the hero ("Round 1: Corin Vale's turn (8 HP).", "Where does Corin Vale aim Sleep?", "Corin Vale is
     dying."). The prompt is the domain's `Decision.prompt`, which `Screen.prompt` reads. `SystemView` and `Session`
     have no worded prompt, so this needs an engine port member (a view's `prompt(pending, state)`). Engine, #237.
  2. ~~Companions by name~~: built with S8. The D&D state keeps each member's name (`Actor.name`, from
     `RunSetup.Member.name`), which settles D13's name-free `Actor`: the name is what the party calls an actor, kept so
     the view can say it.
  3. The wizard's first turn: Light is a light zone (D32) and Ready a readied reaction that fires when a foe steps into
     reach (`tactic:ready|<action>`, D31). Neither rule is modelled. Offering them would offer options that do nothing.
  4. A ready hero's review: the old one offers only `accept`, since its changes are typed text (S8). Here every change
     is an option, by D26b's decision, and the view draws every option (U7's check). S8 keeps this as a standing
     deliberate difference: only a name is ever typed ("S8 in D&D").
- Also found, not fixed: a level's expertise choice is keyed `expertise-0` here and by its feature in the old game
  (`dnd5.5e:build:player:2:scholar-0`), so the decision ids of those screens differ. A level pick's spell is worded
  `Burning Hands (level 1)` where the old one says `Burning Hands`, with `Level 1 evocation · Action · Self` as small
  print. That needs each spell's school and words for its casting time and range, which `Spell` doesn't model and
  `StorySpell` lacks. Owed with the level pick's other small print (a feat's or a feature's "In play", a mastery
  weapon's type).
Mutation (D30h): `d30h/mutate-dnd-d30h.py` (`mutants-d30h-{1,2,3}.out`), 26 and a control against
`AskedBetweenFightsTest`, `LevelChoicesTest` and `RecordedSmallPrintTest`. 25 were killed. The survivor is equivalent:
the price worded by `Coins.toString()`, which counts coins out the same way.

D30g, Alert's Initiative Swap (as built, 2026-12-08). It closes D30c's gap 2 and D14a's and D26's owed swap. Oracle
`d30g/oracle-dnd-d30g.ts` (`.out`): goblin-ambush on seed `p1-0`, each pregen, the party changed before the road's "0"
starts the fight (a companion down first, middle and last, each condition, dead of Exhaustion, the hero Incapacitated
or prone, every ready hero), the question asked and each answer's order and next decision.
- Right after Initiative is rolled, the player with a feature that swaps Initiative, and not Incapacitated, is asked
  `dnd5.5e:reaction:player:initiative`, "<feature's name>: swap Initiative with an ally?": `decline` ("Keep your place"),
  then each ally willing, by its id, in the party's order. Willing is one of the living party, not the player, neither
  down nor Incapacitated (stunned, paralyzed, petrified, unconscious and Incapacitated itself; prone, poisoned,
  restrained, grappled, charmed and frightened don't stop it), and not dead of Exhaustion. Nothing is asked without the
  feature (a ready barbarian, bard, cleric, druid, fighter, sorcerer or warlock), with nobody willing, or of an
  Incapacitated player. `startEncounter` returns it as its `Next.Ask` after the fight's events.
- Answering an ally gives `InitiativeSwapped(actor, ally)`, which trades the two in `Combat.order`; the turn stays at its
  place in the order, so swapping with the ally whose turn it is makes it the player's. `decline` runs `KeepPlace`,
  which tells nothing.
- A companion with Alert keeps its place and is never asked, as the old game: a swap inside the party only changes which
  of it goes first.
- The policy keeps its place (the first option), and the question is tactical, so the smart bot declines, as the old
  smart bot did.
- Model: `Passive.InitiativeSwap`, read from a feature's activation that triggers right after Initiative (`trigger` of
  `initiative: true` alone), costs nothing, reaches the one using it and does nothing but `swapInitiative`; it comes after
  the feature's own passives. Every other activation at that moment, and a swap on any other trigger, is told by its
  trigger, as every trigger was before. Alert's activation was told and never offered on a turn; it still isn't.
  `InitiativeSwap` (resume, the player and the allies), `DndFrame.SwapInitiative(actor, ally)` and
  `DndFrame.KeepPlace`, `DndEvent.InitiativeSwapped(actor, ally)`.
- Saves: new kinds `dnd5.5e:initiativeSwap` (resume), `dnd5.5e:swapInitiative` and `dnd5.5e:keepPlace` (frames),
  `dnd5.5e:initiativeSwapped` (event); the golden save gains them (only additions), and the first golden still reads.
  The every-kind fixtures now keep what the first golden save held apart from what was added since
  (`EVERY_FRAME_AS_FIRST_SAVED`, `EVERY_EVENT_ADDED_SINCE`), as the frames had no such split before.
- DndView: the options are "Keep your place" and "Swap with <name>", a creature named as everywhere in the view, so a
  companion with no pregen's character goes by its id ("Swap with companion-1") where the old game named it ("Swap
  with Sera"); companions have no names here (D14a). The swap tells no line, as the old game told none. The prompt is the
  domain's, with the feature's name.
- Headless: `LibraryWordsTest` answers `decline` before the hero's first turn, and pins the prompt and the options.
- D30f's "Fights" gap: the question is now asked, so a case answering `decline` there is no longer refused for it; how
  far each case now runs in step was not measured here.
- Smart parity, 200 runs from `bot-0` with the old list of 18 drawing the character (D30c's test-only driver, now taking
  the engine's `tactical` suggestion): Story 108 (106 before), Normal 107 (105), Hard 108 (106) match step for step. No
  run now stops on the swap question. Where a run still differs right after it (Story 6, Normal 4, Hard 5), both decline
  and reach the same next decision, but a different number of dice is drawn in the turns before it (`bot-100` on Normal:
  four draws in the old game, three here); which turn draws differently was not examined. The real bot:
  `SmartBotParityTest` still passes, which shows only that its three seeds still match; how many real `--smart` seeds
  match now was not measured. Defeats, 200
  smart runs (`dndBot`, `d30g/kt-bot-report.out`): Story 0, Normal 2, Hard 10, as after D30d.
- Mutation: `d30g/mutate-dnd-d30g.py` (`mutants-d30g-{1,2,3,4,5}.out`; the file mutants rerun in `-4` with a control
  of their own, once the golden save kept the first one's frames apart; `-5` the prompt's and the feature's), 38 and two
  controls against the slice's own tests
  (`InitiativeSwapAskedTest`, `InitiativeSwapAnsweredTest`, `InitiativeSwappedTest`, `TacticalTest`,
  `FeatureInitiativeSwapTest`, the save and feat tests, `AskedAtFightStartTest`, `LibraryWordsTest`): all killed. A
  made-up feat, Watchful, that only swaps, keeps the prompt's feature name and the passive asked for from leaning on
  Alert, the only shipped feature with either.

D30i, the Druid's Magician cantrip and the Warlock's Eldritch Invocations (as built, 2026-12-08). It closes D30d's
gaps 2 and 3. Oracles in `<scratchpad>/d30i/`: `oracle-dnd-d30i-companion.ts` (`ts-companion.out`, every draw and
first-level answer of `companion-0` to `-199`), `oracle-dnd-d30i-steps.ts` (`oracle-dnd-d30i-steps-{druid,warlock}.out`,
and `oracle-dnd-d30i-companion-{14,61}.out` with `companion-14`'s and `companion-61`'s picks forced: each step's offer).
- A level gaining a scaling key named for invocations (the Warlock's `eldritchInvocations`) asks
  `CharacterClass.Choice.Invocations`, after the weapons mastered and before the cantrips, as the old game did. Its
  options are the class's plugin's features named `<class>-...` that no level of the class or its subclasses grants, but
  `...-options`, in content order: `Invocation` (feature, prerequisite, whether the content only tells, what taking it
  asks). Offered: those not taken whose prerequisite is met (class level, features taken, a known cantrip that deals
  damage or that does so with an attack roll). A companion prefers those whose `automation` isn't `text`; so does the
  hero's sheet. Taken, `Answer.Invocation` gives the character the feature.
- What a pick asks besides is asked after the level's own choices, invocations' first, then variants', as the old game's
  option and variant choices: `Choice.SpellsFrom` (an id telling it apart, a count, the spells it offers). The
  Magician's cantrip is of the Druid list; Pact of the Tome's three cantrips and two level-1 rituals are of every list,
  the first spell of each name, in content order. Offers put those that act first; a companion draws among those that
  act. `Choice.Variant` now holds what each of its variants asks. Spells read the Ritual tag (`SpellEntry.ritual`), and
  features read `prerequisite`, `automation` as telling, and `spells` choices of a feature and of its variants (a
  `swap` is told and the spells still asked; any other kind of choice, or spells chosen another way, is told and not
  asked).
- Saves: new record kinds `invocation` (an answer and a pick, by feature), `invocations` and `spellsFrom` (choices, by
  ids); a variant choice is read back with what its variants ask. The golden JSON gains them only (`RESUMES_ASKED_SINCE`
  and a level taken with two invocations in `EVERY_EVENT_TOLD_SINCE`); the first golden save reads as before.
- Measured after merging D30g: companions made from `companion-0` to `-199` draw as the old game in 180 of 200 (151
  before), with the same first-level answers in all 180; all druids and warlocks match. The 20 left are D30d's rogues
  (its deliberate Expertise difference). Smart parity, 200 runs from `bot-0` (D30c's driver): Story 108, Normal 108
  (107 after D30g), Hard 108 match step for step. Defeats, 200 smart runs (`d30i/kt-bot-report.out`): Story 0, Normal 2
  (1%), Hard 8 (4%; 10 after D30g), no failures.
- Pact Magic's spells needed nothing here: D30d's note was out of date, as the warlock's level-1 spells were already
  asked and drawn as the old game draws them (its `11:` and `10:` draws matched before this slice).
- Deliberate differences. A cantrip the rules don't cast (a `StorySpell`) never meets a cantrip prerequisite, since what
  it does isn't known here; the old game read its activation. Of the Warlock's cantrips only Poison Spray is cast here
  (Eldritch Blast and Chill Touch are story spells), so from level 2 a warlock without Poison Spray is not offered
  Agonizing Blast, Eldritch Spear or Repelling Blast, where the old game offered them. It goes away as those cantrips are cast. And what an invocation asks is keyed by
  the invocation's feature (`eldritch-invocations:<feature>-tome-cantrips`), where the old game keyed it by the pick's
  place among the level's invocations (`eldritch-invocations:option0-tome-cantrips`), so a hero's decision asking the
  Book of Shadows' cantrips is told apart by another id; the Magician's key is the old game's.
- Owed: what the level-1 invocations do is told, not played (Armor of Shadows' AC formula, Eldritch Mind's advantage on
  Concentration, Pact of the Blade's weapon, Pact of the Chain's familiar and its attack), so taking one changes nothing
  in a fight and offers no turn option. An invocation whose taking plays nothing (its feature does nothing played and
  it asks no picks) is offered marked " (story only)", by the rules and the view, as D30d marks spells; of the five,
  only Pact of the Tome is unmarked. It is a label only: offers and draws are unchanged. Picks changed after a rest (the Tome's `shortRest`, the class's `options:
  levelUp`), Lessons of the First Ones' origin feat, the Sorcerer's Metamagic and other option keys the old game read
  (`maneuvers`, `metamagic`), and variants granted by a subclass level are not asked yet.
- Mutation: `d30i/mutate-dnd-d30i.py` (`mutants-d30i-{1,2,3,4}.out`), 48 and a control against the slice's own test
  classes; all 48 killed, after five new tests for the first round's survivors (a level too low with the cantrip known,
  a levelled spell meeting no cantrip prerequisite, a spell learned not offered again, a damage cantrip prerequisite
  read, two invocations in one saved level, the sheet's start on an invocation).

D30j, the first turn's class features in fights (D30c's gap 3), each its own commit. Measured first
(`d30j/ts-feature-uses.ts`, `ts-uses-<difficulty>.out`, `d30j/attribute.py`): of the 200 smart runs from `bot-0` that
differ, the first feature the old companions use before a run goes out of step is Rage in 14 to 16 per difficulty,
Innate Sorcery in 8 or 9, a Goliath's ancestry (Cloud Giant's, a teleport, not Hill's) in 2, Lay on Hands and Orc
Adrenaline Rush in 1 or 2 each; 62 per difficulty differ with no feature used first.

D30j1, Rage (as built, 2026-12-08). Oracle `d30j/oracle-dnd-d30j-rage.ts` (`.out`): a level 1 barbarian made from the
fighter pregen beside a goblin, offered, raging, hitting and hit, saving, escaping, resting and weighed.
- A feature's activation may now leave changes that last some minutes of a fight
  (`Feature.Activation.Effect.Lasting`): Resistance to one damage type, a bonus to the damage of weapon attacks made with
  one ability, Advantage on the checks or the saves of one ability, and no spells, then the end of the user's
  Concentration when written last. Each change is an effect on the creature reached (the user, for Rage) from the
  feature's source, until ended or until the user's turn comes round ten rounds on for each minute, as a spell's minutes
  do; it ends with the fight. Rage is read from its file as it is; the reader tells the rest (a bonus with no ability or
  with dice, Advantage with no ability or on attacks, any other limit, a duration held with Concentration, changes of
  different minutes, Concentration ended before the changes). Of the shipped features, feats and species, only Rage
  plays newly (`d30j/lasting-scan.ts`): Superior Defense's cost counts three uses, and Innate Sorcery's, the Goliath's
  Large Form's and the others' modifiers are of kinds not played, so each stays told.
- New modifiers `Resists`, `DamageBonus`, `AdvantageOnChecksWith`, `AdvantageOnSavesWith`, `NoSpells`. Resistance joins
  a creature's damage response, a stat block's too. The damage bonus is added once a source to the first damage of a
  weapon attack, Unarmed Strike included, made with its ability (a finesse weapon's better one), never doubled; spells and
  printed attacks add none. Advantage on Strength saves and checks (the escape from a grapple, by Athletics) rolls two
  d20s. No spells takes every spell off the turn, cantrips and spell attacks too (`canCast`, `canAfford`), and so out of
  the threat the judge reckons, as the old game's `canAfford` did.
- The party's judge weighs Rage as the old one weighed modifiers on its own side: each Resistance 0.08 of an average
  foe's round, the damage bonus 0.2 of the barbarian's own round, each Advantage 0.05 of it, no spells -0.3 of it, all for
  the fight's likely length, less a use; nothing while the same use already holds it, so a raging barbarian is offered
  Rage again on its next turn and never takes it. A fresh turn rages first (the Bonus Action before the Attack, as
  partyTurn plans), and a barbarian with its action spent rages too.
- Deliberate differences: the damage bonus is worked out from the barbarian when Rage is used and stored as a number
  (the old game kept the formula and worked it out at each hit; the same number while the level holds, as it does in a
  fight). Kept as the old game, not fixed: Rage lasts its ten minutes from the turn it is taken and neither ends early nor
  needs extending, and the judge's estimate of a hit adds the damage bonus to every weapon attack, a Dexterity one too
  (the rule adds it only with Strength); the second is a shortcut of the policy's, kept for the smart bot's parity.
- Saves: no new kinds; an effect's modifier record gains the tags `resists`, `damageBonus`, `advantageOnChecksWith`,
  `advantageOnSavesWith` and `noSpells`. The golden save gains five such effects on the dying cleric (only additions,
  `EVERY_EFFECT_ADDED_SINCE`); the first golden save reads as before.
- DndView: each change is told as the old game told it, "<name> is affected by Rage.", once for each of Rage's seven;
  Rage's option is "Rage", and its small print "No roll needed.", as the old game's for an automatic use that deals no
  damage.
- Measured: smart parity, 200 runs from `bot-0` with the old list of 18 drawing the character (D30c's driver): Story
  108, Normal 107, Hard 108, unchanged. The companions rage as the old ones do, and of the 23 runs per difficulty with an
  old rage that differ, 11 now go out of step only after their first rage; `bot-0` (Normal) next differs at a ranger
  companion's Hunter's Mark from Favored Enemy, whose extra Force damage on a hit isn't played here (a gap D30c did not
  name). Defeats, 200 smart runs (`dndBot`): Story 0, Normal 2, Hard 10, as after D30g, inside the old bands.
  `SmartBotParityTest` passes.
- Mutation: `d30j/mutate-dnd-d30j1.py` (`mutants-d30j1-{1,2,3,4,5}.out`), 39 and three controls against the slice's own
  tests (`Rage*Test`, `NoSpellsTest`, `FeatureActivationsTest`, `FeaturesTest`, the save tests): all killed, the one
  survivor (the judge's estimate without the bonus) by a test added for it. The bar on spells, a source's one damage
  bonus and the judge's "already raging" are each tested with the deciding effect among others, first and last.

D30k, spell attacks companions cast in the old game's fights (as built, 2026-12-08). Oracles in `<scratchpad>/d30k/`:
`census.ts` (`census-{story,normal,hard}.out`: every spell the old smart bot's party cast from a turn, 200 runs from
`bot-0` each), `oracle-dnd-d30k.ts` (`.out`; the scenes the tests play), `oracle-dnd-d30k-snippets.ts` over
`snippets-d30k.json` (each rider snippet the tests read, parsed by the old `SpellSchema`); mutants
`mutate-dnd-d30k-1.py` (`mutants-d30k-1{a,b,c,d}.out`).
- The census, companions' casts over the three difficulties: Hunter's Mark 139 (133 of them the ranger's free cast),
  Poison Spray 113, Command 52, Cure Wounds 35, Vicious Mockery 30, Fire Bolt 27, Chill Touch 26, Hideous Laughter 24,
  Bless 21, Ray of Sickness 21, Ray of Frost 20, Shield of Faith 20, Eldritch Blast 17, Sleep 16, Guiding Bolt 15,
  Sanctuary 14, Healing Word 13, Thunderwave 12, Hex 12, Entangle 12, Dissonant Whispers 12, Chromatic Orb 11, Divine
  Favor 10, Magic Missile 9, Goodberry 9, Acid Splash 6, Sacred Flame 3, Burning Hands 2, False Life 1. Of these the
  rules here did not cast Chill Touch, Eldritch Blast, Hunter's Mark, Command, Hideous Laughter, Sanctuary, Thunderwave,
  Hex, Entangle, Dissonant Whispers, Chromatic Orb, Divine Favor, Goodberry, Acid Splash, Burning Hands and False Life.
- Part 1, melee spell attacks. A spell attack at a touch reads as one reaching 5 feet, so the rules play it as a melee
  attack, as they already played any attack reaching 10 feet or less: offered only at a foe beside the caster, no
  Disadvantage from a foe beside it, Advantage against a Prone one, and the policy walks up to touch when it has nothing
  better at range. The touch told at `activation.targeting.range` (D29b1c) is gone. Two riders on a hit play, each a
  new `OnHit`: Chill Touch's `noHealing` until the caster's next turn ends (the existing `Modifier.NoHealing`), and
  Shocking Grasp's `actionLimit` with `noOpportunityAttacks` until `itsNextTurnStart`, a new
  `Modifier.NoOpportunityAttacks` that runs out (`RunsOut`) as the target's next turn starts: this round when its turn
  is still to come, else the next, as the old `nextTurnRound` reckons it. A foe under it makes no Opportunity Attack.
  Any other limit on actions, a limit with no bar, or another duration is told and the spell plays without the rider.
  The party policy prices both riders at nothing, as the old `effectWorth` did. The save stores the new modifier as
  `noOpportunityAttacks`; the golden JSON gains it only (`EFFECTS_ADDED_SINCE`), the first golden save reads as before.
- Marks gone: Chill Touch and Shocking Grasp are no longer "(story only)" in a level's offers (Sorcerer, Warlock and
  Wizard lists; Chill Touch is also the Chthonic legacy's first cantrip, now prepared). From level 2 a warlock knowing
  Chill Touch now meets the damage and attack cantrip prerequisites of Agonizing Blast, Eldritch Spear and Repelling
  Blast (D30i's deliberate difference shrinks to warlocks knowing neither Chill Touch nor Poison Spray).
- Measured on D30j1's merge: smart parity (D30c's driver, 200 runs) Story 108, Normal 108, Hard 109 (108, 108, 108
  without this part); companions drawn as the old game 180 of 200, as before. Defeats, 200 smart runs: Story 0, Normal
  2, Hard 7 (0, 2, 8 without it), no failures, inside the old bands.
  The census seeds with Chill Touch (Normal `bot-55`, `bot-155`, `bot-180`, `bot-193`) part from the old game before
  their first fight, for the gaps D30c named, so their fights are checked by the oracle's scenes instead.
- Tests: `MeleeSpellAttackTest` (5), `ShockingGraspTest` (5), `MeleeSpellPolicyTest` (7), `HitRiderReadTest` (9);
  `ShippedSpellsTest`, `SpellCastTest`, `SpellAttackReadTest`, `ShippedSpellListsTest` and `ShippedOriginsTest` now read
  the two cantrips as played. Mutation: a control and 28 mutants against these classes; the control survived, all 28
  were killed, two after new tests (a hit landing on the target's own turn, a limit on actions that limits nothing).
- Part 2, Eldritch Blast and the invocations that build on it (oracle `oracle-dnd-d30k-blast.ts`, `.out`: a human
  acolyte warlock made by the old class steps with its picks forced, at levels 1, 2 and 5; `oracle-dnd-d30k-riders.ts`,
  `.out`: each rider snippet parsed by the old `FeatureSchema`; mutants `mutate-dnd-d30k-2.py`,
  `mutants-d30k-2{a,b,c}.out`). A spell attack's `projectiles` are its beams (`Spell.Resolution.Attack.beams`), each its
  own attack roll, and a cantrip's `perTier.addTargets` with projectiles adds a beam a tier (`moreBeams`); without
  projectiles it is still told. Eldritch Blast plays: 1d10 Force, 120 feet, one beam, two from level 5. Choosing it at a
  foe sends every beam at that foe (the character's routine is one roll a beam), and the policy prices it as the old
  `worthOn` did with its darts: the likely damage times the beams. Agonizing Blast and Eldritch Spear play as a new
  `Passive.CantripRider` (`damage`, a formula added to the first damage; `rangePerLevel`, feet times the class's levels,
  added to a range beyond a touch), riding the old game's cantrip: of the known cantrips making a spell attack, the one
  whose dice come to most over all its beams, the first known of equals (Poison Spray's d12 over Eldritch Blast's d10
  below level 5). The two invocations lose their "(story only)" mark. `Character` now holds the `numbers` its formulas
  read, which `Actor.numbers` gives for a character.
- Deliberate differences and owed (part 2): at two beams or more the old game also offered "choose where they go" and
  "lowest HP first" (as Magic Missile's darts); here only all beams at one foe is offered, so a level 5 warlock has two
  fewer options. No shipped adventure reaches level 5. Scorching Ray's rays play the same way, and its rays added by a
  higher slot are told. Owed: Repelling Blast's push (`onHit` `forcedMove` with `maxSize`, as creature size is not
  modelled), so it stays "(story only)"; a rider's class `list` and flat `range`. The old rider also rode a damaging
  cantrip with a saving throw when that came to most; here only cantrips making a spell attack are ridden, which
  differs only for a warlock knowing no attack cantrip but a save one through the Book of Shadows.
- Measured on D30j2's merge: smart parity Story 108, Normal 108, Hard 109, companions 180 of 200, defeats 0, 2, 6, no
  failures (the census seeds with Eldritch Blast part from the old game before their first fight). Tests: `EldritchBlastTest` (5),
  `EldritchBlastPolicyTest` (6), `CantripRiderTest` (10), `CantripRiderReadTest` (6); `SpellCastTest`,
  `ShippedSpellsTest`, `ShippedSpellListsTest` updated. Mutation: a control and 25 mutants, all killed, four after new
  tests (the riders' ties at level 5 in each order, a touch not stretched, Eldritch Blast's two beams against Fire
  Bolt's 2d10).
- Part 3, left for a later agent (2026-12-08). Command and Hideous Laughter were looked at and not built, as neither
  fits what the rules play: Command's failed save leaves one of five commands the caster chooses (`option` Halt,
  Grovel, Approach, Flee, Drop: a choice asked when cast, an `actionLimit` with `noActions` and `speed: none` until
  `itsNextTurnEnd`, Prone, and a `compelled` move toward or away), and Hideous Laughter's leaves two conditions at once
  (Prone and Incapacitated, under Concentration), with `repeatSave` at the end of each turn, `saveOnDamage: advantage`
  and `cantStand`, where `Save.OnFail.Afflicts` holds one condition, Sleep's second failure, and no save on damage. Each
  needs its own slice with an oracle of the old resolution and policy. Still to do, by the census's companion casts:
  Command 52, Hideous Laughter 24, Sanctuary 14, Hex 12, Dissonant Whispers 12, Entangle 12, Chromatic Orb 11, Divine
  Favor 10, Acid Splash 6, Burning Hands 2, False Life 1 (Hunter's Mark is D30j2's). Owed by name as new mechanics:
  Thunderwave's push, Goodberry's items, Entangle's terrain if it needs zones.

D30l, the spell mechanics companions still need (as built, 2026-12-08). Oracles in `<scratchpad>/d30l/`: `census.ts`
(`census-{story,normal,hard}.out`, `census2-normal.out`: every cast of this slice's spells by the old smart bot's party,
with its target, slot and Command's pick, 200 runs from `bot-0` each; none was cast with a higher slot, and every
companion's Command picked Halt), `oracle-dnd-d30l-laughter.ts` (`.out`: the scenes the tests play); mutants
`mutate-dnd-d30l-1.py` (`mutants-d30l-1{a,b,c}.out`).
- Part 1, Hideous Laughter. `Save.OnFail.Afflicts` now holds several conditions and says how they end: Sleep's one
  condition, ended by damage or a shake, with a worse condition on a second failure; Hideous Laughter's Prone and
  Incapacitated, with no worse condition, saved against again with Advantage whenever damage hurts the creature
  (`savesOnDamage`). A save afflicting one foe now plays as an area's did: the caster pays, begins to concentrate, the
  foe saves, and a failure leaves each condition, in the order the spell gives them, held with Concentration for at most
  its minute and saved against at the end of each turn. The end-of-turn save is made once for each source and caster, as
  the old game does (Prone and Incapacitated end together); a failure with no worse condition leaves them. Damage that
  hurts a creature (any amount after its defences, all types of one hit together) gives it that save again with
  Advantage, after the damage and its defeat are told and before what the hit leaves; a success ends the source's
  effects. `cantStand` on Prone plays beside Incapacitated from the same save, which ends with it and keeps the creature
  from standing anyway; elsewhere it is told. `saveOnDamage: true` (without Advantage) is told. The party policy prices
  it as the old `effectWorth` did: the chance the save fails times, for each condition the foe does not have yet, its
  share of a round (`hampering`) of the greater of the foe's round and a quarter of an average foe's, for the rounds it
  likely lasts (one when damage ends it, as Sleep; else its saves' `1 / max(1/4, chance)`, at most the fight's) over the
  fight's likely rounds. Sleep's numbers are unchanged. The save stores an effect's `savesOnDamage` (only when true) and
  a repeated save with no `worse`; the golden JSON gains only Hideous Laughter's Prone, the first golden save reads as
  before. DndView words it as it does Sleep (its DC and its text), and the conditions and their end by the existing
  lines.
- Deliberate difference (old-engine bug, the owner's standing rule): the old game rolls the save on damage for a
  creature the damage killed (two d20s drawn for nothing); here a dead creature makes none.
- Not played, told: Hideous Laughter's added target for each higher slot (`upcast.perSlotLevel`), as for every save
  spell; the census shows the old party never cast it with a higher slot.
- Measured (`d30l/kt-smart-*.out`, `cmp-*.txt`, D30c's driver, 200 runs from `bot-0`): smart parity Story 108, Normal
  108, Hard 109, the same seeds as D30k's. The census seeds with Hideous Laughter (`bot-32`, `bot-90`, `bot-118`,
  `bot-126`, `bot-144`, `bot-159`, `bot-173`) part from the old game before their first fight or before the cast, so
  the oracle's scenes are the check. Defeats, 200 smart runs (`dndBot`, `d30l/kt-bot-report.out`): Story 0, Normal 1,
  Hard 6, no failures.
- Tests: `HideousLaughterCastTest` (6), `LaughingTest` (10), `PartyLaughterTest` (6), `SpellAfflictionReadTest` (9);
  `ShippedSpellsTest` (Hideous Laughter as read, its upcast told), `ShippedSpellListsTest` (the warlock list casts it),
  `SpellSaveReadTest`, `DndSavedAsJsonTest` (golden). Mutation: a control and 34 mutants against these classes and
  Sleep's (whose path this changes); the control survived, all 34 were killed, three after new tests (four goblins,
  where the rounds the saves take fall short of the fight; two conditions each with a worse condition).

D30l2, Command (as built, 2026-12-12). Oracles in `<scratchpad>/d30l/`: `census.ts` and `census2-normal.out` (D30l's:
every companion's Command picked Halt, none with a higher slot), `oracle-dnd-d30l-command.ts` (`.out`: the cast, the
pick, the halted goblin's turn and its end, and the party's price of each command, a goblin with no attack among
them); mutants `mutate-dnd-d30l2.py` (`mutants-d30l2-{a,b,c,d}.out`).
- Command plays as a save spell at one foe whose failure leaves a command to pick (`Save.OnFail.Commanded`, read from
  an `onFail` whose effects each carry an `option`): the caster pays, the foe makes its Wisdom save, and for each foe
  that failed the caster is asked which command it follows (`ChooseCommand`, decision `dnd5.5e:option:<target>`, asked
  after any darts and before the fight is looked at), answered as `GiveCommand`. Halt leaves `Modifier.Halted` until
  the end of the foe's next turn (`RunsOut.atItsTurnEnd`): on that turn it may only end it, though it may still react.
  Grovel leaves Prone first, then the same halt. The party policy and the bots pick the first offered, Halt, as every
  companion of the old game did.
- The party policy prices the command it would pick (owner's decision, a deliberate difference): the chance the save
  fails times, for Halt, 0.9 of the foe's round for the one turn of the fight's likely rounds, nothing where the
  caster's own Command already holds it; for Grovel, that and Prone's share of the greater of the foe's round and a
  quarter of an average foe's, for half a round, nothing on a foe already Prone. The old game summed every command the
  spell lists, so it priced Command at about six times its worth (3.81 against 0.59 at an unhurt goblin). Its halt
  price has no floor, so a foe with no attack is worth nothing to halt.
- Deliberate differences (old-engine bugs, the owner's standing rule):
  - Grovel's Prone stays until the creature stands. The old game ended it with the halt at the end of the creature's
    turn, since it ended every effect of the spell at once; the rule says the creature falls Prone, nothing ends it.
    The test's expected value (`a grovelling goblin stays prone once its halt ends`) comes from the rule's text.
  - The pricing above.
- The halt's end is told by an event of its own (the owner, 2026-12-12, after the fold first ended it silently):
  `HaltEnded`, made by the rules as the halted creature's turn ends, after the saves it makes again and before the turn
  passes (where the old game told its `effectEnded`), for each halt on it held until its turn's end in this round or
  an earlier one (its turn then passed over). It ends the caster's halt only, where the old `effectEnded` ends every
  effect of the source, Prone too. The fold no longer ends an effect that runs out at its turn's end.
- Deliberate differences (how it is told): the halted creature's turn spends nothing: it is offered only the end of its turn, where
  the old game spent its action and Bonus Action as the turn began (`budgetSpent`, its reaction kept). Play is the same;
  the log has those events fewer. DndView words the picks by what they do ("Halt: Goblin Warrior 1 neither moves nor
  acts", "Grovel: … falls prone and does nothing more") where the old game showed the bare names, and tells the effect
  as "is halted".
- Owed: Approach, Flee and Drop (owner's decision: only Halt and Grovel offered). Each is told under its name
  (`NotPlayedYet`) and left off, and the spell plays with the rest; Approach and Flee need a `compelled` move toward
  or away, Drop the dropping of what is held. Command's added target for each higher slot is told, as for every save
  spell; the census shows no upcast.
- Saves: new kinds `giveCommand` (frame), `chooseCommand` (resume) and `haltEnded` (event: the actor and the caster),
  the modifier `halted`, and a run-out's `atItsTurnEnd`, written only when true. The golden JSON gains them only; the first golden save reads as before.
- Measured: defeats, 200 smart runs (`dndBot --check`, `RE_ROLL_ROOTS=plugins`, `d30l/kt-bot-check-d30l2.out`):
  goblin ambush Story 0%, Normal 0.5%, Hard 4.5%, haunted house 0% at each, no failures, inside the bands.
- Tests: `CommandCastTest` (11), `CommandedTest` (11), `PartyCommandTest` (10), `CommandReadTest` (8), `CommandChoicesTest`,
  `EffectLinesTest` (halted); `ShippedSpellsTest` (Command as read), and the save tests (`EveryKind*`,
  `StateSavedTest`, `EveryNameSavedTest`, `DndSavedAsJsonTest`). Mutation: a control and 38 mutants against these
  classes; the control survived, all 38 were killed, two after new tests (a foe with no attack, where the halt has no
  floor; a foe held in place by the same spell but not halted). The save mutants (stored names, the run-out's turn
  end, the halted modifier) were killed by the save tests named. The halt's end (`mutate-dnd-d30l2b.py`,
  `mutants-d30l2-{e,f}.out`): a control and 15 mutants; the control survived, 13 were killed, one after a new test (a
  halted turn passed over, ended with the creature's next). Two survive as equivalent: ending a halt with no run-out
  (every halt cast in a fight has one) and ending any change that has run out (every other run-out ends as its turn
  starts, so none is left at its end). Three first-round survivors were removed with the code they mutated: checks of
  the run-out's turn end and holder, which every halt meets, and the event's source, which only Command gives.

D30l3, Hex and Divine Favor (as built, 2026-12-13), on Hunter's Mark's mark (D30j4 part 3a) and with the mark's move
D30j4 owed. Oracles in `<scratchpad>/d30l3/`: `census.ts` (`census-{story,normal,hard}.out`: every cast of the two
spells, every move of a mark and every ability picked by the old smart bot's party and player, 200 runs from `bot-0`),
`oracle.ts` (`.out`: the scenes the tests play, the judge's values, with Hex's options cut to Strength alone where the
pricing below differs, and the old judge's internals), `evs.ts` and `firstdiff.py` (a seed's events and first
difference against the recorded traces). Mutants `mutate.py` (`mutants-*.out`).
- Divine Favor plays as a new gift, `Spell.Resolution.Automatic.Favor` (dice, a type and whole minutes, no
  Concentration), read from a `hitDamage` modifier `dealtBy: bearer` with `weaponOnly: true` lasting minutes; a bearer's
  damage on every hit, a caster's only on weapon hits, the bearer's side's, or a favor held with Concentration are told.
  A spell `targeting: { self: true }` now strikes `Spell.Side.Itself`, its caster alone (it was one of its side within a
  touch), so Divine Favor is offered on the paladin alone; Shield's side follows, which changes nothing it does. Cast,
  it spends the Bonus Action and the slot and leaves `Modifier.Favored` on the caster until its turn comes round ten
  rounds on. Each hit of the bearer's with a weapon, wielded or thrown (its Unarmed Strike, a spell attack or a stat
  block's attack none), rolls the favor's dice after the attack's own, twice over on a Critical Hit, once a source, and deals them
  after the attack's damage and before any mark the attacker left on the target, as the old game's riders are ordered.
  The judge: an attack's likely damage adds each favor its hit carries; casting it is worth a fifth of the caster's own
  round, nothing where its same spell already holds it, less the slot.
- Hex plays as Hunter's Mark's `Mark` with the abilities it `hinders`: read from the mark and six `disadvantage` on
  `checks` of one ability, each under the `option` of the ability's own name and held as long. Any other option, a
  hindrance under no option or of another roll, or with no ability, is told. Cast, the mark lands as Hunter's Mark's,
  then the caster is asked which ability (`ChooseHindrance`, decision `dnd5.5e:option:<target>`, after any darts and
  before the fight is looked at, as Command's), answered as `Hinder`: `Modifier.DisadvantageOnChecksWith` on the target
  for as long as the mark. A check of that ability (a goblin hiding with Stealth, a grapple's escape) rolls two d20s
  and keeps the lower. The policy picks the first ability, Strength, as every old companion did; for the player the pick
  is no tactic (`isTactical` false), so a bot draws it with its own die as the old bot drew it (the census: Constitution
  and Intelligence for players, Strength for every companion).
- Moving a mark (owed since D30j4): a spell whose `lasting` action says `remark: true` and moves the same mark with the
  Bonus Action, no slot, to whom the spell reaches reads as the mark `moves`; any other `lasting` is told as before. A
  caster keeping such a spell up with Concentration, cast with a slot or without one, with its Bonus Action left and no
  creature but itself still standing bearing an effect of that Concentration, is offered `TurnChoice.MoveMark` (option
  `lasting:<spell>|<target>`) at each foe in range, after the spell's casts. Taken, the mark lands on the new foe from the
  same Concentration's source for the spell's minutes from now, and Hex asks its ability again. The judge weighs it as
  the mark on that foe with no slot; the policy halves it for a caster under two fifths of its Hit Points, as a spell
  held with Concentration, and plans it as a Bonus Action. Hunter's Mark and Hex both move; Hex's curse only on a later
  turn than the one its bearer dropped on, as its text says. Damage that drops a creature bearing the mark of the
  creature whose turn it is marks that turn (`OncePerTurnUsed` with `Actor.TurnMark.MARK_DROPPED`, after the damage and
  its defeat; no new kind, the fold untouched), and the mark waits for the next. The file says so in words alone, so the
  reader knows Hex by its name (`hex`), the one place it is named: a coordinator's decision (2026-12-13), as D30j2 names
  Rage by its pool, since a content key would need a schema change in the content format.
- Deliberate differences (old-engine bugs, the owner's standing rule; the validator's round, 2026-12-13):
  - Divine Favor adds nothing to the Unarmed Strike: its text says "attacks with weapons", where the SRD writes "weapon
    or Unarmed Strike" when it means both. The old game added it (`oracle.out`: 3 Radiant on an Unarmed Strike).
  - Hex's curse moves only on a later turn than its bearer dropped on; the old game offers its move on the same turn.
    Hunter's Mark keeps no such limit. The tests' expected values come from the rules' text.
  - The judge prices Hex's hindrance once, for the ability the policy would pick (a tenth of the target's round), where
    the old judge summed all six options (six tenths), the old-engine bug the owner ruled on for Command (D30l2). The
    measure is the same seeds either way (both were run, on the final code too). The tests' expected values come from the oracle with Hex's
    options cut to Strength alone.
  - The old game offered moving a free Hunter's Mark while its first target still stood (its check of a mark still
    borne ignores the free cast's source), and its judge priced that move as a fresh mark; its policy never took it
    there, as its Concentration was still held. Here it is offered only once no creature still standing bears the mark,
    for a slot's cast and a free one alike (`MarkMoveTest`, from the rule's text).
  - A moved mark keeps its Concentration's source (`spell:<id>`, or `spell:<id>:free`), where the old game wrote
    `lasting:<id>`: so the moved mark counts as held Concentration, and the policy weighs no new Concentration spell
    while its bearer stands. The old policy doesn't see the moved mark as held, nor as already there: a level 2 warlock
    with a slot left and its moved Hex on a standing goblin casts Hex again at that goblin (2.31 against Poison Spray's
    1.50, `oracle.out`, "a moved hex on a standing goblin"), an old-engine bug.
- Not modelled: the old game's `castLeveled` turn mark (read only by Quickened Spell, D34), as for Hunter's Mark.
- Owed: Hex's and Hunter's Mark's longer hours from a higher slot (`upcast.perSlotLevel.durations`, told); Divine
  Favor's option words name the caster ("Divine Favor: <name> (12 HP)") where the old game showed the bare name.
- Saves: new kinds `hinder` (frame), `chooseHindrance` (resume), the turn choice `moveMark`, the modifiers `favored`
  and `disadvantageOnChecksWith`. The golden JSON gains them only (113 lines added, none lost); the first golden save
  is byte-identical. DndView: the abilities by their names; the move as "<spell>: <target> (<looks>)"; the effects as
  any other ("<goblin> is affected by Hex.").
- Measured: smart parity (`SmartPlayParityTest`, pins moved with this slice) Story 119 to 122 (`bot-23`, Divine Favor;
  `bot-55`, Hex moved; `bot-92`, the player's Hex), Normal 118 to 121 (`bot-55`, `bot-92`, `bot-162`, Hex cast and
  moved), Hard 117 to 120 (`bot-26`, Hunter's Mark moved; `bot-92`; `bot-162`); none lost. The census seeds still
  apart differ later, for causes outside this slice: `bot-80` at the player's Shield (a decision in the old game, none
  here), `bot-176` at the paladin's Shield of Faith (the old judge weighs it on an ally at 1.24, on the paladin at
  0.03), `bot-71` at a barbarian companion's first move, `bot-67` at the monk player's Martial Arts. Defeats, 200
  smart runs (`dndBot --check`, `RE_ROLL_ROOTS=plugins`): goblin ambush Story 0%, Normal 0.5% to 1.0%, Hard 4.0% to
  3.5%, haunted house 0% at each, no failures, inside the bands. `DndBlackBoxPartsTest`'s pins hold.
- Tests: `HexCastTest` (8), `HexedCheckTest` (2), `DivineFavorTest` (11), `HexPolicyTest` (6), `MarkMoveTest` (16),
  `MarkDroppedTest` (7),
  `HexAndFavorReadTest` (14), `HindranceChoicesTest` (1), a `TurnWordsTest` case; `MarkReadTest`, `SpellsTest`,
  `SpellGiftReadTest`, `ShippedSpellListsTest` and the save tests updated. Mutation (`mutate.py`, `mutants-{1,2}.out`):
  a control and 49 mutants against these classes; the control survived both rounds, all 49 were killed, five after
  tests added for them (the pick's decision id and asker, a caster concentrating on another spell, a mark that doesn't
  move, a shaky warlock drinking before moving its curse, a hindrance lasting otherwise than the curse). The
  validator's fixes (`mutate-fix.py`, `mutants-fix-{1,2}.out`; then, with the turn marked by the damage rule,
  `mutate-fix2.py`, `mutants-fix-3.out`): a control and 14 mutants; the control survived, all 14 were killed (the mark
  kept past the turn's start, the turn's marks replaced, a hit that doesn't drop, another's mark or turn, any effect of
  the caster's, the favor on a thrown weapon or a stat block's attack, among them).
  No parity seed moved with the fixes, and the defeats stayed inside the bands (below).

D30n, the smart-bot parity measure (as built, 2026-12-12). Since S10 the measure read 0 of 200 (26 with the options
set aside), where D30l read 108. The cause was the measuring driver, not the bot: at a scene's choice the driver drew
among every option, the rests and the sheet's gear actions S10 added among them, while the old bot (its trace oracle
`<scratchpad>/parity/oracle-trace.ts`, D30c's) and `RandomBot` here both set those aside. Drawing as they do, no bot
or rules change, it reads Story 119, Normal 118, Hard 116 (`<scratchpad>/parity/cmp-*.txt`). No seed matched at
D30l's count is lost; the 8 to 12 gained per difficulty (`bot-13`, `-25`, `-26`, `-28`, `-38`, `-46`, `-130`,
`-137`, `-149` and more) differed at the short rest's gear or the camp after the rest, which S10 plays.
- `SmartPlayParityTest` (dnd-files) keeps the measure: two hundred smart runs from `bot-0` at each difficulty, the
  character drawn among the old list of 18 (pregens, making one, then the ready heroes; a run that draws making one
  stops, as this bot doesn't build), each run digested (its start dice; each decision, the options drawn among except
  at a tactical one, the answer and the dice after it; its end) and compared with the recorded run's digest
  (`smart-play/goblin-ambush-*.txt`, made by `<scratchpad>/parity/digest.py` from the oracle's traces). It pins the
  set of seeds that match, so a gain or a loss both fail it; the pin is updated with the slice that moves it. About 10
  s a difficulty. Unarmored Defense adds Hard seed 150 (Hard 117).
  D30o and D30l3 together: Story 123, Normal 122, Hard 121, each slice's gains kept (D30o's Story and Normal 7 and
  Hard 117; D30l3's Story 23, 55 and 92, Normal 55, 92 and 162, Hard 26, 92 and 162).
  D30q part 1: Normal 121, `bot-46` lost to a second caster's Bless weighed as nothing.
  D30q part 5: Normal 122, `bot-151` gained, a free Hunter's Mark off a fresh turn.
  D30p (Thunderwave): Story 126, Normal 125, Hard 122 against that base (its gains and losses under D30p).
  D30q and D30p together: Story 126, Normal 125, Hard 122, each slice's changes kept (D30q's Normal -46 and +151;
  D30p's Story and Normal +20, 69, 97 and 117 and -7, Hard +69 and 130 and -106).
  D30r (Entangle): Story 127, Normal 126, Hard 123, `bot-191` gained at each.
- First differences, largest first (counts Story, Normal, Hard): 14 each draw making a character, which the driver
  doesn't play; a player's turn answered otherwise, 26, 22, 24 (mostly Vicious Mockery or Hex in the old game where
  Poison Spray is cast here, and the old sorcerer's Spell Scroll of Magic Missile, which no fight here plays); the
  dice after a fight starts, 11, 12, 8, and after the player passes a bonus action, 8, 12, 11, both companions acting
  otherwise in their first turns (spot-checked on Normal, `<scratchpad>/parity/ts-ev-*.out` against `kt-events.out`:
  `bot-7`'s bard casts Vicious Mockery there and shoots here, `bot-1`'s wizard Ray of Frost against a crossbow,
  `bot-10`'s sorcerer a crossbow against Fire Bolt, `bot-67`'s paladin Divine Favor and `bot-80`'s warlock Hex, both
  owed with the mark mechanic (since D30l3 both play, and `bot-80` next differs at the player's Shield);
  `bot-0` rolls a seventh d20 as the rearguard starts there, not traced yet); then
  Alert's Initiative swap, 7, 5, 5.
- Mutation (`<scratchpad>/parity/mutate.py`, `mutants-{1..5}.out`): a control and 30 mutants against
  `SmartPlayParityTest`; the control survived, 21 were killed (every driver mutant: rests or actions drawn, making a
  character drawn elsewhere or not at all, tactics ignored, each part of the digest, the bot's dice; and ability
  modifiers, armour's Dexterity, the critical range, hitting at the AC, cover, the short rest's die and gear, the
  short rest's tactics, the character list's order). Nine survive, explained: rests offered never, a drink offered at
  full health, and no gear actions are set aside by design, as the old traces hold none; a natural 1 hitting is
  equivalent on these runs (no natural 1 there reaches the AC); halving damage, long range's and a close Prone
  target's edges, a death save's item bonus and initiative's edge are not reached in the 12 to 15 matching runs with
  fights (66 to 97 player turns), so this measure can't see them.

D30o, companion tactics (as built, 2026-12-13). Oracles in `<scratchpad>/d30o/`: `worths.ts` (every option's worth
as the old party judge weighs it, at each turn of a seed's smart run, companions' turns too), `replay.ts` (the same
along a black-box case's answers), `oracle-vm.ts` (`.out`: Vicious Mockery cast, the mocked goblin's attack and the
judge's worth of it); the Kotlin side was traced with a throwaway hook, not kept. Of D30n's first differences, each
was traced to the option worths on both sides at that state.
- Part 1, Vicious Mockery's Disadvantage (the most frequent cause: the player's turn on Normal `bot-21`, `-69`, `-115`,
  `-128`, `-140`, `-196`, and `bot-7`'s bard companion). The old judge weighs a failed save's rider beside its damage:
  the chance the save fails times Disadvantage on the next attack roll, 0.35 of the foe's round for the one round it
  lasts of the fight's likely rounds, nothing where the caster's same spell already holds it. Here the rider was told
  and left off, so Vicious Mockery came to half its old worth at a goblin of 10 Hit Points and lost to Poison Spray.
  Weighing the rider alone would not keep runs alike, since the old game plays it (the goblin's next attack rolls two
  d20s), so the rider now plays too (decision: a rules change made so the scoring can match). A damaging save's
  `onFail` is read for its rider (`Save.OnFail.Damages.rider`, `SaveRiderFile.kt`): `disadvantage` `on: attacks`,
  `once`, until the creature's own next turn ends (see the fix below); any other rider is told where it is written and the spell plays without
  it (Contagion's two now tell each piece, where the whole `onFail` was told). A failure leaves
  `Modifier.DisadvantageOnItsNextAttack` (Sap's), from the spell, until its own next turn ends, after the damage, on a
  goblin the damage drops too, as the old game left it; the creature's next attack roll spends it, hit or miss.
- Saves: no new kind. The effect is an existing modifier and duration.
- Fix (validator on 92a29e8e, owner's decision 2026-12-13): the 2024 text ends the Disadvantage "before the end of its
  next turn", the creature's, where the content said `until: yourNextTurnEnd`, the caster's. The content now says
  `until: itsNextTurnEnd` (`plugins/rules/srd52/spells/core.yaml`), which the old engine already reads and plays (its
  `lastsFor` runs it out as the creature's turn in that round ends; oracle `oracle-vm2.ts`, `.out`: the effect ends as
  the goblin's turn ends, in round 1 when its turn comes after the caster's, in round 2 when before;
  `tests/combat-mechanics.test.ts` passes on it). Here the reader takes `itsNextTurnEnd` (any other moment is told), and
  a failure leaves the effect `UntilEnded` with `RunsOut(<creature>, <its next turn's round>, atItsTurnEnd = true)`,
  which existed (Command's halt); `endingWithTheTurn` (`TurnEndRunOut.kt`) ends such an effect, a halt apart (its own
  `HaltEnded`), as its bearer's turn in that round or a later one ends, `EffectEnded` by source and caster, after the
  saves again and the halts, before the turn passes, as the old game ends it. No new save kind: the run-out's
  `atItsTurnEnd` is saved and sampled already. Recorded as a content fix of the old game's data, not a difference: both
  games now play the rule as written. Parity: none moved (120/119/118); the old traces regenerated on the new content
  digest the same on all 600 runs (`d30o/dg-new-*.txt`), as no mocked creature attacked between its turn's end and
  the caster's. `dndBot --check` unchanged from part 2 (Story 0.0%, Normal 0.5%, Hard 5.0%, haunted house 0.0%).
  Tests: `ViciousMockeryTest` (3 more: the mockery ends as the goblin's next turn ends, a goblin before the caster
  stays mocked to round 2, a companion's mockery is the companion's), `TurnEndRunOutTest` (3), `SaveRiderReadTest` (3
  more rows: `on: attacksAgainst`, `except`, the caster's next turn's end told). Mutation (`mutate3.py`,
  `mutants-3*.out`): a control and 11 mutants; the control survived, all 11 killed but one, the run-out's bearer
  checked against the turn's creature, which every such effect names, so the check was removed as unread. The
  validator's round added three `TurnEndRunOutTest` cases (a start run-out left alone, a passed-over turn ended at the
  next, the halt's end before the mockery's), each killing its mutant (`mutants-3c.out`).
  - ~~Owed: an effect held to the end of its bearer's turn, on a creature whose turn is skipped (a Stable character),
    lasts here to the end of its next real turn; the old game also ends it as a later round starts.~~ Settled by T15
    step 1: it ends as a later round's first turn starts.- DndView: no change. The effect is told "<name> is affected by Vicious Mockery.", as the old game told it.
- Measured: smart parity Story 120, Normal 119, Hard 118, none lost. Gained: `bot-7` on Story and Normal (its bard
  companion mocks the goblin in its first turn, where it shot before) and `bot-117` on Hard (its bard companion,
  `companion-1`, mocks in round 1, as traced on Normal; on Story and Normal that seed now goes out of step later, at
  the cleric companion's Thunderwave).
  Each mockery seed above now goes out of step later (Normal): `bot-21` and `-115` at a ranger's Hunter's Mark moved
  to a new foe (not played here), `bot-69` at Ray of Sickness (below), `bot-128` and `-140` at later turns,
  `bot-196` at the rogue's Expertise (D30d's deliberate difference). `bot-193` still mocks in the old game where Poison Spray is cast here: its judge's horizon
  differs, the old party's threat counting spells this game does not play (Thunderwave and the like).
- Traced and kept as they are (no code change):
  - Ray of Frost's slow (`bot-1`, `-139`): the old judge prices a Speed penalty as a die off the target's rolls
    (its `bonus ... subtract` branch, meant for Bane, lets `to: speed` through), 0.12 of the foe's round. Speed is no
    roll, so this is an old-engine bug; here the slow is told, not played, and worth nothing. Deliberate difference.
  - A sorcerer's attack after Innate Sorcery (`bot-10`, `-102`): the old judge leaves out a modifier with
    `spellAttacks` when it estimates a hit, though the roll then has Advantage, so it shot a crossbow (and stayed put)
    where Fire Bolt (or walking up to a touch cantrip) is worth more here. Old-engine bug, kept fixed here.
  - A raging barbarian moving to its Battleaxe (`map-move`, `save-load-in-combat` step 5; `bot-32`, `-81`, `-167`):
    D30j2's deliberate difference. The old estimate adds Rage's damage bonus to the Heavy Crossbow (0.578 from where
    it stands at `map-move`'s step 5, and 1.2 times that, 0.694, beats the Battleaxe's 0.642 beside the chief, so it
    shoots); here the crossbow gets no bonus (0.517 before raging, about 0.442 once the chief's threat drops with
    Rage's Resistance), and 0.642 beats 1.2 times that, so it walks to the axe.
  - A bard companion's Command (`random-hard-bot-45` step 4; `bot-184`, `bot-94`): D30l2's deliberate difference, the
    old judge summing every command (10.1 against 1.26 here).
  - Not traced to the end: Shield of Faith's target (`bot-144`, `-176`; at `bot-176` the old judge weighs it at 1.24 on
    `companion-1` and 0.03 on the caster, only the old side dumped) and `bot-193`'s mockery. The likely cause is the
    threat each creature is weighed by, which in the old game counts spells not played here (`bot-21`'s bard: 14.4
    there, from Thunderwave, against 3.75 here); an inference, not a result.
  - Not tactics: spells and features not played here (Thunderwave, `bot-117` on Normal and `bot-97`; Hex and Divine
    Favor, the other lane's; Entangle, Dissonant Whispers, False Life, a Goliath's ancestry, a Spell Scroll), and
    Hunter's Mark moved to a new foe.
- Part 2, Ray of Sickness's Poisoned (`bot-69`, `-131` on Normal: a wizard or sorcerer companion shot its crossbow
  where the old one cast the ray). Oracle `oracle-rs.ts` (`.out`). The old judge weighs a hit's condition as it weighs
  any: the chance the ray hits times the condition's share of the target's round (Poisoned a quarter), of the greater
  of its round and a quarter of an average foe's, for the one round it lasts of the fight's likely rounds, nothing on
  a target that has the condition already, whoever gave it. Here the condition was told and left off. A spell attack's
  `onHit` `applyCondition` until the caster's next turn ends now reads as `OnHit.Afflicts` (any other duration, none,
  or any other piece of it is told, and the spell plays without it); of the shipped spells only Ray of Sickness reads
  so. A hit gives the condition from the spell, `UntilCastersNextTurnEnds`, after the damage, on a target the damage
  drops and on one poisoned already by something else, as the old game gave it.
  - Measured: smart parity unchanged, 120/119/118 (none gained, none lost). `bot-69` now casts the ray as recorded
    and goes out of step later, at a turn where the old companion casts Thunderwave (not played here); `bot-131` and
    Story and Normal `bot-20` go out of step later too. `dndBot --check` after part 2: goblin ambush Story 0.0%,
    Normal 0.5%, Hard 5.0%, haunted house 0.0% at each, no failures.
  - Tests: `RayOfSicknessTest` (3), `RayOfSicknessWorthTest` (5), `HitConditionReadTest` (2, one a table of 3);
    `ShippedSpellsTest` (Ray of Sickness read with its Poisoned). Mutation (`mutate2.py`, `mutants-2.out`): two controls and 25 mutants,
    each alone, kills counted only by these classes (and `HitRiderReadTest`): both controls survived, 24 killed. One
    survives as equivalent: dropping the judge's "the caster's same spell already holds it" check, which for a condition
    the "has it already" check covers (the spell's effect is the condition); the other riders' tests hold it.
- `dndBot --check` (200 runs, `RE_ROLL_ROOTS=plugins`): before, goblin ambush Story 0.0%, Normal 0.5%, Hard 4.0%,
  haunted house 0.0% at each; after, goblin ambush Story 0.0%, Normal 0.5%, Hard 4.5%, haunted house 0.0% at each,
  no failures. Normal stays far under the 15-45% target (reported, not tuned).
- Tests: `ViciousMockeryTest` (4), `ViciousMockeryWorthTest` (5), `SaveRiderReadTest` (2, one a table of 6);
  `ShippedSpellsTest` (Vicious Mockery read with its rider), `SpellSaveReadTest` (a rider not played, told at its
  piece), `SmartPlayParityTest` re-pinned. Mutation (`mutate1.py`, `mutants-1.out`): two controls and 28 mutants,
  each alone, kills counted only by the slice's own test classes; both controls survived and all 28 were killed (the reader's eleven by
  `SaveRiderReadTest`, `SpellSaveReadTest` and `ShippedSpellsTest`; the play's eight by `ViciousMockeryTest`; the
  judge's nine by `ViciousMockeryWorthTest`).

D30q, party-policy parity causes (as built, 2026-12-14). Measured with `SmartPlayParityTest`'s seeds and a first
difference by action (`<scratchpad>/d30q/`: `tsacts.ts`, each decision and action of the old smart bot's runs;
`actdiff.py` against the Kotlin side's, traced with a throwaway hook that was not kept; `worths-areas.ts`, the old
judge's worths, threats and each creature's area actions at every turn). One commit per cause.
- Part 1, a second caster's Shield of Faith and Bless (#261 item 13's owed note). Since item 13 a creature's Armor Class
  and roll bonuses count each spell once, however many cast it, so a second cleric's Shield of Faith or Bless on a
  creature another's already holds adds nothing. The judge still weighed it, as the old judge does (its `modifier` case
  skips only the caster's own). `Judge.worthOn` now weighs a spell's bonuses and held Armor Class as nothing on a
  creature anyone's same spell holds, slotted or free; its base Armor Class, toughness, mark and favor keep the
  caster's own check. Deliberate difference (old-judge bug, the owner's standing rule). Oracle `oracle-a.ts` (`.out`),
  the cleric companion knowing Shield of Faith beside a goblin, a wizard player: Shield of Faith on the player another
  cleric wards, 0.935 there (0.309 with the fighter), nothing here; Bless chosen with the player blessed by another,
  3.230 there, as if no one were, and 0.710 here, the cleric's own blessing alone (the old value of Bless at the
  cleric alone in that fight). The old game's own picking already skips anyone's blessed, so it weighed blessings it
  then didn't give.
  - Measured: smart parity Story 123, Normal 122 to 121, Hard 121. Lost: Normal `bot-46`, that very bug. The player
    cleric's turn: the old judge weighs Bless 3.095, counting the two allies the cleric companion already blessed, the
    pick then adds only `companion-2` and casts; here Bless is 1.265 and the player heals `companion-3` (2 Hit Points)
    with Healing Word, 1.613, beside Sacred Flame. Gained none. `dndBot --check` (200 smart runs, `RE_ROLL_ROOTS=plugins`)
    before and after: goblin ambush Story 0.0%, Normal 1.0%, Hard 5.0%, haunted house 0.0% at each, no failures.
  - Traced, no change: Shield of Faith on another ally (`bot-144`, `bot-176`, `bot-97`) comes from the old threat each
    target is weighed by, which counts area actions not played here, each twice (two foes caught): at `bot-176` the
    player bard and the druid companion at 14.4 (Thunderwave), 3.75 here, so the old paladin wards the druid (1.24)
    where this one casts Divine Favor; at `bot-97` the player at 14.4 (Thunderwave), so the old cleric wards it with its
    Bonus Action (1.38) beside its crossbow (0.81) rather than cast Guiding Bolt (1.58), which this one casts; at `bot-144` the dragonborn cleric at 8.25 (its Breath Weapon, halving to 4.125
    as a goblin drops), 3.36 here, so it wards itself (0.61) where this one wards the wizard. This settles D30o's
    inference. Owed with those actions (Thunderwave's lane; the Breath Weapon).
  - ~~Owed: Aid's raised maximum is weighed nothing only where the caster's own Aid holds, though a creature's maximum
    also counts each spell once; and Mage Armor on a creature another's holds is weighed (`PartyWardTest`).~~ Settled
    by part 4.
  - Tests: `PartyClericSpellsTest` (5: Shield of Faith on a player another cleric wards, on a wizard player another
    cleric blesses, on a cleric player its own Bless holds; Bless with the player blessed by another, and by no one).
    Mutation (`mutate-a.py`, `mutants-a-*.out`): a control and 27 mutants, each alone; the control survived, 20 killed
    by `PartyClericSpellsTest`, six by the earlier judge tests (the floor at half an average foe's round and the ranking
    by `PartyCastTest`, the caster's own check by `PartyWardTest`, the free cast by `FreeHuntersMarkPolicyTest`,
    `mutants-a-others.out`, `mutants-a-free.out`), one equivalent (a negative worth summed: a gift is never worth less
    than nothing).
- Part 2, Alert's Initiative swap (D30n's 7, 5 and 5 seeds), traced, no change: the digest's first difference is the
  dice after the player declines the swap, as the companions' turns run inside that step. By action, every such seed
  plays the same Initiative order and goes out of step at a companion's choice, each a cause recorded elsewhere:
  `bot-62` a sorcerer's crossbow after Innate Sorcery (D30o), `bot-138` and `bot-153` Entangle and `bot-156` a
  Goliath's ancestry (not played here), `bot-181` Dissonant Whispers (not played), and on Story `bot-144` Ray of
  Sickness against Hideous Laughter (not traced) and `bot-186` Command (D30l2).
- Part 3, the player's Shield, measured, not built: the old game asks the player (`dnd5.5e:reaction:player`) in 3, 6
  and 6 of the 200 runs (Story, Normal, Hard), where here it is taken unasked (D21e's deliberate difference). With each
  ask folded into the step before it in the old digests (`shieldgain.py`), no seed matches: each goes out of step
  elsewhere first or later, `bot-163` at Ray of Frost against Fire Bolt (D30o), `bot-133` at Innate Sorcery, `bot-96`
  and `bot-83` at the Spell Scroll, `bot-100` at Ray of Frost, `bot-80` and `bot-142` at a companion's dice before the
  ask, Hard `bot-194` making a character. Asking would gain no seed now, add a decision and a resume kind, and change
  the random bot's draws, so it stays owed with D21e's item (asking the player before a reaction).
- Part 4, a second caster's Mage Armor and Aid, part 1's bug in the judge's other two once-a-source gifts: a creature's
  base Armor Class from a spell and its Hit Point maximum count each spell once (#261 item 13), so another's Mage Armor
  or Aid already holding it leaves nothing to add. `Judge.worthOn` now weighs a ward's base Armor Class, and the raised
  maximum of a spell's toughness, as nothing where anyone's same spell holds the creature; Aid's healing is weighed as
  before, as it still heals up to the maximum. Deliberate difference (old-judge bug). Oracle `oracle-aid.ts` (`.out`),
  the level 3 Life cleric companion with its level 1 slots and Channel Divinity spent beside a goblin: Aid with a wizard
  player another cleric's Aid raises, at its raised maximum of 13, is -0.397 there (as if no one had aided it) and
  -0.556 here, the old value of Aid at the cleric alone in that fight; no one aiding it, -0.397 on both. Mage Armor on a
  wizard another's holds was weighed -0.491 there and is nothing here (`PartyWardTest`, its expected value from the
  rule, as the cast is then worth nothing and pays no slot).
  - Measured: smart parity unchanged (Story 123, Normal 121, Hard 121), none gained or lost. `dndBot --check`: goblin
    ambush Story 0.0%, Normal 1.0%, Hard 5.0%, haunted house 0.0% at each, no failures, as before.
  - Tests: `PartyClericSpellsTest` (2: Aid with the wizard player another's Aid raises, and with no one's),
    `PartyWardTest` (Mage Armor where another's holds, now nothing). Mutation (`mutate-b.py`, `mutants-b-*.out`): a
    control and 27 mutants, each alone, kills counted by these two classes; the control survived, 26 were killed, one
    equivalent (a negative worth summed, as in part 1).
- Part 5, Hunter's Mark cast with a use of Favored Enemy off a fresh turn (`bot-0`, `-63`, `-151`, `-197`, `-199`). The
  census of first differences by action after part 4 (`ad2-*.txt`), largest first: a companion barbarian walking to
  its axe where the old one shoots (`bot-32`, `-71`, `-81`, `-88`, `-126`, `-167`, each difficulty: D30j2's deliberate
  difference), the player's Spell Scroll (7, 5, 5: owed to D36), then this, beside Entangle (`bot-138`, `-153`, `-191`),
  Dissonant Whispers (`bot-181`) and Command (D30l2). The policy counted a levelled spell cast without a slot as
  spending one, so a ranger whose action was spent (Cure Wounds first, at `bot-197`) or that was keeping its last
  slot for healing never marked with its use; the old policy counts a slot only where the cast costs one. Now a cast
  `free` spends no slot (`PartyPolicy.spendsASlot`). A Kotlin bug alone, no difference. Oracle `oracle-free.ts`
  (`.out`), the old policy in `bot-197`'s state at the ranger companion's first turn: with its action spent, the mark
  with a use (with one slot left too); fresh with the player unhurt and one slot left, the mark with a use; with its
  action spent and no use left, it passes.
  - `bot-0`, `-63` and `-199` still differ there: the old ranger casts the mark with a use again on a foe already
    bearing its moved mark, D30l3's deliberate difference (the moved mark counts as held here).
  - Measured: smart parity Story 123, Normal 121 to 122 (`bot-151` gained, its ranger now marking with its action
    spent), Hard 121; none lost. `bot-197` and Hard `bot-151` now go out of step later (the Spell Scroll; the player's
    Dodge). `dndBot --check`: goblin ambush Story 0.0%, Normal 1.0%, Hard 5.0%, haunted house 0.0% at each, no
    failures, as before.
  - Tests: `FreeHuntersMarkPolicyTest` (3: its action spent it marks with a use; knowing Cure Wounds with its last
    slot it still does; with no use left it spends no slot and passes). Mutation (`mutate-c.py`, `mutants-c-*.out`): a
    control and 26 mutants of the party policy's slot planning; the control survived, 12 killed by
    `FreeHuntersMarkPolicyTest`, 13 by the earlier policy tests (`mutants-c-others-*.out`: `PartyCastTest`,
    `PartyHealTest`, `PartySpellTest`, `PartyClericSpellsTest` and others). One survives: the plan without a slot
    finding no free cast among its Bonus Actions, which shows only where a slotted action's worth falls between the
    weapon's and the weapon's with the mark; no test sets that up.

D30j2, Rage fixed by the rules (as built, 2026-12-08). Two old-game bugs fixed under the owner's standing rule, each a
deliberate difference; this supersedes D30j1's "kept as the old game, not fixed". Oracle `d30j2/oracle-dnd-d30j2.ts` (`.out`), for the judge's values only: the old game has no
early end and no extending, so those tests take their expected values from the rule's text.
- Rage's duration, as the SRD 5.2 text has it: it lasts until the end of the barbarian's next turn and ends early when
  the barbarian is Incapacitated. On that turn an attack roll against a foe, a save forced on a foe (a Grapple, a Shove,
  or what the barbarian's feature deals on a failed save) or a Bonus Action spent on it extends it to the end of the
  next, up to its ten minutes. The old game kept it the whole ten minutes. Taking damage does not extend it: that is the
  2014 rule, and the 2024 text lists only the three ways above. Donning Heavy armor is not played, since nothing dons
  armor in a fight.
- How: a lasting feature effect read from a Rage (`Feature.Activation.Effect.Lasting.extended`) leaves effects
  `extendable`, lasting `UntilCastersNextTurnEnds`, which the turn order already makes `UntilCastersTurnEnds` as the
  barbarian's turn starts and ends as it ends. An attack roll or a forced save on a foe, while they would end this
  turn, adds `EffectExtended`, which sets them back to `UntilCastersNextTurnEnds`; nothing is added while they last past
  this turn, so a run without a rage due to end has the events it had. The YAML gives the duration in words only, so
  the reader knows a Rage by the pool it spends (`rage`); this is the one place it is named.
- Ending early: as the fight is looked at (`CheckCombatEnd`, beside the grapples that no longer hold), each effect kept up
  turn by turn whose caster is down or Incapacitated ends (`EffectEnded`).
- Extending with the Bonus Action: `TurnChoice.Extend`, offered after the attacks, potions and features while the
  Bonus Action is left and the rage would end this turn; it spends the Bonus Action and adds `EffectExtended`. A turn
  waits on it before ending. The party's judge weighs it as Rage's changes (the same shares as raging, with no use
  spent) when the barbarian has no attack to make, and nothing while it has one, since the attack extends it
  too; it spends the Bonus Action in the policy's plan, so a barbarian near death drinks its potion first.
- The judge's damage bonus: the estimate of a hit now adds an effect's damage bonus only where the hit adds it (a weapon
  attack or Unarmed Strike made with the bonus's ability, a source once), as the rule says; the old game added it to
  every weapon attack, a Dexterity one too. The test's expected value is the old game's worth of the same shortbow on a
  barbarian raging without the damage bonus.
- DndView: the extension is told "<name> keeps up Rage."; the option is "Extend Rage", under Other, its small print
  "Spend your Bonus Action to keep it up until the end of your next turn."
- Saves: new kinds `effectExtended` (event) and `extend` (turn choice); an effect record gains `extendable`, written only
  when true. The golden JSON gains them only (an extendable effect on the dying cleric, the event in
  `EVERY_EVENT_ADDED_SINCE`, a turn offering an extension); the first golden save reads as before.
- Measured: smart parity, 200 runs from `bot-0` (D30c's driver, `d30j2/kt-smart-*.out`): Story 108, Normal 108, Hard
  108, the same as the base commit measured the same way (`d30j2/base/`; the 107 on Normal recorded after D30g was out of
  date). Three runs per difficulty with a barbarian companion now go out of step at another place (`bot-81` and `bot-167`
  earlier, `bot-126` later); no run gained or lost parity. Defeats, 200 smart runs (`dndBot`, `d30j2/bot-*.out`): Story 0,
  Normal 2, Hard 7 (10 before), no failures. `SmartBotParityTest` passes; its three seeds fight no one.
- Mutation: `d30j2/mutate-dnd-d30j2.py` (`mutants-{1,2,3,4,5}.out`), 42 and three controls against the slice's own
  tests (`Rage*Test`, `NoSpellsTest`, the reader, save and view tests): all killed, after tests added for the first
  round's survivors (an effect due to end that isn't kept up, a rage another creature keeps up, extending one source
  among two, a held barbarian's turn waiting on extending, the potion before extending, the extension's way of being
  used). The judge's `budget.action` check before its attacks was dropped as redundant: no attack is offered without
  the action.

D30j3, Innate Sorcery (as built, 2026-12-08). Oracle `d30j3/oracle-dnd-d30j3.ts` (`.out`): a level 1 sorcerer made from the
wizard pregen (Fire Bolt, Ray of Frost, Magic Missile, a dagger) 20 feet from a goblin, offered, unleashing, rolling,
its DC and weighed.
- Lasting changes gain Advantage on spell attack rolls (`Change.AdvantageOnSpellAttacks`, read from `advantage` on
  `attacks` with `spellAttacks`) and a bonus to the spell save DC (`Change.SpellSaveDcBonus`, read from `bonus` to
  `spellDc`); Advantage on every attack, or on spell attacks with one ability, and a bonus to anything else, stay told.
  Used, each becomes a modifier naming the class whose levels grant the feature (`AdvantageOnSpellAttacksOf`,
  `SpellSaveDcBonusFor`, `CharacterBuild.classGranting`); a feature no class grants leaves neither.
- Played: a spell attack roll with a spell of that class has Advantage; a save against such a spell (one target, an
  area, the judge's estimates) is against the DC raised by the bonus. A class's spells are those answered at the levels
  taken in it (`CharacterBuild.spellsAnsweredAt`); species and lineage spells, which are kept prepared, are none
  class's. No new stored field.
- Deliberate differences, under the owner's rule: the old game gave the Advantage to every spell attack and the +1 to
  every spell, where the rule says Sorcerer spells (a sorcerer that went on as a wizard keeps the plain roll and DC for
  its wizard spells); and the old judge left Innate Sorcery's Advantage out of a spell attack's likely edge, so it
  weighed an unleashed sorcerer's Fire Bolt as a calm one's. The test's expected value is the old judge's worth of the
  same Fire Bolt with the Advantage made one on every attack, which it counts.
- The judge weighs Innate Sorcery as the old one did: the Advantage a quarter of the sorcerer's own round, the DC
  nothing, less a use; nothing while it holds it. DndView: "<name> is affected by Innate Sorcery.", once for each change.
- Saves: no new kinds; an effect's modifier record gains the tags `advantageOnSpellAttacksOf` and `spellSaveDcBonusFor`
  (with the class). The golden save gains two such effects on the dying cleric, additions only.
- Measured: smart parity, 200 runs from `bot-0` (`d30j3/kt-smart-*.out`): Story 108, Normal 108, Hard 109 (108 before;
  `bot-106` matches now). Of the runs whose first old feature use is Innate Sorcery, several go out of step later than
  before; `bot-133` (Normal) still differs where the old player sorcerer unleashes on a fresh turn and here casts Magic
  Missile first, which was not explained. Defeats, 200 smart runs (`d30j3/bot-*.out`): Story 0, Normal 1, Hard 7, no
  failures. `SmartBotParityTest` passes.
- Mutation: `d30j3/mutate-dnd-d30j3.py` (`mutants-{1,2,3,4}.out`), 26 and two controls against the slice's own tests
  (`InnateSorcery*Test`, `ClassSpellsTest`, `Rage*Test`, the reader and save tests): 24 killed, three after tests added
  for them (the granting class of a level after the first, the bonus read from its record, Advantage on checks for spell
  attacks told). Two survive, owed: the judge's likely save damage and an area spell's save each at the plain DC, as no
  test has an unleashed sorcerer cast a save spell.

D30j4, the rest of the first turn's class features (as built, 2026-12-08), each part its own commit. Oracles in
`<scratchpad>/d30j4/`.
- Part 1, D30j3's two survivors. Oracle `oracle-innate.ts` (`.out`): the wizard pregen made a level 1 sorcerer knowing
  Sleep beside Magic Missile, casting it at two goblins calm and unleashed, and weighing it and a made-up Sorcerous
  Flame (Sacred Flame on the Sorcerer's list, `MADE_UP` in the oracle, `testSpellId` in the test), since no shipped
  sorcerer spell saved against deals damage to one foe. The old game raises every spell's DC, so its numbers for a
  spell learned at a sorcerer level are the rule's. `InnateSorcerySaveSpellsTest` (7): a goblin rolling 10 stays awake
  against the calm sorcerer's Sleep and falls asleep against the unleashed one's, saving again against 11; the judge
  weighs Sleep and the flame at the plain and the raised DC. Mutants (`mutate-innate.py`, `mutants-innate.out`): the
  two survivors and the judge's area estimate at the plain DC, all killed; the control survived. Parity unchanged
  (tests only).
- Part 2, `bot-133` (Normal), explained and owed (oracle `oracle-bot133.ts`, `.out`). The old player sorcerer found the
  Spell Scroll of Magic Missile on the road (the goblin ambush's treasure for spotting it) and reads it in its first
  fight: with the scroll, Magic Missile costs no slot, so the old plan unleashes first with the Bonus Action and reads
  the scroll with the action (the scroll 2.57 against Magic Missile with a slot 2.45; without the scroll it casts Magic
  Missile with its slot first, as here). The rules here read no spell scroll in a fight, so this run casts Magic Missile
  first. Owed to D36 (magic items). The old smart runs reading a spell scroll in a fight: Story 11, Normal 9, Hard 9.
- Part 3a, a mark, as Hunter's Mark cast with a slot. Oracle `oracle-hm.ts` (`.out`): the first companion drawn from
  `companion-1`, an orc ranger with a rapier and a heavy crossbow, beside a goblin with another on 9,5, casting, hitting,
  dropping the goblin and weighed. `Spell.Resolution.Automatic.Mark` (dice and a type) is a new gift, held with
  Concentration (the reader takes a `hitDamage` modifier `dealtBy: caster` lasting with Concentration; dealt by the
  bearer or the side, only on some hits, or another duration, is told). Cast, the caster begins Concentration and each
  target gains `Modifier.Marked` from the cast's source while it lasts, at most the spell's minutes. Each attack-roll hit
  its caster lands on the bearer (weapon or spell, melee or ranged) rolls the mark's dice after the attack's own, twice
  over on a Critical Hit, once a source, and deals them after the attack's damage as damage of their own, as the old
  game's separate hits (a mark of the weapon's own type is two damage events, not one sum). Another's hits deal none.
  The judge: an attack's likely damage adds each mark its attacker left on the target, its average as the target takes
  it; casting a mark is worth three fifths of that a round over the fight's likely rounds, as a share of the foe's Hit
  Points (the old `hitDamage` foe worth with a character's one attack a turn, as Extra Attack is not played), nothing
  where the caster's same cast already marks it, less the slot. A fresh ranger marks with its Bonus Action first, as
  the old plan does. The ranger learns Hunter's Mark from Favored Enemy's always-prepared spells, which now play.
  Saves: an effect's modifier record gains the tag `marked` (dice and type); the golden save gains one such effect on
  the dying cleric, additions only. DndView: "<goblin> is affected by Hunter's Mark.", as the old game. Tests:
  `HuntersMarkTest` (8), `HuntersMarkPolicyTest` (9), `SpellMarkTest` (2), `MarkReadTest` (6). Mutation
  (`mutate-hm-a.py`, `mutants-hm-a{1,2,3}.out`): 28 and two controls, all killed, four after tests added for them (a
  mark of the weapon's type, two effects of one source, a foe resisting Force, the stored dice). Measured: parity 108,
  108, 109 (the free cast, 133 of the old 139 casts, is part 3b); defeats Story 0, Normal 2, Hard 8, no failures.
- Part 3b, Favored Enemy's free Hunter's Mark. Oracles `oracle-hm.ts` (`.out`, the casts and the judge) and
  `oracle-free.ts` (`.out`, what is offered, the rests, and a second spell known). The feature reader plays
  `freeCast: { resource: <id> }` when the id is the feature's own resource: its spells, the playable ones of its first
  level as for its prepared spells, gain `Passive.FreeCasts` (the pool and the spells). `true`, `shortRest`, `atWill`,
  a spell-by-spell map, a map without `resource` (Ascendant Step's `self`) and the keys `minutes`, `slotLevel`, `self`,
  `perLevel`, `whileIn`, `bonusAction` and `count` are told, as is another feature's pool. Offered: on its turn, for a
  spell cast without an attack roll or a saving throw at one creature, one `TurnChoice.Cast(free = true)` at each
  creature in reach, while a use is left, the part of the turn the spell takes is left and no effect bars spells; all
  of them before every other spell's choices, as the old game's actions list them; a slot spent this turn does not stop
  it. Cast, it spends the part of the turn and one use (`ResourceSpent`, the pool's name), gives the caster's hiding
  away, and its Concentration and mark come from `spell:<id>:free`, as the old game's. The judge prices a use at 0.15
  of the reference in place of the slot. Option ids and the save's choice record follow the old game's
  (`spell:<id>:free|<target>`; `free` written only when true, read as false when absent). DndView words: "Hunter's
  Mark (free): <target>"; the log's "<ranger> uses favored enemy." comes from the resource's name. A Short Rest gives
  back no use (the rest's event carries the one spent), a Long Rest all.
  - Deliberate difference (an old-engine bug, fixed here): the old judge counts a foe as already marked only by the
    same way of casting, so on the next turn it weighs marking the goblin it marked with a use, cast again with a slot
    (1.557), as much as a fresh foe, and the other way round (1.427). Here a mark of the same spell, cast either way,
    makes casting it on that foe worth nothing (`FreeHuntersMarkPolicyTest`).
  - Not modelled: the old game's `castLeveled` turn mark, read only by Quickened Spell (D34).
  - Owed: moving the mark to another foe once its bearer drops (the old `lasting:` action, an effect moved without a
    new cast, which the old ranger takes where this one casts again; since D30l3 it plays, "Moving a mark" there);
    the sheet's "Hunter's Mark (free)" spell row and
    its concentration tag, still set aside in `RecordedMomentsTest` (an app test); a free cast of a spell of more than
    one target, an area, an attack or a save (none ships with a resource).
  - #237: the black-box cases now agree past the step-6 cast ("Sera uses favored enemy."): smart story, normal and hard
    bot-0 first differ at "Ivy keeps up Rage." (D30j2's deliberate difference), random-normal-bot-21 agrees to its
    end, smart-normal-bot-1 agrees through its ranger's free cast and first differs at a companion's Ray of Frost (its
    party agrees to step 14). `DndBlackBoxPartsTest`'s pins move with it (the owner approved that edit in the app
    module), each with its new first difference: Extend Rage (D30j2's deliberate difference) at bot-0's three, then
    the old ranger moving its mark, owed above; the recorded wizard companion's Ray of Frost where Bram shoots his
    Light Crossbow here (companion tactics, the D&D track's) at smart-normal-bot-1. On `u8a`, companion-3's
    short-rest `rested` now carries `favored-enemy: 1`.
  - Tests: `FreeHuntersMarkTest` (10), `FreeHuntersMarkPolicyTest` (9), `FavoredEnemyRestTest` (2), `FreeCastReadTest`
    (6), `ShippedFavoredEnemyTest` (1), a `TurnWordsTest` case; the golden kinds gain a turn offering a free cast
    (39 lines added, none lost; the first golden is byte-identical). Mutation (`mutate-free.py`,
    `mutants-free-{1,1b,2,3,4,5}.out`): 31 and three controls, all killed, one after a test added for it (any spell
    cast with the use, killed by a ranger knowing Cure Wounds too); the controls survived. Measured against the base
    (`base/` and `c3b/` traces): 190, 185 and 185 of 200 smart runs unchanged, every change a ranger's free cast; the
    TS parity count read 26 of 200 at each difficulty with options set aside, a misreading corrected by D30n (the
    measuring driver drew S10's rests and gear actions, which the bot never draws); defeats Story 0, Normal 2, Hard 9,
    no failures.

D30m, a variant's Fighting Style feat (as built, 2026-12-10), a companion gap U10a's trace found. Oracle
`<scratchpad>/vf/u8-trace.ts` (`u8a-ts.out`, the U8a trace driver with its `advanced` printout of each level-up's
answers): seed `u8a` of the goblin ambush through camp.
- The gap: the old game drew 8 dice as the companions reached level 2 (`done` at `found:5:0`) and this game 6. The
  Paladin's and the Ranger's Fighting Style each have a `feat` variant whose own choice is a Fighting Style feat (`kind:
  feat`, `category: fightingStyle`). The old game asks a variant's own choices after the level's, keyed
  `<variant choice>:<variant>-<choice>`, and a feat choice among them as any feat choice. Here the feature's reader kept
  only a variant's spell choices (`FEATURE_CHOICE` told `feat`), so `variantAsks` had nothing to ask for the variant,
  the companions took no feat, and every draw after the paladin's moved.
- Kinds under the shipped content's variants (`plugins/rules/srd52`): `spells` (Divine Order's Thaumaturge, Primal
  Order's Magician, the Blessed Warrior's and the Druidic Warrior's cantrips) and `feat` (the Paladin's and the
  Ranger's Fighting Style feat), nothing else. A variant's choices are now read by their own reader, `VARIANT_CHOICE`,
  as a `VariantChoice`, in the order written: a `SpellChoice` as before, or `VariantChoice.FightingStyle` (its id) for a
  feat of the category `fightingStyle`; a feat of another category (`origin`, `general`, `epicBoon`, `darkGift`) is
  told and not asked, as no shipped variant asks one and the rules have no level choice of those feats. A feature's own
  `choices` still tell `feat` (Lessons of the First Ones' origin feat, owed with D30i's list).
- Asked: the rulebook makes the feat choice `CharacterClass.Choice.FightingStyle` of every Fighting Style feat the
  rules play, in the content's order (Archery, Defense, Great Weapon Fighting, Two-Weapon Fighting), and
  `FightingStyle` now has an id: the class's own is `fighting-style` as before, a variant's
  `variant:<feature>:<variant>-<choice>`, so a hero's decision is the old game's
  `dnd5.5e:build:<actor>:2:variant:srd52:feature/paladin-fighting-style:feat-fighting-style-0`. The player and the
  companions walk the same picks (`nextPick`), so both ask it after the variant; a companion draws among all four, as
  the old game preferred none of them (it prefers only Ability Score Improvement among feats).
- Saves: a `fightingStyle` choice record gains an optional `id`, written only when it is not `fighting-style`, so
  both golden saves are unchanged; a save finds the feats a variant asks for (`Picked`).
- Proved: `DiceRolledOnDndTest` (`app/headless`) plays `u8a` from the wizard pregen through the fight, the level-up,
  the hero's level-2 picks and the camp's shop, and every die each answer rolls is the old game's, input for input
  (`10:9 1:0 4:2 10:8 5:1 10:6 1:0 4:2` at the level-up: the paladin's spell, variant and Great Weapon Fighting, the
  cleric's spell, the ranger's Expertise, spell, variant and Great Weapon Fighting); the dice's state after the
  level-up is the old game's too. The camp's short rest, its gear and attunement (the old inputs `#13` to `#17`) are
  left out, as they wait on S10, and draw no dice in the old game (since S10 they are played and compared: "S10 in D&D"). A second test reads both companions' Great Weapon
  Fighting from the saved level-ups. `FeatureOptionsReadTest` (3), `ShippedClassesTest` (1), `LevelChoicePromptTest`
  (2), `VariantFightingStyleSavedTest` (1), `ClassChoicesTest` (1, a variant's asks in the order written),
  `LevelChoiceSamenessTest` (1), `PicksAskedAfterTest` (2: the feat asked after the variant through the walk the hero's
  and the companions' picks share, and nothing after it). For the warriors: `FeatureOptionsReadTest` (2, the ability
  read and a flaw for one that is none), `ShippedClassesTest` (2, each variant's asks with the warriors' two cantrips,
  of the Cleric's and the Druid's cantrips).
- The Blessed Warrior's and the Druidic Warrior's cantrips were not asked either: their choice names the ability the
  cantrips are cast with (`ability: cha`, `ability: wis`), which the spell reader told, so it dropped the choice. The
  old game asks two cantrips of the Cleric's or the Druid's list and keeps that ability on the answer for the spell's
  attack and save DC. `ability` is now read (one of the six) and the cantrips asked. Deliberate difference: the rules
  here cast every spell with the character's one spellcasting ability, the casting class's with the most levels, so the
  named ability is not kept. In the content shipped it is the asking class's own (the Paladin's Charisma, the Ranger's
  Wisdom), so a single-class hero casts as in the old game; a multiclass hero whose other class leads casts them with
  that class's ability, as it casts every spell here. Marked `shortcut:` in the reader. No companion takes either
  variant (each takes the first, `feat`), so their draws are unchanged.
- Measured: 20 smart runs at Normal (`dndBot`, `vf/bot-*.out`) end alike before and after: 8 on the safe road, 12 at
  the village, no defeats, no failures.
- Mutation (`vf/mut/mutate2.py`, `mutants2.out`, `mutants3.out`): 13 and a control against the D&D rules', the D&D
  files' and the headless game's tests: the feat told again under variants, the feat ask dropped, the variant's feat
  asked under the class's key, the decision's key ignoring the id, the save dropping the id, the save always writing
  it, a save not finding the feats only a variant asks for, a companion preferring the first style, a feat of any
  category read as a Fighting Style, sameness ignoring the id, a variant's feat asked after its spells, a spell choice's
  ability told again, and an ability read unchecked. All killed, sameness and the order after the tests added for them;
  the control survived.

Potion healing cap (as built, 2026-12-12), from the Kotlin audit of 2026-12-10 (#237). Oracle
`<scratchpad>/potcap/oracle.ts` (the fighter's potion drunk between choices at 14, 13, 12, 11, 0, -3 and -20 of its 12
Hit Points, and at 5 with 5 Temporary Hit Points). No main code changes.
- What the oracle shows: at 0 to the maximum, the old game and this one heal the same, capped at the Hit Points missing.
  Hit Points below 0 count as 0 in the old game, and can't happen here (`Actor` keeps them at 0 or more). Temporary Hit
  Points play no part in either. Both cap against the maximum with what effects raise it by.
- Deliberate difference (an old-engine bug, fixed here): above the maximum, the old game's potion drunk between choices
  heals a negative amount (`healed` of -2 at 14 of 12), and its fold then lowers the drinker to its maximum, so a potion
  of healing takes Hit Points away. Its own healing in a fight (the effects' `heal`) keeps the amount at 0 or more, as
  this game's one cap does for both ways of drinking (`healedBy`): here it heals 0, keeps the drinker at 14, and the
  potion is still used up. The old game offers that drink hidden, so an answer to the hidden option reaches the bug;
  here it is not offered at all (D22, "Drink at full health"), so only the effect applied directly reaches it. Here Hit
  Points can stand above the maximum only once an effect that raised it ends, as the
  fold doesn't lower them then; that is not this slice's (settled by T15 step 2).
- Tests: `DrinkTest` gains "a potion drunk above the maximum heals nothing and takes nothing away". Mutation
  (`potcap/mutate.py`, `mutants-{1,2}.out`): 26 and a control against `DrinkTest` alone; 22 killed, one did not compile,
  and three survived, explained: two are equivalent (Hit Points floored at 0, or kept to the maximum, before the room
  is taken: here they are never below 0, and above the maximum the floor at 0 gives the same), and the fold keeping the
  higher of the Hit Points and the healing is killed by the fold's own `HealingTest`. Removing the floor at 0, which
  every earlier `DrinkTest` case let live, is now killed. The control survived.

Unarmored Defense (as built, 2026-12-12), the AC formulas D9a left owed, for the Barbarian's and the Monk's. Oracles
`<scratchpad>/unarmored/oracle.ts` (`.out`: the old game's `bestAc` with the shipped features' passives, in and out of
armour, with a shield trained and not, a low Constitution or Wisdom, Mage Armor beside it, and the test's own numbers)
and `camp.ts` (`camp.out`: s10f's party at the camp).
- Read: a feature's `acFormula` modifier with `unarmored: true` plays as `Passive.UnarmoredDefense(base, added,
  withShield)`, its base and the abilities whose modifiers it adds; `noShield` makes `withShield` false. Any term but
  an ability modifier and a `min` are told, and the modifier left out whole; one without `unarmored` (Armor of Shadows,
  Draconic Resilience) is told whole, as before.
- Played: wearing no armour, a character's Armor Class is the best of 10 plus Dexterity and each Unarmored Defense, the
  Monk's only with no shield held, the Barbarian's with one; a trained shield's bonus is added to either. In armour the
  armour's, however good the formula would be. Effects' bases (Mage Armor) are still weighed against it.
- Deliberate difference (an old-engine bug, fixed here): the old game applies an `acFormula` written without
  `unarmored` over armour too (its own "shortcut" note: Mage Armor's rule is not checked). Seed s10f's companion-1, Sera,
  a level 2 warlock in studded leather with Armor of Shadows, has 15 there (13 plus Dexterity) where the armour gives
  14; here 14, and the invocation is still told, not played (the D30 note above). This was #237's "s10f camp
  companion-1 AC 14 vs 15", not the monk's.
- The level 2 wizard's Armor Class on smart-hard-bot-0 (12 against 13) already agrees since S10's Ring of Protection;
  its party pin is null.
- #237: the monk companion's Armor Class is 15, as recorded, so the party agrees to the end in answer-forms,
  not-a-choice, rest-and-sheet, haunted-house random-hard-bot-2 and restart, and in random-normal-bot-2, map-move and
  save-load-in-combat it first differs only after the log does (steps 14, 7 and 9).
- Tests: `CharacterUnarmoredDefenseTest` (8), `UnarmoredDefenseReadTest` (4). Mutation (`unarmored/mutate.py`,
  `mutants-{1,2}.out`): 26 and a control against those two classes alone, all killed, the base after a test added for
  it (a base other than 10); the control survived. Two guards in the reader that the passive reader's own `allPlayed`
  already holds were taken out.

D30p, Thunderwave (as built, 2026-12-14). Oracles in `<scratchpad>/d30p/`: `census.ts` (`census-{story,normal,hard}.out`:
every Thunderwave the old smart bot's party cast, 200 runs from `bot-0`: all with a level 1 slot, each catching the
chief alone, no friend caught, some pushes blocked), `oracle.ts` to `oracle6.ts` (`.out`: offers, the aim decision,
casts, pushes, an upcast, friends caught, the judge's worths and threats, the policy's picks and aims), `judge-at.ts`
and `case-at.ts` (the old judge's values along a seed's run or a black-box case's answers). Mutants `mutate.py`
(`mutants.out`, `mutants-2.out`).
- Model: `Spell.Resolution.Save.area` is a sealed `Area`: the `Sphere` it was (Sleep's) or a `Cube(side)` that starts
  at its caster and catches every creature in it, the caster's side too. `OnFail.Damages` gains `upcast` (dice each
  higher slot adds; `Spell.upcasts` reads it) and `halved` (half the damage, rounded down, on a success), and its
  `Rider` gains `PushedAway(feet)`. The spell's range is the cube's side, so it is offered while a foe the side knows
  of stands within 15 feet, not behind Total Cover, with each higher slot left as its own choice (`|aim|2`).
- Reader: a `cube` from `range: self` reads as the cube (`AimFile`); of the caster's choice it is told whole, any other
  shape from the caster at its shape. `onSuccessDamage: half` reads as halved where the spell is aimed at an area; at
  one foe it is still told (`activation.resolution.onSuccessDamage`) and the spell does not play, so Dissonant Whispers,
  Inflict Wounds and the like stay unplayed (Owed). A damaging save takes its `upcast.perSlotLevel.addDice`. A failure's
  `forcedMove` `away` of whole feet reads as the push; a pull, a random move, `maxSize`, `largerBy`, `option` and
  `fromObject` are told and the spell plays without it.
- Aiming: the eight neighbours of the caster on the map, clockwise from north, each with whom the cube there catches
  (`Area.fromSelf`) among those the side knows of, each foe scoring 1 and each friend 2 against, the best first and the
  first of equals first; the rules' aim takes the first while it scores above 0, else turns back. The caster never
  stands in its own cube, so the old score of 3 against for it is not modelled.
- Cast: the slot is paid, 2d8 (1d8 more a level above 1) rolled once, then each living creature in the cube, of either
  side, in the Initiative order, not behind Total Cover from the square aimed at (the caster's neighbour, as the old
  game measures it), makes its Constitution save: a failure takes it all and is pushed 10 feet straight away from the
  caster, a square at a time on each axis, stopped by the map's edge, a wall or another living creature, even when the
  damage dropped it; a success takes half. A friend takes the party's share of it, as of any damage.
- Judge: aimed as the rules aim it, each foe caught is worth what it likely loses (half on a success), each friend
  caught costs 1.5 times its share of Hit Points lost times the greater of its round and an average foe's, nothing on a
  friend already down (the old judge's friendly fire; its extra for the judging creature itself is unreachable, as the
  caster is never caught). The push is worth nothing. A creature's round counts an area's damage on two foes while two
  are left (`AREA_CATCHES`), as the old judge counts it. The party policy never takes an area whose best aim scores 0
  or less, whatever it is worth.
- View: a cube from its caster names each neighbour by its way ("North-east"), and every area's options name the
  caster's own side apart ("catches Goblin Warrior, and also Hollis Brand", "catches only your side: Hollis Brand").
- Deliberate difference (old-engine bug, the owner's standing rule): the old game works every push of one cast out
  from the board as it stood before the cast, so a creature is stopped by the square a creature pushed before it has
  just left. Here each push sees where the earlier ones were left (`ThunderwavePushTest`'s "pushed first leaves the
  way open" and "a friend behind a goblin"; expected values from the rule's text). The census shows no cast where it
  matters.
- Not modelled, as in the old game: the boom heard 300 feet off and unsecured objects pushed. Out of a fight the spell
  reads as before (its `scene` aid).
- Owed: half damage on a success at one foe (above); a push only of some sizes or picked as an option; a pull; the
  Dragonborn Breath Weapon (behind the lost Hard `bot-106`) and Chromatic Orb (behind the lost `bot-7`), still unplayed.
- Saves: no new kind. The aim's square and whom it caught are `AimArea`'s and `CastInArea`'s as they were.
- Measured: smart parity (`SmartPlayParityTest`, re-pinned) Story 123 to 126, Normal 122 to 125, Hard 121 to 122.
  Gained: `bot-69` (all three) and `bot-97` (Story, Normal), the player casting Thunderwave as recorded; `bot-117`
  (Story, Normal), a companion's Thunderwave pushing the chief from 6,3 to 7,2 as recorded, after which the barbarian
  player shoots its crossbow as recorded where it walked to its battleaxe; `bot-130` (Hard), a companion's Thunderwave
  as recorded; `bot-20` (Story, Normal), the gnome wizard companion firing Fire Bolt in round 2 as recorded where it
  spent a slot on Ray of Sickness, as the party's round, now counting its Thunderwave, lowers the fight's pressure and
  raises the slot's price. Lost: `bot-7` (Story, Normal), the wizard companion casts Thunderwave at the chief in round 2
  where the old one cast Chromatic Orb, not played here (before, its Poison Spray missed and drew the dice the old orb's
  miss drew); `bot-106` (Hard), the bard companion, its round now counting Thunderwave (14.4), cures itself (3.996)
  rather than the dying wizard (3.989), where the old judge weighs the wizard's cure at 6.78, its round 7.98 with its
  Dragonborn Breath Weapon, not played here (5.20 without it, as here). `DndBlackBoxPartsTest`: random-hard-bot-45's
  party now first differs at step 4, not 5 (owner approved): Bram, knowing Thunderwave, mocks a goblin in round 1 where
  it shot its crossbow, and the goblin then misses Oren, recorded down there; its log already differed at step 4.
  `RecordedHeroBuiltTest`'s story-only spells lose Thunderwave. Defeats, `dndBot --smart --check` (500 runs,
  `RE_ROLL_ROOTS=plugins`), before and after: goblin ambush Story 0.0% and 0.0%, Normal 0.6% and 0.8%, Hard 3.8% and
  3.8%, haunted house 0.0% at each, no failures, inside the bands.
- Tests: `ThunderwaveCastTest` (8), `ThunderwavePushTest` (10), `ThunderwaveAimTest` (10), `ThunderwaveWorthTest`
  (15), `ThunderwaveReadTest` (9), `AreaChoicesTest` (2 more), `ShippedSpellsTest` (Thunderwave as read; `SpellSeen`
  now sees a save's slot damage and its half), `SpellStepsTest` and `SpellsNotPlayedTest` (a save's added dice and
  Fireball's half no longer told). Mutation: three controls and 40 mutants, each alone, kills counted only by these
  classes; the controls survived and all 40 were killed, four after tests added for them (cover from the square aimed
  at, not the caster; the far corner of the map; a friend dealing less than an average foe; a sphere beside its caster
  named as on the map).

Even-sided areas cover their true size (as built, 2026-12-19; owner's decision, the standing rule on bugs the old game
shares). The old game, and `grid/area/Area.kt` after it since D4b, play a cube as every square within half its side of
the square aimed at, never less than one square each way: a 20-foot cube spans 5 by 5 squares (25 feet), a 10-foot one
3 by 3 (15 feet) and a 5-foot one 3 by 3 too. A cube now spans its side in whole squares (`Area.Shape.Cube.squares`):
an odd number centred on the square aimed at, as before for 15 and 25 feet; an even number with the square aimed at the
north-west of its four middle squares (`firstFrom`), so a 20-foot cube aimed at 7,3 spans columns 6 to 9 and rows 2 to
5. A cube from its caster touches the caster the way it is aimed and is centred across it, the caster's row or column
the north-west of the two middle ones for an even number (`fromSelf`); Thunderwave's 15 feet lie as before. The rule
keeps every placement reachable by aiming at a square, as the 2024 rules let a cube's point of origin lie anywhere, and
the policy aims it as any area, at each square in range.
- Even-sided areas the game plays: none yet on this base (Thunderwave, the one cube played, is 15 feet); Entangle's 20-
  foot cube (D30r) is the first, and the reader plays no other cube round a point. Spheres, emanations, cones, lines,
  rings and walls are measured otherwise and are unchanged.
- Deliberate difference: the old game's cubes of 5, 10, 20, 30 and 40 feet cover more squares (expected values in
  `AreaCubeTest` from the rule's text). Parity: no seed moved (Story 126, Normal 125, Hard 122), no black-box pin moved;
  nothing played had an even-sided area. Mutation (`mutate-area.py`, `mutants-area.out`): a control and 7 mutants, the
  control survived and all 7 were killed by `AreaCubeTest` (and the Thunderwave tests).
D30r, Entangle (as built, 2026-12-19). Oracles in `<scratchpad>/d30r/` (copies in the coordination folder's `d30r/`):
`census.ts` (`census-{story,normal,hard}.out`: every Entangle the old smart bot's party cast in 200 runs from `bot-0`,
the same five seeds at each difficulty, `bot-99`, `-138`, `-153`, `-191` and `-194`, each catching one or two goblins
and no friend, and no creature ever breaking free), `positions.ts`, `trace.ts` (a seed's run, each answer and its
events), `oracle-cast.ts`, `oracle-aim.ts`, `oracle-free.ts`, `oracle-held.ts`, `oracle-move.ts`, `oracle-search.ts`,
`oracle-search2.ts`, `oracle-wall.ts` and `oracle-worth.ts` (`.out` each), over `lib.ts` (an open arena, the pregens,
a scripted die and the frame loop). The Kotlin side was traced with a throwaway test, not kept.
- Model: `Spell.Resolution.Save.RoughCube(side)`, a cube round a point in range whose ground is Difficult Terrain while
  its caster concentrates and which catches every creature in it as it is cast but the caster. `OnFail.Afflicts` gains
  `breaksFree`, a skill: such a condition is saved against no more, and the creature can take its action to make a
  check with the skill against the caster's spell save DC instead. An effect gains `escape` (`ActiveEffect.Escape`,
  the skill and the DC); `Modifier.RoughGround(at, side)`, on the caster, is the ground. `TurnChoice.BreakFree`
  (`tactic:collect|<caster>|<source>`, "Break free (Strength (Athletics), DC 13)") is offered after the Dodge and any
  shake to a creature an escape holds, one for each such effect.
- Size: the cube spans its true 4 by 4 squares, the square aimed at the north-west of its middle four, both whom it
  catches and its ground ("Even-sided areas cover their true size", the commit before this one; the owner's decision
  of 2026-12-19). The old game plays it as the 5 by 5 squares within 10 feet of the square aimed at, so the expected
  values of every test that depends on its size come from the oracles run against a copy of the old rules with the
  cube's and the ground's squares set to the true size (`<scratchpad>/tsmod`, its `grid.ts` cube and `zones.ts` ground
  only; `true/*.out`), the rest from the old rules as they are.
- Reader: a cube round a point in range (`range` a number, `area.shape: cube`) reads as `Aim.CubeAt`; it plays only as
  Entangle's, a failed save's `zone` of kind `area` held with Concentration whose radius is half the cube's side, and
  the activation's `area` of `terrain: ground` and nothing else (`RoughGroundFile.kt`). A failed save's pieces are
  read as conditions or that zone (`FailureFile.kt`). A condition's `escape` of an ability and a skill of it reads as
  `breaksFree`, beside no `repeatSave`, shake, damage ending or second failure. Told and not played: a cube round a
  point without the zone or the ground, a zone of another size, kind or duration, ground of ice or ground that does
  anything else, an escape with its own DC, free, or of another ability, a zone beside any other area, ground beside a
  damaging save, and a cube round a point at a damaging save (Fire Storm stays unplayed). Black Tentacles, Web and
  Grease stay unplayed at their ground's other keys.
- Aiming: every square on the map within the spell's 90 feet, row by row, each with whom the cube there catches among
  those the side knows of, each foe counting 1 and each of the caster's side 2 against, the best first and the first of
  equals first; the rules aim at the first while it scores above 0, as for any area.
- Cast: the slot is paid, the caster's Concentration begins (ending any it had), the ground is left on the caster
  (`RoughGround` at the square aimed at), then each living creature in the cube, of either side, in the Initiative
  order, not behind Total Cover from the square aimed at, saves with Strength: a failure leaves it Restrained while the
  caster concentrates, at most a minute, with the escape; a success nothing. The ground is left whether anyone fails or
  not, and ends with the caster's Concentration, as the hold does.
- Ground: each square of it is Difficult Terrain to every walker, foe and friend (`RoughGround.kt`, `DndState.ground`):
  in the squares a creature can move to, the walk still to go when it steps toward a foe and the square it prefers off
  difficult ground, and the walk to the nearest unseen square when a party member searches in fog. A climber crosses
  it at no extra cost, as it crosses the map's.
- Breaking free: the creature's action, a check with the skill against the DC (an Athletics check, helped as any), a
  success ending every effect of that source and caster on it (`EffectEnded`). The rules' policies never take it for a
  creature they play, as the old tactics set every tactic but the Dodge aside before choosing (`EntangleBreakFreeTest`:
  a held goblin shoots or strikes, a held wizard companion casts Magic Missile).
- Judge: aimed as the rules aim it, each foe caught is worth the chance its save fails times Restrained's share of its
  round (0.45) of the greater of its round and a quarter of an average foe's, for the whole fight (a held creature saves
  no more), nothing on one Restrained already; and that chance times a twentieth of its round for the ground, held
  already or not; a friend caught is worth nothing; less the slot's price. Entangle deals no damage, so no creature's
  round counts it.
- View: the ground is told "Entangle takes hold in a 10-foot radius." and a hold "Goblin Warrior 1 is restrained.", as
  the old game tells them; the aim's squares are named as on the map, the caster's side apart; the break-free option
  "Break free (Strength (Athletics), DC 13)".
- Deliberate differences: (1) the caster is never caught in its own cube ("each creature (other than you)"), where the
  old game restrains a caster standing in it and scores it 3 against; (2) no ally beside a held creature is offered to
  free it ("Free <ally> (Strength (Athletics), DC 13)" in the old game, its own check freeing the held one), as the
  rule lets only the creature itself break free; (3) the check is told "Athletics check: rolled ..." where the old game
  told "<creature> frees <creature> check: ...". None reaches the census: no cast caught its caster or a friend, and no
  one broke free.
- Saves: no new event or frame kind. Additions: the effect's `escape` (written only where there is one), the modifier
  `roughGround` and the turn choice `breakFree`, each sampled in `every-dnd-kind.json` (74 lines added, none changed);
  the first golden save is unchanged.
- Measured: smart parity (`SmartPlayParityTest`, re-pinned) Story 126 to 127, Normal 125 to 126, Hard 122 to 123:
  `bot-191` gained at each, a companion's Entangle catching the chief as recorded. The other casts go out of step
  elsewhere: `bot-138` at its cast, as the true size cannot catch both the goblin on 10,2 and the chief on 6,3 that
  the old 5 by 5 caught (with the old size it went on to the player's Spell Scroll of Magic Missile); `bot-153` later, at the
  paladin companion's Lay on Hands, not played here; `bot-99` before its cast, at a companion's first walk; `bot-194`
  makes a character. None lost. `DndBlackBoxPartsTest` unchanged. Defeats, `dndBot --check` (200 smart runs,
  `RE_ROLL_ROOTS=plugins`), before and after: goblin ambush Story 0.0% and 0.0%, Normal 1.0% and 1.0%, Hard 4.5% and
  4.5%, haunted house 0.0% at each, no failures.
- Owed: Web, Grease and Black Tentacles (ground that acts on those entering or ending a turn in it); the Free option
  of an ally if a later rule lets one free another; Fire Storm (a damaging cube round a point); the board drawing the
  roughened ground (it draws the map's own difficult squares), and the caster's line in the party panel, which reads
  "affected by Entangle" for the ground left on it.
- The ground and the hold end with the fight, as every effect and Concentration do (`EntangleGroundTest`).
- Tests: `EntangleCastTest` (7), `EntangleAimTest` (8), `EntangleBreakFreeTest` (9), `EntangleGroundTest` (12),
  `EntangleWorthTest` (11), `EntangleReadTest` (14), `ShippedSpellsTest` (Entangle as read), `EffectLinesTest` (2 more),
  `TurnWordsTest` (1 more), `AreaChoicesTest` (1 more), `DndSavedAsJsonTest` and `EveryKindSampledTest` (the
  additions). Mutation (`mutate.py`, `mutants-*.out`): two controls and 38 mutants, each alone, kills counted only by
  these classes; the controls survived and all 38 were killed (rerun on the true size), five after tests added for them
  (the walk still to go through the ground, the search walk through it, a friend caught among eight goblins, a hold
  lasting the whole of a long fight, a zone not held with Concentration).

T1, `DndSystem.kt` and `Judge.kt` split by responsibility (as built, 2026-12-19). A move with no behaviour change, so
the later lanes (party, monsters, spells, reactions) stop colliding in two files; it pays round 9's owed size note for
those two (`CharacterBuild.kt` stays owed).
- `DndSystem.kt` (708 to 337 lines) keeps the seam's overrides, the policy's dispatch and the definition; its frame
  `when` is one line a frame, each delegating. Out of it: `TurnChoiceTaken.kt` (what a turn choice does, and what
  follows acting), `AttackSteps.kt` (the roll, the reroll, the kept miss, the hit and miss dealt, the masteries, a thrown
  weapon landing), `MoveSteps.kt` (where to, the walk, its end, the escape) and `TurnSteps.kt` (what a turn offers,
  whether it goes on, the look at the fight, the turn's end). The members that read the rulebook take it as a parameter.
- `Judge.kt` (611 to 197 lines) keeps the class, its figures in the same order, `worth`, attacks, Dodge, potions and the
  shared measures (hurt, heal, a round's reference). Out of it, as `Judge` extensions: `SpellWorth.kt` (riders, saves,
  areas, darts, gifts and marks, and how much a condition hampers) and `FeatureWorth.kt`. A weight used by one file now
  lives in it; those used by two stay on `Judge`'s companion. Every expression is moved character for character.
- Parity: no seed moved (Story 127, Normal 126, Hard 123), no black-box pin moved, golden saves and samples unchanged.
- Tests: two added where a mutant showed an untested line: `MasteryQueuedTest`'s Concentration save before the
  mastery, and `TacticalTest`'s rows for a spell's command (tactical) and a mark's hindrance (the player's). Mutation
  (`<scratchpad>/t1/mutate.py`, `mutants.log`), a defect planted in each new file and in the dispatch kept: a control
  and 15 mutants, each alone, kills counted by the dnd and dnd-files test classes. The control survived and all 15 were
  killed, two only after the tests above were added.
- Validator's fixes (2026-12-19). The eleven extensions used only in their own file (`saveRiderWorth`, `areaWorth`,
  `afflictedWorth`, `commandWorth`, `spread`, `worthOn`, `dartDamage`, `sharedHealWorth`, `lastingWorth`,
  `changesWorth`, `steadyAimWorth`) are private again. Four mutants the validator's round left alive now die, each to a
  test added for it: the dispatch running the rest of a turn's end as the whole turn's end (`AcidArrowTurnEndTest`, the
  rest run with the acid still on the goblin), Guiding Bolt's opening without the average foe's floor
  (`PartyBoltOpeningTest`, a poisoned goblin beside an unhurt one), Action Surge without the average foe's rate
  (`ActionSurgeTest`), and Preserve Life without its count (`PartyPreserveLifeCountTest`, 21 Bloodied in reach).
  Oracle `<scratchpad>/t1fix/oracle.ts`/`.out`: the turn's end, the bolt and Preserve Life values are its own (no
  fighter in those fights); Action Surge's is its value times 47/40, N2's Savage Attacker in the fighter's round.
  Mutation (`<scratchpad>/t1fix/mutate.py`, `mutants.log`): the four and a control, kills counted by the dnd and
  dnd-files test classes; all four killed, the control survived.

R1, a Spell Scroll read in a fight (as built, 2026-12-19). Pays D30j4 part 2's owed scroll (the old player sorcerer
reading the goblin ambush's Spell Scroll of Magic Missile in its first fight). Oracles in `<scratchpad>/r1/`
(`oracle-read.ts`/`.out`, `oracle-armour.ts`, `oracle-five.ts`, `oracle-133.ts`, `trace.ts`).
- Read: a magic item's `spell` is the spell a Spell Scroll holds (`EquipmentEntry.spell`), where nothing else of the
  item casts it; beside a `boundSpell`, an `activation` or a potion's `healing` it is still told. Put together, the
  item holds the spell (`Item.spell`, `Item.holding`) when the rules play that spell (`Shelf.playedSpell`); a scroll
  of a spell not played holds none, its spell told on its own entry. Of the SRD's five, Magic Missile's holds its spell;
  Disintegrate's (a spell not played yet), Teleport's, Detect Magic's and Magic Circle's (spells that do nothing in a
  fight, never offered) hold none (`ShippedScrollsTest`). Every scroll's `spell` is still told as not played, its
  spell read all the same (the owner's call, 2026-12-19): what the rules read of it (a darts spell, in a fight) depends
  on the spell, another entry, and an entry's reader sees only its own item, with no way for the rulebook's assembly to
  tell without refusing the run short of a kernel seam. So the equipment census keeps its `spell 5` and check-pack its
  5050 not played; Magic Missile's tell stands for what of it is still owed (reading between fights).
- Who reads (`system/Reading.kt`, `scrollsToRead`): a character in armour it is trained with whose classes list the
  spell, the scroll at hand (one offer for several of a kind); a fighter, a cleric (no Magic Missile on the list), a
  wizard in chain mail, a scroll in the pack, are offered none; a wizard who never learned the spell reads it. With
  the part of the turn its casting time spends left, nothing barring spells (`Modifier.NoSpells`) and a foe within the
  spell's range, it is offered as `TurnChoice.Read`, `item:<scroll>|<aim>`, "Read <scroll>: <aim>": all the darts at
  each foe, chosen one by one, or each at the weakest, whatever slots are left. It is placed among the actions where
  the scroll comes in what is at hand, as a potion is (`withDrinks`).
- Reading: where the spell's level is above every slot the reader has (its slots as built, not those left), a check
  of its spellcasting ability against 10 plus the spell's level comes first (`readingCheck`, told as a plain ability
  check); a failure spends the action and the scroll. Otherwise the reader's hiding is given away, the darts strike
  one at a time (a dart's spell is the one the caster knows or else the scroll's, `Rulebook.scrollSpell`), and the
  scroll is used up once they have (`DndFrame.UsedUp`, after the last dart, as the old log has it). The action is
  spent; no slot, and not the turn's one slot. Darts chosen one by one: `DndFrame.ChooseReadTargets` and `ReadAt`,
  `Picking.OfScroll` (the decision `dnd5.5e:targets:<reader>:<round>|item:<scroll>|<count>|<picked>`), the action paid
  once they are chosen.
- Worth (`Judge.readWorth`): the darts as Magic Missile's at the same aim, less `AN_ITEM` (0.3, the potion's price,
  renamed) of the reader's reference, never a slot's price; so with slots cheap (the slot price falls to 0.03 while
  the party leads) Magic Missile with a slot can be worth more. Threat (`threat`): a scroll the creature can read counts
  in every reckoning, Free too, while nothing bars its spells, so carrying it raises the reader's reference and the
  price of its slots. The party policy spends the action on it and never a slot.
- Deliberate: only a scroll whose spell makes darts is read; a scroll of any other spell the rules play (a save's or
  an attack's, which would use the scroll's DC 13 and +5 by level, or a gift's) is offered nothing yet and is not told
  (owed below). The class list is matched by the spell's id, as a class's spell list is built, where the old game
  matched by the class's slug. The action is spent as the choice is taken, before a reading check is rolled, as every
  choice's part of the turn is here; the old log spent it after the check (no dice move).
- Parity (`SmartPlayParityTest`): unchanged at 127/126/123; no seed gained or lost. The named seeds now read the scroll
  as recorded and go out of step later: bot-133 (all three), bot-83 (Normal), bot-96 (Story, Normal) and bot-197
  (Hard) at the player's Shield asked as a reaction (D31a, taken unasked here); bot-197 (Story, Normal), bot-83 (Story,
  Hard) and bot-96 (Hard) at the wizard's level 2 Scholar pick, which the old game asks as `build:player:2:scholar-0`
  (the choice's written `id`), which the class reader drops and `LevelChoice`'s key names `expertise-0` (the cheapest next
  parity fix); bot-138 (all three) earlier, at the druid companion's first turn, where the old one casts Entangle and
  this one does not (its true size, deliberate).
- Owed: a scroll of a spell with a save or an attack roll (the scroll's numbers), of a gift, and of a level the
  reader's check makes for a skill (Use Magic Device's `anyScroll`); reading between fights (D43); the sheet's row
  "Read Spell Scroll (Magic Missile) (1)" under Spells, still set aside in `RecordedMomentsTest`.
- Decided (owner, 2026-12-19): no scroll goes silent. Telling only the scrolls the rules cannot read needs the spell's
  entry while the item is read, which the reader seam (one entry at a time) does not give, so the fallback is taken:
  `spell` is told on every scroll, read or not.
- Saves: `TurnChoice.Read` (`read`), the frames `chooseReadTargets`, `readAt` and `usedUp`, and `Picking.OfScroll`
  (`ofScroll`), sampled in the every-kind save as additions; the first golden is unchanged.
- Tests: `ScrollReadOfferTest` (14), `ScrollReadTest` (14), `ScrollWorthTest` (9), `ScrollSpellReadTest` (5, the
  shipped scroll's tell),
  `ShippedScrollsTest` (1), `ScrollReadWordsTest` (4), and `TurnCostTest`'s cost read with the rulebook. Mutation
  (`<scratchpad>/r1/mutate.py`, `mutants.out`): a control and 42 mutants, each alone, kills counted by these classes
  and the save and drink tests; the control survived and all 42 were killed, three after tests added for them (a wizard
  in untrained armour, the cost of darts chosen one by one, the darts of a spell the reader never learned).
- Validator's fixes (2026-12-19): `ScrollWorthTest` (2 more): a wizard barred from spells counts no scroll in its
  threat, and a hurt wizard with a potion and the scroll drinks first, reading being planned with the action. Oracle
  `<scratchpad>/r1fix/oracle.ts`/`.out` (threat 0 barred; at 5 HP the potion before the scroll). Both mutants killed,
  the control survived (`<scratchpad>/r1fix/mutants.out`).

R1's follow-up, a choice of skills or Expertise keeps the id its class writes (as built, 2026-12-19). A level's
question for a choice is named by the choice's `id` (`dnd5.5e:build:<actor>:<level>:<id>-<nth>`), which the class
reader checked and dropped for skills and Expertise, so the wizard's Scholar was asked as `expertise-0` and the old
game asks `scholar-0`; so too the ranger's Deft Explorer and the barbarian's Primal Knowledge.
`CharacterClass.Choice.Skills` and `Expertise` carry their `id` (`skills` and `expertise` where none other is written),
read by `ChoiceFile`, keyed by `LevelChoice` and the sheet, and part of their sameness. Saves: written only where it is
not the default, read as the default where absent, so earlier saves read as they did; two samples added (Primal
Knowledge, Scholar), additions only. Oracle: the old smart runs, traced in the pinned oracle worktree
(`<scratchpad>/r1/trace-oracle.ts`).
- Parity: Story 127 to 132 (bot-83, -141, -166, -173, -197), Normal 126 to 130 (bot-141, -166, -173, -197), Hard 123
  to 128 (bot-0, -83, -141, -166, -173); none lost. Each gained run's wizard picks Scholar at level 2 (bot-166's
  ranger Deft Explorer); bot-83 and bot-197 read R1's scroll before it.
- Tests: `ShippedChoiceIdsTest` (1), `ChoiceIdKeyTest` (1), `LevelChoiceSamenessTest` (1 more), `WizardLevelUpTest`'s
  ids, the save samples. Mutation (`<scratchpad>/scholar/mutate.py`, `mutants.out`): a control and 8 mutants; the
  control survived and all 8 were killed, two after the key and sameness tests were added.

R3, what a save spell does on a failure and on a success (as built, 2026-12-19). Pays D30p's owed half damage on a
success at one foe. Oracles in `<scratchpad>/r3/`: `census.ts` (`census-{story,normal,hard}.out`: every spell the old
smart party cast from a turn, 200 runs from `bot-0`; of the save spells not played, only Dissonant Whispers, on `bot-31`,
`bot-181` and `bot-192`, the same at each difficulty, none upcast), `oracle-dw.ts`, `oracle-dw2.ts` (`.out`: offers,
casts, the flight, an upcast, Inflict Wounds, the judge's worths, threats and picks), `oracle-hold.ts` (`.out`: a hold
made up at level 1 from Hold Monster), `trace.ts` and `align.py` (the named seeds traced in both).
- Half on a success at one foe: the reader no longer tells `onSuccessDamage: half` at one foe. Casting, the judge's
  worth and threat already read `halved` (`savedDamageOf`), so a success takes half, rounded down, as in an area.
- Dissonant Whispers' flight (`Rider.FleesWithItsReaction`, read from `reactionMove` with `away: true`; taken from D40c
  on the lead's call): once a failed save's damage is dealt, a target that still has its Reaction, is not down and is
  not held in place spends its Reaction on its own move (`SpellSave.kt` `fled`), as on its own turn
  (`squaresToMove`, given its full `walkSpeed` rather than the turn's feet left): it crawls at double cost while Prone,
  passes its allies and creatures down or Incapacitated (a foe's square as difficult terrain), pays double for
  difficult terrain, drags whom it grapples, and stays off squares nearer what frightens it. The spell's text ("as far
  away from you as it can, using the safest route") picks the square: the one reachable farthest from the caster
  (`feetTo`); of equals, the one whose way provokes the fewest Opportunity Attacks (the safest route, judged on each
  square's cheapest path, not a search over every path to it), then the one nearest straight away from the caster
  (cosine at the caster), then the cheapest, then the first found. A creature that can get no farther away stays and
  keeps its Reaction. Leaving a foe's reach so provokes an Opportunity Attack (glossary: one leaving reach "using ...
  its Reaction"), run before the move as a walk's are (`provokedByWalking`, `AttackRoll` frames, then `FinishMove` of 0
  feet, which stops a mover the attack drops). `savedAgainst` now returns what is still to run next (`Stepped`), and
  an area spell's flights run after all its saves. `half: true` is told, and a move toward the nearest foe (no `away`)
  is told whole; the spell plays without it.
- Deliberate differences (old-engine bugs, the owner's standing rule; expected values from the rule text, not the
  oracle): the old game moves a target that cannot react or move, Paralyzed (`oracle-dw2` F9) or Grappled (F6, ending
  the grapple), where here a creature held in place (a condition that leaves it no speed, every incapacitating one
  among them) does not flee (Incapacitated: no Reactions). The old game pushes the target straight away as a forced
  move (Thunderwave's `pushedTo`), provoking nothing; here it is the target's own move, so (1) leaving a foe's reach
  provokes an Opportunity Attack (glossary, Opportunity Attacks), (2) it goes to the farthest square it can reach,
  along an edge or round a creature, not straight away (the spell's "as far away from you as it can"), (3) Prone, it
  only crawls (glossary, Prone), covering half, and (4) it passes allies and creatures down or Incapacitated and pays
  double for difficult terrain, where a push stops at any living creature and ignores the ground.
- Holds: a condition saved against again at the end of each turn, held with Concentration, with nothing else ending it
  (no shake, damage, save on damage, second failure or Prone it cannot stand from) reads as `Afflicts` with no flags,
  which the rules already played (a repeated save with no worse condition): Paralyzed until a save succeeds. A save on
  damage, even one told for want of Advantage, keeps a condition from reading as a hold.
- Judge and bot: no change. Fleeing is worth nothing, as the old judge weighs `reactionMove`; half damage on a success
  counts through `likelySaveDamage`; a hold through `afflictedWorth`'s rounds its saves likely take. The bot picks the
  target worth most, the first of equals first. The oracle's worths match to the last digit.
- Census (`SpellCensusTest`): 20 whole, 13 in part, 306 not played before; 22, 17 and 300 after. Whole: Dissonant
  Whispers and Inflict Wounds. In part: Befuddlement (`actionLimit` told), Blight (Sleep's `edges`), Harm
  (`drainMaxHp`) and Hold Monster (`addTargets`). Mind Spike stays unplayed (Concentration with no lasting effect, told
  at its duration). Check-pack: 5050 pieces not played before, 5034 after.
- Owed to R3b: `creatureTypes` targeting (Hold Person, Animal Friendship, Charm Person, the Dominates), since the type is
  `Monster.CreatureType` in `monster`, which reaches `spellcasting` through `action`, so a spell naming it would close a
  package cycle; it needs the type moved out of `monster` (the monster lane's files), and a character's type from its
  species. A save spell's added target for each higher slot (`addTargets`) stays in R2 (the lead, 2026-12-19).
- Queued for R3b (the lead, 2026-12-19: everything is finished, so these have a slice, not only a debt): a failure's
  `modifier` (Bane and some 30 more), a condition picked as an option (Blindness/Deafness), Sleep's `edges` (who saves
  otherwise, #290), and `creatureTypes` targeting once its type is out of `monster`. No shipped cast reaches them.
- Parity (`SmartPlayParityTest`): unchanged, Story 132, Normal 130, Hard 128; none gained or lost. `bot-181` (all three)
  now plays both Dissonant Whispers casts of its first fight as recorded (the first drops its goblin, the second is
  saved for half) and still parts, first where the old paladin player is asked its turn again after Bless (its Lay On
  Hands as a Bonus Action, R7), then where the old companion casts Command again at the goblin it had commanded and
  Kotlin's shoots (Command's price, D30l2's deliberate difference). `bot-192` parts at the rearguard's first round,
  before any Dissonant Whispers, where the old rogue companion takes the Dodge and Kotlin's shoots the chief (the
  judge's threat, the row with `bot-144`). `bot-31` draws a new character (the parity driver). No recorded run's target
  fled. `DndBlackBoxPartsTest`: no pin moved. Defeats, `dndBot --check` (500 runs, `RE_ROLL_ROOTS=plugins`): goblin
  ambush Story 0.0%, Normal 0.8%, Hard 3.8%, haunted house 0.0% at each, no failures, inside the bands.
- Saves: no new event kind (`BudgetSpent`, `Moved` and `EffectAdded` were there); one new step kind, `fleeFrom`, from
  the second fix round; the first golden is unchanged.
- Tests: `DissonantWhispersCastTest` (8), `DissonantWhispersFleeTest` (14), `DissonantWhispersOpportunityTest` (4),
  `DissonantWhispersAreaFleeTest` (1), `InflictWoundsCastTest` (3),
  `SaveSpellWorthTest` (14), `HoldTest` (7), `WhispersReadTest` (3), `SpellAfflictionReadTest` (a hold plays; three
  ways a hold is not, and a shake without damage, told), `SpellSaveReadTest` (all the damage on a success told, where
  half was), `ShippedSpellsTest` (Dissonant Whispers and Inflict Wounds as read), `ShippedSpellListsTest`,
  `SpellCensusTest`; Thunderwave's test of half at one foe told is gone. Mutation
  (`<scratchpad>/r3/mutate.py`, `mutants.out`): a control and 30 mutants, each alone, kills counted by these classes
  and the Thunderwave, Vicious Mockery, Hideous Laughter and Entangle tests; the control survived and 29 were killed,
  three of the reader's after the rows for a hold ended otherwise were added. One survives, explained: reading
  Entangle's break-free shape as "no save on damage written" rather than "none played" differs only for an escape beside
  a save on damage told for want of Advantage, which no content writes; that line is D30r's, unchanged here.
  The flight as the target's own move (the validator's FIX): `<scratchpad>/r3fix/mutate.py`, `mutants.out`, a
  control and 29 mutants, each alone, against the four Dissonant Whispers classes and the Thunderwave, Innate
  Sorcery, Rage, movement, Prone, Entangle and grapple tests; the control survived and 28 were killed (the Slowed
  speed by `DissonantWhispersFleeTest`, the safest route and the attack's order by `DissonantWhispersOpportunityTest`,
  an area's flight by `DissonantWhispersAreaFleeTest`), three after the corridor, drag and fallen-fighter tests were
  added. One survives, equivalent: giving `squaresToMove` the turn's feet left instead of the full speed, since a
  creature's moved feet and Dash end with its own turn and the flight comes on another's.
- Second fix round (the validator's): (1) Disengage counts only on the mover's own turn (glossary, Disengage: "for
  the rest of the current turn"). The mark still lasts until the mover's next turn (`UntilCastersNextTurn`, which
  offering Disengage reads), but `provoked` (`OpportunityAttacks.kt`, the one read of it for Opportunity Attacks, under
  both walking and running from the fight) ignores it while `combat.current` is another creature, so a goblin that took
  Nimble Escape on its turn and flees Dissonant Whispers on the wizard's provokes. The flight is the only move made off
  the mover's turn that can provoke, and the old game's push provokes nothing, so no recorded run and no parity seed
  moves; it is part of the flight's deliberate difference above. (2) Each flight is chosen when it runs: a failed save
  leaves a new step, `DndFrame.FleeFrom(actor, from)` (saved as `fleeFrom`, added to every-dnd-kind after `usedUp`,
  additions only), which plans the square and its Opportunity Attacks on the state as it then is (`fledFrom`). An area
  spell's flights run after all its saves in the Initiative order, each after the attacks and move of the one before,
  so two goblins no longer end on one square. One cast at one foe runs the same events in the same order as before.
  Tests: `DissonantWhispersOpportunityTest` (a disengaged goblin fleeing on the wizard's turn provokes) and
  `DissonantWhispersAreaFleeTest` (a corridor a square wide: the goblin on 0,5 passes the one on 0,4 to 0,0, which then
  stops on 0,1). Mutation (`<scratchpad>/r3fix2/mutate.py`, `mutants.out`): a control and 39 mutants, each alone, the
  earlier round's 28 that still apply and 11 new (the Disengage gate four ways, the frame's fields swapped, read from
  the fleeing creature, not run, flights planned at save time, run last first, and the saved and read fields swapped),
  against the Dissonant Whispers, Opportunity Attack, tactic, Cunning Action, movement, Prone, Entangle, grapple and
  save tests; the control survived and 38 were killed (the Disengage gate by `DissonantWhispersOpportunityTest`,
  `OpportunityAttackTest`, `OpportunityAttackerTest`, `MarksAmongOtherEffectsTest` and `OpportunityAttackPlayedTest`;
  planning at save time and the order by the corridor test; the records by `DndSavedAsJsonTest`). The one survivor is
  the earlier round's equivalent one, the turn's feet left.

R4, Chromatic Orb (as built, 2026-12-20). Pays D30p's owed Chromatic Orb (the lost `bot-7`). Oracles in
`<scratchpad>/r4/`: `census.ts` (`census-{story,normal,hard}.out`: every orb the old smart runs cast, 200 runs from
`bot-0`: 4, 3 and 4 casts, all by wizard companions at level 1 with a level 1 slot, every one acid, one leap at Normal
(`bot-187`) and two at Hard (`bot-7`, the second refused by the slot)), `oracle.ts` (`.out`: offers, casts, leaps and
their targets, a critical, a level 2 slot, the type picked), `oracle-worth.ts` (`.out`: the judge's worths and picks).
- Model: `Spell.Resolution.Attack` gains `types` (the damage types its caster picks from, in the order written) and
  `leap` (`Leap(feet)`, as often as the slot's level; only a levelled spell's single attack leaps).
- Reader: a spell attack's damage reads `types` (`ATTACK_DAMAGE`; a type written twice is told) and its `leap` with
  `max: slotLevel`; a leap with no limit (xanathars-guide:spell/chaos-bolt's) is told whole, and a cantrip's or a beam spell's leap is told.
  The shared `DICE_DAMAGE` still tells `types` for saves and stat blocks. Sorcerous Burst stays unplayed (`explode`).
- Type: a hit deals the type its target takes the most from (`DamageResponse.mostTakenOf`): vulnerable, then
  undefended, then resisted (Resistance counted first where both are written), then immune or absorbed, the first
  written of equals; nobody is asked, as in the old game. A leap picks afresh for its own target, as the old game does.
- Leap: the first damage's dice note their faces (all six on a Critical Hit); two or more alike push `DndFrame.Leap`
  after the hit's Concentration and mastery steps and before the look at the fight. It picks, as the leap runs, the
  foe nearest the creature hit (whose square stays when it drops) within the leap's feet, of equals the one with the
  fewest Hit Points, then the first in the Initiative order, never one this casting struck, and stops once it has
  leapt as often as the slot's level. The leap is an attack roll with the same slot, carrying whom it struck (`leapt`
  on `AttackRoll`, `ApplyHit`, `Reroll` and `MissedAttack`).
- Judge: the orb is weighed as a spell attack of its dice at the slot; the leap is worth nothing, as the old judge
  weighs it. `likelyDamage` and a miss's half count the type the hit would deal (`typedAgainst`).
- Deliberate differences (the owner's standing rule; expected values from the rule text): the old judge weighs the
  written type (Acid) whatever the target, so an orb at a creature immune to Acid is worth nothing there; here it is
  weighed at the type it deals (`ChromaticOrbTypeTest`). The old leap goes to any enemy in the fight, one unseen or
  one that has the caster Charmed among them; here it goes only to a foe the caster may target (`foesOf`, N1). The old
  reroll of a missed leap forgets whom the orb struck, so it can leap again and back; here Heroic Inspiration's reroll
  keeps them ("a creature can be targeted only once by each casting"). No census cast reaches any of the three.
- Queued (the lead, 2026-12-20: a small slice right after R2): the player choosing the type and the leap's target, a
  decision the player answers, as the spell says "of your choice"; companions and monsters keep the automatic pick
  (the old game picks both, and every census cast is a companion's).
- Owed: a leap with no limit (xanathars-guide:spell/chaos-bolt, with its `rolledTypes`), and `types` on save spells and stat blocks.
- Saves: one new step kind, `leap`; `leapt` on `attackRoll`, `applyHit`, `reroll` and `missedAttack`, written only
  where the attack struck someone before, so earlier saves read as they did. Every-kind samples added (additions only);
  the first golden is unchanged.
- Parity (`SmartPlayParityTest`, re-pinned): Story 132 to 133, Normal 130 to 131, Hard 128 to 129, all `bot-7`: the
  wizard companion casts the orb in round 2 as recorded, at Hard dropping the goblin, leaping from its square to the
  chief with a Critical Hit, and stopping at the slot's one leap. None lost.
  `DndBlackBoxPartsTest`: no pin moved. Defeats, `dndBot --smart --check` (500 runs, `RE_ROLL_ROOTS=plugins`): goblin
  ambush Story 0.0%, Normal 0.8%, Hard 3.6% (3.8% at R3), haunted house 0.0% at each, no failures, inside the bands.
- Census (`SpellCensusTest`): 22 whole, 17 in part, 300 not played before; 23, 17 and 299 after (Chromatic Orb whole).
  Check-pack: 4259 pieces not played before, 4255 after (the orb's `types`, `leap` and `addDice`, and Sorcerous Burst's
  `types`), 0 issues.
- Tests: `ChromaticOrbCastTest` (10), `ChromaticOrbLeapTest` (10), `ChromaticOrbTypeTest` (4), `ChromaticOrbWorthTest`
  (7), `DamagePickedTest` (2), `SpellAttackReadTest` (a row replaced, one added, 3 tests more), `ShippedSpellsTest` (the orb as read),
  `SpellCensusTest`, the every-kind samples; `RecordedHeroBuiltTest`'s story-only spells lose Chromatic Orb. Mutation (`<scratchpad>/r4/mutate.py`, `mutants.out`): a control and 41
  mutants, each alone, kills counted by these classes and the Guiding Bolt, Acid Arrow, Inspiration and save tests;
  the control survived and 40 were killed. One survives, equivalent: running the leap after the look at the fight,
  which ends a fight only with no foe standing, when no leap has a target.

R2, what a higher slot adds (as built, 2026-12-20). Oracles in `<scratchpad>/r2/`: `census.ts`
(`census-{story,normal,hard}.out`, `census-hh-*.out`: every spell the old smart runs cast with a higher slot, 200 runs
from `bot-0`: none in the goblin ambush, and the haunted house casts no spell), `oracle.ts` (`.out`: offers, picks,
casts and worths for Hideous Laughter and Command at two goblins, Scorching Ray's fourth ray, Aid from a level 3
slot), `oracle-prone.ts` (a pick among goblins worth unequal, a pick with none left to pick) and `oracle-aid.ts`
(Aid's worths, the wizard's later levels gaining 4 Hit Points as the Kotlin build does).
- Already played before this slice, and unchanged: dice a higher slot adds to a spell attack, a save's damage and
  healing, and a cantrip's dice and beams by its caster's level. The 39 `addDice` and 3 `cantrip.perTier` steps still
  told all sit on spells that do not play, whose untaken steps are told by design (`Steps.tellUntaken`).
- Model: `Spell.Resolution.Save.moreTargets` (a save at one foe strikes one more creature for each higher slot
  level; an area's catches whom it catches), `Attack.upcastBeams` (a levelled spell's darts grow, as Scorching Ray's
  rays) and `Automatic.Toughness.upcast` (Aid's 5 more Hit Points, maximum and current, for each level). Each makes
  the spell upcast, so its higher slots are offered.
- Reader: `addTargets` is taken by a save at one foe and by a spell attack's darts; a step of `addBonus` alone
  (`Step.AddBonus`) by a toughness gift, one with `every`, `max`, `at`, `initial` or `hitDice` told.
- Play: a save at more than one foe is offered as `Aim.Choose` from the slot that gives them, picked one by one
  (`targetsToPick`, `Actor.picked`), and each picked saves in the order picked, Command asking each failure's command
  after all have saved, as at one foe. The rules pick as for a gift's creatures: the foe with the fewest Hit Points,
  then the first in the Initiative order, never one the spell holds. Rays are rolled for the slot spent
  (`routineOf(…, slot)`). The judge weighs a save picked one by one as the foes it would pick worth most, each what
  the save at it alone is worth, less the slot's price (`saveWorthOn`), nothing weighed where the caster would pick no
  one, as for a gift; a gift picked one by one now counts its slot's levels (`spread`), so Aid's added points count.
- Deliberate difference: with every foe in reach held by the spell already, the old judge weighs choosing targets
  (0.69 for Hideous Laughter) though its policy would pick no one; here, as for gifts, it is not weighed.
- Command picked one by one is not tested against the oracle's worth: a pick is worth twice the one-goblin worth in
  both (3.637 = 2 x 1.818 there, 0.716 = 2 x 0.358 here), and the one-goblin worth differs by D30l2's deliberate price
  of a command (the old judge's about six times its worth). Hideous Laughter's pick matches the oracle to the digit.
- Queued with between-fight effects (effects and Concentration outlasting a fight; the lead, 2026-12-20): Hex's and
  Hunter's Mark's longer hours from a higher slot (`durations`), still told. Every effect and Concentration ends with
  the fight here, and an hour is 600 rounds, so reading it now would change nothing in play.
- Owed: Hold Person's added Humanoid waits on R3b's `creatureTypes`. `upcast-scaling` (#287) is a new data field waiting on
  the owner.
- Queued (the lead, 2026-12-20: the "player chooses" spell slice right after this, with Chromatic Orb's choice):
  Scorching Ray's rays spread across several targets (the old game offers them chosen one by one or at the weakest;
  here all go at one, as before).
- Census (`SpellCensusTest`): 23 whole, 17 in part, 299 not played before; 27, 13 and 299 after (Hideous Laughter,
  Hold Monster, Aid and Scorching Ray whole; Command keeps its told commands). Check-pack: 4255 pieces not played
  before, 4249 after, 0 issues (the five spells' steps, and Magic Weapon's bonus now told at its `at` alone).
- Parity (`SmartPlayParityTest`): unchanged, Story 133, Normal 131, Hard 129; no recorded run casts with a higher
  slot. `DndBlackBoxPartsTest`: no pin moved. Defeats, `dndBot --smart --check` (500 runs, `RE_ROLL_ROOTS=plugins`):
  goblin ambush Story 0.0%, Normal 0.8%, Hard 3.6%, haunted house 0.0% at each, no failures, inside the bands.
- Saves: no new kind; the frames and questions that carry a slot or the creatures picked already held them.
- Tests: `SaveAtMoreFoesTest` (10), `SaveAtMoreFoesWorthTest` (6), `ScorchingRayUpcastTest` (6), `AidUpcastTest` (6),
  `SpellUpcastReadTest` (5), `SpellsTest` (Aid, Scorching Ray, Hold Monster), `ShippedSpellsTest` (Hideous Laughter
  and Command take their targets), `SpellStepsTest` (a bonus alone told where nothing takes it), `SpellCensusTest`.
  Mutation (`<scratchpad>/r2/mutate.py`, `mutants.out`, `mutants-2.out`): a control and 30 mutants, each alone; the
  control survived and 28 were killed, five after tests added for them (the rays and Aid offered from a higher slot,
  a pick with none to pick, a pick among foes worth unequal, a bonus added every so often). Two survive, equivalent: a
  save's worth on a foe is below nothing only where the foe absorbs its damage, and no save at several foes deals
  damage in shipped content; and a step adds dice or targets, never both, so a save that adds targets weighs the same
  at every level.

#261 N1, who a creature may target, as one specification (as built, 2026-12-12). `system/Foes.kt`: `knownFoeOf(side)`
(on the other side, still standing, one the side knows of) and `foeOf(actor)` (a known foe that doesn't have the actor
Charmed), with `knownFoes` and `foesOf` for them in the Initiative order, and `Actor.charmedBy`. Attacking, spells'
foes, the attack roll's retarget, both dart aims, off-hand attacks, Grapple and Shove, Cleave and a party member's
approach read `foeOf`; Opportunity Attacks read `charmedBy` the other way round (the foe making one, charmed by the
mover). Threat, the judge, the pressure, outlasting, Help, Study, the turn's Dash and Dodge, stepping toward and the
monsters' move order read `knownFoeOf`, unchanged. Left as they are on purpose: areas catch foes seen or not
(`Areas.kt`), Hide, searching and the search step are about every foe, the fight's end counts everyone, and the ranged
attack's crowded check (and `LikelyEdge`'s) is N2's.
- Deliberate differences (the old engine has each gap, so no oracle value): the Charmed can't attack the charmer or
  target it with damaging or magical effects (SRD 5.2 Charmed), so none of these goes to the charmer now: an off-hand
  attack, a Grapple or Shove (each an Unarmed Strike, an attack), Cleave's attack, an Opportunity Attack, the attack
  roll's retarget once its target is down, and a dart's retarget once its target is down. In fog, the attack roll's
  retarget and both dart aims go only to a foe the party knows of (Magic Missile strikes creatures the caster can see).
  A party member no longer walks up to attack a charmer it can't attack. `AttackTargetsTest`'s charmed fighter loses
  its Grapple and Shove at the charmer.
- Not changed: the attack roll's retarget still ignores the action's reach and cover, as before and as the old engine.
- SmartPlayParityTest's pins are unchanged (no shipped fight charms or retargets in fog on those seeds).
- Tests: added to `AttackRollTargetTest` (2), `MagicMissileCastTest` (3), `CleaveTest`, `OffHandOfferTest`,
  `OpportunityAttackTest` (2), `PartyMoveTest`; `AttackTargetsTest` changed. Mutation (`<scratchpad>/n1/mutate.py`):
  35 and a control against those classes and the existing ones that cover the refactored callers (fog, judge, policy,
  help, study, threat, dodge, monster move, spell offers), all killed; the control survived.

**N3 (#261, pattern audit): what a spell resolves to, as a sealed type.** A spell landing without a roll
(`Spell.Resolution.Automatic`) is now sealed: `Darts` (`Targets.Darts`, their `Damage`, always at foes) or `Gives`
(a side, `Targets.Creatures` and one `Gift`). `Gift` is sealed too: `Bonuses` (new, at least one), `Healing`, `Ward`
(its three kinds), `Toughness`, `Cure` and `Mark`, each saying whether it `lingers` while its caster concentrates, which
the spell's own Concentration check and the YAML reader's both read. The six nullable fields, the `damage` beside them
and the `init` requiring exactly one are gone, and with them the tests of combinations that can no longer be written.
A spell attack's damage is on `Resolution.Attack` (`damageAt(tier)`, `damageWith(levelsAbove)`,
`laterDamageWith(levelsAbove)`) and a failed save's on `Save.OnFail.Damages` (`damageAt(tier)`); `Spell` no longer has
members that throw for the wrong kind. `saveDamageOf` takes the `Damages`; hitting, missing and the judge's worth of an
upcast spell attack read it through `spellAttackDamage`, which picks the attack out of the spell the action casts
(`as?`, refused with a message otherwise), as the dart's strike picks `Darts` out of its spell: a slot is set on an
attack only for a levelled spell attack, and a dart's frame only comes from a spell of darts, so neither refusal is
reached.
Every reader (casting, the dart, picking targets, the judge's worth and spread, threat, the party's healing check, the
Reaction's ward, an invocation's cantrip prerequisite, the small print, the YAML reader) is an exhaustive `when` over
the new types or reads a member. No save format changes: `Spell.Targets` and the stored aims are untouched.
- No behaviour changed. The readers that seemed to disagree (casting took the first gift set, the judge added them all,
  the party policy read two) could only ever see one gift, since the old `init` refused any other spell, so first,
  sum and either-of agree on every spell that could be built; the judge's sum added exact zeros (`hurtWorth` of 0 is
  0.0) to the one term, so its doubles are unchanged. Nothing to compare with the old engine, which has no such split;
  the replay, black-box and oracle tests stay green and no dice are drawn in another order.
- Tests: two rows in `InvocationOfferTest` for the invocation prerequisite, a cantrip of darts (meets a damage cantrip,
  not an attack one) and a cantrip giving a cure (meets neither), on made-up cantrips since no SRD cantrip is either;
  their expected values were read from the old engine's prerequisite filter (a cantrip's `resolution.damage` not
  empty, and `kind: attack` for an attack cantrip), not run, as it sits inside the level-up's option list.
  `SpellRowsTest` (dnd-view): Magic Missile's sheet row says `1d4+1 force` and Shield's nothing, as the recorded
  `sheet-in-a-fight` view does. `SpellAutomaticTest`: bonuses of none cannot be built, and darts adding none keep
  their count two levels up. Fourteen tests of combinations the types now refuse, and of the members that threw, were
  removed.
- Mutation (`n3/mutate.py`, `mutants.out`): 59 and a control. A refactor has no test classes of its own, so each was
  run against its whole module's tests (the D&D module's, or the adapter's for the two adapters), on purpose. All
  killed but one: Threat counting 1.0 for a spell that only gives is masked by `maxOf` with every creature's best
  attack, which is always more (50.0 is killed). Darts growing by one a level survived until the row for darts adding
  none, the invocation mutants until the two prerequisite rows, and the small print's darts summary emptied until
  `SpellRowsTest` (the recorded views in `reroll-app/headless` kill it too).

#261 N2, one rule exact and estimated together (as built, 2026-12-12). `system/EdgeRule.kt`: each rule that gives an
attack roll Advantage or Disadvantage is one entry with `exact` (the roll as it is made) and `estimate` (as the judge
weighs it before anyone moves), the estimate the exact unless the entry says otherwise, over an `EdgeRule.Roll` (the
state, the attacker, the target, the action, the rulebook). `attackRoll` reads `EdgeRule.exact` and `likelyEdge`
`EdgeRule.estimate`; the exact edge is the one it was in every state, so no draw moves. `Condition.opensToAttacks`
(Paralyzed, Petrified, Restrained, Stunned, Unconscious) and `Condition.hampersAttacks` (Poisoned, Prone, Restrained),
read through `Actor.isOpenToAttacks` and `Actor.isHamperedInAttacks`, replace the two pairs of lists; Frightened and
Blinded stay out of them, as each depends on what the creature sees. `Foes.kt` gains `standingFoeOf(side)` (on the other
side and standing, known of or not), which `knownFoeOf` builds on and the exact crowded check reads. `SavageDamage`
holds Savage Attacker's turn mark, when it strikes, and its exact roll (the higher of two, drawn in the same order).
- Deliberate differences (the old engine's judge has each gap; the oracle gives the roll's own edge and the value the
  judge gives that edge from another rule): the judge's estimate now gives Disadvantage to a shot past the weapon's
  normal range (a stat block's single range has none), and Disadvantage from Frightened only while the attacker sees
  what it fears, as the roll does (no longer for a fear that is dead, without a square, or behind Total Cover).
- Kept on purpose, estimate apart from exact: light (the judge leaves out who can see whose square, as positions will
  change), a Prone target (a melee attack reaching 5 feet is taken to step beside it), and the crowded check, which
  counts only foes the side knows of (in fog the party doesn't count an unseen foe beside its archer; the roll does).
- Not a gap in play: the roll used to give Advantage at a creature at 0 Hit Points as Unconscious, the estimate only at
  the condition. No roll goes at one (it passes it over for another foe), and no estimate is asked of one (threat,
  the attack options and the approach weigh only standing foes), so both now read the condition; only the roll's
  Critical Hit from within 5 feet still counts 0 Hit Points.
- Attacks without the ability modifier (off-hand, Cleave) keep an exact-only rule: the judge never weighs one (an
  off-hand attack is worth nothing to it and Cleave rides on a hit), so an estimate would have no reader.
- The estimate's Critical Hits were a twentieth more for any attack, while a hit from within 5 feet on a Paralyzed or
  Unconscious target is always one on the roll; the owner called it a bug, closed below with Savage Attacker.
- SmartPlayParityTest's pins are unchanged (119/118/117); `dndBot --check` is the same before and after (goblin-ambush
  story 0.0%, normal 0.6%, hard 3.2%; haunted-house 0.0% at each).
- Tests: `LikelyEdgeTest` (4), added to `ThreatAttackerEdgeTest` (2) and `AttackRollRangeTest` (1). Mutation
  (`<scratchpad>/n2/mutate.py`): 66 and a control against those classes and the ones over the rules moved (attack roll
  conditions, range, target, hit, cover, darkness, help, dodge, fear, Innate Sorcery, threat, fog judge, hit damage and
  parts, sneak attack, mastery hit, grapple, rogue policy): 64 killed, the control survived; 2 equivalent survivors,
  `isOpenToAttacks` also counting 0 Hit Points (no roll or estimate is asked of such a target) and Savage Attacker's
  exact taking the second roll first (the same higher of the two, drawn in the same order).

**#261 item 1: one D&D content format (as built, 2026-12-12).** The owner chose the format the content already
writes (Option A): no YAML, TypeScript or books file changes, and the readers converge on it. The schema, as the
readers now hold it:
- *Duration*, one grammar (`LastsFile.kt`, `LASTS`): `instantaneous`, `{ concentration: true, minutes }`,
  `{ until: <moment> }` (`yourNextTurnStart`, `yourNextTurnEnd`, `itsNextTurnStart`, `itsNextTurnEnd`, `turnEnd`, `rest`,
  `longRest`), `{ minutes }` or `{ text }`. `Lasts.Minutes` now carries its minutes, and whole minutes of a fight are
  `wholeMinutes` in the same file. A spell, what it leaves, a command and an activation's `modifier` effect all read
  it; the effect's own `DURATION` and `MINUTES` are gone. The effect plays whole minutes (at least 1) and `turnEnd` as
  before, and tells any other piece where it is written (`tellDuration`): `duration.concentration`, `duration.until`
  (by its moment), `duration.minutes`, `duration.text`, or `duration` for an instant one.
- *An added amount* is a formula (`{ base, add, min }`, `FORMULA`) everywhere; an amount that rolls no dice is
  `{ bonus: <formula> }`, read once (`FLAT_AMOUNT`, `AmountFile.kt`) by a lasting `bonus` or `damageBonus` change and a
  passive check bonus (the passive's own `CHECK_BONUS` is gone). The whole number of a flat amount, or one term alone,
  stays `AmountShapes`.
- *A `bonus` modifier* (`to`, `amount`) has its other keys and options in `KnownKeys.bonusModifier` (`skill`, `tool`,
  `ability`, `modes`, `armor`) and `bonusModifierWhenTrue` (`once`, `subtract`, `melee`, `ranged`, `weapon`,
  `concentration`), read by a spell's gift, an activation's lasting change and a passive, each leaving out what it
  reads itself (a passive its `skill` and `armor`). What each plays of `to` stays its own.
- *An item's +N* is a whole number of at least 1 (`PLUS_N`, `EquipmentFile.kt`): a shield's `bonus` and a magic item's
  `bonuses[].amount`. It keeps its own keys, a different meaning from a modifier's bonus, as #261 allows.
- *Extra damage* tells its keys in one order, `KnownKeys.extraDamageRolled` (`diceCount`, `dieSize`, `bonus`) then
  `KnownKeys.extraDamage` (`with`, `type`, `types`, then when and against whom), for a feature's and a stat block's
  alike; a stat block's `oncePerTurn` comes last.
- By owner decision, `acAgainstHit.bonus` (a number or a formula) and `thrownDamage.bonus` (a number) stay as the
  content writes them: the Kotlin rules read neither (both kinds are told as not played), and making them formulas
  would mean editing the TypeScript schemas, readers and importer and 24 book files. Shipped `plugins/` and the books
  need no migration: every duration and every added amount they write already fits the grammar above.
- No play change. What the shipped SRD and both shipped adventures read (every entry, field by field, and every piece
  told, in order) was dumped before and after the change and is byte-identical (a scratch reflection dump, not
  committed). The first golden save and SmartPlayParityTest (119/118/117) are unchanged.
- Deliberate differences, all on content the TypeScript schema refuses or none ships: an effect's duration of minutes
  that are not whole, or under 1, was refused and is now told at its minutes, as a spell's is; one written as other
  words than `instantaneous`, or as a list or a number, was told and is now refused, as everywhere else; words
  (`{ text }`) were told twice (at `text` and at the duration) and are told once. A lasting spell save DC bonus with
  `armor` or `concentration` was refused and is now told; a passive bonus's `weapon` is an option, as the other
  readers read it, so `weapon: false` is no longer told and a value that is not true or false is refused.
- Order: within one lasting effect the duration is told before the modifier's own pieces, as before. On the turn's
  path the duration is now read (`LASTS`) before the modifier, so where both are refused the duration's flaw is listed
  first; tells are unaffected, since that path tells its duration only after reading the modifier.
- Tests: `EffectDurationsTest` (5), `ItemPlusTest` (4), and in `SharedKeysToldTest` the keys of a lasting bonus, a
  passive bonus, a spell's bonus and a feature's extra damage, an amount with no bonus refused by both its readers, the passive's own `skill` and `armor`, and the two
  fixed-order tests of extra damage; its stat block extra damage row now lists every key. Mutation
  (`<scratchpad>/d261/mutate.py`, `mutants.txt`): 34 and a control (M0, no change), against these three test
  classes, on the code as committed: all 34 killed, the control survived. A first pass found one equivalent mutant,
  a turn's modifier played whatever its duration (any other duration is already told, so it never plays), and that
  guard was taken out.

**#261 item 2: a system's policy as a template method (as built, 2026-12-12).** `GameSystem.policy` is final, like
`resolveCheck`: it asks the protected `decidePolicy` and refuses an answer that is none of the decision's options
(`accepts`, so text the decision would take from the player is refused too), with the message the run's turn gave
before ("Policy chose unknown option ..."). The run's turn (`run/turn/Policy.kt`) now calls `policy` and no longer
checks for itself; d6's and D&D's overrides inherit `protected`; D&D's `tactical` and every test that asked a system's
policy call `policy`. No play change: the check only moved.
- `GameSystem.tactical` (open, null default) has no such guard. A suggestion that is none of the options is not played
  by itself (the player still answers through the decision, which refuses it), so it is not wrapped here; D&D's
  `tactical` is guarded now because it answers through `policy`. Wrapping `tactical` the same way is the owner's call.
- Tests: `GameSystemTest` "a policy answers with one of the options of the decision it is asked" (the coin fixture now
  answers with its count of faces: accepted by one decision, refused by another and by one that takes typed text);
  `PolicyRefusedTest` unchanged. Mutation (`<scratchpad>/mut261/run.py`): 13 and a control, against `GameSystemTest`,
  `PolicyRefusedTest` and `TacticalTest`: 12 killed, the control survived. One survivor: D&D's `tactical` answering
  the decision's first option instead of its policy, since `TacticalTest`'s tactical answers are each a first option.
  It is owed to the D&D tactics tests, not to this item.

#261 N2, Savage Attacker and certain Critical Hits in the estimate (as built, 2026-12-12; the owner called both gaps
bugs). `SavageDamage.estimate`
is what the higher of two rolls of a weapon's first damage comes to on average (its bonus, and
`DiceExpression.higherOfTwoAverage` over the dice's every total), and `likelyDamage` counts it for the first damage of a
weapon attack by a creature with Savage Attacker that hasn't used it this turn, as the roll keeps it. A character's
routine repeats only a spell's beams, which Savage Attacker never rolls, so it counts once a routine.
- Deliberate difference (the old judge counts one roll): every SRD fighter pregen has Savage Attacker, so its threat
  is 47/40 of what it was with a weapon whose damage is 1d8+3 (8.8125 for 7.5 on average, which the TypeScript's own hit
  over every pair of faces gives; a 1d6+1 shortbow 5.47 for 4.5; 2d6 8.37 for 7). Pins moved to the Kotlin values,
  each family checked by hand against those averages and the hit chances: the fighter's threat (0.55 x 8.8125 x 1.05 =
  5.0892), with Advantage (0.7975), Disadvantage (0.3025), two levels of Exhaustion (0.35), vulnerable (double),
  petrified (half, rounded down, with Advantage), and the shares weighed from it (every fighter fight's share 47/40 of
  what it was: Normal's 0.6 to 0.705, 0.48 to 0.564, 0.75 to 0.88125, 0.12 to 0.141). In ThreatDamageTest, the WeighedShare,
  ShareReweighed, FightStart and ReplayShare tests, the Party* policy tests, Rage, Fog judge and the Threat* tests;
  in the view's ShownFightTest the fighter ends its hard rearguard on 2 Hit Points, not 3, at the higher share.
- What it changes in play: a fighter at a goblin resisting or immune to slashing now likes its shortbow best, no longer
  its Unarmed Strike (the "last of its actions" row of ThreatDamageTest now has a fighter carrying only its longsword); Lesser Restoration on a deafened
  fighter is now worth a little more than its slot; a companion with a goblin on 3 Hit Points 35 feet off now stays to
  shoot it, its shortbow likely enough to finish it (PartyMoveTest's three hurt-goblin rows now put it on 4, where the
  old engine and this one both walk up to it, and a new row keeps the 3); ShareReweighedTest's "just above" row starts
  at 0.1129 above the new 0.1128. Fighter fights start at a higher share of the party's damage, as the party is weighed
  stronger.
- The replays (`ShippedFightReplays`, the policy and party replays, `LoadedFightReplayTest`) now play on from the share
  each was recorded at rather than the one the fight is weighed at today, so their logs stay the old engine's; the share
  each fight begins at is `ReplayShareTest`'s and `FightStartTest`'s.
- SmartPlayParityTest's pins are unchanged (119/118/117), and so is DndBlackBoxPartsTest. `dndBot --check` and
  `dndBot --smart --check`, before and after: goblin-ambush story 0.0% and normal 0.6% both times, hard 3.2% before,
  3.0% with Savage Attacker and 3.2% again with the certain Critical Hits; haunted-house 0.0% at each.
- Certain Critical Hits: `CertainCritical` holds the rule that a hit from within 5 feet on a Paralyzed or Unconscious
  target is a Critical Hit, `exact` for the roll (unchanged) and `estimate` for the judge, which takes a melee attack
  reaching 5 feet to step beside it, as for Prone. Where it holds, `likelyDamage` counts every die twice over (the
  weapon's, Savage Attacker's higher of two rolls of the doubled dice, a stat block's Advantage dice, Sneak Attack's,
  each mark's), never the bonus, and no twentieth more. Deliberate difference (the old judge counts a twentieth more
  for any attack): the fighter at a paralyzed or unconscious goblin far off is likely to deal 11.0419 a round, not
  7.3794 (0.7975 x 13.8457, the TypeScript's own critical hit with Savage Attacker over every four faces of 2d8); a
  goblin archer beside a paralyzed fighter 7.14, not 4.284 (its critical hit with Advantage 14 for 8 on average, over
  every face); from far off it stays 4.284; the rogue beside a paralyzed goblin 14.6516 (0.7975 x 18.3719, its
  critical with Savage Attacker and Sneak Attack); a goblin beside the paralyzed fighter it marked 10.71 (its critical
  with its Advantage die and the mark, 21 for 11.5). Pins moved: those two of ThreatTargetEdgeTest, PartyClericSpellsTest's
  paralyzed player, PartySleepTest's unconscious goblin. This part came as its own commit after the Savage one.
  Mutation (`<scratchpad>/n2/mutate.py`, 75 to 87): 13 and a control, 12 killed; the survivor, the roll's own certain
  Critical Hit asking whether a melee attack reaching 5 feet would step beside, is the same in play, as such an attack
  is made only from beside its target.
- Tests: `HigherOfTwoRollsTest` (2), added to `ThreatDamageTest` (used this turn), `PartyMoveTest` (stays at 3 Hit
  Points) and `ThreatTargetEdgeTest` (the archer far off and beside, the rogue's sneak attack, the goblin's mark). Mutation (`<scratchpad>/n2/mutate.py`, 67 to 74): 8 and a control, 7 killed; the survivor, Savage Attacker's
  estimate on every damage part rather than the first, behaves the same on every weapon a character can wield: none deals a second part.

#261 N2, Savage Attacker skips the Unarmed Strike (as built, 2026-12-12, from the validator's findings on the Savage
commit). `SavageDamage.strikes` leaves out the Unarmed Strike, which is no weapon (SRD 5.2 Savage Attacker: "when you
hit a target with a weapon"), for the roll and the estimate alike.
- Deliberate difference (the old engine spends Savage Attacker on an Unarmed Strike, as the oracle shows, so a fighter
  that punches and then, after Action Surge, hits with its longsword rolls the longsword once): the Unarmed Strike
  leaves it unspent, and the longsword after it keeps the higher of two rolls. `HitDamageTest`'s unarmed row and
  `SneakAttackWeaponsTest`'s rogue's unarmed row no longer spend it.
- Tests: added to `HitDamageTest` (the punch, then the longsword) and `ThreatDamageTest` (a fighter carrying only its
  longsword is best with its Unarmed Strike, the last of its actions, at a goblin immune to slashing, which restores
  that row). Mutation: leaving the Unarmed Strike to Savage Attacker, and dropping the last action from the threat's
  choice (which the new ThreatDamageTest row kills, among others), both killed.

**#261 N4: answer ids made only by their owner (as built, 2026-12-12).** Each answer id built outside the decision
that takes it now comes from that decision's factory, and the strings are unchanged, so saved answers still replay.
`GearChoice`'s companion makes `equipping`, `stowing`, `attuning` and `unattuning` (its changes' options use them, and
the sheet's attune and end-attunement buttons in `dnd-view/sheet/EquipmentRows.kt` call them instead of spelling
"attune:" and "unattune:"); `ChangingGear.kt`'s `drinking` makes the between-choices drink, which the sheet's drink
button calls too. `PickTargets` makes `adding` and `takingBack` and exposes `CAST` and `BACK` (internal), and
`AimArea` exposes `BACK`, so `pickPolicy` and `aimPolicy` no longer rebuild "+", "cast" and "back". `pickPolicy`
turns back with `PickTargets.BACK` where it took the last option, which is always that one.
- Swept: the D&D plugin's other `Option.Id` literals are each made inside the decision that reads them (TurnChoice,
  SheetChange, ShopChoice, ShortRestChoice, MissedAttack, InitiativeSwap, ChooseCharacter, LevelChoice, MoveTo).
  dnd-files builds none. The view's other answers come from the decision's own options. `Names.sourceOf` parses an
  effect's source, not an answer, and belongs to N8.
- Left, by owner decision: `reroll-app/headless/DndDefeatBands.kt` keeps spelling the difficulty settings' option ids
  ("story", "normal", "hard") that `DndSystem` owns, since headless main reaches D&D only through `installed`; taking
  them from D&D is owed to the engine side. The bot (`BotCommandLine.kt`) and the blackbox
  (`reroll-adapters/input/blackbox/PlayCommandLine.kt`) keep spelling the setting id "difficulty": they name no system,
  and the flag is what the player types.
- Tests: `AnswerIdsTest` pins each factory's exact string (and `Square.option`), and that each change of gear, each
  option of picking and the drink between choices is offered with its factory's answer; `PolicyAnswersTest` pins what
  the rules' picking and aiming send (a dart, casting, turning back from either). Mutation (`<scratchpad>/n4/mutate.py`):
  30 and a control. 26 are killed by these two classes; the four on the sheet's buttons are killed by
  `AttunementRowsTest` and `DrinkRowTest`, whose expected answers spell the strings. The control survived.

#261 item 13, each source counts once for Armor Class and the spell save DC (as built, 2026-12-12). The rule, as the
lead gave it from the 2024 rules on combining effects (the rules text is not in this repository: `plugins/rules/srd52`
holds no rules glossary or chapter on it): the effects of different spells or features add together, but the same one
cast or used more than once applies only once, its most potent. `armorClass` (`Statistics.kt`) and `spellSaveDc` (`ClassSpells.kt`) now count an effect's bonus once
for each source, as `maxHp`, `damageBonus`, `rolledBonus` and `marksBy` already did, by the same means: the effects
that give the bonus, `distinctBy` their source, summed. A magic item already counted once however many copies are
carried (`itemBonus`), so two Rings of Protection add 1.
- Armor Class was a Kotlin bug alone: the oracle (`<scratchpad>/once261/oracle2.ts`, `oracle2.out`) counts two
  clerics' Shield of Faith on the fighter ally once (13, not 15) and a different source beside it in full (Shield of
  Faith and Shield, 18). `Modifier.ArmorClassBonus`'s own doc already said once a source.
- Deliberate difference (the old engine adds every spell save DC raise): Innate Sorcery on the sorcerer twice over
  gives a spell save DC of 11, where the oracle gives 12; a raise from another source still adds (12, as the oracle).
- Like the other four, the first effect of a source counts, not its most potent. What the readers can produce: an
  Armor Class raise is a spell's fixed number (`GiftFile` to `Ward.RaisedArmorClass`/`HeldArmorClass`, `Wards.kt`), so
  one source always gives the same; a spell save DC raise is a feature's formula over its user's numbers
  (`FeatureUse.kt`), so one source gives two different raises only if the user's numbers changed between two uses
  while the first still lasts (Innate Sorcery's is a flat 1). No test pins which of two different raises from one
  source counts.
- Owed, for the owner to decide (with the other four): the most potent effect of a source rather than its first.
- ~~Owed (not this item): `Judge.worthOn` still values a second caster's Shield of Faith on a creature another's already
  wards, as it does a second Bless.~~ Settled by D30q part 1.
- Tests: added to `ShieldOfFaithTest` (two clerics' wards, 13; the ally's own Shield of Faith and Shield, 18; a
  Haste-like source leaving another change before its raise, 13; that source and the cleric's ward, the same bonus held
  as long, 15; one cleric's concentration ending leaves the other's ward, 13), `InnateSorceryRollsTest` (unleashed
  twice, 11; another feature's raise too, 12) and `AttunementTest` (two rings, 13). Mutation
  (`<scratchpad>/once261/mutate.py`, `mutants-4.out`): 31 and a control, against those three classes: 30 killed, the
  control survived. From the validator's findings: counting the Armor Class once for each bonus or each duration, and
  the DC once for each source's prefix, are killed. The survivor (its label corrected after the run to "source+what": the mutant counts
  the DC once for each source and change, not each source) is the same in play for the reason above. Counting the DC
  once for each source and caster was not run: it would survive, as Innate Sorcery is only ever on its own user (the
  Armor Class's such mutant is killed by the two clerics). SmartPlayParityTest (119/118/117) and
  DndBlackBoxPartsTest are unchanged; the full check passes (Android's compile left out, this Mac has no SDK).

**#261 N8: offers carry their options (as built, 2026-12-12).** dnd-view no longer pairs a decision's options with what
they do by position, parses an effect's source, or reads a label to tell picks apart. No port field was needed: every
link reaches the view through the decision's resume or the state, both the plugin's own types, so `SystemView` and the
engine modules are untouched.
- `system/Offering.kt`: `Offering<T>(what, option)`, an option with what taking it does. `ShopChoice`
  (`Trade`: `Leave`, `Buy`, `Sell`), `ChooseCharacter` (`Way`: `OfPregen`, `Ready`, `Build`), `LevelChoice` (its
  `Pick`s), `MissedAttack` (`Answer`), `InitiativeSwap` (`Place`), `MoveTo` (`Step`), `PickTargets` (its `Offered`),
  `ShortRestChoice` (`Next`), `ChooseCommand` (its commands) and `AimArea` (`Aimed`) each give `offered`, their
  `options` are made from it, and `answered` finds the answer there. `GearChoice` exposes `done`; `MakeHero`'s and
  `GearChoice`'s changes already carried their options. Option ids, labels and order are unchanged.
- The view words each decision from `offered` (`AskedWords`, whose size check went), and `Stalls`, `Choices`, `WaysIn`
  and `Creations` read wares, ways in and picks from it, not from `drop`, `zip`, `first` and `last`.
- `ActiveEffect.Source.origin` (`Tactic`, `Mastery`, `Entry`, `Unnamed`) reads the source's name in the plugin, which
  writes it; `Names.sourceOf` names the origin. The saved name is the same string.
- `Sheet.originOwners`: who asks each origin choice (the species, or the feat), kept where `completed` makes the
  choice's key; `PickGroups` names the group by it, not by the key's prefix. It is worked out again when a save is
  loaded (`sheetOf`), so nothing new is saved. `PickGroups` folds the story-only spells by the pick
  (`Pick.LearnedSpell` of a `StorySpell`), not by the " (story only)" its card's label ends with. Origin groups never
  folded (no origin pick's card is marked) and are no longer passed through the fold.
- The plugin's own positional reads, the same pattern: the policy rerolls a miss with `MissedAttack.REROLL` and keeps
  its place with `InitiativeSwap.KEEP` (both were the first option), gives the first command offered from `offered`,
  `levelPolicy` finds its pick's option in `offered` (it indexed the options by the pick's place), and `gearPolicy`
  is done with `done` (it took the last option).
- Deliberate difference: the `aura:` and `burst:` source names and the `:lethargy` suffix are no longer read. Nothing
  in the Kotlin game writes them, and no golden save, fixture or every-kind sample holds them (grep); the test that
  named a monster's aura by its trait went. A source of that form would now be "an effect".
- Owed: `OwnLines` still words a resource pool by its name with "-", "_" and ":" turned to spaces ("uses second wind").
  Naming the feature that counts in the pool would read "uses Second Wind", a change of wording, so it is left.
- Saves: the new members are derived, records and `equals` are unchanged, and the golden saves and every-kind samples
  load and write the same bytes.
- Tests: `OfferedOptionsTest` (each resume's `what` under its option, in order), `OfferedPolicyTest` (reroll, keep the
  place, the first command), `EffectSourceOriginTest`, `OriginOwnersTest`; in the view, `OfferedDrawnTest` (a stall's
  sales and leaving, the ways in's cards and doors, a level's cards), `StoryPicksFoldedTest`, `OriginPickGroupsTest` and
  `EffectSourceTagsTest`. The four view classes also pass against the view as it was before this change, so the words
  and groups are unchanged. Mutation (`<scratchpad>/n8mut/mutate.py`, `muts.json`): 52 and two controls (both
  survived). The plugin's 26 are run against the four plugin classes with `GearPolicyTest`, `LevelPolicyTest` and
  `PickTargetsTest`, which kill the three on `gearPolicy`, `levelPolicy` and `PickTargets.answered`. The view's 26 are
  run against dnd-view's tests. 51 are killed. The survivor swaps the two halves of an unfolded group, one of which is
  always empty there, so it plays the same. SmartPlayParityTest (119/118/117) and DndBlackBoxPartsTest are unchanged;
  the full check passes (Android's compile left out, this Mac has no SDK).
- Effect sources made by typed factories (from the validator's finding, a second commit). `ActiveEffect.Source` makes
  every source the game leaves: `ofSpell(spell, free)`, `ofFeature(feature, activation)`, `ofTactic(word)` and
  `ofMastery(mastery)`, from the same constants `origin` reads them with. Every producer (casting, wards, healing,
  riders, the judge's worth of a rider, a command, Bless and Hunter's Mark, a feature's use, help, hiding, grappling,
  shoving, a tactic taken and a weapon's mastery) calls them instead of spelling "spell:", "feature:", "tactic:" and
  "mastery:". A tactic's option and the source of the mark it leaves share `Spending.word`. The saved strings are the
  same: `EffectSourceOriginTest` pins each factory's exact string and reads it back (factory, string, origin), and a
  feature's second way of use. Mutation (`<scratchpad>/n8mut/mutate-src.py`, `muts-src.json`): 12 on the factories,
  run against `EffectSourceOriginTest`, all killed; 7 on the producers, run against the plugin's tests, all killed (the
  one on a feature's way of use after that test was added); the control survived.

**#261 item 10: paying for a turn choice in one place (as built, 2026-12-12).** The part of the turn a choice spends was
emitted by `DndSystem` for some choices and by the handler for others, and the movement Standing Up spends by its
handler. `system/TurnCost.kt` now holds it: `TurnCost` (`Free`, `Part(part)`, `Movement(feet)`), `TurnChoice.cost(taker)`,
one exhaustive `when` that every choice must declare a row in, and the template `TurnCost.paidAround(payer, state, done)`,
which pays a part of the turn before what the choice did and movement after it, on the payer's square (none without
one), and keeps what follows. `DndSystem` runs every `TakeAction` through it (`taken` holds the handlers, each returning
a `SystemResult`), and so the three frames that finish a choice whose creatures or area are chosen next: `CastAt` and
`CastInArea` pay `castingCost` (the spell's casting time), `UseFeatureOn` the activation's `Cost.turnCost`. No handler
emits `BudgetSpent` for its chooser any more; the slot, a pool's use and the hiding given away stay with the cast and
the feature, after the part of the turn, as before. The handlers' steps had four shapes (`List<DndEvent>` from
`grappled`, `shoved` and `extended`, occurrences from the rest, a `Pair` from `offHand`, and `SpellCast` from `cast`).
Now a step that only happens gives its occurrences, and one that also runs or asks something next (`offHand`'s attack,
`cast`'s darts and commands) gives a `SystemResult`, the handlers' own shape; `SpellCast` went, and `thenDoneActing`
adds what follows an action to either.

| Choice | Costs | Paid before this change | Paid now |
|---|---|---|---|
| Pass, Death Save | nothing | nobody | template (`Free`) |
| Move | nothing at the choice; the walk spends its feet (`Move`, `FinishMove`) | the walk | the same |
| Stand Up | movement, after `ConditionRemoved`, only on a square | handler (`standUp`) | template (`Movement`) |
| Dash, Disengage, Dodge | its `spending` (action or Bonus Action) | handler (`took`) | template |
| Hide | its `spending` | `DndSystem` | template |
| Search, Study | action | handler (`searched`, `studied`) | template |
| Help (attack, check), Stabilise, Shake, Grapple, Shove, Escape | action | `DndSystem` (`spentAction`) | template |
| Use (weapon, monster action, spell attack) | action | `DndSystem` (`spentAction`); slot in `DndSystem` | template; slot unchanged |
| Off-hand attack | Bonus Action; with Nick nothing (Nick's once-a-turn mark is the attack's own) | handler (`offHand`) | template; Nick's mark stays in `offHand` |
| Pick Up | nothing | nobody | template (`Free`) |
| Flee | nothing for the runner (the foes left spend their Reactions) | Reactions in `DndSystem` | runner `Free`; Reactions unchanged |
| Drink | Bonus Action | handler (`drunkInFight`) | template |
| Extend | Bonus Action | handler (`extended`) | template |
| Use Feature on itself or one creature | activation cost (action, Bonus Action or free) | handler (`paidFor`) | template |
| Use Feature on creatures chosen next | nothing until chosen; then the activation cost in `UseFeatureOn` | `featureUsedOn` | template on `UseFeatureOn` |
| Cast at one creature, darts at the weakest | casting time | handler (`cast`'s `paidFor`/`paidFreely`) | template |
| Cast at creatures chosen next, or an area | nothing until chosen; then the casting time in `CastAt`/`CastInArea` | `cast`, `castInArea` | template on those frames |

Not a turn choice, left where they are: a foe's Reaction on its Opportunity Attack (`Move`, `Flee`) and a Reaction spell
cast as a ward (`Wards.kt`).
- No double or missed charge was found, against the old game either: every choice paid exactly once before and does
  now. Event order and content are unchanged. Proof: `runFrame`'s result for every `TakeAction`, `CastAt`,
  `CastInArea`, `UseFeatureOn` and `ChooseSomethingElse` run by the plugin's, dnd-files' and headless's tests (26,219
  runs, all choices, Nick and Bonus Action, free and slotted casts, every deferred path) was logged before and after
  and is byte-identical (`<scratchpad>/pay261/before.txt`, `after.txt`); the golden saves, every-kind samples, fight
  replays, `SmartPlayParityTest` (119/118/117) and `DndBlackBoxPartsTest` pass unchanged. Standing Up's movement is the
  one payment after the handler's events; the template keeps it there, as before.
- Checked and not reachable: a free cast (`free`) is offered only aimed at one creature (`Aim.At`, for a spell that
  strikes one creature), so `CastAt`, `CastInArea` and the darts' `LowestHitPoints`, which do not carry `free`, never
  meet one.
- Owed: `Use` costs the action whatever the action is. A spell attack cast with a Bonus Action (the old game pays the
  activation's own cost) would be paid with the action, and is offered only while the action is left. No shipped spell
  loads as one (Spiritual Weapon and Produce Flame do not play yet); playing one needs both its offer and its cost.
- Tests: `TurnCostTest` (each choice offered to the fighter, the cleric's and the wizard's spells, a goblin's turn, a
  potion, help on a dying ally, escape, search, the off-hand with and without Nick, flee, Extend, Stand Up on and off
  a square, each finishing frame, Back, Preserve Life before its creatures are chosen, the bonus tactics' and the free
  choices' costs, and what follows kept), values from `<scratchpad>/pay261/oracle.ts` (`oracle.out`); Extend's from the
  rule's text, as D30j2 records. Mutation (`<scratchpad>/pay261/mutate.py`, `mutants.out`): 37 and a control, run
  against `TurnCostTest` alone; all 37 killed, the control survived. The event log was compared again after the shapes
  were brought together (`after2.txt`), byte-identical.

**#261 item 11: the turn goes on while it offers something (as built, 2026-12-13).** `keepsActing` listed what keeps
a turn open apart from the choices the turn offers, and the two had drifted. `DndSystem.turnChoices(state, combat)` now
builds the turn's choices besides ending it, for `nextDecision` and `AfterAction` alike, and the turn goes on after an
action while the creature is up and that list holds anything but `Flee`. Running from the fight is on offer all fight
long, whatever the turn has left, so counting it would keep every turn of a fight the party may flee open; the old game
ends such a turn too. `hasPotionAtHand` went with the old rule. `TurnCost` does not help here: `PickUp` and `Flee` are
both free, and only one holds the turn.

Where the old rule and the offers disagreed, each checked against the oracle (`<scratchpad>/keep261/oracle.ts`,
`oracle.out`), the creature's action spent unless the row says otherwise and held in place unless it says so:

| Case | Old rule | Oracle | Now |
|---|---|---|---|
| A weapon within 5 feet, none picked up this turn | ends | ends, offering the pick-up | goes on |
| The player in a fight it may flee, nothing else left | ends | ends, offering Flee | ends |
| A goblin that already disengaged, Bonus Action left, no tactic it can take | goes on | goes on, offering only End turn | ends |
| A potion at hand at full health, nothing else left | goes on | goes on, the potion hidden | ends |
| A creature that prints no action, action left, Dodge and Escape offered | ends | ends, offering both | goes on |
| Prone with no square, Stand Up offered | ends | ends, offering it | goes on |
| A Favored Enemy ranger, Bonus Action left, its whole speed moved, the goblin out of Hunter's Mark's range | goes on | goes on, offering only End turn | ends |
| Halted (a command), action and somewhere to move left | goes on | not checked (cannot act on its turn) | ends |
| Second Wind at full health; a cleric's Healing Word with the Bonus Action left | goes on | goes on | goes on |

- Deliberate differences, all shared by the old game: a turn that still offers picking up a weapon, Standing Up, or a
  Dodge or Escape to a creature that prints no action no longer ends unasked; a turn that offers nothing but ending it
  (a Bonus Action with no tactic it can take now, a potion hidden at full health, a Bonus Action spell with no creature
  in range) ends instead of asking for it; no replay or parity run reaches the spell row. The halted row is not
  reachable in play (a halted creature takes no action, so nothing runs `AfterAction` for it).
- What moved: nothing outside the unit tests. A probe logging every `AfterAction` where the two rules disagreed, over
  the plugin's, dnd-files', headless' and bot's tests, found 24: 21 a player whose only other offer was Flee
  (`SmartPlayParityTest`, `SmartBotParityTest`, `DndBlackBoxCorpusTest`), which both rules end, and the three unit tests
  below. `SmartPlayParityTest` (119/118/117), the fight replays, the golden saves and `DndBlackBoxPartsTest` pass
  unchanged.
- Earlier tests changed: `AfterActionTest`'s giant fly held in place now goes on (to Dodge or Escape);
  `AfterTacticsTest`'s goblin that already disengaged now ends its turn; `DrinkInFightTest`'s wizard at full health with
  a potion now ends its turn: the overturned pin was "a wizard at full health with its action spent still waits while a
  potion is at hand", now "a wizard at full health with its action spent ends its turn, its potion not on offer" (the
  lead confirmed it, 2026-12-13).
- Tests: `TurnGoesOnTest` (9: nothing left, a dagger beside, 10 feet off, one already picked up, a fight it may flee,
  prone with no square, the cleric's Healing Word, the ranger with no foe in Hunter's Mark's range, halted), and one each in `AfterActionTest` (a creature that prints no
  action and cannot move, to Dodge) and `AfterTacticsTest` (a goblin that may Dash or Dodge with its Bonus Action,
  having dodged, held). Mutation (`<scratchpad>/keep261/mutate.py`, `mutants.out`): 32 and a control, against
  `TurnGoesOnTest`, `AfterActionTest`, `AfterTacticsTest` and `DrinkInFightTest`, the failing class recorded per run:
  30 killed, the control survived, and two explained (M31 and M32, offering Hunter's Mark freely or with a slot at a foe
  out of range, came with the ranger's test, which kills both): `tactics` skipping a creature that is down (M27) is not
  observable here, as `keepsActing` and `nextDecision` both look at that first; dropping Escape (M28) is not observable
  in whether the turn goes on, since Escape is offered only with the action left, when Dodge always is.

**#261 N10: `Combat` rebuilt with a named `copy` (as built, 2026-12-12).** `Combat` gets a private `copy` over what
its methods change (order, index, round, placement, calm rounds, moved, party share, dropped), which passes every
constructor argument by name; `at`, `hurt`, `movedTo`, `sharing`, `landed`, `pickedUp` and `swapped` name only what
they change, and `DndState` builds the fight a `CombatStarted` begins with named arguments. No behaviour or save
change: the state folds to the same fight.
- Swept, the plugin's other rebuilds by position with same-typed neighbours, now by name: `Actor.copy`'s body (`hp`,
  `tempHp`), `DndState.copy`'s body, `Terrain`'s `with`, `withDifficult` and `withDifficultOnly` through a private
  `copy` (`difficult`, `half`, `threeQuarters`, `dim`, `dark`), `DamageResponse.resisting` (four sets of damage
  types), `Sheet.lookingAt` and the sheet `SheetMaking` completes (`picks` and `offers`, `originPicks` and
  `originOffers`), and `Weapon`'s attacks (`range`, `normalRange`). Left: fresh builds whose same-typed arguments are
  not neighbours or are already named (`freshMonster`, `freshMember`, `Draft`, frames built from frames).
- Tests: `SheetChangesTest` gains `going to a part keeps what each choice offers`, since nothing read a sheet's
  origin offers after a look. Mutation (`<scratchpad>/n10/mutate.py`): 33 and a control, aimed at swapped neighbours
  and dropped arguments in each rebuild; 32 are killed by named test classes. The last, `Terrain`'s `with` ignoring
  the walls it is given, sends the open-corners loop round for ever, so it is caught only as a hang. The control
  survived.

**#258: walls on the map's edge block sight and attacks (as built, 2026-12-12).** From the Kotlin audit of 2026-12-10
(finding 04-F1); the owner decided on 2026-12-11 to fix it with the rules work. Oracles `<scratchpad>/n258/oracle-258.ts`
(`ts-oracle.out`: the old game's `coverBetween` on each test map) and `oracle.py` (the same corner-to-corner rule, with
and without the edge closed; its "without" column equals the old game's on every map).
- Deliberate difference (an old-engine bug, fixed here): a line along the grid's outer border ran between a wall and
  "nothing", which never stopped it, so a wall that meets the map's edge let sight and shots slip past it down the edge.
  `Walls.stops` now takes the `GridSize`, and past the grid counts as wall for a line, so a line along the edge is
  stopped where the square inside it is wall (the D4b `shortcut:` note is gone). The old game keeps the bug.
- Only lines read this: `at` is private to `Walls` and asked by `alongWalls` and `throughPinch`. Where a creature can
  stand, walk or be pushed, and which corners a fight opens, read `squares`, `cutsCorner` and the grid itself, so
  movement and reach are unchanged. `throughPinch` asks only points strictly between a line's ends, always inside the
  grid, so the edge never changes a pinch. The fog's flood (`lineOfSight`) cannot reach a square that only an edge line
  saw, so what it changes there is whether a foe is seen (`Fog`: cover either way short of Total) and that foe's square.
- Cover changes only for an attacker and target on the same edge row or column with a wall square on that edge between
  them; the best corner then still wins, so a lone wall square on the edge leaves the squares past it Half Cover.
- Pins moved, each by that cause: `PartySightTest` (the goblin on 9,0 behind the room's wall down column 6 is no longer
  seen down the top edge, nor its square), `CoverOnTheRoadTest` (from the gap between the pines on 4,0, the top row
  `2220000222222222` is now `T52000025TTTTTTT`), and two `CoverWallsTest` maps whose walls meet the top edge (the far
  top square of a 2 by 2 block in the corner, and the square past a wall two long, now Total).
- Tests: `CoverMapEdgeTest` (a wall meeting each of the four edges, the four corners, a lone wall square on each edge,
  and a wall that stops short of the top and of the left edge; the controls agree with the old game's), `PartySightMapEdgeTest` (the bottom, left and right edges and the four
  corners; the top is `PartySightTest`'s) and `AttackMapEdgeTest` (a goblin past a wall on each edge and from each
  corner is no target, the goblin in the open still is).
- SmartPlayParityTest is unchanged (119/118/117: no seed gained or lost), as are DndBlackBoxPartsTest,
  `LoadedFightReplayTest`, the shipped, policy and party fight replays and `ReplayFogTest`: no recorded fight puts an
  attacker and its target on one edge past a wall there. `dndBot --check` (`RE_ROLL_ROOTS=plugins`, `bot-check.log`):
  goblin-ambush story 0.0%, normal 0.6%, hard 3.2%, haunted-house 0.0% at each, no failures, the numbers of the last
  recorded run.
- Mutation (`<scratchpad>/n258/mutate.py`, `mutants.out`, `mutants-2.out`): 31 and a control, against the four test
  classes above alone; the control survived. 23 were killed at first. Six survived until the controls on each edge
  were added (column 0 counted as wall; a line along a column stopped by either side, by one side only, or through its
  end; a line along a row stopped by the square below alone), and are now killed. Two survive and are equivalent:
  `throughPinch` reading the grid's outside as open, or a far larger grid, since it asks only points strictly inside.

**#261 N5: the d20 roll as one template (as built, 2026-12-13).** `system/D20Test.kt`: `Actor.rollD20Test(edge,
bonus, adds, dice)` is the one order every D20 Test is made in: the d20 with its edge, the bonus, then the dice that
effects on the roller add to rolls of the kind `adds` (none when null), rolled after the d20; it returns the
`D20Test`'s natural and total. Exhaustion's penalty is `Actor.Exhaustion.d20Penalty` (2 a level), the one place it is
reckoned for a d20; the five private `EXHAUSTION_PENALTY` constants are gone. The bonus a site hands the template
already takes the penalty off, because the same bonus is read outside a roll: `saveBonus` and `checkBonus` by the
sheet, `Threat` and `Grappling`, and the new `Actor.attackBonus(attack)` by both `attackRoll` and `hitChance`, so the
estimate and the roll cannot drift. Speed's 5 feet a level (`Moving.kt`) is another rule and stays where it is. No
public signature changed, and no draw moved.

Inventory of every d20 roll, as found and as built (each draws in the same order before and after):

| Site | Edge | Draws, in order | Bonus (static) | Exhaustion | Hooks the template leaves to the site |
|---|---|---|---|---|---|
| Attack roll (`attackRoll`) | `EdgeRule.exact` | d20 (two with an edge), then each Attack Rolls bonus's dice (Bless) | `attackBonus`: the attack's bonus | in `attackBonus` | target choice before; the natural for a Critical Hit and a natural 1; the cover added to the Armor Class |
| Saving throw (`rollSave`) | Dodging, Restrained, favoured ability, asked Advantage | d20(s), then each Saving Throws bonus's dice | `saveBonus` (modifier, proficiency, item bonus) plus cover on a Dexterity save | in `saveBonus` | a helpless Strength or Dexterity save fails before any draw |
| Death Saving Throw (`deathSaving`) | none, always | one d20, then each Saving Throws bonus's dice | item bonus to saves | at the site, through `d20Penalty` | the outcome and defeat after the total |
| Ability check (`rollCheck`) | effects, passives, Poisoned, Frightened, armour | d20(s), nothing after; a rescue's dice only after a failed total | `checkBonus` | in `checkBonus` | the rescue (Tactical Mind), drawn after the template returns |
| Initiative (`startFight`) | Invisible, Remarkable Athlete, Incapacitated, surprised | one d20 (two with an edge) per fighter, the party first, then the monsters as listed, all before the sort | the character's Initiative, a monster's printed one | `partyInitiative`, through `d20Penalty`; a monster starts every fight at 0 levels | the sort by total, ties by listing |

- Not played yet, so in no row: a phb:feat/lucky or Halfling reroll, xanathars-guide:feat/elven-accuracy's third die, Guidance's or a Bardic
  Inspiration die. Two differences to settle when they are ported, reported and not changed: the old game adds
  effects' dice to checks (its `rollBonus` of kind checks), which here has no kind yet and would go through `adds`;
  and it rolls a low Initiative d20 again (ravenloft-horrors-within:feat/survivor, `start.ts`), a second draw between the d20 and
  the bonus that the template cannot express as it stands.
- Every site applied the penalty before, and the old game's saves (`saves.ts`), death saves, checks, attack rolls and
  Initiative take it off too; no rules bug found. The old game also takes it off a monster's Initiative, which
  changes nothing here since a monster joins a fight fresh.
- No difference the template cannot express: the hooks above stay at their sites, each before the d20 or after the
  template returns, so no draw is reordered.
- Gate unchanged, no re-pins: golden saves (`DndSavedAsJsonTest`), the shipped, policy and party fight replays,
  `ReplayFogTest`, SmartPlayParityTest 119/118/117, DndBlackBoxPartsTest.
- Oracle `<scratchpad>/n5/oracle.ts`: the old game's `rollD20` on the faces of each `D20TestRollTest` row, with
  Bless's d4 drawn after it. The script draws that d4 itself, so the order it shows is the old game's code read, not
  run: `saves.ts` works out a save's base after its `rollD20`, `deathSaveEvents` totals after its `rollD20`, and
  `checks.ts` takes its roll bonus after its `rollD20`; `BlessedRollTest`'s rows pin the same order. The two new site
  tests expect exactly the values of rows already pinned (the prone check's 19 for 22, and the wizard's 10, 11 and 9).
- Tests: `D20TestRollTest` (one d20 and the bonus, a natural 1 standing, Advantage and Disadvantage, Bless's d4 after
  the d20 and after both with Advantage, and nothing drawn after for a roll of no kind), `ExhaustionPenaltyTest`, and
  `a blessed character rolls no d4 for a check` (`CheckEdgeTest`) and `a blessed wizard rolls no d4 for initiative`
  (`InitiativeTest`), each written when its mutant survived.
- Mutation (`<scratchpad>/n5/mutate.py`, `results.txt`): 37 and a control, which passed. The kills are counted only
  in named classes: the template's tests above, plus each converted site's own (`SavingThrowTest`, `SaveCoverTest`,
  `DeathSavingTest`, `CheckEdgeTest`, `InitiativeTest`, `AttackRollBonusTest`, `BlessedRollTest`,
  `TacticalMindTest`, `ThreatDamageTest`). Against that first set four survived. Two were killed by the two tests
  written for them (a check and Initiative given Saving Throws dice). Two were killed only once a run of the whole
  plugin's tests named the classes that hold them, which were then added to the set: the save's edge ignored
  (`RageStrengthTest`, `SavingThrowFailedOutrightTest`) and the death save's item bonus dropped (`AttunementTest`).
  All 37 are killed. Nine are on the template (dice before the d20, dice ignored or subtracted, the bonus dropped,
  the edge ignored, rerolled ones, a third die, a kind assumed, the natural counted twice), three on the penalty, and
  25 on the sites (the penalty, the kind of dice and the edge at each, the save's cover three ways, the death save's
  item bonus, the check's and Initiative's bonus).
- The coordinator's decisions on what N5 reported (2026-12-13), built in a second commit:
  - `Dice.d20(edge)` now gives the `D20Face` that counts; its `rerollOnes` and `thirdDie` and the `D20Roll` that held
    every die are gone. Nothing read them: no save record, frame or resume, no view, and of the tests only
    `D20RollTest` and `D20RollSeededTest`, which lose their rows for rolling ones again and a third die and keep the
    rest (the content keys and kinds named `rerollOnes` in `dnd-files` are words of the content format, not these).
    The draws are unchanged. Halfling Luck or xanathars-guide:feat/elven-accuracy brings them back with its slice.
  - The sheet's Initiative row was a display bug: it showed `build.initiative` without Exhaustion's penalty, which
    the old game's sheet (`stats.initiative`) takes off. `Actor.initiativeBonus(build)` (`system/InitiativeBonus.kt`)
    is now the one reckoning, read by the fight's start and by both rows that show it (`Sections.kt` and the hero
    card in `HeroSheets.kt`). Oracle `<scratchpad>/n5/initiative-oracle.ts`: the fighter pregen's sheet Initiative is
    +3, +1, -1 and -3 at 0 to 3 levels. Test: `InitiativeRowTest` (dnd-view), at no Exhaustion and at two levels.
  - Mutation (`<scratchpad>/n5/mutate2.py`, `results2.txt`): 13 and a control, which passed, counted in
    `D20RollTest`, `D20RollSeededTest`, `D20TestRollTest`, `InitiativeTest` and `InitiativeRowTest`. 12 are killed.
    The one left, the hero card showing `build.initiative`, is equivalent: the hero a card shows is being made and
    has no Exhaustion.
- Owed, for the slices that port them (the owner, 2026-12-13: record, no change): ravenloft-horrors-within:feat/survivor rolls a
  low Initiative d20 again, a second draw between the d20 and the bonus that `rollD20Test` cannot make as it stands;
  and the old game adds effects' dice to ability checks (its `rollBonus` of kind checks, as Guidance), which needs a
  `RollBonus.Roll` for checks handed to `rollCheck`'s `adds`.

**#261 item 12: members on the type instead of repeated `when`s (as built, 2026-12-13).** Every exhaustive `when` over
`CharacterBuild.Answer`, `Passive` and `Modifier` was found by adding a throwaway kind to each type and compiling the
plugin: 38 `when`s had to name it (14 over `Answer`, 14 over `Passive`, 10 over `Modifier`), and four more in the
adapters. Each type now answers one member, `summary`, abstract and overridden by every kind, so a new kind cannot
compile without saying what it adds. The rule-side questions read that summary. A question that runs one kind's own
rule on its own fields, read together, picks that kind out with `as?` or `filterIsInstance` instead, as rule 3 allows
and as the plugin already does for Unarmored Defense, free casts and the membership checks (`Passive.ClimbSpeed in`,
`it.modifier == Modifier.NoSpells`): a new kind is never that rule. The save records and the view's wording keep
their `when`s, since those questions belong to their adapters and the domain does not learn them.

The test for the line between the two: a summary field is one plain value that the creature's standing numbers fold
over every passive, modifier or answer (an Armor Class, a speed, a sense, a resistance, a set of skills or spells), so
a later kind could plausibly add to it too. A narrowed question reads several fields of one kind as one rule, or runs
a mechanism only that kind has.

| Site (before) | Over | What it computes | Decision |
|---|---|---|---|
| `CharacterBuild.kt:191` `skills` | Answer | skills answered, with expertise or not | `AnswerSummary.skills` |
| `CharacterBuild.kt:204` `expertise` | Answer | skills answered with expertise | `AnswerSummary.expertise` |
| `CharacterBuild.kt:217` `pickedVariants` | Answer | the variant picked | `AnswerSummary.variant` |
| `LevelPicks.kt:73` `thenAsked` | Answer | what the variant picked asks besides | `AnswerSummary.variant` |
| `CharacterBuild.kt:230` `feats` | Answer | feats taken | `AnswerSummary.feats` |
| `OriginPicks.kt:28` `nextOriginPick` | Answer | feats taken among the origin's picks | `AnswerSummary.feats` |
| `CharacterBuild.kt:243` `originSpellAbility` | Answer | the ability answered for the species' spells | `AnswerSummary.spellAbility` |
| `CharacterBuild.kt:260` `masteredWeapons` | Answer | weapons whose mastery it uses | `AnswerSummary.weapons` |
| `CharacterBuild.kt:336` `classGranting` | Answer | features a level grants through its class: the subclass's, the invocation's | `AnswerSummary.subclass`, `invocation` (feats and the lineage left out, as before) |
| `CharacterBuild.kt:412` `features` | Answer | every feature an answer grants: feats', the subclass's, the lineage, the invocation's | `AnswerSummary.feats`, `subclass`, `lineage`, `invocation` |
| `LevelPicks.kt:54` `thenAsked` | Answer | what the invocation taken asks besides | `AnswerSummary.invocation` |
| `CharacterBuild.kt:545` `lineage` | Answer | the lineage picked, for the species' spells | `AnswerSummary.lineage` |
| `CharacterBuild.kt:556` `spellsAnswered` | Answer | spells learned or prepared | `AnswerSummary.spells` |
| `CharacterBuild.kt:470` `increases` | Answer | ability increases with their cap | narrowed (`as? Answer.Abilities`): the increases and their cap are one rule, read together by the build's findings and its scores |
| `Character.kt:71` `armorClass` | Passive | Armor Class added in armour | `PassiveSummary.armorClassInArmor` |
| `CharacterBuild.kt:287` `initiative` | Passive | the proficiency bonus added to Initiative | `PassiveSummary.proficiencyToInitiative` (the bonus stays the build's) |
| `CharacterBuild.kt:532` `speedBonus` | Passive | feet of speed added | `PassiveSummary.speed` |
| `CreatureSenses.kt:19` `darkvisionFeet` | Passive | Darkvision's reach | `PassiveSummary.darkvision` |
| `Statistics.kt:194` `resisted` | Passive | the damage type resisted | `PassiveSummary.resists` |
| `Statistics.kt:83` `criticalFrom` | Passive | the lowest d20 that lands a Critical Hit | `PassiveSummary.criticalFrom` |
| `CharacterBuild.kt:506` `preparedSpells` | Passive | spells always prepared | `PassiveSummary.preparedSpells` |
| `CharacterBuild.kt:519` `armourTrained` | Passive | armour types trained with (null, not empty, for none) | `PassiveSummary.armorTraining` |
| `Tactics.kt:101` `bonusTactics` | Passive | tactics taken with the Bonus Action | `PassiveSummary.bonusTactics` |
| `AbilityCheck.kt:130` `checkBonus` | Passive | a skill's check bonus, evaluated on the creature's numbers | narrowed (`filterIsInstance<Passive.CheckBonus>`): the skill and the formula are one rule |
| `AbilityCheck.kt:67` `rescued` | Passive | the dice and pool that rescue a failed check | narrowed: Tactical Mind's own mechanism |
| `SneakAttack.kt:57` `sneakAttack` | Passive | Sneak Attack's dice | narrowed: Sneak Attack's own mechanism |
| `SlotRecovery.kt:39` `slotRecovery` | Passive | the budget and pool of slots recovered | narrowed: Arcane Recovery's own mechanism |
| `SpellHealing.kt:68` `slotHealing` | Passive | what a slotted healing spell adds | narrowed: Disciple of Life's own mechanism |
| `RollBonuses.kt:19` `bonusOf` | Modifier | dice added to rolls of a kind | `ModifierSummary.rolls` |
| `Statistics.kt:149` `armorClassBase` | Modifier | an unarmoured base Armor Class | `ModifierSummary.armorClassBase` |
| `Statistics.kt:160` `armorClassBonus` | Modifier | Armor Class added | `ModifierSummary.armorClassBonus` |
| `Statistics.kt:171` `maxHpBonus` | Modifier | Hit Point maximum added | `ModifierSummary.maxHpBonus` |
| `Statistics.kt:182` `resisted` | Modifier | the damage type resisted | `ModifierSummary.resists` |
| `DamageBonus.kt:36` `addedDamage` | Modifier | weapon damage added for one ability | narrowed: the ability and the bonus are one rule, the source counted before the ability is matched |
| `Marks.kt:17` `mark` | Modifier | a mark's dice and type for its caster's hits | narrowed: a mark's own mechanism |
| `TurnEndDamage.kt:44` `dealtAtTurnEnd` | Modifier | damage dealt as the turn ends | narrowed: that effect's own mechanism, which ends it |
| `ClassSpells.kt:28` `favouredClass` | Modifier | the class whose spell attacks have Advantage | narrowed: a rule on one class's spells (Innate Sorcery) |
| `ClassSpells.kt:40` `raisedDc` | Modifier | the class whose spell save DC rises, and by how much | narrowed: the same rule, its class and bonus read together |
| `dnd-files` `BuildRecords.kt:57` `write` | Answer | an answer's save record | stays: the save adapter's, one record per kind |
| `dnd-files` `ActiveEffectRecords.kt:71` `stored` | Modifier | a modifier's save record | stays: the save adapter's, one record per kind |
| `dnd-view` `words/Marks.kt:29` `mark` | Modifier | the word an effect marks its creature with | stays: the view's wording |
| `dnd-view` `sheet/Sheets.kt:68` `subclassOf` | Answer | the subclass's name on the sheet | stays: the view's wording |

- The summaries are `character/AnswerSummary.kt`, `feature/PassiveSummary.kt` and `state/ModifierSummary.kt`, data
  classes of plain values with nothing as each default, beside their types in the same packages and importing nothing
  the types did not. Every kind overrides `summary` with a getter, so no kind gains a field: equality, `toString` and
  what the save tests walk by reflection are unchanged. The member is public because Kotlin allows no `internal`
  member in an interface.
- Forced edits, counted with a throwaway `Probe` kind added to each type and the plugin compiled
  (`<scratchpad>/members261/probe-before.txt`, `probe-after.txt`): before, 38 exhaustive `when`s in the plugin had to
  name it (14 `Answer`, 14 `Passive`, 10 `Modifier`); after, one error a type, at the kind itself, for the `summary`
  it does not implement. The four adapter `when`s above still name every kind, as they must.
- Behaviour kept exactly where a caller relied on a shape: Armor Class added is summed only while armour is worn;
  armour training stays null, not empty, for a passive that trains with none, so no empty training joins the reduce;
  a class's features (`classGranting`) still leave out the feats' and the lineage's, while every feature granted adds
  them; the species' spells still read only the lineage's passives, not a feat's; the damage bonus still counts each
  source before it matches the ability; a check bonus is evaluated only for its own skill.
- Gate unchanged, no re-pins: golden saves, every-kind samples, fight replays, `ReplayFogTest`, SmartPlayParityTest
  119/118/117, `DndBlackBoxPartsTest`, in the full check.
- No oracle: nothing new is computed, and each summary's expected value is the kind's own field, as the removed
  `when` returned it.
- Tests: `PassiveSummaryTest` (each of the nine kinds that add, and the other nineteen adding nothing),
  `ModifierSummaryTest` (each of the five that add, and the other seventeen), `AnswerSummaryTest` (each of the eleven
  kinds). Mutation (`<scratchpad>/members261/mutate.py`, `results.txt`): 47 and a control, counted in those three
  classes alone; all 47 are killed and the control survived. They empty each adding kind's summary, move its value to
  another field or change it, make kinds that add nothing add something, and change what nothing is.

**T15: rules in the fold (2026-12-13).** From the Kotlin audit of 2026-12-10, theme T15 (03-F10), #237's 12-11
handoff item 4. The plan inventoried every place the D&D fold works an outcome out for itself (sixteen, in `DndState`'s
`apply` and its helpers), what moving each would do to saves and replays, and which stay.
Owner decisions (2026-12-13):
- A clean break: a rule may leave the D&D fold outright, with no handler kept to derive it for older Kotlin saves.
  The limit: a golden save or an every-kind sample that would fold differently or fail stops the work, and is reported
  before any golden changes; no golden is ever regenerated.
- New endings are saved and not told, as the old game ended them in its fold, so the black-box screens keep matching.
- Steps 1 to 3 now, each its own commit; step 4 (the turn's expiry out of the fold, `endsOnDamage`) waits.
- Step 4 approved after steps 1 to 3 (2026-12-14), as two commits: the turn's expiry, then `endsOnDamage`.

Step 1, what runs out on a turn passed over (as built). Oracle: a script running the old game's turn passing
on states built by hand (a dead goblin and a Stable player bearing an at-turn-end run-out, rounds 1 and 2, a stand-off): its
`expiredEvents` at a turn's start ends each effect whose run-out round is before the round now begun, whoever bears it,
and nothing when the turn passes into a stand-off.
- `passedOverRunOuts` (`system/TurnEndRunOut.kt`): each effect held until the end of its bearer's turn in a round
  before this one, that turn passed over (its bearer dead or Stable), ended as the turn passes, after `TurnAdvanced`:
  a halt by `HaltEnded`, anything else by `EffectEnded` with its source and caster, each once, bearer by bearer. A
  run-out at a turn's start is left to the fold, which ends it as that turn starts or as a later round does. `finishTurn` looks ahead through
  the turn's end and its passing (the saves again and the endings first, so nothing ends twice); a stand-off ends the
  fight and nothing before it. Existing kinds, the fold untouched, so no save changes. The endings are told, as the old
  game told its `effectEnded` there.
- Tests: `PassedOverRunOutTest` (7: a dead goblin's mockery ends as the next round starts, lasts while its round goes
  on, held to round 2 lasts as round 2 starts; a dead goblin's halt ends as its own event; its grovelling, with no
  run-out, stays; a Stable player's mark ends; a stand-off ends nothing before the fight). `TurnEndRunOutTest`'s
  passed-over case still holds, though play no longer reaches it.
- Mutation (one mutant at a time, each restored after its run): a control and 27 mutants against `PassedOverRunOutTest`
  and `TurnEndRunOutTest`. The control survived; 25 were killed, one after the grovelling test was added (an effect with
  no run-out ended). Two survived, explained: the turn-end check dropped is equivalent, since the fold has already ended a
  run-out at a turn's start from a round before when the look-ahead reads it; the stand-off moved a round early is
  `StandOffTest`'s, which kills it.
- Gate: full check 9432 tests, 0 failed, 4 skipped, with the smart-play parity, golden saves, every-kind samples and
  `DndBlackBoxPartsTest` unchanged.

Step 2, Hit Points above a maximum that fell (as built). No oracle: the old game keeps them above it (Aid's note, "29
of 24, as TS"), and the rule is that a creature has no more Hit Points than its maximum, so the expected values come
from that.
- Deliberate difference (an old-engine bug, fixed here): as a fight ends, however it ends (won, with or without loot,
  fled, a stand-off, a defeat the story carries on from), each who stays with more Hit Points than its maximum, once
  what raised it is gone, falls to it. The rules tell it, after `CombatEnded` and before any loot found, with a new kind
  `HitPointsLowered(actor, hp)` worked out on the state after the fight's end (the fold has no rulebook for a
  maximum). The fold sets the Hit Points and refuses a raise. It is told to no one (owner decision 2). Aid, until the
  fight ends, is today the only raise; a raise ended any other way will call the same look ahead when one exists.
- Saves: the new kind `hitPointsLowered` (the actor and `hp`); the second golden JSON gains it, by hand, beside the other
  kinds added since the first golden save; the first golden save reads as before. No old save folds differently.
- Parity: no seed moved (SmartPlayParityTest's 123/122/121 hold): the digests are decisions, options and dice, and the
  Hit Points after a fight change none of them on these seeds.
- Tests: `MaximumFallenTest` (10: falls at 17 and at 13, kept at 12, the party in its order, before the loot, fleeing,
  a stand-off, and the fold's set, equal and refused raise). Mutation (one mutant at a time, each restored after its run): a
  control and 28 mutants, counted in `MaximumFallenTest` and, for the records, `DndSavedAsJsonTest`. The control
  survived; 26 were killed, one after the equal-lowering test was added. Two survived, equivalent: the defeat path
  with no lowering (a defeat leaves the whole party down, and the downed get up at 1, never above a maximum), and the
  stand-off worked out on the state before the turn's end instead of after (nothing between changes Hit Points or a
  raise).
- Gate: full check 9442 tests, 0 failed, 4 skipped.

Step 3, the Death Saving Throws damage leaves, logged with it (as built). No new oracle: the rule moves unchanged from
the fold to the rules, so every expected value is the one the fold's tests already held (`DamageWhileDownTest`,
`DamageTest`, from the D3 and D11 oracles).
- `Damaged` gains an optional `deathSaves`: the Death Saving Throws the damage left, when it changed them, worked out by
  the rules where the hit is dealt (`Actor.deathSavesHurt`, `system/Hit.kt`): what gets past the Temporary Hit Points to
  a dying party member fails one, two on a critical hit, a Stable one counts again from nothing, and massive damage is
  three failures. Null when nothing changed, so a hit on a standing creature or an enemy logs as before.
- The fold no longer works this out (owner decision 1, the clean break): it takes the death saves a `Damaged` carries,
  and leaves them as they were when it carries none. A Kotlin save from before this step folds its hits on a dying
  member without the failures. No golden save or every-kind sample folds: `DndSavedAsJsonTest` reads and writes them,
  and every replay plays again under today's rules, so none changed (checked: all pass untouched).
- Saves: `damaged` gains `deathSaves` (`successes`, `failures`), written only when present; the second golden JSON
  gains, by hand, one damage carrying it beside the kinds added since; the first golden save reads as before.
- Parity: none moved (the digests hold); the state after each hit is the same as before.
- Tests: the fold's death-save tests (`DamageWhileDownTest`, `DamageTest`) now deal the damage as the rules do
  (`Actor.hurt` in `StateFixture`), with two more for the fold alone (the death saves carried are taken; none carried
  leaves them); `DeathSavesHurtTest` (3: a standing fighter logs none, a dying one its failure, temporary Hit Points
  taking it all log none); `HitDroppingTest` and `HitShareTest` expect the carried failures on hits at 0. Mutation
  (one mutant at a time, each restored after its run): a control and 30 mutants, counted in those classes and, for the
  records, `DndSavedAsJsonTest`. The control survived; 28 were killed (one rewritten after it did not compile). Two
  survived, equivalent: the Temporary Hit Points taken off without the floor (a negative remainder fails nothing,
  as nothing does), and massive damage added as three failures (the count stops at three).
- Gate: full check 9447 tests, 0 failed, 4 skipped.

Step 4a, what runs out as the turn passes, logged by the rules (as built). No new oracle: the rule moves unchanged from
the fold to the rules, so every expected value is one the fold's tests already held (`EffectsLastingTest`,
`VexLastingTest`, `RageDurationTest`, `ShieldWardTest`, `SleepingTest`, `ConcentrationSaveTest`, from their oracles).
- `runningOutAsTheTurnPasses` (`system/TurnPassing.kt`) works out, on the state before the turn passes and the fight
  after it, what the fold of `TurnAdvanced` ended and narrowed: an effect lasting until its caster's next turn as that
  turn starts, until the end of its caster's turn as that turn ends, either (or one lasting until the end of its
  caster's next turn) when the caster's turn was passed over or, as a round begins, when the caster has no place in the
  order, and a run-out at a turn's start; then one lasting until the end of its caster's next turn, as that turn
  starts, lasts until the end of it. Two new kinds carry the outcome: `EffectRanOut(actor, effect)`, which removes that
  effect by equality, every copy and nothing else (not `EffectEnded`, which ends a whole source and caster, as Command's
  halt and grovelling share them), and `EffectNarrowed(actor, effect)`, refused for an effect lasting any other way.
  Bearer by bearer, each effect once: its run-outs, then its narrowings.
- Where: `finishTurn` logs them right after `TurnAdvanced`, where the fold applied them, and before what ran out on a
  turn passed over (step 1), worked out on the state after them, so nothing ends twice. A stand-off logs none: the
  fight's end ends every effect.
- The fold (owner decision 1, the clean break) keeps only the turn's bookkeeping on `TurnAdvanced` (the next in the
  order, the round, the calm, the moves, the whole turn and its marks cleared); a Kotlin save from before this step
  folds its turns with nothing running out. No golden save or every-kind sample folds; none changed.
- Told: neither, as the fold ended them unseen; the black-box screens are unchanged. Two endings the old game told stay
  recorded differences, now logged silently: a run-out at a turn's start (D21d) and Steady Aim's turn end (D24b).
- Owed (lead's decision, 2026-12-14: silent now, for an equivalence proof by construction): a run-out at a turn's
  start told as the old game tells it, an `EffectEnded` by source and caster, each once, right after the turn passes
  (beside step 1's passed-over run-outs), with its line; the black-box screens and state then measured again, since
  `EffectEnded` ends a whole source and caster. Steady Aim's turn end is the same kind of difference.
- Saves: `effectRanOut` and `effectNarrowed`, each with the whole `effect` as `effectAdded` stores it; the second golden
  JSON gains one of each by hand; the first golden save reads as before.
- Proof of equivalence: a temporary probe in `finishTurn` compared, on every turn passed, the whole state the fold of
  `TurnAdvanced` gave before this step (its code kept verbatim beside) with the state after `TurnAdvanced` and the
  logged events, failing on any difference. dnd: 693 turns (34 with something ended or narrowed) and 5 stand-offs;
  dnd-files (smart-play parity, replays): 4578 turns (243 with something); headless (black box): 6090 turns (430 with
  something); every one matched, every suite passed. The probe was then removed.
- Parity: none moved (SmartPlayParityTest's 123/122/121 hold); `DndBlackBoxPartsTest`, the fight replays and
  `ReplayFogTest` pass untouched.
- Tests: the fold's expiry tests now pass the turn as the rules do (`DndState.turnPassed` in `EffectFixture`);
  `TurnPassingTest` (7: a dodge logged after the turn passes, once per bearer bearer by bearer, run-out before
  narrowing, before a passed-over run-out, none in a stand-off, a run-out not narrowed, a turn-end run-out on a passed
  over turn ended once); `EffectRanOutTest` (5: a halt's run-out leaves the grovelling, every copy goes, a narrowing
  changes only its effect, the refused narrowing, `TurnAdvanced` alone ends nothing); `VexLastingTest` gains a vex to the
  end of a dead caster's turn; `AcidArrowTurnEndTest` expects the acid's narrowing logged.
- Mutation (one mutant at a time, each restored after its run): a control and 38 mutants, counted in the classes
  above, `CommandedTest`, `PassedOverRunOutTest`, `ConcentrationTest` and, for the records, `DndSavedAsJsonTest`. The
  control survived; all 38 were killed, three after tests were added (a caster's turn-end effect when passed over, a
  run-out also narrowed, the passed-over run-outs worked out before the turn's run-outs).
- Gate: full check (`check --rerun-tasks`, the UI's Android compile left out, as this Mac has no Android SDK) 9506
  tests, 0 failed, 4 skipped.

Step 4b, what any damage ends, logged by the rules (as built). No new oracle: the rule moves unchanged from the fold to
the rules, so the expected values are those the fold's tests already held (`SleepingTest`, `AcidArrowTurnEndTest`).
- `hurtBy` (`system/Hit.kt`), the one place damage is dealt, logs each effect on the creature that any damage ends as
  an `EffectRanOut`, once, right after the `Damaged` and before the downed or defeated line and the mark it leaves,
  where the fold ended them. Damage that hurts no one (0 after defences) logs nothing, as before; damage the Temporary
  Hit Points take all of still ends them.
- The fold (the clean break) no longer ends them on `Damaged`; a Kotlin save from before this step folds such a hit
  with the sleep still on. No golden save or every-kind sample folds; none changed. No new kind or field.
- Told: no, as the fold ended them unseen; the black-box screens are unchanged.
- Proof of equivalence: a temporary probe in `dealt` compared, on every part of every hit, the state the fold gave
  before this step (the part's events with its end-on-damage filter) with the state after the logged events, failing
  on any difference. dnd: 572 hits (6 waking something); dnd-files: 2711 (27); headless: 3184 (17); every one matched,
  every suite passed. The probe was then removed.
- Parity: none moved (SmartPlayParityTest's 123/122/121 hold); `DndBlackBoxPartsTest`, the fight replays and
  `ReplayFogTest` pass untouched.
- Tests: `EndsOnDamageTest` (6: woken right after the damage, a sleep held twice ends once and the grovelling stays,
  Temporary Hit Points taking it still wake, woken before told defeated, no damage wakes no one, a sleep only a shake
  ends stays); `EffectRanOutTest` gains that damage alone ends nothing; `SleepingTest`'s point of damage is dealt as the
  rules deal it; `AcidArrowTurnEndTest` expects the sleep's run-out after the acid.
- Mutation (one mutant at a time, each restored after its run): a control and 11 mutants, counted in those classes,
  `HitDroppingTest` and `DamageTest`. The control survived; all 11 were killed, one after a test was added (an effect
  shaken off but not ended by damage). With step 4a's 38, step 4 ran 49.
- Gate: full check (`check --rerun-tasks`, the UI's Android compile left out) 9513 tests, 0 failed, 4 skipped.

**#261, the rest preview from the rules (2026-12-19).** From #261's 2026-12-18 comment: the camp's Long Rest preview
restated a rest rule in dnd-view (back to the maximum, every spell slot) and left out the Hit Dice a Long Rest gives
back. The rules now work the preview out: `DndState.restPreview(rest, rulebook)` (`system/RestPreview.kt`) gives each
living member of the party with a character, the player first, a `RestStanding`: its Hit Points, Hit Dice and spell
slots, each as a `Left` (how many of the most), and the dice its Hit Dice are. A Long Rest's standing is read off the
state after the events `restFinished` gives, the same end the rest itself takes, so preview and outcome cannot drift.
A Short Rest's is the member as the rest starts, since its Hit Dice heal by their rolls as it goes; its preview had no
rest rule in it, only the count of Hit Dice left, which moves to the rules too. `RestPlans` only words the standings:
a Long Rest now reads "Corin Vale, back to 8 HP, 1 of 1 Hit Dice (d6) and 2 of 2 spell slots".
- Rule: `plugins/rules/srd52` holds no rest rule text; the oracle's `recovered()` gives back every spent Hit Die on a
  Long Rest, as `Spent.afterRest` already did. Oracle (`<scratchpad>/d13rest/oracle.ts`, `oracle2.ts`): the finishing frame of a
  Long Rest for the wizard pregen at 3 HP with its Hit Die and a slot spent leaves it at 8 HP with nothing spent; the
  fighter pregen at 5 HP with its Hit Die spent at 12 HP with nothing spent; the fighter pregen at level 2 has 20 HP.
- No event, frame or save change; the rest itself is unchanged.
- Tests: `RestPreviewTest` (4: a Short Rest finds each member as it starts; a Long Rest brings each back to its Hit
  Points, every Hit Die and every spell slot; the Long Rest's preview equals the standings after the finishing frame's
  events; the player first, with a dead member, a goblin and a foe with a character left out). `RestPlansTest` gains a
  Long Rest showing a spent Hit Die come back, and a member of two Fighter levels naming its d10 once; its two Long
  Rest lines now name the Hit Dice.
- Mutation (`<scratchpad>/d13rest/mutants.py`, `mut.log`): a control and 26 mutants of `RestPreview.kt` and
  `RestPlans.kt`, counted in `RestPreviewTest` and `RestPlansTest`. The control survived; 25 were killed, two of them
  after the tests for a foe with a character and for two levels of one class were added. One is equivalent: wording a
  Long Rest's Hit Points by the most rather than by what is left, since the rules leave every member at its maximum.
- Owed: the TS shortens a Long Rest for a member whose feature rests it in fewer hours, and a disease can keep a rest
  from healing; neither is modelled, so the preview shows neither. The Long Rest preview does not name the level of
  Exhaustion the rest removes. `SeamPicturesTest`'s `FULL_CAMP` in ui-compose holds hand-built Long Rest lines without
  Hit Dice (`CampTest` holds only a Short Rest); it is a fixture, not this view's output, owed to the engine side.
- Gate: full check (`check --rerun-tasks`, the UI's Android compile left out) 9759 tests, 0 failed, 4 skipped; SmartPlayParityTest and `DndBlackBoxPartsTest` pass untouched, no seed moved; golden saves and every-kind samples unchanged.

**T2: counting tests and owed tidies (2026-12-19).** From `re-roll-coord/REMAINING.md`, with the owner's decisions of
2026-12-19 on descriptive data. Saves: no change (an item is content, never stored).

Part 1, descriptive data (owner decision 2026-12-19: rarity and item category are kept as descriptive data on the
model, for later use such as an LLM's, and not told as not played; the 15 condition entries the rules build in leave
the not-played report):
- `Item.category` and `Item.rarity` (`equipment/Item.kt`), the closed sets the content format knows (rule 12):
  `Item.Category` holds gear's nine sorts (`adventuring` to `vehicle`) and a magic item's nine (`armor` to
  `wondrousItem`), `Item.Rarity` the six rarities and `varies`. Gear's sort is optional and read from gear's nine
  only; a magic item's sort, from its nine, and its rarity are required, as the content format has them. A weapon,
  armour, a shield and a tool have neither (a weapon's simple or martial stays `Weapon.category`). A magic item's
  `variants[].rarity` stays told with its variants (D36).
- Deviation (rule 5): nothing in main code reads either field. Kept on the owner's decision; `ItemDescriptionReadTest`
  pins each. Both default to null, as `attunement` and `bonuses` do, since most items carry neither and some 300
  construction sites in the rules' tests build items that have none.
- Conditions (`ConditionFile.kt`): a condition entry named for one of the fourteen `Condition`s or `exhaustion` is
  read in silence; any other condition entry (a book's own) is still told whole, as a companion is.
- Not played over the shipped plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 5189 before, 5038 after (129 sorts, 7
  rarities and 15 conditions); no other line changed. The five `condition` key tells inside spells 22 and 142 stay.
- Tests: `ItemDescriptionReadTest` (11), `UnplayedKindsTest` (8, five on conditions), the told-whole check in
  `NotPlayedToldTest` moved to companions, the magic items of `EquipmentNotPlayedTest`, `EquipmentReadTest` and
  `ItemPlusTest` written with a sort and a rarity. Mutation (`<scratchpad>/t2/mutate.py`, `m1.py`, `m1.out`): 19 and a
  control, all 19 killed, the control survived; one (a tool's text lost) by `EntryTextsTest`, outside these classes.

Part 2, the counting tests (#285, #290):
- `PlayedKindsTest`: every kind of passive and of modifier `KnownKinds` lists is written, with a key no kind has, at
  each place the readers take one (a feature's passive, a stat block's passive, the modifier of either, of a spell's
  own effect, of a spell's hit, of a damaging save's failure and of a command), one entry each in a shelf per folder.
  A kind played there reads its keys and refuses the stray one; one not played is told whole unread. The rules play 17
  of 262 kinds of passive and 12 of 103 kinds of modifier, the numbers #285 counted. They only go up: a slice that
  plays a kind raises them. Main's `sense` modifier (a species' Darkvision, 1aa564eb) makes it 13 of 103 once merged.
- `SpellCensusTest`: of the 339 spells srd52 ships, beside the school and components every one tells, 20 play as
  written, 13 play with a piece told and 306 do not play. Cross-checked against `checkPack`'s lines: exactly 20 spells
  tell nothing but their school and components. The two spell shortcuts #290 names (a save spell's extra target per
  higher slot, Sleep's creature types) are R2's and R3's.
- Mutation (`<scratchpad>/t2/m2.py`, `m2.out`): 10 and a control, counted in the two classes; all 10 killed, the
  control survived. Making the command's `actionLimit` or a failure's `disadvantage` unplayed is caught by the census
  alone: the kind counts are a union over every reader, and each of those kinds is also played elsewhere.

Part 3, `Armor.strength`'s default of null (owed by D6 and D9a) is gone: every armour names its Strength, null where it
asks none, the rules' test fixtures among them.

Part 4, the map's alphabet in the adapter (owed by D4b) and the bad starts the test rework left without a row:
- `Battlemap.of(columns, rows, marks, party, monsters, picture)` takes `Battlemap.Marks`, the squares the map marks
  (walls, difficult terrain, half and three-quarters cover, Dim Light, Darkness), in place of rows of codes. It keeps
  the five findings that are the domain's rules (`ColumnsOutOfRange`, `RowsOutOfRange`, `NoStarts`, `StartNotOpen`,
  `MonstersOutOfReach`), in their order. A start is open when it lies on the map and is no wall.
- `MapRows` (`dnd-files`, `MapRows.kt`) reads the `#.~htdxw` rows into those marks and holds the three findings about
  the written form (`UnknownCode`, `WrongRowCount`, `WrongRowLength`), in their order. The map's reader tells every
  finding as before: the size, the rows' unknown codes, the sides with no start, the crop past the picture, then the
  rows' count and lengths, the bad starts and the walk, so no message moved. The rules' tests draw maps with
  `marksOf(rows)` in `MapFixture.kt`; `BattlemapWrittenRowsTest` moved to `dnd-files` as `MapRowsTest`.
- The two gaps (test rework, "the battle map"): two bad monster starts, one in a wall and one off the map, are each
  found, and one bad party start written twice is found twice (oracle `<scratchpad>/t2/oracle-t2-starts.ts`, the
  content schema's own check, `oracle-starts.out`). A row too many is found before a row of the wrong length
  (`oracle-t2-rows.ts`, `oracle-rows.out`), and a map too narrow before a side with no start (the schema's key order).
- Mutation (`m4a.py`, `m4a.out` on `MapRowsTest` and `BattlemapsTest`; `m4b.py`, `m4c.py`, `m4b.out` on the rules'
  grid tests): 30 and two controls. 27 killed, two of them once the order tests above were added, and the two lights
  by `LightTest`. Two crash the test run instead of failing a test, as before: a start open past the map's columns
  or rows makes the walk endless. One is equivalent: handing back the map read when its rows are wrong, since the
  flaws already told refuse the entry.
- After review: a square marked off the map (a row written too long, or a row too many) is no part of its ground:
  `Battlemap.of` keeps only marks on the grid, so the rules never hold terrain off their own map. `BattlemapTest` (a
  mark past the last column and one past the last row, of each kind) and `BattlemapsTest` (a row past the last column,
  told as a whole). Mutation (`m6.py`, `m6.out`): 6 and a control, each kind left unfiltered, all 6 killed.

Part 5, a character's numbers (owed by D5, D9a and D24a): `Character` implements `Numbers` itself, in place of the
object it held, so a formula reads a character as it reads a stat block's `Stats`; `Actor.numbers` gives the character
or the stat block. No behaviour changed. Mutation (`m5.py`, `m5.out`): 4 and a control, all 4 killed (a class level of
0, no scaling numbers, a spell save DC one higher, a character read as its stat block). Coordinator's call: `Term.ClassLevel`
keeps its `ContentId`, a deliberate choice. Retyping it to `CharacterClass.Id` makes `formula` import `character`,
which imports `formula`, a package cycle the architecture check refuses, and moving the class id out of `character`
would break rule 10's nesting. D9a's owed `Numbers` half is done (part 5); its `ClassLevel` half is closed by this
choice, not owed.

Part 6, the coordinator's calls and the validator's gap:
- `ItemDescriptionReadTest` pinned only that a weapon has no sort or rarity; a tool row and an armour row now pin
  that each has neither (the mutant giving a tool gear's `adventuring` sort survived before and is killed now).
- D29b2a's `hitPointGain` that differs from the rule is not told for now; moved to D46.
- D29b2a's reprints: today's behaviour pinned in `ReprintPlayedTest` (2); leaving them out of what plays is owed to
  the books slices.

**RQ3: the readers' refusals over the books (2026-12-19).** From `re-roll-coord/REMAINING.md` RQ3 and
`books-requests/broken.txt`: the check-pack of the books-fidelity branch (#281, which reads a plugin needing a world
plugin without it) refused 154 things over the 48 plugins that the content schema reads. Counted by merging each commit
into a scratch worktree of this branch with `claude/books-fidelity` merged and the books linked in, and diffing the
refusal lines. Saves: no change (content, never stored).

A1, a stat block that prints no creature type (19 stat blocks, and 14 references to them): `creatureType` is
optional and `Monster.creatureType` is null when it is not written. Study is its one reader: a foe with no type is
studied with History, as with a Giant or a Humanoid (oracle `<scratchpad>/rq3/oracle.ts`: the study skill of a goblin
warrior with its type taken out is History). Tests: `MonsterFlawsTest` (the refusal pinned before is now two: read
without a type, told nothing), `StudyChoiceTest` (a made-up goblin with no type, `test:monster/untyped`). Refusals:
154 before, 121 after.

A2, a bonus to checks that rolls a die (32 passives of 15 feats' features, the Marks' d4 among them, and the 15 feats
naming them): a check bonus's amount reads `bonus` when it rolls nothing and may leave it out when it rolls dice; the
dice and each other way of rolling them (`dieSize`) are told and the modifier left out, as before for dice beside a
bonus. `Passive.CheckBonus` stays a `Formula`: playing a die on a check draws dice the rules do not draw yet. An amount
of neither still misses its bonus; the lasting `damageBonus` keeps `FLAT_AMOUNT` as it was. Tests:
`FeaturePassivesTest` (a d4 alone and a d4 of a scaling size, each told, and the passive left out). Refusals: 121
before, 74 after.

A3, a weapon that fires ammunition and prints no range (the 9 PHB ranged weapons): it fires out to 80 feet with no
long range beyond it (oracle `<scratchpad>/rq3/oracle.ts`: a longbow with its range taken out reaches 80 feet and
names no normal range). Deviation: that is the content format's stand-in, not the rule text, which prints each
weapon's range; the real fix is the data, asked of the books session (each PHB ranged weapon's `range`, a key the
content format has). A thrown weapon that prints no range is still refused, ammunition or not, as it would be thrown
as far. Tests: `EquipmentReadTest` (a bow with no range: 80 feet, no normal range), `EquipmentFlawsTest` (the refusal
pinned before is now read; a thrown weapon, and one thrown and firing, with no range refused). Refusals: 74 before, 61
after (the 9 weapons and 4 references to them).

A4, dice as many as an ability's modifier (`diceCount: mod:wis`, phb:feature/druid-circle-of-the-sea-wrath-of-the-sea, four activations):
told at `diceCount`, as the other ways of rolling dice the rules do not play are; any other word still goes to the
scaling numbers and is refused when it is none (`mod:luck`). Owed: playing it (the modifier, at least 1, as the
count) widens `Amount.Rolled` and `Numbers`, which nothing here needs, since that feature's `afterUse`, `oncePerTurn`
and forced move leave it out anyway. The whole amount is left off where it is told, bonus and all, since one set of
the dice would give less than is written: an activation's healing and damage already were, by their own guard, and
an item's `healing`, which has none, now is too. Tests: `FormulaTest` (told; an item's healing left off, with and
without a bonus; an unknown ability refused). Refusals: 61 before, 55 after (the 4 and the subclass's 2 references to
the features).

A5, a feature's healing to half the target's own Hit Point maximum (`halfMax`, arcana-unleashed:feature/wizard-transmuter-master-transmuter, its amount
written empty): told at `halfMax`, its amount left unchecked (and told when it writes something), as a spell's healing
to the full maximum already is; the activation is left out. An empty amount with no `halfMax` is still refused. Tests:
`HalfMaxHealReadTest` (4). Refusals: 55 before, 52 after (2 and the subclass's reference).

A6, an activation reaching creatures within 0 feet (a stat block's bonus action that reaches its own space): `REACH`
tells a range of 0 at `range`, as it tells a range written as a word, so no reach of 0 feet is ever made and a stat
block's attack never reaches less than 5. A range below 0 is still refused. Tests: `ReachRangeReadTest` (4).
Refusals: 52 before, 52 after: the stat block's refusal clears, and with its plugin read, an adventure fielding one of
its stat blocks that plays nothing (`ravenloft-horrors-within:monster/wereraven`, told whole) is found, as it could not
be while the plugin was refused. That one is a stat block the rules do not play yet, not a reader's refusal.

A8, what a scene's check acts on (`about`, 35 checks of 10 book adventures): told at `about`, and the check plays as
written, so the adventure opens. Deviation from the rule `StoryPart` keeps (a piece whose absence changes a roll refuses
the part): `about` changes a roll only through what deals with it, a tool's proficiency (a tool's `handles`), a
spell's or an item's aid (`sceneAid`, a chance aid), each of which the rules do not play and tell where it is written;
nothing the rules play reads it. The words are checked against the fifteen the content format knows (`lock` to
`way`), and a check with any other is still refused. A check paired with another ability or made with a creature
still refuses. Tests: `StoryPartsNotPlayedTest` (told and opens, plays as the same check without it, an unknown word
refused; each of the fifteen words read and the check played; the pairing and the creature kept). Refusals: 52 before, 18 after: the 35 clear, and with its scenes read,
an adventure fielding a stat block the rules do not play (`astarions-book:monster/vampire-infernalist` in rats-run) is
found, a rules gap as in A6.

A11, an encounter fought in sunlight (`sunlight: true`, red-wizards-gambit's plaza): told at `sunlight`, and the fight
plays as the same fight out of it. Deviation from `StoryPart`'s rule, as in A8: sunlight changes a roll only through a
stat block's sensitivity to light (`lightSensitive`) and an activation only in sunlight (`whileIn`), both told where
they are written; nothing the rules play reads it (the plaza's two stat blocks have neither). `sunlight: false` is
still refused. Tests: `StoryPartsNotPlayedTest` (told and opens; the same fight out of it; `false` refused). Refusals: 18 before, 16
after (the encounter and the scene naming it).

Left for later: A7, an item id a magic item's variant derives (`dmg:item/dagger-of-venom--1--dagger` and two more in
red-wizards-gambit), is its own slice. A9, a scene's check by a dungeon feature (five checks: deadfall's three,
frozen-sick's and lamordia-adventure's one each), needs a reader of the dungeon-features kind and the check resolved
against the rulebook, since a check is read with no other entry at hand: left for the kinds slice. A10, the story's
`sceneDamage`, `environment` and `grantOption` (6 places), stays refused until D42 and D43 play them (coordinator's
call, 2026-12-19): telling them would need an effect that does nothing, which a save stores, and leaving them out
changes what the party ends with. A refused effect is replaced by a stand-in for that one effect, not the whole scenes
file; the finding names only the file because an effect has no scene id of its own.

Mutation (`<scratchpad>/rq3/mut/`, `m1.py` and `m2.py`, `m1.out` and `m2.out`): 33 mutants and two controls, counted in
the slice's classes (`MonsterFlawsTest`, `FeaturePassivesTest`, `SharedKeysToldTest`, `EquipmentReadTest`,
`EquipmentFlawsTest`, `FormulaTest`, `HalfMaxHealReadTest`, `ReachRangeReadTest`, `StoryPartsNotPlayedTest`,
`StudyChoiceTest`). 32 killed, the controls survived. Killed once a test was added: an empty `about` read
(`StoryPartsNotPlayedTest`). One is equivalent: a check bonus's modifier kept with dice beside its bonus, since the
passive's own reader leaves out a modifier with anything told; `CHECK_AMOUNT` no longer repeats that check, and
`FeaturePassivesTest` pins a die beside a bonus left out.

Owed (none of the receiving slices has a section here yet, so each is listed here and in `re-roll-coord/REMAINING.md`
terms):
- D42 (tools) and D43a (scene aids), and whichever slice plays a chance aid: what a check acts on (`about`) is told
  and the check plays without it, so nothing refuses to remind them; each must start reading `about`, and the skill's
  own obstacles beside it (Persuasion's `influence` and the rest), when it plays what deals with them.
- Whichever slice plays a stat block's `lightSensitive` or an activation's `whileIn: sunlight` (the monster lanes, D32
  for light): an encounter's `sunlight` is told and the fight plays, so it must start reading it then.
- A die on checks (A2: a check bonus of dice, `dieSize` among them): the slice that draws dice for a check bonus (D44's
  feats and the Marks).
- Healing to half the target's own maximum (A5, `halfMax`): with D33's leaf effects.
- An activation within 0 feet (A6): with D32's areas, as reaching what shares the user's space.
- Dice as many as an ability's modifier (A4): with D44's classes (phb:subclass/druid-circle-of-the-sea), widening `Amount.Rolled`'s count.

Refusals at the end, over the 48 plugins: 154 before, 16 after. Left: 3 for A7, 5 for A9 (each a `feature:` check, of
`dmg:dungeon-feature/secret-doors`, `locked-door` and `portcullises`), 6 for A10, and 2 adventures fielding a stat block
the rules do not play (A6's and A8's, found once their plugins read). The shipped plugins' told lines are unchanged
(5050 before and after), so no seed of `SmartPlayParityTest` moved and the bot's bands cannot.

**RQ4a: closed-set names and folder kinds public for the importer (2026-12-19).** From `re-roll-coord/REMAINING.md`
RQ4, requests R5 and R3 of the books session's importer port plan (#282, `audit/importer-port-plan.md` section 6).
`dnd-files` now has a small public API so the Kotlin importer spells words and ids the same way the readers do.
Everything else in `dnd.yaml` stays internal. No behaviour changes: saves, parity and `DndBlackBoxPartsTest` are
untouched.

The API, in package `com.yonatankarp.reroll.dnd.yaml`:

```kotlin
object DndWords {
    val abilities: List<String>      // str, dex, con, int, wis, cha
    val damageTypes: List<String>    // the 13, lowercase
    val conditions: List<String>     // the 14; exhaustion is not one
    val spellSchools: List<String>   // the 8
    val sizes: List<String>          // tiny to gargantuan, smallest first
    val creatureTypes: List<String>  // the 14, lowercase
}
object DndFiles { val folderKinds: Map<String, String> /* folder to id kind, e.g. spells to spell */ ; ... }
val UNPLAYED_FOLDERS: Set<String>    // public already: the 38 folders of kinds not read
```

There is one source for each set. The internal `Words` the readers use now also holds the schools, the sizes and the
creature types, which were private copies in `SpellFile`, `SpeciesFile` and `MonsterFile`. `DndWords` is read from
`Words`. A species' sizes (Tiny to Large) and the sizes a stat block plays (Small to Large) are slices of `Words.sizes`,
so each refusal names the same words in the same order as before. `folderKinds` is D&D's definition's `contentKinds`,
the map the content reader checks ids against, with each `ContentKind` given as its id prefix.

Each list matches the oracle (`rq4a/oracle-rq4a.ts`, `.out`): TS `ABILITIES`, `DAMAGE_TYPES`, `ConditionSchema`,
`SpellSchoolSchema`, `SIZES`, the species size enum and `CREATURE_TYPES`. The oracle's 50 folders are the 12 of
`folderKinds`, each with the same prefix, plus the 38 of `UNPLAYED_FOLDERS`.

Tests: `DndWordsTest` (14) reads every word of each set at a reader that reads it, and none is refused. It writes a word
outside the set and checks that the refusal names exactly the public list. Abilities are read at a background,
damage types at a stat block's attack, conditions and schools at a spell, sizes at a stat block and a species, and
creature types at a stat block. It also pins the sizes' order. `FolderKindsTest` (4) pins the map, checks that every
id the SRD ships in a folder carries that folder's kind, checks that an id of another kind is refused with the
folder's kind named, and checks that no folder with a kind is an unplayed folder. `Shelf.kt`'s `SRD52` is no longer
private. Mutation (`rq4a/mutate.py`, `mutants.out`): 34 and a control. 33 were killed by the two classes. The survivor
reads a creature type without lowering its case. `MonsterFlawsTest`'s `a creature type is read in any case` should
kill it, since it reads `Fey`. That run was not made: a permission check blocked the command, so this is reasoned.

Owed (to R1, C3 and the importer):
- The importer writes 7 folders (tables, lookups, bastions, traps, hazards, poisons and budgets) that are among the 38
  `UNPLAYED_FOLDERS`. Kotlin has no id kind for them, because no reader reads them. TS's prefixes (`table`, `lookup`,
  and so on, in the oracle's output) have no Kotlin home yet. They belong with R1, when those folders get readers that
  check ids. This slice invents none.
- A stat block's action whose resolution is not an attack (a save, as a roar's) is told whole, and its inside is not
  read. A wrong word there (a condition, a save's ability) is therefore not refused. Validating a draft through
  `DndFiles.entry` checks words only where the readers read them. This is R1's concern.

**M1: a stat block's saving throw proficiencies (2026-12-19).** From `re-roll-coord/REMAINING.md` M1 and #296's first
box. A stat block's `saves` is read (`MonsterFile.kt`) into `Monster`'s saves, a set of abilities, and
`Monster.saveModifier(ability)` is the ability's modifier plus the proficiency bonus where the save is printed.
`Actor.saveBonus` (`system/SavingThrow.kt`) reads it for a monster, so every saving throw a monster makes, the judge's
odds of a save (`Threat.kt`) and the Dexterity-or-Strength pick against a grapple (`Grappling.kt`) take it, with
Exhaustion and items as before. Oracle `<scratchpad>/m1/oracle-m1.ts` (`oracle-m1.out`, `bonuses.ts` `saveBonus` over
`deriveStats`): a goblin warrior made up proficient in Dexterity saves Dexterity at +4 and Constitution at +0, and at +0
with two levels of Exhaustion; the reader's test stat block (Dexterity 14, Constitution 12) at +4 and +1 with `saves:
[dex]`, +2 and +1 without; the aboleth's printed four at +3, +6, +8 and +6. A save of an ability the content format does
not name is refused. Saves: no change (content, never stored).
- Deviation (rule 5): `Monster`'s `saves` defaults to none, as most stat blocks print none and some 20 construction
  sites in the rules' tests build stat blocks without them; the reader always passes what it read.
- Tests: `MonsterSaveProficiencyTest` (3), `MonsterSavesTest` (3), `MonsterNotPlayedTest` (features told, saves not),
  and `MonsterSeen` now compares each save's modifier, so `MonstersTest` fails a reader that drops them.
- Mutation (`<scratchpad>/m1/mut/`, `p.py` and `f.py`, `p.out` and `f.out`): 13 and two controls, counted in
  `MonsterSaveProficiencyTest`, `SavingThrowTest`, `MonsterTest`, `MonsterSavesTest`, `MonsterNotPlayedTest` and
  `MonstersTest`; all 13 killed, the controls survived. Fewer than 25: the slice is four lines of rules and one of
  reading, and every distinct defect of them is there.
- Not played over the shipped plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 5050 before, 4928 after, the 122 stat
  blocks' `saves`; no other line changed. The one `saves` line left is a spell's (`spells/core.yaml` 148, a modifier's
  `on: saves`), not a stat block's. No shipped adventure fields a stat block printing saves (the goblin warrior, the
  goblin chief and the commoner print none), so `SmartPlayParityTest` kept 132/130/128 and the bands are unchanged
  (goblin-ambush 0.0/1.0/4.5%, haunted-house 0/0/0%).
- Queued as its own slice: #279, a defence against nonmagical attacks only, with a magical flag carried on damage, which
  `REMAINING.md` folds into M1: srd52 ships none (all 228 are in the books), and #279 is effort M. It stays told at
  `nonmagical` until then. The companions' `saves` (D37) and Legendary Resistance (D39a) read this set when they come.

**M2: a stat block's condition immunities (2026-12-19).** From `re-roll-coord/REMAINING.md` M2 and #296's second box,
with D13's and D21's owed `immuneToCondition`. A stat block's passive `conditionImmunity` is read (`MonsterPassiveFile.kt`,
`MonsterTrait.ImmuneToCondition`) into `Monster`'s condition immunities, one condition each; one held only while the
monster is Bloodied (`bloodied: true`) is told and left out, as the other passives' `bloodied` is. `Actor.immuneTo`
(`system/ConditionImmunity.kt`) is the rules' one check: a monster whose stat block prints the immunity; a character is
immune to none. Saves: no change (content, never stored; no event kind changed, an immune creature's events are fewer).
- Where a condition is given, an immune creature is not given it, after the save is made as before (oracles
  `<scratchpad>/m2/oracle-a.ts`, `oracle-b.ts`, `oracle-c.ts` and their `.out`, over goblin warriors made up immune to
  one condition each, `lib.ts`): Ray of Sickness's hit deals its 2d8 Poison and leaves no Poisoned (`riderOf`); Sleep
  leaves nothing on a creature immune to Incapacitated (`afflicted`, each of a spell's conditions filtered); a sleeper
  immune to Unconscious failing its save again has Sleep ended and nothing added (`savedAgain`: the old effect ends, as
  for any worse condition); Command's Grovel on a creature immune to Prone leaves only the halt (`commanded`, which now
  takes the rulebook).
- The party's judge counts nothing for a condition the target is immune to (`oracle-worth.ts`, `oracle-worth.out`): a
  spell attack's rider (`riderWorth`, the ray at a goblin immune to Poisoned is worth 0.8170903125000004, its damage
  alone), a save's conditions (`afflictedWorth`, Sleep at a lone goblin immune to Incapacitated is worth 0, as it is in
  the oracle) and Grovel's Prone (`commandWorth`). Command's price is the deliberate one of D30l2, so its value is the
  rule's: Grovel at a goblin immune to Prone is worth the halt alone, 0.686165930419922, the same as Halt at a plain
  goblin (`PartyCommandTest`).
- Deliberate differences (old-engine bugs, the owner's standing rule): a Grapple, a Shove that knocks Prone and Topple
  give their condition to a creature immune to it in the old game (`oracle-c.out`: Grapple and Shove at goblins immune
  to Grappled and Prone; Topple's mastery checks nothing either), against the rule that an immune creature is not
  affected. Here the save is made as before and a failure leaves nothing, so the dice are drawn alike. The Shove's
  Prone and the Grapple are still offered against an immune foe (no policy picks either at one).
- Tests: `ConditionImmunityTest` (4), `ConditionImmunityTacticsTest` (4, one a goblin's Grapple at the fighter, who is
  immune to nothing), `ConditionImmunityWorthTest` (3), `MonsterConditionImmunityTest` (3); `MonsterSeen` compares the
  immunities, so `MonstersTest` pins the xorn's and the Avatar of Death's (`SrdMonsters` now prints them);
  `PlayedKindsTest` plays 18 of the 262 kinds of passive (17 before); `MonsterPassivesTest`'s told row is regeneration
  now. The made-up goblins (`ConditionImmuneFixture.kt`, `test:monster/immune-to-<condition>`) are in the arena's, the
  party's and the masteries' rulebooks; the fixture reads no other fixture file, as one that did failed to initialize
  when a test touched it before the arena's.
- Mutation (`<scratchpad>/m2/mut/`, `p.py` and `f.py`, `p.out`, `p2.out` and `f.out`): 26 and two controls, counted in
  the slice's classes; all 26 killed, the controls survived. Two needed a second run: a character checked against a
  stat block (killed once the goblin's Grapple at the fighter was added) and the ended effect dropped for a sleeper
  immune to Unconscious (first written so it did not compile).
- Not played over the shipped plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 4928 before, 4596 after, the 332 stat
  block passives; no other line changed. The 12 `conditionImmunity` tells left are modifiers that spells and a feature
  give (Freedom of Movement, Protection from Evil and Good, Calm Emotions, Mind Blank, Gaseous Form, Heroes' Feast,
  Heroism, and the druid's Nature's Ward), none of which plays for other reasons. No shipped foe prints an immunity, so
  `SmartPlayParityTest` kept 132/130/128 and the bands are unchanged (goblin-ambush 0.0/1.0/4.5%, haunted-house 0/0/0%).
- Deviation (rule 5): `Monster`'s `conditionImmunities` defaults to none, as most stat blocks print none and the rules'
  tests build stat blocks without them; the reader always passes what it read.
- Owed: an immunity a spell's or a feature's modifier gives (with its `creatureTypes`), to the slices that play those
  spells (D33, D35) and Nature's Ward (D44); a passive held while Bloodied (M10, with the other Bloodied passives); an
  edge or an effect `immuneWith` a condition, and an area's `zoneImmune`, to their families (D32, D33); the 2024 Sleep's
  automatic success for a creature immune to Exhaustion, which needs the `noExhaustion` passive (M10).

**M3: a stat block's actions of limited use (2026-12-19).** From `re-roll-coord/REMAINING.md` M3 and #296's third
box. An action whose cost spends a use of a pool besides the action (`cost: [action, { resource: … }]`) is of limited
use: `Monster.Action.uses`, a `Recharge` (the pool and the d6 it comes back on, 2 to 6, one use) or a `PerDay` (the pool
and its uses, back only after a Long Rest, which no monster takes). The reader (`MonsterActionFile.kt`) reads `recharge`
and `perDay` on every action whose cost names a pool, played or not, and the action plus one pool is a cost it plays, so
neither key nor that cost is told on an action left out for another reason; an action naming neither is used once, as
the old game counts it (`perDay ?? 1`). Told and left out: a `recharge` or `perDay` with no pool in the cost, an action
printing both, and a cost of two pools. Saves: no new kind; a use spent and given back are `ResourceSpent` and
`ResourceRestored` (all) of the pool's name, as a feature's are.
- Rules (`system/MonsterUses.kt`; oracles `<scratchpad>/m3/oracle-a.ts` and `oracle-b.ts`, `.out`, over the ape and a
  goblin warrior made up with its Scimitar used twice a day): `KnownAction.Cost.ActionAndUse` is such an action's cost;
  it is afforded, so offered and counted in the threat, only with a use left (`canAfford`, which now takes the
  rulebook); taking it spends the action, then one use, before its roll; the monster's farthest reach when it steps
  toward a foe counts only an attack with a use left (`stepToward`, as the old policy's `canAfford` filter does: the ape
  with its Rock spent walks in, with it to hand it throws). At the start of each of the monster's turns, each of its actions
  that recharges and is spent rolls a d6 in the order printed, given back on its number or more; nothing is rolled for
  one not spent. The exact order as a turn passes (`finishTurn`): what the ending creature's effects deal it, its saves
  again, its halts and the other effects that end with it, `TurnAdvanced`, what runs out as the turn passes and what ran
  out on a turn passed over (no dice), then the starting monster's d6s, the only draw at a turn's start, before its
  first choice. A dead monster is passed over, so it rolls none; a stand-off that ends the fight as the turn passes
  starts no turn and rolls none; a monster comes into a fight with nothing spent, so the fight's first turn has nothing
  to roll for.
- The threat reckoned free of what a creature spends (`Reckoning.Free`) leaves such an action out, as it leaves out a
  levelled spell (oracle: the twice-a-day goblin beside the fighter threatens 1.7325 with its Scimitar, 0.51975 freely
  with its Shortbow at Disadvantage).
- A Multiattack routine is made of the attacks of unlimited use alone, as in the old game (an ape made up to print "one
  Fist attack and one Rock attack" makes its Fist alone, `oracle-b.out`).
- Deliberate difference (old-engine bug, the owner's standing rule): a recharge's d6 is rolled at the start of each of
  the monster's turns, as the rule says (`sources/srd52/text/11-monsters-and-animals.txt`, Recharge X–Y: "At the start
  of each of the monster's turns, roll 1d6"). The old game rolls it as the monster's turn ends (its own code calls that
  a shortcut), between the monster's saves again and its halts ending. The draw moves past the turn passing, so a
  seeded fight with a spent recharge draws in another order; no shipped foe has one, so the parity seeds and golden
  saves do not move. A monster killed between its turns no longer rolls for its spent action.
- Deliberate difference (old-engine bug, the owner's standing rule): one use of an action of limited use makes one
  attack. The old game gave it no routine and repeated it as many times as the Multiattack's count (`oracle-a.out`: the
  ape's Rock thrown twice for one use, the second roll on the next d20). The ape's threat is unchanged by it here (two
  Fists, 4.0425, beat one Rock either way, so the old figure with the Rock spent stands for both).
- Tests: `MonsterRechargeTest` (9), `MonsterPerDayTest` (5), `MonsterRechargeTacticsTest` (4), `MonsterLimitedUseTest`
  (3), `MonsterLimitedUsesReadTest` (9; a recharge on a 1 and on a 7 refused); `MonsterActionsTest`'s two tells of a spent use moved there or renamed;
  `MonsterSeen` compares each action's uses, and `MonstersTest` reads the ape (`SrdMonsters.ape`, now in
  `SRD_MONSTERS`). The made-up goblin (`LimitedUseFixture.kt`, `test:monster/twice-a-day`) is in the arena's and the
  judge's rulebooks.
- Mutation (`<scratchpad>/m3/mut/`, `p.py` and `f.py`, `p.out`, `p2.out` and `f.out`): 30 and two controls, counted in
  the slice's classes; all 30 killed, the controls survived. Two needed a test first: a cost of two pools read as one
  of limited use, and the recharge rolled for whoever's turn ends. A guard against a character's printed action was
  removed rather than kept untested: only a stat block knows an action by its printed place. The fix round moving the
  d6 to the turn's start (`<scratchpad>/m3fix/mut/`, `mutate.py`, `p.py` and `f.py`, `p1.out`, `p2.out`, `p3.out` and
  `f.out`): 24 and two controls; all 24 killed, the controls survived, each with its killing class recorded:
  `MonsterRechargeTest` for the 15 placements of the roll (never, for the ending creature, before the saves, between
  the saves and the turn passing, at both ends, on a stand-off, before the stand-off check, for the next in the order
  rather than the next alive, the dead given turns, the unspent rolled either way round, above the number, one below
  it, one use given back, a character rolling), `MonsterLimitedUseTest` for the domain's floor of 1, and
  `MonsterLimitedUsesReadTest` for the reader's floor of 1 and its floor unset (two), with RQ1's six. One needed a test
  first: the domain's floor (`a recharge on a 1 is refused`). The d6 moved before what runs out as the turn passes,
  but after the stand-off check, draws the same dice and changes only the order of events no test pairs, and is not
  counted.
- Deviation (rule 5): `Monster.Action`'s `uses` defaults to none (an action used every turn), as the rules' tests build
  actions without it; the reader always passes what it read.
- Not played over the shipped plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 4596 before, 4275 after: the 96
  `perDay`, the 85 `recharge` and the 140 `cost` tells of an action and a pool; no other line changed. Two attacks
  play that did not (the ape's Rock, the Minotaur of Baphomet's Gore); every other limited action is a save, an
  automatic effect, a reaction or a Bonus Action, left out for that (M5, M6, M8, D31). No shipped foe has one, so
  `SmartPlayParityTest` kept 132/130/128 and the bands are unchanged (goblin-ambush 0.0/1.0/4.5%, haunted-house
  0/0/0%).
- Owed: a cost's `count` (more than one use at once) stays told; the Bonus Action costs (84) wait for M8; a use given
  back at a rest or at Initiative is a feature's (D23), not a stat block's.

**RQ1: an attack's damage while its monster is not Bloodied (2026-12-19).** From `re-roll-coord/REMAINING.md` RQ1, the
books session's request: a monster attack's resolution may print `altDamage: { when, damage }`, the higher figure a
stat block prints for an occasion, taking the place of the printed part of each of its types. No shipped content
carries it yet (the srd52 swarms print their Bloodied dice, cc1526809), and the old game has no such key, so the
expected values come from the rule (a creature is Bloodied at half its Hit Points or fewer) and from stand-ins the old
game does read: a swarm of rats made up to print its Bites at 2d4 (what it deals while not Bloodied) and one at 1d4
(oracle `<scratchpad>/rq1/oracle.ts`, `oracle.out`: 7 from 3 and 4 on 2d4, 3 from 3 on 1d4; threat 1.05 and 0.525 to
the fighter). Saves: no change (content, never stored).
- `when: notBloodied` plays: `Monster.Action.unbloodiedDamage`, the printed damage with each part of `altDamage` in
  place of the printed part of its type, read by `MonsterActionFile.kt`; `Monster.actionsAt(hp)` gives the attack that
  damage while the monster has more than half its Hit Points, and `Actor.knownActions` asks for it at the creature's Hit
  Points now, so the hit, the half damage of a miss, the threat and the policy all read it. A stat block of 15 Hit
  Points is Bloodied at 7, not 8.
- `when: targetBloodied`, `advantage` and `charge` are told at `altDamage.when` and left off as a rider, so the attack
  plays as printed; a part of a type the attack does not print is told at `altDamage.damage` and left off the same way,
  as is an `altDamage` where either it or the printed damage lists a type more than once, which leaves no one part to
  take the place of another; any other occasion is refused.
- Deviation (rule 5): `Monster.Action`'s `unbloodiedDamage` defaults to none (the same damage either way), as the
  rules' tests build actions without it; the reader always passes what it read.
- Tests: `UnbloodiedDamageTest` (5, the unhurt and the Bloodied threat each its own), `UnbloodiedActionsTest` (2),
  `MonsterAltDamageReadTest` (7, a type listed twice in the `altDamage` and in the printed damage); the swarm made up
  for them (`SwarmFixture.kt`, `test:monster/swarm-of-rats`) is in the arena's and the judge's rulebooks.
- Mutation (`<scratchpad>/rq1/mut/`, `p.py` and `f.py`, `p.out`, `f.out` and `f2.out`): 13 and two controls, counted in
  the slice's classes; all 13 killed, the controls survived. Fewer than 25: the slice is a few lines of each. One needed
  a test first: half of an odd Hit Point maximum rounded up (killed by the 15-Hit-Point swarm). The fix round's six on
  a repeated type (either check dropped, both never or always, joined by "and", checked after the swap) were all
  killed by `MonsterAltDamageReadTest` (`<scratchpad>/m3fix/mut/f.out`).
- Not played over the shipped plugins: 4275 before and after (no content carries it). `SmartPlayParityTest` kept
  132/130/128 and the bands are unchanged (goblin-ambush 0.0/1.0/4.5%, haunted-house 0/0/0%).
- Owed: the told occasions (a Bloodied target, Advantage, a charge) with their families (M9 edges, D40 movement), once
  data carries them.

**A9: a scene's check against a dungeon feature (2026-12-19).** From `re-roll-coord/REMAINING.md`'s priority block
(the Kotlin check-pack over the books at 0 issues) and RQ3's A9. Five book checks name a dungeon feature in place of a
skill (`check: { feature: dmg:dungeon-feature/secret-doors, dc: 18 }`): deadfall's three, frozen-sick's and
lamordia-adventure's one each. The check-pack refused each as a check not written in any allowed way.

- Read: the `dungeon-features` folder is now a kind the rules read (`dungeon-feature`), out of `UNPLAYED_FOLDERS`
  and into `CONTENT_KINDS` and so `DndFiles.folderKinds` (RQ4a's public API: one folder moves from the one set to the
  other). `DungeonFeatureEntry` keeps the feature's `FeatureCheck`, or none: its skill where it names one of its own
  ability (`WithSkill`), else its ability's plain check (`OfAbility`). Its name, source, page, library, text and
  automation are checked and not kept, since no reader needs them; it names no other entry, as the oracle's kind
  names none. A scene's check `{ feature, dc }` reads as `DndCheck.AgainstFeature`, with a DC of at least 1.
- Played: `DndCheck` splits into `Rolled` (`OfSkill`, `OfAbility`) and `AgainstFeature`. The rulebook holds each
  feature's check (`Rulebook.of(featureChecks = ...)`, put together from the shelf), and `decideCheck` rolls
  `rulebook.rolled(asked)`: a feature's check against the scene's DC, reported as that skill's or ability's check, so
  no event or save changes. The rolling code (`rollCheck`, `checkedInAFight`, `readingCheck`) takes `Rolled` only, so
  its `when`s stay exhaustive without a feature case. Oracle (`<scratchpad>/a9/oracle.ts`, `.out`): the oracle's
  `featureCheck` turns a feature with Perception and Wisdom into `{ skill, ability, dc }` (the skill's check, as its
  ability is the skill's own), one with Constitution alone into `{ ability, dc }`, and one with no check, or an id no
  content holds, throws.
- Told, deliberate differences: a feature's `about` is told at `check.about` and the check plays without it, as A8
  tells a scene's. Its `tool` is told at `check.tool` and the check plays as its skill's: the oracle makes it a tool
  check (`needs: true`), failed outright with no roll (`toolMissing`) when the character has no such tool, and with
  the tool's proficiency (its bonus, or Advantage with the skill's too) when it has. The rules have no tool checks or
  tool proficiencies yet (D42), so frozen-sick's locked door is Sleight of Hand at DC 15 for every character
  (owner's call, 2026-12-20: kept until D42's tool checks replace it). A skill
  beside another ability than its own (none in the books) is told at `check.skill` and the ability's plain check
  played, as the oracle plays it without the basic-rules-2014:variant-rule/skills-with-different-abilities variant rule.
- Same as the oracle, recorded: a scene's check names no content (the kernel's `Check` has no references, and the
  adventure keeps its checks inside the story module), so a check against a feature the content does not hold, or
  one with no check, is found only when it is rolled, and `rolled` throws there, as the oracle's `featureCheck` does.
  Finding it as the run is put together needs the story module to show its checks, a kernel or story change.
- Tests: `DungeonFeaturesTest` (11: each check shape, none, the paired skill, `about` and `tool` told, the refusals of
  a missing ability, an unknown obstacle, a wrong automation and a missing source and text, a whole feature told
  nothing), `ChecksTest` (2 more: the feature and DC read, a DC of 0 refused), `StoryPartsNotPlayedTest` (a check with a
  tool alone is still refused), `FolderKindsTest` and `DndDefinitionTest` (the map gains the folder), `FeatureCheckTest` in the rules (4: the
  fighter's Perception at the scene's DC and one above it, a Constitution check, a feature with no check throws, each
  roll from the seeds of `SceneCheckTest` and `ArmourCheckTest`), `FeatureChecksAssembledTest` (1: a feature in an
  adventure's own folder, put together and rolled, is the skill's check on the same dice).
- Mutation (`<scratchpad>/zero/mut/`, `mutate2.py`, `a9.py`, `a9.out`): 28 mutants and a control, counted in the
  slice's classes. All 28 were killed and the control survived. One more survived and was removed from the code: a
  check of a feature's own check read well, which the reader's flaws already refuse.
- Check-pack over the 45 plugins with the books: 16 issues before, 11 after (the five feature checks). The told
  lines change only in dmg: the folder's one line becomes the locked door's `about` and `tool` and the portcullis'
  `about`. The shipped plugins hold no dungeon feature, so `SmartPlayParityTest` keeps 132/130/128.
- Owed: the tool check (D42), which must start reading a feature's `tool`; a check against an environmental effect
  with a check (the oracle's `featureCheck` falls back to one, a Mirage's), when that kind is read; finding a check
  against no feature as the run is put together (a kernel or story change, owner's call).

**A7: a version of a magic item named by its id (2026-12-20).** From `re-roll-coord/REMAINING.md`'s priority block
and RQ3's A7. Red Wizard's Gambit's loot names three items no plugin declares: `dmg:item/dagger-of-venom--1--dagger`,
`dmg:item/potions-of-healing--2` and `dmg:item/weapon-1-2-or-3--2--longsword`. The oracle's equipment kind derives such
an item from the one it is a version of (`deriveItem`), found by id and never listed.

- The seam (owner's approval of each exact change, 2026-12-19 and 2026-12-20): content-yaml's
  `SystemFiles.derived(id, written, ids): Derived?`, null by default, where `Derived(from, written)` names the declared
  entry it is made from and its YAML. `readContent` asks it, after the twins, for each id the entries and the
  adventures name that no plugin declares, each once in the order first named, and reads what it gives through `entry`
  as an entry of its kind's folder, in the file of the entry it is made from and at that entry's place, which
  `readContent` keeps by id as it reads each file's items (`DerivedRead.kt`); no told value carries a place. The
  entries handed to it are those each plugin declares under its own ids, as the one replacing each plays, and the ids
  ranked by precedence, then by id. The library is unchanged: a derived entry is declared as any other, so it is found
  by its id; `Content.Read` holds it in `derived`, not in `entries`, as the oracle finds a derived entry and never lists
  it. `assembled(entries, adventure, derived)` shelves it with the rest, so the rulebook finds it by id, and hands its id
  to `Rulebook.of(unlisted = ...)`, so `startingGear` (and the recommendation and level picks that read it) never
  offers it, priceless as it is (the validator's finding: a named +1 plate was free starting armour). `InstalledDnd`
  passes `content.derived`, its one line. `Yaml.Mapping.of` and `Yaml.Sequence.of` let a system make YAML, copying
  what they are given. No kernel or story edit.
- D&D (`DerivedItem.kt`, `DndFiles.derived`): `<item>--<n>` is the item's nth version, counted from 1 (no `0`, no
  leading zero), and `<item>--<n>--<plain>` that version made as the plain item named `<plain>`; an item with no versions
  is its own first, with its name and bonuses, only made as a plain one. The version takes its name, rarity, bonuses,
  healing and the like; a version with a rarity of its own adds its magic lists to the item's. Its name is its own,
  else the item's with its bonus where the item's name prints `, +1` ("Blade, +2"), else the item's with its rarity
  ("Plain Charm (Uncommon)"). Made as a plain item, it is the first of the ranked ids of that name whose type the item
  may be made as (a weapon for a magic weapon, staff or wand; armour or a shield for magic armour), with no price,
  named "+2 Longsword", "Ward Coat (light, Chain Mail)" or "Venom Blade (Dagger)", the bonuses its own or the item's,
  the item's magic, and for a weapon `baseWeapon` and the item's riders. It is then read as written, so what the rules
  do not play of it (a weapon's attack bonus, `baseWeapon`) is told at the item's place.
- Deliberate differences: no version is made of an item writing `boundSpell` (the oracle's dmg:item/enspelled-staff, a spell
  named in place of the number), `evolving`, `damageType`, `addProperties`, `thrown`, `hitDamage`, `natural20`,
  `sworn` or `noStrength`, nor of a version writing `hitDamage`, so such an id stays an unknown reference; no
  reference-checked id of the books needs one. A derived entry keeps nothing of `replaces` or `playsAs`, which the
  oracle's derived entries carry and never act on.
- Oracle (`<scratchpad>/a7/oracle.ts`, `oracle2.ts`, `.out`): made-up items over SRD-shaped plain ones, each shape
  and each id that names nothing. Tests: `DerivedItemPartsTest` (8: the plain item of the plugin ranking first though
  its id sorts last, an item replaced, an item declared under another plugin's id, a version's curse, the item's
  bonuses where the version has none, a version's own magic lists, a magic weapon that returns, a version's own damage
  making no version), `DerivedGearAssembledTest` (3: held apart from the list, armour by id, no companion's starting
  armour on eight seeds), `StartingGearTest` (1 more: an unlisted priceless plate never a fighter's),
  `DerivedItemsTest` (13), each expected item the oracle's output written out in full and read,
  compared with its tells (`DerivedItems.kt`'s `ItemSeen`): the versions by number, a name printing its bonus, a
  weapon and the plain item of the plugin that leads, an item with no versions, armour as armour and as a shield, a
  bracketed name, a name of its rarity, a staff, fourteen ids naming nothing, the items not made yet, a version named
  twice made once, and the tells at the item's place.
- Mutation (`<scratchpad>/zero/mut/`, `a7.py` with `a7.out`, `fix2.py` with `fix2.out`): 43 mutants and a control
  over the derivation, counted in `DerivedItemsTest` and `DerivedItemPartsTest`, 41 killed; 6 over keeping derived
  items apart, counted in those, `DerivedGearAssembledTest` and `StartingGearTest`, all killed. Equivalent: the check
  that the item is a magic item, since an item the reader takes that is not one has no versions and no category a
  plain item is made for; and the first place kept for an id written twice, since a run with an id written twice is
  refused (declared twice, or not its own plugin's). A check that the id is an item's was dropped from
  `DndFiles.derived` as equivalent: the id's first part carries its kind. The validator's seven survivors (rank,
  replacements, a version's curse, the item's bonuses, a version's magic lists, a version's damage, `returning`) and its
  any-plugin declaration are each killed by `DerivedItemPartsTest`.
- Check-pack over the 45 plugins with the books: 11 issues before, 8 after (the three references). The told lines are
  unchanged by A7 (19793 on its first base, 19753 once R3's merge is under it): Red Wizard's Gambit is still refused for its `sceneDamage` and `grantOption` (A10). The shipped
  plugins name no version, so `SmartPlayParityTest` keeps 132/130/128.
- Owed: the versions not made (above), with the families that play those keys (D33/D36 magic items); the spell bound
  into an item (D36).

**D42 (A10): scene damage, environment and granted options (2026-12-20).** From `re-roll-coord/REMAINING.md`'s
priority block (the Kotlin check-pack over the books at 0 issues) and RQ3's A10, which left the story's
`sceneDamage`, `environment` and `grantOption` refused until they played. Oracle scripts in `<scratchpad>/d42/oracle/`
(`scene.ts`, `env.ts`, `.out` beside each), on the pinned oracle's `sceneDamage`, `environmentEvents` and grant step.

- Scene damage (`DndEffect.SceneDamage`, played in `system/SceneDamage.kt`): its hits counted first (a number, or dice
  of any sides as `1d3`), then each hit's dice plus its bonus, each at least 0, rolled once for all it catches: the
  player's character, or each living character of the party in the order they joined it. Each one caught makes the
  save, if any, then takes the whole, half rounded down, or none, through its defences and the party's share of
  damage, kept to its Hit Points and Temporary Hit Points less 1, as the oracle's shortcut keeps a member up outside a
  fight. It logs the save's `RollReported` and a `Damaged` (not critical, not massive), so no event kind is added.
  Damage a creature absorbs heals nothing, as the oracle's. A trap's `trap: true` is told: arcana-unleashed:item/thief-s-thimble's
  `trapShield` is not played (`KnownKinds`), so nothing takes the damage for its wearer.
- Environment (`DndEffect.Environment`, `system/Exposure.kt`): the `environmental-effects` folder is now a kind the
  rules read (`environmental-effect`), and `Rulebook.of(environments = ...)` holds each effect's `Environment`. The
  effect logs `EnvironmentEntered(effects)`, whose fold sets `DndState.ambient`: the party stays in the effects until a
  story puts it in others, or in none, as the oracle's `ambient`. Then, effect by effect, an exposure's saves for the
  hours, or the minutes where it counts minutes: each living character in turn, skipped when it resists or is immune to
  the damage named, after as many periods as its Constitution score where it has that grace, against the DC plus the
  step for each period after the first, a failure giving a level of Exhaustion (`exhaustionEvents`, so the sixth
  kills), until the exposure's most Exhaustion. The reader keeps `every`, `ability`, `dc`, `dcStep`, `graceCon`,
  `resist` and `maxExhaustion`.
- Granted options (`DndEffect.GrantOption`): the `supernatural-gifts` folder is now a kind the rules read
  (`supernatural-gift`), so a grant's reference resolves. The grant logs `OptionGranted(player, option)`, whose fold
  adds it to `Actor.granted`; nothing is granted before the player has a character.
- Told, and played without: an environmental effect's `check`, `weather`, `passives`, `except`, `fight`, `rest`,
  `breaks` and `tables`, and an exposure's `swimSpeed`, `armor` and `water`; everything a gift does (`passives`,
  `activations`, `resources`, `spells`, `freeCast`, `castsOnly`, `variants`, `choices`, `beasts`, `underwater`). A
  grant's `from` and `party` refuse the part. Both moves change no shipped plugin, which holds neither kind.
- Deliberate differences: an exposure's saves are made on the character as the last failure left it, with the
  Exhaustion it gave, and each effect's on the party as the effects before it left it, so a later effect's saves count
  an earlier one's Exhaustion and skip a character it killed (the oracle rolls every save, across hours and across
  effects, on the creature as the scene began, so a second hour's or a second effect's save ignores the levels gained
  before it; the SRD's Exhaustion takes 2 from each D20 Test at once). Thin ice's `breaks` is told, not played: the oracle draws 3d10 for each living character and
  sends those heavier than the roll times 10 into frigid water for the scene's minutes, and the rules have no creature
  size or carried weight yet (D45). In the books' only use (frozen-sick, one minute) the oracle's events are the same,
  since frigid water lets as many minutes pass as the Constitution score first; only its dice stream differs, and only
  in books. A scene's damage dice are a die the rules roll and an exposure's DC is 1 or more, where the oracle takes
  any; no book writes otherwise.
- The log tells neither new event, as the oracle's log does not (`OwnLines`, `Rolls`).
- Saves, additions only: the effects `sceneDamage`, `environment` and `grantOption`, the events `environmentEntered`
  and `optionGranted`, the state's `ambient` and an actor's `granted`, each of the last two written only when not
  empty. `every-dnd-kind.json` gains 93 lines and two lines a comma; the first golden save is byte-identical.
- Tests: `SceneDamageTest` (18), `EnvironmentTest` (14), `GrantOptionTest` (4) in the rules, each value from the oracle
  but the deliberate difference; `SceneDamageReadTest` (7), `EnvironmentalEffectsTest` (9), `SupernaturalGiftsTest` (4),
  `EnvironmentAndGrantReadTest` (7), `EnvironmentsAssembledTest` (1); `StoryPartsNotPlayedTest`, `FolderKindsTest` and
  `DndDefinitionTest` follow the moves.
- Mutation (`<scratchpad>/d42/mut/`, `run.py`, `m.py` and `m2.py`, `m.out` and `m2.out`): 43 mutants and a control,
  counted in the slice's classes. 42 killed (the validator's scene-start mutant by the two across-effects tests), the
  control survived. One is equivalent: absorbed scene damage healing, since only characters are
  caught and no character absorbs damage.
- Check-pack over the 45 plugins with the books: 11 issues before, 7 after. The six A10 refusals are gone; deadfall's
  scenes now read, so its encounters show two stat blocks the rules do not play (`monster-manual:monster/dracolich`,
  `deadfall:monster/szass-tam`), like A6's and A8's two. Left: those four and A7's three. Told lines 19753 to 19883, as
  the two folders' lines become their entries' told pieces and the newly read adventures' own pieces are told. The
  shipped plugins are unchanged (0 issues, 4259 told), so `SmartPlayParityTest` keeps 132/130/128 and the bot's bands
  are as before (`dndBot --check`, 500 runs: goblin-ambush 0.0, 0.8 and 3.8%; haunted-house 0, 0 and 0%).
- Owed: who breaks through thin ice and drops into frigid water, with D45's carried weight and a creature's size; what
  a granted option does (its features, resources, activations and picks), and a grant's `from` and `party`, with D43b's
  story-granted options; what the party's environment does in a fight, to a rest and to its passives, which must start
  reading `DndState.ambient`; an effect's weather calmed by Control Weather, its tables, and an exposure's Swim Speed,
  armour and water; a check against an environmental effect (A9's owed); arcana-unleashed:item/thief-s-thimble taking a trap's damage; an environment naming
  an id that is no environmental effect, which the content holds as another kind, is found only as it plays
  (`Rulebook.environment` throws) and should be refused as the run is put together.

**M4: a monster action keeps its printed place (2026-12-20).** From `re-roll-coord/REMAINING.md` M4, #278 and #264's
step 3, on the owner's decision of 2026-12-19 (D29b1d's owed decision). A stat block keeps each printed action at its
place, played or left out: `Monster.Printed` is a `Monster.Action` that plays or a `Monster.Told` (its name, and whether
it is an attack costing the action alone, which a Multiattack sentence may name). `stats()` knows each played action by
its printed place (`KnownAction.Id.Printed`), as the old game's `monster:<index>`, and `action(place)` finds the action
printed there, which `MonsterUses` (its uses) and the view (its name) now read, so a Recharge or per-day action after
one left out keeps its own pool and name. `Monster.actions` is the played ones in order, as before. The reader drops
D29b1d's rule that left a stat block unplayed when an action left out came before one that plays or an attack costing
the action was left out: every stat block read plays what it can, so `MonsterEntry.monster` is never null, `Assembly`
shelves every stat block (one line), and `AdventureNames` no longer finds a monster an adventure names unplayed (only
an entry of a kind not played). One printing actions of which none plays is fielded too, and still told whole
(`NotPlayedYet("", "monster")`) besides each action, since it has nothing of its own to do. Saves: no new kind; every stat block
that played before printed its played actions first, so their places and ids are unchanged.
- Multiattack (oracle `<scratchpad>/m4/oracle-m4.ts`, `oracle.out`, every srd52 stat block's attacks and routines as
  the old rules read them; `compare.py` against a dump of Kotlin's, `kotlin-dump.txt` from `ZzDumpTest.kt.txt`, not
  committed): the sentence is read against every printed attack costing the action alone, played or left out (the old
  rules' list: an attack whose cost is the action and nothing else), and a step naming one left out is the chosen
  attack again, which is the old rules' own handling of a step a creature cannot make (a shape-shifter's routine naming
  an attack its shape lacks). Deviation: this is the oracle's handling, not the rule's; the SRD's Multiattack
  (`sources/srd52/text/11-monsters-and-animals.txt`) "details the attacks a creature can make", and the stand-in can
  make a routine stronger than printed (one Bite and two Claws with the Claw left out makes three Bites). No srd52
  routine reaches it today: no played stat block's sentence names an attack left out. Of srd52's 332, every played stat block's routines and Multiattack equal the old rules'
  so mapped, 0 differing. The reader tests' made-up stat blocks (a spell attack left out, a save named as an attack, a
  rolled Rake spending a use) agree with the oracle too (`oracle-m4-snippets.ts`).
- Policy: a stat block none of whose actions plays is fielded, not refused (the builder tells it whole instead). It ends
  its turn as any creature with nothing chosen (`finishedTurn`, D20c's shared finish): it Dodges beside a foe, and
  otherwise does not walk, as the old policy's step toward a foe needs an offensive action to measure its reach
  (`stepToward`). Oracle (`<scratchpad>/m4/oracle-m4-policy.ts`, a goblin warrior made up with no actions, beside the
  fighter and 60 feet off): the old policy passes in both. Not walking agrees; the Dodge beside a foe is D20c's finish,
  which the monsters' turn took then (deliberate since D20c: the old monster policy ends a turn with nothing to attack
  on its last option, the pass, where any creature here Dodges beside a foe). In srd52 such a stat block is the
  vampire, werebear and wereboar (each action printed for some of their shapes, `shapes` told) and the seahorse (its
  Bubble Dash).
- Counts: srd52 312 played and 20 told whole before; all 332 play after, 159 every printed action, 169 some, 4 none,
  those 4 told whole (`MonstersTest`). Not played over the shipped plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 4259
  before, 4243 after (20 `monster` tells before, 4 after). Check-pack over the 45 plugins with the books (scratch
  worktree, books hard-linked, removed after): 8 issues before, 6 after: rats-run's astarions-book:monster/vampire-infernalist and
  ravenloft-barovia's ravenloft-horrors-within:monster/wereraven are fielded (the wereraven plays its action at place 1; the infernalist plays
  none, its claw printed for its vampire shape, so it is told whole, fielded); 19555 told pieces before, 19503
  after (74 `monster` tells before, 22 after). The 6 left are scene effects (D42/D43). monster-manual:monster/dracolich,
  told whole before, plays its first action; deadfall:monster/szass-tam already played. deadfall is still
  refused for its `sceneDamage`, so neither is fielded yet. The shipped foes play as before, so `SmartPlayParityTest`
  keeps 132/130/128 and `dndBot --check` is unchanged against this slice's base (goblin-ambush 0.0/0.8/3.8%,
  haunted-house 0/0/0%, no failures, before and after).
- Tests: `MonsterPrintedPlacesTest` (7), `MonsterToldActionsTest` (4: the Scimitar used twice a day after a Roar left
  out, offered, spent and limited at place 1, and a goblin with no action Dodging beside the fighter),
  `MonsterMultiattackReadTest` (3); `MonsterActionsTest`'s five told-whole cases with an action that plays now pin
  places, `MonstersTest` counts how much of each stat block plays and names the four told whole,
  `AssemblyFindingsTest`'s green hag and seahorse are fielded, and `ShippedRulebookTest`'s green hag is in the rulebook
  with its Claw at place 0. `LimitedUseFixture.kt` adds `test:monster/roaring-twice-a-day`. After review,
  `LeftOutActionLinesTest` (dnd-view, 1) names an action printed after one left out.
- Mutation (`<scratchpad>/m4/mut/`, `mutate.py`, `mutants.py`, `mut.out`): 32 and a control, counted in the slice's
  classes (the three new ones with `MonstersTest`, `MonsterActionsTest`, `AssemblyFindingsTest`, `MonsterNotPlayedTest`
  and `MonsterLimitedUsesReadTest`); all 32 killed, the control survived (three rounds; the third for the whole tell of
  a stat block playing none, restored after review, and two earlier mutants rerun against it). Three needed a test first: a played attack of
  limited use read into the sentence, a stat block with no action left off the rulebook, and the step's stand-in being
  the first played attack rather than the chosen one. One mutant that would not compile was rewritten (`m01b`). The
  view's lookup reverted to the played list's index (`Names.kt`) is killed by `LeftOutActionLinesTest` (dnd-view: a
  Scratch printed after a Bite left out is named, not "an action"), added after review.
- Queued as the monster lane's next slice (the owner wants everything played): an action's `shapes` (the old game
  starts a shape-shifter in its first shape and plays the actions printed for it; here each is told, which leaves the
  astarions-book:monster/vampire-infernalist's claw, ravenloft-horrors-within:monster/wereraven's second attack and the srd52 vampire, werebear and wereboar unplayed) and the
  stat block's `shapes`. Built in M4b. Owed: the actions told for their kind wait on M5 to M8 and D39.

**M4b: shape-changers play their first shape's actions (2026-12-20).** M4's queued slice. The old rules start a
shape-changer in the first shape its stat block prints (`currentShape`: no shape effect on it is the first) and offer
only the actions printed for that shape; an action printed for some shapes on a stat block that prints none is offered
too (`usableIn` with no shape). The reader does the same once, as the creature never changes shape here (below):
`Shapes`, read from the stat block's `shapes` before its actions, puts an action printed for some shapes in reach where
the first shape is among them, or always where the stat block prints none; one out of reach is told by its `shapes`
and left out at its place, as M4 leaves any action out, so a Multiattack step naming it is the chosen attack again
(the old rules' `mapRoutines` over the usable set). The stat block's `shapes` stay told whole: each shape is read for
its name, the rest left unread. A shape with no name, an action printed for no shape and an empty `shapes` are refused,
as the old schema refuses them. No domain, save, view or policy change.
- Oracle (`<scratchpad>/m4b/`): `oracle-shapes.ts` (every srd52 shape-changer as a fresh actor: the actions it can use
  and its routines), `oracle-shapes-snippets.ts` and `oracle-shapes-refused.ts` (the reader tests' made-up stat blocks),
  `oracle-gain.ts` and `oracle-gain-books.ts` (what each other shape adds to its best Action, as the old policy weighs a
  Shape-Shift), and M4's `oracle-m4.ts` and `compare.py` rerun against a dump of Kotlin's (`ZzDumpTest.kt.txt`, not
  committed): all 332 srd52 stat blocks' played routines equal the old rules', 0 differing, and every shape-changer's
  actions told for their shapes are exactly the ones the old rules hold out of reach (werebear and wereboar 0 and 3;
  wererat, weretiger and werewolf 0). The first shape's size, speed, passives and Multiattack are left unread: a survey
  of srd52 and the books finds every first shape's equal to its stat block's (size, speed), with no passives and its
  Multiattack, so the old rules' first shape changes nothing else.
- Deviation, the shape never changes: Shape-Shift is a Bonus Action and its `shapeShift` effect is not played, so it is
  told and the creature keeps its first shape. The old policy shifts only where another shape's attacks deal more at
  once (`shapeGain` > 0, its averages, no foe needed): no srd52 shape-changer ever gains (every other shape adds 0 or
  less), nor does any book one but ravenloft-horrors-within:monster/harkon-lukas, whose first shape plays no attack (best 0)
  and whose hybrid and dire wolf add 32 each, so the old game shifts him on his first turn and attacks after. Here he is
  still told whole (`monster`), fielded with nothing to do. Queued for D38 (forms) on the coordinator's decision of
  2026-12-20, with these numbers: monster Bonus Actions and the shape as state on the creature (its event, Shape-Shift
  and the policy's weighing), and with them the other shapes' size, passives and Multiattack. A `shapes` of one shape is read (the old schema asks for two); none is printed.
- Counts: srd52 159 play every printed action, 172 some, 1 none (the seahorse, told whole) after; 169 and 4 before
  (`MonstersTest`). The vampire plays its Grave Strike, the werebear and wereboar their Handaxes and Javelins at places
  1 and 2, and the wererat, weretiger and werewolf their Hand Crossbow or Longbow at place 2. Not played over the shipped
  plugins (`checkPack`, `RE_ROLL_ROOTS=plugins`): 4243 before, 4231 after (3 whole tells and 9 `shapes`). Over the 45
  plugins with the books (scratch worktree, books cloned, removed after): 0 issues before and after; 19845 told before,
  19761 after (`monster` tells 22 to 8, `shapes` 177 to 107); astarions-book:monster/vampire-infernalist now plays its claw. No
  shipped foe is a shape-changer, so `SmartPlayParityTest` keeps 132/130/128 and `dndBot --check` is unchanged
  (goblin-ambush 0.0/0.8/3.8%, haunted-house 0/0/0%, no failures).
- Tests: `MonsterShapesReadTest` (8: the first shape's action plays and another's does not, the tells, a first shape
  between others, a stat block printing no shapes, a Multiattack naming another shape's attack, and the three
  refusals); `MonstersTest`'s counts and the one stat block told whole.
- Mutation (`<scratchpad>/m4b/mut/`, `mutate.py`, `mutants.py`, `mut.out`): 30 and a control, counted in
  `MonsterShapesReadTest`, `MonstersTest`, `MonsterActionsTest`, `MonsterNotPlayedTest`, `MonsterMultiattackReadTest`,
  `MonsterFlawsTest` and `SharedKeysToldTest`; all 30 killed, the control survived. One that would not compile was
  rewritten (`m29b`).

**IR2: a rules plugin read with what it requires, no adventure (2026-12-21).** From the coordinator's `REMAINING.md`
section 8, item IR2: request R2 of the books session's importer port plan (#282, `audit/importer-port-plan.md`
sections 5 and 6), the Kotlin stand-in for the importer's `loadRun` over `--requires` and its `knownIds` and
`contentOf`. No engine change: the kernel's `Selection.of` already chooses a run for a rules plugin (`checkPack` does
it for every plugin), so `dnd-files` gets a `jvmMain` source set that chooses the plugins and hands them to
content-yaml's `scanPlugins` and `readContent` with `DndFiles`, as a run of the game does. No behaviour changes:
saves, parity and `DndBlackBoxPartsTest` are untouched.

The API, in package `com.yonatankarp.reroll.dnd.yaml` (`dnd-files/src/jvmMain/.../RulesRead.kt`):

```kotlin
sealed interface RulesRead {
    class Read : RulesRead { val ids: List<ContentId>; fun entry(id: ContentId): DndEntry? }
    class Unchosen : RulesRead { val findings: List<Selection.Finding> }  // a requirement missing, a cycle, ...
    class Refused : RulesRead { val issues: List<Issue> }                  // the scan's, then the content's
    companion object { fun of(storage: Folders, roots: List<String>, plugin: PluginId): RulesRead }
}
```

- `ids` are the old `contentIds()`: every entry that plays under its own id, ranked by the rules' precedence of the
  plugins and then by id; an id another entry replaces is left out, as there. `entry` is the old `contentOf` with the
  defaults filled as the readers fill them (a spell that writes no `ritual` reads as none), a replaced id giving the
  entry that replaces it. The importer picks a kind with `as?` (`SpellEntry`, `MonsterEntry`, ...).
- What the scan found wrong with a chosen plugin's folder refuses the read, before what the content refuses; a plugin
  not chosen is not told. Every expected value comes from the oracle (`<scratchpad>/ir2-oracle.ts`,
  `ir2-oracle2.ts`, `loadRun` over `plugins` and over the fixture shelf): srd52's 1250 ids in order, Fireball's and the
  fixtures' fields, the refusals' plugins and files.
- Deviation, the refusal of choosing: `Unchosen` carries the kernel's typed `Selection.Finding`s, not the wording the
  game gives them (`missing plugin "x"`): that wording is content-yaml's internal `Selection.Refused.issues`, and
  making it public is an engine change. The importer words them itself or asks for that change.
- Deliberate difference, derived entries: the old `contentOf` makes a version of an item (a +2 Longsword) for any id
  asked; here `entry` finds one only when some entry read names it, as the game's library holds them. No parser reads a
  version yet.
- The books (IR2 fix, after the validator's FIX): `RulesRead` chooses and reads with a copy of D&D's definition that
  also declares each folder of `UNPLAYED_FOLDERS` as a kind (`UNPLAYED_KINDS`, `tables` holding `table`, the same id
  kinds the old system declared), so their entries are read by `DndFiles` as kinds not played, kept by id and listed,
  where a run of the game still refuses the folder. A world plugin a rules plugin requires is left out of the choice,
  as `checkPack` leaves it, since no rule system reads lore. No engine module changes.
- Deliberate difference, world lore: the old `knownIds` also lists the entries of the world plugins required; here
  none is read. Over the books (a clone, removed after; the old side over its own pinned `plugins`, the new over this
  tree's, srd52's 1250 ids alike on both): phb 2912 ids, all the old list's in its order, but 4 `phb-world` places;
  dmg 1979, but 205 `dmg-world` entries (places, NPCs, factions, deities and others); monster-manual 2005, but 1
  `monster-manual-world` event; srd52 1250 of 1250. No id is listed here and not there.
- Tests: `RulesReadTest` (15: the ids of a plugin and the one it requires ranked by id, a spell of the one required
  found typed, no `ritual` written read as none, an id of a plugin not read finding nothing, an adventure on the rules
  not read with them, a missing requirement not chosen, a required plugin's file of a type not allowed refused, one
  not required not told, the scan's refusal before the content's, a spell with no level refused in its file, a version
  of an item another entry names found but not listed, every disallowed file told in order, a table's and a rule
  term's ids listed, a table found as an entry kept whole, a world plugin required read without) over the invented
  shelf in `RulesShelf.kt`; `ShippedRulesReadTest` (2: every id srd52 writes, by id; Fireball typed).
- Mutation (`<scratchpad>/mutate.sh`, `mutants.py`, `mutants.log`): 21 and a control in `RulesRead.kt`, counted in
  `RulesReadTest` and `ShippedRulesReadTest`; all 21 killed, the control survived. The fix (`<scratchpad>/fixmut/`):
  15 and a control in `RulesRead.kt` and `UnplayedFolders.kt`, all killed in `RulesReadTest`, the control survived.
- Follow-ups (#299, 2026-12-21). The deviation on the refusal of choosing is closed: `Unchosen` also carries
  `issues: List<Issue>`, everything the game reports for the refused choice in its own words (`missing plugin "x"`,
  then what the scan found wrong with the plugins that load), from content-yaml's `Selection.Refused.issues(catalog)`,
  made public with the owner's approval (visibility and a doc comment only; `Finding.issues` stays public until the
  importer switches). `Read.written(id: ContentId): Yaml.Mapping?` gives the entry `entry(id)` gives as its file
  writes it, nothing filled (a spell with no `ritual` has no `ritual` key), for the importer's monster spell book
  (activation, upcast, `outOfCombat`). `RulesRead` reads through `DndFiles` wrapped (`Writing`, a `SystemFiles` by
  delegation), which keeps each entry read with the map it was read from, by identity; no map is copied. A twin
  reaches `entry` already filled by the reader, so it is written filled from the entry it plays as, and a version of
  an item as the rules make it. Owed: the parsed maps of every entry stay held as long as the `Read` is (the books
  session drops `WrittenEntries.kt` once it switches). Tests: `RulesReadTest` +2 (the missing plugin worded; the
  scan's issue of a plugin that loads after it), `RulesWrittenTest` (7: a spell's keys as written, a twin filled
  under its own id and name, a replaced id written as its replacement, an item's version as the rules make it, a
  monster's keys as written, gear the rules play in full, an id not read written nowhere). Mutation
  (`<scratchpad>/s299-impl/mutate.sh`, `mutants.py`, `mutants.log`): 13 and a control in `RulesRead.kt`, all killed
  in `RulesReadTest` or `RulesWrittenTest`, the control survived. The validator's survivors (wrapping skipping
  `monsters` or `equipment`, or keeping only entries with something not played) are killed by the three tests added
  after (`fix2.log`), the control surviving.

**IR10: whether a spell does something, and an activation scaled by a step, public for the importer (2026-12-21).**
From `re-roll-coord/REMAINING.md` section 8, item IR10, the books session's request for the Kotlin importer's
monster spells (#282): public equivalents of the rules' `doesSomething(resolution)` and
`scaleActivation(activation, step, times)` (ts-final `core/stats/resolution.ts` and `core/stats/scaling.ts`). The
importer's `SpellRules` seam already asks for exactly these two, over its own value tree.

The API, in `dnd-files`, package `com.yonatankarp.reroll.dnd.yaml`, both over content as a file writes it (`Yaml`):

```kotlin
fun doesSomething(resolution: Yaml): Boolean                                          // SpellActs.kt
fun scaleActivation(activation: Yaml.Mapping, step: Yaml.Mapping, times: Double): Yaml.Mapping // ActivationScaling.kt
```

- `doesSomething` is D30d's `acts` with its resolution step split out: `acts(activation)` is now `doesSomething` of
  its resolution, so the logic exists once. The tree readers it used (`get`, `items`, `text`) moved from private in
  `SpellActs.kt` to `ContentTree.kt`, shared with the scaling.
- `scaleActivation` is new code. D9b's scaling (`Step`, `Spell`'s `scaled`/`added`) works on the typed model after
  reading, and only for the steps the rules play (`addDice`, `addTargets`, `addBonus` alone); the importer needs the
  whole step (`slotOnly`, `durations`, `addRadius`, `addTargets`, `at`, `every`/`max`, `addBonus`, `initial`,
  `hitDice`) applied to the content tree and written back, which the typed model cannot give. So it is a data
  transform over `Yaml` (`ActivationScaling.kt`, the step's choice; `Growth.kt`, dice, bonus and Hit Point Dice added
  to all an activation does). A key it changes keeps its place; a key it adds goes last, as an object spread does.
  A list the oracle reads unguarded (`damage`, `onFail`, ...) is changed only where present, so a file without the
  schema's defaults is not given new empty lists.
- Importer wiring (not done here; the importer belongs to the books session): `importer-dnd` already depends on
  `dnd-files` (`implementation(project(":reroll-adapters:output:dnd-files"))`), which exposes `content-yaml`'s `Yaml`
  through `api`, so no dependency line is needed. Its `SpellRules` works on the importer's own `Value` tree, so an
  implementation converts `Value.Mapping` to `Yaml` (`Yaml.Mapping.of`, `Yaml.Sequence.of`, `Yaml.Text`,
  `Yaml.Number`, `Yaml.TrueOrFalse`, `Yaml.Nothing`) and the scaled `Yaml.Mapping` back.

Oracle (`<scratchpad>/ir10/gen.ts`, at cc1526809 with `RE_ROLL_ROOTS=plugins`): every shipped srd52 spell parsed by
`SpellSchema`; of 339, 289 have an activation, 274 of which do something. The list (ids and booleans only) is checked
in as `jvmTest/resources/spells-that-do-something.txt`; Kotlin reads each spell's resolution as the file writes it
(no schema defaults) and agrees on all 289. The 50 with no activation are left out: `doesSomething` takes a
resolution, and `acts` already reads them as only telling (`SpellActsTest`). Scaling: 38 cases (67 after the fix rounds below) in
`jvmTest/resources/scaled-activations.json`, each the schema-defaulted activation, step, times and the oracle's
result; 26 from shipped spells (Fireball 2 up, at its own level, by `slotOnly`, by a made `every: 2, max: 2` 7 and 3
up; Ice Storm, Ice Knife's burst, Magic Missile, Eldritch Blast tier 3, Hold Person, Confusion, Bestow Curse 2 and 5
up, Magic Weapon 1 and 4 up, Aid, Dispel Magic 1 and 7 up, Vitriolic Sphere, Acid Arrow, Spirit Guardians, Conjure
Animals, Cure Wounds, False Life, Hellish Rebuke, Divine Smite) and 12 made where no shipped spell has the shape (a
reaction's reach, Hit Point Dice healing, an attack's durations, a bonus of dice, damage lingering after a save, a
quiver's hits and uses, a damage bonus, what strikes back, damage for moving, a save's `chosen` effect, what strikes
in a hit's place as phb:spell/lightning-arrow's `replacesHit`, and a step with `addBonus: 0`, which the schema refuses but the
oracle still scales: it adds no bonus). Kotlin agrees on all 38, key order included.

Tests: `DoesSomethingTest` (2: the 289, and 8 resolution shapes the shipped list leaves out, each the oracle's
answer, in `resolutions-that-do-something.json`), `DiceScalingTest` (24), `ReachScalingTest` (10),
`ModifierScalingTest` (4), `EffectScalingTest` (15) and `StepScalingTest` (14), over 67 scaling cases. `SpellActsTest`
and `SpellActsShapesTest` are unchanged and still pass.

Fix rounds (validator, 2026-12-21). The first added five cases (`every` rounding down, a burst, `chosen`,
`replacesHit`, a zero step value). The second added the rest of the 65, after walking every branch and `when` arm of
`ActivationScaling.kt`, `Growth.kt`, `ContentTree.kt` and `doesSomething` and giving each a case that fails without
it: `transference`; `reduceDamage` with and without an amount; `every` with no `max`; an attack's miss giving
Temporary Hit Points; a save healing on a success; a cast below the spell's level; `slotOnly` beside a step that
names targets; a duration not yet reached and an automatic spell's (Hunter's Mark 1 and 2 up); a save's timed and
untimed effects on both outcomes; a wider area for a spell with neither area nor reach, and for a reaction with no
`within` (Hellish Rebuke); more targets for a spell with neither darts nor creatures; an `at` not reached, with and
without a bonus already written; what an area does to the creature it holds, beside a turn's resolution (Conjure
Elemental) and alone; a damage bonus, Dispel Magic and Hit Point Dice healing by dice alone; a bonus that adds a
modifier, on an amount and on a modifier's bonus; a die written with no count; empty dice text, on an amount with
dice and one without; and `initial: false`. The third added a reaction with `within` whose targeting names no range (left as it is) and a
modifier's bonus written with no flat part (`bonus: {base: 2, add: []}` written).

Mutation (`<scratchpad>/ir10/mutate.py`, `mutants3.txt`, `mutate3.log` and `tally3b.txt`): one mutant per arm, 94 and
a control, kills counted only by the six classes above (the third round's two in `tally4.txt`). 93 killed; the control survived. Two that would not compile
(an always-true elvis) were rewritten and killed. The one that survives is equivalent: `changed` adding a key the map
lacks. Every caller either checks the key first or reads a list the oracle reads unguarded, so on any tree the oracle
scales the key is there.

Deliberate differences: none in a value. Where the oracle would throw on a tree its schema refuses (a list missing,
`addDice` not text), this keeps the tree as it is. A dice count is read as a decimal number (`countOf`); forms such as
hex counts, which no file writes, read differently.

**#302: an attack's more damage after a charge of so many feet (2026-12-21).** From #302 (queue #238), the books
session's request: seven stat blocks print more damage on an attack made after moving a number of feet straight
first, `altDamage: { when: charge, feet: <n>, damage: [...] }`. RQ1 already told `when: charge` and left it off; the
reader now also reads its distance. No engine change and no expected value from the oracle: the old game has no
`altDamage`, so the values come from the rule as #302 words it. Saves, parity and `DndBlackBoxPartsTest` untouched.
- Read in `MonsterActionFile.kt`'s `ALT_DAMAGE`: with `when: charge`, `feet` is required, a whole number of at least 1
  (missing, text, part of a foot, 0 or fewer each refused at `altDamage.feet`); with any other `when` it is an unknown
  key of `altDamage`, refused as any other.
- Told: the charge is told at `altDamage.when` (`charge`), as RQ1 tells it, and the attack plays its printed (weaker)
  damage; the stat block still plays. `feet` is checked and not kept (rule 5): the tell names only the occasion, and
  no rule reads the distance until the charge plays.
- Tests: `MonsterAltDamageReadTest` (8 more, 15 in all: a charge of 20 feet told with the printed damage playing; a
  charge with no feet refused; feet with `notBloodied` and with `advantage` refused; feet 0, -10, `twenty` and 2.5
  each refused); RQ1's 7 unchanged.
- Mutation (`<scratchpad>/r302/mut.py`, `mut.out`): 14 and a control in `ALT_DAMAGE`,
  counted in `MonsterAltDamageReadTest`; 13 killed, the control survived. The survivor, `allPlayed` dropped from the
  damage kept, is equivalent here: a told occasion already reads as none, so the charge's damage is never kept;
  `allPlayed` guards a tell inside the damage list, which is RQ1's.
- Not played over the shipped plugins: unchanged (srd52's seven `altDamage` are all `notBloodied`; none is a charge),
  so no test's expected not-played counts move.
- Owed: playing the charge, the more damage after the monster moves `feet` straight toward its target first (D40
  movement), which reads `feet` onto `Monster.Action` then.

**RQ5 (#303): a stat block's damage of a type its creature picks (2026-12-21).** From #303 (queue #238): an attack's
damage may print `types: [...]`, of which the creature picks one on each use. Before, the shared `DEALT` told `types`,
leaving the attack (and a stat block with no other attack) out. Oracle `<scratchpad>/rq5/oracle.ts` (`.out`): the old
game's `typeAgainst` on the six defence rows below, and its schema's verdicts on the shapes the reader refuses.
- Model: `Damage.types` (the types picked from, in the order written; empty for a fixed type). No engine change.
- Reader (`MonsterActionFile.kt`, `PICKED_DEALT`, a stat block attack's damage only): `types` read beside `type`, which
  must be among them; empty `types`, an unknown type, a type written twice, or a `type` the `types` leave out are each
  refused; `types` with no `type` is told as `DEALT` tells it. Any other damage key is told as before. More damage
  while not Bloodied on an attack with a picked part is told and left off (no one printed part to take the place of).
  Saves' and other damage still read through `DEALT`, which tells `types`.
- Rule: R4's pick, reused (`typedAgainst`, `DamageResponse.mostTakenOf`), now for every part printed with `types` as
  well as a spell attack's first: on each hit, and as the judge weighs it, the type the target takes the most from,
  vulnerable before undefended before resisted and vulnerable both before resisted alone before immune or absorbed;
  of equals, the first written. Nobody is asked: a player never controls a monster. The pick draws no dice, so seeded
  dice keep their order, with `types` or without.
- Oracle: the old game picks the same way for any attack's damage (its `againstTarget`), with the same ranks and
  tie-break; all six rows match. Reader differences, deliberate: its schema takes a `type` outside `types` (then
  ignored) and a type written twice, both refused here; it refuses a one-type list, read here as the spell reader reads
  it. As R4 records, its judge weighs the written type; here the picked one.
- Census: no shipped srd52 stat block prints damage `types` (its one `types:` is a polymorph's creature types), and no
  book stat block today (0, counted over a copy of the books). So nothing
  told moves, and `SmartPlayParityTest` gains and loses no seed. `DndBlackBoxPartsTest`: no pin moved.
- Tests: `MonsterDamageTypesReadTest` (10: read with its types; plays and tells nothing; a fixed part beside it; empty,
  unknown, twice and left-out-type each refused; no `type` told; `altDamage` on it told; another key told),
  `MonsterPickedTypeTest` (9: no defences takes the first and draws one die; immune, resistant, immune-and-resistant,
  vulnerable, both resisted; a fixed part after and before a picked one; the judge's weight); `SharedKeysToldTest`'s
  stat block damage keys lose `types`, now read.
- Mutation (`<scratchpad>/rq5/mut.py`, `mut.out`): a control and 31 mutants in `SpellAttackDamage.kt`,
  `DamageResponse.kt`, `Hit.kt`, `Threat.kt` and `MonsterActionFile.kt`, each alone, kills counted in the two classes
  above; the control survived, 30 killed (one after the test of a picked part printed second was added). One
  survives, equivalent: `allPlayed` dropped from `PICKED_DEALT`, as a key told inside the damage already leaves the
  attack out by the attack's own `allPlayed`.
- Owed: `types` on a stat block's save damage, and on a character's or a spell's save damage (R4's owed), still told.
- Fix (the validator, 2026-12-21): a target both resistant and vulnerable to a type was ranked as merely resisted
  (R4's rank). SRD 5.2.1's Order of Application applies both, halving rounded down then doubling, so near full
  damage: the rank is now vulnerable, undefended, resisted and vulnerable both, resisted alone, immune or absorbed. The
  oracle ranks it as resisted alone; deliberate difference (the rule text decides), for Chromatic Orb's pick as for a
  stat block's. `DamagePickedTest` (three rows added, one renamed), `MonsterPickedTypeTest` and `ChromaticOrbTypeTest`
  (one each). Mutation (`<scratchpad>/rq5/mut2.py`, `mut2.out`, with #317's natural 20 fix below): a control and 14
  (8 in the rank, 6 in the natural 20 guard), kills counted in these, `MonsterStabilizeReadTest` and
  `MonsterDamageTypesReadTest`; the control survived and all 14 were killed, three after a rank row, a stabilizing on
  a natural 20 and a rerun's sharper mutant were added. No census move; `SmartPlayParityTest` unchanged (no recorded orb's target resists and is vulnerable to
  one type). `Damage`'s KDoc now says `type` is one of `types` as written, which the reader requires, not the first.

**#317: a monster's hit that leaves its target Stable, and the guard on softening riders (2026-12-21).** From #317
(queue #238): srd52's phase spider Bite prints `onHit: [kind: stabilize]` (the books session's batch 14, 7a8dc729, not
on main yet). Before, every rider on a stat block attack was told and the attack played without it, which assumed a
rider only adds; a rider that softens the attack would have played it stronger than printed.
- Model: `Monster.Action.stabilizes`. No engine change; `DndEvent.Stabilized` and its save record already exist, so
  saves are untouched (no new event kind).
- Rule (`Hit.kt`, `stabilized`): a stat block's hit whose action stabilizes and whose damage drops its target from
  above 0 to 0 Hit Points, without killing it, adds `Stabilized` after the damage (before any spell rider); the target
  is Stable, so its turn is passed over and it makes no Death Saving Throws (SRD 5.2: "If this damage reduces the
  target to 0 Hit Points, the target becomes Stable"; Stable, Death Saving Throws). It draws no dice, so seeded dice
  keep their order. A target already at 0 takes the hit's failed save and stays dying; one massive damage kills, or
  that dies by the failures, is not made Stable.
- Oracle (read at cc1526809, `combat/attack/hit.ts` line 629 and `combat/effects/leaf.ts` line 1288): the old game
  plays a monster's `onHit: stabilize` through the leaf, but passes it the target as it was before the hit, so it
  stabilizes only a target that was already at 0 (and failed a save from the hit) and never one the hit drops.
  Deliberate difference: the rule text decides, the hit that drops the target makes it Stable, and one already at 0
  is left as the hit left it. Draw order is the same (the leaf draws nothing).
- Reader (`MonsterActionFile.kt`): a hit's effects (`onHit`) are read apart from the other riders. A hit whose only
  effects are `{ kind: stabilize }` plays whole and tells nothing; one with any other effect is told as the `onHit`
  rider, as before, and its stabilizing still plays. The guard: every effect in `onHit`, `onMiss`,
  `onHitOncePerTurn`, `onHitSave`'s `onFail` and `onSuccess`, and `natural20`'s `onHit` and `onHitSave` (added after
  the validator's round) that is not known to only add, and a stabilizing
  anywhere but alone on a hit (written with more than its kind, or on a miss, once a turn or after a save, where it
  cannot play), is told by its kind at its place (`onMiss.0`: `stabilize`), past the riders' count, so the whole action
  is left out. The known adding effects are a whitelist, so an effect of a kind not met yet leaves its action out
  rather than playing it stronger.
- Rider classification, every rider on a stat block attack (counts of effects in shipped srd52 on main; in srd52 at
  7a8dc729; and, by count only, over a copy of the books, deleted after):
  - Adding, told and left off as before: `applyCondition` on a hit (srd52 80; books 215), on a failed save (srd52 6;
    books 15); `forcedMove` on a hit (srd52 2, 4 at 7a8dc729; books 0); `zone` on a hit or a miss (books 1 and 1);
    `modifier` of the target: `actionLimit` (3), `advantage` on attacks against it (4; books 4), `disadvantage` on its
    attacks (2; books 1), `bonus` with `subtract` (its speed, 3; books 4), `lingeringDamage` (2 and 1 after a save;
    books 4 and 1), `mark` (3 and 5 after a save; books 8), `noHealing` (2), `areaImmunity` on a successful save (5:
    it shields only from that action's own save, left off with it); and the keyed riders `onHitSave` (srd52 11; books
    13), `missDamage` (2; books 2), `burst` (2), `drain`, `natural20`, `breaksConcentration`, `vs`, `leap` (none in
    stat blocks), each only more harm or harm to more creatures.
  - Known edges of the whitelist, no code change: `forcedMove` is counted as adding though a push away on a hit,
    strictly, played without, keeps the target in reach; `areaImmunity` on a success left off is harmless, as it
    shields only from the same action's save, left off with it; `zone` is whitelisted whatever the zone does.
  - Softening: `stabilize` on a hit (srd52 0 on main, 1 at 7a8dc729, the phase spider's Bite; books 0), which plays.
    No other softening effect is written in srd52 or the books; the whitelist leaves any future one's action out.
- Census: shipped srd52 on main prints no stabilizing and no effect outside the whitelist, so `MonstersTest` and every
  not-played count stay as they were, and `SmartPlayParityTest` gains and loses no seed. With 7a8dc729's data the phase
  spider stays "all": its Bite plays, stabilizing, and tells nothing. `DndBlackBoxPartsTest`: no pin moved.
- Tests: `MonsterStabilizeTest` (6: the hit that drops the target leaves it Stable after the damage, one die drawn; its
  turn is passed over; a hit that leaves it standing adds nothing; a target already at 0 fails a save and stays dying;
  massive damage kills and adds nothing; the same hit from a stat block printing no stabilizing leaves it dying),
  `MonsterStabilizeReadTest` (9: alone on a hit, plays and tells nothing; beside a condition, plays and the rider is
  told; nothing on a hit does not stabilize; on a miss, once a turn and after a successful save, and after a failed
  save, told by its kind and the action left out; written with more than its kind, left out; effects that may help the
  target (a speed bonus, advantage on its attacks, disadvantage on attacks against it, resistance, healing, a teleport,
  a modifier written as no map) left out; each adding effect told with its rider and the attack playing; adding
  effects on a miss, once a turn and after a save leave it playing; after the validator's round, 2 more: an effect
  that may help, or a stabilizing, on a natural 20's hit, failed save or successful save left out, and adding ones there leave it
  playing). `MonsterActionsTest`'s riders unchanged.
- Mutation (`<scratchpad>/r317/mut.py`, `mut.out`): a control and 42 mutants, 35 in `MonsterActionFile.kt` and 7 in
  `Hit.kt`, each alone, kills counted in the two classes above; the control survived and all 42 were killed. One
  (the stabilizing's kind unchecked, so any effect written as its kind alone would play as one) survived the first
  pass and was killed by the teleport case added to the effects that may help the target.
- Owed: the rest of the phase spider's Bite (Poisoned for an hour, Paralyzed while Poisoned) is the data's to print;
  a spell's or a feature's `stabilize` is outside this slice.

**#318 and #319: effects tied to a condition, and a condition kept off by immunity to another (2026-12-21).** From
#318 and #319 (queue #238), book cases re-roll-books#31 and #33. No engine change. #319 has no expected value from the
oracle: its schema has no `immuneWith` on `applyCondition`, so the values come from the rule text (SRD 5.2.1: a venom's
"While Poisoned, the target has the Unconscious condition", so a creature immune to Poisoned is never Unconscious from
it). Saves untouched (spells are content, not saved; `ActiveEffect` unchanged), so the first golden is byte-identical.
- #318, the rule. An effect the source ties to a condition (the pit fiend's Bite: "While Poisoned, the target can't
  regain Hit Points and takes 21 (6d6) Poison damage at the start of each of its turns"; Dominate Beast, Person and
  Monster: "a telepathic link with the Charmed target") lasts only while the target has that condition from that source,
  and ends when it ends, whatever ends it (a save, a cure's `conditionRemoved`, immunity, the duration). The sibling is
  linked to its condition by `immuneWith: <condition>` on the sibling, beside an `applyCondition` of that condition in
  the same list (one application, so one source); the shape alone (siblings in one `onFail` or `effects` list) cannot
  tell. In srd52 it misleads on: Command and its monster copies (Prone beside halting and grovelling, each under its own
  `option`, alternatives, not ties); Power Word Stun (Stunned at `hpAtMost: 150`, the Speed 0 at `hpAbove: 150`,
  alternatives); the Swallows (behir, kraken, purple worm, remorhaz, tarrasque) and Engulfs (gelatinous cube, shambling
  mound), which give two or three conditions and tie the damage to being swallowed or engulfed, not to one of them; and
  instants and ground beside a condition (`drop`, `forcedMove`, `endConcentration`, `zone`, `disperse`, `sendAway`,
  `slay`), which last no while. So the rule is read on `immuneWith`, and nothing is guessed from the shape.
- #318, what is affected. srd52: 78 lists give a condition beside another effect (71 `onFail`, 4 `onHit`, 2 `effects`,
  1 `alsoSelf`); 6 siblings carry the link (Dominate Beast, Person and Monster and the aboleth's Dominate Mind,
  `controlled` with `immuneWith: charmed`; the pit fiend's Bite, `lingeringDamage` and `noHealing` with `immuneWith:
  poisoned`). Tied by the text but with no link yet (the data field the books session would add, `immuneWith: <the
  condition>` on the sibling): bearded devil Beard (`noHealing`, until the poison ends) and bone devil Infernal Sting (`noHealing`, while Poisoned), vrock
  Spores (`lingeringDamage`, while Poisoned), dretch Fetid Cloud and Stinking Cloud (`actionLimit`, while Poisoned),
  Contagion (`disadvantage`, while Poisoned), Ensnaring Strike (`lingeringDamage`, while Restrained), Weird
  (`lingeringDamage`, on a Frightened target), Irresistible Dance (four modifiers, while
  Charmed), Abjure Foes (`actionLimit`, while Frightened). Books, by count over a scratch copy: 335 such lists (305
  `onFail`, 19 `effects`, 3 `onHitSave.onFail`, 3 `onHit`, 5 in passives), with 58 `lingeringDamage`, 32 `controlled` and
  1 `noHealing` siblings, none carrying `immuneWith` yet, and no `applyCondition` carrying it.
- #318, what plays today: nothing. No reader plays a lasting sibling beside a condition from the same application: a
  spell's save that deals no damage plays only conditions and rough ground, so any modifier beside them keeps the spell
  from playing (Dominate, Irresistible Dance, Contagion's failure); a damaging spell leaves its condition off as a rider
  that is told, and its one played rider (Disadvantage on the next attack) is not tied to one; a feature's save plays
  damage alone (`onFail` told); a monster's `onHitSave` and save actions are told and left off (the pit fiend's Bite
  plays its piercing damage alone); and a modifier carrying `immuneWith` is told wherever it is read
  (`KnownKeys.modifierEffect`), so a linked sibling never plays without its condition. No census or count moves, and
  nothing plays stronger than printed, so no tie is built yet (rule 5): it is owed to the first slice that plays a
  sibling.
- #319, read in `AfflictionFile.kt`: `immuneWith`, one of the conditions, on a failed save's `applyCondition` (a word
  that is none is refused); `afflictionOf` keeps each condition's in `Afflicts.immuneWith` (given condition to the one
  it is kept off with). Played in `ConditionImmunity.kt`'s `givenOf`, which `Casting`'s affliction and `SpellWorth`'s
  worth both read: a target immune to a condition, or to the condition that one is kept off with, is not given it. On a
  spell's hit (`OnHitFile.kt`) and in a command's Prone (`CommandFile.kt`) it is told and that condition left off
  (weaker, never stronger); no content writes it there.
- Tests: `ImmuneWithTest` (5: a made-up venom gives a goblin Poisoned and Unconscious; a goblin immune to Poisoned gets
  neither; one immune to Unconscious still gets Poisoned; one immune to Poisoned is still Blinded by a venom that also
  blinds; the judge counts nothing for it at a lone goblin immune to
  Poisoned); `SpellAfflictionReadTest` (1 more: a condition kept off by immunity to another reads beside it);
  `HitConditionReadTest` (1 more row) and `CommandReadTest` (1 more): `immuneWith` told there.
- Mutation (`<scratchpad>/s318/mutants.py`, `run.py`, `out.txt`): 22 and a control in `ConditionImmunity.kt`,
  `Spell.kt`'s `Afflicts`, `Casting.kt`, `SpellWorth.kt`, `AfflictionFile.kt`, `OnHitFile.kt` and `CommandFile.kt`,
  counted in this slice's four test classes; 19 killed, the control survived. Survivors: `Afflicts.equals` and
  `hashCode` without `immuneWith` (value equality, which no behaviour reads apart from the reader tests' comparison;
  the reader's own loss of it, read as nothing, a wrong key, an empty map, the pair swapped or the first piece's alone,
  is killed); and the judge dropping `foe.has` (behaviour from before this slice, which its own worth tests hold:
  `EntangleWorthTest`, `PartyLaughterTest` and `PartySleepTest`).
- SmartPlayParityTest and `DndBlackBoxPartsTest`: unchanged (no shipped content writes `immuneWith` on a condition,
  and no sibling plays).
- Owed: (1) the tie itself, with the first slice that plays a sibling beside its condition (a monster's `onHitSave`,
  the pit fiend's Bite first; D41a's `controlled`): an effect carrying the link ends with its condition from its source
  on every path, which needs the link kept on `ActiveEffect` (a save addition) and the cure ending the tied effects,
  since `conditionRemoved` drops only the condition. (2) The same gap for #319's pair once a spell writes it: Lesser
  Restoration curing Poisoned leaves the Unconscious that is kept off with it until the save, Concentration or the
  minute ends it (every other way ends the spell's conditions together); no content writes it yet. (3) The books
  session's `immuneWith` on each tied sibling listed above, and over the books' 335 lists where the text ties them.

**#320: foes a save strikes kept together, near the first or in one cube (2026-12-21).** From #320 (queue #238), moved
out of #307. Two targeting shapes for a save spell's foes chosen by the caster: the rest within N feet of the first
(Chain Lightning's bolts within 30 feet of the first target) and up to N creatures of the caster's choice inside one
cube (Slow's six in a 40-foot Cube). Neither is written in the data yet: srd52 cut Chain Lightning to one target
(books e343c730) and writes Slow (and the stone golem's Slow) as six creatures anywhere in range, whose failure's
`modifier` effects #307 has yet to play; the books' restore list (re-roll-books#33, `targets-near-each-other`) names
the first shape `within: N`. The old rules played both as N creatures anywhere in range; the SRD wins (deliberate
difference below). Expected values come from the SRD 5.2.1 text and the fixtures' own geometry.
- Proposed keys (Kotlin-only; the books session adds the data): `within: N` on a targeting of creatures, side
  `enemy` (Chain Lightning: `{ creatures: 4, range: 150, side: enemy, within: 30 }` with `upcast.perSlotLevel.addTargets: 1`);
  `creatures: N` on an area targeting of a cube with `choice: true` (Slow: `{ area: { shape: cube, radius: 40 }, range:
  120, side: enemy, choice: true, creatures: 6 }`).
- Domain: `Spell.Resolution.Save` gains `targets` (the foes it strikes, 1 by default) and `together`
  (`Together.NearTheFirst(feet)` or `Together.InACube(side)`), an area keeping neither; `targetsAbove` is `targets` plus
  `moreTargets` a level.
- Reader (`AimFile.kt`, `SpellMaking.kt`): `within` (whole, at least 5) on foes reads `Aim.Creatures(near)`; on another
  side it is told at `within`. A cube of the caster's choice with `creatures` reads `Aim.ChosenInCube`; `creatures`
  on a cube not of the caster's choice, or on a sphere or a cube from the caster, is told. Kept foes play for a save
  dealing damage or afflicting; a spell attack, darts, a command or a gift at kept foes is told at `targeting`.
  `within` joins `KnownKeys.creatures`, so a feature's or stat block's targeting tells it rather than refusing it.
- Rules (`KeptTogether.kt`): the player picks through the existing `ChooseTargets`/`PickTargets` path, offered only
  creatures that keep the shape, so any other answer is refused (`Not a choice of target now`). Near the first: the
  first in reach as before; then the spell's side within the feet of the first, not behind Total Cover from it,
  wherever they stand from the caster (the bolts leap from the first). Taking back the first keeps only the picks near
  the new first, and none when that one is out of reach. In a cube: those that fit with every pick inside one cube
  aimed at a square of the map within range (the aim and squares as `RoughCube` lays them), so a creature past range
  inside such a cube counts, and none behind Total Cover from the aim square (the glossary's Area of Effect rule, the
  check `CubeAt` and `RoughCube` make, `unwalled`). Fewer creatures than the count cast at those picked, as before. Each target saves against
  one roll of damage, or is afflicted, as a save at more foes already played.
- Bot (`keptPool`, `nextTarget`): each foe struck counts the same, as an area's foes do, so it maximises how many it
  strikes (at most the count). Near the first: the first is the foe in reach keeping the most eligible within the feet
  of it, ties to `nextTarget`'s order (still standing nearest to dropping, then the Initiative order); then the
  eligible near the first in that order. In a cube: the cube aimed row by row holding every pick and the most eligible,
  the first of equals; then those inside in `nextTarget`'s order. `castWorth` weighs a kept cast as the foes the caster
  would pick (`picksOf`), not the best in reach. Spells without `together` pick, weigh and draw as before.
- Tests: `KeptNearTheFirstTest` (12), `KeptInACubeTest` (20), `SpellKeptTogetherReadTest` (12); `SpellSeen` shows
  `together`.
- Mutation (`<scratchpad>/s320-impl/run.py`, `mutants.py`, `mutants.log`): 32 planted in `KeptTogether.kt`, `TargetPicking.kt`, `Casting.kt`, `SpellWorth.kt`, `Spell.kt`,
  `AimFile.kt` and `SpellMaking.kt`, each run alone, kills counted in the three classes above; the controls passed.
  31 killed (five after the first pass, by the row, column, re-anchoring, capped-first and one-target-attack cases
  added). The one survivor, the first kept by its own id, was equivalent (the first stands 0 feet from itself) and
  the guard was removed. The validator's pass then found five survivors (a chosen cube's range, the cover near the
  first, the cube's bounds one off on each axis, `creatures` told on a cube from the caster); the fix adds a test for
  each, and Total Cover from a cube's aim (`mutants2.py`, `mutants2.log`): 9 planted on the touched lines, all killed
  (one after the bot's walled-cube case was added), controls passed. Re-validation then found cover measured
  from the caster surviving (both cube checks and `unwalled`), as the walled fight hid each goblin from both; four cases
  where the caster and the aim differ, for the offers and the bot, killed all 3 (`mutants3.py`, `mutants3.log`).
- Saves: none new (the frames and choices are the existing ones). Parity, census, `DndBlackBoxPartsTest`: no shipped
  data writes either shape, so nothing plays differently:
  `SmartPlayParityTest` gains and loses no seed, the censuses and `DndBlackBoxPartsTest` pass unchanged. Full check
  after merging main at 12143d60: 11007 tests, 4 skipped, 0 failed; after the fix, 11014 tests, 4 skipped, 0 failed; after the cover cases, 11018 tests, 4 skipped, 0 failed.
- Deliberate difference: the old rules let every one of Chain Lightning's and Slow's targets stand anywhere in range;
  the SRD keeps the bolts within 30 feet of the first and Slow's creatures inside one 40-foot Cube.
- Owed: the data (books session: srd52 Chain Lightning restored with `within: 30` and `addTargets: 1`; Slow and the
  stone golem's Slow with the cube once #307 plays a failure's `modifier`); monster save actions are not read yet, so a
  stat block's own kept targets wait for them; objects as targets (Chain Lightning); a sphere or other area with a
  count.

**#322: a Multiattack's alternative to one counted attack, and an attack used beside a full count (2026-12-21).** From
#322 (queue #238, split out of RQ6, #304). `monster/MultiattackRoutines.kt` only; no engine change, saves untouched.
- Rule (the stat blocks' own Multiattack sentences): an attack named as the alternative to a counted one, in a count
  over names joined by "or" ("one Claw or Sting attack", "two Claw, Spear, or Longbow attacks"), is made in place of
  that one counted attack: the canoloth's routine (one attack of a two-name alternative, then one Claw) chosen by Tongue is Tongue,
  Claw (was Tongue, Tongue); the tlincalli's Spiked Chain is Spiked Chain, Sting (was twice); the drow house captain's
  routine (two Scimitar attacks, then one attack of a two-name alternative) chosen by Hand Crossbow is Scimitar, Scimitar, Hand
  Crossbow (was Hand Crossbow as often as the count). The counted attack is the name the count stands in front of,
  wherever it is printed. Where the alternative shares the only count ("two A or B attacks"), the
  swap gives Morningstar, Morningstar, as before.
- Rule: of a routine whose counted attacks leave no room, each other attack the sentence names beside them ("two A
  attacks and uses B"; "two A attacks and two B attacks, using C too") is made once after the
  counted ones, whichever attack of the routine is chosen. Before, the counted ones were made alone, and the other
  attack chosen was made as often as the count. `MultiattackRoutinesTest`'s "with no room left an attack named beside
  the counted ones is made alone as often" pinned that wrong rule; it is now "with no room left an attack used beside
  the counted ones is made once after them" (the vampire's shape), and "with more counted than the multiattack makes
  an attack named beside them is made alone as often" is now "... is made once after them".
- Deliberate difference: the old engine's routines (D8's port) repeat the alternative and the attack named beside a
  full count as often as the count. The sentence decides; the old engine is left alone. No oracle value: the expected
  routines come from the printed sentences, through a port of the reader old and new (`<scratchpad>/s322-impl/port.py`,
  `cases.py`, `cases.out`).
- Census, the port over every stat block of shipped srd52 and of the books at origin/main 009f87b7 (947 with a
  Multiattack sentence and a count; `census.out`): shipped srd52, none changes, so `MonstersTest` and the other census
  tests, `SmartPlayParityTest`'s seeds and `DndBlackBoxPartsTest`'s pins do not move. Books, four: the canoloth's
  Tongue, the tlincalli's Spiked Chain and the drow house captain's Hand Crossbow, as above (the captain's count is 1
  in the data, so its Hand Crossbow went from once to Scimitar, Scimitar, Hand Crossbow), and Krik'thir the
  Gatewatcher's routine, a Bite named with "a" before two Claws (count 2; "a" is no count word, so its Bite is named beside
  a full count): Bite and Claw were Bite, Bite and Claw, Claw; both are now Claw, Claw, Bite, as printed. The vampire's
  and vampire spawn's Bite is a save, read as told, so it joins no routine and their routines are unchanged.
- Tests: `MultiattackRoutinesTest` (13 to 18, 5 new: an alternative to the first counted attack; the counted attack
  found by its count with the alternative printed first; an alternative to the last counted attack; "two Javelin or
  Morningstar attacks"; a count over three names joined by "or"; and the two rewritten above). Their sentences are
  made up (2026-12-21: they first copied book stat blocks', now rewritten).
- Mutation (`<scratchpad>/s322-impl/mut.py`, `mut.out`): a control and 30 mutants in `MultiattackRoutines.kt`, each
  alone, kills counted in `MultiattackRoutinesTest`; the control survived, 28 were killed (one, the counted attack
  taken as any name in the run, after the printed-first test was added). Two survive, equivalent on every stat block
  (`equiv.py`: 0 of 947 differ): the counted attack taken as the last name at the run's start rather than the first
  (two names start a run together only when one name begins another, which the count reading already misreads), and a
  name in the run allowed to span a comma (the run's list already admits commas between names, and none is in a name).
- Owed: none.

**#323: the srd52 xorn's and troll's Charge left out (2026-12-21).** From #323 (queue #238). Data and fixture only, no
engine change. The srd52 YAML wrote each Charge as a Bonus Action Dash (`bonusTactics: [dash]`, the troll's with
`half: true`), but the printed Charge is a move straight toward an enemy the creature senses (xorn) or sees (troll),
up to its Speed (or Burrow Speed) or half of it.
- Deliberate difference: the Charge isn't played yet, so it is left out of `plugins/rules/srd52/monsters/srd.yaml`
  (a `shortcut: charge:` comment on each stat block) rather than played as a Dash in any direction, which plays
  stronger than printed. The xorn no longer dashes with its Bonus Action; the troll never did (its `half` was told and
  gave no tactic), so for it only that tell goes.
- Fixture: `SrdMonsters.xorn` has no bonus tactics, and its header note no longer names the Charge. `MonstersTest`
  (which compares the shipped xorn with it) passes with it; no census or count moves, since no count reads bonus
  tactics or the `half` tell.
- SmartPlayParityTest and `DndBlackBoxPartsTest`: unchanged (no shipped adventure places a xorn or a troll).
- Owed: the Charge itself, when a bonus move straight toward a sensed or seen enemy plays (a movement key, or
  #320-style targeting); then both stat blocks write it again.

**#324: targets kept within reach of each other, and stat-block targeting that spares the grappled, the user and those outside its space (2026-12-21).** From #324, #320's second part (queue #238), widened by the books session (re-roll-books#33).
Four Kotlin-only targeting keys, the books session to write the data. Rules text: Xanathar's Cause Fear and Elemental
Bane (books' printed `text`, "within 30 feet of each other"), the giant crocodile's and tyrannosaurus rex's Tail (MM and
srd52 `text`), the swarms' and the water elemental's "in its space", the unicorn's Blessing ("another creature").
Expected values come from that text and the fixtures' geometry; the old rules had no such keys.
- Proposed keys:
  - `withinEachOther: N` on a targeting of creatures, side `enemy`: every two targets within N feet of each other, each
    within range (Cause Fear: `targeting: { creatures: 1, range: 60, side: enemy, withinEachOther: 30 }` with
    `upcast: { perSlotLevel: { addTargets: 1 } }`; Elemental Bane: `{ creatures: 1, range: 90, side: enemy,
    withinEachOther: 30 }`, same upcast). A separate key, not a shape of `within`: `within` measures from the first
    target, which may stand past range (Chain Lightning's leaping bolts), while this measures every pair and keeps every
    target in range; the printed words map one to one and neither key's reader changes. Writing both is told
    (`withinEachOther`), as is either on another side.
  - `notGrappledByUser: true` on a stat block attack's targeting: it may not target a creature its monster grapples
    (crocodile and tyrannosaurus Tail: `targeting: { creatures: 1, range: 10, side: enemy, notGrappledByUser: true }`,
    with the stat block's `multiattack: 2`). Anything but true or false is refused; on a spell's or a feature's
    targeting it is told.
  - `inOwnSpace: true` on a targeting of creatures: only creatures in the user's own space (swarm of ravens'
    Cacophony, water elemental's Whelm). Read and told everywhere, so the action is left out as today.
  - `notSelf: true` on a targeting of creatures, side `ally`: not the user itself (unicorn's Blessing, pirate admiral's
    Rally: `targeting: { creatures: 1, range: 5, side: ally, notSelf: true }`). Read and told everywhere.
- Domain: `Spell.Resolution.Save.Together.WithinEachOther(feet)`; `Monster.Action.sparesItsGrappled`.
- Reader: `AimFile`'s `Aim.Creatures` keeps a `Together` (`within` or `withinEachOther`) in place of #320's `near`;
  `ReachFile`'s `ATTACK_REACH` (MonsterActionFile's targeting) reads `notGrappledByUser`, every other reader telling it
  through `KnownKeys.creaturesWhenTrue`, which also holds `inOwnSpace` and `notSelf`; `KnownKeys.creatures` holds
  `withinEachOther`.
- Rules, within each other (`KeptTogether.kt`): the player is offered those in reach (range, not behind Total Cover)
  within the feet of every one picked, so any other is refused (`Not a choice of target now`); taking one back keeps the
  rest. The bot picks from the eligible that belong to the largest set all within the feet of each other, at most the
  count left (`mostWithin`), then `nextTarget`'s order; `castWorth` weighs it by those picks as #320 does. The search
  goes depth first, passing over sets that can't beat the best found. With no set of the count, every set lies in one
  box N feet across holding fewer than the count, so a 30-foot keeping of nine tries at most about 49 boxes of 2^8 sets
  for each creature, about C(n, k) at worst. It stops after 20,000 sets with the best found so far (a `shortcut:`).
  `KeptWithinEachOtherCrowdTest` times 30 goblins in range against nine targets, scattered, packed, and spread so
  that eight fit in any 30-foot box and nine never do (the hardest of the three). They took about 5, 7 and 22 ms here,
  against a 2-second limit. None reaches the stop.
- Rules, sparing the grappled (`Grappling.kt` `spares`): an action printed so is not offered at a creature that has
  the Grappled condition from its monster (`foesInReach`), and its roll in a routine is not made at one (`attackRoll`):
  the crocodile biting the creature it holds makes the Bite alone. Who grapples whom is the Grappled effect's caster.
- Tests: `KeptWithinEachOtherTest` (10), `TailSparesTheGrappledTest` (4), `SpellKeptTogetherReadTest` (+5, 17),
  `MonsterSparesTheGrappledReadTest` (5), `SharedKeysToldTest`'s spell targeting row (+3 keys). Fixtures:
  `FEAR_RING` (KeptTogetherFixture), the made-up giant crocodile (`CrocodileFixture`, in `ARENA_RULEBOOK`).
- Mutation (`<scratchpad>/s324-impl/run.py`, `mutants.py`, `mutants.log`): 33 planted in `KeptTogether.kt`,
  `Grappling.kt`, `Attacking.kt`, `AttackRoll.kt`, `Monster.kt`, `AimFile.kt`, `ReachFile.kt`, `MonsterActionFile.kt`,
  `KnownKeys.kt` and `SpellMaking.kt`, each run alone, kills counted in the five classes above; the controls passed.
  33 killed, five after the first pass (the count left after a pick, every pair rather than any, exactly 10 feet apart,
  a lone goblin counting itself, `withinEachOther` under 5 feet), by the four tests added for them.
- Saves: none new (no new frame, choice or event). Parity, census, `DndBlackBoxPartsTest`: no shipped data writes any of
  the four keys, and the crocodile of the tests is made up, so nothing plays differently: `SmartPlayParityTest` gains
  and loses no seed, the censuses and `DndBlackBoxPartsTest` pass unchanged. When the books session restores the
  Tails (`multiattack: 2`), the srd52 giant crocodile and tyrannosaurus rex make Bite and Tail each turn: a census of
  played actions and any adventure fielding them move with that data commit, not this one.
- Full check (`check --rerun-tasks`) after merging main at 98848c95: 11096 tests, 4 skipped, 0 failed.
- Validator: PASS on b517e08c. Two tests added for its survivors: a player's weapon still offered at a creature the
  player grapples (`spares` reading `!= false`), and `WithinEachOther(3)` refused (`SpellSaveTest`). Each was seen to fail
  against its mutant. The pruning and the 20,000-set stop change no pick in any test. They are kept for time, not
  results, so planting defects in them is equivalent.
- Deliberate differences: the old rules had none of these keys, so the data cut each case. Where the data now writes
  them, a Tail spares the creature its monster grapples and Cause Fear's and Elemental Bane's upcast targets stand
  within 30 feet of each other, as printed.
- Owed:
  - the data (books session): the Tails with `notGrappledByUser` and `multiattack: 2`; Cause Fear and Elemental Bane with
    `withinEachOther: 30` and `addTargets: 1` (Elemental Bane's `bane` modifier still waits for #307; Cause Fear's
    construct and undead `edges` are told and play as for Sleep).
  - a monster's Bite does not grapple yet (an `onHit` `applyCondition` is a rider told and left off), so no monster holds
    anyone in play and `notGrappledByUser` bites only once hit riders play; a routine has one target, so a Tail whose
    target is held is not made rather than turned on another creature in reach (weaker), and the bot's threat still
    counts it.
  - `inOwnSpace`: creatures never share a square (a move can't end on an occupied one, and a creature fills one square),
    and Cacophony and Whelm are save actions, not read yet; it plays with entering a swarm's space. The swarm of
    stirges' case is a rider gated on the target's space, not the attack's targeting (the attack reaches 5 feet), so it
    needs a rider condition rather than this key.
  - `notSelf`: the cases (unicorn's Blessing, pirate admiral's Rally) are a stat block's healing and Advantage, which
    don't play; no spell or feature written for allies needs it yet.

**RQ6 (#304): a Multiattack's counts after a name, its replacements, and the older wording (2026-12-21).** From #304
(queue #238) and the book cases on re-roll-books#31. `monster/MultiattackRoutines.kt` only; no engine, kernel,
content-yaml, data or save change.
- Rule (the stat blocks' own Multiattack sentences, SRD 5.2.1 wording): a count written after an action's name is its
  count ("uses Antennae twice", "uses X three times"); an "or" before "uses" or "it uses" offers another routine, as an
  "or" before a count does ("three Radiant Sword attacks or uses Holy Burst twice"), so the two are never made together.
- Rule: a sentence going on with the Multiattack is read with it. One saying what it also makes or uses adds to each
  routine. One saying an attack can replace some of its attacks ("It can replace one attack with a Talons attack", the
  passive form with "can be replaced by", "replace two attacks", "replace the Claw attack", "replace any attack") makes that attack, where no routine names it already, in place of as
  many of the first routine's last attacks, or of each where it can replace any: the srd52 roc's Talons is Beak,
  Talons; the werewolf's Bite is Scratch, Bite. An X it replaces with that is no attack with the action alone (a save,
  "a use of Spellcasting", a breath) joins no routine, so the attack is kept and X stays told, as before.
- Rule: the older wording, which counts the weapon each attack is made with, is read as the newer: a count of
  attacks "with its" weapon, counts each "with its" weapon after a colon, counts "times with" a weapon, an attack
  only one of the attacks can be, and a weapon after "or" ending the phrase without "attack" as the alternative to the
  one counted before it. A name is read in the singular or the plural and may begin with a sign (a +1 weapon); a soft hyphen inside
  a printed name is read as nothing; and "Multiattack" counts as the heading only with its full stop, so a trait that
  names the Multiattack before its heading is not read as the sentence.
- The ray trap (#304's coordinator requirement): the beholder family's ray action (monster-manual beholder,
  death-tyrant, beholder-zombie, spectator; `randomAction`, `times: N`) is no attack with the action, so it is told and
  joins no routine, and the count read after its name makes no rays at all; N times N rays can't happen. Option (b)
  (an action with `times` counts once in a routine) has nothing to attach to until a monster's `randomAction` plays.
  `MonsterMultiattackReadTest`'s test of a made-up stat block of that shape pins its Bite made once and no ray
  routine; it fails as soon as the ray action joins a routine, which is where (b) is owed.
- Deliberate difference: the old engine reads neither counts after a name, nor the sentences going on, nor the older
  wording. The sentence decides. No oracle value: the expected routines come from the printed sentences.
- Census (`<scratchpad>/s304-impl/`: `extract.mjs` lists every stat block with a Multiattack sentence; `Main.kt` runs
  the reader itself, copied by `build.sh`, before and after; `cdiff.mjs` diffs): shipped srd52 (181 entries) and
  books at origin/main a9b47a1a (771). srd52, 18 change, every one an attack a second sentence lets replace one
  attack: dragon turtle's and ice devil's Tail, roc's Talons, werebear's, wererat's, weretiger's and werewolf's Bite,
  wereboar's Gore (each now the first routine with its last attack replaced), and the adult and ancient brass, bronze,
  gold, red and silver dragons' Scorching Ray, Guiding Bolt and Ice Knife, spell attacks that do not play, so their
  routines are dropped from `Monster.stats` as before. No shipped adventure places any of them, so `SmartPlayParityTest`
  and `DndBlackBoxPartsTest` do not move. Books, 46: the same replacements in monster-manual (roc, dragon-turtle,
  ice-devil, the five lycanthropes, arcanaloth, ghast-gravecaller, the dragons and dracolich, bullywug-bog-sage, whose
  "any" makes its spell attack twice), adventures-in-faerun (biha-babir, sammaster-dracolich-form, werewyvern),
  ravenloft-horrors-within (chakuna, harkon-lukas, loup-garou, vladeska-drakov, wereraven), netherils-fall
  (phaerimm-elder), monsters-of-the-multiverse (drow-shadowblade) and world-of-warcraft (n-raqi-faceless-one, and
  abomination's "any", its ranged attack three times); the older wording in curse-of-strahd-rules: baba-lysaga-s-creeping-hut
  (its first attack once to three times, its second replacing one), ezmerelda-d-avenir, mongrelfolk and strahd-zombie
  (each now the printed mix; the zombie's Bite was three Bites), rahadin (its second weapon once to twice),
  strahd-von-zarovich (Bite twice to once) and wereraven (its ranged weapon twice to once); monsters-of-the-multiverse
  amnizu (its second sentence's attack once to twice) and kraken-priest (its second attack once to twice, a soft hyphen
  in its name); world-of-warcraft infernal (Slam once to twice, its heading found). Read as before: monster-manual yeti, abominable-yeti, yochlol, yuan-ti-abomination and
  the yuan-ti-malison types (their other action is a save or Spellcasting, told; their attacks were read right),
  glabrezu, mummy, mummy-lord, monsters-of-the-multiverse froghemoth, and the beholder family.
- Tests: `MultiattackCountAfterTest` (4), `MultiattackGoingOnTest` (10), `MultiattackOlderWordingTest` (9), and
  `MonsterMultiattackReadTest`'s ray-action stat block (1 more, 4).
- Mutation (`<scratchpad>/s304-impl/mut/mut.py`, `mut.out`): a control and 36 mutants in `MultiattackRoutines.kt`,
  each alone, kills counted in the `Multiattack*Test` classes; the control survived, 35 were killed. The one survivor,
  the "also" sentence joined to a routine without " and ", made no difference on any stat block (census unchanged),
  so the joiner was removed. A first round's survivors were killed by tests (a count written in the data differing from the printed one; a
  replacement taking the first routine's place) or removed as dead code: an "or her" rule the alternative's run already
  covered, the replacement read only after "with" or "by" (an attack named before it is always one a routine names),
  and a case-insensitive replacement reading.
- Full check: `check --rerun-tasks --continue` exit 0, fresh result files 11126 tests, 4 skipped, 0 failed.
- Owed: a monster's `randomAction` (the beholder family's ray action) and, with it, option (b): an action with `times`
  counted once in a routine. Counts of melee or weapon attacks the reader can't tie to an action
  (curse-of-strahd-rules broom-of-animated-attack, strahd-s-animated-armor, wereraven: its other attacks stay once each;
  strahd-von-zarovich: his Unarmed Strike stays once); each plays weaker than printed, never stronger. Which attack a replacement takes the
  place of when the sentence names it ("replace one Claw attack with ..."): the last is taken (no stat block has an
  attack replacing a named one that isn't its last). Save actions and Spellcasting beside attacks (the yeti
  family, yochlol and yuan-ti above; srd52 kraken's Fling, glabrezu's Pummel, mummy's Dreadful Glare; and every
  replacement whose action is a save) play when monster save actions do. monsters-of-the-multiverse sea-spawn's counted
  attack names a trait, not an action; death-kiss's replacements and adventures-in-faerun spore-of-moander's second
  routine are not read (the first names no action, the second only the attack its first routine counts).

### After milestone B (families; each must be re-cut into M slices by whoever reads its files line by line)

These are named so nothing is forgotten, not designed. Sizes are of the family.

| # | Family | TS | Size | Needs |
|---|---|---|---|---|
| D31 | Reactions as moments (`react` frames), then roll reactions, damage hooks, spell hooks, guards | `combat/reactions.ts`, `attack/{roll-reactions,hit-reactions,guards,retaliation}.ts` | XL (5-6 slices) | S11 (`ask`) for the player's own |
| D32 | Zones and areas in play (ticks, entry, walls, bursts, light) | `zones.ts`, `combat/areas.ts`, `effects/spell-zones.ts` | L (3) | D21 |
| D33 | Remaining leaf effects, by the survey's six groups | `effects/leaf.ts`, `resolution.ts` inline kinds | XL (6+) | D21; burn-down list |
| D34 | Counterspell, Dispel, casting riders, metamagic, cast options, invocations, multi-turn casting | `counter.ts`, `dispel.ts`, `school.ts`, `metamagic.ts`, `class-options.ts`, `cast-options.ts`, `invocations.ts`, `casting.ts` | XL | D31 |
| D35 | Smites, strikes, projectiles, miss riders, weapon riders, ranged smite | `attack/{smite,strike-options,projectile,miss,riders,hit-features,hit-saves}.ts`, `strikes.ts`, `weapon-riders.ts`, `ranged-smite.ts`, `spell-riders.ts` | L (3) | D17 |
| D36 | Magic items: attunement (its smallest part built with S10) and its save, charges, curses, variants, replicate, study, coat, store spell | `gear.ts` rest, `stats/items.ts`, `variants.ts`, `effects/magic-items.ts`, `actions/items.ts` | L (3) | D22 |
| D37 | Summons, familiars, feature companions, retinue | `summon.ts`, `companions.ts`, `familiar.ts`, `stats/{companions,monsters}.ts` summon parts | L (3) | D21 |
| D38 | Forms: Wild Shape, Polymorph, shape-shifting (queued by M4b: monster Bonus Actions and a stat block's shape as state, so ravenloft-horrors-within:monster/harkon-lukas shifts as the old policy does, `shapeGain` 32) | `forms.ts`, `form-choice.ts` | M-L | D21 |
| D39 | Legendary and lair actions, legendary resistance, multi-headed, swallow | `legendary.ts`, `heads.ts`, `swallow.ts` | L (3) | D21 |
| D40 | Mounts, height and falling, movement modes, anchors, teleport, forced movement | `mounts.ts`, `falling.ts`, `movement-modes.ts`, `anchor.ts`, `effects/forced-movement.ts` | L (3) | D15 |
| D41 | Fear, confusion, madness, duel, charm/control (`policy` flag S7), trade | `fear.ts`, `confusion.ts`, `madness.ts`, `duel.ts`, `trade.ts` | L (3) | D21 |
| D42 | Environment, disease, hazards, scene damage, tool and feature checks | `environment.ts`, `scene.ts` `sceneDamage`, `explore.ts` rest, `tools.ts` | L (3) | D21, D23 |
| D43 | Casting between fights; swapping answers; story-granted options; reincarnate and clone; time for the dead (`sceneEntered`) | `camp.ts`, `swap.ts`, `grant.ts`, `reincarnate.ts` | L (3) | S10 |
| D44 | Classes beyond the four SRD pregens and levels beyond 3; species traits; feats | rest of `stats/character.ts`, `trait-rules.ts`, `class-rules.ts`, `feature-rules.ts` | XL, one slice per class and tier | D24 |
| D45 | Variant rules, carrying and encumbrance, wish | `variant-rules.ts`, `carry.ts`, `wish.ts` | M | Q5 |
| D46 | Lint and coverage as a tools module; a pregen's `hitPointGain` that differs from the rule's Hit Points (from D29b2a) | `lint.ts` | S | after everything |

---

## 4. Dependency graph

```
D1 ─┬─ D5 ─┬─ D6 ─┬─ D8 ─── D9a ── D9b ─┐
D2 ─┤      │      │                     │
D3 ─┼──────┘      └─ D7 ────────────────┤
    │                                   ├─ D13 ─ D14 ─ D15 ─ D16 ─ D17 ─┬─ D18 ─ D19 ─ D20a ─ D20b ─┐
D4a ─ D4b ──────────────────────────────┤                               ├─ D21a ─ D21b ─ D21c ─ D24c,d
D3 ── D10 ─ D11 ─ D12 ──────────────────┘                               ├─ D28                      ├─ D30
                                          D13 ─┬─ D22                   └─ D27 (after D18)          │
                                               └─ D23 ─ D24a-d ─ D25 ─ D26a ─ D26b ───────────────┘
                                          D29 (needs E9)
```

**Can start NOW, against the kernel as it stands, with no seam change:** D1, D2, D3, D4a. Then, as their inputs
land and still with no seam change: D4b, D5, D6, D7, D8, D9a, D9b, D10, D11, D12. That is twelve slices (fourteen
with the a/b splits) of pure rules and state.

**Parallel sets (disjoint files and packages):**
- Wave 1: D1 (`ability`), D2 (`dice`), D3 (`damage`), D4a (`grid`) — four agents at once.
- Wave 2: D4b (`grid`), D5 (`dice` formula files), D10 (`state`), then D6 / D7 (`content`, different files; both
  touch nothing shared but `Rulebook`, which D9a introduces, so no clash).
- Wave 3: D8, D11, D12 in parallel; then D9a → D9b in sequence (same files).
- After D17: D18, D21a, D28 in parallel; D22 and D23 in parallel with all combat slices (they only need D12, D13).
- The one shared file is the sealed roots (`DndEvent`, `DndFrame`, `DndResume`, `TurnChoice`, `LeafEffect`,
  `Modifier`, `Passive`). Kotlin sealed subclasses may live in any file of the same package and module, so each
  slice adds its own files; only the system's `when` dispatch (`DndSystem.runFrame`, `DndState.apply`) is edited by
  every slice. Keep those two as thin `when`s that delegate, so parallel slices conflict on one line each.

**Must wait for kernel seam changes (engine track edits the kernel; small):**
- D13 onward: S1 (state in handlers), S4 (content at construction), S5 (own events), S9 (party roles, settings).
- D14: S2 (`EncounterOptions`), S3 (encounter outcomes, `PartyDefeated`). D17: `ActorDowned`. D25: `LevelGained`.
- D20: S6 (typed decision for policy). D22/D23: S10 (scene hooks, built) for the sheet actions and rests offer; their
  effects and frames do not need it.
- D31: S11 (`ask`). D41: S7.

**Must wait for the engine's run / turn-loop slices:** only D29 (registry, E9) and D30 (E9 to E16). No other D
slice needs the run layer, because tests drive frames with a local `settle`, as the TS tests do.

---

## 5. Content

### 5.1 What is domain

Every entry kind D&D plays is a domain class in `plugins/dnd` with a nested `Id`, built only valid:
`CharacterClass`, `Subclass`, `Species`, `Background`, `Feat`, `Feature`, `Spell`, `Item` (sealed: `Weapon`,
`Armor`, `Shield`, `Gear`, `Tool`, `MagicItem`), `Monster`, `Companion`, `Pregen`, and later `RollTable`, `Trap`,
`Hazard`, `Poison`, `Disease`, `EnvironmentalEffect`, `DungeonFeature`, `EncounterBudget`. The mechanics inside
them are domain sealed hierarchies: `Activation`, `Cost`, `Targeting`, `Resolution`, `LeafEffect`, `Passive`,
`Modifier`, `Formula`/`Term`, `Amount`, `Damage`, `Duration`, `ScaleStep`, `ChoiceDef`, `Answer`.
The adventure-side values are domain too: `DndEncounter`, `DndCheck`, `DndEffect`, `DndPredicate`, `Battlemap`.
`Rulebook` is the run's content as D&D reads it: typed lookups in precedence order; `Rulebook.of(…)` returns the
rulebook or typed findings (a reference to nothing; a pregen naming a class with no level data).
Text kinds that play never reads (glossary, lore, monster families, lairs' prose, downtime) are NOT D&D domain;
they are the UI's concern later.

### 5.2 What the later YAML adapter must provide (not designed here)

- For each content folder D&D declares, decode an entry file into that kind's domain class, reporting a typed
  finding per entry that does not fit (the zod error's replacement).
- Decode an adventure's `encounters.yaml` into `DndEncounter`, a scene's `check:` into `DndCheck`, a
  `{kind: system, effect: "dnd5.5e:…", args}` into the `DndEffect`, and a system predicate into `DndPredicate`.
- Resolve `playsAs` (twin entries share one encoding) and `replaces`, apply precedence (S12), and leave out any
  entry with `reprint` (a 2014 entry that has a 2024 version) from what plays.
- Derived item versions (TS `deriveItem`, ids `<id>--<n>`): either the adapter expands them or `Rulebook` derives
  on lookup; decide in D36.
- Hand D&D a `Rulebook` (through S4's factory) and the kernel its generic view (ids, for references and the hash).
- Because this adapter must name D&D classes, it is a D&D-specific adapter module, `adapters/output/dnd-files`,
  which this track builds, depending on `plugins/dnd` and the generic YAML adapter (`adapters/output/content-yaml`),
  not part of the generic one. D&D's save mapping, `DndRecords : SystemRecords<…>`, is an adapter too and sits in the
  same module beside `DndFiles`, on `adapters/output/save` and never on `save-json` ([engine plan, section 40](engine-slices.md#40-slice-32-in-detail)), as
  d6's `D6Records` sits beside `D6Files`. No module under `plugins/` depends on an adapter. The engine track's E14
  should leave that seam: "a system's entry decoders are supplied to the content adapter".

### 5.3 Growing the model: the burn-down list

`srd52` uses far more variant kinds than the slices to milestone B model. Until a kind has a reader, the domain
has no class for it (rule 5), so the adapter must be able to say "this entry uses a kind not played yet" as a
typed finding and still load the rest of the pack. Recommendation: the adapter drops the unplayed *piece* (one
passive, one leaf effect) and reports `NotPlayedYet(entry, kind)`; the count per kind is the track's burn-down
chart and goes to zero. Milestone B's parity test (D30) is what proves no dropped piece mattered to that run.
The alternative (refuse the whole entry) would empty the pack for months. Owner decision Q3.

### 5.4 The UI later (out of scope; only what it will ask of the domain)

The board: positions, grid, walls, terrain, light, revealed squares, reachable squares for the mover, area
previews (`Area.contains`), cover. Dice and cues: the log-only events (`RollReported`, `SaveRolled`, rolled
faces). The sheet: `Stats`, inventory, resources, the creation `Draft` and each step's prompt, options and
recommendation; print sheet. The shop: stock, prices. Glossary links. None of this needs a new domain type beyond
read access to what the slices already build, except glossary text (a UI content kind).

---

## 6. Risks and open questions

**Q1. Size.** The TS core without import tooling is about 66k lines. D1 to D30 port roughly a quarter of it
(the path of two shipped adventures with four pregens to level 3); D31 to D46 are the other three quarters and
are 40 to 60 more sittings. *Recommendation:* accept milestone B as the track's first deliverable, and decide the
order of D31+ by what the owner's books need first (measured with the burn-down list over those packs), not by TS
file order.

**Q2. `ask` (S11).** *Recommendation:* postpone to D31; until then the player's reactions are taken
automatically, as for the TS bot. Then keep replay semantics, typed. Rewriting ten computations as continuations
is riskier than one engine feature.

**Q3. Unplayed content kinds (5.3).** *Recommendation:* drop the piece, report `NotPlayedYet`, burn down to zero.

**Q4. Fidelity target.** Seeded dice are bit-identical, so trace parity with TS is possible and is the strongest
oracle; it also forbids any tidy-up that reorders rolls (for example rolling all saves before all damage).
*Recommendation:* parity is the rule through milestone B; a rule fix that changes draw order is a recorded
deliberate difference with the TS issue it would also fix.

**Q5. Two variant rules have `basic-rules-2014` ids** (`ENCUMBRANCE`, `SKILLS_WITH_DIFFERENT_ABILITIES`).
"Only 2014 entries with no 2024 version play." *Recommendation:* the owner confirms they have no 2024 version;
if so they play and D45 ports them, otherwise drop them.

**Q6. Reducer rules that are not plain folds.** `applyDndEvent` re-derives after every event (`settleSides`,
`settleSummons`, `settleForms`), `turnAdvanced` runs the whole turn-start rule set, `endCombat` rewrites the
party. This is "state changes only by folding events", but the fold holds rules, so a rules change rewrites
history on replay — which the TS doc forbids for payloads. *Recommendation:* port as is (fidelity), keep these
rules inside `DndState.apply`, and record it; turning them into explicit outcome events is a redesign to propose
after milestone B, not during the port.

**Q7. Legendary actions parsed from prose at run time** (`legendOf` → `import/monsters.ts`). *Recommendation:*
not ported; if shipped or book stat blocks lack the structured fields, fix the content with the existing TS
importer before D39. Needs one grep over the packs by someone allowed to read them.

**Q8. Cycles.** Effects, reactions, areas, school, queries and legendary are one strongly connected component in
TS, and `stats` imports combat modules. Kotlin compiles cycles inside one module, so this does not block, but
"one concept per file, small slices" does not survive a literal port. *Recommendation:* the cuts the survey found
(a damage applier, a save roller, reaction hooks as interfaces inside the plugin) are introduced by the slice
that first needs the second implementation, never ahead of it; until D31 the "hooks" are simply absent.

**Q9. The typed-decision change (S6) is the largest seam change** and touches the story's decisions too.
*Recommendation:* settle its shape with the engine track before D14 defines `DndResume`, even though D20 is its
first real reader, so D14 to D19 do not build on a `Resume` shape that then changes.

**Q10. D9b holds resolutions that only D21 interprets**, and D8/D9 `Stats` fields may be read only by later
slices. The validator may refuse them. *Recommendation:* each slice lists in its oracle step exactly which fields
its tests assert, and a field with no assertion moves to the slice that reads it.

**Q11. What was not read.** The 461 variant definitions, most of `stats/character.ts`, `worth.ts`, `areas.ts`,
`school.ts`, two thirds of `leaf.ts`, and test bodies were surveyed by export, comment and grep, not line by
line. Sizes for D20b, D24 and D31+ are therefore estimates, and each of those slices starts with a read-and-recut
step. Test grouping in the survey is by file name. The dead-code list is grep-by-name.

**Q12. Companions before creation.** D13 refuses a run with companions until D26a. If the engine wants a D&D run
with companions before then, move `buildCompanion`/`autoPlay` into D25. *Recommendation:* decide when E10
(starting a run) lands.

## Owner decision (2026-12-05): risk 2 approved
The owner approved loading only the rules data the game can already play. The three content unions (leaf effects, passives, modifiers) are modelled slice by slice, never up front; the YAML adapter reports every unplayed piece as a typed `NotPlayedYet` finding, and that list is the burn-down for D31+.

## Test rework (rule 9)

The owner sharpened rule 9: a test reads as a scenario in the domain's words, from fixtures named for what they are;
one behaviour per test; a table only where its rows are one behaviour over a range of values and each row is needed;
files of a few hundred lines at most. The D&D tests were audited against it at `b1b97bf` (44 test files, 139 tests)
and reworked largest first. Test sources only: no main code changed.

### The audit

The rows marked done are the files as they stood before their rework; the rest as they stand. Lines and tests are
of the file named.

| File | Lines | Tests | Verdict | Reason |
|---|---|---|---|---|
| `grid/AreaTest.kt` | 2142 | 2 | needs rework: done | One function over 288 generated grids on anonymous rows of shape, origin and aim. |
| `equipment/WeaponTest.kt` | 1282 | 13 | needs rework: done | Tables of 152, 28 and 19 rows, each attack one piped string read through a helper. |
| `grid/BattlemapTest.kt` | 690 | 5 | needs rework: done | One function over 52 maps and every kind of finding; 13 placements and three maps behind two more. |
| `character/CharacterBuildTest.kt` | 485 | 6 | needs rework: done | Six functions hold many behaviours each: every pregen at three levels, multiclass counts, saves and slots, every kind of refusal. Rows are labelled by strings ("wizard 3 with CON 3") where fixtures should carry the names. Over a few hundred lines. |
| `dice/DiceExpressionTest.kt` | 414 | 12 | needs rework (split only): done | Each test is one behaviour and well named; the tables are a seed's totals and the seven dice. The file is over a few hundred lines: reading and rolling are two files. |
| `grid/ReachTest.kt` | 404 | 1 | needs rework: done | One function over 92 maps: walls, difficult terrain, occupied squares, squeezing, the budget and the order found are separate behaviours. Eight map codes are explained in one comment. |
| `damage/DamageResponseTest.kt` | 344 | 2 | needs rework: done | One function over 130 rows: resistance, vulnerability, immunity, absorbing, adjustments and the order they apply in are separate behaviours the rules name. |
| `formula/AmountTest.kt` | 340 | 5 | needs rework: done | The seeded table holds unrelated amounts (Second Wind, Sneak Attack, Divine Spark) labelled by strings; each is a scenario. The seed columns themselves are justified. |
| `grid/PlacementOnMapTest.kt` | 306 | 2 | needs rework: done | Two functions over 37 placements, each a different behaviour (a taken start, a start off the grid, the nearest open square). The same shape BattlemapPlaceTest had. |
| `formula/FormulaTest.kt` | 246 | 9 | fine | One behaviour a test, named for the term. The shipped formulas by pregen are a table of one behaviour. |
| `grid/CoverTest.kt` | 240 | 2 | needs rework: done | One function over 42 maps: walls, half and three-quarters cover, creatures and corners are separate behaviours. |
| `equipment/ArmorClassTest.kt` | 219 | 3 | needs rework: done | One table mixes no armour, light, medium and heavy armour, the shield with and without training and untrained armour; its header comment lists what the rows are instead of the tests naming them. |
| `dice/D20RollTest.kt` | 199 | 2 | needs rework: done | The first table's rows are four unnamed booleans (advantage, disadvantage, rerolling ones, a third die): four behaviours behind one function. The seeded table is justified. |
| `monster/MonsterTest.kt` | 155 | 4 | fine | Judged from its names and structure, not line by line: four tests, one behaviour each, on the shipped stat blocks. |
| `grid/PlacementTest.kt` | 146 | 1 | table justified | One behaviour, the two sides facing each other, over the range of party and enemy counts. |
| `grid/AimsTest.kt` | 133 | 2 | table justified | Judged from its names and structure, not line by line: where an area may be aimed, by range. |
| `grid/WallsTest.kt` | 132 | 5 | needs rework (first test): done | Judged from its names and its head, not line by line: the first test is 27 maps behind one function, the shape BattlemapWalkTest had. The other four are fine. |
| `spellcasting/SpellSlotsTest.kt` | 128 | 5 | table justified | The multiclass table by caster level; the rest one behaviour a test. |
| `equipment/WeaponTrainingTest.kt` | 114 | 5 | table justified | Each class's training over the SRD weapons; the rest one behaviour a test. |
| `character/BackgroundTest.kt` | 77 | 4 | fine | One behaviour a test. |
| `ability/AbilityTest.kt` | 74 | 5 | table justified | A modifier for each score 1 to 30. |
| `grid/GridSizeTest.kt` | 74 | 2 | fine | One behaviour a test. |
| `character/CharacterClassTest.kt` | 71 | 4 | table justified | A hit die's value by die. |
| `grid/TerrainTest.kt` | 70 | 3 | fine | One behaviour a test. |
| `equipment/ArmorTest.kt` | 61 | 3 | fine | One behaviour a test. |
| `ability/AbilityScoresTest.kt` | 60 | 2 | fine | One behaviour a test. |
| `health/DeathSaveTest.kt` | 59 | 2 | table justified | A d20's faces 1 to 20. |
| `difficulty/DifficultyTest.kt` | 56 | 2 | table justified | Damage taken over a range, by difficulty. |
| `formula/ScalingKeyTest.kt` | 56 | 3 | fine | One behaviour a test. |
| `progression/XpTest.kt` | 52 | 3 | table justified | Each level's threshold and one below. |
| `grid/SquareTest.kt` | 50 | 2 | table justified | Distances over pairs of squares. |
| `progression/LevelTest.kt` | 48 | 3 | table justified | Levels 1 to 20. |
| `health/WoundsTest.kt` | 42 | 1 | table justified | Hit points at each edge of half. |
| `ability/SkillTest.kt` | 37 | 1 | table justified | Each of the eighteen skills. |
| `action/AttackTest.kt` | 36 | 2 | fine | One behaviour a test. |
| `dice/ScriptedDiceTest.kt` | 36 | 2 | fine | One behaviour a test. |
| `grid/DirectionTest.kt` | 36 | 1 | table justified | The eight neighbours and squares that are none. |
| `damage/DamageTakenTest.kt` | 31 | 2 | fine | One behaviour a test. |
| `damage/ConcentrationTest.kt` | 28 | 1 | table justified | The DC over a range of damage, with both edges. |
| `action/KnownActionTest.kt` | 25 | 1 | fine | One behaviour a test. |
| `dice/EdgeTest.kt` | 25 | 1 | table justified | The four pairs of advantage and disadvantage. |
| `damage/HalvedTest.kt` | 22 | 1 | table justified | Halving over a range of numbers, below zero too. |
| `damage/DamageTypeTest.kt` | 21 | 1 | fine | One behaviour a test. |
| `dice/DieTest.kt` | 19 | 1 | fine | One behaviour a test. |

Nothing is left to rework. The fixture comments that name the shipped `plugins/rules/srd52` YAML stay: that content
ships with the Kotlin game.

### What was reworked

How a rework is checked: before it, mutants are planted in the main file the tests cover, one at a time in a clone,
`:reroll-plugins:dnd:jvmTest` each, and what kills each is read from the JUnit XML; after it, the same mutants are run again.
A mutant killed before and alive after would mean a scenario is missing. None was.

| File before | Lines, tests before | Files after | Lines, tests after | Mutants killed before | after |
|---|---|---|---|---|---|
| `grid/AreaTest.kt` | 2142, 2 | `AreaConeTest.kt` 246/7, `AreaCubeTest.kt` 376/7, `AreaEmanationTest.kt` 76/3, `AreaLineTest.kt` 340/9, `AreaRingTest.kt` 96/4, `AreaSphereTest.kt` 99/4, `AreaTest.kt` 31/1, `AreaWallTest.kt` 314/9 | 1578, 44 | 23 of 24 (`Area.kt`) | the same 23 |
| `equipment/WeaponTest.kt` | 1282, 13 | `PregenAttacksTest.kt` 191/11, `SrdWeaponsTest.kt` 107/1, `UnarmedStrikeTest.kt` 34/1, `WeaponFiredTest.kt` 130/8, `WeaponMeleeTest.kt` 142/10, `WeaponTest.kt` 101/4, `WeaponThrownTest.kt` 242/14, `WeaponVersatileTest.kt` 76/4, and the fixture `Attacks.kt` (71 lines) | 1023, 53 | 27 of 28 (`Weapon.kt`) | the same 27 |
| `grid/BattlemapTest.kt` | 690, 5 | `BattlemapPlaceTest.kt` 251/14, `BattlemapSizeTest.kt` 108/5, `BattlemapStartsTest.kt` 270/14, `BattlemapTerrainTest.kt` 124/3, `BattlemapTest.kt` 68/3, `BattlemapWalkTest.kt` 250/13, `BattlemapWrittenRowsTest.kt` 236/12 | 1307, 64 | 22 of 26, and 2 that crash the test run (`Battlemap.kt`) | the same 22 and 2 |
| `character/CharacterBuildTest.kt` | 485, 6 | `PregenBuildTest.kt` 180/8, `CharacterBuildAbilitiesTest.kt` 218/14, `CharacterBuildClassesTest.kt` 142/10, `CharacterBuildHitPointsTest.kt` 111/7, `CharacterBuildRefusedTest.kt` 252/16, `CharacterBuildSpellSlotsTest.kt` 212/17, `CharacterBuildTest.kt` 58/3 | 1173, 75 | 19 of 20 (`CharacterBuild.kt`) | the same 19, and the twentieth by a new scenario |
| `grid/ReachTest.kt` | 404, 1 | `ReachBlockedTest.kt` 338/20, `ReachDifficultTerrainTest.kt` 223/11, `ReachFromOffTheMapTest.kt` 123/7, `ReachOnTheRoadTest.kt` 209/8, `ReachOpenedCornersTest.kt` 239/11, `ReachTest.kt` 312/14, `ReachWallCornersTest.kt` 224/11, `Move.kt` (62 lines) | 1730, 82 | 14 of 14 (`Terrain.reachable`) | the same 14 |
| `damage/DamageResponseTest.kt` | 344, 2 | `DamageAbsorbTest.kt` 112/6, `DamageAdjustmentTest.kt` 194/11, `DamageImmunityTest.kt` 102/6, `DamageResistanceTest.kt` 104/7, `DamageResponseTest.kt` 79/4, `DamageVulnerabilityTest.kt` 91/6 | 682, 40 | 14 of 14 (`DamageResponse.kt`) | the same 14 |
| `formula/AmountTest.kt` | 340, 5 | `AmountBonusTest.kt` 103/6, `AmountDiceTest.kt` 154/8, `AmountScaledDiceTest.kt` 263/15, `AmountTest.kt` 121/8, `AmountRolls.kt` (54 lines) | 695, 37 | 14 of 14 (`Amount.kt`) | the same 14 |
| `grid/PlacementOnMapTest.kt` | 306, 2 | `PlacementOnMapStartsTest.kt` 307/20, `PlacementOnMapTest.kt` 312/19 | 619, 39 | 14 of 14 (`Placement.onMap`, `GridSize.nearestOpen`, one in `Battlemap.place`) | the same 14 |
| `grid/CoverTest.kt` | 240, 2 | `CoverOnTheRoadTest.kt` 159/6, `CoverTest.kt` 265/12, `CoverWallCornersTest.kt` 114/5, `CoverWallsTest.kt` 334/14 | 872, 37 | 15 of 16 (`Terrain.cover`, `Cover.kt`) | the same 15 |
| `equipment/ArmorClassTest.kt` | 219, 3 | `ArmorClassShieldTest.kt` 154/9, `ArmorClassTest.kt` 247/15, `ArmorTrainingTest.kt` 103/5 | 504, 29 | 15 of 15 (`ArmorClass.kt`, `Armor.kt`) | the same 15 |
| `dice/D20RollTest.kt` | 199, 2 | `D20RollSeededTest.kt` 147/1, `D20RollTest.kt` 291/21, `D20Read.kt` (6 lines) | 444, 22 | 14 of 15 (`D20Roll.kt`) | the same 14 |
| `grid/WallsTest.kt` | 132, 5 | `OpeningCornersRoundsTest.kt` 237/13, `OpeningCornersTest.kt` 191/11, `WallsTest.kt` 71/4 | 499, 28 | 15 of 16 (`Terrain.opening`); 16 of 17 and 1 that does not compile (`Walls.kt`) | the same 15; the same 16 |
| `dice/DiceExpressionTest.kt` | 414, 12 | `DiceExpressionRollTest.kt` 310/6, `DiceExpressionTest.kt` 111/6 | 421, 12 | 13 of 14 (`DiceExpression.kt`) | the same 13 |
| `grid/BattlemapTerrainTest.kt` (again) | 124, 3 | `BattlemapTerrainTest.kt` 163/6 | 163, 6 | 22 of 26 and 2 that crash (`Battlemap.kt`) | the same 22 and 2 |
| `grid/BattlemapStartsTest.kt` (two gaps) | 270, 14 | `BattlemapStartsTest.kt` 313/16 | 313, 16 | 22 of 26 and 2 that crash (`Battlemap.kt`) | 24 and the same 2 |

- **The areas.** Each test draws a small field with `#` where the area lies and `@` on a caster it leaves out
  (`Area.drawnOn` in `MapFixture.kt`). The old table drew every area on a 15 by 15 or 6 by 6 grid; the scenarios use
  fields sized to the area, so all 88 expected grids were drawn again by the old engine (`covers` in
  `core/targeting.ts` over each field), and 55 of them were also checked square by square against the old table's row
  of the same shape, way of aiming and offset. The other 33 have no such row: spheres, emanations and rings aimed
  elsewhere, cubes aimed from a corner, walls aimed two or four squares north. Seven tables stay, each one behaviour
  over a range: a cone, a line and a cube from the caster in the eight directions, a cube's reach and its push by
  side, a line's and a wall's width, a wall's length, a wall aimed off the compass points. A cube pushed off the map
  is new (old engine): the reason `Area` keeps its aim as two `Int`s. The mutant alive in both runs drops the check
  that the aim is not the caster's own square; with no way to point, every comparison after it is false anyway.
- **The weapons.** An attack is read as an `AttackRead` of named parts (ability, damage type, a hit and a critical
  hit rolled on a seed each, proficiency, range, normal range) in place of one piped string. Wielders are fixtures:
  `strongFighter`, `nimbleRogue`, `evenRanger`, `frailWizard`; made-up weapons are `aWeapon`, `aBow`,
  `aThrowingKnife`. Every expected value is a row of the old tables, unchanged. Four tables stay: every SRD weapon
  once (in one hand of the fighter), every SRD thrown weapon once, each die a versatile weapon rolls, the unarmed
  strike by Strength score. The old table held every SRD weapon at four sets of scores in three ways of holding it,
  456 attacks; the 400 or so not kept repeat a kept rule on another weapon. The mutant alive in both runs needs a
  weapon that both fires ammunition and has reach, which the rules do not list.
- **The battle map.** A scenario writes its map a row to a line and calls `Battlemap.of` with it;
  `Result.findings()` in `MapFixture.kt` reads what was found. Every expected value is a row of the old tables,
  unchanged. One table stays, a map's size at each edge of 2 to 60. One old row went: a party start in a wall on a 4
  by 3 map, which the 3 by 2 scenarios say. Two mutants crash the test run instead of failing a test (the walk never
  ends), before and after. ~~The two alive in both runs report only the first bad monster start, or each bad party
  start once; no row has two bad monster starts or the same bad party start twice. They are gaps of the old tests
  too, left for the validator: a row for either needs the old engine's answer.~~ Settled by T2 part 4: a row for each,
  from the content schema's own check.
- **The character build.** Each pregen, and each character made of first options, is one test over its levels: a
  range, since level 1 takes the die's maximum, the later ones its fixed value, and a caster's slots grow. The 17
  multiclass rows are told apart by what each shows: 17 scenarios on spell slots, one table of hit points over 16
  mixes of classes (one behaviour over a range) beside six scenarios on the Constitution modifier, and ten scenarios
  on class levels, saving throws and skills. Their class levels, saving throws and skills are no longer compared on
  every row. The 14 rows of increases and the 15 of refusals are a scenario each. Fixtures: `anAcolyte(levels)` and
  `levelsIn(CLERIC to 1, WIZARD to 2)` in `BuildFixture.kt`. Every expected value is a row of the old tables,
  unchanged. The copying test is three, one a collection. The mutant alive before reports too many levels after the
  background's increase instead of before it; a new scenario (21 levels and an increase of 3) kills it. Its expected
  order is this plan's (the list under `CharacterBuild.of` above), not the old engine's: refusing more than 20 levels
  is a deliberate difference, so the old engine has no answer to give.
- **Reach.** A scenario draws its map with four codes (`@` the mover, `#` a wall, `~` difficult terrain, `o` another
  creature) and asks `aMoveOn(map, feet = …)` in `Move.kt` for one of three drawings over that map: `spent()`, the
  5-foot steps spent to end on each square; `found()`, a letter on each square in the order found; `pathTo(square)`,
  the steps of one path numbered. The old row's other four codes are arguments named for what they mean
  (`entersWalls`, `alsoBlocked`, `alsoDifficult`, `from` for a start off the map). All 92 old rows are kept, and every
  drawing was made by script from the old row's "square/feet/path" strings: 92 as steps spent, four again as the order
  found and six again as one path. The order and the paths of the other rows are no longer compared. Seven tables
  stay, each one behaviour over a range: a move's feet on open ground and across difficult terrain, a wall corner
  facing each of four ways (closed, then opened), four corners that are not the walls' own, three pairs of walls with
  their own corner opened and with the far one.
- **Damage taken.** One file a defence: resistance, vulnerability (and both together), immunity, absorbing,
  adjustments and the order they apply in. All 130 old rows are kept with their values, as scenarios or as rows of a
  table that is one behaviour over a range: an amount from 0 to 8, the 13 damage types, a type standing first, in
  the middle or last of several, the six lists of adjustments. The copying test is two, the list of adjustments and
  the four sets of types.
- **Amounts.** Each of the 28 seeded rows is a scenario named for the amount it is (Second Wind, a goblin's
  scimitar, Divine Spark by its scaling number, Sneak Attack, a bonus alone), in three files: dice, scaled dice, a
  bonus alone. A row's 20 seeds stay a table, read as `OnSeeds(dice, totals)` in place of 20 "total/dice" strings;
  the six scripted rows are a scenario each, read as `WithFaces(total, facesLeft)`. Fixtures in `AmountRolls.kt`:
  `sneakAttack`, `strengthDamage`, `feebleCreature`, `aClericWithSparkDice(n)`, `aRogueWithSneakAttackDice(n)`. The
  test of the order of draws asserts the draws alone: its total is seed 3 of the row beside it. Every expected value
  is the old table's. The table of refused times stays.
- **Placement on a map.** A scenario each, in two files: creatures placed on a drawn map (`startsOn`, `takenOn` in
  `MapFixture.kt`; `o` is a creature placed before, so the monsters' half of an old row is a scenario of its own with
  the party drawn in), and starts that are taken, listed twice or off the grid, given as squares. Every expected
  value is a row's of the old tables. Not repeated: the monsters' halves of the six roadside rows, which
  `BattlemapPlaceTest` holds through `Battlemap.place`, and the party's halves of two rows that say what another
  scenario says (one creature on its start; two on two).
- **Cover.** All 42 old maps are kept with their drawings of cover unchanged, a scenario each but for two tables of
  four (two walls meeting beside the attacker, facing each way, closed and opened). `coverOn(map)` in `MapFixture.kt`
  draws the cover from the attacker on `@`. Four files: cover squares and creatures, walls, wall corners, the road.
  The mutant alive in both runs drops the early return for a line that only touches a square; the test of the
  line's middle after it gives the same answer.
- **Armor Class.** One test a rule, each a table of Dexterity scores and the Armor Class at each (one behaviour
  over a range): no armour, light armour's whole modifier, medium armour's cap of 2 and its penalty in full, heavy
  armour's none, armour worn untrained; then, in a file of its own, the shield with and without training and over
  each kind of armour. All 132 old Armor Classes are kept. The old rows' "untrained" column is `ArmorTrainingTest`,
  each class's training over the armours the old rows put on it.
- **The d20.** Each of the 23 rows of four booleans is a scenario with scripted dice, named for its rule and read as
  `D20Read(natural, rolls, facesLeft)` (`D20Read.kt`): Advantage and Disadvantage cancelling, the higher or lower of
  two, a 1 rolled again at once, a third die. One table stays, the highest of three dice falling first, in the
  middle and last. The seeded table is unchanged, in a file of its own. The mutant alive in both runs keeps the higher
  of a 1 and its new roll, which is always the new roll.
- **Opening corners.** The first test's 27 maps are a scenario each in two files, a single corner and corners
  opened round by round, but for two tables: a corner facing each of four ways, and a corner far along a corridor at
  two lengths. Every expected set of corners is the old row's. `WallsTest` keeps its other four tests as they were.
  The mutant of `Terrain.opening` alive in both runs looks for corners one row past the map's bottom, where no wall
  is.
- **Dice expressions.** Split in two with no test changed: reading (`DiceExpressionTest`) and rolling
  (`DiceExpressionRollTest`). The mutant alive in both runs refuses exactly 2,147,483,647 dice instead of rolling
  them; a test of it would roll two thousand million dice, so the gap is left.
- **The battle map's ground, again.** `BattlemapTerrainTest` still compared a pair of cover and encoded reach
  strings under four lines of `// When`. Each of its three maps is now two tests of one step: the cover drawn
  (`Terrain.coverFrom`) and the walk drawn over the written map as steps spent (`Terrain.walkedFrom`, both in
  `MapFixture.kt`). The cover is unchanged and the steps are the old strings' feet; their paths are `Reach`'s tests'
  business and are no longer compared here.
- **The battle map's two gaps.** Two scenarios close the gaps left above, each with the old engine's answer
  (`BattlemapSchema`): of five monster starts, the first, a middle one and the last not open are all three found,
  in order; a party start in a wall listed twice is found twice. Both mutants now die. No mutant of `Battlemap.kt`
  is left alive.
- **D10, reconciled.** The rules branch's unified D10 suite (`a1a3e48`, 98 tests in ten files) met this branch's
  fix round (`793d72a`) in the merge after it. The unified suite is the base; the three scenarios only this branch
  had are ported into it (two in `DownDeadAndStableTest`, a fuller other creature in `DndStateTest`), and D9a's class
  order is tested both ways. The same 80 mutants on each side and after: 73 killed on `4e741b0`, 71 on `a1a3e48`, 76
  after, the union. D10's section has the detail.

## Round 9 fixes, taken by the engine Mac

The review of `claude/kotlin-dnd-rules` at 4208ff5 (issue #237) left five must-fixes and some should-fixes. The other
Mac was offline, so the owner approved the engine Mac taking them on `claude/kotlin-dnd-fixes`, cut from
`claude/kotlin-dnd` at dc0155b. Each new test was seen to fail with its mutant planted and pass with it reverted.

- **CI's heap.** CI's kotlin job ran out of memory compiling the desktop app and the Compose UI's tests (run
  48015417430). `kotlin/gradle.properties` now gives the Gradle daemon 4 GB and the Kotlin daemon 3 GB; a command
  line's `-Dorg.gradle.jvmargs` still overrides it.
- **1. A bad ability increase in a saved sheet.** `sheetOf` checked the scores' method and the picks, not the
  background's increase, so a sheet holding `"increase":{"Strength":9}` reached the build's refusal, which `built()`
  turns into an exception, and reading the save threw. `sheetOf` now holds only an increase the background offers
  (`Background.increases()`, the sheet's own offer), so the save reads as `SaveFlaw.Malformed` at the sheet.
  `DamagedDndSaveTest`: "a sheet with an increase its background does not offer is malformed at the sheet". Mutant:
  the check removed (the test throws `IllegalStateException`).
- **2. A fight's order, checked on read.** `StateRecords` read a fight's Initiative order as written, so an order naming
  someone not in the state, or the player twice, read as saved, and the next decision's `actors.getValue` threw.
  Everyone rolls Initiative as a fight begins and nothing played yet joins one later (summons, D37, will), so a saved
  fight's order must name each creature in the state once: every monster, dead or alive, and every member of the
  party but one already dead when the fight began, who never rolled. Anything else is `SaveFlaw.Malformed` at the
  state. `DamagedFightSaveTest` (6): someone not there, the player twice, the living goblin left out, the living ally
  left out, the slain goblin left out, each malformed; the ally dead before the fight began, left out, reads as saved.
  Mutants, each killed by its test: no check for twice, none for someone not there, none for who is left out, no
  exemption for the dead, the exemption widened to dead monsters.
- **3. A stat block none of whose actions plays.** `readMonster` let a stat block whose printed actions were all left
  out play with none (`played.isEmpty() ||` in its check of attacks left out), so a wolf, whose one Bite knocks its
  foe Prone, was fielded with nothing to do: a stand-in. Such a stat block is now told whole (`NotPlayedYet("",
  "monster")`) and plays nothing, as one with actions out of place is; one that prints no actions still plays.
  `MonsterSeen` no longer hides a stat block's routines when it plays no action. Of the SRD's 332 stat blocks, 245
  play and 87 are told whole (287 and 45 before): the 42 newly told are aboleth, animated-rug-of-smothering, ankheg, ankylosaurus, chain-devil, chuul, cockatrice, couatl, crocodile, darkmantle, death-dog, dire-wolf, giant-centipede, giant-crab, giant-crocodile, giant-frog, giant-octopus, giant-toad, giant-vulture, gibbering-mouther, glabrezu, griffon, hill-giant, homunculus, incubus, kraken, mastiff, otyugh, quasit, remorhaz, seahorse, stirge, swarm-of-crawling-claws, tiger, tyrannosaurus-rex, vampire, vampire-spawn, water-elemental, werebear, wereboar, winter-wolf, wolf.
  An adventure whose encounter fields one is refused by the rulebook builder, as for any stat block told whole
  (`Assembled.Finding.NotPlayed`, the run not set out), never thinned. No shipped adventure fields one: the goblin
  ambush fields the goblin warrior and its own chief, which play, and its and the haunted house's NPCs take the
  commoner's stats, which play. Tests: `MonsterActionsTest`'s "a stat block whose every action is left out plays with
  none" became "... is told whole", and its nine tests of one action told now expect the stat block told whole too;
  `MonstersTest`'s counts, and its truesight case moved from the kraken (now told whole) to the erinyes;
  `AssemblyFindingsTest`: "an encounter fielding a monster none of whose actions plays keeps the run from playing"
  (two wolves). Mutants: the old check (11 tests fail, the wolf's among them); a stat block that plays no action
  always playing (5 fail); one that prints none told whole (18 fail).
- **4. A species' origin picks across a change of species.** Round 4 keyed each origin choice by its species and kind
  (`elf-spellcasting`), so a gnome wizard casting with Wisdom became an elf casting with Intelligence, the elf's
  recommendation. The old game keys a species' choices by the content's own id (`species-spellcasting`), so a pick for
  a choice the new species asks under the same id stays while it is offered, and one for a choice of the same kind
  under another id does not (an elf's Keen Senses and a human's Skillful are both skills). Oracle (a script driving the
  old sheet from the goblin ambush): a ready wizard as a gnome, Wisdom picked, then an elf, casts with Wisdom; a fighter
  built from nothing as a gnome with Charisma, then an elf, with Charisma; an elf with Survival for Keen Senses, then a
  human, takes Skillful's recommended Stealth; a fighter elf built from nothing casts with Wisdom. `OriginChoice` now
  keeps the id its file gives (read by `OriginQuestionFile`, which checked it and dropped it before), and choosing a
  species moves the picks of each of the old species' choices to the key of the new species' choice with the same id
  (`carried`). The stored keys are unchanged, so saves are as they were, both golden saves included. Known differences
  left, neither seen with the content shipped: the old game keys a feat's choices by its place among the hero's feats
  (`feat<n>-<id>`), here by the feat's name and kind, which differ only for two feats asking a choice of the same id at
  one place, and no shipped feat asks one the sheet plays (Magic Initiate's spells are picked later); and a change of
  class whose recommended species follows it carries nothing, where the old game carries a shared id, which only
  classes not played yet (the sorcerer's elf to the bard's tiefling) could show; owed to D44. `SheetSpeciesChangeTest`
  (4). Mutants: no carrying (2 fail), carrying by kind (1 fails).
- **5. A variant's option id.** A class feature's variant (Divine Order's Protector or Thaumaturge, Primal Order's
  Magician or Warden) was offered under its display name as its option id, and a save named it by that name.
  `Feature.Variant` now keeps the id its file gives (`thaumaturge`, read by `FeatureFile`, which dropped it before), the
  option is `Option(Option.Id(variant.id), variant.name)` as in the old game, whose picks hold a variant's id (as the
  SRD cleric pregen's `values: [thaumaturge]` does), and a save writes the id. **Save format change:** a stored variant
  record's `variant` field holds the id, not the name. The owner waived save compatibility for the Kotlin app while
  nobody uses it, but reading still takes a name where no id matches, so the frozen first golden save (which holds
  `"variant": "Thaumaturge"`) reads unchanged; the current golden `every-dnd-kind.json` was rewritten with the id in
  its eleven variant records and nothing else. Tests renamed or changed for the ids: `LevelChoicePromptTest` ("a
  variant is offered by its id under its name"), `SheetChoicesTest`, `SheetClassChangeTest`, `ReadyHeroTest`. Mutants:
  the option under the name (4 fail), the save writing the name (the golden write fails), no reading by name (the
  first golden fails), reading by name only (the current golden fails).
- **Sleep's edges and what a success does besides.** A save resolution told `edges` and `onSuccess` outside
  `tells{}`, so a spell whose success did something besides (a modifier, a condition) played as if a success did
  nothing. `onSuccess` is now told inside `tells{}`, so such a spell does not play; an empty `onSuccess: []` tells
  nothing. `edges` stays outside, recorded in the code as a shortcut: Sleep's edges (elves, constructs and undead save
  otherwise) are told and the spell plays as if they saved as anyone else, because keeping Sleep from playing would
  refuse the SRD wizard pregen and with it every adventure offering it. Playing edges properly touches the spell model,
  casting, the judge and the tactics' threat, slice-sized work; owed. No shipped spell's play changed (the dnd-files
  suite passes unchanged). `SpellSaveReadTest` (2). Mutant: `onSuccess` told outside `tells{}` again (1 fails).
- **The golden save compared as text.** `DndSavedAsJsonTest`'s write test parsed both texts and compared the trees,
  which ignores the order of an object's fields. It now compares the written text with the golden one stripped of its
  layout only ("…written as the golden json, field for field in its order"). Mutant: the state writing its gold before
  its actors (only this test fails).
- **The bot's dice given to the tactics.** Nothing checked that a smart bot hands the tactics its own dice, drawn from
  `"$seed:bot"`. `PlayingSmartTest` gains "the tactics draw on the bot's own dice, those of the run's seed for the bot",
  with a fake `SuggestAnswer` (`DrawingAnswers`) answering with an option its given dice draw; the expected inputs are
  drawn from `bot-0:bot`'s stream. Mutants: the tactics handed the run's seed's stream (only the new test fails); the
  bot's own dice from the run's seed (9 fail).
- **Rule 7's wording.** `SmartBotParityTest`, `DndBlackBoxCorpusTest`, `LoadedFightReplayTest` and
  `app/headless/build.gradle.kts` spoke of the old game, the old bot or the old engine in test names, comments and
  KDoc. They now speak of the runs, cases and replays as recorded. Left: the engine track's d6 tests
  (`DiceRolledOnD6Test`, `BlackBoxCorpusTest`, `BotOnD6Test`, `BotProgramTest`, the black box's `Cases.kt`) still say
  "old engine", "old game" or "old bot"; they are the engine track's, outside this round, and owed there.
- **Smart parity is measured, not tested.** The step-for-step smart parity recorded through D30 (Story 108, Normal 108,
  Hard 108 or 109 of 200 runs from `bot-0`) comes from D30c's test-only driver, which drew the character as the old list
  of 18 would and was not kept. No test guards those counts: a change that broke parity on those seeds would pass
  `check`. What is tested is `SmartBotParityTest`: three recorded runs that turn back to the village answer as recorded,
  and 200 smart runs at Normal are defeated at most 15 times in 100. A cheap deterministic replacement would need the
  driver's character draw kept as a fixture; owed, not taken here.
- **Owed, not taken: file sizes.** Rule 4's few hundred lines are overrun by `DndSystem.kt` (680 lines),
  `CharacterBuild.kt` (563) and `Judge.kt` (504) in `plugins/dnd`. Splitting them is a refactor with no behaviour
  change; left for its own commit so this round's diffs stay readable. `DndSystem.kt` and `Judge.kt` were split in T1;
  `CharacterBuild.kt` is still owed.

The validator's round on 9d54e54 found fixes 1 and 2 left the same throw one step over, and three more should-fixes.

- **1b. A stored sheet change the sheet never offered.** Fix 1 checked a stored sheet, but a stored change to it was
  run unchecked: a `makeHero` question's changes and a pushed `changeSheet` step read as saved, and choosing an
  increase the background does not offer, then accepting, threw at the build. The sheet now takes a change as the old
  game does: an increase the background does not offer gives way to the recommended one (the old game's
  `changeSheet` drops it and completes the sheet; oracle, the ready wizard with the sage's Wisdom +2 and Intelligence
  +1 chosen, then `increase:str=9`, is back on Intelligence +2 and Constitution +1, the recommendation, not the
  increase it held), and scores the method does not allow leave the sheet as it was (the old game returns the sheet
  unchanged). `SheetChangeNotOfferedTest` (4: each through a stored question and a pushed step). Mutants: the increase taken unchecked (the two increase tests fail, and only they); the scores taken unchecked (the two scores tests).
- **2b. A fight's order checked as it is folded.** Fix 2 checked a stored state's fight, but every real save's fight
  is begun by its `CombatStarted` event, folded unchecked: an order naming someone not there loaded and then threw
  where the turn was looked up, past the refusal a damaged save gets, and one naming the player twice or leaving a
  goblin out loaded and played wrongly. The fold now requires the order to be everyone in the fight once (the rule of
  fix 2, the dead-before-the-fight exception kept), and an Initiative swap to name two in the order. The rule lives on
  the state (`DndState.ordersEveryoneInItsFight`), read by the fold and by the stored state's reader, which kept a copy
  of it before. `DamagedDndLoadTest` in `app/headless` loads the goblin ambush saved in its first fight, its text
  changed, through `LoadRunService`: as saved it is taken up; an unknown actor, a duplicate, a missing goblin and a
  swap with someone not in the order are each refused as damaged. Mutants: no check of the order in the fold (the three order tests fail, and only they); no check of the swap (the swap test). The stored state's check removed fails `DamagedFightSaveTest`'s five, as before.
- **Folds refuse what a save holds, never fail.** A D&D fold's `checkNotNull` threw an `IllegalStateException`, which
  taking up a save does not turn into a damaged save, so `Healed("nobody", 1)` loaded and then threw. Every check in
  the fold on what a save holds is now `require`/`requireNotNull`, so a damaged log is refused as damaged: an event
  about an actor not in the state, healing or spending past the largest count, coins past the largest amount, a level
  advanced onto no character or refused by the build. Taking up a save still catches only `IllegalArgumentException`.
  The tests that pinned the old exception (`DndStateTest`, `HealingTest`, `ResourcesTest`, `LevelAdvancedTest`,
  `CoinsTest`) now expect `IllegalArgumentException`; `DamagedDndLoadTest` loads healing someone not there, healing past
  the largest count and spending past it, each refused as damaged. Mutants, each check back to `check`/`checkNotNull`/`IllegalStateException` (planted together, every failure naming its line): the unknown actor (`DndStateTest`, healing someone not there), healing (`HealingTest`, healing past the largest count), spending (`ResourcesTest`, spending past it), the level refused (`LevelAdvancedTest`), coins (`CoinsTest`); nothing else fails.
- **The variant's id pinned where it is read.** `FeatureSeen` compared a variant's name and passives only, so reading
  the name as the id passed every module. It now compares the id too. Mutant: the variant's id read as its name (`FeaturesTest`'s Divine Order and `ShippedClassesTest` fail, and only they).
- **Three tests the validator's mutants passed.** Scores the method does not allow are now pushed onto scores the
  player chose, not the recommended ones, so resetting them to the recommendation fails it; an increase as the rules
  shape one (Strength +2, Dexterity +1) of abilities the sage does not raise must give way to the recommendation, so a
  check of the increase's shape in place of the background's offer fails it; and a swap by an actor not in the order
  must be damaged, so checking only the ally fails it. `SheetChangeNotOfferedTest` (2 more), `DamagedDndLoadTest` (1
  more). Mutants: scores reset to the recommendation and the increase checked by its shape (planted together, the two
  new sheet tests fail, and only they); the swap's actor unchecked (the new swap test, and only it).
- **Owed, accepted: a stored question's own ids.** A save's waiting question (a resume) reads as saved and is
  checked only when it is answered, and some answers reach the rules' own checks outside the region where a damaged
  answer is refused, so the next answer throws out of `Session.answer`. The validator's repros: a `moveTo` question for
  an actor "nobody" (a lookup that throws NoSuchElementException as the turn's mover is found); a `moveTo` walk to a
  square no path reaches (an `IllegalStateException` as the walk is worked out); an `initiativeSwap` question for an
  actor "nobody", whose answer folds a swap the fold's `require` refuses while the step settles, past the catch that
  turns a refused answer into a refusal. The fix: each resume checks its own ids, and a walk its square, where it is
  answered, inside the caught region, as the swap's ally already is. Accepted as owed: the app is pre-release, the
  owner waived save compatibility, and only a hand-edited save holds one.

## Tools

- `./gradlew :reroll-app:headless:dndBot --args="[runs] [adventure] [--smart] [--rests] [--avoid-endings]"`: needs nothing else.
- `./gradlew :reroll-tools:cli:narrate --args="<adventure> [--voice=…]"`: needs `ffmpeg` and `espeak-ng`. It keeps `.mp3` clips, which the TypeScript game still plays; `npm run narrate` refuses an index that lists `.ogg` clips.
- `./gradlew :reroll-tools:cli:storePack --args="<root> --out <dir> [--publish <owner/repo>]"`: publishing needs `gh`.
