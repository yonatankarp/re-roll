# `dnd.progression`

The classes of `com.yonatankarp.reroll.dnd.progression`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Level` {
        <<value>>
        +of(value: Int)$ Level
        +parse(value: Int)$ Level?
        +proficiencyBonus: Int
        +value: Int
    }
    class `Xp` {
        <<value>>
        +level: Level
        +of(value: Int)$ Xp
        +parse(value: Int)$ Xp?
    }
    `Xp` --> `Level` : level
```
