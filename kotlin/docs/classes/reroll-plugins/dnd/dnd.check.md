# `dnd.check`

The classes of `com.yonatankarp.reroll.dnd.check`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Dc` {
        <<value>>
        +of(value: Int)$ Dc
        +parse(value: Int)$ Dc?
        +value: Int
    }
    class `DndCheck` {
        <<sealed interface>>
        +dc: Dc
    }
    class `DndCheck.OfAbility` {
        <<data>>
        +ability: Ability
        +dc: Dc
    }
    class `DndCheck.OfSkill` {
        <<data>>
        +dc: Dc
        +skill: Skill
    }
    `Check` <|.. `DndCheck`
    `DndCheck` <|.. `DndCheck.OfAbility`
    `DndCheck` <|.. `DndCheck.OfSkill`
    `DndCheck.OfAbility` --> `Dc` : dc
    `DndCheck.OfSkill` --> `Dc` : dc
    `DndCheck` --> `Dc` : dc
```
