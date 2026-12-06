# `dnd.difficulty`

The classes of `com.yonatankarp.reroll.dnd.difficulty`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Difficulty` {
        <<enum>>
        Story
        Normal
        Hard
        +partyShare(amount: Int) Int
        +share: PartyShare
    }
    class `PartyShare` {
        <<value>>
        +fraction: Double
        +of(amount: Int) Int
        +of(fraction: Double)$ PartyShare
        +parse(fraction: Double)$ PartyShare?
    }
    `Difficulty` --> `PartyShare` : share
```
