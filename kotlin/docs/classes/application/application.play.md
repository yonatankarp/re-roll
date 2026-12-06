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
        +answer(option: Option.Id) Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed() Session
        +scene: String?
        +seed: Seed
        +told: List#lt;String#gt;
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
    }
    class `ReplayRun` {
        <<object>>
        +invoke(session: Session) Session
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `Session` {
        <<interface>>
        +answer(option: Option.Id)* Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed()* Session
        +scene: String?
        +seed: Seed
        +told: List#lt;String#gt;
    }
    class `Table` {
        <<interface>>
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    `Answered` <|.. `Answered.Next`
    `Answered` <|.. `Answered.Refused`
    `Session` <|.. `BoundSession`
    `Table` <|.. `BoundTable`
    `Answered.Next` --> `Session` : session
```
