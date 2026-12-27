# `dnd.progression`

The classes of `com.yonatankarp.reroll.dnd.progression`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Level` {
        <<value>>
        +next: Level?
        +of(value: Int)$ Level
        +parse(value: Int)$ Level?
        +proficiencyBonus: Int
        +value: Int
    }
    class `LevelUpHp` {
        <<enum>>
        Average
        Roll
        Ask
    }
    class `Xp` {
        <<value>>
        +level: Level
        +of(value: Int)$ Xp
        +parse(value: Int)$ Xp?
        +plus(points: Int) Xp
        +toReach(level: Level) Int
        +value: Int
    }
    `Xp` --> `Level` : level
```
