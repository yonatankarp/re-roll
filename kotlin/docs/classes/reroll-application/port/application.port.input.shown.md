# `application.port.input.shown`

The classes of `com.yonatankarp.reroll.application.port.input.shown`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ChoiceGroup` {
        <<data>>
        +choices: List#lt;ChoiceGroup.Choice#gt;
        +invoke(title: String?, choices: List#lt;ChoiceGroup.Choice#gt;)$ ChoiceGroup
        +title: String?
    }
    class `ChoiceGroup.Choice` {
        <<data>>
        +detail: String?
        +label: String
        +option: Option.Id
    }
    class `Lead` {
        <<data>>
        +clues: List#lt;Lead.Clue#gt;
        +invoke(clues: List#lt;Lead.Clue#gt;)$ Lead
    }
    class `Lead.Clue` {
        <<data>>
        +step: Int
        +text: String
    }
    class `Line` {
        <<data>>
        +kind: Line.Kind
        +text: String
    }
    class `Line.Kind` {
        <<enum>>
        Scene
        Event
    }
    class `Sheet` {
        <<data>>
        +actor: ActorId
        +invoke(actor: ActorId, title: String, subtitle: String?, summary: List#lt;Sheet.Row#gt;, tags: List#lt;String#gt;)$ Sheet
        +subtitle: String?
        +summary: List#lt;Sheet.Row#gt;
        +tags: List#lt;String#gt;
        +title: String
    }
    class `Sheet.Row` {
        <<data>>
        +label: String
        +value: String
    }
    `ChoiceGroup` *-- `ChoiceGroup.Choice` : choices
    `Lead` *-- `Lead.Clue` : clues
    `Line` *-- `Line.Kind` : kind
    `Sheet` *-- `Sheet.Row` : summary
```
