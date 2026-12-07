# `dnd.character`

The classes of `com.yonatankarp.reroll.dnd.character`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Background` {
        +abilities: Set#lt;Ability#gt;
        +feat: Feat?
        +skills: Set#lt;Skill#gt;
    }
    class `Character` {
        +actions: List#lt;KnownAction#gt;
        +armorClass: Int
        +armorClassUnarmored(base: Int) Int?
        +proficiency: Int
        +speed: Int
        +spellAbility: Ability?
        +spellAttackBonus: Int
        +spellModifier: Int
        +spellSaveDc: Int
        +spells: List#lt;Spell#gt;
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
        ~answeredSpells: List#lt;Spell#gt;
        ~armorTraining: ArmorTraining
        +classLevels: Map#lt;CharacterClass.Id, Level#gt;
        +classes: List#lt;CharacterClass#gt;
        +expertise: Set#lt;Skill#gt;
        +features: List#lt;Feature#gt;
        +hitDice: List#lt;CharacterClass.HitDie#gt;
        +initiative: Int
        ~lastClass: CharacterClass
        +level: Level
        +masteredWeapons: Set#lt;ContentId#gt;
        +maxHp: Int
        +of(baseAbilities: AbilityScores, species: Species, background: Background, backgroundIncrease: Map#lt;Ability, Int#gt;, levels: List#lt;CharacterBuild.LevelEntry#gt;)$ CharacterBuild.Result
        +passives: List#lt;Passive#gt;
        +proficiency: Int
        +savingThrows: Set#lt;Ability#gt;
        +scaling: Map#lt;ScalingKey, Int#gt;
        +skills: Set#lt;Skill#gt;
        +species: Species
        +speedIn(armour: List#lt;Armor#gt;) Int
        +spellSlots: SpellSlots
        +spells: List#lt;Spell#gt;
        ~then(entry: CharacterBuild.LevelEntry) CharacterBuild.Result
        +untrainedIn(armour: List#lt;Armor#gt;) Boolean
    }
    class `CharacterBuild.Answer` {
        <<sealed interface>>
    }
    class `CharacterBuild.Answer.Abilities` {
        +cap: CharacterBuild.Answer.Abilities.Cap
        +increases: Map#lt;Ability, Int#gt;
    }
    class `CharacterBuild.Answer.Abilities.Cap` {
        <<enum>>
        Twenty
        Thirty
        +score: Int
    }
    class `CharacterBuild.Answer.Expertise` {
        +values: Set#lt;Skill#gt;
    }
    class `CharacterBuild.Answer.Feats` {
        +feats: List#lt;Feat#gt;
    }
    class `CharacterBuild.Answer.Skills` {
        +values: Set#lt;Skill#gt;
    }
    class `CharacterBuild.Answer.Spells` {
        +spells: List#lt;Spell#gt;
    }
    class `CharacterBuild.Answer.Subclass` {
        <<data>>
        +subclass: Subclass
    }
    class `CharacterBuild.Answer.Variant` {
        +variant: Feature.Variant
    }
    class `CharacterBuild.Answer.WeaponMastery` {
        +weapons: Set#lt;ContentId#gt;
    }
    class `CharacterBuild.Finding` {
        <<sealed interface>>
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
        +grantsAt(level: Level) List#lt;Feature#gt;
        +hitDie: CharacterClass.HitDie
        +id: CharacterClass.Id
        +levels: Map#lt;Level, SpellSlots#gt;
        +pactMagic: Boolean
        +savingThrows: Set#lt;Ability#gt;
        +scalingAt(level: Level) Map#lt;ScalingKey, Int#gt;
        +spellList: List#lt;Spell#gt;
        +spellcastingAbility: Ability?
        +subclasses: List#lt;Subclass#gt;
        +weaponTraining: WeaponTraining
    }
    class `CharacterClass.Choice` {
        <<sealed interface>>
    }
    class `CharacterClass.Choice.Expertise` {
        +from: List#lt;Skill#gt;
    }
    class `CharacterClass.Choice.Spells` {
        <<data object>>
    }
    class `CharacterClass.Choice.Subclass` {
        <<data object>>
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
    class `Pick` {
        <<sealed interface>>
        +answer: CharacterBuild.Answer
    }
    class `Pick.Expertise` {
        <<data>>
        +answer: CharacterBuild.Answer
        +skill: Skill
    }
    class `Pick.LearnedSpell` {
        <<data>>
        +answer: CharacterBuild.Answer
        +spell: Spell
    }
    class `Pick.Subclass` {
        <<data>>
        +answer: CharacterBuild.Answer
        +subclass: Subclass
    }
    class `Pregen` {
        value Id(id: ContentId)
        +build: CharacterBuild
        +equipment: List#lt;ContentId#gt;
        +id: Pregen.Id
        +name: String
    }
    class `Species` {
        +speed: Int
        +traits: List#lt;Feature#gt;
    }
    class `Subclass` {
        value Id(id: ContentId)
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
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Skills`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Spells`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Subclass`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.Variant`
    `CharacterBuild.Answer` <|.. `CharacterBuild.Answer.WeaponMastery`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.IncreaseOutOfRange`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.IncreaseOutsideBackground`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.NoLevelData`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.NoLevels`
    `CharacterBuild.Finding` <|.. `CharacterBuild.Finding.TooManyLevels`
    `CharacterBuild.Result` <|.. `CharacterBuild.Result.Built`
    `CharacterBuild.Result` <|.. `CharacterBuild.Result.Refused`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Expertise`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Spells`
    `CharacterClass.Choice` <|.. `CharacterClass.Choice.Subclass`
    `Pick` <|.. `Pick.Expertise`
    `Pick` <|.. `Pick.LearnedSpell`
    `Pick` <|.. `Pick.Subclass`
    `CharacterBuild.Answer.Abilities` *-- `CharacterBuild.Answer.Abilities.Cap` : cap
    `CharacterBuild.Answer.Subclass` --> `Subclass` : subclass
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
    `CharacterClass` *-- `CharacterClass.Choice` : choices
    `CharacterClass` *-- `CharacterClass.HitDie` : hitDie
    `CharacterClass` --> `Subclass` : subclasses
    `Character` --> `CharacterBuild` : build
    `Pick.Expertise` --> `CharacterBuild.Answer` : answer
    `Pick.LearnedSpell` --> `CharacterBuild.Answer` : answer
    `Pick.Subclass` --> `CharacterBuild.Answer` : answer
    `Pick.Subclass` --> `Subclass` : subclass
    `Pick` --> `CharacterBuild.Answer` : answer
    `Pregen` --> `CharacterBuild` : build
```
