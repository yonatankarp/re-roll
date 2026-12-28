# `story.adventure`

The classes of `com.yonatankarp.reroll.story.adventure`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Adventure`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        ~beats: List#lt;Beat#lt;P#gt;#gt;
        +begin() StoryState
        ~clock(id: Clock.Id) Clock#lt;E#gt;
        ~encounter(id: Encounter.Id) EncounterOutcomes#lt;E, N#gt;?
        +of(outcomes: Outcomes, startScene: Scene.Id, resources: Map#lt;ResourceId, Int#gt;, scenes: List#lt;Scene#lt;E, P, C#gt;#gt;, npcs: List#lt;Npc#gt;, factions: List#lt;Faction#lt;E#gt;#gt;, secrets: List#lt;Secret#gt;, variants: List#lt;Variant#lt;E#gt;#gt;, beats: List#lt;Beat#lt;P#gt;#gt;, encounters: List#lt;EncounterOutcomes#lt;E, N#gt;#gt;, party: Party, pins: List#lt;Adventure.Pin#gt;)$ AdventureResult#lt;E, P, C, N#gt;
        ~outcomes: Outcomes
        +party: Party
        +pins: List#lt;Adventure.Pin#gt;
        +references: List#lt;ContentId#gt;
        +scene(id: Scene.Id) Scene#lt;E, P, C#gt;
        +sceneIds: List#lt;Scene.Id#gt;
        ~secret(id: Secret.Id) Secret
        ~startScene: Scene.Id
        ~variants: List#lt;Variant#lt;E#gt;#gt;
    }
    class `Adventure.Pin` {
        <<data>>
        +scene: Scene.Id
        +x: Int
        +y: Int
    }
    class `AdventureResult`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        <<sealed interface>>
    }
    class `AdventureResult.Built`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        +adventure: Adventure#lt;E, P, C, N#gt;
    }
    class `AdventureResult.Refused` {
        +findings: List#lt;Finding#gt;
        +references: List#lt;ContentId#gt;
    }
    `AdventureResult` <|.. `AdventureResult.Built` : AdventureResult#lt;E, P, C, N#gt;
    `AdventureResult` <|.. `AdventureResult.Refused` : AdventureResult#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `AdventureResult.Built` --> `Adventure` : adventure
    `Adventure` *-- `Adventure.Pin` : pins
```
