# Plan: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

| | |
|---|---|
| Ticket | `t-mxywpanb-fbd2` |
| State | approved |
| Checks | `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS` |
| Versions | 1 |

## Plan

## Goal
Make `notSelf: true` on an ally creature targeting work in play: the user is never offered, picked or valued as a target. Then audit the srd52 data so entries printed as "another creature" carry the key, and list the private book ids that need it.

## Changes

### 1. Domain and rules (`kotlin/reroll-plugins/dnd`)
- `src/commonMain/.../dnd/feature/Feature.kt`
  - `Feature.Activation.Reach.Ally(val feet: Int, val notSelf: Boolean = false)`.
  - `Feature.Activation.Reach.BloodiedAllies(val feet: Int, val count: Int, val notSelf: Boolean = false)`.
  - Update the `Reach` KDoc: "itself included unless [notSelf]".
  - Existing positional constructions stay valid.
- `src/commonMain/.../dnd/spellcasting/Spell.kt`
  - `enum class Side { Foes, Allies, OtherAllies, Itself }`.
  - KDoc: `OtherAllies` is the caster's own side without the caster, as "another creature" is printed.
- `src/commonMain/.../dnd/system/Casting.kt`, `onSide`:
  - add the branch `Spell.Side.OtherAllies -> it.side == caster.side && !it.isDead && it.id != caster.id`.
  - Every other exhaustive `when` over `Spell.Side` that the compiler flags gets an `OtherAllies` branch that behaves like `Allies` (none are known outside `onSide`).
- `src/commonMain/.../dnd/system/FeatureUse.kt`
  - Change `private fun DndState.alliesReached(user: Actor, feet: Int)` to `internal fun DndState.alliesReached(user: Actor, feet: Int, notSelf: Boolean = false): List<Actor>`. It applies the same filters plus `.filter { !notSelf || it.id != user.id }`.
  - In `featureUses`, the `Reach.Ally` branch calls `state.alliesReached(this, reaches.feet, reaches.notSelf)`.
  - `bloodiedReached` calls `alliesReached(user, reaches.feet, reaches.notSelf)`.
  - Because the offer list, the picks (`FeaturePicking`) and the bot (`FeatureWorth`) all draw on these lists, the user is never offered, accepted or valued. When the list is empty, no choice is made: this already holds for `Ally` (an empty map) and for `BloodiedAllies` (`isEmpty`).
- Tests in `src/commonTest/.../dnd/system/`:
  - New `NotSelfReachTest`, using `anArena`, `theClericAt(2)`, `anAlly`, `aGoblin` and `ARENA_RULEBOOK`:
    1. `allies reached without notSelf include the user`: `alliesReached(cleric, 30)` holds PLAYER and ALLY (AC4 at rule level).
    2. `allies reached with notSelf leave the user out`: only ALLY.
    3. `with notSelf and no one else in reach no ally is reached`: the ally is at 35 feet, so the list is empty.
    4. `a spell on other allies reaches every ally in range but the caster`: the cleric, three allies (`anAlly(ActorId("a1"))` … `a3`) within 30 feet and a goblin. `inReach(cleric, 30, Spell.Side.OtherAllies, ARENA_RULEBOOK)` gives exactly the three allies in Initiative order (AC6, AC7).
    5. `a spell on allies still reaches the caster`: the same arena with `Spell.Side.Allies` includes PLAYER (regression).
    6. `bloodied allies with notSelf leave a bloodied user out`: the cleric and an ally are both at or below half HP. `bloodiedReached(cleric, BloodiedAllies(30, 20, notSelf = true), ARENA_RULEBOOK)` gives only the ally. With `notSelf = false` it gives both (AC5 rule).

### 2. Readers (`kotlin/reroll-adapters/output/dnd-files`)
- `src/commonMain/.../yaml/KnownKeys.kt`: remove `"notSelf"` from `creaturesWhenTrue`, since every reader of it now reads it.
- `src/commonMain/.../yaml/ReachFile.kt`, `Keys.creatures(...)`:
  - add `val notSelf = optional("notSelf", Values.trueOrFalse) == true`. A non-boolean is refused by `optional`, which proves R5.
  - Pass it to `reachOf(count, feet, side, bloodied, notSelf)`, which builds `BloodiedAllies(feet, count, notSelf)` and `Ally(feet, notSelf)`. `Foe` ignores it, since a user is never its own foe.
  - Monster and companion actions go through `ATTACK_REACH` → `SPARING` → `creatures`, so they get it too.
