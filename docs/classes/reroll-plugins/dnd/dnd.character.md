# `dnd.character`

The classes of `com.yonatankarp.reroll.dnd.character`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AnswerSummary` {
        <<data>>
        +NOTHING: AnswerSummary$
        +expertise: Set#lt;Skill#gt;
        +feats: List#lt;Feat#gt;
        +invocation: Invocation?
        +lineage: Feature?
        +skills: Set#lt;Skill#gt;
        +spellAbility: Ability?
        +spells: List#lt;ListedSpell#gt;
        +subclass: Subclass?
        +variant: Feature.Variant?
        +weapons: Set#lt;ContentId#gt;
    }
    class `Background` {
        +abilities: Set#lt;Ability#gt;
        +choices: List#lt;OriginChoice#gt;
        +feat: Feat?
        +givesAFeat: Boolean
        +id: ContentId
        +skills: Set#lt;Skill#gt;
        +tool: ContentId?
    }
    class `Character` {
        +abilities: AbilityScores
        +actions: List#lt;KnownAction#gt;
        +armorClass: Int
        +armorClassUnarmored(base: Int) Int?
        +attackAbility(action: KnownAction.Id) Ability?
        +classLevel(characterClass: ContentId) Int
        +level: Int
        +martialArtsBar: MartialArtsBar?
        +proficiency: Int
        +scaling(key: ScalingKey) Int?
        +speed: Int
        +spellAbility: Ability?
        +spellAttackBonus: Int
        +spellModifier: Int
        +spellSaveDc: Int
        +spellSaveDcFor(spell: Spell.Id) Int
        +spells: List#lt;Spell#gt;
        +unarmedAbility: Ability
        +unarmoredWithMonkWeapons: Boolean
        +untrainedArmor: Boolean
    }
    class `Character.Equipped` {
        <<sealed interface>>
    }
    class `Character.Equipped.Held` {
        +shield: Shield
    }
    class `Character.Equipped.Wielded` {
        +id: ContentId
        +weapon: Weapon
    }
    class `Character.Equipped.Worn` {
        +armor: Armor
    }
    class `CharacterBuild` {
        +abilities: AbilityScores
        +armorTraining: ArmorTraining
        +background: Background
        +backgroundIncrease: Map#lt;Ability, Int#gt;
        +base: AbilityScores
        +bookOf(characterClass: CharacterClass) List#lt;ListedSpell#gt;
        ~classAndFeatFeatures: List#lt;Feature#gt;
        ~classAndFeatPassives: List#lt;Passive#gt;
        +classGranting(feature: Feature.Id) CharacterClass.Id?
        +classLevels: Map#lt;CharacterClass.Id, Level#gt;
        +classes: List#lt;CharacterClass#gt;
        +expertise: Set#lt;Skill#gt;
        ~feats: List#lt;Feat#gt;
        +features: List#lt;Feature#gt;
        +granted: List#lt;Feature#gt;
        +hitDice: List#lt;CharacterClass.HitDie#gt;
        ~hitPointsAt(index: Int) Int
        +initiative: Int
        ~lastClass: CharacterClass
        +learnedSpells: List#lt;ListedSpell#gt;
        +level: Level
        +levels: List#lt;CharacterBuild.LevelEntry#gt;
        +masteredWeapons: Set#lt;ContentId#gt;
        +maxHp: Int
        +of(baseAbilities: AbilityScores, species: Species, background: Background, backgroundIncrease: Map#lt;Ability, Int#gt;, levels: List#lt;CharacterBuild.LevelEntry#gt;)$ CharacterBuild.Result
        ~originSpellAbility: Ability?
        ~originSpells: Set#lt;Spell.Id#gt;
        +passives: List#lt;Passive#gt;
        ~pickedVariants: List#lt;Feature.Variant#gt;
        +preparedCount(characterClass: CharacterClass) Int
        +preparedWith(prepared: List#lt;Spell.Id#gt;?) List#lt;Spell.Id#gt;
        +prepares(prepared: List#lt;Spell.Id#gt;) Boolean
        +proficiency: Int
        +savingThrows: Set#lt;Ability#gt;
        +scaling: Map#lt;ScalingKey, Int#gt;
        +skills: Set#lt;Skill#gt;
        +species: Species
        +speedIn(armour: List#lt;Armor#gt;) Int
        +spellSlots: SpellSlots
        +spells: List#lt;Spell#gt;
        +spellsAnsweredAt(characterClass: CharacterClass.Id) Set#lt;Spell.Id#gt;
        +spellsOf(characterClass: CharacterClass.Id) Set#lt;Spell.Id#gt;
        +spellsWith(prepared: List#lt;Spell.Id#gt;?) List#lt;Spell#gt;
        ~then(entry: CharacterBuild.LevelEntry) CharacterBuild.Result
        +unprepared: Set#lt;Spell.Id#gt;
        +unpreparedWith(prepared: List#lt;Spell.Id#gt;?) Set#lt;Spell.Id#gt;
        +untrainedIn(armour: List#lt;Armor#gt;) Boolean
    }
    class `CharacterBuild.Answer` {
        <<sealed interface>>
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Abilities` {
        +cap: CharacterBuild.Answer.Abilities.Cap
        +increases: Map#lt;Ability, Int#gt;
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Abilities.Cap` {
        <<enum>>
        Twenty
        Thirty
        +score: Int
    }
    class `CharacterBuild.Answer.Expertise` {
        +summary: AnswerSummary
        +values: Set#lt;Skill#gt;
    }
    class `CharacterBuild.Answer.Feats` {
        +feats: List#lt;Feat#gt;
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Invocation` {
        <<data>>
        +invocation: Invocation
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Lineage` {
        <<data>>
        +lineage: Feature
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Skills` {
        +summary: AnswerSummary
        +values: Set#lt;Skill#gt;
    }
    class `CharacterBuild.Answer.SpellAbility` {
        <<data>>
        +ability: Ability
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Spells` {
        +spells: List#lt;ListedSpell#gt;
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Subclass` {
        <<data>>
        +subclass: Subclass
        +summary: AnswerSummary
    }
    class `CharacterBuild.Answer.Variant` {
        <<data>>
        +summary: AnswerSummary
        +variant: Feature.Variant
    }
    class `CharacterBuild.Answer.WeaponMastery` {
        +summary: AnswerSummary
        +weapons: Set#lt;ContentId#gt;
    }
    class `CharacterBuild.Finding` {
        <<sealed interface>>
    }
    class `CharacterBuild.Finding.HitDieFace` {
        <<data>>
        +face: Int
        +index: Int
    }
    class `CharacterBuild.Finding.IncreaseBeyondBackground` {
        <<data>>
        +total: Int
    }
    class `CharacterBuild.Finding.IncreaseOutOfRange` {
        <<data>>
        +ability: Ability
        +amount: Int
    }
    class `CharacterBuild.Finding.IncreaseOutsideBackground` {
        <<data>>
        +ability: Ability
    }
    class `CharacterBuild.Finding.NoLevelData` {
        <<data>>
        +characterClass: CharacterClass.Id
        +level: Level
    }
    class `CharacterBuild.Finding.NoLevels` {
        <<data object>>
    }
    class `CharacterBuild.Finding.TooManyLevels` {
        <<data>>
        +count: Int
    }
    class `CharacterBuild.LevelEntry` {
        +answers: List#lt;CharacterBuild.Answer#gt;
        +characterClass: CharacterClass
        +hitDie: Int?
    }
    class `CharacterBuild.Result` {
        <<sealed interface>>
    }
    class `CharacterBuild.Result.Built` {
        +build: CharacterBuild
    }
    class `CharacterBuild.Result.Refused` {
        +findings: List#lt;CharacterBuild.Finding#gt;
    }
    class `CharacterClass` {
        value Id(id: ContentId)
        +armorTraining: ArmorTraining
        +choicesAt(level: Level) List#lt;CharacterClass.Choice#gt;
        +focus: Item.Focus?
        +grantsAt(level: Level) List#lt;Feature#gt;
        +hitDie: CharacterClass.HitDie
        +id: CharacterClass.Id
        +levels: Map#lt;Level, SpellSlots#gt;
        +pactMagic: Boolean
        +primaryAbilities: List#lt;Ability#gt;
        +priority: List#lt;Ability#gt;
        +savingThrows: Set#lt;Ability#gt;
        +scalingAt(level: Level) Map#lt;ScalingKey, Int#gt;
        +spellList: List#lt;ListedSpell#gt;
        +spellbook: Map#lt;Level, CharacterClass.Spellbook#gt;
        +spellcastingAbility: Ability?
        +subclasses: List#lt;Subclass#gt;
        +tools: List#lt;ContentId#gt;
        +weaponTraining: WeaponTraining
    }
    class `CharacterClass.Choice` {
        <<sealed interface>>
        +count: Int
    }
    class `CharacterClass.Choice.AbilityIncrease` {
        <<data>>
        +count: Int
        +feat: Feat
    }
    class `CharacterClass.Choice.Cantrips` {
        <<data>>
        +count: Int
    }
    class `CharacterClass.Choice.Expertise` {
        +ID: String$
        +count: Int
        +from: List#lt;Skill#gt;
        +id: String
    }
    class `CharacterClass.Choice.FightingStyle` {
        +ID: String$
        +count: Int
        +feats: List#lt;Feat#gt;
        +id: String
    }
    class `CharacterClass.Choice.GeneralFeat` {
        +count: Int
        +feats: List#lt;Feat#gt;
    }
    class `CharacterClass.Choice.Invocations` {
        +count: Int
        +from: List#lt;Invocation#gt;
    }
    class `CharacterClass.Choice.Skills` {
        +ID: String$
        +count: Int
        +from: List#lt;Skill#gt;
        +id: String
    }
    class `CharacterClass.Choice.Spells` {
        <<data>>
        +count: Int
    }
    class `CharacterClass.Choice.SpellsFrom` {
        +count: Int
        +from: List#lt;ListedSpell#gt;
        +id: String
    }
    class `CharacterClass.Choice.Subclass` {
        <<data object>>
        +count: Int
    }
    class `CharacterClass.Choice.Variant` {
        +asks: Map#lt;Feature.Variant, List#lt;CharacterClass.Choice#gt;#gt;
        +count: Int
        +feature: Feature
    }
    class `CharacterClass.Choice.WeaponMastery` {
        <<data>>
        +count: Int
        +melee: Boolean
    }
    class `CharacterClass.HitDie` {
        <<enum>>
        D6
        D8
        D10
        D12
        +die: Die
        +fixedValue: Int
    }
    class `CharacterClass.Spellbook` {
        <<data>>
        +prepared: Int
        +size: Int
    }
    class `Invocation` {
        +asks: List#lt;CharacterClass.Choice#gt;
        +feature: Feature
        +plays: Boolean
        +prerequisite: Invocation.Prerequisite
        +tells: Boolean
    }
    class `Invocation.Prerequisite` {
        +NONE: Invocation.Prerequisite$
        +cantrip: Invocation.Prerequisite.Cantrip?
        +features: Set#lt;Feature.Id#gt;
        +level: Level?
        +metBy(classLevel: Level, had: Set#lt;Feature.Id#gt;, known: List#lt;ListedSpell#gt;) Boolean
    }
    class `Invocation.Prerequisite.Cantrip` {
        <<enum>>
        Damage
        Attack
        +isMetBy(spell: ListedSpell) Boolean
    }
    class `MartialArtsBar` {
        <<enum>>
        Armour
        Shield
        NonMonkWeapon
    }
    class `OriginPick` {
        <<sealed interface>>
        +answer: CharacterBuild.Answer
    }
    class `OriginPick.Lineage` {
        <<data>>
        +answer: CharacterBuild.Answer
        +lineage: Feature
    }
    class `OriginPick.OriginFeat` {
        <<data>>
        +answer: CharacterBuild.Answer
        +feat: Feat
    }
    class `OriginPick.Proficiency` {
        <<data>>
        +answer: CharacterBuild.Answer
        +skill: Skill
    }
    class `OriginPick.SpellAbility` {
        <<data>>
        +ability: Ability
        +answer: CharacterBuild.Answer
    }
    class `Pick` {
        <<sealed interface>>
        +answer: CharacterBuild.Answer
    }
    class `Pick.Expertise` {
        <<data>>
        +answer: CharacterBuild.Answer
        +skill: Skill
    }
    class `Pick.FightingStyle` {
        <<data>>
        +answer: CharacterBuild.Answer
        +feat: Feat
    }
    class `Pick.GeneralFeat` {
        <<data>>
        +answer: CharacterBuild.Answer
        +feat: Feat
    }
    class `Pick.Increase` {
        <<data>>
        +ability: Ability
        +answer: CharacterBuild.Answer
    }
    class `Pick.Invocation` {
        <<data>>
        +answer: CharacterBuild.Answer
        +invocation: Invocation
    }
    class `Pick.LearnedSpell` {
        <<data>>
        +answer: CharacterBuild.Answer
        +spell: ListedSpell
    }
    class `Pick.Mastery` {
        <<data>>
        +answer: CharacterBuild.Answer
        +weapon: ContentId
    }
    class `Pick.Proficiency` {
        <<data>>
        +answer: CharacterBuild.Answer
        +skill: Skill
    }
    class `Pick.Subclass` {
        <<data>>
        +answer: CharacterBuild.Answer
        +subclass: Subclass
    }
    class `Pick.Variant` {
        <<data>>
        +answer: CharacterBuild.Answer
        +variant: Feature.Variant
    }
    class `Pregen` {
        value Id(id: ContentId)
        +build: CharacterBuild
        +equipment: List#lt;ContentId#gt;
        +hero: String?
        +id: Pregen.Id
        +name: String
    }
    class `Species` {
        +choices: List#lt;OriginChoice#gt;
        +creatureType: CreatureType
        +id: ContentId
        +size: Size?
        +speed: Int
        +traits: List#lt;Feature#gt;
    }
    class `Subclass` {
        value Id(id: ContentId)
        +edition2014: Boolean
        +featuresTo(level: Level) List#lt;Feature#gt;
        +id: Subclass.Id
        +name: String
    }
    `Character.Equipped` <|.. `Character.Equipped.Held`
    `Character.Equipped` <|.. `Character.Equipped.Wielded`
    `Character.Equipped` <|.. `Character.Equipped.Worn`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Abilities`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Expertise`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Feats`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Invocation`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Lineage`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Skills`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.SpellAbility`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Spells`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Subclass`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Variant`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.WeaponMastery`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.HitDieFace`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.IncreaseBeyondBackground`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.IncreaseOutOfRange`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.IncreaseOutsideBackground`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.NoLevelData`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.NoLevels`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.TooManyLevels`
    `CharacterBuild.Result` <|.. `CharacterBuild.Result.Built`
    `CharacterBuild.Result` <|.. `CharacterBuild.Result.Refused`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.AbilityIncrease`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Cantrips`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Expertise`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.FightingStyle`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.GeneralFeat`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Invocations`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Skills`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.SpellsFrom`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Spells`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Subclass`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Variant`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.WeaponMastery`
    `Numbers` <|.. `Character`
    `OriginPick` <|.. `OriginPick.Lineage`
    `OriginPick` <|.. `OriginPick.OriginFeat`
    `OriginPick` <|.. `OriginPick.Proficiency`
    `OriginPick` <|.. `OriginPick.SpellAbility`
    `Pick` <|.. `Pick.Expertise`
    `Pick` <|.. `Pick.FightingStyle`
    `Pick` <|.. `Pick.GeneralFeat`
    `Pick` <|.. `Pick.Increase`
    `Pick` <|.. `Pick.Invocation`
    `Pick` <|.. `Pick.LearnedSpell`
    `Pick` <|.. `Pick.Mastery`
    `Pick` <|.. `Pick.Proficiency`
    `Pick` <|.. `Pick.Subclass`
    `Pick` <|.. `Pick.Variant`
    `AnswerSummary` --> `Invocation` : invocation
    `AnswerSummary` --> `Subclass` : subclass
    `CharacterBuild.Answer.Abilities` *-- `CharacterBuild.Answer.Abilities.Cap` : cap
    `CharacterBuild.Answer.Abilities` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Expertise` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Feats` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Invocation` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Invocation` --> `Invocation` : invocation
    `CharacterBuild.Answer.Lineage` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Skills` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.SpellAbility` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Spells` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Subclass` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.Subclass` --> `Subclass` : subclass
    `CharacterBuild.Answer.Variant` --> `AnswerSummary` : summary
    `CharacterBuild.Answer.WeaponMastery` --> `AnswerSummary` : summary
    `CharacterBuild.Answer` --> `AnswerSummary` : summary
    `CharacterBuild.Finding.NoLevelData` ..> `CharacterClass` : characterClass
    `CharacterBuild.LevelEntry` --> `CharacterBuild.Answer` : answers
    `CharacterBuild.LevelEntry` --> `CharacterClass` : characterClass
    `CharacterBuild.Result.Built` --> `CharacterBuild` : build
    `CharacterBuild.Result.Refused` --> `CharacterBuild.Finding` : findings
    `CharacterBuild` *-- `CharacterBuild.LevelEntry` : levels
    `CharacterBuild` --> `Background` : background
    `CharacterBuild` --> `CharacterClass.HitDie` : hitDice
    `CharacterBuild` --> `CharacterClass` : classes, lastClass
    `CharacterBuild` --> `Species` : species
    `CharacterBuild` ..> `CharacterClass` : classLevels
    `CharacterClass.Choice.Invocations` --> `Invocation` : from
    `CharacterClass.Choice.Variant` --> `CharacterClass.Choice` : asks
    `CharacterClass` *-- `CharacterClass.Choice` : choices
    `CharacterClass` *-- `CharacterClass.HitDie` : hitDie
    `CharacterClass` *-- `CharacterClass.Spellbook` : spellbook
    `CharacterClass` --> `Subclass` : subclasses
    `Character` *-- `Character.Equipped.Wielded` : wielded
    `Character` --> `CharacterBuild` : build
    `Character` --> `MartialArtsBar` : martialArtsBar
    `Invocation.Prerequisite` *-- `Invocation.Prerequisite.Cantrip` : cantrip
    `Invocation` *-- `Invocation.Prerequisite` : prerequisite
    `Invocation` --> `CharacterClass.Choice` : asks
    `OriginPick.Lineage` --> `CharacterBuild.Answer` : answer
    `OriginPick.OriginFeat` --> `CharacterBuild.Answer` : answer
    `OriginPick.Proficiency` --> `CharacterBuild.Answer` : answer
    `OriginPick.SpellAbility` --> `CharacterBuild.Answer` : answer
    `OriginPick` --> `CharacterBuild.Answer` : answer
    `Pick.Expertise` --> `CharacterBuild.Answer` : answer
    `Pick.FightingStyle` --> `CharacterBuild.Answer` : answer
    `Pick.GeneralFeat` --> `CharacterBuild.Answer` : answer
    `Pick.Increase` --> `CharacterBuild.Answer` : answer
    `Pick.Invocation` --> `CharacterBuild.Answer` : answer
    `Pick.Invocation` --> `Invocation` : invocation
    `Pick.LearnedSpell` --> `CharacterBuild.Answer` : answer
    `Pick.Mastery` --> `CharacterBuild.Answer` : answer
    `Pick.Proficiency` --> `CharacterBuild.Answer` : answer
    `Pick.Subclass` --> `CharacterBuild.Answer` : answer
    `Pick.Subclass` --> `Subclass` : subclass
    `Pick.Variant` --> `CharacterBuild.Answer` : answer
    `Pick` --> `CharacterBuild.Answer` : answer
    `Pregen` --> `CharacterBuild` : build
```
