# `dnd.health`

The classes of `com.yonatankarp.reroll.dnd.health`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DeathSave` {
        <<sealed interface>>
        +of(natural: D20Face, total: Int)$ DeathSave
    }
    class `DeathSave.Failures` {
        <<data>>
        +count: Int
    }
    class `DeathSave.Revived` {
        <<data object>>
    }
    class `DeathSave.Success` {
        <<data object>>
    }
    class `Wounds` {
        <<enum>>
        Unhurt
        Wounded
        Bloodied
        Down
        +of(hp: Int, maxHp: Int)$ Wounds
    }
    `DeathSave` <|.. `DeathSave.Failures`
    `DeathSave` <|.. `DeathSave.Revived`
    `DeathSave` <|.. `DeathSave.Success`
```
