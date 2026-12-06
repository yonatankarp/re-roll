# Kotlin restructuring: rename map

Every name as it was at `f27057a` and as it is after the restructuring pass (`3211125`, `62efcd3`, `3c441d2`, `874c637`).
A branch cut before the pass is brought up to date by replacing the left column with the right one. Do the
"Types that moved into an owner" table after the import rewrites: the old simple name becomes `Owner.Nested` in code,
and its import becomes the owner's.

## Gradle modules and folders

| Old | New |
|---|---|
| `:kernel` (`kotlin/kernel`) | `:domain:kernel` (`kotlin/domain/kernel`) |
| `:story` (`kotlin/story`) | `:domain:story` (`kotlin/domain/story`) |
| `:testing:system-d6` (`kotlin/testing/system-d6`) | unchanged |

`domain` is a folder, not a module: `project(":kernel")` becomes `project(":domain:kernel")`.

## Packages

| Old | New |
|---|---|
| `com.yonatankarp.reroll.kernel` (root) | split into `kernel.dice`, `kernel.version`, `kernel.plugin`, `kernel.content`, `kernel.system` |
| `com.yonatankarp.reroll.kernel.content` | unchanged, gains `ContentId` and `Issue` |
| `com.yonatankarp.reroll.kernel.plugin` | unchanged, gains `PluginId` |
| `com.yonatankarp.reroll.kernel.system` | unchanged, gains `SDK_VERSION` |
| `com.yonatankarp.reroll.story` | split into `story.plot`, `story.finding`, `story.adventure`, `story.frame` |
| `com.yonatankarp.reroll.testing.d6` | unchanged |

## Kernel: every top-level name