- `src/commonMain/.../yaml/AimFile.kt`, `CREATURES`:
  - read `val notSelf = optional("notSelf", Values.trueOrFalse) == true`.
  - Map the side: `if (notSelf && side == Spell.Side.Allies) Spell.Side.OtherAllies else side`.
  - `within`/`withinEachOther` keep comparing with `Spell.Side.Foes` and are unchanged.
- Tests in `src/jvmTest/.../yaml/`:
  - `SharedKeysToldTest`: drop `"notSelf"` from the spell targeting row.
  - `MonsterSparesTheGrappledReadTest`:
    - change the last test to `a healing of a creature other than its monster is told only by its kind`, expecting `listOf("activation.resolution")`.
    - Update the header comment.
  - New `NotSelfReadTest`:
    1. `a feature reaching another ally plays, leaving its user out`: `aFeatureWith("activations: [{ cost: [action], targeting: { creatures: 1, range: 30, side: ally, notSelf: true }, resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d8 } }] } }]")` has activation reach `Ally(30, notSelf = true)` and empty `notPlayed`.
    2. `notSelf false is the same as none`: gives `Ally(30)`.
    3. `notSelf written as anything but true or false is refused`: `toldOfAFeatureWith(... notSelf: maybe ...)` gives a single refusal at `activations.0.targeting.notSelf` saying "expected true or false" (AC9).
    4. `a spell on another ally strikes other allies`: `aSpellCast("cost: [action], targeting: { creatures: 1, range: touch, side: ally, notSelf: true }, resolution: { kind: automatic, damage: [], effects: [{ kind: heal, amount: { dice: 1d8 } }] }")` reads with `Spell.Side.OtherAllies` and no `notSelf` finding.
    5. `a spell writing notSelf maybe is refused`.
  - Copy the healing-effect syntax from an existing passing healing feature or spell test if the one above differs.

### 3. Data, fixtures, shipped-data tests, docs
- srd52 data:
  - `plugins/rules/srd52/features/bard.yaml`: Bardic Inspiration's first activation targeting gets `notSelf: true`.
  - `plugins/rules/srd52/features/core.yaml`: Channel Divinity's activation labelled `Divine Spark` (side ally, around line 450) gets `notSelf: true`. The Radiant and Necrotic foe activations are left unchanged.
  - `plugins/rules/srd52/features/monk.yaml`: the `Step of the Wind, carrying an ally` targeting gets `notSelf: true`.
  - `plugins/rules/srd52/spells/core.yaml`: Warding Bond's `targeting: { creatures: 1, range: touch, side: ally, notSelf: true }`.
  - Keep the surrounding YAML style (block or flow) unchanged.
- Audit rule, applied to every `side: ally` creatures targeting (not `area:`) in srd52 `features/`, `companions/`, `spells/`, `feats/` and `species/`:
  - Add the key only when that entry's own `text` restricts the target to another creature ("another creature", "a creature other than you").
  - "yourself or another creature" and plain "a creature" do not get it.
  - The grep done in planning found only the four above.
  - Lay on Hands, Restoring Touch, Preserve Life and Healing Touch (companion) stay without it.
  - Nature's Sanctuary and the auras are area targetings, out of scope.
- Test fixtures in `kotlin/reroll-plugins/dnd/src/commonTest`:
  - `feature/SrdClericFeatures.kt`: in `CHANNEL_DIVINITY`, use `Feature.Activation.Reach.Ally(30, notSelf = true)` and update the KDoc ("another creature of the cleric's side"). `FeaturesTest`'s Divine Spark row then proves that the data and the fixture agree (AC10).
  - `system/ChannelDivinityOfferTest.kt`: remove `divineSparkOption(PLAYER, 17)` from every expected list, and update the header comment.
    - Rename `a level 2 cleric may spark itself or its hurt ally beside it…` to `a level 2 cleric may spark its hurt ally beside it but not itself` (AC1-equivalent).
    - `an ally 35 feet off is out of reach`, `a dead ally may not` and `an ally behind a wall is beyond it` now expect `emptyList()`. The first becomes AC2-equivalent: no Divine Spark heal is offered with no one else in reach.
  - `system/SparkOfferTest.kt`: drop `THE_SPARK_ON_ITSELF` from all expected lists. Lists that held only it become `emptyList()`.
  - `system/PartyChannelDivinityTest.kt`:
    - Replace `hurt itself at 4 it sparks itself` with `hurt itself at 4 it sparks the goblin, never itself`, expecting `A_RADIANT_SPARK_AT_THE_GOBLIN`.
    - Add `hurt itself at 4 with the player at 3 it sparks the player`, expecting `SPARKING_THE_PLAYER`.
    - Remove `the spark on itself at 4 is worth a little` and `SPARKING_ITSELF`. Together these prove AC3.
  - `system/PartyPreserveLifeTest.kt` stays unchanged, and passing proves AC5.
  - Fix any other test the build flags that listed a cleric's spark on itself, the same way.
