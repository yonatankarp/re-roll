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

## Package pass

Every name as it was at `025a666` and as it is after the package pass (`e599571`, `4187ce1`, `d2b89d6`). Apply it after everything
above. Only packages changed: no simple name, member, rule or message did. A nested type follows its owner
(`com.yonatankarp.reroll.kernel.system.Option.Id` is `com.yonatankarp.reroll.kernel.decision.Option.Id`), so replace by prefix.

### Packages

| Old | New |
|---|---|
| `com.yonatankarp.reroll.story.plot` | `com.yonatankarp.reroll.story.scene`, less `StoryState`, `StoryEvent` and `EndReason`, which are in the new `com.yonatankarp.reroll.story.state` |
| `com.yonatankarp.reroll.kernel.system` | split into `kernel.actor`, `kernel.encounter`, `kernel.frame`, `kernel.event`, `kernel.decision`, `kernel.check`; `kernel.system` keeps the seam |
| `com.yonatankarp.reroll.story.adventure`, `story.finding`, `story.frame`, `kernel.dice`, `kernel.version`, `kernel.plugin`, `kernel.content`, `testing.d6` | unchanged |

### Main code: every name that moved

| Old fully-qualified name | New fully-qualified name |
|---|---|
| `com.yonatankarp.reroll.kernel.system.ActorId` | `com.yonatankarp.reroll.kernel.actor.ActorId` |
| `com.yonatankarp.reroll.kernel.system.AwaitDecision` | `com.yonatankarp.reroll.kernel.decision.AwaitDecision` |
| `com.yonatankarp.reroll.kernel.system.Check` | `com.yonatankarp.reroll.kernel.check.Check` |
| `com.yonatankarp.reroll.kernel.system.CheckResult` | `com.yonatankarp.reroll.kernel.check.CheckResult` |
| `com.yonatankarp.reroll.kernel.system.Decision` | `com.yonatankarp.reroll.kernel.decision.Decision` |
| `com.yonatankarp.reroll.kernel.system.Encounter` | `com.yonatankarp.reroll.kernel.encounter.Encounter` |
| `com.yonatankarp.reroll.kernel.system.Frame` | `com.yonatankarp.reroll.kernel.frame.Frame` |
| `com.yonatankarp.reroll.kernel.system.GameEvent` | `com.yonatankarp.reroll.kernel.event.GameEvent` |
| `com.yonatankarp.reroll.kernel.system.NarrativeEvent` | `com.yonatankarp.reroll.kernel.event.NarrativeEvent` |
| `com.yonatankarp.reroll.kernel.system.Option` | `com.yonatankarp.reroll.kernel.decision.Option` |
| `com.yonatankarp.reroll.kernel.system.Outcomes` | `com.yonatankarp.reroll.kernel.check.Outcomes` |
| `com.yonatankarp.reroll.kernel.system.Resume` | `com.yonatankarp.reroll.kernel.decision.Resume` |
| `com.yonatankarp.reroll.kernel.system.SystemEvent` | `com.yonatankarp.reroll.kernel.event.SystemEvent` |
| `com.yonatankarp.reroll.kernel.system.SystemFrame` | `com.yonatankarp.reroll.kernel.frame.SystemFrame` |
| `com.yonatankarp.reroll.story.plot.Beat` | `com.yonatankarp.reroll.story.scene.Beat` |
| `com.yonatankarp.reroll.story.plot.Bounds` | `com.yonatankarp.reroll.story.scene.Bounds` |
| `com.yonatankarp.reroll.story.plot.Choice` | `com.yonatankarp.reroll.story.scene.Choice` |
| `com.yonatankarp.reroll.story.plot.Clock` | `com.yonatankarp.reroll.story.scene.Clock` |
| `com.yonatankarp.reroll.story.plot.Clue` | `com.yonatankarp.reroll.story.scene.Clue` |
| `com.yonatankarp.reroll.story.plot.Condition` | `com.yonatankarp.reroll.story.scene.Condition` |
| `com.yonatankarp.reroll.story.plot.Effects` | `com.yonatankarp.reroll.story.scene.Effects` |
| `com.yonatankarp.reroll.story.plot.EncounterOutcomes` | `com.yonatankarp.reroll.story.scene.EncounterOutcomes` |
| `com.yonatankarp.reroll.story.plot.EndReason` | `com.yonatankarp.reroll.story.state.EndReason` |
| `com.yonatankarp.reroll.story.plot.Faction` | `com.yonatankarp.reroll.story.scene.Faction` |
| `com.yonatankarp.reroll.story.plot.FlagId` | `com.yonatankarp.reroll.story.scene.FlagId` |
| `com.yonatankarp.reroll.story.plot.Npc` | `com.yonatankarp.reroll.story.scene.Npc` |
| `com.yonatankarp.reroll.story.plot.ResourceId` | `com.yonatankarp.reroll.story.scene.ResourceId` |
| `com.yonatankarp.reroll.story.plot.Rules` | `com.yonatankarp.reroll.story.scene.Rules` |
| `com.yonatankarp.reroll.story.plot.Scene` | `com.yonatankarp.reroll.story.scene.Scene` |
| `com.yonatankarp.reroll.story.plot.Secret` | `com.yonatankarp.reroll.story.scene.Secret` |
| `com.yonatankarp.reroll.story.plot.Slug` | `com.yonatankarp.reroll.story.scene.Slug` |
| `com.yonatankarp.reroll.story.plot.StoryEffect` | `com.yonatankarp.reroll.story.scene.StoryEffect` |
| `com.yonatankarp.reroll.story.plot.StoryEvent` | `com.yonatankarp.reroll.story.state.StoryEvent` |
| `com.yonatankarp.reroll.story.plot.StoryState` | `com.yonatankarp.reroll.story.state.StoryState` |
| `com.yonatankarp.reroll.story.plot.Variant` | `com.yonatankarp.reroll.story.scene.Variant` |

Staying in `com.yonatankarp.reroll.kernel.system`: `GameSystem`, `SystemDefinition`, `Kind`, `SDK_VERSION`, `RunSetup`, `SystemResult`,
`SystemState`, `SystemEffect`, `SystemPredicate`.

### New and changed in main code

| What | Where |
|---|---|
| `com.yonatankarp.reroll.story.scene.Story` (new interface: `visits`, `flag`, `clock`, `attitude`, `resource`) | `StoryState` implements it |
| `Condition.holds(story: StoryState, rules)` | `Condition.holds(story: Story, rules)`; a `StoryState` is still what callers pass |
| `Scene.text(story: StoryState, rules)` | `Scene.text(story: Story, rules)` |

### Test sources

| Old fully-qualified name | New fully-qualified name |
|---|---|
| `com.yonatankarp.reroll.kernel.system.ActorIdTest` | `com.yonatankarp.reroll.kernel.actor.ActorIdTest` |
| `com.yonatankarp.reroll.kernel.system.DecisionTest` | `com.yonatankarp.reroll.kernel.decision.DecisionTest` |
| `com.yonatankarp.reroll.kernel.system.EncounterIdTest` | `com.yonatankarp.reroll.kernel.encounter.EncounterIdTest` |
| `com.yonatankarp.reroll.kernel.system.OptionIdTest` | `com.yonatankarp.reroll.kernel.decision.OptionIdTest` |
| `com.yonatankarp.reroll.kernel.system.OptionTest` | `com.yonatankarp.reroll.kernel.decision.OptionTest` |
| `com.yonatankarp.reroll.kernel.system.OutcomesKeyTest` | `com.yonatankarp.reroll.kernel.check.OutcomesKeyTest` |
| `com.yonatankarp.reroll.kernel.system.OutcomesNameTest` | `com.yonatankarp.reroll.kernel.check.OutcomesNameTest` |
| `com.yonatankarp.reroll.kernel.system.OutcomesTest` | `com.yonatankarp.reroll.kernel.check.OutcomesTest` |
| `com.yonatankarp.reroll.kernel.system.Picked` | `com.yonatankarp.reroll.kernel.decision.Picked` |
| `com.yonatankarp.reroll.story.fixtures.Came` | `com.yonatankarp.reroll.story.frame.Came` |
| `com.yonatankarp.reroll.story.fixtures.Offered` | `com.yonatankarp.reroll.story.frame.Offered` |
| `com.yonatankarp.reroll.story.fixtures.Turn` | `com.yonatankarp.reroll.story.frame.Turn` |
| `com.yonatankarp.reroll.story.fixtures.answering` | `com.yonatankarp.reroll.story.frame.answering` |
| `com.yonatankarp.reroll.story.fixtures.came` | `com.yonatankarp.reroll.story.frame.came` |
| `com.yonatankarp.reroll.story.fixtures.offered` | `com.yonatankarp.reroll.story.frame.offered` |
| `com.yonatankarp.reroll.story.fixtures.play` | `com.yonatankarp.reroll.story.frame.play` |
| `com.yonatankarp.reroll.story.plot.BeatTest` | `com.yonatankarp.reroll.story.scene.BeatTest` |
| `com.yonatankarp.reroll.story.plot.BoundsTest` | `com.yonatankarp.reroll.story.scene.BoundsTest` |
| `com.yonatankarp.reroll.story.plot.ChoiceIdTest` | `com.yonatankarp.reroll.story.scene.ChoiceIdTest` |
| `com.yonatankarp.reroll.story.plot.ChoiceTest` | `com.yonatankarp.reroll.story.scene.ChoiceTest` |
| `com.yonatankarp.reroll.story.plot.ClockTest` | `com.yonatankarp.reroll.story.scene.ClockTest` |
| `com.yonatankarp.reroll.story.plot.ClueTest` | `com.yonatankarp.reroll.story.scene.ClueTest` |
| `com.yonatankarp.reroll.story.plot.ConditionTest` | `com.yonatankarp.reroll.story.scene.ConditionTest` |
| `com.yonatankarp.reroll.story.plot.EffectsTest` | `com.yonatankarp.reroll.story.scene.EffectsTest` |
| `com.yonatankarp.reroll.story.plot.FactionTest` | `com.yonatankarp.reroll.story.scene.FactionTest` |
| `com.yonatankarp.reroll.story.plot.NpcTest` | `com.yonatankarp.reroll.story.scene.NpcTest` |
| `com.yonatankarp.reroll.story.plot.SceneTest` | `com.yonatankarp.reroll.story.scene.SceneTest` |
| `com.yonatankarp.reroll.story.plot.SecretTest` | `com.yonatankarp.reroll.story.scene.SecretTest` |
| `com.yonatankarp.reroll.story.plot.SlugTest` | `com.yonatankarp.reroll.story.scene.SlugTest` |
| `com.yonatankarp.reroll.story.plot.StoryEffectTest` | `com.yonatankarp.reroll.story.scene.StoryEffectTest` |
| `com.yonatankarp.reroll.story.plot.StoryEventTest` | `com.yonatankarp.reroll.story.state.StoryEventTest` |
| `com.yonatankarp.reroll.story.plot.StoryStateTest` | `com.yonatankarp.reroll.story.state.StoryStateTest` |
| `com.yonatankarp.reroll.story.plot.VariantTest` | `com.yonatankarp.reroll.story.scene.VariantTest` |

The story's other fixtures (`Fixtures.kt`, `Manor.kt`, `Gatehouse.kt`, `D6Rules.kt`, `TollRules.kt`) stay in
`com.yonatankarp.reroll.story.fixtures`; `CoinSystem` (with `Toss`, `Tossed`) stays in the `kernel.system` tests.

## Slice 8

What slice 8 (checks, encounters, the director, companions) renamed, reshaped or added. Apply it after everything above.
`C` is the rule system's class of check and `N` its class of encounter; a part that holds neither is typed `Nothing` there.

### Changed in main code

| Was | Is |
|---|---|
| `story.scene.Rules<E, P>` | `Rules<E, P, C, N>`, with `resolve(check: C, dice: Dice): CheckResult` and `start(encounter: N, options: Encounter.Options): SystemResult` beside `holds` and `apply` |
| `story.scene.Choice<E, P>`, `Choice.Check<E, P>` | `Choice<E, P, C>`, `Choice.Check<E, P, C>`; `Choice.Direct<E, P>` is a `Choice<E, P, Nothing>` |
| `Choice.Check(id, label, condition, results)` | `Choice.Check(id, label, condition, check, results)` |
| `story.scene.Scene<E, P>` | `Scene<E, P, C>` |
| `story.scene.EncounterOutcomes<E>(encounter: Encounter.Id, onVictory, onDefeat, onFlee)` | `EncounterOutcomes<E, N>(encounter: N, onVictory, onDefeat, onFlee)`: it holds the system's encounter, whose `id` is the id it had |
| `story.adventure.Adventure<E, P>`, `AdventureResult<E, P>`, `AdventureResult.Built<E, P>` | `Adventure<E, P, C, N>`, `AdventureResult<E, P, C, N>`, `AdventureResult.Built<E, P, C, N>` |
| `Condition.holds(story, rules: Rules<*, P>)`, `Scene.text(story, rules: Rules<*, P>)` | `rules: Rules<*, P, *, *>` |
| `internal Adventure<E, *>.run(frame, story, rules)` | `public Adventure<E, P, C, N>.run(frame, story, rules, dice)` |
| `internal Adventure<*, P>.offer(story, rules)` | `public Adventure<*, P, *, *>.offer(story, rules)` |
| `kernel.event.NarrativeEvent.EncounterEnded(encounter)` | `NarrativeEvent.EncounterEnded(encounter, outcome: Encounter.Outcome)` |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `EncounterOutcomeSchema` (`"victory" \| "defeat" \| "flee"`) | `com.yonatankarp.reroll.kernel.encounter.Encounter.Outcome` (`Victory`, `Defeat`, `Flee`) |
| `EncounterOptions` (`kernel/system.ts`) | `com.yonatankarp.reroll.kernel.encounter.Encounter.Options(canFlee, standOffWins, defeatContinues)` |
| `checkResolved` event | `com.yonatankarp.reroll.story.state.StoryEvent.CheckResolved(outcome: Outcomes.Key)` |
| `beatFired` event | `com.yonatankarp.reroll.story.state.StoryEvent.BeatFired(beat: Beat.Id)` |
| `story.firedBeats` | `StoryState.fired(beat): Boolean` |
| `story.encounterOutcome` | `StoryState.lastEncounter: Encounter.Outcome?`, set by `StoryState.apply(event: NarrativeEvent.EncounterEnded)` |
| `story:director` frame, `DIRECTOR_FRAME` | `com.yonatankarp.reroll.story.frame.StoryFrame.Director` |
| `story:afterEncounter` frame | `com.yonatankarp.reroll.story.frame.StoryFrame.AfterEncounter(encounter: Encounter.Id, effects: List<StoryEffect<E>>)` |
| `runDirector`, `runAfterEncounter`, `runApplyEffects`' `case "startEncounter"` | internal `direct`, `afterEncounter`, `start` in `story.frame` (`Director.kt`, `AfterEncounter.kt`, `StartEncounter.kt`) |
| `resolveResults` | internal `Choice.Check.result(outcome, outcomes)` |
| a choice's `when` being absent or holding | `Choice.isOpen(story, rules)` |
| `CompanionProfile`, `Companion` (`story/companions.ts`) | `com.yonatankarp.reroll.story.party.Companion(name, pronouns)`; its id is the key it is drawn under |
| adventure `party` (`size`, `companions`), `DEFAULT_PARTY_SIZE`, `DEFAULT_COMPANIONS` | `com.yonatankarp.reroll.story.party.Party(size = 4, candidates = the six)` |
| `rollCompanions(dice, count, candidates)` | `Party.companions(dice): Map<ActorId, Companion>` |

