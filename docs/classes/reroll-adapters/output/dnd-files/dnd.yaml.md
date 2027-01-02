# `dnd.yaml`

The classes of `com.yonatankarp.reroll.dnd.yaml`, in `reroll-adapters/output/dnd-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Afflicted` {
        +breaksFree: Skill?
        +cantStand: Boolean
        +condition: Condition
        +endsOnDamage: Boolean
        +endsWith: Condition?
        +immuneWith: Condition?
        +minutes: Int?
        +savesOnDamage: Boolean
        +shaken: Boolean
        +worse: Condition?
    }
    class `Aim` {
        <<sealed interface>>
    }
    class `Aim.Area` {
        +chosen: Boolean
        +feet: Int
        +radius: Int
        +seen: Boolean
    }
    class `Aim.ChosenInCube` {
        <<data>>
        +count: Int
        +feet: Int
        +side: Int
    }
    class `Aim.Creatures` {
        <<data>>
        +count: Int
        +diedWithinRounds: Int?
        +feet: Int
        +kept: Spell.Resolution.Save.Together?
        +seen: Boolean
        +side: Spell.Side
        +types: Set#lt;CreatureType#gt;
    }
    class `Aim.CubeAt` {
        +feet: Int
        +side: Int
    }
    class `Aim.FromItself` {
        +area: Spell.Resolution.Save.Area
        +feet: Int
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
    class `AttackReach` {
        +reach: Feature.Activation.Reach
        +sparesItsGrappled: Boolean
    }
    class `BackgroundEntry` {
        +abilities: List#lt;Ability#gt;
        +anyOriginFeat: Boolean
        +feat: ContentId?
        +id: ContentId
        +library: List#lt;String#gt;
        +name: String
        +questions: List#lt;OriginQuestion#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +skills: List#lt;Skill#gt;
        +tool: ContentId?
    }
    class `Base` {
        <<data>>
        +id: ContentId?
        +library: List#lt;String#gt;
        +replaces: ContentId?
    }
    class `Cast` {
        +aim: Aim
        +betweenFights: Boolean
        +darts: Int?
        +resolved: SpellResolved
        +roughGround: Boolean
        +secondSlot: Spell.Level?
        +slot: Boolean
        +time: Spell.CastingTime
        +trigger: Spell.Trigger?
    }
    class `CastingCost.Action` {
        <<data object>>
    }
    class `CastingCost.BonusAction` {
        <<data object>>
    }
    class `CastingCost.Reaction` {
        <<data object>>
    }
    class `CastingCost.Slot` {
        <<data object>>
    }
    class `CastingCost.SlotOf` {
        +level: Spell.Level
    }
    class `ClassEntry` {
        +armorTraining: ArmorTraining
        +focus: Item.Focus?
        +hitDie: CharacterClass.HitDie
        +id: ContentId
        +levels: List#lt;ClassEntry.AtLevel#gt;
        +library: List#lt;String#gt;
        +name: String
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
        +stated: List#lt;String#gt;
    }
    class `CostPart` {
        +count: Int
        +magic: Boolean
        +pool: Pool?
        +turn: Feature.Activation.Cost?
    }
    class `CostSpent` {
        +pool: Pool?
    }
    class `DamageCutActivation` {
        +against: Set#lt;DamageType#gt;
        +amount: Amount
        +leftOff: Int
        +pool: Pool?
        +ranged: Boolean
    }
    class `DiceDamage` {
        +dice: DiceExpression
        +type: DamageType
        +types: List#lt;DamageType#gt;
    }
    class `DiseaseEntry` {
        +disease: Disease
        +id: ContentId
        +library: List#lt;String#gt;
        +name: String
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `DndEntry` {
        <<sealed interface>>
        +library: List#lt;String#gt;
    }
    class `DndFiles` {
        <<object>>
        +check(check: Yaml) Decoded#lt;DndCheck#gt;
        +derived(id: ContentId, written: Function1#lt;ContentId, Yaml.Mapping?#gt;, ids: List#lt;ContentId#gt;) Derived?
        +effect(name: String, args: Yaml) Decoded#lt;DndEffect#gt;?
        +encounter(encounter: Yaml.Mapping) Decoded#lt;DndEncounter#gt;
        +entry(folder: String, item: Yaml) Decoded#lt;DndEntry#gt;
        +folderKinds: Map#lt;String, String#gt;
        +leftUnread: Set#lt;String#gt;
        +predicate(name: String, args: Yaml) Decoded#lt;DndPredicate#gt;?
        +rank(plugin: PluginId) Int
        +weighed(encounter: DndEncounter, entry: Function1#lt;ContentId, ContentEntry?#gt;) List#lt;NotPlayedYet#gt;
    }
    class `DndWords` {
        <<object>>
        +abilities: List#lt;String#gt;
        +conditions: List#lt;String#gt;
        +creatureTypes: List#lt;String#gt;
        +damageTypes: List#lt;String#gt;
        +sizes: List#lt;String#gt;
        +spellSchools: List#lt;String#gt;
    }
    class `DungeonFeatureEntry` {
        +check: FeatureCheck?
        +id: ContentId
        +library: List#lt;String#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `EnvironmentalEffectEntry` {
        +environment: Environment
        +id: ContentId
        +library: List#lt;String#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `EquipmentEntry` {
        +gear: EquipmentEntry.Gear?
        +id: ContentId
        +item: Item
        +library: List#lt;String#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +spell: ContentId?
        +text: String?
        +tool: Boolean
        +weight: Double?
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
    class `Failure` {
        <<sealed interface>>
    }
    class `FeatEntry` {
        +abilityIncrease: Set#lt;Ability#gt;
        +category: FeatEntry.Category?
        +grants: List#lt;ContentId#gt;
        +id: ContentId
        +improvesAnyAbility: Boolean
        +library: List#lt;String#gt;
        +name: String
        +ownRules: Boolean
        +prerequisite: Feat.Prerequisite
        +questions: List#lt;OriginQuestion#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +requires: List#lt;ContentId#gt;
        +teachesSpells: Boolean
        +text: String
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
        +asks: List#lt;SpellChoice#gt;
        +automation: FeatureEntry.Automation
        +follows: ContentId?
        +freeCasts: Pool?
        +id: ContentId
        +library: List#lt;String#gt;
        +name: String
        +passives: List#lt;Passive#gt;
        +prerequisite: Invocation.Prerequisite
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +spells: Map#lt;Level, List#lt;ContentId#gt;#gt;
        +starts: Level
        +tells: Boolean
        +text: String
        +uses: Feature.Uses?
        +variantAsks: Map#lt;String, List#lt;VariantChoice#gt;#gt;
        +variants: Map#lt;String, Feature.Variant#gt;
    }
    class `FeatureEntry.Automation` {
        <<enum>>
        Full
        Partial
        Text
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
    class `Gift.Favors` {
        +favor: Spell.Resolution.Automatic.Favor
    }
    class `Gift.Glows` {
        +glows: Spell.Resolution.Automatic.Glows
    }
    class `Gift.Guides` {
        +guidance: Spell.Resolution.Automatic.Guidance
    }
    class `Gift.Heals` {
        +dice: DiceExpression
    }
    class `Gift.Marks` {
        +mark: Spell.Resolution.Automatic.Mark
    }
    class `Gift.Revives` {
        +hp: Int
    }
    class `Gift.Stabilizes` {
        <<data object>>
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
    class `Given.Favor` {
        +dice: DiceExpression
        +type: DamageType
    }
    class `Given.Hindrance` {
        +ability: Ability
    }
    class `Given.Mark` {
        +dice: DiceExpression
        +type: DamageType
    }
    class `Given.MaxHp` {
        +points: Int
    }
    class `Given.Roll` {
        +bonus: RollBonus
    }
    class `GlossaryTerm` {
        <<data>>
        +books: List#lt;String#gt;?
        +entity: String
        +id: String
        +words: List#lt;String#gt;
    }
    class `Gold` {
        <<object>>
        +price: Function3#lt;Yaml?, String, Found, Coins?#gt;
        +whole(least: Int) Function3#lt;Yaml?, String, Found, Coins?#gt;
    }
    class `Growth` {
        +of(activation: Yaml.Mapping) Yaml.Mapping
    }
    class `KnownKeys` {
        <<object>>
        +actionLimit: Array#lt;String#gt;
        +actionLimitWhenTrue: Array#lt;String#gt;
        +activation: Array#lt;String#gt;
        +advantage: Array#lt;String#gt;
        +advantageWhenTrue: Array#lt;String#gt;
        +bonusModifier: Array#lt;String#gt;
        +bonusModifierWhenTrue: Array#lt;String#gt;
        +creatures: Array#lt;String#gt;
        +creaturesWhenTrue: Array#lt;String#gt;
        +damage: Array#lt;String#gt;
        +extraDamage: Array#lt;String#gt;
        +extraDamageRolled: Array#lt;String#gt;
        +modifierEffect: Array#lt;String#gt;
        +passiveModifier: Array#lt;String#gt;
        +passiveModifierWhenTrue: Array#lt;String#gt;
        +rolled: Array#lt;String#gt;
        +trigger: Array#lt;String#gt;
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
        <<data>>
        +minutes: Double
    }
    class `Lasts.Until` {
        <<data>>
        +moment: String
    }
    class `Leaf` {
        <<sealed interface>>
    }
    class `Leaf.EndConcentration` {
        <<data object>>
    }
    class `Leaf.EndCondition` {
        <<data>>
        +condition: Condition
    }
    class `Leaf.ExtraAction` {
        <<data object>>
    }
    class `Leaf.Heal` {
        +effect: Feature.Activation.Effect
    }
    class `Leaf.Lasting` {
        +change: Feature.Activation.Effect.Lasting.Change
        +minutes: Int
        +untilIncapacitated: Boolean
    }
    class `Leaf.NextAttackAdvantage` {
        <<data object>>
    }
    class `Leaf.NoMoving` {
        <<data object>>
    }
    class `Leaf.Regain` {
        <<data>>
        +regained: Feature.Activation.Effect.Regain.Regained
    }
    class `Leaf.Reroll` {
        <<data object>>
    }
    class `Leaf.SwapInitiative` {
        <<data object>>
    }
    class `Leaf.Takes` {
        <<data>>
        +tactic: Tactic
    }
    class `LevelStep` {
        +growth: Amount.Growth?
        +written: WrittenStep
    }
    class `Line.Fielded` {
        +at: String
        +fielded: DndEncounter.Fielded
    }
    class `Line.LeftOut` {
        +monster: ContentId
    }
    class `Lowered` {
        +bonus: RollBonus
    }
    class `MapRows` {
        +findings: List#lt;MapRows.Finding#gt;
        +marks: Battlemap.Marks
        +of(codes: List#lt;String#gt;, columns: Int, rows: Int, light: Light)$ MapRows
    }
    class `MapRows.Finding` {
        <<sealed interface>>
    }
    class `MapRows.Finding.UnknownCode` {
        <<data>>
        +row: Int
    }
    class `MapRows.Finding.WrongRowCount` {
        <<data>>
        +rows: Int
        +written: Int
    }
    class `MapRows.Finding.WrongRowLength` {
        <<data>>
        +columns: Int
        +row: Int
        +written: Int
    }
    class `MonsterEntry` {
        +id: ContentId
        +library: List#lt;String#gt;
        +monster: Monster
        +name: String
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +unmarked: Set#lt;Int#gt;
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
        +nonmagicalOnly: Boolean
        +type: DamageType
    }
    class `MonsterTrait.ImmuneToCondition` {
        <<data>>
        +condition: Condition
    }
    class `MonsterTrait.ImmuneToExhaustion` {
        <<data object>>
    }
    class `MonsterTrait.LightSensitive` {
        <<data>>
        +sensitivity: LightSensitivity
    }
    class `MonsterTrait.MagicResistance` {
        <<data object>>
    }
    class `MonsterTrait.MovesThrough` {
        <<data>>
        +passage: Passage
    }
    class `MonsterTrait.PackTactics` {
        <<data object>>
    }
    class `MonsterTrait.Regenerates` {
        <<data>>
        +regeneration: Monster.Regeneration
    }
    class `MonsterTrait.Resists` {
        <<data>>
        +nonmagicalOnly: Boolean
        +type: DamageType
    }
    class `MonsterTrait.UndeadFortitude` {
        <<data object>>
    }
    class `MonsterTrait.VulnerableTo` {
        <<data>>
        +type: DamageType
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
        +id: String
        +options: List#lt;ContentId#gt;
        +references: List#lt;ContentId#gt;
    }
    class `OriginQuestion.OriginFeat` {
        +id: String
        +references: List#lt;ContentId#gt;
    }
    class `ParryActivation` {
        +bonus: Int
        +lasts: Boolean
        +melee: Boolean
        +pool: Pool?
        +strikesWith: Int?
    }
    class `ParryPart.Noted` {
        <<data object>>
    }
    class `ParryPart.Raised` {
        +raise: Raise
    }
    class `ParryPart.Struck` {
        +place: Int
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
    class `Part.Glows` {
        +glows: Spell.Resolution.Automatic.Glows
    }
    class `Part.Guides` {
        +dice: DiceExpression
        +lasts: Lasts
        +skills: List#lt;Skill#gt;
    }
    class `Part.Heal` {
        +dice: DiceExpression
    }
    class `Part.Lasting` {
        +lasts: Lasts
        +modifier: Given
        +option: String?
    }
    class `Part.Stabilize` {
        <<data object>>
    }
    class `PregenEntry` {
        +background: ContentId
        +backgroundIncrease: Map#lt;Ability, Int#gt;
        +base: AbilityScores
        +equipment: List#lt;ContentId#gt;
        +hero: String?
        +id: ContentId
        +levels: List#lt;PregenEntry.Level#gt;
        +library: List#lt;String#gt;
        +name: String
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
        +named: List#lt;ContentId#gt;
        +references: List#lt;ContentId#gt;
    }
    class `PrintedRead` {
        +printed: Monster.Printed
        +rampage: ReadRampage?
        +shapes: List#lt;String#gt;?
        +unmarked: Boolean
    }
    class `RampageActivation` {
        +makes: String
        +pool: Pool
    }
    class `ReadArea` {
        +area: Monster.SaveAction.Area
        +feet: Int
    }
    class `ReadCut` {
        +amount: Amount
        +deflects: Int
    }
    class `ReadRampage` {
        +makes: String
        +uses: Monster.Action.Uses.PerDay
    }
    class `ReadSave` {
        +area: Monster.SaveAction.Area?
        +count: Int
        +feet: Int
        +pool: Pool?
        +save: Monster.Save
        +seen: Boolean
        +within: Int?
    }
    class `ReadSaveReaction` {
        +feet: Int
        +pool: Pool?
        +reaction: Monster.SaveAction.Reaction
        +save: Monster.Save
        +seen: Boolean
    }
    class `ReadSure` {
        +bonusAction: Boolean
        +does: Monster.SureAction.Does
        +pool: Pool?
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
    class `Resolved.Strike` {
        <<data object>>
    }
    class `RoughZone` {
        +radius: Int
    }
    class `RulesRead` {
        <<sealed interface>>
        +of(storage: Folders, roots: List#lt;String#gt;, plugin: PluginId)$ RulesRead
    }
    class `RulesRead.Read` {
        +entry(id: ContentId) DndEntry?
        +ids: List#lt;ContentId#gt;
        +written(id: ContentId) Yaml.Mapping?
    }
    class `RulesRead.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `RulesRead.Unchosen` {
        +findings: List#lt;Selection.Finding#gt;
        +issues: List#lt;Issue#gt;
    }
    class `SaveReach` {
        +count: Int
        +reach: Feature.Activation.Reach
        +within: Int?
    }
    class `SizedReach` {
        +largest: Size?
        +reach: Feature.Activation.Reach
    }
    class `Spared` {
        +exhaustionImmune: Boolean
        +peoples: Set#lt;String#gt;
        +types: Set#lt;CreatureType#gt;
    }
    class `SpeciesEntry` {
        +creatureType: CreatureType
        +id: ContentId
        +library: List#lt;String#gt;
        +name: String
        +questions: List#lt;OriginQuestion#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +size: String
        +speed: Int
        +text: String
        +traits: List#lt;ContentId#gt;
    }
    class `SpellAmounts` {
        <<object>>
        +baseAndDexterity(formula: Yaml) Int?
        +diceAlone(amount: Yaml) DiceExpression?
        +diceAndSpellcastingModifier(amount: Yaml) DiceExpression?
    }
    class `SpellChoice` {
        +count: Int
        +id: String
        +list: ContentId?
        +most: Spell.Level
        +ritual: Boolean
    }
    class `SpellEntry` {
        +acts: Boolean
        +castingTime: String
        +classes: List#lt;ContentId#gt;
        +components: String
        +id: ContentId
        +level: Spell.Level
        +library: List#lt;String#gt;
        +name: String
        +range: String
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +ritual: Boolean
        +school: String
        +spell: Spell?
        +text: String
    }
    class `SpellResolved` {
        <<sealed interface>>
    }
    class `SpellResolved.Attack` {
        +damage: DiceDamage
        +halvesOnAMiss: Boolean
        +leap: Spell.Resolution.Attack.Leap?
        +onHit: Spell.Resolution.Attack.OnHit?
    }
    class `SpellResolved.Automatic` {
        +gives: Gift
    }
    class `SpellResolved.SaveAffliction` {
        +ability: Ability
        +afflicts: Spell.Resolution.Save.OnFail.Afflicts
        +roughZone: RoughZone?
    }
    class `SpellResolved.SaveCommand` {
        +ability: Ability
        +commanded: Spell.Resolution.Save.OnFail.Commanded
    }
    class `SpellResolved.SaveDamage` {
        +ability: Ability
        +damage: DiceDamage
        +halved: Boolean
        +rider: Spell.Resolution.Save.OnFail.Damages.Rider?
    }
    class `SpellResolved.SaveForm` {
        +ability: Ability
        +polymorphs: Spell.Resolution.Save.OnFail.Polymorphs
    }
    class `SpellResolved.SaveModifier` {
        +ability: Ability
        +modifies: Spell.Resolution.Save.OnFail.Modifies
    }
    class `SpellResolved.SavePick` {
        +ability: Ability
        +picked: Spell.Resolution.Save.OnFail.Picked
    }
    class `Step` {
        <<sealed interface>>
        +word: String
    }
    class `Step.AddBonus` {
        +bonus: Int
        +word: String
    }
    class `Step.AddDice` {
        +dice: DiceExpression
        +part: Int?
        +word: String
    }
    class `Step.AddTargets` {
        +count: Int
        +word: String
    }
    class `Step.DoubleRange` {
        <<data object>>
        +word: String
    }
    class `Steps` {
        +cantripDice(level: Spell.Level, die: Die) DiceExpression?
        +cantripDoublesRange(level: Spell.Level) Boolean
        +cantripTargets(level: Spell.Level) Int
        +leaveCantripLater(die: Die) Unit
        +tellUntaken(keys: Keys) Unit
        +upcastBonus(level: Spell.Level) Int
        +upcastDamage(level: Spell.Level, die: Die) DiceExpression?
        +upcastDice(level: Spell.Level, die: Die) DiceExpression?
        +upcastTargets(level: Spell.Level) Int
    }
    class `SubclassEntry` {
        +characterClass: ContentId
        +edition2014: Boolean
        +grants: Map#lt;Level, List#lt;ContentId#gt;#gt;
        +id: ContentId
        +library: List#lt;String#gt;
        +name: String
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `SupernaturalGiftEntry` {
        +id: ContentId
        +library: List#lt;String#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `SureDoes.Deals` {
        +damage: List#lt;Damage#gt;
    }
    class `SureDoes.Gives` {
        +condition: Condition
        +endedBy: Set#lt;Deed#gt;
        +minutes: Int
    }
    class `SureDoes.Heal` {
        +amount: Amount
    }
    class `SureDoes.Pull` {
        +feet: Int
    }
    class `SureDoes.Shift` {
        +shape: String
    }
    class `UnplayedEntry` {
        +id: ContentId
        +library: List#lt;String#gt;
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `UsedFeature` {
        <<sealed interface>>
    }
    class `UsedFeature.ActionStrike` {
        <<data object>>
    }
    class `UsedFeature.CutsAHit` {
        +cut: Passive.CutsAHit
    }
    class `UsedFeature.HalvesAHit` {
        <<data object>>
    }
    class `UsedFeature.Lucky` {
        <<data>>
        +spends: Pool
        +tests: Set#lt;Passive.Lucky.Test#gt;
    }
    class `UsedFeature.OnTurn` {
        +activation: Feature.Activation
    }
    class `UsedFeature.Rides` {
        <<data>>
        +rider: Passive.HitRider
    }
    class `UsedFeature.RollsAgain` {
        <<data>>
        +seen: Boolean
        +spends: Pool
    }
    class `UsedFeature.StrikesBack` {
        <<data>>
        +strikes: Passive.StrikeBack
    }
    class `UsedFeature.SwapsInitiative` {
        <<data object>>
    }
    class `VariantChoice` {
        <<sealed interface>>
        +id: String
    }
    class `VariantChoice.FightingStyle` {
        +id: String
    }
    class `Words` {
        <<object>>
        +abilities: Map#lt;String, Ability#gt;
        +armorTypes: Map#lt;String, Armor.Type#gt;
        +conditions: Map#lt;String, Condition#gt;
        +creatureTypes: Map#lt;String, CreatureType#gt;
        +damageTypes: Map#lt;String, DamageType#gt;
        +hitDice: Map#lt;String, CharacterClass.HitDie#gt;
        +masteries: Map#lt;String, Weapon.Mastery#gt;
        +sizeOf: Map#lt;String, Size#gt;
        +sizes: List#lt;String#gt;
        +skills: Map#lt;String, Skill#gt;
        +spellSchools: List#lt;String#gt;
        +unplayedSizes: Set#lt;String#gt;
        +unplayedWeaponProperties: Set#lt;String#gt;
        +weaponCategories: Map#lt;String, Weapon.Category#gt;
        +weaponProperties: Map#lt;String, Weapon.Property#gt;
    }
    class `WrittenStep` {
        +at: String
        +step: Step
    }
    `Aim` <|.. `Aim.Area`
    `Aim` <|.. `Aim.ChosenInCube`
    `Aim` <|.. `Aim.Creatures`
    `Aim` <|.. `Aim.CubeAt`
    `Aim` <|.. `Aim.FromItself`
    `Aim` <|.. `Aim.Itself`
    `CastingCost` <|.. `CastingCost.Action`
    `CastingCost` <|.. `CastingCost.BonusAction`
    `CastingCost` <|.. `CastingCost.Reaction`
    `CastingCost` <|.. `CastingCost.SlotOf`
    `CastingCost` <|.. `CastingCost.Slot`
    `ContentEntry` <|.. `DndEntry`
    `DndEntry` <|.. `BackgroundEntry`
    `DndEntry` <|.. `ClassEntry`
    `DndEntry` <|.. `DiseaseEntry`
    `DndEntry` <|.. `DungeonFeatureEntry`
    `DndEntry` <|.. `EnvironmentalEffectEntry`
    `DndEntry` <|.. `EquipmentEntry`
    `DndEntry` <|.. `FeatEntry`
    `DndEntry` <|.. `FeatureEntry`
    `DndEntry` <|.. `MonsterEntry`
    `DndEntry` <|.. `PregenEntry`
    `DndEntry` <|.. `SpeciesEntry`
    `DndEntry` <|.. `SpellEntry`
    `DndEntry` <|.. `SubclassEntry`
    `DndEntry` <|.. `SupernaturalGiftEntry`
    `DndEntry` <|.. `UnplayedEntry`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Held`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Wielded`
    `EquipmentEntry.Gear` <|.. `EquipmentEntry.Gear.Worn`
    `Failure` <|.. `Afflicted`
    `Failure` <|.. `Lowered`
    `Failure` <|.. `RoughZone`
    `Gift` <|.. `Gift.Bonuses`
    `Gift` <|.. `Gift.Cures`
    `Gift` <|.. `Gift.Darts`
    `Gift` <|.. `Gift.Favors`
    `Gift` <|.. `Gift.Glows`
    `Gift` <|.. `Gift.Guides`
    `Gift` <|.. `Gift.Heals`
    `Gift` <|.. `Gift.Marks`
    `Gift` <|.. `Gift.Revives`
    `Gift` <|.. `Gift.Stabilizes`
    `Gift` <|.. `Gift.Toughens`
    `Gift` <|.. `Gift.Wards`
    `Given` <|.. `Given.ArmorBonus`
    `Given` <|.. `Given.BaseArmor`
    `Given` <|.. `Given.Favor`
    `Given` <|.. `Given.Hindrance`
    `Given` <|.. `Given.Mark`
    `Given` <|.. `Given.MaxHp`
    `Given` <|.. `Given.Roll`
    `Lasts` <|.. `Lasts.Concentration`
    `Lasts` <|.. `Lasts.Described`
    `Lasts` <|.. `Lasts.Instant`
    `Lasts` <|.. `Lasts.Minutes`
    `Lasts` <|.. `Lasts.Until`
    `Leaf` <|.. `Leaf.EndConcentration`
    `Leaf` <|.. `Leaf.EndCondition`
    `Leaf` <|.. `Leaf.ExtraAction`
    `Leaf` <|.. `Leaf.Heal`
    `Leaf` <|.. `Leaf.Lasting`
    `Leaf` <|.. `Leaf.NextAttackAdvantage`
    `Leaf` <|.. `Leaf.NoMoving`
    `Leaf` <|.. `Leaf.Regain`
    `Leaf` <|.. `Leaf.Reroll`
    `Leaf` <|.. `Leaf.SwapInitiative`
    `Leaf` <|.. `Leaf.Takes`
    `Line` <|.. `Line.Fielded`
    `Line` <|.. `Line.LeftOut`
    `MapRows.Finding` <|.. `MapRows.Finding.UnknownCode`
    `MapRows.Finding` <|.. `MapRows.Finding.WrongRowCount`
    `MapRows.Finding` <|.. `MapRows.Finding.WrongRowLength`
    `MonsterTrait` <|.. `MonsterTrait.Absorbs`
    `MonsterTrait` <|.. `MonsterTrait.AdvantageDamage`
    `MonsterTrait` <|.. `MonsterTrait.BonusTactics`
    `MonsterTrait` <|.. `MonsterTrait.ImmuneToCondition`
    `MonsterTrait` <|.. `MonsterTrait.ImmuneToExhaustion`
    `MonsterTrait` <|.. `MonsterTrait.ImmuneTo`
    `MonsterTrait` <|.. `MonsterTrait.LightSensitive`
    `MonsterTrait` <|.. `MonsterTrait.MagicResistance`
    `MonsterTrait` <|.. `MonsterTrait.MovesThrough`
    `MonsterTrait` <|.. `MonsterTrait.PackTactics`
    `MonsterTrait` <|.. `MonsterTrait.Regenerates`
    `MonsterTrait` <|.. `MonsterTrait.Resists`
    `MonsterTrait` <|.. `MonsterTrait.UndeadFortitude`
    `MonsterTrait` <|.. `MonsterTrait.VulnerableTo`
    `OriginQuestion` <|.. `OriginQuestion.Asked`
    `OriginQuestion` <|.. `OriginQuestion.Lineage`
    `OriginQuestion` <|.. `OriginQuestion.OriginFeat`
    `ParryPart` <|.. `ParryPart.Noted`
    `ParryPart` <|.. `ParryPart.Raised`
    `ParryPart` <|.. `ParryPart.Struck`
    `Part` <|.. `Part.Cure`
    `Part` <|.. `Part.FlatHeal`
    `Part` <|.. `Part.Glows`
    `Part` <|.. `Part.Guides`
    `Part` <|.. `Part.Heal`
    `Part` <|.. `Part.Lasting`
    `Part` <|.. `Part.Stabilize`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Expertise`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Feats`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Skills`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Spells`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.Variant`
    `PregenEntry.Answer` <|.. `PregenEntry.Answer.WeaponMastery`
    `Resolved` <|.. `Resolved.Effects`
    `Resolved` <|.. `Resolved.Save`
    `Resolved` <|.. `Resolved.Strike`
    `RulesRead` <|.. `RulesRead.Read`
    `RulesRead` <|.. `RulesRead.Refused`
    `RulesRead` <|.. `RulesRead.Unchosen`
    `SpellResolved` <|.. `SpellResolved.Attack`
    `SpellResolved` <|.. `SpellResolved.Automatic`
    `SpellResolved` <|.. `SpellResolved.SaveAffliction`
    `SpellResolved` <|.. `SpellResolved.SaveCommand`
    `SpellResolved` <|.. `SpellResolved.SaveDamage`
    `SpellResolved` <|.. `SpellResolved.SaveForm`
    `SpellResolved` <|.. `SpellResolved.SaveModifier`
    `SpellResolved` <|.. `SpellResolved.SavePick`
    `Step` <|.. `Step.AddBonus`
    `Step` <|.. `Step.AddDice`
    `Step` <|.. `Step.AddTargets`
    `Step` <|.. `Step.DoubleRange`
    `StoryFiles` <|.. `DndFiles` : StoryFiles#lt;DndEffect, DndPredicate, DndCheck, DndEncounter#gt;
    `SureDoes` <|.. `SureDoes.Deals`
    `SureDoes` <|.. `SureDoes.Gives`
    `SureDoes` <|.. `SureDoes.Heal`
    `SureDoes` <|.. `SureDoes.Pull`
    `SureDoes` <|.. `SureDoes.Shift`
    `SystemFiles` <|.. `DndFiles` : SystemFiles#lt;DndEntry#gt;
    `UsedFeature` <|.. `UsedFeature.ActionStrike`
    `UsedFeature` <|.. `UsedFeature.CutsAHit`
    `UsedFeature` <|.. `UsedFeature.HalvesAHit`
    `UsedFeature` <|.. `UsedFeature.Lucky`
    `UsedFeature` <|.. `UsedFeature.OnTurn`
    `UsedFeature` <|.. `UsedFeature.Rides`
    `UsedFeature` <|.. `UsedFeature.RollsAgain`
    `UsedFeature` <|.. `UsedFeature.StrikesBack`
    `UsedFeature` <|.. `UsedFeature.SwapsInitiative`
    `VariantChoice` <|.. `SpellChoice`
    `VariantChoice` <|.. `VariantChoice.FightingStyle`
    `BackgroundEntry` --> `OriginQuestion` : questions
    `Cast` --> `Aim` : aim
    `Cast` --> `SpellResolved` : resolved
    `ClassEntry` *-- `ClassEntry.AtLevel` : levels
    `EquipmentEntry` *-- `EquipmentEntry.Gear` : gear
    `FeatEntry` *-- `FeatEntry.Category` : category
    `FeatEntry` --> `OriginQuestion` : questions
    `FeatureEntry` *-- `FeatureEntry.Automation` : automation
    `FeatureEntry` --> `SpellChoice` : asks
    `FeatureEntry` --> `VariantChoice` : variantAsks
    `LevelStep` --> `WrittenStep` : written
    `MapRows` *-- `MapRows.Finding` : findings
    `Part.Guides` --> `Lasts` : lasts
    `Part.Lasting` --> `Given` : modifier
    `Part.Lasting` --> `Lasts` : lasts
    `PregenEntry.Level` --> `PregenEntry.Answer` : answers
    `PregenEntry` *-- `PregenEntry.Level` : levels
    `PrintedRead` --> `ReadRampage` : rampage
    `Resolved.Effects` --> `Leaf` : leaves
    `RulesRead.Read` --> `DndEntry` : library, writings
    `SpeciesEntry` --> `OriginQuestion` : questions
    `SpellResolved.Attack` --> `DiceDamage` : damage
    `SpellResolved.Automatic` --> `Gift` : gives
    `SpellResolved.SaveAffliction` --> `RoughZone` : roughZone
    `SpellResolved.SaveDamage` --> `DiceDamage` : damage
    `Steps` --> `WrittenStep` : cantrip, leftInPart, taken, upcast
    `WrittenStep` --> `Step` : step
```