- New `kotlin/reroll-adapters/output/dnd-files/src/jvmTest/.../yaml/ShippedNotSelfTest.kt`:
  - It reads the raw text of srd52 files through `SRD52.resolve(...)` (Shelf.kt).
  - `fun entryText(file, id)` returns the text from the line `- id: <id>` (quoted or not) to the next line starting `- id:`.
  - Tests:
    1. `entries printed for another creature carry notSelf`: bardic-inspiration (features/bard.yaml), channel-divinity (features/core.yaml), step-of-the-wind's carrying activation (features/monk.yaml) and warding-bond (spells/core.yaml) each contain `notSelf: true` (AC10, AC8 data).
    2. `entries printed for any creature leave it out`: lay-on-hands (features/paladin.yaml) and preserve-life (features/core.yaml) contain no `notSelf` (AC4, AC5 data).
    3. `the monk's carrying is not told for notSelf`: `shipped<FeatureEntry>("srd52:feature/step-of-the-wind").notPlayed` has no item whose place ends in `notSelf` (AC8).
    4. Likewise `shipped<FeatureEntry>("srd52:feature/bardic-inspiration").notPlayed` has none (AC9 second half).
  - Use the shipped ids exactly as written in the YAML.
- Headless parity and census (`kotlin/reroll-app/headless` tests such as `SmartPlayParityTest`, censuses, `DndBlackBoxPartsTest`):
  - If a seed or count moves because an srd52 cleric no longer sparks itself, update the recorded expectation and add a comment naming this ticket.
  - No other change is allowed (AC12).
- `kotlin/docs/dnd-slices.md`:
  - Add a slice entry "#345 notSelf plays". It covers the rule, `Spell.Side.OtherAllies`, the readers, the srd52 entries changed, and the tests.
  - Add an "Owed (books session)" list of private book ids needing `notSelf: true`. Build it by reading the main checkout's `books/` read-only (`~/Projects/re-roll/books`) for `side: ally` creature targetings whose text says another creature, and write ids only. If `books/` isn't readable, write "Battle Master's Rally (phb), id to confirm by the books session" (AC11).
  - Rewrite the old `notSelf` "Owed" bullet (around line 9328) to say it now plays.

## Verification
- AC1: the renamed `ChannelDivinityOfferTest` test offers the ally's spark and not the cleric's own. Bardic Inspiration's `inspired` effect isn't played, so the same rule is proven on Divine Spark. `ShippedNotSelfTest` 1 shows Bardic Inspiration carries the key. A pick outside the offered options is refused by the decision as it is today.
- AC2: `ChannelDivinityOfferTest` `an ally 35 feet off is out of reach` expects no heal spark. `NotSelfReachTest` 3.
- AC3: the `PartyChannelDivinityTest` new and changed tests.
- AC4: `NotSelfReachTest` 1 and `ShippedNotSelfTest` 2.
- AC5: `NotSelfReachTest` 6, unchanged `PartyPreserveLifeTest`, and `ShippedNotSelfTest` 2.
- AC6: `NotSelfReachTest` 4 and `NotSelfReadTest` 4.
- AC7: `NotSelfReachTest` 4 with three allies, on a spell. Feature targetings of more than one non-Bloodied creature aren't played, so the bloodied form is covered by `NotSelfReachTest` 6.
- AC8: `ShippedNotSelfTest` 1 and 3. The carry activation is still told for `maxSize`/`alsoSelf`, as today.
- AC9: `NotSelfReadTest` 1, 3 and 5, and `ShippedNotSelfTest` 4.
- AC10: `FeaturesTest` Divine Spark row, `ShippedNotSelfTest`, and `checkPack` with `RE_ROLL_ROOTS=plugins`.
- AC11: the dnd-slices.md entry, reviewed by hand.
- AC12: the full `./gradlew check` and the headless parity tests.
- No CI step outside the Kotlin job is changed. The TypeScript job's steps can't run here, since Node comes from nvm under the user's HOME. The YAML edits must keep Prettier's format, because `npm run format:check` may cover `plugins/`.

