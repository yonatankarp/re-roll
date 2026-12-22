# Review: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

| | |
|---|---|
| Ticket | `t-mxywpanb-fbd2` |
| Rounds | 3 |

## Round 1: passed

2026-12-22 17:11:25 UTC · strong (high), opus

The change does what the spec and plan ask. `notSelf` on a feature's ally targeting (`Reach.Ally`, `BloodiedAllies`) goes into `alliesReached`, and the offer, the pick and the bot all build their target lists from it. On spells it becomes the new `Spell.Side.OtherAllies`, and every spell target list passes through `onSide`. Both readers accept only true or false and no longer report the key as unplayed. The srd52 audit adds the key to Bardic Inspiration, Divine Spark, Step of the Wind's carry and Warding Bond. Every test the plan names is present, and the private book ids are listed in dnd-slices.md as ids only. One test expects a second finding the plan didn't predict; the reason is existing reader code, not this change.

### Acceptance criteria

- ✓ **AC1**: Shown on Divine Spark, as the plan chose, because Bardic Inspiration's `inspired` effect isn't played yet. ChannelDivinityOfferTest `a level 2 cleric may spark its hurt ally beside it but not itself` offers only the ally. `ShippedNotSelfTest` checks that Bardic Inspiration carries `notSelf: true`. `alliesReached` in FeatureUse.kt drops the user, so the user's option never exists and picking it is refused like any other option not offered.
- ✓ **AC2**: In ChannelDivinityOfferTest, `an ally 35 feet off is out of reach`, the dead-ally test and the wall test now expect `emptyList()`. NotSelfReachTest `with notSelf and no one else in reach no ally is reached`. `featureUses` makes no choice when the reached list is empty.
- ✓ **AC3**: PartyChannelDivinityTest: `hurt itself at 4 it sparks the goblin, never itself` and `hurt itself at 4 with the player at 3 it sparks the player`. `SPARKING_ITSELF` and its worth test are removed. `FeatureWorth` only values targets that `featureUses` offers.
- ✓ **AC4**: NotSelfReachTest `allies reached without notSelf include the user`. ShippedNotSelfTest `entries printed for any creature leave it out` checks that lay-on-hands has no `notSelf`.
- ✓ **AC5**: NotSelfReachTest `bloodied allies with notSelf leave a bloodied user out`: with `notSelf=false` the result includes PLAYER. PartyPreserveLifeTest is unchanged. ShippedNotSelfTest checks that preserve-life has no `notSelf`.
- ✓ **AC6**: `Spell.Side.OtherAllies` branch in `Casting.onSide`. NotSelfReachTest `a spell on other allies reaches every ally in range but the caster`. NotSelfReadTest `a spell on another ally strikes other allies` reads it as OtherAllies.
- ✓ **AC7**: Shown on a spell, as the plan chose, because feature targetings of several non-Bloodied creatures aren't played. Three allies a1 to a3 are all reached and the caster is not (NotSelfReachTest). `TargetPicking` and `KeptTogether` both take their lists from `inReachOf(spell.side)`. The Bloodied form is covered by the `bloodiedReached` test.
- ✓ **AC8**: monk.yaml: the `Step of the Wind, carrying an ally` targeting inside `srd52:feature/heightened-focus` has `notSelf: true`. ShippedNotSelfTest rows 1 and 3 use the id where that activation actually lives. Proven in data only, as the plan says, since the carry isn't played yet.
- ✓ **AC9**: In ReachFile.creatures and AimFile.CREATURES, `optional("notSelf", Values.trueOrFalse)` refuses any other value. NotSelfReadTest covers features and spells: `maybe` gives one refusal at the `notSelf` path saying "expected true or false", and `notSelf: true` reads `Ally(30, notSelf = true)` with empty `notPlayed`. ShippedNotSelfTest `bardic inspiration is not told for notSelf` covers the shipped entry.
- ✓ **AC10**: bard.yaml, core.yaml (Divine Spark), monk.yaml and spells/core.yaml (Warding Bond) carry the key; Lay on Hands and Preserve Life do not. A multiline grep of srd52 features, feats, species and spells for "another creature" and "other than you" turns up no other ally creature targeting. The fixture `SrdClericFeatures.CHANNEL_DIVINITY` is updated to match the data, and checkPack passes.
- ✓ **AC11**: In dnd-slices.md, `## #345 notSelf plays`, under "Owed (books session)": phb Battle Master Rally, Glorious Defense, Bastion of Law and xanathars-guide Life Transference, as ids only with no book text.
- ✓ **AC12**: The diff touches no headless parity or census expectation, and the agreed checks, including `verifyTestCounts`, pass. The only offer and bot tests changed are the cleric-spark ones that the audit itself changes.

