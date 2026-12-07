# `dnd.yaml`

The classes of `com.yonatankarp.reroll.dnd.yaml`, in `adapters/output/dnd-files`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Aim` {
        <<sealed interface>>
    }
    class `Aim.Area` {
        +feet: Int
        +radius: Int
    }
    class `Aim.Creatures` {
        +count: Int
        +feet: Int
        +side: Spell.Side
    }
    class `Aim.Itself` {
        <<data object>>
    }
    class `AmountShapes` {
        <<object>>
        +flat(amount: Yaml?) Int?
        +formulaOfTermAlone(formula: Yaml?, kind: String) Boolean
        +termAlone(amount: Yaml?, kind: String) Boolean
    }
    class `BackgroundEntry` {
        +abilities: List#lt;Ability#gt;
        +feat: ContentId?
        +id: ContentId
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +skills: List#lt;Skill#gt;
        +tool: String?
    }
    class `Cast` {
        +aim: Aim
        +darts: Int?
        +resolved: SpellResolved
        +slot: Boolean
        +time: Spell.CastingTime
    }
    class `ClassEntry` {
        +armorTraining: ArmorTraining
        +hitDie: CharacterClass.HitDie
        +id: ContentId
        +levels: List#lt;ClassEntry.AtLevel#gt;
        +notPlayed: List#lt;NotPlayedYet#gt;
        +pactMagic: Boolean
        +primaryAbilities: List#lt;Ability#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +savingThrows: List#lt;Ability#gt;
        +spellcastingAbility: Ability?
        +tools: List#lt;ContentId#gt;
        +weaponTraining: WeaponTraining
    }
    class `ClassEntry.AtLevel` {
        +choices: List#lt;CharacterClass.Choice#gt;
        +grants: List#lt;ContentId#gt;
        +level: Level
        +scaling: Map#lt;ScalingKey, Int#gt;
        +slots: SpellSlots
    }
    class `CostPart` {
        +pool: Pool?
        +turn: Feature.Activation.Cost?
    }
    class `DiceDamage` {
        +dice: DiceExpression
        +type: DamageType
    }
    class `DndEntry` {
        <<sealed interface>>
        +notPlayed: List#lt;NotPlayedYet#gt;
    }
    class `DndFiles` {
        <<object>>
        +check(check: Yaml) Decoded#lt;DndCheck#gt;
        +effect(name: String, args: Yaml) Decoded#lt;DndEffect#gt;?
        +encounter(encounter: Yaml.Mapping) Decoded#lt;DndEncounter#gt;
        +entry(folder: String, item: Yaml) Decoded#lt;DndEntry#gt;
        +predicate(name: String, args: Yaml) Decoded#lt;DndPredicate#gt;?
    }
    class `EquipmentEntry` {
        +gear: EquipmentEntry.Gear?
        +id: ContentId
        +item: Item
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `EquipmentEntry.Gear` {
        <<sealed interface>>
    }
    class `EquipmentEntry.Gear.Held` {
        +shield: Shield
    }
    class `EquipmentEntry.Gear.Wielded` {
        +weapon: Weapon
    }
    class `EquipmentEntry.Gear.Worn` {
        +armor: Armor
    }
    class `FeatEntry` {
        +category: FeatEntry.Category?
        +grants: List#lt;ContentId#gt;
        +id: ContentId
        +notPlayed: List#lt;NotPlayedYet#gt;
        +questions: List#lt;OriginQuestion#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +teachesSpells: Boolean
    }
    class `FeatEntry.Category` {
        <<enum>>
        Origin
        General
        FightingStyle
        EpicBoon
    }
    class `FeatureEntry` {
        +activations: List#lt;Feature.Activation#gt;
        +id: ContentId
        +name: String
        +notPlayed: List#lt;NotPlayedYet#gt;
        +passives: List#lt;Passive#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +spells: Map#lt;Level, List#lt;ContentId#gt;#gt;
        +uses: Feature.Uses?
        +variants: List#lt;Feature.Variant#gt;
    }
    class `Found` {
        +flaws: List#lt;Flaw#gt;
        +notPlayed: List#lt;NotPlayedYet#gt;
    }
    class `Gift` {
        <<sealed interface>>
    }
    class `Gift.Bonuses` {
        +bonuses: List#lt;RollBonus#gt;
    }
    class `Gift.Cures` {
        +cure: Spell.Resolution.Automatic.Cure
    }
    class `Gift.Darts` {
        +damage: Damage
    }
    class `Gift.Heals` {
        +dice: DiceExpression
    }
    class `Gift.Toughens` {
        +toughness: Spell.Resolution.Automatic.Toughness
    }
    class `Gift.Wards` {
        +ward: Spell.Resolution.Automatic.Ward
    }
    class `Given` {
        <<sealed interface>>
    }
    class `Given.ArmorBonus` {
        +bonus: Int
    }
    class `Given.BaseArmor` {
        +base: Int
    }
    class `Given.MaxHp` {
        +points: Int
    }
    class `Given.Roll` {
        +bonus: RollBonus
    }
    class `Gold` {
        <<object>>
        +price: Function3#lt;Yaml?, String, Found, Coins?#gt;
        +whole(least: Int) Function3#lt;Yaml?, String, Found, Coins?#gt;
    }
    class `Keys` {
        +allPlayed: Boolean
        +entry(item: Yaml, keys: Function1#lt;Keys, T?#gt;)$ Decoded#lt;T#gt;
        +has(key: String) Boolean
        +leaveTheRest() Unit
        +map(keys: Function1#lt;Keys, T?#gt;)$ Function3#lt;Yaml?, String, Found, T?#gt;
        +notPlayed(keys: Array#lt;out String#gt;) Unit
        +notPlayedSoFar: List#lt;NotPlayedYet#gt;
        +notPlayedWhenTrue(keys: Array#lt;out String#gt;) Unit
        +optional(key: String, reads: Function3#lt;Yaml?, String, Found, T?#gt;) T?
        +refuse(key: String, problem: Problem) Nothing?
        +refuseWhole(problem: Problem) Nothing?
        +required(key: String, reads: Function3#lt;Yaml?, String, Found, T?#gt;) T?
        +tellAt(key: String, piece: String) Nothing?
        +tellWhole(piece: String) Nothing?
        +written(key: String) Yaml?
    }
    class `KnownKinds` {
        <<object>>
        +choices: Set#lt;String#gt;
        +effects: Set#lt;String#gt;
        +modifiers: Set#lt;String#gt;
        +passives: Set#lt;String#gt;
        +resolutions: Set#lt;String#gt;
    }
    class `Lasts` {
        <<sealed interface>>
    }
    class `Lasts.Concentration` {
        <<data>>
        +minutes: Double
    }
    class `Lasts.Described` {
        <<data object>>
    }
    class `Lasts.Instant` {
        <<data object>>
    }
    class `Lasts.Minutes` {
        <<data object>>
    }
    class `Lasts.Until` {
        <<data>>
        +moment: String
    }
    class `Leaf` {
        <<sealed interface>>
    }
    class `Leaf.ExtraAction` {
        <<data object>>
    }
    class `Leaf.Heal` {
        +effect: Feature.Activation.Effect
    }
    class `Leaf.NextAttackAdvantage` {
        <<data object>>
    }
    class `Leaf.NoMoving` {
        <<data object>>
    }
    class `MonsterEntry` {
        +id: ContentId
        +monster: Monster?
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `MonsterTrait` {
        <<sealed interface>>
    }
    class `MonsterTrait.Absorbs` {
        <<data>>
        +types: Set#lt;DamageType#gt;
    }
    class `MonsterTrait.AdvantageDamage` {
        <<data>>
        +dice: DiceExpression
    }
    class `MonsterTrait.BonusTactics` {
        <<data>>
        +tactics: Set#lt;Tactic#gt;
    }
    class `MonsterTrait.ImmuneTo` {
        <<data>>
        +type: DamageType
    }
    class `MonsterTrait.Resists` {
        <<data>>
        +type: DamageType
    }
    class `MonsterTrait.VulnerableTo` {
        <<data>>
        +type: DamageType
    }
    class `NotPlayedYet` {
        <<data>>
        +at: String
        +piece: String
    }
    class `OriginQuestion` {
        <<sealed interface>>
        +references: List#lt;ContentId#gt;
    }
    class `OriginQuestion.Asked` {
        +choice: OriginChoice
        +references: List#lt;ContentId#gt;
    }
    class `OriginQuestion.Lineage` {
        +options: List#lt;ContentId#gt;
        +references: List#lt;ContentId#gt;
    }
    class `OriginQuestion.OriginFeat` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `Part` {
        <<sealed interface>>
    }
    class `Part.Cure` {
        +conditions: Set#lt;Condition#gt;
    }
    class `Part.FlatHeal` {
        +points: Int
    }
    class `Part.Heal` {
        +dice: DiceExpression
    }
    class `Part.Lasting` {
        +lasts: Lasts
        +modifier: Given
    }
    class `PregenEntry` {
        +background: ContentId
        +backgroundIncrease: Map#lt;Ability, Int#gt;
        +base: AbilityScores
        +equipment: List#lt;ContentId#gt;
        +id: ContentId
        +levels: List#lt;PregenEntry.Level#gt;
        +name: String
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +species: ContentId
    }
    class `PregenEntry.Answer` {
        <<sealed interface>>
        +references: List#lt;ContentId#gt;
    }
    class `PregenEntry.Answer.Expertise` {
        +references: List#lt;ContentId#gt;
        +skills: Set#lt;Skill#gt;
    }
    class `PregenEntry.Answer.Feats` {
        +feats: List#lt;ContentId#gt;
        +references: List#lt;ContentId#gt;
    }
    class `PregenEntry.Answer.Skills` {
        +references: List#lt;ContentId#gt;
        +skills: Set#lt;Skill#gt;
    }
    class `PregenEntry.Answer.Spells` {
        +references: List#lt;ContentId#gt;
        +spells: List#lt;ContentId#gt;
    }
    class `PregenEntry.Answer.Variant` {
        +feature: ContentId
        +references: List#lt;ContentId#gt;
        +variant: String
    }
    class `PregenEntry.Answer.WeaponMastery` {
        +references: List#lt;ContentId#gt;
        +weapons: Set#lt;ContentId#gt;
    }
    class `PregenEntry.Level` {
        +answers: List#lt;PregenEntry.Answer#gt;
        +characterClass: ContentId
        +hitPointGain: Int
        +references: List#lt;ContentId#gt;
    }
    class `PrintedAction` {
        +attackWithTheAction: Boolean
        +played: Monster.Action?
    }
    class `Resolved` {
        <<sealed interface>>
    }
    class `Resolved.Effects` {
        +leaves: List#lt;Leaf#gt;
    }
    class `Resolved.Save` {
        +effect: Feature.Activation.Effect.SaveDamage
    }
    class `SpeciesEntry` {
        +id: ContentId
        +notPlayed: List#lt;NotPlayedYet#gt;
        +questions: List#lt;OriginQuestion#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +speed: Int
        +traits: List#lt;ContentId#gt;
    }
    class `SpellAmounts` {
        <<object>>
        +baseAndDexterity(formula: Yaml) Int?
        +diceAlone(amount: Yaml) DiceExpression?
        +diceAndSpellcastingModifier(amount: Yaml) DiceExpression?
    }
    class `SpellEntry` {
        +classes: List#lt;ContentId#gt;
        +id: ContentId
        +level: Spell.Level
        +name: String
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +spell: Spell?
    }
    class `SpellResolved` {
        <<sealed interface>>
    }
    class `SpellResolved.Attack` {
        +damage: DiceDamage
        +halvesOnAMiss: Boolean
        +onHit: Spell.Resolution.Attack.OnHit?
    }
    class `SpellResolved.Automatic` {
        +gives: Gift
    }
    class `SpellResolved.SaveAffliction` {
        +ability: Ability
        +afflicts: Spell.Resolution.Save.OnFail.Afflicts
    }
    class `SpellResolved.SaveDamage` {
        +ability: Ability
        +damage: DiceDamage
    }
    class `Step` {
        <<sealed interface>>
        +word: String
    }
    class `Step.AddDice` {
        +dice: DiceExpression
        +word: String
    }
    class `Step.AddTargets` {
        +count: Int
        +word: String
    }
    class `Steps` {
        +cantripDice(level: Spell.Level) DiceExpression?
        +tellUntaken(keys: Keys) Unit
        +upcastDice(level: Spell.Level) DiceExpression?
        +upcastTargets(level: Spell.Level) Int
    }
    class `SubclassEntry` {
        +characterClass: ContentId
        +grants: Map#lt;Level, List#lt;ContentId#gt;#gt;
        +id: ContentId
        +name: String
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `UnplayedEntry` {
        +id: ContentId
        +notPlayed: List#lt;NotPlayedYet#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `Values` {
        <<object>>
        +checked(reads: Function3#lt;Yaml?, String, Found, T?#gt;) Function3#lt;Yaml?, String, Found, Yaml?#gt;
        +contentId: Function3#lt;Yaml?, String, Found, ContentId?#gt;
        +dice: Function3#lt;Yaml?, String, Found, DiceExpression?#gt;
        +list(item: Function3#lt;Yaml?, String, Found, T?#gt;, atLeastOne: Boolean) Function3#lt;Yaml?, String, Found, List#lt;T#gt;?#gt;
        +oneOf(options: Map#lt;String, T#gt;) Function3#lt;Yaml?, String, Found, T?#gt;
        +oneOf(options: Map#lt;String, T#gt;, unplayed: Set#lt;String#gt;) Function3#lt;Yaml?, String, Found, T?#gt;
        +text: Function3#lt;Yaml?, String, Found, String?#gt;
        +trueOrFalse: Function3#lt;Yaml?, String, Found, Boolean?#gt;
        +whole(least: Int, most: Int?) Function3#lt;Yaml?, String, Found, Int?#gt;
        +words: Function3#lt;Yaml?, String, Found, String?#gt;
    }
    class `Words` {
        <<object>>
        +abilities: Map#lt;String, Ability#gt;
        +armorTypes: Map#lt;String, Armor.Type#gt;
        +conditions: Map#lt;String, Condition#gt;
        +damageTypes: Map#lt;String, DamageType#gt;
        +hitDice: Map#lt;String, CharacterClass.HitDie#gt;
        +masteries: Map#lt;String, Weapon.Mastery#gt;
        +skills: Map#lt;String, Skill#gt;
        +unplayedWeaponProperties: Set#lt;String#gt;
        +weaponCategories: Map#lt;String, Weapon.Category#gt;
        +weaponProperties: Map#lt;String, Weapon.Property#gt;
    }
    `Aim` <|.. `Aim.Area`
    `Aim` <|.. `Aim.Creatures`
    `Aim` <|.. `Aim.Itself`
    `ContentEntry` <|.. `DndEntry`
    `DndEntry` <|.. `BackgroundEntry`
    `DndEntry` <|.. `ClassEntry`
    `DndEntry` <|.. `EquipmentEntry`
    `DndEntry` <|.. `FeatEntry`
    `DndEntry` <|.. `FeatureEntry`
    `DndEntry` <|.. `MonsterEntry`
    `DndEntry` <|.. `PregenEntry`
    `DndEntry` <|.. `SpeciesEntry`
    `DndEntry` <|.. `SpellEntry`
    `DndEntry` <|.. `SubclassEntry`
    `DndEntry` <|.. `UnplayedEntry`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Held`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Wielded`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Worn`
    `Gift` <|.. `Gift.Bonuses`
    `Gift` <|.. `Gift.Cures`
    `Gift` <|.. `Gift.Darts`
    `Gift` <|.. `Gift.Heals`
    `Gift` <|.. `Gift.Toughens`
    `Gift` <|.. `Gift.Wards`
    `Given` <|.. `Given.ArmorBonus`
    `Given` <|.. `Given.BaseArmor`
    `Given` <|.. `Given.MaxHp`
    `Given` <|.. `Given.Roll`
    `Lasts` <|.. `Lasts.Concentration`
    `Lasts` <|.. `Lasts.Described`
    `Lasts` <|.. `Lasts.Instant`
    `Lasts` <|.. `Lasts.Minutes`
    `Lasts` <|.. `Lasts.Until`
    `Leaf` <|.. `Leaf.ExtraAction`
    `Leaf` <|.. `Leaf.Heal`
    `Leaf` <|.. `Leaf.NextAttackAdvantage`
    `Leaf` <|.. `Leaf.NoMoving`
    `MonsterTrait` <|.. `MonsterTrait.Absorbs`
    `MonsterTrait` <|.. `MonsterTrait.AdvantageDamage`
    `MonsterTrait` <|.. `MonsterTrait.BonusTactics`
    `MonsterTrait` <|.. `MonsterTrait.ImmuneTo`
    `MonsterTrait` <|.. `MonsterTrait.Resists`
    `MonsterTrait` <|.. `MonsterTrait.VulnerableTo`
    `OriginQuestion` <|.. `OriginQuestion.Asked`
    `OriginQuestion` <|.. `OriginQuestion.Lineage`
    `OriginQuestion` <|.. `OriginQuestion.OriginFeat`
    `Part` <|.. `Part.Cure`
    `Part` <|.. `Part.FlatHeal`
    `Part` <|.. `Part.Heal`
    `Part` <|.. `Part.Lasting`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Expertise`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Feats`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Skills`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Spells`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Variant`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.WeaponMastery`
    `Resolved` <|.. `Resolved.Effects`
    `Resolved` <|.. `Resolved.Save`
    `SpellResolved` <|.. `SpellResolved.Attack`
    `SpellResolved` <|.. `SpellResolved.Automatic`
    `SpellResolved` <|.. `SpellResolved.SaveAffliction`
    `SpellResolved` <|.. `SpellResolved.SaveDamage`
    `Step` <|.. `Step.AddDice`
    `Step` <|.. `Step.AddTargets`
    `StoryFiles` <|.. `DndFiles` : StoryFiles#lt;DndEffect, DndPredicate, DndCheck, DndEncounter#gt;
    `SystemFiles` <|.. `DndFiles` : SystemFiles#lt;DndEntry#gt;
    `BackgroundEntry` --> `NotPlayedYet` : notPlayed
    `Cast` --> `Aim` : aim
    `Cast` --> `SpellResolved` : resolved
    `ClassEntry` *-- `ClassEntry.AtLevel` : levels
    `ClassEntry` --> `NotPlayedYet` : notPlayed
    `DndEntry` --> `NotPlayedYet` : notPlayed
    `EquipmentEntry` *-- `EquipmentEntry.Gear` : gear
    `EquipmentEntry` --> `NotPlayedYet` : notPlayed
    `FeatEntry` *-- `FeatEntry.Category` : category
    `FeatEntry` --> `NotPlayedYet` : notPlayed
    `FeatEntry` --> `OriginQuestion` : questions
    `FeatureEntry` --> `NotPlayedYet` : notPlayed
    `Found` --> `NotPlayedYet` : notPlayed
    `Gold` --> `Found` : price
    `Keys` --> `Found` : found
    `Keys` --> `NotPlayedYet` : notPlayedSoFar
    `MonsterEntry` --> `NotPlayedYet` : notPlayed
    `Part.Lasting` --> `Given` : modifier
    `Part.Lasting` --> `Lasts` : lasts
    `PregenEntry.Level` --> `PregenEntry.Answer` : answers
    `PregenEntry` *-- `PregenEntry.Level` : levels
    `PregenEntry` --> `NotPlayedYet` : notPlayed
    `Resolved.Effects` --> `Leaf` : leaves
    `SpeciesEntry` --> `NotPlayedYet` : notPlayed
    `SpeciesEntry` --> `OriginQuestion` : questions
    `SpellEntry` --> `NotPlayedYet` : notPlayed
    `SpellResolved.Attack` --> `DiceDamage` : damage
    `SpellResolved.Automatic` --> `Gift` : gives
    `SpellResolved.SaveDamage` --> `DiceDamage` : damage
    `Steps` --> `Step` : cantrip, taken, upcast
    `SubclassEntry` --> `NotPlayedYet` : notPlayed
    `UnplayedEntry` --> `NotPlayedYet` : notPlayed
    `Values` --> `Found` : contentId, dice, text, trueOrFalse, words
```
