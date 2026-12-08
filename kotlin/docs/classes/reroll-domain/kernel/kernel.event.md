# `kernel.event`

The classes of `com.yonatankarp.reroll.kernel.event`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `NarrativeEvent` {
        <<sealed interface>>
    }
    class `NarrativeEvent.ActorDefeated` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.ActorDowned` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.EncounterEnded` {
        <<data>>
        +encounter: Encounter.Id
        +outcome: Encounter.Outcome
    }
    class `NarrativeEvent.EncounterStarted` {
        <<data>>
        +encounter: Encounter.Id
    }
    class `NarrativeEvent.GmOpportunity` {
        <<data object>>
    }
    class `NarrativeEvent.LevelGained` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.PartyDefeated` {
        <<data object>>
    }
    class `Occurrence`~out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Occurrence.Own`~out V : SystemEvent~ {
        <<data>>
        +event: V
    }
    class `Occurrence.Told` {
        <<data>>
        +event: NarrativeEvent
    }
    class `SystemEvent` {
        <<interface>>
    }
    `NarrativeEvent` <|.. `NarrativeEvent.ActorDefeated`
    `NarrativeEvent` <|.. `NarrativeEvent.ActorDowned`
    `NarrativeEvent` <|.. `NarrativeEvent.EncounterEnded`
    `NarrativeEvent` <|.. `NarrativeEvent.EncounterStarted`
    `NarrativeEvent` <|.. `NarrativeEvent.GmOpportunity`
    `NarrativeEvent` <|.. `NarrativeEvent.LevelGained`
    `NarrativeEvent` <|.. `NarrativeEvent.PartyDefeated`
    `Occurrence` <|.. `Occurrence.Own` : Occurrence#lt;V#gt;
    `Occurrence` <|.. `Occurrence.Told` : Occurrence#lt;Nothing#gt;
    `Occurrence.Told` --> `NarrativeEvent` : event
```