### Planned tests

- ✓ **NotSelfReachTest (6 tests)**: kotlin/reroll-plugins/dnd/src/commonTest/.../system/NotSelfReachTest.kt has all six tests as planned: with and without `notSelf`, nobody in reach at 35 ft, OtherAllies with three allies, Allies still including the caster, and Bloodied allies with and without `notSelf`.
- ✓ **NotSelfReadTest (5 tests)**: kotlin/reroll-adapters/output/dnd-files/src/jvmTest/.../yaml/NotSelfReadTest.kt: feature plays with Ally(30, notSelf = true), false is the same as none, feature `maybe` refused, spell reads OtherAllies with no activation finding, spell `maybe` refused.
- ✓ **SharedKeysToldTest**: "notSelf" is removed from the spell targeting row.
- ✓ **MonsterSparesTheGrappledReadTest**: The last test is renamed and expects [activation.resolution, activation.targeting], so `notSelf` is no longer reported. The extra targeting finding comes from the existing stat-block ally-reach check in MonsterActionFile, not from `notSelf`. The header comment is updated.
- ✓ **SrdClericFeatures fixture / FeaturesTest Divine Spark row**: CHANNEL_DIVINITY uses `Reach.Ally(30, notSelf = true)`.
- ✓ **ChannelDivinityOfferTest**: The self spark is removed from every expected list. The first test is renamed to `a level 2 cleric may spark its hurt ally beside it but not itself`. The 35 ft, dead and wall tests expect emptyList. The header comment is updated.
- ✓ **SparkOfferTest**: THE_SPARK_ON_ITSELF is dropped from every list, and the list that held only it becomes emptyList.
- ✓ **PartyChannelDivinityTest**: `hurt itself at 4 it sparks the goblin, never itself` replaces the self-spark test, `hurt itself at 4 with the player at 3 it sparks the player` is added, and `the spark on itself at 4 is worth a little` and SPARKING_ITSELF are removed.
- ✓ **PartyPreserveLifeTest unchanged**: Not in the diff, and the checks pass.
- ✓ **ShippedNotSelfTest (4 tests)**: kotlin/reroll-adapters/output/dnd-files/src/jvmTest/.../yaml/ShippedNotSelfTest.kt has `entryText` and all four tests. The monk rows use `srd52:feature/heightened-focus`, the shipped entry that holds the carrying activation, as the plan's "use the shipped ids" asks.
- ✓ **Headless parity/census expectations**: No change was needed; the agreed check run passes with the recorded expectations untouched.

### Suggestions

- **Monster Blessing test expects one more finding than the plan said** (`kotlin/reroll-adapters/output/dnd-files/src/jvmTest/kotlin/com/yonatankarp/reroll/dnd/yaml/MonsterSparesTheGrappledReadTest.kt`): The plan expected `listOf("activation.resolution")`. The test expects `listOf("activation.resolution", "activation.targeting")`. The extra finding is correct: `MonsterActionFile.ATTACK_ACTIVATION` (lines 99-104) already reports any ally reach on a stat-block action, so the same Blessing without `notSelf` would give the same two findings. The test still checks what matters: `notSelf` is no longer reported. A short comment in the test saying the targeting finding is the stat block's ally reach, not `notSelf`, would save the next reader from wondering.

## Round 1: passed

2026-12-22 18:44:37 UTC · strong (high), opus

The change does what the spec and plan ask. With `notSelf: true` the user is left out of `alliesReached`/`bloodiedReached` for features and out of `Spell.Side.OtherAllies` for spells. The readers in ReachFile and AimFile accept only true or false, and `notSelf` is no longer listed in `creaturesWhenTrue`. Four srd52 entries now carry the key, and the slice entry lists the book ids the books session owes. The diff marked as changed since the last review is the same as the full change, and nothing new blocks. The one earlier suggestion, a comment in the monster Blessing test, is still open.

