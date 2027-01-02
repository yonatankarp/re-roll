# `dnd.feature`

The classes of `com.yonatankarp.reroll.dnd.feature`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Feat` {
        value Id(id: ContentId)
        +abilityIncrease: Set#lt;Ability#gt;
        +choices: List#lt;OriginChoice#gt;
        +grant: Feature?
        +id: Feat.Id
        +increases: Int
        +prerequisite: Feat.Prerequisite
        +repeatable: Boolean
        +requires: List#lt;ContentId#gt;
        +teachesSpells: Boolean
    }
    class `Feat.Prerequisite` {
        <<sealed interface>>
        +NONE: Feat.Prerequisite$
        +metBy(level: Level, abilities: AbilityScores, casts: Boolean)* Boolean
    }
    class `Feat.Prerequisite.Checked` {
        +metBy(level: Level, abilities: AbilityScores, casts: Boolean) Boolean
    }
    class `Feat.Prerequisite.Minimum` {
        +metBy(scores: AbilityScores) Boolean
    }
    class `Feat.Prerequisite.Unchecked` {
        <<data object>>
        +metBy(level: Level, abilities: AbilityScores, casts: Boolean) Boolean
    }
    class `Feature` {
        value Id(id: ContentId)
        +activations: List#lt;Feature.Activation#gt;
        +id: Feature.Id
        +name: String
        +passives: List#lt;Passive#gt;
        +passivesWith(picked: Collection#lt;Feature.Variant#gt;) List#lt;Passive#gt;
        +starts: Level
        +uses: Feature.Uses?
        +variants: List#lt;Feature.Variant#gt;
    }
    class `Feature.Activation` {
        +cost: Feature.Activation.Cost
        +effect: Feature.Activation.Effect
        +insteadOf: Pool?
        +label: String?
        +magic: Boolean
        +reaches: Feature.Activation.Reach
        +spends: List#lt;Feature.Activation.Spend#gt;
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
    class `Feature.Activation.Effect.EndConditions` {
        +conditions: Set#lt;Condition#gt;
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
        +minutes: Int?
        +untilNextTurn: Boolean
    }
    class `Feature.Activation.Effect.Lasting.Change` {
        <<sealed interface>>
    }
    class `Feature.Activation.Effect.Lasting.Change.AdvantageOnAttacks` {
        <<data>>
        +ability: Ability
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
    class `Feature.Activation.Effect.Lasting.Change.OpenToAttacks` {
        <<data object>>
    }
    class `Feature.Activation.Effect.Lasting.Change.Resistance` {
        <<data>>
        +type: DamageType
    }
    class `Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus` {
        +bonus: Formula
    }
    class `Feature.Activation.Effect.Lasting.Change.UntilNextTurn` {
        <<sealed interface>>
    }
    class `Feature.Activation.Effect.PoolHeal` {
        <<data>>
        +pool: Pool
    }
    class `Feature.Activation.Effect.Regain` {
        <<data>>
        +regained: Feature.Activation.Effect.Regain.Regained
    }
    class `Feature.Activation.Effect.Regain.Regained` {
        <<sealed interface>>
    }
    class `Feature.Activation.Effect.Regain.Regained.Slot` {
        <<data>>
        +level: Int
    }
    class `Feature.Activation.Effect.Regain.Regained.Use` {
        <<data>>
        +pool: Pool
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
    class `Feature.Activation.Effect.Tactics` {
        +tactics: Set#lt;Tactic#gt;
    }
    class `Feature.Activation.Effect.TempHp` {
        +amount: Amount
    }
    class `Feature.Activation.Effect.UnarmedStrike` {
        <<data object>>
    }
    class `Feature.Activation.Reach` {
        <<sealed interface>>
    }
    class `Feature.Activation.Reach.Ally` {
        <<data>>
        +feet: Int
        +notSelf: Boolean
        +seen: Boolean
    }
    class `Feature.Activation.Reach.BloodiedAllies` {
        <<data>>
        +count: Int
        +feet: Int
        +notSelf: Boolean
        +seen: Boolean
    }
    class `Feature.Activation.Reach.Foe` {
        <<data>>
        +feet: Int
        +seen: Boolean
    }
    class `Feature.Activation.Reach.Itself` {
        <<data object>>
    }
    class `Feature.Activation.Spend` {
        <<data>>
        +count: Int
        +pool: Pool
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
        +summary: PassiveSummary
    }
    class `Passive.AdvantageOnChecks` {
        <<data>>
        +skill: Skill
        +summary: PassiveSummary
    }
    class `Passive.AnyScroll` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.ArmorClassInArmor` {
        <<data>>
        +bonus: Int
        +summary: PassiveSummary
    }
    class `Passive.ArmorTraining` {
        +summary: PassiveSummary
        +types: Set#lt;Armor.Type#gt;
    }
    class `Passive.AttunementSlots` {
        <<data>>
        +count: Int
        +summary: PassiveSummary
    }
    class `Passive.BloodiedHealing` {
        +hp: Formula
        +summary: PassiveSummary
    }
    class `Passive.BonusTactics` {
        +summary: PassiveSummary
        +tactics: Set#lt;Tactic#gt;
    }
    class `Passive.CantripRider` {
        +damage: Formula?
        +list: ContentId
        +range: Formula?
        +summary: PassiveSummary
    }
    class `Passive.CheckBonus` {
        +bonus: Formula
        +skill: Skill
        +summary: PassiveSummary
    }
    class `Passive.ClimbSpeed` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.CriticalRange` {
        <<data>>
        +from: D20Face
        +summary: PassiveSummary
    }
    class `Passive.CutsAHit` {
        +against: Set#lt;DamageType#gt;
        +amount: Amount
        +summary: PassiveSummary
    }
    class `Passive.Darkvision` {
        <<data>>
        +feet: Int
        +summary: PassiveSummary
    }
    class `Passive.DeathSaveAdvantage` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.DeathSaveTwenty` {
        <<data>>
        +from: D20Face
        +summary: PassiveSummary
    }
    class `Passive.Evasion` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.FreeCasts` {
        +pool: Pool
        +spells: Set#lt;Spell.Id#gt;
        +summary: PassiveSummary
    }
    class `Passive.HalvesAHit` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.HitPointPerLevel` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.HitRider` {
        +does: List#lt;Passive.HitRider.Does#gt;
        +feet: Int
        +largest: Size?
        +spends: Pool
        +summary: PassiveSummary
    }
    class `Passive.HitRider.Does` {
        <<sealed interface>>
    }
    class `Passive.HitRider.Does.Damage` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Passive.HitRider.Does.Prone` {
        <<data object>>
    }
    class `Passive.HitRider.Does.Slowed` {
        <<data object>>
    }
    class `Passive.InitiativeAdvantage` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.InitiativeSwap` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.InspirationAfterRest` {
        <<data>>
        +rest: Rest
        +summary: PassiveSummary
    }
    class `Passive.JumpsByDexterity` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.LightSensitive` {
        <<data>>
        +sensitivity: LightSensitivity
        +summary: PassiveSummary
    }
    class `Passive.Lucky` {
        <<data>>
        +spends: Pool
        +summary: PassiveSummary
        +tests: Set#lt;Passive.Lucky.Test#gt;
    }
    class `Passive.Lucky.Test` {
        <<enum>>
        Save
        Check
        Attack
        Attacked
    }
    class `Passive.MagicalAttacks` {
        <<data>>
        +summary: PassiveSummary
        +with: Passive.MagicalAttacks.Scope
    }
    class `Passive.MagicalAttacks.Scope` {
        <<enum>>
        Weapons
        UnarmedStrike
        NaturalWeapons
        Ammunition
        BowArrows
    }
    class `Passive.MarkDice` {
        <<data>>
        +dice: DiceExpression
        +spell: Spell.Id
        +summary: PassiveSummary
    }
    class `Passive.MartialArts` {
        <<data>>
        +die: ScalingKey
        +summary: PassiveSummary
    }
    class `Passive.MartialTraining` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.MovesThrough` {
        <<data>>
        +passage: Passage
        +summary: PassiveSummary
    }
    class `Passive.PotentCantrip` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.PreparedSpells` {
        +spells: List#lt;Spell#gt;
        +summary: PassiveSummary
    }
    class `Passive.ProficiencyToInitiative` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.ReplacesACut` {
        +cut: Passive.CutsAHit
        +of: Feature.Id
        +summary: PassiveSummary
    }
    class `Passive.RescuedCheck` {
        <<data>>
        +dice: DiceExpression
        +pool: Pool
        +summary: PassiveSummary
    }
    class `Passive.Resistance` {
        <<data>>
        +summary: PassiveSummary
        +type: DamageType
    }
    class `Passive.RollAgain` {
        <<data>>
        +seen: Boolean
        +spends: Pool
        +summary: PassiveSummary
    }
    class `Passive.SavageAttacker` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.SaveAdvantage` {
        +abilities: Set#lt;Ability#gt;
        +summary: PassiveSummary
        +unlessIncapacitated: Boolean
    }
    class `Passive.SaveAura` {
        +bonus: Formula
        +feet: Int
        +summary: PassiveSummary
        +wider: Passive.SaveAura.Wider?
    }
    class `Passive.SaveAura.Wider` {
        +characterClass: String
        +feet: Int
        +level: Int
    }
    class `Passive.SaveProficiency` {
        +abilities: Set#lt;Ability#gt;
        +summary: PassiveSummary
    }
    class `Passive.ShortRestEasesExhaustion` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.SlotHealing` {
        +bonus: Formula
        +summary: PassiveSummary
    }
    class `Passive.SlotRecovery` {
        +budget: Formula
        +pool: Pool
        +summary: PassiveSummary
    }
    class `Passive.SneakAttack` {
        +dice: Amount.Rolled
        +summary: PassiveSummary
    }
    class `Passive.SpeedBonus` {
        <<data>>
        +feet: Int
        +summary: PassiveSummary
    }
    class `Passive.StrikeBack` {
        <<data>>
        +does: Passive.StrikeBack.Does
        +feet: Int
        +seen: Boolean
        +spends: Pool?
        +summary: PassiveSummary
    }
    class `Passive.StrikeBack.Does` {
        <<sealed interface>>
    }
    class `Passive.StrikeBack.Does.Attack` {
        <<data object>>
    }
    class `Passive.StrikeBack.Does.Damage` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Passive.StudiedAttacks` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.SwimSpeed` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.ToolProficiency` {
        +summary: PassiveSummary
        +tools: Set#lt;ContentId#gt;
    }
    class `Passive.TurnInspiration` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.TwoWeaponFighting` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.UnarmoredDefense` {
        <<data>>
        +added: List#lt;Ability#gt;
        +base: Int
        +summary: PassiveSummary
        +withShield: Boolean
    }
    class `Passive.UnburdenedSpeed` {
        <<data>>
        +bonus: Formula
        +lostIn: Passive.UnburdenedSpeed.LostIn
        +summary: PassiveSummary
    }
    class `Passive.UnburdenedSpeed.LostIn` {
        <<enum>>
        HeavyArmour
        ArmourOrShield
    }
    class `Passive.WaterBreathing` {
        <<data object>>
        +summary: PassiveSummary
    }
    class `Passive.WoundedFoeDamage` {
        <<data>>
        +dice: DiceExpression
        +summary: PassiveSummary
    }
    class `PassiveSummary` {
        <<data>>
        +NOTHING: PassiveSummary$
        +armorClassInArmor: Int
        +armorTraining: Set#lt;Armor.Type#gt;?
        +bonusTactics: Set#lt;Tactic#gt;
        +criticalFrom: D20Face?
        +darkvision: Int?
        +preparedSpells: List#lt;Spell#gt;
        +proficiencyToInitiative: Boolean
        +resists: DamageType?
        +speed: Int
    }
    class `Pool` {
        <<value>>
        +name: String
        +of(name: String)$ Pool
        +parse(name: String)$ Pool?
    }
    `Feat.Prerequisite` <|.. `Feat.Prerequisite.Checked`
    `Feat.Prerequisite` <|.. `Feat.Prerequisite.Unchecked`
    `Feature.Activation.Effect.Lasting.Change.UntilNextTurn` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnAttacks`
    `Feature.Activation.Effect.Lasting.Change.UntilNextTurn` <|.. `Feature.Activation.Effect.Lasting.Change.OpenToAttacks`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.DamageBonus`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.NoSpells`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.Resistance`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus`
    `Feature.Activation.Effect.Lasting.Change` <|.. `Feature.Activation.Effect.Lasting.Change.UntilNextTurn`
    `Feature.Activation.Effect.Regain.Regained` <|.. `Feature.Activation.Effect.Regain.Regained.Slot`
    `Feature.Activation.Effect.Regain.Regained` <|.. `Feature.Activation.Effect.Regain.Regained.Use`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.EndConditions`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.ExtraAction`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Heal`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Lasting`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.PoolHeal`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Regain`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SaveDamage`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SharedHeal`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.SteadyAim`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.Tactics`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.TempHp`
    `Feature.Activation.Effect` <|.. `Feature.Activation.Effect.UnarmedStrike`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Ally`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.BloodiedAllies`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Foe`
    `Feature.Activation.Reach` <|.. `Feature.Activation.Reach.Itself`
    `OriginChoice` <|.. `OriginChoice.Feat`
    `OriginChoice` <|.. `OriginChoice.Lineage`
    `OriginChoice` <|.. `OriginChoice.Skills`
    `OriginChoice` <|.. `OriginChoice.SpellAbility`
    `Passive.HitRider.Does` <|.. `Passive.HitRider.Does.Damage`
    `Passive.HitRider.Does` <|.. `Passive.HitRider.Does.Prone`
    `Passive.HitRider.Does` <|.. `Passive.HitRider.Does.Slowed`
    `Passive.StrikeBack.Does` <|.. `Passive.StrikeBack.Does.Attack`
    `Passive.StrikeBack.Does` <|.. `Passive.StrikeBack.Does.Damage`
    `Passive` <|.. `Passive.AdvantageOnChecks`
    `Passive` <|.. `Passive.AnyScroll`
    `Passive` <|.. `Passive.ArmorClassInArmor`
    `Passive` <|.. `Passive.ArmorTraining`
    `Passive` <|.. `Passive.AttunementSlots`
    `Passive` <|.. `Passive.BloodiedHealing`
    `Passive` <|.. `Passive.BonusTactics`
    `Passive` <|.. `Passive.CantripRider`
    `Passive` <|.. `Passive.CheckBonus`
    `Passive` <|.. `Passive.ClimbSpeed`
    `Passive` <|.. `Passive.CriticalRange`
    `Passive` <|.. `Passive.CutsAHit`
    `Passive` <|.. `Passive.Darkvision`
    `Passive` <|.. `Passive.DeathSaveAdvantage`
    `Passive` <|.. `Passive.DeathSaveTwenty`
    `Passive` <|.. `Passive.Evasion`
    `Passive` <|.. `Passive.FreeCasts`
    `Passive` <|.. `Passive.HalvesAHit`
    `Passive` <|.. `Passive.HitPointPerLevel`
    `Passive` <|.. `Passive.HitRider`
    `Passive` <|.. `Passive.InitiativeAdvantage`
    `Passive` <|.. `Passive.InitiativeSwap`
    `Passive` <|.. `Passive.InspirationAfterRest`
    `Passive` <|.. `Passive.JumpsByDexterity`
    `Passive` <|.. `Passive.LightSensitive`
    `Passive` <|.. `Passive.Lucky`
    `Passive` <|.. `Passive.MagicalAttacks`
    `Passive` <|.. `Passive.MarkDice`
    `Passive` <|.. `Passive.MartialArts`
    `Passive` <|.. `Passive.MartialTraining`
    `Passive` <|.. `Passive.MovesThrough`
    `Passive` <|.. `Passive.PotentCantrip`
    `Passive` <|.. `Passive.PreparedSpells`
    `Passive` <|.. `Passive.ProficiencyToInitiative`
    `Passive` <|.. `Passive.ReplacesACut`
    `Passive` <|.. `Passive.RescuedCheck`
    `Passive` <|.. `Passive.Resistance`
    `Passive` <|.. `Passive.RollAgain`
    `Passive` <|.. `Passive.SavageAttacker`
    `Passive` <|.. `Passive.SaveAdvantage`
    `Passive` <|.. `Passive.SaveAura`
    `Passive` <|.. `Passive.SaveProficiency`
    `Passive` <|.. `Passive.ShortRestEasesExhaustion`
    `Passive` <|.. `Passive.SlotHealing`
    `Passive` <|.. `Passive.SlotRecovery`
    `Passive` <|.. `Passive.SneakAttack`
    `Passive` <|.. `Passive.SpeedBonus`
    `Passive` <|.. `Passive.StrikeBack`
    `Passive` <|.. `Passive.StudiedAttacks`
    `Passive` <|.. `Passive.SwimSpeed`
    `Passive` <|.. `Passive.ToolProficiency`
    `Passive` <|.. `Passive.TurnInspiration`
    `Passive` <|.. `Passive.TwoWeaponFighting`
    `Passive` <|.. `Passive.UnarmoredDefense`
    `Passive` <|.. `Passive.UnburdenedSpeed`
    `Passive` <|.. `Passive.WaterBreathing`
    `Passive` <|.. `Passive.WoundedFoeDamage`
    `Feat.Prerequisite.Checked` --> `Feat.Prerequisite.Minimum` : score
    `Feat` *-- `Feat.Prerequisite` : prerequisite
    `Feat` --> `Feature` : grant
    `Feat` --> `OriginChoice` : choices
    `Feature.Activation.Effect.Lasting` *-- `Feature.Activation.Effect.Lasting.Change` : changes
    `Feature.Activation.Effect.PoolHeal` --> `Pool` : pool
    `Feature.Activation.Effect.Regain.Regained.Use` --> `Pool` : pool
    `Feature.Activation.Effect.Regain` *-- `Feature.Activation.Effect.Regain.Regained` : regained
    `Feature.Activation.Spend` --> `Pool` : pool
    `Feature.Activation` *-- `Feature.Activation.Cost` : cost
    `Feature.Activation` *-- `Feature.Activation.Effect` : effect
    `Feature.Activation` *-- `Feature.Activation.Reach` : reaches
    `Feature.Activation` *-- `Feature.Activation.Spend` : spends
    `Feature.Activation` --> `Pool` : insteadOf
    `Feature.Uses` *-- `Feature.Uses.Recharge` : recharges
    `Feature.Uses` --> `Pool` : pool
    `Feature.Variant` --> `Passive` : passives
    `Feature` *-- `Feature.Activation` : activations
    `Feature` *-- `Feature.Uses` : uses
    `Feature` *-- `Feature.Variant` : variants
    `Feature` --> `Passive` : passives
    `OriginChoice.Feat` --> `Feat` : feats
    `OriginChoice.Lineage` --> `Feature` : lineages
    `Passive.AdvantageOnChecks` --> `PassiveSummary` : summary
    `Passive.AnyScroll` --> `PassiveSummary` : summary
    `Passive.ArmorClassInArmor` --> `PassiveSummary` : summary
    `Passive.ArmorTraining` --> `PassiveSummary` : summary
    `Passive.AttunementSlots` --> `PassiveSummary` : summary
    `Passive.BloodiedHealing` --> `PassiveSummary` : summary
    `Passive.BonusTactics` --> `PassiveSummary` : summary
    `Passive.CantripRider` --> `PassiveSummary` : summary
    `Passive.CheckBonus` --> `PassiveSummary` : summary
    `Passive.ClimbSpeed` --> `PassiveSummary` : summary
    `Passive.CriticalRange` --> `PassiveSummary` : summary
    `Passive.CutsAHit` --> `PassiveSummary` : summary
    `Passive.Darkvision` --> `PassiveSummary` : summary
    `Passive.DeathSaveAdvantage` --> `PassiveSummary` : summary
    `Passive.DeathSaveTwenty` --> `PassiveSummary` : summary
    `Passive.Evasion` --> `PassiveSummary` : summary
    `Passive.FreeCasts` --> `PassiveSummary` : summary
    `Passive.FreeCasts` --> `Pool` : pool
    `Passive.HalvesAHit` --> `PassiveSummary` : summary
    `Passive.HitPointPerLevel` --> `PassiveSummary` : summary
    `Passive.HitRider` *-- `Passive.HitRider.Does` : does
    `Passive.HitRider` --> `PassiveSummary` : summary
    `Passive.HitRider` --> `Pool` : spends
    `Passive.InitiativeAdvantage` --> `PassiveSummary` : summary
    `Passive.InitiativeSwap` --> `PassiveSummary` : summary
    `Passive.InspirationAfterRest` --> `PassiveSummary` : summary
    `Passive.JumpsByDexterity` --> `PassiveSummary` : summary
    `Passive.LightSensitive` --> `PassiveSummary` : summary
    `Passive.Lucky` *-- `Passive.Lucky.Test` : tests
    `Passive.Lucky` --> `PassiveSummary` : summary
    `Passive.Lucky` --> `Pool` : spends
    `Passive.MagicalAttacks` *-- `Passive.MagicalAttacks.Scope` : with
    `Passive.MagicalAttacks` --> `PassiveSummary` : summary
    `Passive.MarkDice` --> `PassiveSummary` : summary
    `Passive.MartialArts` --> `PassiveSummary` : summary
    `Passive.MartialTraining` --> `PassiveSummary` : summary
    `Passive.MovesThrough` --> `PassiveSummary` : summary
    `Passive.PotentCantrip` --> `PassiveSummary` : summary
    `Passive.PreparedSpells` --> `PassiveSummary` : summary
    `Passive.ProficiencyToInitiative` --> `PassiveSummary` : summary
    `Passive.ReplacesACut` --> `Passive.CutsAHit` : cut
    `Passive.ReplacesACut` --> `PassiveSummary` : summary
    `Passive.ReplacesACut` ..> `Feature` : of
    `Passive.RescuedCheck` --> `PassiveSummary` : summary
    `Passive.RescuedCheck` --> `Pool` : pool
    `Passive.Resistance` --> `PassiveSummary` : summary
    `Passive.RollAgain` --> `PassiveSummary` : summary
    `Passive.RollAgain` --> `Pool` : spends
    `Passive.SavageAttacker` --> `PassiveSummary` : summary
    `Passive.SaveAdvantage` --> `PassiveSummary` : summary
    `Passive.SaveAura` *-- `Passive.SaveAura.Wider` : wider
    `Passive.SaveAura` --> `PassiveSummary` : summary
    `Passive.SaveProficiency` --> `PassiveSummary` : summary
    `Passive.ShortRestEasesExhaustion` --> `PassiveSummary` : summary
    `Passive.SlotHealing` --> `PassiveSummary` : summary
    `Passive.SlotRecovery` --> `PassiveSummary` : summary
    `Passive.SlotRecovery` --> `Pool` : pool
    `Passive.SneakAttack` --> `PassiveSummary` : summary
    `Passive.SpeedBonus` --> `PassiveSummary` : summary
    `Passive.StrikeBack` *-- `Passive.StrikeBack.Does` : does
    `Passive.StrikeBack` --> `PassiveSummary` : summary
    `Passive.StrikeBack` --> `Pool` : spends
    `Passive.StudiedAttacks` --> `PassiveSummary` : summary
    `Passive.SwimSpeed` --> `PassiveSummary` : summary
    `Passive.ToolProficiency` --> `PassiveSummary` : summary
    `Passive.TurnInspiration` --> `PassiveSummary` : summary
    `Passive.TwoWeaponFighting` --> `PassiveSummary` : summary
    `Passive.UnarmoredDefense` --> `PassiveSummary` : summary
    `Passive.UnburdenedSpeed` *-- `Passive.UnburdenedSpeed.LostIn` : lostIn
    `Passive.UnburdenedSpeed` --> `PassiveSummary` : summary
    `Passive.WaterBreathing` --> `PassiveSummary` : summary
    `Passive.WoundedFoeDamage` --> `PassiveSummary` : summary
    `Passive` --> `PassiveSummary` : summary
```