### Test sources

New: `kernel.encounter.EncounterOptionsTest`; `story.frame.ResolveCheckTest`, `StartEncounterTest`, `AfterEncounterTest`,
`DirectorTest`, `PlaythroughTest`; `story.party.PartyTest`, `CompanionTest`; fixtures `Ford.kt` (`ford`, `fordBeats`,
`fordEncounters`, `fordStories`), `LoadedDice`, `WatchedRules`, `ScriptedRules`. In `story.frame`'s `Playing.kt` the driver is
the class `Playthrough` (`answer`, `turn`, `settle`), and `answering` and `play` take the dice.
`RunFrameTest.enteringASceneSaysSoAndAsksForNothingMore` is `entering a scene says so and gives the director its turn`.
Deleted, as slices 7a and 7b said: `RunFrameTest.startingAnEncounterStopsTheRunRatherThanSkippingIt`,
`ResolveChoiceTest.resolvingACheckStopsTheRunRatherThanSkippingIt`.

## Slice 9

What slice 9 (what a handler is handed: seam changes S1, S2 and the kernel half of S9) reshaped or added. Apply it after
everything above. All of it is in `com.yonatankarp.reroll.kernel.system`.

### Changed in main code

| Was | Is |
|---|---|
| `GameSystem.resolveCheck(asked, dice)`, `decideCheck(asked, dice)` | `resolveCheck(asked, state, dice)`, `decideCheck(asked, state, dice)` |
| `GameSystem.startEncounter(encounter)` | `startEncounter(encounter, options: Encounter.Options, state, dice)` |
| `GameSystem.runFrame(frame, dice)` | `runFrame(frame, state, dice)` |
| `GameSystem.applyEffect(effect)` | `applyEffect(effect, state, dice)` |
| `GameSystem.decidePolicy(decision)` | `decidePolicy(decision, state, dice)` |
| `RunSetup(party: List<ActorId>, dice)` | `RunSetup(settings: Map<SystemSetting.Id, Option.Id>, party: List<RunSetup.Member>, dice)` |
| `SystemDefinition(id, sdk, outcomes, contentKinds, kinds)` | gains `settings: List<SystemSetting> = emptyList()`, last |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `SystemContext<S>` (`state`, `dice`) | no type: `state` and `dice` are parameters of each handler |
| an element of `RunSetup.actors` (`id`, `name`, `role`) | `RunSetup.Member(id: ActorId, name, role)` (first built as a top-level `PartyMember`) |
| `"player" \| "companion"` | `RunSetup.Member.Role` (`Player`, `Companion`) |
| `SystemSetting` (`id`, `label`, `options`, `default`) | `SystemSetting(id: SystemSetting.Id, label, options: List<Option>, default: Option.Id)` |
| a setting's `id` | `SystemSetting.Id` |
| one setting's step of `resolveSettings` (`engine/run/turn.ts`) | `SystemSetting.resolve(chosen: Option.Id?): Option.Id` |
| `SystemDefinition.settings` | `SystemDefinition.settings` |

### Test sources

New: `kernel.system.SystemSettingTest`, `SystemSettingIdTest`, `RunSetupTest` (first `PartyMemberTest`). `CoinSystem`
is an object with a state (`Coin`) and a check (`Toss`); its state was `Tossed` and its constructor took the outcome,
which is now the face of the coin handed in. (`Duel`, `Flip`, `Windfall`, `Landed` and `Won` were built with the slice
and deleted in its fix round.)
`SystemDefinitionTest.keepsItsContentAndKindsWhenTheCallersCollectionsChange` is
`keeps its content kinds and settings when the callers collections change`. The story's `D6Rules` hands the d6 system its state, the
adventure's plans and, outside a check, dice that refuse a roll.

## Slice 10