### Acceptance criteria

- ✓ **AC1**: Shown on Divine Spark, as the plan says, because Bardic Inspiration's `inspired` effect doesn't play yet. ChannelDivinityOfferTest `a level 2 cleric may spark its hurt ally beside it but not itself` offers only the ally. ShippedNotSelfTest shows bard.yaml Bardic Inspiration carries `notSelf: true` and isn't reported as unplayed. A pick of the user is refused because it isn't among the offered options.
- ✓ **AC2**: ChannelDivinityOfferTest `an ally 35 feet off is out of reach` expects emptyList(). NotSelfReachTest `with notSelf and no one else in reach no ally is reached`.
- ✓ **AC3**: PartyChannelDivinityTest `hurt itself at 4 it sparks the goblin, never itself` and `hurt itself at 4 with the player at 3 it sparks the player`. SPARKING_ITSELF and the test that valued a self-spark are removed. FeatureWorth draws on the same alliesReached list.
- ✓ **AC4**: NotSelfReachTest `allies reached without notSelf include the user`. ShippedNotSelfTest `entries printed for any creature leave it out` shows lay-on-hands has no notSelf.
- ✓ **AC5**: NotSelfReachTest `bloodied allies with notSelf leave a bloodied user out` gives [PLAYER, ALLY] without the key. PartyPreserveLifeTest is unchanged and preserve-life has no notSelf in the data.
- ✓ **AC6**: Casting.onSide has an OtherAllies branch that excludes caster.id. NotSelfReachTest `a spell on other allies reaches every ally in range but the caster`. NotSelfReadTest shows a spell written with notSelf is read as OtherAllies.
- ✓ **AC7**: NotSelfReachTest shows OtherAllies reaching three allies and not the caster. Feature targetings of several creatures that aren't Bloodied don't play yet, as the plan notes, so the feature form is covered by the BloodiedAllies notSelf test.
- ✓ **AC8**: monk.yaml's carrying activation (in srd52:feature/heightened-focus) has `notSelf: true`. ShippedNotSelfTest checks the key is there and isn't reported as unplayed. The activation still doesn't play because of maxSize and alsoSelf, as the plan records.
- ✓ **AC9**: NotSelfReadTest: a feature with `notSelf: maybe` is refused at activations.0.targeting.notSelf with 'expected true or false', and a spell with it is refused at activation.targeting.notSelf. A feature with notSelf true plays with empty notPlayed.
- ✓ **AC10**: bard.yaml, core.yaml (Divine Spark heal), monk.yaml and spells/core.yaml (Warding Bond) carry the key. Lay on Hands and Preserve Life don't. The SrdClericFeatures fixture matches the data, and checkPack with RE_ROLL_ROOTS=plugins passes.
- ✓ **AC11**: The `## #345 notSelf plays` entry in kotlin/docs/dnd-slices.md lists the owed phb and xanathars ids, Battle Master's Rally among them, as ids only with no book text.
- ✓ **AC12**: Only the spark tests affected by the audit changed. The headless parity and census expectations are untouched, and the agreed check run passes.

### Planned tests

- ✓ **NotSelfReachTest (6 tests)**: kotlin/reroll-plugins/dnd/src/commonTest/.../system/NotSelfReachTest.kt has all six tests as planned.
- ✓ **NotSelfReadTest (5 tests)**: kotlin/reroll-adapters/output/dnd-files/src/jvmTest/.../yaml/NotSelfReadTest.kt has all five tests: the feature plays, false is the same as none, a feature with `maybe` is refused, a spell reads OtherAllies, a spell with `maybe` is refused.
- ✓ **SharedKeysToldTest**: "notSelf" is removed from the spell targeting row.
- ✓ **MonsterSparesTheGrappledReadTest**: The last test is renamed and expects [activation.resolution, activation.targeting]. The extra targeting finding comes from the existing stat-block ally-reach check, not from notSelf. The header comment is updated.
- ✓ **SrdClericFeatures fixture / FeaturesTest Divine Spark row**: CHANNEL_DIVINITY uses Reach.Ally(30, notSelf = true).
- ✓ **ChannelDivinityOfferTest**: The self-spark is removed from every expected list and the first test is renamed. The 35 ft, dead and wall tests expect emptyList.
- ✓ **SparkOfferTest**: THE_SPARK_ON_ITSELF is dropped from every list, and the list that held only it is now emptyList.
- ✓ **PartyChannelDivinityTest**: The goblin and player spark tests are added or replaced. The self-spark worth test and SPARKING_ITSELF are removed.
- ✓ **PartyPreserveLifeTest unchanged**: It isn't in the diff, and the checks pass.
- ✓ **ShippedNotSelfTest (4 tests)**: It has entryText and all four tests. The monk rows use srd52:feature/heightened-focus, the shipped entry that holds the carrying activation.
- ✓ **Headless parity/census expectations**: No change was needed, and the agreed check run passes with the recorded expectations untouched.