## Risks and open questions
- Bardic Inspiration and Step of the Wind's carry don't play yet (their `inspired` effect and `maxSize`/`alsoSelf` are told). So for them the key is proven in data only, and the play-side ACs are shown on Divine Spark and on spells.
- Feature targetings of several non-Bloodied creatures aren't read as playable (`reachOf` returns null for count ≠ 1). AC7 is therefore proven on a spell. Making multi-creature feature targetings play is out of scope.
- `Spell.Side` gains a value. If any save or view adapter serialises it, the compiler or tests will flag it. Pre-release saves may be dropped (owner waiver).
- Bot parity seeds may move where an srd52 cleric used to spark itself. The expected update is limited to that.
- The book id list depends on reading `~/Projects/re-roll/books`, which the check sandbox doesn't have. It's a write-up item, not an automated check.

### CI only

- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (macos-latest); pull request, push to main, manual): other, Node 26 comes from nvm under the user's HOME and isn't available in the check sandbox's empty HOME; the repo also asks that npm test not run locally.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (ubuntu-latest); pull request, push to main, manual): different OS, Runs on Linux.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew check --continue -Proborazzi.test.verify=true, checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Linux-only screenshot comparison and Android compile with the runner's Android SDK.
- `./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly (ubuntu-latest); nightly, manual): different OS, Nightly soak on Linux.
- `kotlin-release.yml installers` (ci.yml / installers; manual): other, Builds the game's installers on each OS only when requested, not a check of this change.
- `record-screenshots.yml` (record-screenshots.yml; manual): needs secrets, Records and commits UI pictures to a branch with a GitHub token.

## Visual check

Skipped: The ticket changes rules, content readers and data only; no UI file changes.

## Task list

1. **Play notSelf in the rules**: Changes §1: Reach.Ally/BloodiedAllies gain notSelf, Spell.Side.OtherAllies plus its onSide branch, internal alliesReached(user, feet, notSelf) used by featureUses and bloodiedReached, and the new NotSelfReachTest. (AC4, AC5, AC6, AC7) Check: `cd kotlin && ./gradlew :reroll-plugins:dnd:jvmTest --tests '*NotSelfReachTest*' --tests '*HealingSpellOfferTest*' --tests '*PartyPreserveLifeTest*'`
2. **Read notSelf in feature, monster and spell targetings**: Changes §2: KnownKeys drops notSelf; ReachFile and AimFile read it (OtherAllies for spells); update SharedKeysToldTest and MonsterSparesTheGrappledReadTest; add NotSelfReadTest. (AC6, AC9) Check: `cd kotlin && ./gradlew :reroll-adapters:output:dnd-files:jvmTest --tests '*NotSelfReadTest*' --tests '*SharedKeysToldTest*' --tests '*MonsterSparesTheGrappledReadTest*'`
3. **Audit srd52 data and update Divine Spark fixtures and tests**: Changes §3: notSelf on Bardic Inspiration, Divine Spark heal, Step of the Wind carry and Warding Bond; CHANNEL_DIVINITY fixture; ChannelDivinityOfferTest, SparkOfferTest and PartyChannelDivinityTest updated; ShippedNotSelfTest added. (AC1, AC2, AC3, AC4, AC5, AC8, AC9, AC10) Check: `cd kotlin && ./gradlew :reroll-plugins:dnd:jvmTest --tests '*ChannelDivinity*' --tests '*Spark*' :reroll-adapters:output:dnd-files:jvmTest --tests '*ShippedNotSelfTest*' --tests '*FeaturesTest*' && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack`
4. **Full check, parity updates and slice notes**: Changes §3, last part: fix any headless parity or census expectation moved by the Divine Spark change, and add the dnd-slices.md entry with the book ids owed to the books session. (AC11, AC12) Check: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

## Plan check: handed to you

Not buildable as written. The rules and reader changes match the code. But the new ShippedNotSelfTest looks up a feature id that doesn't exist (the carry is in heightened-focus, not step-of-the-wind). AC1's refusal and AC7's three-creature feature have no test. The book-id list depends on reading files outside the worktree. The check command leaves out two CI steps that can run on macOS.

- ✗ **AC1**: Partly covered. The renamed ChannelDivinityOfferTest shows the ally is offered and the user is not, using Divine Spark in place of Bardic Inspiration, which doesn't play. ShippedNotSelfTest 1 only checks that Bardic Inspiration's data has the key. No test shows that picking the user is refused; the plan only says 'a pick outside the offered options is refused … as it is today'.
- ✓ **AC2**: Task 3: ChannelDivinityOfferTest 'an ally 35 feet off is out of reach' now expects no heal spark. Task 1: NotSelfReachTest 3 gives an empty list. Bardic Inspiration itself is only shown through the Divine Spark rule.
- ✓ **AC3**: Task 3: PartyChannelDivinityTest gets 'hurt itself at 4 … never itself' and 'hurt itself at 4 with the player at 3 it sparks the player', and the self-spark worth test is removed. These are single, deterministic policy decisions, not repeated seeded runs.
- ✓ **AC4**: Task 1: NotSelfReachTest 1 shows the user is included without notSelf. Task 3: ShippedNotSelfTest 2 shows lay-on-hands has no notSelf.
- ✓ **AC5**: NotSelfReachTest 6 (with notSelf = false both are reached). The existing PartyPreserveLifeTest ('then itself', 'with itself and the player bloodied it preserves life') stays unchanged. ShippedNotSelfTest 2 checks preserve-life's data.
- ✓ **AC6**: Task 1: NotSelfReachTest 4 uses inReach with Spell.Side.OtherAllies. Task 2: NotSelfReadTest 4 shows a spell with notSelf: true reads as OtherAllies.
- ✗ **AC7**: The AC's own setup (a feature with creatures: 3, side: ally, notSelf: true) can't play: reachOf returns null when the count isn't 1. The plan tests a spell (NotSelfReachTest 4) and a Bloodied feature (NotSelfReachTest 6) instead. No test shows a three-creature feature letting all three allies be picked and refusing the user.
- ✓ **AC8**: Data only (the carry activation doesn't play): ShippedNotSelfTest 1 and 3. Both name 'srd52:feature/step-of-the-wind', which doesn't exist; the activation is in srd52:feature/heightened-focus (see problems).
- ✓ **AC9**: Task 2: NotSelfReadTest 3 and 5 check the refusal of notSelf: maybe, and test 1 checks that notSelf: true reads with no unplayed finding. Task 3: ShippedNotSelfTest 4, plus ChannelDivinityOfferTest with the notSelf fixture, which FeaturesTest ties to the shipped data.
- ✓ **AC10**: Task 3: data edits to bard, core (Divine Spark), monk and Warding Bond; ShippedNotSelfTest 1 and 2; the FeaturesTest Divine Spark row; checkPack with RE_ROLL_ROOTS=plugins. The 'every other' part is a one-time grep audit, not a standing check.
- ✓ **AC11**: Task 4: an 'Owed (books session)' list in dnd-slices.md, checked by hand. It depends on reading ~/Projects/re-roll/books, and the fallback writes a name rather than an id (see problems).
- ✓ **AC12**: Task 4: full gradle check plus checkPack. Headless parity expectations may change only where a cleric used to spark itself.

### Problems

- Task 3, ShippedNotSelfTest: no entry has the id srd52:feature/step-of-the-wind. The 'Step of the Wind, carrying an ally' activation is in srd52:feature/heightened-focus (monk.yaml line 364; the activation is at line 424). Test 1's entryText lookup finds nothing, and test 3's shipped<FeatureEntry>("srd52:feature/step-of-the-wind") throws, because .single() is called on an empty list. Name heightened-focus and that activation.
- AC1: no step tests that picking the user is refused; the plan relies on the decision's generic refusal without naming a test. Add a test in which a UseFeature or spell answer aimed at the user is not accepted when notSelf is set.
- AC7: the spec asks for a test feature with creatures: 3, side: ally, notSelf: true. The plan says multi-creature non-Bloodied feature targetings don't play and swaps in a spell and a Bloodied feature. The spec doesn't list making them play as a non-goal, so either make that case play or have the owner accept the swap.
- Task 4, dnd-slices.md 'Owed (books session)' list: it is built by reading ~/Projects/re-roll/books, which is outside the worktree. The person must approve that read, or the plan must drop it. The fallback ('Battle Master's Rally (phb), id to confirm by the books session') is not an id, so it would not meet AC11/R9.
- CI step 'No book content is tracked' (ci.yml check job: git ls-files | grep for books/private) can run on macOS, but it is in neither the check command nor the 'CI only' list.
- 'CI only' entry for the nightly soak ('./gradlew :reroll-app:headless:soak', ci.yml nightly): 'different OS' doesn't hold. It is a JVM Gradle task that runs on macOS, and it plays the shipped D&D adventures over many seeds, which this srd52 data change affects. Add it to the check command (with RE_ROLL_ROOTS=plugins).
