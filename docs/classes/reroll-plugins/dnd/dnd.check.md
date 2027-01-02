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
    class `DndCheck.AgainstFeature` {
        <<data>>
        +dc: Dc
        +feature: ContentId
        +references: List#lt;ContentId#gt;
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
    class `DndCheck.Rolled` {
        <<sealed interface>>
        +references: List#lt;ContentId#gt;
    }
    class `FeatureCheck` {
        <<sealed interface>>
        +against(dc: Dc)* DndCheck.Rolled
        +tool: ContentId?
    }
    class `FeatureCheck.OfAbility` {
        <<data>>
        +ability: Ability
        +against(dc: Dc) DndCheck.Rolled
        +tool: ContentId?
    }
    class `FeatureCheck.WithSkill` {
        <<data>>
        +against(dc: Dc) DndCheck.Rolled
        +skill: Skill
        +tool: ContentId?
    }
    `Check` <|.. `DndCheck`
    `DndCheck.Rolled` <|.. `DndCheck.OfAbility`
    `DndCheck.Rolled` <|.. `DndCheck.OfSkill`
    `DndCheck` <|.. `DndCheck.AgainstFeature`
    `DndCheck` <|.. `DndCheck.Rolled`
    `FeatureCheck` <|.. `FeatureCheck.OfAbility`
    `FeatureCheck` <|.. `FeatureCheck.WithSkill`
    `DndCheck.AgainstFeature` --> `Dc` : dc
    `DndCheck.OfAbility` --> `Dc` : dc
    `DndCheck.OfSkill` --> `Dc` : dc
    `DndCheck` --> `Dc` : dc
```
