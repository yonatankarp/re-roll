# `dnd.view.choice`

The classes of `com.yonatankarp.reroll.dnd.view.choice`, in `adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Choices` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
    }
    class `Heading` {
        +compareTo(other: Heading) Int
        +isAction(choice: TurnChoice)$ Boolean
        +of(choice: TurnChoice, level: Function1#lt;Spell.Id, Spell.Level#gt;)$ Heading
        +title: String
    }
    class `TurnWords` {
        +of(choice: TurnChoice) String
    }
```
