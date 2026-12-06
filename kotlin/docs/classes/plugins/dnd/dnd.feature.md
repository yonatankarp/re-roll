# `dnd.feature`

The classes of `com.yonatankarp.reroll.dnd.feature`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Feat` {
        +grant: Feature?
    }
    class `Feature` {
        value Id(id: ContentId)
        +id: Feature.Id
        +passives: List#lt;Passive#gt;
    }
    class `Passive` {
        <<sealed interface>>
    }
    class `Passive.ArmorClassInArmor` {
        <<data>>
        +bonus: Int
    }
    class `Passive.CriticalRange` {
        <<data>>
        +from: D20Face
    }
    class `Passive.InspirationAfterRest` {
        <<data>>
        +rest: Rest
    }
    class `Passive.ProficiencyToInitiative` {
        <<data object>>
    }
    class `Passive.SavageAttacker` {
        <<data object>>
    }
    class `Passive.TwoWeaponFighting` {
        <<data object>>
    }
    `Passive` <|.. `Passive.ArmorClassInArmor`
    `Passive` <|.. `Passive.CriticalRange`
    `Passive` <|.. `Passive.InspirationAfterRest`
    `Passive` <|.. `Passive.ProficiencyToInitiative`
    `Passive` <|.. `Passive.SavageAttacker`
    `Passive` <|.. `Passive.TwoWeaponFighting`
    `Feat` --> `Feature` : grant
    `Feature` --> `Passive` : passives
```