### Previous round

- ● still open (suggestion): **Monster Blessing test expects one more finding than the plan said**: The test still expects [activation.resolution, activation.targeting]. The header comment was updated, but the test body still has no comment saying the targeting finding is the stat block's ally reach and not notSelf.

### Suggestions

- **Monster Blessing test expects one more finding than the plan said** (`kotlin/reroll-adapters/output/dnd-files/src/jvmTest/kotlin/com/yonatankarp/reroll/dnd/yaml/MonsterSparesTheGrappledReadTest.kt`): The plan expected `listOf("activation.resolution")`. The test expects `listOf("activation.resolution", "activation.targeting")`. The extra finding is correct: `MonsterActionFile.ATTACK_ACTIVATION` (lines 99-104) already reports any ally reach on a stat-block action, so the same Blessing without `notSelf` would give the same two findings. The test still checks what matters: `notSelf` is no longer reported. A short comment in the test saying the targeting finding is the stat block's ally reach, not `notSelf`, would save the next reader from wondering.

## Round 1: passed

2026-12-22 20:03:25 UTC · strong (high), opus

The change does what the spec and plan ask. `notSelf` on ally creature targetings is read as true or false, carried on `Reach.Ally` and `BloodiedAllies` and as `Spell.Side.OtherAllies`, and honoured in `alliesReached`/`onSide`, which the offer, the pick and the bot all use. The srd52 data is audited: Bardic Inspiration, Divine Spark, Step of the Wind's carry and Warding Bond get the key. Every planned test is in place, and the dnd-slices write-up lists the book ids. The one finding from last round, a short in-test comment, is still open as a suggestion.

### Acceptance criteria

- ✓ **AC1**: Shown on Divine Spark as the plan says, since Bardic Inspiration's `inspired` effect doesn't play yet. ChannelDivinityOfferTest `a level 2 cleric may spark its hurt ally beside it but not itself` offers only the ally. ShippedNotSelfTest shows bard.yaml Bardic Inspiration has `notSelf: true`. A pick outside the offered options is refused by the decision; for bloodied picks, FeaturePicking uses bloodiedReached, which honours notSelf.
- ✓ **AC2**: ChannelDivinityOfferTest `an ally 35 feet off is out of reach` expects emptyList, and NotSelfReachTest `with notSelf and no one else in reach no ally is reached` gives an empty list. An empty `alliesReached` result in featureUses produces no choice.
- ✓ **AC3**: PartyChannelDivinityTest `hurt itself at 4 it sparks the goblin, never itself` and `hurt itself at 4 with the player at 3 it sparks the player`. SPARKING_ITSELF and its worth test are removed.
- ✓ **AC4**: NotSelfReachTest `allies reached without notSelf include the user`. ShippedNotSelfTest `entries printed for any creature leave it out` checks lay-on-hands.
- ✓ **AC5**: NotSelfReachTest `bloodied allies with notSelf leave a bloodied user out` (with notSelf=false both are reached). PartyPreserveLifeTest is unchanged, and ShippedNotSelfTest checks that preserve-life has no key.
- ✓ **AC6**: NotSelfReachTest `a spell on other allies reaches every ally in range but the caster`. NotSelfReadTest `a spell on another ally strikes other allies` reads it as Spell.Side.OtherAllies.
- ✓ **AC7**: Proven on a spell with three allies (NotSelfReachTest test 4), as the plan says, because feature targetings of several non-Bloodied creatures aren't played. The bloodied feature form is covered by NotSelfReachTest test 6.
- ✓ **AC8**: monk.yaml's `Step of the Wind, carrying an ally` targeting has `notSelf: true`. ShippedNotSelfTest checks heightened-focus has the key and that no notPlayed finding names notSelf.
- ✓ **AC9**: NotSelfReadTest `notSelf written as anything but true or false is refused` and `a spell writing notSelf maybe is refused` each expect a single finding naming notSelf with 'expected true or false'. NotSelfReadTest test 1 and ShippedNotSelfTest `bardic inspiration is not told for notSelf` cover the second half.
- ✓ **AC10**: bard.yaml, core.yaml (Divine Spark), monk.yaml and spells/core.yaml (Warding Bond) are edited. Lay on Hands and Preserve Life are untouched. The SrdClericFeatures fixture now uses Ally(30, notSelf = true), so FeaturesTest checks it against the data. checkPack passes.
- ✓ **AC11**: The dnd-slices.md `#345 notSelf plays` entry has an `Owed (books session)` list of ids only: phb:feature/fighter-battle-master-maneuver-rally and three others, with no book text.
- ✓ **AC12**: The only test changes are those where a cleric sparked itself (ChannelDivinityOfferTest, SparkOfferTest, PartyChannelDivinityTest) and the notSelf key rows. The agreed check run, with headless parity, passes.