What slice 10 (a system's own events: seam changes S5 and the kernel half of S3) reshaped or added. Apply it after
everything above.

### Changed in main code

| Was | Is |
|---|---|
| `GameSystem<State, AnyCheck, AnyEncounter, OwnFrame, Effect, Predicate>` | gains a seventh parameter, last: `OwnEvent : SystemEvent` (`Nothing` for a system with no event of its own) |
| `GameSystem.applyEvent(state, event: SystemEvent)` | `applyEvent(state, event: OwnEvent)` |
| `SystemResult(events: List<SystemEvent>, frames)` | `SystemResult<out V : SystemEvent>(events: List<Occurrence<V>>, frames)` |
| `CheckResult(outcome, events: List<SystemEvent>, frames)` | `CheckResult<out V : SystemEvent>(outcome, events: List<Occurrence<V>>, frames)` |
| every handler of `GameSystem` returning `SystemResult` or `CheckResult` | returns `SystemResult<OwnEvent>` or `CheckResult<OwnEvent>` |
| `interface SystemEvent : GameEvent` (anything a handler may produce) | `interface SystemEvent` (an event of one system's own) |
| `sealed interface NarrativeEvent : SystemEvent` | `sealed interface NarrativeEvent`, no supertype |
| a narrative event in a result's `events` | `Occurrence.Told(event)` |
| a system's own event in a result's `events` | `Occurrence.Own(event)` |
| `story.scene.Rules.apply`/`start`: `SystemResult`; `resolve`: `CheckResult` | `SystemResult<SystemEvent>`, `CheckResult<SystemEvent>` |
| `testing.d6.D6System.applyEvent(state, event: SystemEvent)` | `applyEvent(state, event: LuckChanged)` |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `NarrativeEvent \| NamespacedEvent` in a result's `events` (`engine/kernel/events.ts`) | `kernel.event.Occurrence<out V : SystemEvent>` (sealed): `Occurrence.Told(event: NarrativeEvent)`, `Occurrence.Own(event: V)` |
| `{ kind: "partyDefeated" }` | `NarrativeEvent.PartyDefeated` (`data object`). Built in slice 10, removed in its fix round, and back in the kernel for D14 to emit; the run's fold changes nothing on it, and slice 20's loop follows it with `AdventureEnded(Defeat)` |
| `isNarrativeEvent`, `isNamespacedEvent` | no function: a `when` over `Occurrence` |

### Test sources

`D6SystemTest.onlyLuckChangesChangeState` is `a luck change changes that actors luck and no other actors`. The kernel's
`CoinSystem` has an event of its own, `Landed(face)`, and `GameSystemTest` gains
`a check hands on what happened in the order it happened`. The story's fixtures: `GM_OPPORTUNITY` and `encounterStarted(…)` are
occurrences, `toldEnded(…)` is new beside `encounterEnded(…)` (still the bare narrative event), and `TollRules` lists a
GM opportunity after `TollPaid`.

## Slice 11

What slice 11 (typed decisions and typed next steps: seam change S6) reshaped, added or deleted. Apply it after
everything above.

### Deleted from main code

| Was | Now |
|---|---|
| `com.yonatankarp.reroll.kernel.decision.AwaitDecision(decision)` in a result's `frames` | `Next.Ask(decision)` in a result's `next`; the run keeps the wait on its own stack (slice 16) |
| `com.yonatankarp.reroll.kernel.system.Kind(name, type)` | nothing: a system's classes have no names in the kernel. Each file adapter names them in its own typed seam (slices 25 to 29) |
| `SystemDefinition.kinds`, and its constructor's `kinds` parameter | nothing; `SystemDefinition(id, sdk, outcomes, contentKinds, settings)` |

### Changed in main code

| Was | Is |
|---|---|
| `fun interface Resume { fun answered(answer): Frame }` | `fun interface Resume<out F : Frame> { fun answered(answer): F }` |
| `Decision(id, actor, prompt, options, private val resume: Resume)` | `Decision<out F : Frame, out R : Resume<F>>(id, actor, prompt, options, val resume: R)` |
| `Decision.answered(answer): Frame` | `Decision.answered(answer): F` |
| `GameSystem<State, AnyCheck, AnyEncounter, OwnFrame, Effect, Predicate, OwnEvent>` | gains an eighth parameter, last: `OwnResume : Resume<OwnFrame>` (`Nothing` for a system that asks nothing) |
| `GameSystem.decidePolicy(decision: Decision, state, dice)` | `decidePolicy(decision: Decision<OwnFrame, OwnResume>, state, dice)` |
| `GameSystem.nextDecision(state): Decision?` | `nextDecision(state): Decision<OwnFrame, OwnResume>?` |
| `SystemResult<out V : SystemEvent>(events, frames: List<Frame>)` | `SystemResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(events, next: List<Next<F, R>>)` |
| `CheckResult<out V : SystemEvent>(outcome, events, frames: List<Frame>)` | `CheckResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(outcome, events, next: List<Next<F, R>>)` |
| `SystemResult.frames`, `CheckResult.frames` | `next` |
| every handler of `GameSystem` returning `SystemResult<OwnEvent>` or `CheckResult<OwnEvent>` | returns `SystemResult<OwnEvent, OwnFrame, OwnResume>` or `CheckResult<OwnEvent, OwnFrame, OwnResume>` |
| a frame in a result's `frames` | `Next.Run(frame)` |
| `story.scene.Rules.apply`/`start`: `SystemResult<SystemEvent>`; `resolve`: `CheckResult<SystemEvent>` | `SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>`, `CheckResult<SystemEvent, SystemFrame, Resume<SystemFrame>>` |
| `story.frame.StoryResult.systemFrames: List<Frame>` | `List<Next<SystemFrame, Resume<SystemFrame>>>` |
| `story.frame.StoryDecision.Asked(decision: Decision)` | `Asked(decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>)` |
| `testing.d6.ChooseCost : Resume`, `answered(answer): Frame` | `ChooseCost : Resume<D6Frame>`, `answered(answer): D6Frame` |
| `testing.d6.D6System : GameSystem<…, LuckChanged>` | `GameSystem<…, LuckChanged, ChooseCost>` |

### New in main code

| TypeScript | Kotlin |
|---|---|
| an element of a result's `frames`: a frame, or `awaitDecision(decision)` (`engine/kernel/system.ts`) | `kernel.decision.Next<out F : Frame, out R : Resume<F>>` (sealed): `Next.Run(frame: F)`, `Next.Ask(decision: Decision<F, R>)` |
| `AWAIT_FRAME`, `"kernel:await"` | no frame: `Next.Ask` where a handler asks; the run's own wait is slice 16's |
| `decision.resume` read by a policy (`decision.resume.payload`, the id's prefix, option ids split on a bar) | `decision.resume`, the system's own sealed class, opened by an exhaustive `when` |
| `step()` refusing an answer that is no option, for the scene's decision | also the scene's resume itself: `Scene <id> does not offer "<answer>"` |

### Test sources

Deleted with `Kind`: `SystemDefinitionTest.aKindIsNamedSystemColonName`, `everyKindIsCheckedWhereverItIsListed`,
`twoClassesCannotShareAName`. `GameSystemTest.aCheckHandsOnTheFramesItAsksForInTheOrderItAskedForThem` is
`a check hands on what it wants next in the order it asked for it`; `SystemResultTest` and `CheckResultTest`'s
`keepsItsEventsAndFramesWhenTheCallersCollectionsChange` is `keeps its events and what comes next when the callers collections change`.
The kernel's `CoinSystem` has a resume of its own, `Again`, and its check asks with it between its two spins. New:
`OfferTest.the resume of a scenes decision makes a frame only for a choice on offer`. The story's fixtures: `ScriptedRules` takes
`next` where it took `frames`; `TollRules` has a resume, `Winch`, and asks with it between raising and lowering the
gate; `Playing.kt` gains `Waiting`, `ROUND_ASK_ROUND` and `ROUND_ASK_ROUND_CAME`, and `Came.systemFrames` is a
`List<Any>` of frames and `Waiting`s. `D6SystemTest`'s `costDecision()` opens a `Next` with `stoppedOn`, without a cast.

## Slice 12

What slice 12 (plugin manifests and choosing a run's plugins) added or reshaped. Apply it after everything above.

### Changed in main code

| Was | Is |
|---|---|
| `SystemDefinition(id, sdk, outcomes, contentKinds, settings)` | `SystemDefinition(id, version: Version, sdk, outcomes, contentKinds, settings)`: the version is second |
| `class CaretRange` (identity equality) | `data class CaretRange`: two ranges written with the same numbers are equal; `copy` is private |
| `story.frame` `resolve`: a choice found by its id or by its place | by its id, or by its place when it has no id (slice 11's validator round) |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `PluginManifest` (`engine/kernel/manifest.ts`): `id`, `version`, `sdk`, `system`, `requires` | `kernel.plugin.PluginManifest(id: PluginId, version: Version, sdk: CaretRange, system: SystemRequirement, requires: List<PluginManifest.Requirement>)` |
| an element of `requires`: `{ plugin, version }` | `PluginManifest.Requirement(plugin: PluginId, range: CaretRange)` |
| `kind`, `distribution`, `edition`, `attribution`, `precedence` of a manifest | not in the model: `kind` arrives in slice 24, the rest are Later |
| `GameSystem.version` (`engine/kernel/system.ts`) | `SystemDefinition.version` |
| `resolveOrder` and `resolveSystem` (`engine/run/loader.ts`), as `loadRun` calls them | `kernel.selection.Selection.of(installed: List<PluginManifest>, requested: PluginId, systems: List<SystemDefinition>): Selection` |
| `Registry.plugins` (in load order), `Registry.system` | `Selection.Selected.order`, `Selection.Selected.system` |
| `{ ok: false, issues }` | `Selection.Refused.findings: List<Selection.Finding>` |
| `[from] missing plugin "<id>"` | `Selection.Finding.Missing(plugin = from, missing = id)` |
| `[id] dependency cycle through "<from>"` | `Selection.Finding.Cycle(plugin = id, through = from)` |
| `[id] needs "<plugin>" <range>, found <version>` | `Selection.Finding.RequirementNotMet(plugin, required, range, found)` |
| `[id] needs SDK <range>, found <SDK_VERSION>` | `Selection.Finding.SdkNotMet(plugin, range)` |
| `[first loaded] a run uses one system, found: <ids, sorted>` | `Selection.Finding.SeveralSystems(plugin, systems)`, built only by `Selection.of` (was `SeveralSystems.of`, until the validator round) |
| `[id] duplicate plugin id, also at <root>`, a scan issue of a selected plugin | `Selection.Finding.InstalledTwice(plugin)`, once for each copy past the first (validator round) |
| `[id] unknown system "<system>"` | `Selection.Finding.UnknownSystem(plugin, system)` |
| `[id] needs system <system> <range>, found <version>` | `Selection.Finding.SystemNotMet(plugin, system, range, found)` |
| `Catalog.plugins`, a map by id, and the scan's duplicate issues | `installed: List<PluginManifest>` in the order met: the first of an id loads |
| a version, text matching `VERSION_PATTERN` | `Version.parse(text)` or `Version.of(text)`; the constructor and `copy` are private (was `Version(major, minor, patch)`, until the validator round) |
| `requested: readonly string[]` | `requested: PluginId`, one |

### Test sources

Since the test rework (engine-slices section 22) `SelectionTest` is `SelectionOrderTest`, `SelectionMissingTest`,
`SelectionCycleTest`, `SelectionVersionTest`, `SelectionSdkTest`, `SelectionSystemTest`,
`SelectionSeveralFindingsTest` and `SelectionInstalledTwiceTest`, and `Plugins.kt` has `plugin`, `system`, `id`,
`range`, `version`, `version1Of`, `runOf`, `loaded`, `ruleSystem` and `findings` (`Case` and `Seen` went).

New: `kernel.selection.SelectionTest` with its fixtures in `Plugins.kt` (`plugin`, `system`, `id`, `range`, `Case`,
`Seen`), `kernel.plugin.PluginManifestTest`, and `VersionTest.ranges are equal when written with the same numbers`. Every
`SystemDefinition(…)` in a test takes a version second. `D6SystemTest.says its id version outcomes and content kinds` also
compares the version. The story's `ResolveChoiceTest.anAnswerNamesAChoiceByItsIdOrItsPlace` is
`an answer names a choice by its id or else by its place`, and `TollRules` names its decision `toll:winch`.
In the validator round `SelectionTest.noTwoInstalledPluginsShareAnId` and
`aFindingOfSeveralSystemsKeepsThemWhenTheCallersListChanges` went, `a plugin installed twice stops only a run that needs it`
and `VersionTest.a version written in code must be valid` came, and the story gained
`ResolveCheckTest.the place of a check that has an id is refused before any die is drawn`.

## Slice 13

What slice 13 (content entries, replacements, the library) added. Apply it after everything above.

### New in main code

| TypeScript | Kotlin |
|---|---|
| `ContentEntry` (`engine/kernel/system.ts`): `id`, `replaces`; the `references` closure of its kind | `kernel.content.ContentEntry`: `id: ContentId`, `replaces: ContentId?`, `references: List<ContentId>` |
| `playsAs`, `reprint`, `library` of an entry; `derive`, `lore`, `keys` of a kind | not in the model: the D&D track's. `playsAs` is resolved by the YAML adapter (internal `Twin`, `twinsRead`, `yaml.content`, slice 27's validator round): a twin is filled from the entry it plays as before the system decodes it |
| the content half of `loadRun` (`engine/run/loader.ts`): `addEntry`, the replacement pass, `checkReference` | `kernel.library.Library.of(selected: Selection.Selected, declared: Map<PluginId, List<T>>, named: Map<PluginId, List<ContentId>>): Library.Result<T>` |
| `Registry.content(id)` | `Library.entry(id: ContentId): T?` |
| `Registry.contentIds()`, `precedence`, `pluginHash` | not built: Later |
| `{ ok: true, registry }` / `{ ok: false, issues }` | `Library.Result.Built(library)` / `Library.Result.Refused(findings: List<Library.Finding>)` |
| `id "<id>" must start with "<plugin>:<kind>/"` | `Library.Finding.NotOwn(plugin, entry)`, the plugin half; the kind half is slice 25's |
| `duplicate id "<id>"` | `Library.Finding.DeclaredTwice(plugin, entry)` |
| `<id>: replaces unknown entry "<target>"` | `Library.Finding.ReplacesUnknown(plugin, entry, replaced)` |
| `<id>: replaces "<target>" without requiring its plugin` | `Library.Finding.ReplacesUnrequired(plugin, entry, replaced)` |
| `<id>: replaces a different kind` | `Library.Finding.ReplacesAnotherKind(plugin, entry)` |
| `<id>: "<target>" is already replaced by "<other>"` | `Library.Finding.AlreadyReplaced(plugin, entry, replaced, by)` |
| `replacement cycle through "<id>"` | `Library.Finding.ReplacementCycle(plugin, through, from)` |
| `unknown reference "<id>"` | `Library.Finding.UnknownReference(plugin, reference, from)` |
| `reference "<id>" needs its plugin in requires` | `Library.Finding.ReferenceUnrequired(plugin, reference, from)` |
| an issue's `file`, for a reference | `from: ContentId?`, the entry the reference is of; null for what an adventure names |
| `EncounterKind`'s and a story effect's `references` | not here: `Encounter.references` and `SystemEffect.references` arrive in slice 15 |

### Test sources

New: `kernel.library.LibraryTest`, with `Card` (`Card.kt`: `card`, `content`) and `Packs.kt` (`pack`, `Pack`,
`Case`, `Seen`, `built`, `refused`, `selected`, `library`, `made`, `expected`).

Since the test rework (engine-slices section 22): `LibraryTest`, `LibraryDeclaredEntriesTest`,
`LibraryReplacementTest`, `LibraryReplacementRulesTest`, `LibraryReferencesTest`, `LibraryAdventureNamesTest`,
`LibraryRingTest`, `LibraryReachTest` and `LibrarySeveralFindingsTest`, with `Entry` (`Entry.kt`: `entry`, `content`)
and `Packs.kt` (`pack`, `Pack`, `aBestiary`, `anExpansion`, `anAdventure`, `theBestiary`, `theExpansion`, `theMill`,
`theFord`, `libraryOf`, `playing`, `findings`, and the names of the packs and their entries).

## Slice 14

What slice 14 (the rule system's answer stays typed) reshaped. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `kernel.event.GameEvent` | deleted: nothing holds the story's events and a system's occurrences together |
| `sealed interface Occurrence<out V : SystemEvent> : GameEvent` | `sealed interface Occurrence<out V : SystemEvent>` |
| `sealed interface StoryEvent : GameEvent` | `sealed interface StoryEvent` |
| `story.scene.Rules<in E, in P, in C, in N>` | `Rules<in E, in P, in C, in N, out X : Any>` |
| `Rules.apply(effect): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>` | `apply(effect): X` |
| `Rules.start(encounter, options): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>` | `start(encounter, options): X` |
| `Rules.resolve(check, dice): CheckResult<SystemEvent, SystemFrame, Resume<SystemFrame>>` | `resolve(check, dice): Rules.Resolved<X>` |
| `Condition.holds(story, rules: Rules<*, P, *, *>)`, `Choice.isOpen`, `Scene.text`, `Adventure.offer` | `rules: Rules<*, P, *, *, *>` |
| `story.frame.StoryResult<out E>(events: List<GameEvent>, systemFrames: List<Next<SystemFrame, Resume<SystemFrame>>>, storyFrames: List<StoryFrame<E>>)` | `StoryResult<out E : SystemEffect, out X : Any>(made: X? = null, events: List<StoryEvent>, frames: List<StoryFrame<E>>)`, the two lists kept as copies |
| `StoryResult.systemFrames`, and a system's occurrences in `StoryResult.events` | `StoryResult.made`, as the system gave it |
| `StoryResult.storyFrames` | `StoryResult.frames` |
| `Adventure<E, P, C, N>.run(frame, story, rules: Rules<E, P, C, N>, dice): StoryResult<E>` | `fun <E, P, C, N, X : Any> Adventure<E, P, C, N>.run(frame, story, rules: Rules<E, P, C, N, X>, dice): StoryResult<E, X>` |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `resolveCheck`'s `{ outcome, events, frames }` as the story reads it (`runResolveChoice`, `engine/story/runtime.ts`) | `story.scene.Rules.Resolved<out X : Any>(outcome: Outcomes.Key, made: X)` |
| `events: [...result.events, …]`, `frames: [...(result.frames ?? []), …]` in `runResolveChoice` and `runApplyEffects` | `StoryResult.made`, which comes before `events` and `frames` by the type's contract |

### Test sources

`D6Rules.kt` gains the alias `D6Made` (the d6 system's `SystemResult`), the `X` of `D6Rules`, `ScriptedRules` and
`WatchedRules`; `TollRules`'s is `SystemResult<TollPaid, Gate, Winch>`. `Fixtures.kt` gains `Logged` (`Story`,
`System`) and the two `log(…)`, and `afterAll` folds a `List<Logged>`. In `Playing.kt`: `Came(events, systemFrames,
storyFrames)` is `Came(made: Made?, events: List<StoryEvent>, frames)`, with `Made(events, next: List<Wanted>)` and
`Wanted.Run(frame)`, `Wanted.Waiting(asked, resume)` (was the top-level `Waiting`); `Turn.events`, `settle` and
`play` give a `List<Logged>`; `Playthrough`, `answering` and `play` take `Rules<E, P, C, N, SystemResult<*, *, *>>`.
`RunFrameTest`'s `Row` has `made`, and its rows of the system's own effect are written `made(…)`;
`ResolveCheckTest`'s `checked(…)` takes what the system told and the outcome apart; `StartEncounterTest`'s
`Started.round` is `Started.made`. New: `StoryResultTest.keeps its events and frames when the callers lists change`.

## Slice 14, validator round

| Before | After |
|---|---|
| `filterIsInstance<StoryEffect.Goto>()`, `it is StoryEffect.Goto` (`StoryFrame.kt`, `Reachability.kt`) | `com.yonatankarp.reroll.story.scene.destination` (internal extension of `StoryEffect<*>`: the scene a goto leads to, else null) |
| `RunFrameTest.the frames the rule system asks for come before the storys own` | `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` |
| `ResolveCheckTest.what the rule system makes of a check comes before the storys own` | `ResolveCheckTest.what the rule system makes of a check is handed on whole beside the storys own event and frame` |
| `StartEncounterTest.what the rule system asks for comes before the storys wait` | `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait` |

Test sources: `WatchedRules.applied`; new
`RunFrameTest.the rule system is handed its own effect once wherever it stands among the others`.

## Slice 15

The plan is `engine-slices.md` section 14.3 (slice 15); what was built is its section 21.

### Changed in main code

| Before | After |
|---|---|
| `kernel.encounter.Encounter { id }` | gains `val references: List<ContentId>` |
| `kernel.system.SystemEffect` (a marker) | `interface SystemEffect { val references: List<ContentId> }` |
| `testing.d6.D6Encounter`, `GainLuck` | `references` is the encounter's `foes`; `GainLuck` names nothing |
| `story.scene.Npc(id, attitude, knows)` | `Npc(id, attitude, knows, statsId: ContentId?)` |
| `story.scene.Effects`, a class with a public constructor | a data class with a private constructor; `Effects(list)` is the companion's `invoke`, which copies |
| `story.frame.StoryFrame.ApplyEffects`, `AfterEncounter`, classes with public constructors | data classes with private constructors; `ApplyEffects(effects)` and `AfterEncounter(encounter, effects)` are each companion's `invoke` |
| `Adventure.of(outcomes, startScene, resources, scenes, npcs, factions, secrets, variants, beats, encounters)` | gains a last parameter, `party: Party` |
| `Adventure.startScene`, `Adventure.variants` (private) | internal: `story.frame.opening` reads them |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `Adventure.party` (`AdventureInfoSchema.party`, `engine/story/adventure.ts`) | `Adventure.party: Party` |
| the variant loop of `startRun` and `stack: [enterSceneFrame(startScene), ...variantFrames]` (`engine/run/turn.ts` 429-451) | `fun <E> Adventure<E, *, *, *>.opening(dice: Dice): List<StoryFrame<E>>` (`story.frame`), the first one listed to run first; one variant's roll is `Variant.rolled(dice): Variant.Option<E>` |
| `AdventureResult.contentReferences` (`validateAdventure`, `engine/story/adventure.ts` 364, 430-455, 571) | `Adventure.references: List<ContentId>` |
| `EncounterDef.references`, `StoryEffectDef.references` (`engine/kernel/system.ts`) | `Encounter.references`, `SystemEffect.references` |
| `NpcSchema.statsId` | `Npc.statsId` |
| a variant option's `id`, `story.variants` | not ported: nothing reads which option was rolled |

### Test sources

New: `fixtures/Caravan.kt` (`caravan`, `theWeather`, `theGuard`, `theCargo`, the options' effects `CLEAR` to `SPICE`,
`foe`, `lure`, `worldDice`), `fixtures/Lure.kt` (a system effect that names a foe), `frame/OpeningTest.kt`,
`adventure/AdventureContentTest.kt`, `adventure/AdventurePartyTest.kt`. `Fixtures.kt`: `adventure(…)` takes a
`party`, `faction(…)` is generic in the effect. `Playing.kt`: `Came.frames` is a `List<StoryFrame<*>>`, with
`frameOf(effects)` to spell a frame of effects; `Turn.then` and `offered(StoryDecision)` are a `Put` (`Offered`,
`TheEnd`, `NoWayOn`) where they were `Any`. `Toll` names nothing.

## Slice 16

What slice 16 (the run's state, its events and the fold; a new module) reshaped or added. Apply it after
everything above.

### Gradle modules

| Was | Is |
|---|---|
| nothing | `:domain:run` (`kotlin/domain/run`), `api(project(":domain:story"))`; its tests also use `:testing:system-d6` |

### Changed in main code

| Was | Is |
|---|---|
| `kernel.decision.Decision`, a class with a public constructor that copied its options | a data class with a private constructor; `Decision(id, actor, prompt, options, resume)` is the companion's `invoke`, which copies, so no call site changes. Two decisions with equal parts are equal |
| `kernel.decision.Next.Ask`, a class | a data class |
| `story.state.StoryState`, a class with a hand-written private `copy` | a data class with a private constructor; the generated `copy` is as private. Two stories with equal parts are equal |
| the scene's resume, a lambda in `story.frame.offer` | `story.frame.StoryDecision.Asked.OnOffer(scene, options)`, an internal data class; its refusal reads as before |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `RunContext` (`engine/run/turn.ts`, `engine/story/runtime.ts`) | `run.state.Game<S, C, N, F, E, P, V, R>(system)`; the adventure joins in slice 17 |
| `GameState` (`engine/kernel/events.ts`): `rng.play`, `stack`, `story`, `system` | `run.state.GameState<S, F, R, E>(dice: RngState, stack: List<Stacked<F, R, E>>, story: StoryState, system: S)`, a data class that copies its stack. `rng.world`, `partyIds` and `companions` are not ported |
| a frame on the stack: a story frame, a system frame, or `kernel:await` with its decision | `run.state.Stacked<F, R, E>` (sealed): `Story(frame: StoryFrame<E>)`, `System(frame: F)`, `Waiting(decision: Decision<F, R>)` |
| `runStarted`, `diceRolled`, `framePushed`, `framePopped` | `run.state.RunEvent<S, F, R, E>` (sealed): `RunStarted(state)`, `DiceRolled(dice: RngState)` (no `rolls` until slice 18), `FramePushed(frame: Stacked)`, `FramePopped` |
| `GameEvent`: an engine event, a narrative one or a namespaced one | `run.state.Happened<S, F, R, E, V>` (sealed): `OfRun(event: RunEvent)`, `OfStory(event: StoryEvent)`, `OfSystem(occurrence: Occurrence<V>)` |
| `applyEvent(run, state, event)` | `Game.apply(state, happened): GameState` |

### Test sources

New in `domain/run`: `fixtures/Crossing.kt` (the crossing, `aRunOnTheFerry`, `theRatsCost`, `D6Run`),
`fixtures/WatchedSystem.kt`, `fixtures/Narrator.kt` (`Narrator`, `Tale`), `state/GameRunEventsTest.kt`,
`state/GameStoryEventsTest.kt`, `state/GameSystemEventsTest.kt`, `state/GameStateTest.kt`. Kernel:
`decision/DecisionEqualityTest.kt`, `decision/Turn.kt`. Story: `frame/OfferAgainTest.kt`,
`state/StoryStateEqualityTest.kt`.

## Slice 17

What slice 17 (the opening of a run) reshaped or added. Apply it after everything above.

### Changed in main code

| Was | Is |
|---|---|
| `run.state.Game<S, C, N, F, E, P, V, R>(system)`, the system private | `run.state.Game(system, adventure: Adventure<E, P, C, N>)`, both `internal`, for the opening |

### New in main code

| TypeScript | Kotlin |
|---|---|
| the `seed: string` a run is started from | `run.start.Seed(text)`, a value class; not empty; `toString` is the text |
| `startRun(run, seed, settings)` (`engine/run/turn.ts`) without its last line, the settle | `fun Game<…>.opening(seed: Seed, chosen: Map<SystemSetting.Id, Option.Id>): RunEvent.RunStarted<S, F, R, E>` (`run.start`, an extension) |
| `resolveSettings(run, chosen)` | inside `opening`: `system.definition.settings.associate { it.id to it.resolve(chosen[it.id]) }` |
| the `actors` of `RunSetup`: `{ id: PLAYER_ACTOR, name: "You", role: "player" }` and each companion profile | `RunSetup.Member(ActorId.PLAYER, "You", Role.Player)`, then `RunSetup.Member(id, companion.name, Role.Companion)` for each of `Party.companions(world)` |
| `stack: [enterSceneFrame(startScene), ...variantFrames]` | `adventure.opening(world).reversed().map { Stacked.Story(it) }`: the frames listed in the order they run, pushed last first |
| `rng: { play: rngFromSeed(`${seed}:play`) }` | `GameState.dice = RngState.fromSeed("$seed:play")` |
| `story: { ...initialStory(run.adventure), variants }` | `adventure.begin()`; `variants` not ported (slice 15) |
| `partyIds`, `companions` in the state | not ported (Later, the party view) |

### Test sources

New in `domain/run`: `fixtures/Caravan.kt` (the caravan, its variants and their options by name, `MIRA_NELL_AND_PIM`,
`COME_TO_THE_GATE`, `toDo`, `YOU`, `companion`), `fixtures/HouseRules.kt` (`HouseRules`, `Agreed`, the pace and the
omens), `fixtures/WatchedDice.kt`, `start/SeedTest.kt`, `start/OpeningTest.kt`, `start/OpeningStackTest.kt`,
`start/OpeningWorldTest.kt`, `start/OpeningPartyTest.kt`, `start/OpeningSettingsTest.kt`. Changed:
`fixtures/Crossing.kt` (the crossing is an `Adventure<Nothing, Nothing, Nothing, Nothing>`; `slug` and `sceneId`
internal), `fixtures/WatchedSystem.kt` (remembers the rolls of each setup), and every `Game(system)` in the fold's
tests is `Game(system, crossing)`.

## Slice 18

What slice 18 (settling) reshaped or added. Apply it after everything above.

### Changed in main code

| Was | Is |
|---|---|
| `run.state.RunEvent.DiceRolled(dice)`, a class | `DiceRolled(rolls: List<Dice.Roll>, dice: RngState)`, a data class with a private constructor; its companion's `invoke` copies the rolls; refuses no rolls |
| `RunEvent.RunStarted`, `RunEvent.FramePushed`, `Happened.OfRun`, `Happened.OfStory`, `Happened.OfSystem`, classes compared by identity | data classes |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `settle(run, start, startEvents)` (`engine/run/turn.ts`) | `fun Game<…>.settle(state: GameState<S, F, R, E>, events: List<Happened<S, F, R, E, V>>): Turn<S, F, R, E, V>` (`run.turn`, an extension) |
| `StepResult { state, events, pending }` | `run.turn.Turn<S, F, R, E, V>(state, events, pending: Pending<F, R>?)`, its constructor internal; copies its events |
| `pending: Decision \| null`, any decision | `run.turn.Pending<F, R>` (sealed): `OfStory(decision: Decision<StoryFrame.ResolveChoice, Resume<…>>)`, `OfSystem(decision: Decision<F, R>)`, data classes |
| `handle(popFrame, work)` | the private `worked(dice, result)`: popped, `DiceRolled` when it rolled, the system's occurrences, the story's events, the director when told of a `GmOpportunity`, then `made.next` and the story's frames pushed last first |
| `systemContext(dice, current, ask)` handed to a story effect, `resolveCheck`, `startEncounter`, a predicate | `run.turn.SystemRules<S, C, N, F, E, P, V, R>(system, state, dice)`, internal, a `story.scene.Rules<E, P, C, N, SystemResult<V, F, R>>`; a check's `made` is `SystemResult(result.events, result.next)` |
| `waitingDecision(run, state)` in the loop | inside `settle`: a `Stacked.Waiting` on top stops the run on its decision; with a story frame or nothing on top, `system.nextDecision(state)` is asked first and any decision it gives stops the run (the policy is slice 20) |
| `storyDecision(run, state)` `{ kind: "ended", reason }` | `StoryDecision.Ending` or `DeadEnd` recorded as `StoryEvent.AdventureEnded(EndReason.Ending or DeadEnd)` |
| `MAX_WORK_PER_STEP = 10_000` and its message | `WORK_LIMIT` (private), the same message, thrown as an `IllegalStateException` |
| `opensDirector`: any produced event of kind `gmOpportunity` | `made.events` holding `Occurrence.Told(NarrativeEvent.GmOpportunity)`; the director is pushed under all that comes next |

### Test sources

New in `domain/run`: `fixtures/Story.kt` (effects, frames and story events by slug: `setFlag`, `goto`, `adjust`,
`advance`, `adjustAttitude`, `reveal`, `startEncounter`, `gainLuck`, `effects`, `toDo(vararg)`, `afterEncounter`,
`DIRECTOR`, `flagSet` and the rest), `fixtures/Trace.kt` (`popped`, `rolled`, `pushed`, `story`, `system`),
`fixtures/Fights.kt` (`foes`, `cost`), `fixtures/Croupier.kt` (the croupier, a scripted rule system: `Tally`, `Marked`,
`Call`, `CroupierFrame`, `Raise`, `cashIn`, and the records `Applied`, `Resolved`, `Started`, `Asked`),
`fixtures/Casino.kt` (the casino, `GOBLIN`), `fixtures/GoblinAmbush.kt` and `fixtures/HauntedHouse.kt` (the two d6
fixture adventures, by hand), `fixtures/Answering.kt` (`started`, `answered`, `answering`: a test driver that pushes
the answered decision's frame and settles), `fixtures/Shown.kt` (a pending decision as a line), and the tests
`turn/SettleOpeningTest.kt`, `turn/SettleGoblinAmbushTest.kt`, `turn/SettleHauntedHouseTest.kt`,
`turn/SystemRulesTest.kt`, `turn/SettleOrderTest.kt`, `turn/SettleSystemDecisionTest.kt`, `turn/SettleStopsTest.kt`,
`turn/TurnTest.kt`, `turn/PendingTest.kt`, `state/RunEventEqualityTest.kt`, `state/HappenedEqualityTest.kt`. Changed:
`fixtures/Caravan.kt` (the riders and their beat, behind `riders`; its effects from `Story.kt`),
`fixtures/WatchedSystem.kt` (counts the decisions it is asked for), `state/GameRunEventsTest.kt` (`DiceRolled` with a
roll).

## Slice 19

What slice 19 (answering; start) added. Apply it after everything above. No main code of slice 18 changed.

### New in main code

| TypeScript | Kotlin |
|---|---|
| `Input` (`engine/kernel/events.ts`): `{ kind: "start", settings? }`, `{ kind: "answer", decisionId, optionId }` | `run.turn.Input` (sealed): `Start(settings: Map<SystemSetting.Id, Option.Id>)`, a data class whose companion's `invoke` copies the map; `Answer(decision: String, option: Option.Id)`, a data class refusing a blank decision id |
| `pendingDecision(run, state)` | `fun Game<…>.pending(state: GameState<S, F, R, E>): Pending<F, R>?` (`run.turn`, an extension) |
| `waitingDecision(run, state)` in `pendingDecision` | inside `pending`: a `Stacked.Waiting` on top is the decision; a `Stacked.System` on top is none; a `Stacked.Story` or nothing on top asks `system.nextDecision(state)` |
| `storyDecision(run, state)` in `pendingDecision` | `adventure.offer(state.story, SystemRules(system, state.system, SeededDice(state.dice)))`: `Asked` is `Pending.OfStory`, `Ending` and `DeadEnd` none |
| `step(run, state, input)` | `fun Game<…>.step(state: GameState<S, F, R, E>, answer: Input.Answer): Step<S, F, R, E, V>` (`run.turn`, an extension) |
| `StepOutcome`: `{ ok: true, …StepResult }`, `{ ok: false, error }` | `run.turn.Step<S, F, R, E, V>` (sealed): `Taken(turn: Turn<S, F, R, E, V>)`; `Refused` (sealed): `NothingWaiting`, a data object; `AnotherWaiting(waiting: String, answered: String)`, `NotOffered(option: Option.Id)`, data classes |
| `"No decision is waiting"` | `Step.Refused.NothingWaiting` |
| `` `Expected an answer to ${decision.id}, not ${input.decisionId}` `` | `Step.Refused.AnotherWaiting(waiting = decision.id, answered = input.decisionId)` |
| `` `Unknown option "${input.optionId}"` `` | `Step.Refused.NotOffered(option)` |
| `answerEvents(state, decision, optionId)` | inside `step`: `FramePopped` when a `Stacked.Waiting` is on top, then `FramePushed` of `Stacked.Story(decision.answered(option))` for the scene's decision or `Stacked.System(decision.answered(option))` for the system's |
| `startRun(run, seed, settings)`, the opening and its settle | `fun Game<…>.start(seed: Seed, start: Input.Start): Turn<S, F, R, E, V>` (`run.turn`, an extension): `settle(opening.state, [RunStarted])` |
| `typedAnswer` | not ported (S8) |
| `wouldEnd` | not ported (milestone B, with the smart bot) |

### Test sources

New in `domain/run`: `fixtures/Choices.kt` (`resolveChoice(scene, answer)`: the frame a one-scene adventure's own
decision gives for the answer, since only a scene's decision makes a `ResolveChoice`), the tests `turn/WaitingTest.kt`,
`turn/StepTest.kt`, `turn/StepRefusedTest.kt`, `turn/StepRefusedEqualityTest.kt`, `turn/StartTest.kt`,
`turn/InputTest.kt`. Changed: `fixtures/Answering.kt` (`started` calls `start`, `answered` calls `step` and fails on
a refusal; `answerTo`, `decisionId`), `fixtures/Croupier.kt` (`decided`: the marks it was asked for a decision of its
own with), `fixtures/Casino.kt` (`aRunInTheCasino`, `inTheCasino`), and the answered traces of every settle test gain
the answer's own events first.

## Slice 20

What slice 20 (the system's own turns: the policy, the party's defeat) added or changed. Apply it after everything
above.

### New in main code

| TypeScript | Kotlin |
|---|---|
| the policy branch of `settle`: `waiting.actor !== PLAYER_ACTOR`, then `handle(false, …)` over `decidePolicy` and `answerEvents` | the internal `fun Game<…>.byPolicy(decision: Decision<F, R>, state: GameState<S, F, R, E>, dice: SeededDice): List<Happened<S, F, R, E, V>>?` (`run.turn`, `Policy.kt`): none for a decision whose actor is `ActorId.PLAYER`; otherwise `DiceRolled` when the policy rolled, `FramePopped` when a `Stacked.Waiting` is on top, then `FramePushed(Stacked.System(decision.answered(answer)))` |
| `` `Policy chose unknown option "${answer}" for ${waiting.id}` `` | the same words, thrown as an `IllegalStateException` before the decision is answered |
| `produced.some((item) => item.kind === "partyDefeated")` and its `{ kind: "adventureEnded", reason: "defeat" }` | in `worked`: `made.events` holding `Occurrence.Told(NarrativeEvent.PartyDefeated)`, then `StoryEvent.AdventureEnded(EndReason.Defeat)` last of the piece, after its pushes |
| `waiting.policy` (a player's decision answered by the policy) | not ported (S7, Later) |

### Changed in main code

| Was | Is |
|---|---|
| `settle`: any decision waiting on top or from `nextDecision` stops the run | only the player's; another actor's is answered by `byPolicy` in a piece of work of its own |
| `settle`'s `worked` | also ends the adventure in defeat when the system told `PartyDefeated` |
| `takenOff`, `pushed` (`Stepping.kt`), `rolled` (`Settle.kt`), private | internal, shared with `byPolicy` |

### Changed in main code by slice 19's validator round

| Was | Is |
|---|---|
| `Step.Refused.AnotherWaiting(waiting, answered)`, built from any two strings | refuses a blank `waiting`, a blank `answered`, and the two equal |

### Test sources

New in `domain/run`: `fixtures/Skirmish.kt` (the skirmish, a turn-based rule system: `Bout`, `Fought`, `Move`, `Cue`,
`turnOf`, `reactionOf`, `MONSTER`, `ACT`, `WAIT`, `BLOCK`, `TAKE`, and `Policed`, what its policy was handed),
`fixtures/Arena.kt` (`anArena`, `anArenaFight`, `aRunInTheArena`), and the tests `turn/PolicyTest.kt`,
`turn/PolicyNothingStackedTest.kt`, `turn/PolicyRefusedTest.kt`, `turn/PartyDefeatedTest.kt`,
`turn/PartyDefeatedCasinoTest.kt`; by slice 19's validator round, `turn/StepNearMissTest.kt` and
`turn/AnotherWaitingTest.kt`, and `turn/InputTest.kt`'s `an answer naming no decision cannot be made` (renamed).

### Test sources changed by slice 20's validator round

`fixtures/Skirmish.kt`: `Bout.companions` (drawn from `RunSetup.party`), a companion's turn policy that rolls;
`fixtures/Arena.kt`: `anArena(onDefeat, party)` with the player alone unless given, `anArenaFightWithACompanion`; new
`turn/PolicyCompanionTest.kt`; `StepNearMissTest`'s tables gain an expected column; two tests renamed (section 27).

## Slice 21

What slice 21 (the log, its fold, replay, what a save holds, resume) added. Apply it after everything above. No main
code of slices 16 to 20 changed.

### New in main code

| TypeScript | Kotlin |
|---|---|
| `LogEntry` (`engine/run/save.ts`): `{ input, events }` | `run.log.LogEntry<S, F, R, E, V>(input: Input, events: List<Happened<S, F, R, E, V>>)`, a data class whose companion's `invoke` copies the events |
| `SaveFile` (`formatVersion`, `system: { id, version }`, `plugins`, `adventure`, `seed`, `log`) and `createSave` | `run.log.Save<S, F, R, E, V>(header: Save.Header, log: List<LogEntry<…>>)`, a data class whose `invoke` copies the log; `Save.Header(system: PluginId, adventure: PluginId, seed: Seed)`. The format version, the system's version and the plugins' hashes are not in the domain (28 or Later) |
| `foldEvents(run, log)` | `fun Game<…>.fold(log: List<LogEntry<S, F, R, E, V>>): GameState<S, F, R, E>?` (`run.log`, an extension): none when the first event is not `RunStarted` |
| `replayInputs(run, seed, inputs)`, `ReplayResult` | `fun Game<…>.replay(seed: Seed, inputs: List<Input>): Replayed<S, F, R, E, V>`; `run.log.Replayed(state, log)`, a data class whose `invoke` copies the log |
| `"A replay must begin with start"`, `"A run can only start once"`, a refused step's `outcome.error` | the same words, thrown as `IllegalArgumentException`s; a `Step.Refused` is said as the old engine says it |
| `loadSave(text, registry, run)`'s system check and `checkLog`, `LoadedSave` | `fun Game<…>.resume(save: Save<…>): Resumption<S, F, R, E>`; `run.log.Resumption` (sealed): `Resumed(state)`, `Refused(findings)`, a data class refusing no findings and copying them |
| `` `This save uses the "${save.system.id}" system, not "${run.system.id}"` `` | `Resumption.Finding.AnotherSystem(saved: PluginId, playing: PluginId)`, refusing the two equal |
| `"The save has no run start"` | `Resumption.Finding.NoRunStart` |
| `"The save starts its run more than once"` | `Resumption.Finding.StartedTwice` |
| (none) | `Resumption.Finding.Unsettled`: the log leaves the run where settling it would still do something |
| `checkFrame`, `checkResume`, `checkResumable`, the schema checks, `"The save is damaged"`, plugin hashes and warnings, `migrate` | not ported: no JSON in the domain (0.1, 28), and a load never asks the rules to read a frame |

### Test sources

New in `domain/run`: `fixtures/Logged.kt` (`NOTHING_CHOSEN`, `turnsOf`, `logOf`, `D6`, `aSaveOf`, `taken`,
`playedOn`), `fixtures/Archivist.kt` (a d6 system that only folds, and fails a test asked anything else), and the
tests `log/FoldTest.kt`, `log/ResumeTest.kt`, `log/ResumeRefusedTest.kt`, `log/ResumeUnsettledTest.kt`,
`log/ResumePlayOnTest.kt`, `log/ResumeDefeatTest.kt`, `log/ReplayTest.kt`, `log/ReplayRefusedTest.kt`,
`log/LogEntryTest.kt`, `log/SaveTest.kt`, `log/ReplayedTest.kt`, `log/ResumptionTest.kt`.

## Slice 21, validator round

| Before | After |
|---|---|
| `Save.Header(system: PluginId, adventure: PluginId, seed: Seed)` | `Save.Header(system: PluginId)`: the adventure and the seed come back with their readers (23, 30) |
| `resume`'s settled check, `settle(state, emptyList())` recording nothing | a private `settled(state)`: ended, or a decision for the player waiting as `pending` reads it; nothing stacked and no scene is not settled |
| `aSaveOf(log, system, adventure, seed)` (test fixture) | `aSaveOf(log, system)` |

## Slice 22

What slice 22 (the application's playing) added. Apply it after everything above.

### Gradle modules

| Old | Kotlin |
|---|---|
| (none) | `:application` (`kotlin/application`), `api` on `:domain:run` |

### Changed in main code

| Before | After |
|---|---|
| `Adventure.scene(id)`, internal | public: `domain/run` reads a scene's text through it |
| `replay`'s private `Step.Refused.said()` | `Step.Refused.said: String`, a member of each refusal (`run.turn`) |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `Game` (`engine/shell/session.ts`), the session a driver plays | `application.play.Table` (`start(seed, settings): Session`) and `Session` (`seed`, `inputs`, `pending`, `ended`, `scene`, `told`, `answer`, `replayed`); `BoundTable<S, C, N, F, E, P, V, R>(game)`, and its internal `BoundSession` |
| `game.answer(optionId)` and its thrown errors | `Session.answer(option: Option.Id): Answered`, `Answered.Next(session)` or `Answered.Refused(reason: Step.Refused)`; the use case `AnswerDecision` |
| `replayInputs` as the bot calls it | `Session.replayed()`; the use case `ReplayRun` |
| `game.listAdventures()` (by title) | `application.content.ListAdventures(content)()` (by id) |
| `game.start(adventure, seed, settings)` and `openFresh` | `application.content.StartRun(content, seeds)(adventure, settings): Started`, `Started.Playing(session)` or `Started.Refused(issues)` |
| `scanPlugins`, `loadRun` behind the session | the port `application.content.ContentSource` (`adventures()`, `open(adventure): Opened`, `Opened.Ready(table)` or `Opened.Refused(issues)`) |
| the driver's seed (`randomUUID().slice(0, 8)` or given) | the port `application.play.SeedSource` (`next(): Seed`) |
| `sceneText(run, state, scene)` (`engine/story/runtime.ts`) for the scene the run is in | `fun Game<…>.sceneText(state): String?` (`run.turn`) |
| `narrate`'s scene lines (`session.ts`) | `fun Game<…>.told(before: GameState?, events): List<String>` (`run.log`) |

### Test sources

New in `application`: `fixtures/Lighthouse.kt`, `fixtures/Parlour.kt`, `fixtures/HouseRules.kt`,
`fixtures/GoblinAmbush.kt`, `fixtures/HauntedHouse.kt`, `fixtures/Story.kt`, `fixtures/Shown.kt`,
`fixtures/Screen.kt`, `fixtures/Playing.kt`, the fakes `fixtures/Shelf.kt` and `fixtures/FixedSeeds.kt`, and the tests
`content/ListAdventuresTest.kt`, `content/StartRunTest.kt`, `content/RefusedTest.kt`, `play/SessionStartTest.kt`,
`play/SessionAnswerTest.kt`, `play/SessionToldTest.kt`, `play/SessionRefusedTest.kt`, `play/ReplayRunTest.kt`,
`play/SessionEqualityTest.kt`.

## Slice 23

What slice 23 (the application's saves) added. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `Save.Header(system)` | `Save.Header(system, adventure, seed)` (`run.log`) |
| `BoundTable(game)` | `BoundTable(adventure: PluginId, game, saves: SaveFormat<S, F, R, E, V>)`, which also implements `Table.load` |
| `BoundSession(game, seed, log, state, waiting, told)` | `BoundSession(table, seed, log, state, waiting, told)`: a session holds its table, which holds the game |
| `Session` (`seed`, `inputs`, `pending`, `ended`, `scene`, `told`, `answer`, `replayed`) | gains `adventure: PluginId` and `saved(): SavedText` |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `createSave(registry, adventure, seed, log)` (`engine/run/save.ts`) | `fun Game<…>.save(adventure, seed, log): Save` (`run.log`) |
| `JSON.stringify(save)` and `loadSave`'s parsing, behind the session | the port `application.play.SaveFormat<S, F, R, E, V>` (`write(save): SavedText`, `read(text): Save?`), held by the `BoundTable`; the text is `application.play.SavedText` |
| `loadSave(text, registry, run)` with the session's opening of the save's adventure | `Table.load(text): Loaded`, `Loaded.Playing(session)` or `Loaded.Refused(findings)`, each a `Loaded.Finding`: `Unreadable`, `AnotherAdventure(saved, playing)`, `Unresumable(Resumption.Finding)` |
| the save's path, `saves/<adventure>-<name>.json` | `application.save.SaveName(adventure, name)` |
| `Storage.read`, `replaceAtomically` (`engine/kernel/storage.ts`) for saves | the port `application.save.SaveStore` (`write(name, text)`, `read(name): SavedText?`) |
| `game.save(name)` | `application.save.SaveRun(saves)(session, name)` |
| `game.load(path)` and "There is no save …" | `application.save.LoadRun(content, saves)(name): Restored`: `Playing(session)`, `NoSuchSave`, `Unplayable(issues)` or `Refused(findings)` |

### Test sources

New in `domain/run`: `log/SavingTest.kt`; `fixtures/Logged.kt` gains `THE_HOUSE`, and `aSaveOf` an adventure and a
seed. New in `application`: the fakes `fixtures/KeptSaves.kt` (a `SaveFormat`) and `fixtures/SaveChest.kt` (a
`SaveStore`), `fixtures/Saving.kt` (`Keeping`, `Restored.session`, `refusal`, `unplayable`), and the tests
`save/SaveRunTest.kt`, `save/LoadRunTest.kt`, `save/LoadRunPlayOnTest.kt`, `save/LoadRunRefusedTest.kt`,
`save/RestoredTest.kt`, `save/SaveNameTest.kt`, `play/LoadedTest.kt`, `play/SavedTextTest.kt`.

Slice 23's validator round added `Resumption.Finding.Damaged` (`run.log`): the old engine's "The save is damaged",
given by `Game.resume` for a log the rules or the adventure refuse to take up. New in `domain/run`'s tests:
`log/ResumeDamagedTest.kt`; in `application`'s: `save/LoadRunSeedTest.kt`.

## Slice 24

What slice 24 (the first adapter: plugin manifests read from YAML, and the scan of plugin roots) added. Apply it after
everything above.

### Changed in main code

| Before | After |
|---|---|
| `class Issue(plugin, file, message)` (`kernel.content`) | `data class Issue(…)`: the scan's issues are compared as lists |

### New in main code

New module `adapters/content-yaml`, package `com.yonatankarp.reroll.yaml.plugin`.

| TypeScript | Kotlin |
|---|---|
| `scanPlugins(storage, roots)` (`engine/run/loader.ts`) over a `Storage` | `fun scanPlugins(storage: Path, roots: List<String>): Catalog` (JVM): files are named relative to `storage` |
| `Catalog { plugins, issues }` | `Catalog`: `installed` (every manifest read, a later copy of an id too, in scan order: what `Selection.of` takes), `adventures` (the ids whose first copy is in `adventures/`), `findings` |
| the scan's issues, each `{ plugin, file, message }` | `Catalog.Finding`, sealed, each with its `issue: Issue`: `Symlink`, `StrayFile`, `FileTypeNotAllowed`, `NoManifest`, `Unreadable(reason)`, `Malformed(flaw)`, `IdNotFolder(id)`, `KindNotFolder(kind, folder)`, `InstalledTwice(alsoAt)` |
| `KIND_FOLDERS` | `enum KindFolder(word, kind)`: `Rules`, `Adventures`; `worlds/` is not scanned (Later) |
| a manifest's `kind` | `enum Kind(word)`: `Rules`, `Adventure`, `World` (read only to be refused: no folder holds one) |
| `PluginManifestSchema.safeParse` and `zodIssues` | internal `ManifestRead.of(yaml)`: `Written(kind, manifest)`, `World(id)` or `Refused(flaws)`, each a `Flaw(at, problem)` |
| zod's issue messages for a manifest | `Problem`, sealed: `WrongShape(expected, received)` over `enum Shape`, `NotPluginId`, `NotVersion`, `NotCaretRange`, `NotSystemRequirement`, `NotDistribution`, `NoSuchKind`, `UnknownKeys(keys)` |
| `parse` of the `yaml` package | internal `YamlDocument.of(text)`: `Read(yaml)` or `Unreadable(reason)`, over the internal tree `Yaml` (`Mapping`, `Sequence`, `Text`, `Number`, `TrueOrFalse`, `Nothing`) |

### Test sources

New in `adapters/content-yaml`: `commonTest`: `Manifests.kt` (`TOME`, `tomeWith`, `tomeWithout`, `manifestOf`,
`flawsOf`, `keptOf`), `ManifestShapeTest.kt`, `ManifestPatternTest.kt`, `ManifestKindTest.kt`, `ManifestKeysTest.kt`,
`ManifestKeptTest.kt`, `ManifestVersionTest.kt`, `YamlDocumentTest.kt`; `jvmTest`: `Storage.kt` (`aStorage`, a folder
of roots written for one test; `Catalog.issues()`, `installedSeen()`), `MainAndExtra.kt`, `ScanOrderTest.kt`,
`ScanSelectionTest.kt`, `ScanFilesTest.kt`, `ScanManifestTest.kt`, `ScanCopiesTest.kt`, `ShippedPluginsTest.kt`.

## Slice 25

What slice 25 (content entries read from a plugin's content folders through the system's seam) added. Apply it after
everything above.

### Changed in main code

| Before | After |
|---|---|
| internal `Yaml` (`yaml.plugin`) | public `sealed interface Yaml`: a rule system's decoder reads an item of a content file from it. `Mapping` and `Sequence` have internal constructors, so only the YAML reader makes one |
| `Problem` (zod's messages for a manifest) | of any value of a plugin's file; gains `NotContentId` ("must look like plugin:kind/name") |
| `Catalog(met: List<Pair<KindFolder, PluginManifest>>, findings)` | `Catalog(met: List<Catalog.Plugin>, findings)`; internal `Catalog.plugin(id)`: the first copy met, as the old catalog's `plugins.get(id)` |
| the old `PluginRecord { manifest, root, files }` | internal `Catalog.Plugin(folder, root, manifest, files)`: the files named from the plugin's folder, in the order listed |
| private `fileText`, `FileText`, `extensionOf` in `PluginScan.kt` | internal, read by the content reader too |
| `SystemDefinition.contentKinds`, a `shortcut` comment saying it moves out with the content adapter | kept, its comment says what it is; the content adapter is its first reader |

### New in main code

Package `com.yonatankarp.reroll.yaml.content` in `adapters/content-yaml`.

| TypeScript | Kotlin |
|---|---|
| `ContentKind.parse(raw)` (`contentKind({ idPrefix, schema, references })`), one per content folder | `interface SystemFiles<out T : ContentEntry> { fun entry(folder: String, item: Yaml): SystemFiles.Decoded<T> }`: the system's one decoder; which folders and which kind of id each holds stays `SystemDefinition.contentKinds` |
| `Parsed<T>`: `{ ok: true, entry, references }` or `{ ok: false, error }` | `SystemFiles.Decoded`: `Entry(entry)` (the references are the entry's own, `ContentEntry.references`) or `Refused(flaws)`, never empty, each a `Flaw` relative to the item |
| the content half of `loadRun` (`parseContentFile`, `addEntry`, the issues of the replace and reference checks) | `fun <T : ContentEntry> readContent(storage: Path, catalog: Catalog, selected: Selection.Selected, files: SystemFiles<T>): Content<T>` (JVM) |
| `LoadResult` for content: `{ ok: true, registry }` or `{ ok: false, issues }` | `Content`: `Read(library: Library<T>)` or `Refused(issues: List<Issue>)` |
| the issues of reading a content file | internal `Told.Found`: `UnknownFolder`, `NotYaml`, `Unreadable(reason)`, `NotAList`, `Malformed(item, flaw)`, `KindNotFolder(entry, kind)` (the folder's half of "must start with"); an entry handed on is `Told.Handed`. Slice 27's validator round adds the twin issues `PlaysAsUnknown`, `PlaysAsUnrequired`, `PlaysAsAnotherKind`, and `Told.Handed.written`, the item it was read from |
| `zodIssues(plugin, path, error, String(index))` | `Told.Malformed`: the item's place before the flaw's, `2.links.1` |
| each issue of the library check, in the entry's file | internal `issuesOf(told, found)`: each `Library.Finding` in the old words, `NotOwn` and `DeclaredTwice` at the declaration they are of |

### Test sources

New in `adapters/content-yaml`: `commonTest`: `content/DecodedTest.kt`, `content/ToldTest.kt`; `jvmTest`:
`content/Card.kt` (an entry of the test system), `content/CardFiles.kt` (its `SystemFiles`, which records each item
it is handed), `content/Coins.kt` (`coins`, the test system's definition with `cards/` and `tokens/`; `coinsPlugin`,
`story`, `content`, `Content.issues()`, `Content.plays(ids)`), `content/ContentOrderTest.kt`,
`content/ContentDeclaringTest.kt`, `content/ContentFilesTest.kt`, `content/ContentFindingsTest.kt`. `Storage.plugin`
(`plugin/Storage.kt`) takes the system a plugin is written for, `d6` by default.

## Slice 25, validator round

| Before | After |
|---|---|
| `data object Yaml.TrueOrFalse` | `data class Yaml.TrueOrFalse(value: Boolean)`: a decoder reads true and false apart |
| `require` that `Catalog.Finding.InstalledTwice` is not in its own folder | gone: a root given twice holds its own copies |
| `scanPlugins` reads each root as written | a root is the folder its path leads to (`y/`, `./y`, `z/../y` are `y`); a root or kind folder that is a file holds no plugin |
| `Content.Refused(issues)` | keeps a copy, never empty |

## Slice 26a

What slice 26a (an adventure's story files read into its parts and put together, and every issue of an adventure
plugin) added. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `SystemFiles.Decoded<out T : ContentEntry>`: `Entry(entry)`, `Refused(flaws)` (`yaml.content`) | top-level `Decoded<out T>` (`yaml.plugin`): `Read(value)`, `Refused(flaws)`; a system decodes its entries and its adventure parts with it |
| `Problem` | gains `stops` (whether a value is no value of its kind at all, which a choice between readings passes over) and the words of the story's schema: `Missing`, `NotRecord`, `NotWhole`, `AboveWhole`, `BelowWhole`, `TooSmall`, `NotPositive`, `TooBig`, `Blank`, `TooShort`, `TooFew`, `NotSlug`, `ChoicePlace`, `OutsideAssets`, `DotSegments`, `NeedsBound`, `FewerCompanions`, `InvalidInput`, `InvalidKey`; `NotDistribution` is `NotOneOf(options)`, `NoSuchKind` names its kinds |
| private `mapping()`, `sequence()`, `text()` in `ManifestReader.kt` | internal extensions of `Yaml` beside it, with `number()` and `trueOrFalse()` |
| `readContent(storage, catalog, selected, files): Content<T>` | `readContent(storage, catalog, selected, files, story: StoryFiles<E, P, C, N>): Content<T, E, P, C, N>`: reads each adventure plugin's story files where they are listed, tells a YAML file of a plugin's own folder that is no story file "unknown file", puts each adventure together after its plugin's files, and hands what each adventure names to `Library.of` as `named`, keyed by its plugin |
| `Content.Read(library)` | `Content.Read(library, adventures)`: the adventure of each adventure plugin, by id |
| `Told.Found` | gains `UnknownFile` and `InStory(finding)` |
| `AdventureResult.Refused(findings)` (`story.adventure`) | `Refused(findings, references)`: what the parts name all the same, so a run tells what else is wrong in the same go |

### New in main code

Package `com.yonatankarp.reroll.yaml.adventure` in `adapters/content-yaml`; the module's `api` gains `domain/story`.

| TypeScript | Kotlin |
|---|---|
| `GameSystem.storyEffects[name].schema`, `storyPredicates[name].schema`, `checkSchema`, `encounters.parse` | `interface StoryFiles<out E, out P, out C, out N>`: `effect(name, args): Decoded<E>?`, `predicate(name, args): Decoded<P>?` (null: no such name), `check(check): Decoded<C>`, `encounter(encounter: Yaml.Mapping): Decoded<N>` (the item without the story's three keys) |
| `STORY_FILES`, `StoryFile` | internal `enum StoryFile(word)` |
| `validateAdventure` (`engine/story/adventure.ts`) | internal `readAdventure(documents, files, system, story): StoryRead` |
| `AdventureResult { adventure, issues, contentReferences }` | internal `StoryRead`: `Built(adventure)` or `Refused(findings, references)`, each `StoryRead.Finding` with its `StoryFile` and the old words |
| zod's `safeParse` of `AdventureInfoSchema`, `SceneSchema`, `NpcSchema`, `FactionSchema`, `SecretSchema`, `VariantSchema`, `BeatSchema`, `EncounterOutcomesSchema`, `StoryEffectSchema`, `ConditionSchema` | internal `Read` (scalars, lists, records, `either` for a union, `ofKind` for a discriminated union), `Fields` (a strict object), `Got` (a value or its flaws); the drafts `EffectDraft`, `ConditionDraft`, `ChoiceDraft`, `SceneDraft` (with the scene's `art`; its `title` and `ambience`, an `Ambience`, were kept for the screen until slice 26a's validator round), `FactionDraft`, `VariantDraft`, `BeatDraft`, `EncounterDraft`, `Info` (its `title` and `blurb` kept until the same round), and `Cast` (NPCs, secrets); `StoryDrafts.of(documents, encounter)` |
| the checks of `validateAdventure` past the schemas | `Adventure.of`, through internal `Assembly`: the system's parts asked once each, and what cannot be built as written standing in for itself (`ScenePart`, `ChoicePart`, `Unchecked`) |

### Test sources

New in `adapters/content-yaml`: `commonTest`: `plugin/DecodedTest.kt` (moved from `content/`), `adventure/GotTest.kt`,
`adventure/StoryReadTest.kt`; `jvmTest`: `adventure/D6Story.kt` (d6's `StoryFiles`, which records each part it is
asked for), `adventure/D6Entries.kt` (d6's foes and tricks, as far as the packs need), `adventure/Adventures.kt`
(`A`, `anAdventure`, `anAdventureWith`, `d6Plugin`, `Storage.read`, `inAdventure`), `adventure/Standing.kt` (`Standing`,
a story's place by name; `Luck`, d6's rules as a condition asks them), `adventure/Rolls.kt`, and the tests
`SceneShapesTest`, `EffectAndConditionShapesTest`, `AdventureInfoTest`, `StoryItemsTest`, `StoryFilesTest`,
`NumbersTest`, `StoryFindingsTest`, `SystemPartsTest`, `AdventurePluginTest`, `ConditionsTest`, `OpeningTest`,
`ShippedAdventuresTest`, `ShippedStoriesTest`, `DifferencesTest`. `content/Coins.kt`'s `content` reads with `D6Story`.
`story`'s `AdventureContentTest` gains `an adventure that does not hold together names the rule systems content all
the same`.

## Restructure by role

The application and the adapters split by role first, then by subdomain (`kotlin/CLAUDE.md`, rule 11), and the test
rule system moved under `fixtures/`. No behaviour changed: the same 960 tests by module, class and name, before and
after. A branch cut before it is brought up to date by replacing the left column with the right one, in this order:
modules, packages, then each type's import.

### Gradle modules and folders

| Old | New |
|---|---|
| `:adapters:content-yaml` (`kotlin/adapters/content-yaml`) | `:adapters:output:content-yaml` (`kotlin/adapters/output/content-yaml`) |
| `:testing:system-d6` (`kotlin/testing/system-d6`) | `:fixtures:system-d6` (`kotlin/fixtures/system-d6`) |
| `kotlin/testing/blackbox` | unchanged: data, no module |
| `docs/classes/adapters/content-yaml/*.md` | `docs/classes/adapters/output/content-yaml/*.md` |
| `docs/classes/testing/system-d6/testing.d6.md` | `docs/classes/fixtures/system-d6/fixtures.d6.md` |
| `docs/classes/application/application.{content,play,save}.md` | `docs/classes/application/application.{port.input.content,port.input.play,port.input.save,port.output,usecase}.md` |

Driving adapters go under `adapters/input/`, driven ones under `adapters/output/`. None is named `in` or `out`, since
`in` is a Kotlin keyword.

### Packages

| Old | New |
|---|---|
| `com.yonatankarp.reroll.testing.d6` | `com.yonatankarp.reroll.fixtures.d6` (every type unchanged) |
| `com.yonatankarp.reroll.application.content` | split into `application.port.input.content` and `application.port.output` |
| `com.yonatankarp.reroll.application.play` | split into `application.port.input.play`, `application.port.output` and `application.usecase` |
| `com.yonatankarp.reroll.application.save` | split into `application.port.input.save` and `application.port.output` |
| `com.yonatankarp.reroll.yaml.*` | unchanged |

### Every application type

The six use cases became interfaces of the same name in `port.input`. Each is implemented in `usecase` by a class (or,
where it holds nothing, an object) named for it with `Service` after it. Code that built a use case, `StartRun(content, seeds)`,
now builds its implementation, `StartRunService(content, seeds)`; code that called `AnswerDecision(session, option)`
or `ReplayRun(session)` now calls `AnswerDecisionService(…)` or `ReplayRunService(…)`.

| Old (`com.yonatankarp.reroll.application.…`) | New (`com.yonatankarp.reroll.application.…`) |
|---|---|
| `content.ListAdventures` (class) | `port.input.content.ListAdventures` (interface); `usecase.ListAdventuresService` (class) |
| `content.StartRun` (class) | `port.input.content.StartRun` (interface); `usecase.StartRunService` (class) |
| `content.Started` | `port.input.content.Started` |
| `content.ContentSource` | `port.output.ContentSource` |
| `content.Opened` | `port.output.Opened` |
| `play.AnswerDecision` (object) | `port.input.play.AnswerDecision` (interface); `usecase.AnswerDecisionService` (object) |
| `play.ReplayRun` (object) | `port.input.play.ReplayRun` (interface); `usecase.ReplayRunService` (object) |
| `play.Session` | `port.input.play.Session` |
| `play.Answered` | `port.input.play.Answered` |
| `play.Table` | `port.input.play.Table` |
| `play.Loaded` | `port.input.play.Loaded` |
| `play.SavedText` | `port.input.play.SavedText` |
| `play.SeedSource` | `port.output.SeedSource` |
| `play.SaveFormat` | `port.output.SaveFormat` |
| `play.BoundTable` | `usecase.BoundTable` |
| `play.BoundSession` (internal) | `usecase.BoundSession` (internal) |
| `save.SaveRun` (class) | `port.input.save.SaveRun` (interface); `usecase.SaveRunService` (class) |
| `save.LoadRun` (class) | `port.input.save.LoadRun` (interface); `usecase.LoadRunService` (class) |
| `save.Restored` | `port.input.save.Restored` |
| `save.SaveName` | `port.input.save.SaveName` |
| `save.SaveStore` | `port.output.SaveStore` |

`Table`, `Loaded` and `SavedText` stay with `Session` in `port.input.play`: `Table.load` takes a `SavedText` and gives
`Loaded`, `Session.saved` gives a `SavedText`, and `port.output` (`Opened.Ready`'s table, `SaveStore`'s texts) reads
them. Were `SavedText` in `port.output`, `port.input.play` and `port.output` would read each other.

### Test sources

Every test class keeps its name; only package lines, imports and the use cases built (`…Service`) changed.

| Old (`application/src/commonTest/…/application/`) | New |
|---|---|
| `content/ListAdventuresTest.kt`, `content/StartRunTest.kt` | `usecase/` |
| `content/RefusedTest.kt` | `port/input/content/` |
| `play/ReplayRunTest.kt`, `play/SessionAnswerTest.kt`, `play/SessionEqualityTest.kt`, `play/SessionRefusedTest.kt`, `play/SessionStartTest.kt`, `play/SessionToldTest.kt` | `usecase/` |
| `play/LoadedTest.kt`, `play/SavedTextTest.kt` | `port/input/play/` |
| `save/LoadRunTest.kt`, `save/LoadRunPlayOnTest.kt`, `save/LoadRunRefusedTest.kt`, `save/LoadRunSeedTest.kt`, `save/SaveRunTest.kt` | `usecase/` |
| `save/RestoredTest.kt`, `save/SaveNameTest.kt` | `port/input/save/` |
| `fixtures/*` | unchanged |

## Slice 26b

What slice 26b (choosing a run's plugins, what a refused choice tells, and `ContentSource`) added. Apply it after
everything above.

### Changed in main code

| Before | After |
|---|---|
| `Selection.Selected.order` (`kernel.selection`) | `Selection.order`, on both outcomes: `Refused(order, findings)` names the plugins that load too |
| `scanPlugins(storage, roots)` | refuses a root outside the storage, or written from the top of the file system, with `IllegalArgumentException("path escapes storage root: <root>/rules")` |
| `adapters/output/content-yaml`'s `api` | gains `application` |

### New in main code

Package `com.yonatankarp.reroll.yaml.run` in `adapters/output/content-yaml`.

| TypeScript | Kotlin |
|---|---|
| `scanPlugins` and `loadRun` behind the session (`engine/shell/session.ts`'s `listAdventures`, `openFresh`, `loadFresh`), and `createRunContext`'s `Adventure "…" is not loaded` | `class YamlContentSource<T, E, P, C, N>(storage, roots, system: SystemDefinition, files: SystemFiles<T>, story: StoryFiles<E, P, C, N>, table: (PluginId, Adventure<E, P, C, N>) -> Table) : ContentSource` (JVM) |
| the issues `resolveOrder` and `resolveSystem` push, and `loadRun`'s selected plugins' scan issues | internal `Selection.Refused.issues(catalog)`, `Catalog.issuesOf(plugins)` (`ChoiceIssues.kt`) |

### Test sources

New in `adapters/output/content-yaml`'s `jvmTest`, package `yaml.run`: `LaidTable.kt` (a `Table` numbered as laid),
`Tables.kt` (the function from an adventure to its table, recording each adventure handed), `Sources.kt`
(`D6Source`, `Storage.source`, `Storage.manifest`, `Storage.story`, `D6Source.issuesOf`, `D6Source.tableOf`, `told`),
and the tests `RefusedChoiceTest`, `ChosenRunTest`, `OpenTablesTest`. `ScanRootsTest` gains two tests. In
`domain/kernel`: `SelectionRefusedOrderTest`.

## Slice 27

What slice 27 (d6 read from YAML) added. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `Problem.UnknownKeys` (`yaml.plugin`), a data class with an internal constructor | a public class of one key or more, its keys a copy of the list handed over; equal by its keys |
| `kotlin/settings.gradle.kts`'s note that the content adapter owes d6 its `Foe` and `Trick` | gone: settled |

### New in main code

| TypeScript | Kotlin |
|---|---|
| the d6 fixture's `FoeSchema` and `TrickSchema` (`tests/fixtures/system-d6/index.ts`), their entries and `references` | `sealed interface D6Entry : ContentEntry` with `D6Entry.Foe(id, replaces, trick)` and `D6Entry.Trick(id, replaces)` (`fixtures.d6`, `fixtures/system-d6`); a foe's name and menace, and an entry's `playsAs`, `reprint` and `library`, are read and checked, not kept |
| the d6 fixture's `contentKinds` schemas, `checkSchema`, `encounters.schema`, and the schemas of `d6:gainLuck` and `d6:hasLuck` | `object D6Files : SystemFiles<D6Entry>, StoryFiles<GainLuck, HasLuck, D6Check, D6Encounter>` (`fixtures.d6.yaml`, new module `fixtures/system-d6-files`), with its readers `Item` and `Values` (internal) |

### Test sources

New module `fixtures/system-d6-files`, `jvmTest`, package `fixtures.d6.yaml`: fixtures `Storages.kt` (`anAdventure`,
`anAdventureWith`, `items`, `inAdventure`), `Scenes.kt` (`gainingLuck`, `askingLuck`, `checking`, `fighting`),
`D6Shelf.kt` (`d6Adventures`, `shippedTable`, `contentOf`, `told`), `D6Tables.kt`, `NoSaves.kt`, `AskedLuck.kt`,
`Rolls.kt` (a copy of the adapter tests' own), `Screen.kt` and `Recorded.kt` (a black-box case read); tests
`FoesTest`, `TricksTest`, `EncountersTest`, `StoryPartsTest`, `PartsReadTest`, `DifferencesTest`, `ShippedPacksTest`,
`ShippedTablesTest`, `BlackBoxTest`. Moved from `adapters/output/content-yaml`'s `jvmTest`: `ShippedAdventuresTest`
(was `yaml.adventure`, now read through `D6Files`, its rule system's stand-in `Luck` now `AskedLuck`), and
`OpenTablesTest`'s `the adventures the d6 packs ship open each at its table` (now `ShippedTablesTest`). New in the
adapter's `commonTest`: `UnknownKeysTest`. In `fixtures/system-d6`, `D6ContentTest` gains a test of what a foe and a
trick name.

## Slice 26b, validator round

Made after slice 27.

| Before | After |
|---|---|
| `scanPlugins` checks each root as it scans it | checks every root first, and refuses the empty root too (`path escapes storage root: /rules`) |
| `PackageGraph` (`tools/architecture`) refuses cycles | also refuses a package of a module under `adapters/` that refers to `application.usecase` |

Test sources, `adapters/output/content-yaml`'s `jvmTest`, package `yaml.run`: `Sources.kt` gains `aTale` (from
`RefusedChoiceTest`) and `manifest`'s `version`; new `RefusedSystemsTest` (the ring and the systems, from
`RefusedChoiceTest`'s table).

## Slice 28

What slice 28 (the save format and the file store, with d6's JSON, slice 29 taken whole) added. Apply it after
everything above.

### Changed in main code

| Before | After |
|---|---|
| `StoryState`'s parts (`visits`, `flags`, `clocks`, `attitudes`, `resources`, `revealed`, `fired`), private | public, each read only; a factory `StoryState(scene, visits, …, ended)` builds one from its parts, each a copy, and refuses a visit count or a clock below 1 and a resource below 0 |
| `StoryFrame.ResolveChoice(scene, answer)`, an internal constructor | public: one read from a save says what was answered then |
| `Seed`, built only from text that is not empty | gains `Seed.parse(text)`, none for empty text, and `Seed.playDice` (internal), where a run started from it begins to roll |
| `Game.resume` | also refuses `Resumption.Finding.AnotherSeed` (the run starts at other play dice than the seed gives) and `AnsweredUnasked` (an answer names another decision than the one waiting); folds the log once, and only when nothing else is wrong |
| `SaveFormat.read(text): Save?` | `read(text): SaveFormat.Read`, `Saved(save)` or `Unreadable(flaw)` |
| `Loaded.Finding.Unreadable`, an object | `Loaded.Finding.Unreadable(flaw: SaveFlaw)` |
| `SavedText`'s text, private | `SavedText(text)`, public, so a format writes one and a store keeps it |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `loadSave`'s refusals (`engine/run/save.ts`): not JSON, an unknown format version, another system, `Invalid save file`, `Invalid event in save` | `sealed interface SaveFlaw` (`application.port.input.play`): `Garbled`, `NewerFormat(version)`, `UnknownFormat(version)`, `AnotherSystem(saved, reading)`, `Malformed(at)`, `UnknownKind(at, kind)`, each with `said` |
| `SaveFileSchema`, `createSave`, the JSON half of `loadSave` | `class JsonSaveFormat<S, F, R, E, V>(system: SystemJson<…>) : SaveFormat<…>` (`json.save`, new module `adapters/output/save-json`), with `RunJson`, `StoryJson`, `ToldJson` and `OwnKinds` (internal) |
| a system's `kinds` and `assertNamespaced` (`engine/kernel/system.ts`) | `interface SystemJson<S, F, R, E, V>`: `system`, and a write and a read of its state, frames, resumes, effects and events; `Kinded(name, fields)`, a system's thing as saved, namespaced by the save; `Fields`, the fields of a saved object read at its place |
| `platform/node/storage.ts`'s `replaceAtomically` and `read` under `saves/` | `class FileSaveStore(root) : SaveStore` (`json.store`, JVM) |
| the d6 fixture's state, frames, resume, effect and event as JSON | `object D6Json : SystemJson<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>` (`fixtures.d6.json`, `fixtures/system-d6-files`) |

### Test sources

New module `adapters/output/save-json`: `commonTest`, package `json.fixtures`: `Bout.kt` (the bout, a rule system of
its own: `Corner`, `Ring`, `Move`, `Exchange`, `Bell`, `Breathe`, `Winded`, `Bout`), `BoutJson.kt`, `TheRing.kt` (the
ring adventure, `ringTable`, `aBout`, `answered`), `EveryKind.kt` (`everyKind`, `EVERY_KIND`), `SaveTexts.kt`
(`aSaveText`, `aSaveTextWith`, `anEntry`); package `json.save`: `EveryKindTest`, `DamagedHeaderTest`,
`DamagedLogTest`, `KindedTest`, `PlayedBoutTest`. `jvmTest`, package `json.store`: `FileSaveStoreTest`,
`SavedToFilesTest`. `fixtures/system-d6-files`' `jvmTest`: package `fixtures.d6.json`, `EveryD6Kind.kt`, `D6JsonTest`,
`SavePointsTest`; package `fixtures.d6.yaml`, `SaveLoadBlackBoxTest`, `D6Tables` binds `JsonSaveFormat(D6Json)`,
`NoSaves` is gone, `Recorded` keeps each step's refusal. In `domain/story`: `StoryStatePartsTest`. In `domain/run`:
`ResumeMismatchTest`, `SeedTest`'s `parse`; the resume tests save each log under the seed it was played from. In
`application`: `SaveFlawTest`, `LoadRunKeptLogTest` (was `LoadRunSeedTest`).

## Slice 30

What slice 30 (the random bot) added. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `Adventure`'s scenes, private | gains `sceneIds`, the id of each scene in the order the adventure lists them |
| `Game`'s adventure, internal | `Game.sceneIds`, the adventure's, so the application reads the scenes without the adventure |
| `Session`: the scene's text (`scene`), no scene id, no visits | gains `standsIn` (the scene the story stands in, by id), `visited` (every scene the run entered) and `scenes` (the adventure's, in its order), from `StoryState.scene`, `StoryState.visits` and `Game.sceneIds` |
| `D6Files` read `playsAs` as a content id | as text, since the content reader has already found the entry it names (slice 27's follow-up) |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `testAdventure` and `playRun` (`engine/tools/bot.ts`), random play only | `class RandomBot(startRun, answerDecision, replayRun, limit)` (`bot`, new module `adapters/input/bot`): `test(adventure, runs): Tested` |
| `testAdventure`'s seeds, `${seedPrefix ?? "bot"}-${index}` | `class NumberedSeeds(prefix) : SeedSource` |
| `BotRun` (`seed`, `outcome`, `inputs`, `log`, `state`, `scenes`) | `BotRun(seed, inputs, outcome)`; where it stopped and what it entered are the outcome's |
| `BotRun.outcome`, `"ending" \| "deadEnd" \| "defeat" \| "tooLong"`, and a run that threw | `sealed interface Outcome`: `Ended(reason, scene, visited, replay)` for an ending or a defeat, `DeadEnd(scene, visited)`, `TooLong(scene, visited)`, `Broke(said)`; `Outcome.Played` the first three; `failed` |
| the replay check, `Replay diverged`, a replay that throws | `Outcome.Ended.Replay`: `Same`, `Diverged`, `Refused(said)` |
| `BotReport` (`runs`, `failures`, `endings`, `defeats`, `unvisitedScenes`) and `BotFailure` | `Report`: `runs` (each `BotRun`), `failures` (the runs that failed), `endings` (`Map<Scene.Id?, Int>`, none for a run before any scene), `defeats`, `unvisited` |
| an adventure that does not load, before the bot runs | `sealed interface Tested`: `Reported(report)` or `Refused(issues)` |
| `smart`, `rests`, `avoidEndings`, `settings`, `onState` | not ported: the D&D track's and Later (section 38 of the plan) |

### Test sources

New module `adapters/input/bot`: `commonTest`, package `bot.fixtures`: `Trail.kt` (`Place`, `Trail`, `scene`,
`aLineOfForks`, `reversed`, `rotated`, `anEndAtOnce`, `aLoop`, `aCrossroadsTo`), `Walk.kt` (a `Session` along a
trail, `START`, `walkedFrom`), `Playing.kt` (`TRAIL`, `aBotOn`, `reported`, `inputs`), and the fakes `OpensTrail`,
`OpensNothing`, `Answering`, `AnswersRefused`, `AnswersThrowing`, `ReplaysTheSame`, `ReplaysElsewhere`,
`ReplaysThrowing`; package `bot`: `NumberedSeedsTest`, `PickingTest`, `StoppingTest`, `FailingTest`, `OutcomeTest`,
`ReportTest`, `TestingAnAdventureTest`. `fixtures/system-d6-files`' `jvmTest`, package `fixtures.d6.bot`: `BotRuns.kt`
(the recorded rows, `kotlin/testing/bot/d6.tsv`, and the bot's own written as they are), `RandomBotOnD6Test`. In
`domain/story`: `AdventureScenesTest`. In `domain/run`: `GameScenesTest`. In `application`: `SessionScenesTest`.

## Slice 28, validator round

What the fixes to slice 28 changed, after slice 30. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `pending` with nothing on top asked the scene what it offers, even in none | asks only when the run stands in a scene; otherwise waits on none |
| `replay(seed, inputs): Replayed`, a refused answer thrown as an `IllegalArgumentException` | `replay(seed, inputs): Replayed`, now sealed: `Replayed.Played(state, log)` (the old `Replayed`) or `Replayed.Refused(reason: Step.Refused)` |
| `Session.replayed(): Session`, `ReplayRun(session): Session`, throwing | `Session.replayed(): Replayed`, `ReplayRun(session): Replayed` (`port.input.play.Replayed`: `Again(session)`, `Refused(reason)`) |
| `SaveStore.write(name, text)`, `SaveRun(session, name)`, nothing given back, an `IOException` thrown | each gives `Saved` (`port.input.play.Saved`, in `save` until pattern audit #4: `Kept`, `NameTooLong`, `NotKept(said)`) |
| `SaveStore.read(name): SavedText?`, an `IOException` thrown | `SaveStore.read(name): SaveStore.Read` (`Found(text)`, `Missing`, `NotRead(said)`); `Restored.NotRead(said)` added |
| `FileSaveStore.read` checked the adventure's folder | checks the save file's own real path too |
| `SaveFlaw.NewerFormat(version: Int)`, `UnknownFormat(version: Int)`, `AnotherSystem(saved: PluginId, reading)` | `NewerFormat(version: String)`, `UnknownFormat(version: String)`, `AnotherSystem(saved: String, reading)`: what the save writes |
| `Fields.whole`, `longWholes`: digits only, `longWholes` up to `Long` | whole numbers as JSON writes them (`1.0`, `1e3`), up to 2^53 - 1 from 0; `Fields.wholeAsWritten` for the format version |
| `PackageGraph`'s `withoutComments`, text kept | `Code`: comments and text dropped, a template's code read as code |

### Test sources

In `domain/run`: `ResumeNoSceneTest`; `Logged.kt` gains `played`. In `application`: `fixtures/RefusingChest.kt`;
`Playing.kt` gains `Replayed.session` and `Replayed.refusal`. In `adapters/output/save-json`: `FileSaveStoreLimitsTest`.
In `adapters/input/bot`: `fixtures/ReplaysRefused.kt`. In `tools/architecture`: `PackageGraphTest.kt` split into
`PackageGraphReadingTest` and `PackageGraphTest`.

## Slice 31

What slice 31 (the wiring, milestone A) added. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `YamlContentSource`'s roots checked by the first scan | checked when the source is built (`checkRoots`, shared with `scanPlugins`) |

### New in main code

| TypeScript | Kotlin |
|---|---|
| `createGame` with the installed systems, and `openHeadless` (`app/cli/headless-game.ts`) | `installed(storage, roots, system, files, story, json): ContentSource` and `d6Adventures(storage, roots)` (`headless`, new module `app/headless`): the composition root, d6 only |
| `app/cli/bot.ts`, its arguments and its printed report | `class BotCommandLine(listAdventures, startRun, answerDecision, replayRun)` (`bot`): `run(args, out, err): Int`; `botCommandLine(content)` and `main` (`headless`), `./gradlew :reroll-app:headless:bot` |
| `createDriver` (`engine/tools/headless.ts`) as the recorder drives it, and the recorder's `perform`, `observe` and `refusal` (`app/cli/record-blackbox.ts`) | `class BlackBox(startRun, answerDecision, saveRun, loadRun)` (`blackbox`, new module `adapters/input/blackbox`): `play(command): Played`; `blackBox(content, saves)` (`headless`) wires it |
| the recorder's `Command` (a number, a string, `choose`, `act`, `save`, `load`, `restart`, `saves`, `delete`) | `sealed interface Command`: `Start`, `Choose(pick)`, `Act(ids)`, `Save`, `Load`, `Restart`, `ListSaves`, `Delete`; `sealed interface Pick`: `Place(number)`, `Text(text)` |
| `observe(screen, told)` | `data class Screen(scene, told, decision, actor, prompt, choices, ended)`, the core screen |
| the step's `refused` code | `enum class Refusal`: `NotAChoice`, `Ambiguous`, `NoSuchSave` |
| a step's screen or a thrown error | `sealed interface Played`: `Shown(screen, refused)`, `Stopped(said)`, `Owed(command)` |
| `play.ts` (text play) | not ported: Later (14.5) |

### Test sources

New module `adapters/input/blackbox`: `commonTest`, package `blackbox.fixtures`: `Lands.kt` (`Way`, `Ground`,
`Lands`, `theGate`, `theGateReordered`, `theCamp`, `theHut`, `aPassLabelled`), `Visit.kt` (a `Session` over the lands),
`Playing.kt` (`aBlackBox`, `aStart`, `playedAfterAStart`, `place`, `named`), and the fakes `Opening`, `Closed`,
`Answering`, `AnsweringOnce`, `Keeping`, `Fetching`, `Saving`, `Loading`; package `blackbox`: `ChoosingByPlaceTest`,
`ChoosingByNameTest`, `ChoosingByLabelTest`, `ActingTest`, `StartingTest`, `SavingTest`, `CommandTest`. In `adapters/input/bot`:
`fixtures/Shelf.kt`, `fixtures/OpensTrails.kt`, `fixtures/CommandLine.kt`, `Trail.kt` gains `sceneOrNone` and `BEFORE_ANY_SCENE`, `CommandLineArgumentsTest`,
`CommandLineReportTest`. In `adapters/output/content-yaml`: `SourceRootsTest`. New module `app/headless`: `jvmTest`,
package `headless`: `Cases.kt` (a recorded case read), `Playing.kt`, `OneSeed.kt`, `BlackBoxCorpusTest`,
`BotOnD6Test`, `SavedMidRunTest`. Removed from `fixtures/system-d6-files`: `BlackBoxTest`, `SaveLoadBlackBoxTest` and
`Recorded.kt`, which the runner replaces.

## Slice 30, validator round

What the fixes to slices 30 and 28 changed, after slice 31. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| module `application` (`:application`), the ports and the use cases | two modules: `application/port` (`:application:port`) holds `application.port.input` and `application.port.output`; `application/usecase` (`:application:usecase`) holds `application.usecase` and the tests of both. Packages unchanged |
| the adapters' `api(project(":application"))` | `api(project(":application:port"))`; `app/headless` depends on `:application:usecase` |
| `PackageGraph`'s rule: no adapter package refers to the package `application.usecase` or one under it | no adapter package refers to a package of the module `application/usecase`, kept as a second check behind the build files |
| `Code` read a backticked name as code, so a quote in it opened a text | reads it whole as the name, up to its closing backtick or the line's end |
| `NumberedSeeds` (`bot`, `adapters/input/bot`) | `NumberedSeeds` (`headless`, `app/headless`) |
| `BotCommandLine(listAdventures, startRun: (SeedSource) -> StartRun, …)` | `BotCommandLine(listAdventures, startRun: (prefix: String) -> StartRun, …)`: the wiring gives each prefix its seeds |
| `RandomBot` compared the session played again with its own (`==`) | compares the replay's log with the run's, which the session does itself (`Replayed.Again.same`, pattern audit #4; at first it compared what each would save): a save is the header (system, adventure, seed) and the log, written with the run's plugins; the header and the plugins are the same for a replay, so equal logs give equal saves, and comparing the save texts was stricter only where a writer drops something. The risk it leaves: a system type in the log without value equality would read every replay as diverged |
| `RandomBot` caught an `IllegalArgumentException` from an answer as `Broke` | catches nothing of the kind: `step` gives the refusal |
| `Game.step`: an answer the rules cannot play threw an `IllegalArgumentException` | `Step.Refused.Unplayable(said)`, in the rules' words, nothing happened |
| `FileSaveStore.read`: a folder or file that `exists()` denied was `Missing` | only a save not there is `Missing`; one that cannot be searched or read, or a link to itself, is `NotRead`; a name too long to be kept is `Missing` without a look |
| `NotKept(said)`, `NotRead(said)` from a file system error: its message, a bare path where the error has no reason | the path and the reason: `Permission denied`, `No such file or directory`, `File exists` where the error gives none |

### Test sources

New module `application/usecase` holds every test of `application` (same packages). In `domain/run`:
`turn/StepUnplayableTest`. In `adapters/input/bot`: `fixtures/SeedsAfter.kt`, `fixtures/ReplaysUntold.kt`;
`NumberedSeedsTest` moves to `app/headless`. In `fixtures/system-d6-files`: `bot/SeedsAfter.kt`; `BotRuns.kt` gains
`recordedGroups`. In `app/headless`: `HandsOver.kt`, `NumberedSeedsTest`. In `tools/architecture`:
`PackageGraphBackticksTest`.

## Slice 31, validator round

What the fixes to slice 31 changed. Apply it after everything above.

### Changed in main code

| Before | After |
|---|---|
| `Game.step` read an `IllegalArgumentException` anywhere in the step, settling too, as `Step.Refused.Unplayable` | only one from the decision's answering (`Resume.answered`); one thrown while the run settles escapes |
| `Loaded.Finding`, no words of its own; the black box stopped a refused load with the findings' `toString` | `Loaded.Finding.said`, each finding in the words a player is told (the old `loadSave`'s where it had them: `"The save has no run start"`, `"The save starts its run more than once"`, `"This save uses the … system, not …"`); the black box stops with each finding's words, a line each |
| `BotCommandLine` read the runs with `toIntOrNull` | as a number is written (`app/cli/bot.ts`'s `Number(args[0])`): decimal with a sign, a point or an exponent, hexadecimal, octal or binary, spaces around; whole, from 1 to 2147483647 |
| `FileSaveStore`: a reason-less file system error other than permission or a file there told by its class's name | by its message alone; a folder of saves that is a link to no folder says so (`A link that leads to no folder`) where `File exists` was said |
| `packagePage` (`tools/architecture`): a package that showed no class got a line in place of its diagram | removed: no package reaches it, so every page draws its diagram |

### Test sources

In `domain/run`: `StepUnplayableTest` gains the croupier's settling into a scene the casino does not have. In
`application/usecase`: `LoadedTest` gains the findings' words. In `adapters/input/blackbox`: `SavingTest` gains a save
named with capitals. In `adapters/output/save-json`: `FileSaveStoreLimitsTest` gains the folder that is a link to
nothing. In `app/headless`: `Cases.kt` reads the corpus as `Listed` and refuses another contract (`keptCases`),
`Playing.kt`'s `casesFor(milestone)`, `RollsOneFaceOtherwise.kt` (a `ReplayRun`), `ReplayedOtherwiseTest`,
`DiceRolledOnD6Test` over the new recording `kotlin/testing/bot/dice.tsv`, `BotProgramTest` (the program in a process
of its own). In `tools/architecture`: `tavern/Cask.kt` and `DocsTest`'s two page tests removed.

## Slice 32

Saves stored in no encoding: what a save stores moved out of the JSON adapter into `adapters/output/save`, and
`save-json` is its JSON encoding. No TypeScript name changes meaning here; the rows are Kotlin's own.

### Changed in main code

| Before | After |
|---|---|
| `interface SystemJson<S, F, R, E, V>` (`json.save`), `writeState` giving a `JsonObject` | `interface SystemRecords<S, F, R, E, V>` (`save.system`, new module `adapters/output/save`), `writeState` giving a `Stored.Record`; its ten members otherwise the same |
| `Kinded(name, fields: Map<String, JsonElement>)` (`json.save`) | `Kinded(name, fields: Map<String, Stored>)` (`save.system`), its `fields` a `Stored.Record` |
| `Fields` (`json.save`) over a `JsonObject`: `whole`, `value`, `values`, `longWholes` public; `text`, `truth`, `valueOrNull`, `fields`, `objects`, `wholes`, `truths`, `texts`, `wholeAsWritten`, `ofKind`, `top` internal | `Fields` (`save.record`) over a `Stored.Record`: `text`, `whole`, `longWhole`, `truth`, `value`, `record`, `list`, `map`, each with an `…OrNull` twin, `Fields.Item` for a list's or a map's items, `Fields.read` and `Fields.Read`; `ofKind` internal. `values(k, r)` is `list(k, Item.value(r))`, `objects` is `list(k, Item.record(r))`, `fields` is `record`, `wholes`, `truths`, `texts` and `longWholes` are `map(k, name, Item.whole / truth / value(r) / longWhole)`; `wholeAsWritten` and `top` are `JsonSaveFormat`'s own |
| `RunJson`, `StoryJson`, `ToldJson`, `OwnKinds`, `Kinds.kt`, `Flawed` (`json.save`, internal) | `RunRecords`, `StoryRecords`, `ToldRecords`, `Kinds.kt` (`save.run`), `OwnKinds` (`save.system`), `Flawed` (`save.record`), internal, writing and reading `Stored` values |
| `JsonSaveFormat(system: SystemJson)`: the save's whole layout | `JsonSaveFormat(system: SystemRecords)`: the format version, the refusals only a text meets, and `StoredSaves`' records as JSON |
| `object D6Json : SystemJson<…>` (`fixtures.d6.json`) | `object D6Records : SystemRecords<…>` (`fixtures.d6.save`); its module depends on `adapters/output/save`, and on `save-json` in its tests only |
| `installed(…, json: SystemJson)` (`app/headless`) | `installed(…, records: SystemRecords)` |

### New in main code

| Before | After |
|---|---|
| kotlinx-serialization-json's `JsonElement` as what a rule system wrote | `sealed interface Stored` (`save.record`): `Text`, `Whole`, `Truth`, `Listed`, `Record`, `None`, `Unreadable` |
| the layout of a save inside `JsonSaveFormat` | `class StoredSaves<S, F, R, E, V>(system: SystemRecords)` (`save.run`): `write(save): Stored.Record`, `read(record): SaveFormat.Read` |
| the JSON tree built and read by hand in each codec | `JsonValues` (`json.save`, internal): stored values as JSON and back |

### Test sources

New module `adapters/output/save`, `commonTest`: package `save.record`, `TheCorner.kt` (`Bell`, `bell`, `actor`,
`theCorner`, `theCornerWith`, `everyValueBut`), `FieldsTest`, `FieldsRefusedTest`, `OptionalFieldsTest`, `StoredTest`;
package `save.system`, `KindedTest` (moved from `save-json`), `OwnKindsTest`. In `adapters/output/save-json`:
`BoutJson.kt` is `BoutRecords.kt`, `JsonValuesTest`, and `EveryKindTest` gains the golden text written key for key.
In `fixtures/system-d6-files`: package `fixtures.d6.json` is `fixtures.d6.save`, `D6JsonTest` is
`D6SavedAsJsonTest` (and gains the golden text written key for key), `D6RecordsTest`.
