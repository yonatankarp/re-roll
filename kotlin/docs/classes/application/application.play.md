# `application.play`

The classes of `com.yonatankarp.reroll.application.play`, in `application`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AnswerDecision` {
        <<object>>
        +invoke(session: Session, option: Option.Id) Answered
    }
    class `Answered` {
        <<sealed interface>>
    }
    class `Answered.Next` {
        +session: Session
    }
    class `Answered.Refused` {
        +reason: Step.Refused
    }
    class `BoundSession`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        <<data>>
        +adventure: PluginId
        +answer(option: Option.Id) Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed() Session
        +saved() SavedText
        +scene: String?
        +seed: Seed
        +told: List#lt;String#gt;
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: PluginId
        ~game: Game#lt;S, C, N, F, E, P, V, R#gt;
        +load(text: SavedText) Loaded
        ~saves: SaveFormat#lt;S, F, R, E, V#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
    }
    class `Loaded` {
        <<sealed interface>>
    }
    class `Loaded.Finding` {
        <<sealed interface>>
    }
    class `Loaded.Finding.AnotherAdventure` {
        <<data>>
        +playing: PluginId
        +saved: PluginId
    }
    class `Loaded.Finding.Unreadable` {
        <<data object>>
    }
    class `Loaded.Finding.Unresumable` {
        <<data>>
        +finding: Resumption.Finding
    }
    class `Loaded.Playing` {
        +session: Session
    }
    class `Loaded.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `ReplayRun` {
        <<object>>
        +invoke(session: Session) Session
    }
    class `SaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +read(text: SavedText)* Save#lt;S, F, R, E, V#gt;?
        +write(save: Save#lt;S, F, R, E, V#gt;)* SavedText
    }
    class `SavedText` {
        <<value>>
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `Session` {
        <<interface>>
        +adventure: PluginId
        +answer(option: Option.Id)* Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed()* Session
        +saved()* SavedText
        +scene: String?
        +seed: Seed
        +told: List#lt;String#gt;
    }
    class `Table` {
        <<interface>>
        +load(text: SavedText)* Loaded
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    `Answered` <|.. `Answered.Next`
    `Answered` <|.. `Answered.Refused`
    `Loaded.Finding` <|.. `Loaded.Finding.AnotherAdventure`
    `Loaded.Finding` <|.. `Loaded.Finding.Unreadable`
    `Loaded.Finding` <|.. `Loaded.Finding.Unresumable`
    `Loaded` <|.. `Loaded.Playing`
    `Loaded` <|.. `Loaded.Refused`
    `Session` <|.. `BoundSession`
    `Table` <|.. `BoundTable`
    `Answered.Next` --> `Session` : session
    `BoundSession` --> `BoundTable` : table
    `BoundTable` --> `SaveFormat` : saves
    `Loaded.Playing` --> `Session` : session
    `Loaded.Refused` --> `Loaded.Finding` : findings
```
