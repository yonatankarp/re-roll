# `application.usecase`

The classes of `com.yonatankarp.reroll.application.usecase`, in `application/usecase`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AnswerDecisionService` {
        <<object>>
        +invoke(session: Session, option: Option.Id) Answered
    }
    class `BoundSession`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        <<data>>
        +adventure: PluginId
        +answer(option: Option.Id) Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed() Replayed
        +saved() SavedText
        +scene: String?
        +scenes: List#lt;Scene.Id#gt;
        +seed: Seed
        +standsIn: Scene.Id?
        +told: List#lt;String#gt;
        +visited: Set#lt;Scene.Id#gt;
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: PluginId
        ~game: Game#lt;S, C, N, F, E, P, V, R#gt;
        +load(text: SavedText) Loaded
        ~saves: SaveFormat#lt;S, F, R, E, V#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
    }
    class `ListAdventuresService` {
        +invoke() List#lt;PluginId#gt;
    }
    class `LoadRunService` {
        +invoke(name: SaveName) Restored
    }
    class `ReplayRunService` {
        <<object>>
        +invoke(session: Session) Replayed
    }
    class `SaveRunService` {
        +invoke(session: Session, name: String) Saved
    }
    class `StartRunService` {
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Started
    }
    `AnswerDecision` <|.. `AnswerDecisionService`
    `ListAdventures` <|.. `ListAdventuresService`
    `LoadRun` <|.. `LoadRunService`
    `ReplayRun` <|.. `ReplayRunService`
    `SaveRun` <|.. `SaveRunService`
    `Session` <|.. `BoundSession`
    `StartRun` <|.. `StartRunService`
    `Table` <|.. `BoundTable`
    `BoundSession` --> `BoundTable` : table
```
