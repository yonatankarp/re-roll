# `dnd.action`

The classes of `com.yonatankarp.reroll.dnd.action`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Attack` {
        +bonus: Int
        +canCrit: Boolean
        +damage: List#lt;Damage#gt;
        +dealing(damage: List#lt;Damage#gt;) Attack
        +range: Attack.Range
    }
    class `Attack.Range` {
        +feet: Int
        +isMelee: Boolean
        +normal: Int?
    }
    class `Deed` {
        <<enum>>
        AttackRoll
        DamageDealt
        SpellCast
    }
    class `KnownAction` {
        +attack: Attack
        +cost: KnownAction.Cost
        +id: KnownAction.Id
    }
    class `KnownAction.Cost` {
        <<enum>>
        Action
        ActionAndSpellSlot
        ActionAndUse
    }
    class `KnownAction.Id` {
        <<sealed interface>>
        +isSpell: Boolean
        +thrownWeapon: ContentId?
    }
    class `KnownAction.Id.Cast` {
        <<data>>
        +spell: Spell.Id
    }
    class `KnownAction.Id.Printed` {
        <<data>>
        +index: Int
    }
    class `KnownAction.Id.Thrown` {
        <<data>>
        +weapon: ContentId
    }
    class `KnownAction.Id.UnarmedStrike` {
        <<data object>>
    }
    class `KnownAction.Id.Wielded` {
        <<data>>
        +weapon: ContentId
    }
    class `Tactic` {
        <<enum>>
        Dash
        Disengage
        Dodge
        Hide
    }
    `KnownAction.Id` <|.. `KnownAction.Id.Cast`
    `KnownAction.Id` <|.. `KnownAction.Id.Printed`
    `KnownAction.Id` <|.. `KnownAction.Id.Thrown`
    `KnownAction.Id` <|.. `KnownAction.Id.UnarmedStrike`
    `KnownAction.Id` <|.. `KnownAction.Id.Wielded`
    `Attack` *-- `Attack.Range` : range
    `KnownAction` *-- `KnownAction.Cost` : cost
    `KnownAction` *-- `KnownAction.Id` : id
    `KnownAction` --> `Attack` : attack
```
