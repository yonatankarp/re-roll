# `dnd.damage`

The classes of `com.yonatankarp.reroll.dnd.damage`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Damage` {
        +amount: Amount
        +dealing(amount: Amount) Damage
        +type: DamageType
        +types: List#lt;DamageType#gt;
    }
    class `DamageResponse` {
        +None: DamageResponse$
        +mostTakenOf(types: List#lt;DamageType#gt;, nonmagicalAttack: Boolean) DamageType?
        +resisting(types: Set#lt;DamageType#gt;) DamageResponse
        +resistingAll() DamageResponse
        +resistsOrIsImmuneTo(type: DamageType) Boolean
        +taken(amount: Int, type: DamageType, nonmagicalAttack: Boolean) DamageTaken
        ~takenOnAverage(amount: Double, type: DamageType, nonmagicalAttack: Boolean) Double
    }
    class `DamageTaken` {
        <<sealed interface>>
    }
    class `DamageTaken.Healed` {
        <<data>>
        +amount: Int
    }
    class `DamageTaken.Hurt` {
        <<data>>
        +amount: Int
    }
    class `DamageType` {
        <<enum>>
        Acid
        Bludgeoning
        Cold
        Fire
        Force
        Lightning
        Necrotic
        Piercing
        Poison
        Psychic
        Radiant
        Slashing
        Thunder
    }
    `DamageTaken` <|.. `DamageTaken.Healed`
    `DamageTaken` <|.. `DamageTaken.Hurt`
    `DamageResponse` --> `DamageType` : absorbs, immunities, nonmagicalImmunities, nonmagicalResistances, resistances, vulnerabilities
    `Damage` --> `DamageType` : type, types
```