| Old fully-qualified name | New fully-qualified name |
|---|---|
| `com.yonatankarp.reroll.kernel.CaretRange` | `com.yonatankarp.reroll.kernel.version.CaretRange` |
| `com.yonatankarp.reroll.kernel.ContentId` | `com.yonatankarp.reroll.kernel.content.ContentId` |
| `com.yonatankarp.reroll.kernel.Dice` | `com.yonatankarp.reroll.kernel.dice.Dice` |
| `com.yonatankarp.reroll.kernel.DiceRoll` | `com.yonatankarp.reroll.kernel.dice.Dice.Roll` |
| `com.yonatankarp.reroll.kernel.Issue` | `com.yonatankarp.reroll.kernel.content.Issue` |
| `com.yonatankarp.reroll.kernel.PluginId` | `com.yonatankarp.reroll.kernel.plugin.PluginId` |
| `com.yonatankarp.reroll.kernel.RngState` | `com.yonatankarp.reroll.kernel.dice.RngState` |
| `com.yonatankarp.reroll.kernel.SDK_VERSION` | `com.yonatankarp.reroll.kernel.system.SDK_VERSION` |
| `com.yonatankarp.reroll.kernel.SeededDice` | `com.yonatankarp.reroll.kernel.dice.SeededDice` |
| `com.yonatankarp.reroll.kernel.Version` | `com.yonatankarp.reroll.kernel.version.Version` |
| `com.yonatankarp.reroll.kernel.numbers` | `com.yonatankarp.reroll.kernel.version.numbers` |
| `com.yonatankarp.reroll.kernel.content.ContentKind` | unchanged |
| `com.yonatankarp.reroll.kernel.plugin.SystemRequirement` | unchanged |
| `com.yonatankarp.reroll.kernel.system.ActorId` | unchanged |
| `com.yonatankarp.reroll.kernel.system.AwaitDecision` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Check` | unchanged |
| `com.yonatankarp.reroll.kernel.system.CheckResult` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Decision` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Encounter` | unchanged |
| `com.yonatankarp.reroll.kernel.system.EncounterId` | `com.yonatankarp.reroll.kernel.system.Encounter.Id` |
| `com.yonatankarp.reroll.kernel.system.Frame` | unchanged |
| `com.yonatankarp.reroll.kernel.system.GameEvent` | unchanged |
| `com.yonatankarp.reroll.kernel.system.GameSystem` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Kind` | unchanged |
| `com.yonatankarp.reroll.kernel.system.NarrativeEvent` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Option` | unchanged |
| `com.yonatankarp.reroll.kernel.system.OptionId` | `com.yonatankarp.reroll.kernel.system.Option.Id` |
| `com.yonatankarp.reroll.kernel.system.OutcomeKey` | `com.yonatankarp.reroll.kernel.system.Outcomes.Key` |
| `com.yonatankarp.reroll.kernel.system.OutcomeName` | `com.yonatankarp.reroll.kernel.system.Outcomes.Name` |
| `com.yonatankarp.reroll.kernel.system.Outcomes` | unchanged |
| `com.yonatankarp.reroll.kernel.system.Resume` | unchanged |
| `com.yonatankarp.reroll.kernel.system.RunSetup` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemDefinition` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemEffect` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemEvent` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemFrame` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemPredicate` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemResult` | unchanged |
| `com.yonatankarp.reroll.kernel.system.SystemState` | unchanged |

## Story: every top-level name

| Old fully-qualified name | New fully-qualified name |
|---|---|
| `com.yonatankarp.reroll.story.Adventure` | `com.yonatankarp.reroll.story.adventure.Adventure` |
| `com.yonatankarp.reroll.story.AdventureResult` | `com.yonatankarp.reroll.story.adventure.AdventureResult` |
| `com.yonatankarp.reroll.story.Beat` | `com.yonatankarp.reroll.story.plot.Beat` |
| `com.yonatankarp.reroll.story.BeatId` | `com.yonatankarp.reroll.story.plot.Beat.Id` |
| `com.yonatankarp.reroll.story.Bounds` | `com.yonatankarp.reroll.story.plot.Bounds` |
| `com.yonatankarp.reroll.story.Choice` | `com.yonatankarp.reroll.story.plot.Choice` |
| `com.yonatankarp.reroll.story.ChoiceId` | `com.yonatankarp.reroll.story.plot.Choice.Id` |
| `com.yonatankarp.reroll.story.Clock` | `com.yonatankarp.reroll.story.plot.Clock` |
| `com.yonatankarp.reroll.story.ClockId` | `com.yonatankarp.reroll.story.plot.Clock.Id` |
| `com.yonatankarp.reroll.story.ClockThreshold` | `com.yonatankarp.reroll.story.plot.Clock.Threshold` |
| `com.yonatankarp.reroll.story.Clue` | `com.yonatankarp.reroll.story.plot.Clue` |
| `com.yonatankarp.reroll.story.Condition` | `com.yonatankarp.reroll.story.plot.Condition` |
| `com.yonatankarp.reroll.story.Duplicate` | `com.yonatankarp.reroll.story.finding.Duplicate` |
| `com.yonatankarp.reroll.story.Effects` | `com.yonatankarp.reroll.story.plot.Effects` |
| `com.yonatankarp.reroll.story.EncounterOutcomes` | `com.yonatankarp.reroll.story.plot.EncounterOutcomes` |
| `com.yonatankarp.reroll.story.EndReason` | `com.yonatankarp.reroll.story.plot.EndReason` |
| `com.yonatankarp.reroll.story.Faction` | `com.yonatankarp.reroll.story.plot.Faction` |
| `com.yonatankarp.reroll.story.FactionId` | `com.yonatankarp.reroll.story.plot.Faction.Id` |
| `com.yonatankarp.reroll.story.Finding` | `com.yonatankarp.reroll.story.finding.Finding` |
| `com.yonatankarp.reroll.story.FlagId` | `com.yonatankarp.reroll.story.plot.FlagId` |
| `com.yonatankarp.reroll.story.NoReachableEnding` | `com.yonatankarp.reroll.story.finding.NoReachableEnding` |
| `com.yonatankarp.reroll.story.Npc` | `com.yonatankarp.reroll.story.plot.Npc` |
| `com.yonatankarp.reroll.story.NpcId` | `com.yonatankarp.reroll.story.plot.Npc.Id` |
| `com.yonatankarp.reroll.story.OutcomeCoveredTwice` | `com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice` |
| `com.yonatankarp.reroll.story.Reference` | `com.yonatankarp.reroll.story.finding.Reference` |
| `com.yonatankarp.reroll.story.ReferenceOrigin` | `com.yonatankarp.reroll.story.finding.ReferenceOrigin` |
| `com.yonatankarp.reroll.story.ResourceId` | `com.yonatankarp.reroll.story.plot.ResourceId` |
| `com.yonatankarp.reroll.story.Rules` | `com.yonatankarp.reroll.story.plot.Rules` |
| `com.yonatankarp.reroll.story.Scene` | `com.yonatankarp.reroll.story.plot.Scene` |
| `com.yonatankarp.reroll.story.SceneId` | `com.yonatankarp.reroll.story.plot.Scene.Id` |
| `com.yonatankarp.reroll.story.Secret` | `com.yonatankarp.reroll.story.plot.Secret` |
| `com.yonatankarp.reroll.story.SecretId` | `com.yonatankarp.reroll.story.plot.Secret.Id` |
| `com.yonatankarp.reroll.story.Slug` | `com.yonatankarp.reroll.story.plot.Slug` |
| `com.yonatankarp.reroll.story.StoryEffect` | `com.yonatankarp.reroll.story.plot.StoryEffect` |
| `com.yonatankarp.reroll.story.StoryEvent` | `com.yonatankarp.reroll.story.plot.StoryEvent` |
| `com.yonatankarp.reroll.story.StoryFrame` | `com.yonatankarp.reroll.story.frame.StoryFrame` |
| `com.yonatankarp.reroll.story.StoryResult` | `com.yonatankarp.reroll.story.frame.StoryResult` |
| `com.yonatankarp.reroll.story.StoryState` | `com.yonatankarp.reroll.story.plot.StoryState` |
| `com.yonatankarp.reroll.story.UncoveredOutcome` | `com.yonatankarp.reroll.story.finding.UncoveredOutcome` |
| `com.yonatankarp.reroll.story.UndeclaredOutcome` | `com.yonatankarp.reroll.story.finding.UndeclaredOutcome` |
| `com.yonatankarp.reroll.story.UnknownReference` | `com.yonatankarp.reroll.story.finding.UnknownReference` |
| `com.yonatankarp.reroll.story.UnreachableScene` | `com.yonatankarp.reroll.story.finding.UnreachableScene` |
| `com.yonatankarp.reroll.story.Variant` | `com.yonatankarp.reroll.story.plot.Variant` |
| `com.yonatankarp.reroll.story.VariantId` | `com.yonatankarp.reroll.story.plot.Variant.Id` |
| `com.yonatankarp.reroll.story.VariantOption` | `com.yonatankarp.reroll.story.plot.Variant.Option` |
| `com.yonatankarp.reroll.story.applyFirst` | `com.yonatankarp.reroll.story.frame.applyFirst` |
| `com.yonatankarp.reroll.story.destinations` | `com.yonatankarp.reroll.story.adventure.destinations` |
| `com.yonatankarp.reroll.story.namedBy` | `com.yonatankarp.reroll.story.adventure.namedBy` |
| `com.yonatankarp.reroll.story.reachable` | `com.yonatankarp.reroll.story.adventure.reachable` |
| `com.yonatankarp.reroll.story.run` | `com.yonatankarp.reroll.story.frame.run` |

New in this module: `com.yonatankarp.reroll.story.adventure.coverage` (an extension, see "Members that moved").

## Types that moved into an owner (the simple name changes too)

| Old simple name | New | Constructor or factory |
|---|---|---|
| `EncounterId` | `Encounter.Id` | `Encounter.Id(…)`, as before |
| `OptionId` | `Option.Id` | `Option.Id(…)`, as before |
| `OutcomeKey` | `Outcomes.Key` | `Outcomes.Key(…)`, as before |
| `OutcomeName` | `Outcomes.Name` | `Outcomes.Name(…)`, as before |
| `SceneId` | `Scene.Id` | `Scene.Id(…)`, as before |
| `ChoiceId` | `Choice.Id` | `Choice.Id.parse(text)` |
| `ClockId` | `Clock.Id` | `Clock.Id(…)`, as before |
| `ClockThreshold` | `Clock.Threshold` | `Clock.Threshold(…)`, as before |
| `NpcId` | `Npc.Id` | `Npc.Id(…)`, as before |
| `SecretId` | `Secret.Id` | `Secret.Id(…)`, as before |
| `FactionId` | `Faction.Id` | `Faction.Id(…)`, as before |
| `VariantId` | `Variant.Id` | `Variant.Id(…)`, as before |
| `VariantOption` | `Variant.Option` | `Variant.Option(…)`, as before |
| `BeatId` | `Beat.Id` | `Beat.Id(…)`, as before |
| `DiceRoll` | `Dice.Roll` | `Dice.Roll(…)`, as before |

Inside the owner's own file the nested name is used bare (`Id`, `Key`, `Threshold`). Where a file's own nested classes take an
owner's name (`Duplicate.Scene`, `Reference.Clock`, `Condition.Clock`), the id is imported under its old simple name:
`import com.yonatankarp.reroll.story.plot.Scene.Id as SceneId`. A callable reference `::OutcomeKey` becomes `Outcomes::Key`.

## Members that moved

| Old | New |
|---|---|
| `Choice.Check.coverage(outcomes, scene)` (internal member, `story/Choice.kt`) | `internal fun Choice.Check<*, *>.coverage(outcomes, scene)` in `story.adventure` (`OutcomeCoverage.kt`), reading the new `internal val Choice.Check.resultNames` |
| `namedBy(effects)` (internal, `story/Effects.kt`) | `story.adventure.namedBy` (`NamedBy.kt`) |
| `namedBy(condition)` (internal, `story/Condition.kt`) | `story.adventure.namedBy` (`NamedBy.kt`) |
| `destinations(effects)` (internal, `story/Effects.kt`) | `story.adventure.destinations` (`Reachability.kt`) |

## Unchanged

Every member, validation rule, message and factory (`parse`, `of`) of every type; every name in `com.yonatankarp.reroll.testing.d6`;
`ActorId`, `PluginId`, `ContentId`, `FlagId`, `ResourceId`, `Slug`, `Clue`, `Bounds`, `EndReason` keep their simple names.

## Test sources

Kernel tests follow their subjects' packages (`ContentIdTest`, `IssueTest` to `kernel.content`; `DiceTest` to `kernel.dice`; `VersionTest` to
`kernel.version`; the `PluginId.of` test left `ContentIdTest` for the new `kernel.plugin.PluginIdTest`). `CoinSystem`, `Toss`, `Tossed` and
`Picked` are internal fakes in `kernel.system` test files of their own. Story tests follow theirs (`story.plot`, `story.adventure`,
`story.frame`), and the shared fixtures and fakes (`Fixtures.kt`, `Manor.kt`, `Playing.kt`, `D6Rules.kt`, `TollRules.kt`) are in
`com.yonatankarp.reroll.story.fixtures`, imported by name.

After the pass (fix round): the kernel test classes `OutcomeKeyTest` and `OutcomeNameTest` are `OutcomesKeyTest` and
`OutcomesNameTest`, so a nested type's test class is named `<Owner><Nested>Test` throughout.