### Planned tests

- ✓ **NotSelfReachTest (6 tests)**: kotlin/reroll-plugins/dnd/src/commonTest/.../system/NotSelfReachTest.kt has all six tests as planned.
- ✓ **NotSelfReadTest (5 tests)**: kotlin/reroll-adapters/output/dnd-files/src/jvmTest/.../yaml/NotSelfReadTest.kt has all five: the feature plays, false is the same as none, a feature with `maybe` is refused, a spell reads OtherAllies, and a spell with `maybe` is refused.
- ✓ **SharedKeysToldTest**: "notSelf" is removed from the spell targeting row.
- ✓ **MonsterSparesTheGrappledReadTest**: The last test is renamed and expects [activation.resolution, activation.targeting]. The extra targeting finding comes from the stat block's existing ally-reach check (MonsterActionFile ATTACK_ACTIVATION), not from notSelf. The header comment is updated.
- ✓ **SrdClericFeatures fixture / FeaturesTest Divine Spark row**: CHANNEL_DIVINITY uses Reach.Ally(30, notSelf = true).
- ✓ **ChannelDivinityOfferTest**: The self-spark is removed from every expected list and the first test is renamed. The 35 ft, dead and wall tests expect emptyList.
- ✓ **SparkOfferTest**: THE_SPARK_ON_ITSELF is dropped from every list, and the list that held only it is now emptyList.
- ✓ **PartyChannelDivinityTest**: The goblin and player spark tests are added or replaced. The self-spark worth test and SPARKING_ITSELF are removed.
- ✓ **PartyPreserveLifeTest unchanged**: It isn't in the diff, and the checks pass.
- ✓ **ShippedNotSelfTest (4 tests)**: It has entryText and all four tests. The monk rows use srd52:feature/heightened-focus, the shipped entry that holds the carrying activation.
- ✓ **Headless parity/census expectations**: No change was needed, and the agreed check run passes with the recorded expectations untouched.

### Previous round

- ● still open (suggestion): **Monster Blessing test expects one more finding than the plan said**: The test body still has no comment saying the `activation.targeting` finding comes from the stat block's ally reach, not from notSelf. The header comment mentions notSelf playing and the Blessing being left out for its healing, but not where the targeting finding comes from.

### Suggestions

- **Monster Blessing test expects one more finding than the plan said** (`kotlin/reroll-adapters/output/dnd-files/src/jvmTest/kotlin/com/yonatankarp/reroll/dnd/yaml/MonsterSparesTheGrappledReadTest.kt`): The plan expected `listOf("activation.resolution")`. The test expects `listOf("activation.resolution", "activation.targeting")`. The extra finding is correct: `MonsterActionFile.ATTACK_ACTIVATION` (lines 99-104) already reports any ally reach on a stat-block action, so the same Blessing without `notSelf` would give the same two findings. The test still checks what matters: `notSelf` is no longer reported. A short comment in the test saying the targeting finding is the stat block's ally reach, not `notSelf`, would save the next reader from wondering.
