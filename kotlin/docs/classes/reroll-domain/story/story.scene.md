# `story.scene`

The classes of `com.yonatankarp.reroll.story.scene`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Beat`~out P : SystemPredicate~ {
        value Id(slug: Slug)
        +condition: Condition#lt;P#gt;?
        +id: Beat.Id
        +scene: Scene.Id
        +weight: Int
    }
    class `Bounds` {
        <<sealed interface>>
        +allows(value: Int)* Boolean
    }
    class `Bounds.AtLeast` {
        +allows(value: Int) Boolean
    }
    class `Bounds.AtMost` {
        +allows(value: Int) Boolean
    }
    class `Bounds.Between` {
        +allows(value: Int) Boolean
    }
    class `Choice`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        <<sealed interface>>
        value Id(slug: Slug)
        +branches: List#lt;Effects#lt;E#gt;#gt;
        +condition: Condition#lt;P#gt;?
        +id: Choice.Id?
        +isOpen(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) Boolean
        +label: String
    }
    class `Choice.Check`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        +branches: List#lt;Effects#lt;E#gt;#gt;
        ~check: C
        +condition: Condition#lt;P#gt;?
        +id: Choice.Id?
        +label: String
        ~result(outcome: Outcomes.Key, outcomes: Outcomes) Effects#lt;E#gt;
        ~resultNames: Set#lt;Outcomes.Name#gt;
    }
    class `Choice.Direct`~out E : SystemEffect, out P : SystemPredicate~ {
        +branches: List#lt;Effects#lt;E#gt;#gt;
        +condition: Condition#lt;P#gt;?
        ~effects: Effects#lt;E#gt;
        +id: Choice.Id?
        +label: String
    }
    class `Clock`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +advanced(value: Int, by: Int) Int
        +crossed(before: Int, after: Int) List#lt;StoryEffect#lt;E#gt;#gt;
        +id: Clock.Id
        +label: String
        +max: Int
        +thresholds: List#lt;Clock.Threshold#lt;E#gt;#gt;
    }
    class `Clock.Threshold`~out E : SystemEffect~ {
        +effects: Effects#lt;E#gt;
        +value: Int
    }
    class `Clue` {
        +scene: Scene.Id
        +text: String
    }
    class `Condition`~out P : SystemPredicate~ {
        <<sealed interface>>
        +holds(story: Story, rules: Rules#lt;*, P, *, *, *#gt;)* Boolean
    }
    class `Condition.AllOf`~out P : SystemPredicate~ {
        +holds(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) Boolean
        +leaves: List#lt;Condition.Leaf#lt;P#gt;#gt;
    }
    class `Condition.AnyOf`~out P : SystemPredicate~ {
        +holds(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) Boolean
        +leaves: List#lt;Condition.Leaf#lt;P#gt;#gt;
    }
    class `Condition.Attitude` {
        +holds(story: Story, rules: Rules#lt;*, Nothing, *, *, *#gt;) Boolean
        +npc: Npc.Id
    }
    class `Condition.Clock` {
        +clock: Clock.Id
        +holds(story: Story, rules: Rules#lt;*, Nothing, *, *, *#gt;) Boolean
    }
    class `Condition.Flag` {
        +holds(story: Story, rules: Rules#lt;*, Nothing, *, *, *#gt;) Boolean
    }
    class `Condition.Leaf`~out P : SystemPredicate~ {
        <<sealed interface>>
    }
    class `Condition.Resource` {
        +holds(story: Story, rules: Rules#lt;*, Nothing, *, *, *#gt;) Boolean
        +resource: ResourceId
    }
    class `Condition.System`~P : SystemPredicate~ {
        +holds(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) Boolean
    }
    class `Condition.Visited` {
        +holds(story: Story, rules: Rules#lt;*, Nothing, *, *, *#gt;) Boolean
        +scene: Scene.Id
    }
    class `Effects`~out E : SystemEffect~ {
        <<data>>
        +all: List#lt;StoryEffect#lt;E#gt;#gt;
        +invoke(effects: List#lt;StoryEffect#lt;E#gt;#gt;)$ Effects#lt;E#gt;
    }
    class `EncounterOutcomes`~out E : SystemEffect, out N : Encounter~ {
        +encounter: N
        +onDefeat: Effects#lt;E#gt;?
        +onFlee: Effects#lt;E#gt;?
        +onVictory: Effects#lt;E#gt;?
    }
    class `Faction`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +clocks: List#lt;Clock#lt;E#gt;#gt;
        +goal: String
        +id: Faction.Id
        +name: String
    }
    class `FlagId` {
        <<value>>
    }
    class `Npc` {
        value Id(slug: Slug)
        +attitude: Int
        +id: Npc.Id
        +knows: List#lt;Secret.Id#gt;
        +motive: String
        +name: String
        +pronouns: String
        +statsId: ContentId?
    }
    class `ResourceId` {
        <<value>>
    }
    class `Rules`~E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter, out X : Any~ {
        <<interface>>
        +apply(effect: E)* X
        +entered() X?
        +holds(predicate: P)* Boolean
        +resolve(check: C, dice: Dice)* Rules.Resolved#lt;X#gt;
        +rests() List#lt;RestOption#lt;E#gt;#gt;
        +sceneActions() List#lt;SceneAction#lt;E#gt;#gt;
        +start(encounter: N, options: Encounter.Options)* X
    }
    class `Rules.Resolved`~out X : Any~ {
        +made: X
        +outcome: Outcomes.Key
    }
    class `Scene`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        value Id(slug: Slug)
        +choices: List#lt;Choice#lt;E, P, C#gt;#gt;
        +id: Scene.Id
        +isEnding: Boolean
        +rest: Boolean
        +text(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) String
        ~textVariants: List#lt;Scene.TextVariant#lt;P#gt;#gt;
    }
    class `Scene.TextVariant`~out P : SystemPredicate~ {
        +condition: Condition#lt;P#gt;
        +text: String
    }
    class `Secret` {
        value Id(slug: Slug)
        +clueIn(scene: Scene.Id?) Clue
        +clues: List#lt;Clue#gt;
        +id: Secret.Id
        +spoilerTerms: List#lt;String#gt;
        +truth: String
    }
    class `Slug` {
        <<value>>
        +parse(text: String)$ Slug?
    }
    class `Story` {
        <<interface>>
        +attitude(npc: Npc.Id)* Int
        +clock(clock: Clock.Id)* Int
        +flag(flag: FlagId)* Boolean
        +resource(resource: ResourceId)* Int
        +visits(scene: Scene.Id)* Int
    }
    class `StoryEffect`~out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `StoryEffect.AdjustAttitude` {
        <<data>>
        +by: Int
        +npc: Npc.Id
    }
    class `StoryEffect.AdjustResource` {
        <<data>>
        +by: Int
        +resource: ResourceId
    }
    class `StoryEffect.AdvanceClock` {
        <<data>>
        +by: Int
        +clock: Clock.Id
    }
    class `StoryEffect.Goto` {
        <<data>>
        +scene: Scene.Id
    }
    class `StoryEffect.Reveal` {
        <<data>>
        +secret: Secret.Id
    }
    class `StoryEffect.SetFlag` {
        <<data>>
        +flag: FlagId
        +value: Boolean
    }
    class `StoryEffect.StartEncounter` {
        <<data>>
        +encounter: Encounter.Id
    }
    class `StoryEffect.System`~E : SystemEffect~ {
        <<data>>
        +effect: E
    }
    class `Variant`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +id: Variant.Id
        +options: List#lt;Variant.Option#lt;E#gt;#gt;
        +rolled(dice: Dice) Variant.Option#lt;E#gt;
    }
    class `Variant.Option`~out E : SystemEffect~ {
        +effects: Effects#lt;E#gt;
        +weight: Int
    }
    `Bounds` <|.. `Bounds.AtLeast`
    `Bounds` <|.. `Bounds.AtMost`
    `Bounds` <|.. `Bounds.Between`
    `Choice` <|.. `Choice.Check` : Choice#lt;E, P, C#gt;
    `Choice` <|.. `Choice.Direct` : Choice#lt;E, P, Nothing#gt;
    `Condition.Leaf` <|.. `Condition.Attitude` : Condition.Leaf#lt;Nothing#gt;
    `Condition.Leaf` <|.. `Condition.Clock` : Condition.Leaf#lt;Nothing#gt;
    `Condition.Leaf` <|.. `Condition.Flag` : Condition.Leaf#lt;Nothing#gt;
    `Condition.Leaf` <|.. `Condition.Resource` : Condition.Leaf#lt;Nothing#gt;
    `Condition.Leaf` <|.. `Condition.System` : Condition.Leaf#lt;P#gt;
    `Condition.Leaf` <|.. `Condition.Visited` : Condition.Leaf#lt;Nothing#gt;
    `Condition` <|.. `Condition.AllOf` : Condition#lt;P#gt;
    `Condition` <|.. `Condition.AnyOf` : Condition#lt;P#gt;
    `Condition` <|.. `Condition.Leaf` : Condition#lt;P#gt;
    `StoryEffect` <|.. `StoryEffect.AdjustAttitude` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.AdjustResource` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.AdvanceClock` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.Goto` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.Reveal` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.SetFlag` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.StartEncounter` : StoryEffect#lt;Nothing#gt;
    `StoryEffect` <|.. `StoryEffect.System` : StoryEffect#lt;E#gt;
    `Beat` --> `Condition` : condition
    `Beat` ..> `Scene` : scene
    `Choice.Check` --> `Condition` : condition
    `Choice.Check` --> `Effects` : branches, results
    `Choice.Direct` --> `Condition` : condition
    `Choice.Direct` --> `Effects` : branches, effects
    `Choice` --> `Condition` : condition
    `Choice` --> `Effects` : branches
    `Clock.Threshold` --> `Effects` : effects
    `Clock` *-- `Clock.Threshold` : thresholds
    `Clue` ..> `Scene` : scene
    `Condition.AllOf` --> `Condition.Leaf` : leaves
    `Condition.AnyOf` --> `Condition.Leaf` : leaves
    `Condition.Attitude` --> `Bounds` : bounds
    `Condition.Attitude` ..> `Npc` : npc
    `Condition.Clock` --> `Bounds` : bounds
    `Condition.Clock` ..> `Clock` : clock
    `Condition.Flag` --> `FlagId` : flag
    `Condition.Resource` --> `Bounds` : bounds
    `Condition.Resource` --> `ResourceId` : resource
    `Condition.Visited` ..> `Scene` : scene
    `Effects` --> `StoryEffect` : all
    `EncounterOutcomes` --> `Effects` : onDefeat, onFlee, onVictory
    `Faction` --> `Clock` : clocks
    `FlagId` --> `Slug` : slug
    `Npc` ..> `Secret` : knows
    `ResourceId` --> `Slug` : slug
    `Scene.TextVariant` --> `Condition` : condition
    `Scene` *-- `Scene.TextVariant` : textVariants
    `Scene` --> `Choice` : choices
    `Secret` --> `Clue` : clues
    `StoryEffect.AdjustAttitude` ..> `Npc` : npc
    `StoryEffect.AdjustResource` --> `ResourceId` : resource
    `StoryEffect.AdvanceClock` ..> `Clock` : clock
    `StoryEffect.Goto` ..> `Scene` : scene
    `StoryEffect.Reveal` ..> `Secret` : secret
    `StoryEffect.SetFlag` --> `FlagId` : flag
    `Variant.Option` --> `Effects` : effects
    `Variant` *-- `Variant.Option` : options
```
