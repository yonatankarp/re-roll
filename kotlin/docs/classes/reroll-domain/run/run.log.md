# `run.log`

The classes of `com.yonatankarp.reroll.run.log`, in `reroll-domain/run`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LogEntry`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;
        +input: Input
        +invoke(input: Input, events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;)$ LogEntry#lt;S, F, R, E, V#gt;
    }
    class `Replayed`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Replayed.Played`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +invoke(state: GameState#lt;S, F, R, E#gt;, log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;)$ Replayed.Played#lt;S, F, R, E, V#gt;
        +log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Replayed.Refused` {
        <<data>>
        +reason: Step.Refused
    }
    class `Resumption`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Resumption.Finding` {
        <<sealed interface>>
    }
    class `Resumption.Finding.AnotherSeed` {
        <<data object>>
    }
    class `Resumption.Finding.AnotherSystem` {
        <<data>>
        +playing: PluginId
        +saved: PluginId
    }
    class `Resumption.Finding.AnsweredUnasked` {
        <<data object>>
    }
    class `Resumption.Finding.Damaged` {
        <<data object>>
    }
    class `Resumption.Finding.NoRunStart` {
        <<data object>>
    }
    class `Resumption.Finding.StartedTwice` {
        <<data object>>
    }
    class `Resumption.Finding.Unsettled` {
        <<data object>>
    }
    class `Resumption.Refused` {
        <<data>>
        +findings: List#lt;Resumption.Finding#gt;
        +invoke(findings: List#lt;Resumption.Finding#gt;)$ Resumption.Refused
    }
    class `Resumption.Resumed`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Save`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +header: Save.Header
        +invoke(header: Save.Header, log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;)$ Save#lt;S, F, R, E, V#gt;
        +log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;
    }
    class `Save.Header` {
        <<data>>
        +adventure: PluginId
        +seed: Seed
        +system: PluginId
    }
    class `Telling`~out S : SystemState, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Telling.Clue` {
        <<data>>
        +text: String
    }
    class `Telling.Said`~out S : SystemState, out V : SystemEvent~ {
        <<data>>
        +before: S
        +occurrence: Occurrence#lt;V#gt;
    }
    class `Telling.Scene` {
        <<data>>
        +text: String
    }
    `Replayed` <|.. `Replayed.Played` : Replayed#lt;S, F, R, E, V#gt;
    `Replayed` <|.. `Replayed.Refused` : Replayed#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Resumption.Finding` <|.. `Resumption.Finding.AnotherSeed`
    `Resumption.Finding` <|.. `Resumption.Finding.AnotherSystem`
    `Resumption.Finding` <|.. `Resumption.Finding.AnsweredUnasked`
    `Resumption.Finding` <|.. `Resumption.Finding.Damaged`
    `Resumption.Finding` <|.. `Resumption.Finding.NoRunStart`
    `Resumption.Finding` <|.. `Resumption.Finding.StartedTwice`
    `Resumption.Finding` <|.. `Resumption.Finding.Unsettled`
    `Resumption` <|.. `Resumption.Refused` : Resumption#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `Resumption` <|.. `Resumption.Resumed` : Resumption#lt;S, F, R, E#gt;
    `Telling` <|.. `Telling.Clue` : Telling#lt;Nothing, Nothing#gt;
    `Telling` <|.. `Telling.Said` : Telling#lt;S, V#gt;
    `Telling` <|.. `Telling.Scene` : Telling#lt;Nothing, Nothing#gt;
    `Replayed.Played` --> `LogEntry` : log
    `Resumption.Refused` --> `Resumption.Finding` : findings
    `Save` *-- `Save.Header` : header
    `Save` --> `LogEntry` : log
```
