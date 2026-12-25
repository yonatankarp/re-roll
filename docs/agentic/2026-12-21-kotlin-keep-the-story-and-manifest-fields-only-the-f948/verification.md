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

## Run 2

## Run 3

## Run 4

## Run 5

## Run 6

Command: `./kotlin/gradlew -p kotlin check -x :reroll-adapters:input:ui-compose:compileAndroidMain :reroll-app:headless:checkPack`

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

