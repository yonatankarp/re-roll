# `ui.creation`

The classes of `com.yonatankarp.reroll.ui.creation`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CreationIntents` {
        <<interface>>
        +lookAt(making: Making)* Unit
        +name(text: String, then: Option.Id?)* Unit
        +pick(option: Option.Id)* Unit
        +showDetails(choice: Creation.Choice)* Unit
        +type(text: String)* Unit
    }
    class `Keyed` {
        <<sealed interface>>
    }
    class `Keyed.Gives` {
        <<data>>
        +option: Option.Id
    }
    class `Keyed.Holds` {
        <<data>>
        +option: Option.Id
    }
    class `Keyed.Looks` {
        <<data>>
        +making: Making
    }
    class `Making` {
        <<sealed interface>>
    }
    class `Making.AllWaysIn` {
        <<data object>>
    }
    class `Making.ByAnswer` {
        <<data>>
        +answer: Creation.Question.Answer
        +door: Creation.Door
    }
    class `Making.Through` {
        <<data>>
        +door: Creation.Door
    }
    `Keyed` <|.. `Keyed.Gives`
    `Keyed` <|.. `Keyed.Holds`
    `Keyed` <|.. `Keyed.Looks`
    `Making` <|.. `Making.AllWaysIn`
    `Making` <|.. `Making.ByAnswer`
    `Making` <|.. `Making.Through`
    `Keyed.Looks` --> `Making` : making
```
