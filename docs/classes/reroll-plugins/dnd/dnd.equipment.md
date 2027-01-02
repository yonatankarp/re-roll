# `dnd.equipment`

The classes of `com.yonatankarp.reroll.dnd.equipment`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Armor` {
        +armorClass(dexterityModifier: Int) Int
        +base: Int
        +dexterity: Armor.Dexterity
        +hampersStealth: Boolean
        +slows(strength: Ability.Score) Boolean
        +type: Armor.Type
        +unattuned() Armor
    }
    class `Armor.Dexterity` {
        <<sealed interface>>
        +allowed(modifier: Int)* Int
    }
    class `Armor.Dexterity.Added` {
        <<object>>
        +allowed(modifier: Int) Int
    }
    class `Armor.Dexterity.AddedUpTo` {
        +allowed(modifier: Int) Int
        +max: Int
    }
    class `Armor.Dexterity.Ignored` {
        <<object>>
        +allowed(modifier: Int) Int
    }
    class `Armor.Type` {
        <<enum>>
        Light
        Medium
        Heavy
    }
    class `ArmorTraining` {
        +covers(armor: Armor) Boolean
        +plus(other: ArmorTraining) ArmorTraining
        +shields: Boolean
        +types: Set#lt;Armor.Type#gt;
    }
    class `Item` {
        +artisan: Boolean
        +attunedBy: Item.AttunedBy?
        +attunement: Boolean
        +attunementBy: String?
        +bonusTo(to: Item.Bonus.To) Int
        +bonuses: List#lt;Item.Bonus#gt;
        +burnHours: Int?
        +burnsFor: Int?
        +category: Item.Category?
        +charges: Item.Charges?
        +componentPouch: Boolean
        +cost: Coins?
        +focus: Item.Focus?
        +fuel: Item.Fuel?
        +healing: Amount?
        +holding(spell: Spell) Item
        +kindles: Boolean
        +name: String
        +rarity: Item.Rarity?
        +resale: Coins?
        +sheds: Glow.Shining?
        +spell: Spell?
        +thrown: Item.Thrown?
        +toolAbility: Ability?
        +weight: Double?
    }
    class `Item.AttunedBy` {
        <<data>>
        +NoOne: Item.AttunedBy$
        +attunedTo: Set#lt;ContentId#gt;
        +classes: Set#lt;String#gt;
        +species: Set#lt;String#gt;
    }
    class `Item.Bonus` {
        <<data>>
        +amount: Int
        +to: Item.Bonus.To
    }
    class `Item.Bonus.To` {
        <<enum>>
        ArmorClass
        SavingThrows
    }
    class `Item.Category` {
        <<enum>>
        Adventuring
        Ammunition
        Explosive
        Focus
        Mount
        Pack
        Tack
        Treasure
        Vehicle
        Armor
        Potion
        Ring
        Rod
        Scroll
        Staff
        Wand
        Weapon
        WondrousItem
    }
    class `Item.Charges` {
        +lastCharge: Item.Charges.LastCharge
        +most: Int
        +regained: Amount
    }
    class `Item.Charges.LastCharge` {
        <<enum>>
        Nothing
        Destroys
    }
    class `Item.Focus` {
        <<enum>>
        Arcane
        Druidic
        Holy
        Instrument
    }
    class `Item.Fuel` {
        <<data>>
        +hours: Int
        +item: ContentId
    }
    class `Item.Rarity` {
        <<enum>>
        Common
        Uncommon
        Rare
        VeryRare
        Legendary
        Artifact
        Varies
    }
    class `Item.Thrown` {
        +creatureTypes: Set#lt;CreatureType#gt;
        +damage: Damage
        +dc: Formula
        +feet: Int
        +save: Ability
    }
    class `Shield` {
        +bonus: Int
        +unattuned() Shield
    }
    class `Weapon` {
        +abilityFor(abilities: AbilityScores, dexterous: Boolean) Ability
        +attack(abilities: AbilityScores, proficient: Boolean, twoHanded: Boolean, martialArts: Die?) Weapon.Attack
        +averageDamage: Double
        +baseDamage: Weapon.BaseDamage
        +category: Weapon.Category
        +isMonkWeapon: Boolean
        +magical: Boolean
        +mastery: Weapon.Mastery?
        +properties: Set#lt;Weapon.Property#gt;
        +thrown(abilities: AbilityScores, proficient: Boolean, martialArts: Die?) Weapon.Attack?
        +tooHeavyFor(abilities: AbilityScores) Boolean
        +unarmedStrike(abilities: AbilityScores, martialArts: Die?)$ Weapon.Attack
        +unattuned() Weapon
    }
    class `Weapon.Attack` {
        +ability: Ability
        +damage: Damage
        +normalRange: Int?
        +plus: Int
        +proficient: Boolean
        +range: Int
    }
    class `Weapon.BaseDamage` {
        <<sealed interface>>
        +average: Double
        +dealt(ability: Ability, larger: Boolean, atLeast: Die?, plus: Int)* Damage
    }
    class `Weapon.BaseDamage.Flat` {
        +average: Double
        +dealt(ability: Ability, larger: Boolean, atLeast: Die?, plus: Int) Damage
        +points: Int
        +type: DamageType
    }
    class `Weapon.BaseDamage.Rolled` {
        +average: Double
        +dealt(ability: Ability, larger: Boolean, atLeast: Die?, plus: Int) Damage
        +dice: DiceExpression
        +type: DamageType
    }
    class `Weapon.Category` {
        <<enum>>
        Simple
        Martial
    }
    class `Weapon.Mastery` {
        <<enum>>
        Cleave
        Graze
        Nick
        Push
        Sap
        Slow
        Topple
        Vex
    }
    class `Weapon.Plus` {
        <<data>>
        +NONE: Weapon.Plus$
        +attack: Int
        +damage: Int
    }
    class `Weapon.Property` {
        <<enum>>
        Ammunition
        Finesse
        Heavy
        Light
        Loading
        Reach
        Thrown
        TwoHanded
        Versatile
    }
    class `Weapon.Range` {
        +disadvantagePast: Int?
        +long: Int
    }
    class `WeaponTraining` {
        +categories: Set#lt;Weapon.Category#gt;
        +covers(weapon: Weapon) Boolean
    }
    `Armor.Dexterity` <|.. `Armor.Dexterity.AddedUpTo`
    `Armor.Dexterity` <|.. `Armor.Dexterity.Added`
    `Armor.Dexterity` <|.. `Armor.Dexterity.Ignored`
    `Weapon.BaseDamage` <|.. `Weapon.BaseDamage.Flat`
    `Weapon.BaseDamage` <|.. `Weapon.BaseDamage.Rolled`
    `ArmorTraining` --> `Armor.Type` : types
    `Armor` *-- `Armor.Dexterity` : dexterity
    `Armor` *-- `Armor.Type` : type
    `Item.Bonus` *-- `Item.Bonus.To` : to
    `Item.Charges` *-- `Item.Charges.LastCharge` : lastCharge
    `Item` *-- `Item.AttunedBy` : attunedBy
    `Item` *-- `Item.Bonus` : bonuses
    `Item` *-- `Item.Category` : category
    `Item` *-- `Item.Charges` : charges
    `Item` *-- `Item.Focus` : focus
    `Item` *-- `Item.Fuel` : fuel
    `Item` *-- `Item.Rarity` : rarity
    `Item` *-- `Item.Thrown` : thrown
    `WeaponTraining` --> `Weapon.Category` : categories
    `WeaponTraining` --> `Weapon.Property` : martialOnlyWith
    `Weapon` *-- `Weapon.BaseDamage` : baseDamage
    `Weapon` *-- `Weapon.Category` : category
    `Weapon` *-- `Weapon.Mastery` : mastery
    `Weapon` *-- `Weapon.Plus` : plus
    `Weapon` *-- `Weapon.Property` : properties
    `Weapon` *-- `Weapon.Range` : range
```
