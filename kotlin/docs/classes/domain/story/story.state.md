# `story.state`

The classes of `com.yonatankarp.reroll.story.state`, in `domain/story`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `EndReason` {
        <<enum>>
        Ending
        DeadEnd
        Defeat
    }
    class `StoryEvent` {
        <<sealed interface>>
    }
    class `StoryEvent.AdventureEnded` {
        <<data>>
        +reason: EndReason
    }
    class `StoryEvent.AttitudeAdjusted` {
        <<data>>
        +npc: Npc.Id
        +value: Int
    }
    class `StoryEvent.BeatFired` {
        <<data>>
        +beat: Beat.Id
    }
    class `StoryEvent.CheckResolved` {
        <<data>>
        +outcome: Outcomes.Key
    }
    class `StoryEvent.ClockAdvanced` {
        <<data>>
        +clock: Clock.Id
        +value: Int
    }
    class `StoryEvent.ClueRevealed` {
        <<data>>
        +secret: Secret.Id
        +text: String
    }
    class `StoryEvent.FlagSet` {
        <<data>>
        +flag: FlagId
        +value: Boolean
    }
    class `StoryEvent.ResourceAdjusted` {
        <<data>>
        +resource: ResourceId
        +value: Int
    }
    class `StoryEvent.SceneEntered` {
        <<data>>
        +scene: Scene.Id
    }
    class `StoryEvent.SecretRevealed` {
        <<data>>
        +secret: Secret.Id
    }
    class `StoryState` {
        <<data>>
        +apply(event: NarrativeEvent.EncounterEnded) StoryState
        +apply(event: StoryEvent) StoryState
        +attitude(npc: Npc.Id) Int
        +clock(clock: Clock.Id) Int
        +ended: EndReason?
        +fired(beat: Beat.Id) Boolean
        +flag(flag: FlagId) Boolean
        +lastEncounter: Encounter.Outcome?
        +resource(resource: ResourceId) Int
        +revealed(secret: Secret.Id) Boolean
        +scene: Scene.Id?
        +visits(scene: Scene.Id) Int
    }
    `StoryEvent` <|.. `StoryEvent.AdventureEnded`
    `StoryEvent` <|.. `StoryEvent.AttitudeAdjusted`
    `StoryEvent` <|.. `StoryEvent.BeatFired`
    `StoryEvent` <|.. `StoryEvent.CheckResolved`
    `StoryEvent` <|.. `StoryEvent.ClockAdvanced`
    `StoryEvent` <|.. `StoryEvent.ClueRevealed`
    `StoryEvent` <|.. `StoryEvent.FlagSet`
    `StoryEvent` <|.. `StoryEvent.ResourceAdjusted`
    `StoryEvent` <|.. `StoryEvent.SceneEntered`
    `StoryEvent` <|.. `StoryEvent.SecretRevealed`
    `Story` <|.. `StoryState`
    `StoryEvent.AdventureEnded` --> `EndReason` : reason
    `StoryState` --> `EndReason` : ended
```
