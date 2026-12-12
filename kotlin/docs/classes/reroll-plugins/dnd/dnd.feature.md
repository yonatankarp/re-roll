# `dnd.feature`

The classes of `com.yonatankarp.reroll.dnd.feature`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Feat` {
        value Id(id: ContentId)
        +choices: List#lt;OriginChoice#gt;
        +grant: Feature?
        +id: Feat.Id
        +teachesSpells: Boolean
    }
    class `Feature` {
        value Id(id: ContentId)
        +activations: List#lt;Feature.Activation#gt;
        +id: Feature.Id
        +name: String
        +passives: List#lt;Passive#gt;
        +passivesWith(picked: Collection#lt;Feature.Variant#gt;) List#lt;Passive#gt;
        +uses: Feature.Uses?
        +variants: List#lt;Feature.Variant#gt;
    }
    class `Feature.Activation` {
        +cost: Feature.Activation.Cost
        +effect: Feature.Activation.Effect
        +label: String?
        +reaches: Feature.Activation.Reach
        +spends: Pool?
    }
    class `Feature.Activation.Cost` {
        <<enum>>
        Action
        BonusAction
        Free
    }
    class `Feature.Activation.Effect` {
        <<sealed interface>>
    }
    class `Feature.Activation.Effect.ExtraAction` {
        <<data object>>
    }
    class `Feature.Activation.Effect.Heal` {
        +amount: Amount
    }
    class `Feature.Activation.Effect.Lasting` {
        +changes: List#lt;Feature.Activation.Effect.Lasting.Change#gt;
        +endsConcentration: Boolean
        +extended: Boolean
        +minutes: Int
    }
    class `Feature.Activation.Effect.Lasting.Change` {
        <<sealed interface>>
    }
    class `Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks` {
        <<data>>
        +ability: Ability
    }
    class `Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves` {
        <<data>>
        +ability: Ability
    }
    class `Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks` {
        <<data object>>
    }
    class `Feature.Activation.Effect.Lasting.Change.DamageBonus` {
        +ability: Ability
        +bonus: Formula
    }
    class `Feature.Activation.Effect.Lasting.Change.NoSpells` {
        <<data object>>
    }
    class `Feature.Activation.Effect.Lasting.Change.Resistance` {
        <<data>>
        +type: DamageType
    }
    class `Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus` {
        +bonus: Formula
    }
    class `Feature.Activation.Effect.SaveDamage` {
        +ability: Ability
        +damage: Damage
    }
    class `Feature.Activation.Effect.SharedHeal` {
        +amount: Amount
    }
    class `Feature.Activation.Effect.SteadyAim` {
        <<data object>>
    }
    class `Feature.Activation.Reach` {
        <<sealed interface>>
    }
    class `Feature.Activation.Reach.Ally` {
        <<data>>
        +feet: Int
    }
    class `Feature.Activation.Reach.BloodiedAllies` {
        <<data>>
        +count: Int
        +feet: Int
    }
    class `Feature.Activation.Reach.Foe` {
        <<data>>
        +feet: Int
    }
    class `Feature.Activation.Reach.Itself` {
        <<data object>>
    }
    class `Feature.Uses` {
        +most(numbers: Numbers) Int
        +pool: Pool
        +recharges: Map#lt;Rest, Feature.Uses.Recharge#gt;
    }
    class `Feature.Uses.Recharge` {
        <<enum>>
        One
        All
    }
    class `Feature.Variant` {
        +id: String
        +name: String
        +passives: List#lt;Passive#gt;
    }
    class `OriginChoice` {
        <<sealed interface>>
        +count: Int
        +id: String
    }
    class `OriginChoice.Feat` {
        +count: Int
        +feats: List#lt;Feat#gt;
        +id: String
    }
    class `OriginChoice.Lineage` {
        +count: Int
        +id: String
        +lineages: List#lt;Feature#gt;
    }
    class `OriginChoice.Skills` {
        +count: Int
        +from: List#lt;Skill#gt;
        +id: String
    }
    class `OriginChoice.SpellAbility` {
        +count: Int
        +from: List#lt;Ability#gt;
        +id: String
    }
    class `Passive` {
        <<sealed interface>>
    }
    class `Passive.AdvantageOnChecks` {
        <<data>>
        +skill: Skill
    }
    class `Passive.ArmorClassInArmor` {
        <<data>>
        +bonus: Int
    }
    class `Passive.ArmorTraining` {
        +types: Set#lt;Armor.Type#gt;
    }
    class `Passive.BonusTactics` {
        +tactics: Set#lt;Tactic#gt;
    }
    class `Passive.CantripRider` {
        +damage: Formula?
        +range: Formula?
    }
    class `Passive.CheckBonus` {
        +bonus: Formula
        +skill: Skill
    }
    class `Passive.ClimbSpeed` {
        <<data object>>
    }
    class `Passive.CriticalRange` {
        <<data>>
        +from: D20Face
    }
    class `Passive.Darkvision` {
        <<data>>
        +feet: Int
    }
    class `Passive.FreeCasts` {
        +pool: Pool
        +spells: Set#lt;Spell.Id#gt;
    }
    class `Passive.HitPointPerLevel` {
        <<data object>>
    }
    class `Passive.InitiativeAdvantage` {
        <<data object>>
    }
    class `Passive.InitiativeSwap` {
        <<data object>>
    }
    class `Passive.InspirationAfterRest` {
        <<data>>
        +rest: Rest
    }
    class `Passive.JumpsByDexterity` {
        <<data object>>
    }
    class `Passive.MartialTraining` {
        <<data object>>
    }
    class `Passive.PotentCantrip` {
        <<data object>>
    }
    class `Passive.PreparedSpells` {
        +spells: List#lt;Spell#gt;
    }
    class `Passive.ProficiencyToInitiative` {
        <<data object>>
    }
    class `Passive.RescuedCheck` {
        <<data>>
        +dice: DiceExpression
        +pool: Pool
    }
    class `Passive.Resistance` {
        <<data>>
        +type: DamageType
    }
    class `Passive.SavageAttacker` {
        <<data object>>
    }
    class `Passive.SlotHealing` {
        +bonus: Formula
    }
    class `Passive.SlotRecovery` {
        +budget: Formula
        +pool: Pool
    }
    class `Passive.SneakAttack` {
        +dice: Amount.Rolled
    }
    class `Passive.SpeedBonus` {
        <<data>>
        +feet: Int
    }
    class `Passive.TwoWeaponFighting` {
        <<data object>>
    }
    class `Passive.UnarmoredDefense` {
        <<data>>
        +added: List#lt;Ability#gt;
        +base: Int
        +withShield: Boolean
    }
    class `Pool` {
        <<value>>
        +name: String
        +of(name: String)$ Pool
        +parse(name: String)$ Pool?
    }
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.DamageBonus`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.NoSpells`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.Resistance`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.ExtraAction`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Heal`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Lasting`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SaveDamage`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SharedHeal`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SteadyAim`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Ally`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.BloodiedAllies`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Foe`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Itself`
    `OriginChoice` <|.. `OriginChoice.Feat`
    `OriginChoice` <|.. `OriginChoice.Lineage`
    `OriginChoice` <|.. `OriginChoice.Skills`
    `OriginChoice` <|.. `OriginChoice.SpellAbility`
    `Passive` <|.. `Passive.AdvantageOnChecks`
    `Passive` <|.. `Passive.ArmorClassInArmor`
    `Passive` <|.. `Passive.ArmorTraining`
    `Passive` <|.. `Passive.BonusTactics`
    `Passive` <|.. `Passive.CantripRider`
    `Passive` <|.. `Passive.CheckBonus`
    `Passive` <|.. `Passive.ClimbSpeed`
    `Passive` <|.. `Passive.CriticalRange`
    `Passive` <|.. `Passive.Darkvision`
    `Passive` <|.. `Passive.FreeCasts`
    `Passive` <|.. `Passive.HitPointPerLevel`
    `Passive` <|.. `Passive.InitiativeAdvantage`
    `Passive` <|.. `Passive.InitiativeSwap`
    `Passive` <|.. `Passive.InspirationAfterRest`
    `Passive` <|.. `Passive.JumpsByDexterity`
    `Passive` <|.. `Passive.MartialTraining`
    `Passive` <|.. `Passive.PotentCantrip`
    `Passive` <|.. `Passive.PreparedSpells`
    `Passive` <|.. `Passive.ProficiencyToInitiative`
    `Passive` <|.. `Passive.RescuedCheck`
    `Passive` <|.. `Passive.Resistance`
    `Passive` <|.. `Passive.SavageAttacker`
    `Passive` <|.. `Passive.SlotHealing`
    `Passive` <|.. `Passive.SlotRecovery`
    `Passive` <|.. `Passive.SneakAttack`
    `Passive` <|.. `Passive.SpeedBonus`
    `Passive` <|.. `Passive.TwoWeaponFighting`
    `Passive` <|.. `Passive.UnarmoredDefense`
    `Feat` --> `Feature` : grant
    `Feat` --> `OriginChoice` : choices
    `Feature.Activation.Effect.Lasting` *-- `Feature.Activation.Effect.Lasting.Change` : changes
    `Feature.Activation` *-- `Feature.Activation.Cost` : cost
    `Feature.Activation` *-- `Feature.Activation.Effect` : effect
    `Feature.Activation` *-- `Feature.Activation.Reach` : reaches
    `Feature.Activation` --> `Pool` : spends
    `Feature.Uses` *-- `Feature.Uses.Recharge` : recharges
    `Feature.Uses` --> `Pool` : pool
    `Feature.Variant` --> `Passive` : passives
    `Feature` *-- `Feature.Activation` : activations
    `Feature` *-- `Feature.Uses` : uses
    `Feature` *-- `Feature.Variant` : variants
    `Feature` --> `Passive` : passives
    `OriginChoice.Feat` --> `Feat` : feats
    `OriginChoice.Lineage` --> `Feature` : lineages
    `Passive.FreeCasts` --> `Pool` : pool
    `Passive.RescuedCheck` --> `Pool` : pool
    `Passive.SlotRecovery` --> `Pool` : pool
```
