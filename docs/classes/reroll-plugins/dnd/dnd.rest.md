# `dnd.rest`

The classes of `com.yonatankarp.reroll.dnd.rest`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Rest` {
        <<enum>>
        Short
        Long
        +hours: Int
    }
    class `RestStart` {
        <<data>>
        +members: Map#lt;ActorId, RestStart.Member#gt;
    }
    class `RestStart.Member` {
        <<data>>
        +hitDiceSpent: Int
        +hp: Int
    }
    `RestStart` *-- `RestStart.Member` : members
```
