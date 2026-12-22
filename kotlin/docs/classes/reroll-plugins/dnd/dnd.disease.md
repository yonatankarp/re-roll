# `dnd.disease`

The classes of `com.yonatankarp.reroll.dnd.disease`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Disease` {
        <<data>>
        +catchers: Set#lt;Monster.CreatureType#gt;?
        +caught: Disease.Save?
        +fight: Disease.Fight?
        +id: ContentId
        +immuneSpecies: Set#lt;String#gt;
        +onsetDice: DiceExpression?
        +onsetRests: Int
        +symptoms: Disease.Symptoms
    }
    class `Disease.Fight` {
        <<data>>
        +cureAt: Int?
        +cureAtZero: Boolean
        +failExhaustion: Boolean
        +save: Disease.Save
        +streak: Boolean
        +successLessens: Boolean
    }
    class `Disease.Laughter` {
        <<data>>
        +damage: DiceExpression
        +save: Disease.Save
        +type: DamageType
    }
    class `Disease.Save` {
        <<data>>
        +ability: Ability
        +dc: Dc
    }
    class `Disease.Symptoms` {
        <<data>>
        +blinded: Boolean
        +exhaustion: Int
        +halfHitDice: Boolean
        +holdsExhaustion: Boolean
        +keepExhaustion: Boolean
        +laughter: Disease.Laughter?
        +noRestHealing: Boolean
    }
    `Disease.Fight` --> `Disease.Save` : save
    `Disease.Laughter` --> `Disease.Save` : save
    `Disease.Symptoms` --> `Disease.Laughter` : laughter
    `Disease` *-- `Disease.Fight` : fight
    `Disease` *-- `Disease.Save` : caught
    `Disease` *-- `Disease.Symptoms` : symptoms
```
