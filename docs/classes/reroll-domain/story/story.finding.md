# `story.finding`

The classes of `com.yonatankarp.reroll.story.finding`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Duplicate` {
        <<sealed interface>>
    }
    class `Duplicate.Beat` {
        <<data>>
        +id: Beat.Id
    }
    class `Duplicate.Clock` {
        <<data>>
        +id: Clock.Id
    }
    class `Duplicate.Encounter` {
        <<data>>
        +id: Encounter.Id
    }
    class `Duplicate.Faction` {
        <<data>>
        +id: Faction.Id
    }
    class `Duplicate.Npc` {
        <<data>>
        +id: Npc.Id
    }
    class `Duplicate.Scene` {
        <<data>>
        +id: Scene.Id
    }
    class `Duplicate.Secret` {
        <<data>>
        +id: Secret.Id
    }
    class `Duplicate.Variant` {
        <<data>>
        +id: Variant.Id
    }
    class `Finding` {
        <<sealed interface>>
    }
    class `NoReachableEnding` {
        <<data object>>
    }
    class `OutcomeCoveredTwice` {
        <<data>>
        +outcome: Outcomes.Key
        +scene: Scene.Id
    }
    class `Reference` {
        <<sealed interface>>
    }
    class `Reference.Clock` {
        <<data>>
        +id: Clock.Id
    }
    class `Reference.Encounter` {
        <<data>>
        +id: Encounter.Id
    }
    class `Reference.Npc` {
        <<data>>
        +id: Npc.Id
    }
    class `Reference.Resource` {
        <<data>>
        +id: ResourceId
    }
    class `Reference.Scene` {
        <<data>>
        +id: Scene.Id
    }
    class `Reference.Secret` {
        <<data>>
        +id: Secret.Id
    }
    class `ReferenceOrigin` {
        <<sealed interface>>
    }
    class `ReferenceOrigin.AfterEncounter` {
        <<data>>
        +encounter: Encounter.Id
    }
    class `ReferenceOrigin.ClueOf` {
        <<data>>
        +secret: Secret.Id
    }
    class `ReferenceOrigin.InBeat` {
        <<data>>
        +beat: Beat.Id
    }
    class `ReferenceOrigin.InClock` {
        <<data>>
        +clock: Clock.Id
    }
    class `ReferenceOrigin.InScene` {
        <<data>>
        +scene: Scene.Id
    }
    class `ReferenceOrigin.InVariant` {
        <<data>>
        +variant: Variant.Id
    }
    class `ReferenceOrigin.KnownBy` {
        <<data>>
        +npc: Npc.Id
    }
    class `ReferenceOrigin.OnMap` {
        <<data object>>
    }
    class `ReferenceOrigin.StartScene` {
        <<data object>>
    }
    class `UncoveredOutcome` {
        <<data>>
        +outcome: Outcomes.Key
        +scene: Scene.Id
    }
    class `UndeclaredOutcome` {
        <<data>>
        +name: Outcomes.Name
        +scene: Scene.Id
    }
    class `UnknownReference` {
        <<data>>
        +from: ReferenceOrigin
        +reference: Reference
    }
    class `UnreachableScene` {
        <<data>>
        +scene: Scene.Id
    }
    `Duplicate` <|.. `Duplicate.Beat`
    `Duplicate` <|.. `Duplicate.Clock`
    `Duplicate` <|.. `Duplicate.Encounter`
    `Duplicate` <|.. `Duplicate.Faction`
    `Duplicate` <|.. `Duplicate.Npc`
    `Duplicate` <|.. `Duplicate.Scene`
    `Duplicate` <|.. `Duplicate.Secret`
    `Duplicate` <|.. `Duplicate.Variant`
    `Finding` <|.. `Duplicate`
    `Finding` <|.. `NoReachableEnding`
    `Finding` <|.. `OutcomeCoveredTwice`
    `Finding` <|.. `UncoveredOutcome`
    `Finding` <|.. `UndeclaredOutcome`
    `Finding` <|.. `UnknownReference`
    `Finding` <|.. `UnreachableScene`
    `ReferenceOrigin` <|.. `ReferenceOrigin.AfterEncounter`
    `ReferenceOrigin` <|.. `ReferenceOrigin.ClueOf`
    `ReferenceOrigin` <|.. `ReferenceOrigin.InBeat`
    `ReferenceOrigin` <|.. `ReferenceOrigin.InClock`
    `ReferenceOrigin` <|.. `ReferenceOrigin.InScene`
    `ReferenceOrigin` <|.. `ReferenceOrigin.InVariant`
    `ReferenceOrigin` <|.. `ReferenceOrigin.KnownBy`
    `ReferenceOrigin` <|.. `ReferenceOrigin.OnMap`
    `ReferenceOrigin` <|.. `ReferenceOrigin.StartScene`
    `Reference` <|.. `Reference.Clock`
    `Reference` <|.. `Reference.Encounter`
    `Reference` <|.. `Reference.Npc`
    `Reference` <|.. `Reference.Resource`
    `Reference` <|.. `Reference.Scene`
    `Reference` <|.. `Reference.Secret`
    `UnknownReference` --> `ReferenceOrigin` : from
    `UnknownReference` --> `Reference` : reference
```
