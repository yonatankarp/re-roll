# `story.state`

The classes of `com.yonatankarp.reroll.story.state`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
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
    class `StoryEvent.RestTaken` {
        <<data object>>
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
        +attitudes: Map#lt;Npc.Id, Int#gt;
        +clock(clock: Clock.Id) Int
        +clocks: Map#lt;Clock.Id, Int#gt;
        +ended: EndReason?
        +fired(beat: Beat.Id) Boolean
        +fired: Set#lt;Beat.Id#gt;
        +flag(flag: FlagId) Boolean
        +flags: Map#lt;FlagId, Boolean#gt;
        +invoke(scene: Scene.Id?, visits: Map#lt;Scene.Id, Int#gt;, flags: Map#lt;FlagId, Boolean#gt;, clocks: Map#lt;Clock.Id, Int#gt;, attitudes: Map#lt;Npc.Id, Int#gt;, resources: Map#lt;ResourceId, Int#gt;, revealed: Set#lt;Secret.Id#gt;, fired: Set#lt;Beat.Id#gt;, lastEncounter: Encounter.Outcome?, ended: EndReason?, restedIn: StoryState.Visit?)$ StoryState
        +lastEncounter: Encounter.Outcome?
        +resource(resource: ResourceId) Int
        +resources: Map#lt;ResourceId, Int#gt;
        +restedIn: StoryState.Visit?
        +revealed(secret: Secret.Id) Boolean
        +revealed: Set#lt;Secret.Id#gt;
        +scene: Scene.Id?
        +visit: StoryState.Visit?
        +visits(scene: Scene.Id) Int
        +visits: Map#lt;Scene.Id, Int#gt;
    }
    class `StoryState.Visit` {
        <<data>>
        +number: Int
        +scene: Scene.Id
    }
    `StoryEvent` <|.. `StoryEvent.AdventureEnded`
    `StoryEvent` <|.. `StoryEvent.AttitudeAdjusted`
    `StoryEvent` <|.. `StoryEvent.BeatFired`
    `StoryEvent` <|.. `StoryEvent.CheckResolved`
    `StoryEvent` <|.. `StoryEvent.ClockAdvanced`
    `StoryEvent` <|.. `StoryEvent.ClueRevealed`
    `StoryEvent` <|.. `StoryEvent.FlagSet`
    `StoryEvent` <|.. `StoryEvent.ResourceAdjusted`
    `StoryEvent` <|.. `StoryEvent.RestTaken`
    `StoryEvent` <|.. `StoryEvent.SceneEntered`
    `StoryEvent` <|.. `StoryEvent.SecretRevealed`
    `Story` <|.. `StoryState`
    `StoryEvent.AdventureEnded` --> `EndReason` : reason
    `StoryState` *-- `StoryState.Visit` : restedIn, visit
    `StoryState` --> `EndReason` : ended
```
