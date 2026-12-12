package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What a player made of a character: base scores, its [species], a background and its increase, and each level taken
 * with the answers given there. Holds what follows from those without any feature. Built only by [CharacterBuild.of].
 */
class CharacterBuild private constructor(
    /** The ability scores it began with, before any increase. */
    val base: AbilityScores,
    val species: Species,
    val background: Background,
    backgroundIncrease: Map<Ability, Int>,
    levels: List<LevelEntry>,
) {
    /** What its background added to each ability. */
    val backgroundIncrease: Map<Ability, Int> = backgroundIncrease.toMap()

    /** Each level taken, in the order taken. */
    val levels: List<LevelEntry> = levels.toList()

    /** One level taken, in a class, with the answers given at it. */
    class LevelEntry(val characterClass: CharacterClass, answers: List<Answer>) {
        val answers: List<Answer> = answers.toList()

        override fun equals(other: Any?): Boolean =
            other is LevelEntry && other.characterClass == characterClass && other.answers == answers

        override fun hashCode(): Int = listOf(characterClass, answers).hashCode()

        override fun toString(): String = "LevelEntry(${characterClass.id}, $answers)"
    }

    /** What a player picked at a level. The build checks the numbers in them. */
    sealed interface Answer {
        /** Skills to be proficient in. */
        class Skills(values: Set<Skill>) : Answer {
            val values: Set<Skill> = values.toSet()

            override fun equals(other: Any?): Boolean = other is Skills && other.values == values

            override fun hashCode(): Int = values.hashCode()

            override fun toString(): String = "Skills($values)"
        }

        /** Skills to be proficient in with expertise, which doubles the proficiency bonus with them. */
        class Expertise(values: Set<Skill>) : Answer {
            val values: Set<Skill> = values.toSet()

            override fun equals(other: Any?): Boolean = other is Expertise && other.values == values

            override fun hashCode(): Int = values.hashCode()

            override fun toString(): String = "Expertise($values)"
        }

        /** Spells learned or prepared, those learned for the story among them. */
        class Spells(spells: List<ListedSpell>) : Answer {
            val spells: List<ListedSpell> = spells.toList()

            override fun equals(other: Any?): Boolean = other is Spells && other.spells == spells

            override fun hashCode(): Int = spells.hashCode()

            override fun toString(): String = "Spells(${spells.map { it.id }})"
        }

        /** The subclass chosen for the class of the level it is answered at, as the Fighter's Champion. */
        data class Subclass(val subclass: com.yonatankarp.reroll.dnd.character.Subclass) : Answer

        /** Feats taken, as a Fighting Style or the human's Versatile. */
        class Feats(feats: List<Feat>) : Answer {
            val feats: List<Feat> = feats.toList()

            override fun equals(other: Any?): Boolean = other is Feats && other.feats == feats

            override fun hashCode(): Int = feats.hashCode()

            override fun toString(): String = "Feats(${feats.map { it.id }})"
        }

        /** The variant picked of a feature that has them, as Divine Order's Thaumaturge. */
        data class Variant(val variant: Feature.Variant) : Answer

        /** An Eldritch Invocation taken: its feature the character then has. */
        data class Invocation(val invocation: com.yonatankarp.reroll.dnd.character.Invocation) : Answer

        /** The lineage picked of a species that has them, as an elf's Wood Elf: a feature the character then has. */
        data class Lineage(val lineage: Feature) : Answer

        /** The ability the spells of the species' traits are cast with, as an elf's, a gnome's or a tiefling's. */
        data class SpellAbility(val ability: Ability) : Answer

        /** Weapons whose mastery property the character can use, named by their content. */
        class WeaponMastery(weapons: Set<ContentId>) : Answer {
            val weapons: Set<ContentId> = weapons.toSet()

            override fun equals(other: Any?): Boolean = other is WeaponMastery && other.weapons == weapons

            override fun hashCode(): Int = weapons.hashCode()

            override fun toString(): String = "WeaponMastery($weapons)"
        }

        /** +1 or +2 to some abilities, never past [cap]. */
        class Abilities(increases: Map<Ability, Int>, val cap: Cap) : Answer {
            val increases: Map<Ability, Int> = increases.toMap()

            override fun equals(other: Any?): Boolean = other is Abilities && other.increases == increases && other.cap == cap

            override fun hashCode(): Int = listOf(increases, cap).hashCode()

            override fun toString(): String = "Abilities($increases, $cap)"

            /** The highest score an increase may reach: 20, or 30 for an Epic Boon's. */
            enum class Cap(val score: Int) {
                Twenty(20),
                Thirty(30),
            }
        }
    }

    /** Something wrong with a build as it was given. */
    sealed interface Finding {
        data object NoLevels : Finding

        /** A character has at most 20 levels. */
        data class TooManyLevels(val count: Int) : Finding

        /** A level taken in a class that has no data for it. */
        data class NoLevelData(val characterClass: CharacterClass.Id, val level: Level) : Finding

        /** The background's increase raises an ability the background doesn't list. */
        data class IncreaseOutsideBackground(val ability: Ability) : Finding

        /** An increase is +1 or +2 to one ability. */
        data class IncreaseOutOfRange(val ability: Ability, val amount: Int) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val build: CharacterBuild) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    /** The scores after every increase, each never above its cap and never lowered by one. */
    val abilities: AbilityScores = raised(base, backgroundIncrease, levels)

    /**
     * The class's die maximum at character level 1, its fixed value after, and the Constitution modifier at each, with
     * one more at each level for a feature such as Dwarven Toughness.
     */
    val maxHp: Int
        get() = levels.withIndex().sumOf { (index, entry) ->
            val hitDie = entry.characterClass.hitDie
            (if (index == 0) hitDie.die.sides else hitDie.fixedValue) + abilities[Ability.Constitution].modifier
        } + passives.count { it == Passive.HitPointPerLevel } * level.value

    /** The Hit Point Dice of its levels, in the order taken: resting spends them in this order. */
    val hitDice: List<CharacterClass.HitDie> = levels.map { it.characterClass.hitDie }

    /** The character's level: every class's levels counted. */
    val level: Level = Level.of(levels.size)

    /** The proficiency bonus at the character's level. */
    val proficiency: Int get() = level.proficiencyBonus

    /** The first class's saving throws: a class taken later gives none. */
    val savingThrows: Set<Ability> = levels.first().characterClass.savingThrows

    /** The background's skills and every skill answered, with expertise or not. */
    val skills: Set<Skill> = background.skills + levels.flatMap { entry ->
        entry.answers.flatMap { answer ->
            when (answer) {
                is Answer.Skills -> answer.values
                is Answer.Expertise -> answer.values
                is Answer.Abilities, is Answer.Feats, is Answer.Spells, is Answer.Subclass, is Answer.WeaponMastery,
                is Answer.Variant, is Answer.Lineage, is Answer.Invocation, is Answer.SpellAbility,
                -> emptySet()
            }
        }
    }

    /** The skills answered with expertise. */
    val expertise: Set<Skill> = levels.flatMap { entry ->
        entry.answers.flatMap { answer ->
            when (answer) {
                is Answer.Expertise -> answer.values
                is Answer.Skills, is Answer.Abilities, is Answer.Feats, is Answer.Spells, is Answer.Subclass,
                is Answer.WeaponMastery, is Answer.Variant, is Answer.Lineage,
                is Answer.Invocation, is Answer.SpellAbility,
                -> emptySet()
            }
        }
    }.toSet()

    /** The variants answered at any level, in the order answered. */
    internal val pickedVariants: List<Feature.Variant> = levels.flatMap { entry ->
        entry.answers.mapNotNull { answer ->
            when (answer) {
                is Answer.Variant -> answer.variant
                is Answer.Skills, is Answer.Expertise, is Answer.Abilities, is Answer.Feats, is Answer.Spells,
                is Answer.Subclass, is Answer.WeaponMastery, is Answer.Lineage,
                is Answer.Invocation, is Answer.SpellAbility,
                -> null
            }
        }
    }

    /** The background's feat and every feat answered, in the order taken. */
    internal val feats: List<Feat> = listOfNotNull(background.feat) + levels.flatMap { entry ->
        entry.answers.flatMap { answer ->
            when (answer) {
                is Answer.Feats -> answer.feats
                is Answer.Skills, is Answer.Expertise, is Answer.Abilities, is Answer.Variant, is Answer.Spells,
                is Answer.Subclass, is Answer.WeaponMastery, is Answer.Lineage,
                is Answer.Invocation, is Answer.SpellAbility,
                -> emptyList()
            }
        }
    }

    /** The ability answered for the spells of its species' traits, if any. */
    internal val originSpellAbility: Ability? = levels.flatMap { entry ->
        entry.answers.mapNotNull { answer ->
            when (answer) {
                is Answer.SpellAbility -> answer.ability
                is Answer.Skills, is Answer.Expertise, is Answer.Abilities, is Answer.Feats, is Answer.Spells,
                is Answer.Subclass, is Answer.WeaponMastery, is Answer.Variant, is Answer.Lineage, is Answer.Invocation,
                -> null
            }
        }
    }.firstOrNull()

    /** The spells its species' traits and its lineage keep prepared, which it casts with [originSpellAbility] if answered. */
    internal val originSpells: Set<Spell.Id>
        get() = (species.traits + levels.flatMap { entry -> entry.answers.mapNotNull { it.lineage } })
            .flatMap { it.passives }.flatMap { it.preparedSpells }.map { it.id }.toSet()

    /** The weapons whose mastery property the character can use, answered at any level. */
    val masteredWeapons: Set<ContentId> = levels.flatMap { entry ->
        entry.answers.flatMap { answer ->
            when (answer) {
                is Answer.WeaponMastery -> answer.weapons
                is Answer.Skills, is Answer.Expertise, is Answer.Abilities, is Answer.Feats, is Answer.Spells,
                is Answer.Subclass, is Answer.Variant, is Answer.Lineage, is Answer.Invocation, is Answer.SpellAbility,
                -> emptySet()
            }
        }
    }.toSet()

    /** The levels taken in each class. */
    val classLevels: Map<CharacterClass.Id, Level>

    /**
     * Every feature the character has, each once however often it is granted, in the order first granted: the
     * species' traits, the background's feat's, then level by level what the class grants at it, then the feats
     * answered there, the subclass's features up to its class's level and the lineage picked.
     */
    val features: List<Feature>

    /** What the features do all the time, feature by feature. */
    val passives: List<Passive>

    /** Each scaling number of the class tables, as the last level taken that gives it says. */
    val scaling: Map<ScalingKey, Int>

    /** The Dexterity modifier, and the proficiency bonus for each feature that adds it, as Alert. */
    val initiative: Int get() = abilities[Ability.Dexterity].modifier + passives.sumOf { passive ->
        when (passive) {
            is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.CriticalRange, Passive.SavageAttacker, Passive.TwoWeaponFighting,
            is Passive.InspirationAfterRest, Passive.InitiativeAdvantage, Passive.InitiativeSwap, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
            is Passive.SneakAttack, is Passive.BonusTactics, Passive.JumpsByDexterity, Passive.ClimbSpeed,
            is Passive.SlotRecovery, Passive.PotentCantrip,
            is Passive.CantripRider, is Passive.CheckBonus, Passive.MartialTraining, is Passive.SlotHealing, is Passive.PreparedSpells, is Passive.FreeCasts,
            is Passive.ArmorTraining,
            is Passive.Darkvision, is Passive.Resistance, is Passive.SpeedBonus, Passive.HitPointPerLevel,
            -> 0
            Passive.ProficiencyToInitiative -> proficiency
        }
    }

    /**
     * Every spell answered, in the order answered, then those its features keep prepared, as the Life Domain's: each
     * once.
     */
    val spells: List<Spell>
        get() = (answeredSpells + passives.flatMap { it.preparedSpells }).distinctBy { it.id }

    /** Every spell answered that the rules cast, in the order answered: not those its features keep prepared. */
    internal val answeredSpells: List<Spell>
        get() = learnedSpells.mapNotNull { spell ->
            when (spell) {
                is Spell -> spell
                is StorySpell -> null
            }
        }

    /** Every spell answered, in the order answered, those learned for the story too. */
    val learnedSpells: List<ListedSpell> = levels.flatMap { entry -> entry.answers.flatMap { it.spellsAnswered } }

    /** The spells answered at the levels taken in [characterClass], which are that class's spells. */
    fun spellsAnsweredAt(characterClass: CharacterClass.Id): Set<Spell.Id> = levels
        .filter { it.characterClass.id == characterClass }
        .flatMap { entry -> entry.answers.flatMap { it.spellsAnswered } }
        .map { it.id }.toSet()

    /**
     * The class whose levels grant [feature], with its subclass and the invocations picked at them; null for one the
     * species, the background or a feat gives.
     */
    fun classGranting(feature: Feature.Id): CharacterClass.Id? {
        val taken = mutableMapOf<CharacterClass.Id, Int>()
        return levels.firstOrNull { entry ->
            val characterClass = entry.characterClass
            val level = Level.of((taken[characterClass.id] ?: 0) + 1)
            taken[characterClass.id] = level.value
            val granted = characterClass.grantsAt(level) + entry.answers.flatMap { answer ->
                when (answer) {
                    is Answer.Subclass -> answer.subclass.featuresTo(classLevels.getValue(characterClass.id))
                    is Answer.Invocation -> listOf(answer.invocation.feature)
                    is Answer.Feats, is Answer.Lineage, is Answer.Skills, is Answer.Expertise, is Answer.Abilities,
                    is Answer.Spells, is Answer.WeaponMastery, is Answer.Variant, is Answer.SpellAbility,
                    -> emptyList()
                }
            }
            granted.any { it.id == feature }
        }?.characterClass?.id
    }

    /** The class of the last level taken, which a character going up a level goes up in. */
    internal val lastClass: CharacterClass get() = levels.last().characterClass

    /** The build with [entry] taken as its next level, or everything wrong with that, as [of] finds it. */
    internal fun then(entry: LevelEntry): Result = of(base, species, background, backgroundIncrease, levels + entry)

    /** Each class taken, in the order first taken. */
    val classes: List<CharacterClass> = levels.map { it.characterClass }.distinctBy { it.id }

    /** What every class of the character trains it with, and what its features do, together. */
    val armorTraining: ArmorTraining
        get() = (classes.map { it.armorTraining } + passives.mapNotNull { it.armourTrained }.map {
            ArmorTraining(it, shields = false)
        }).reduce { all, next -> all + next }

    /** Two builds are the same when made of the same scores, species, background, increase and levels. */
    override fun equals(other: Any?): Boolean = other is CharacterBuild && other.base == base &&
        other.species == species && other.background == background &&
        other.backgroundIncrease == backgroundIncrease && other.levels == levels

    override fun hashCode(): Int = listOf(base, species, background, backgroundIncrease, levels).hashCode()

    /**
     * The species' speed in feet with what its features add, as a wood elf's 5, 10 less in any of [armour] the
     * character is too weak for, and never below 0.
     */
    fun speedIn(armour: List<Armor>): Int = maxOf(
        0,
        species.speed + passives.sumOf { it.speedBonus } -
            if (armour.any { it.slows(abilities[Ability.Strength]) }) SLOWED else 0,
    )

    /** Whether any of [armour] is of a type neither its classes nor its features train it with. */
    fun untrainedIn(armour: List<Armor>): Boolean = armour.any { !armorTraining.covers(it) }

    /**
     * One casting class's slots at its level; two or more with Spellcasting add their caster levels on the multiclass
     * table. When that table can't be used, the slots of the last level that gave any, Pact Magic's too.
     */
    val spellSlots: SpellSlots

    init {
        val reached = mutableMapOf<CharacterClass.Id, Level>()
        val casters = mutableMapOf<CharacterClass.Id, SpellSlots.Caster>()
        var last = SpellSlots.None
        val numbers = mutableMapOf<ScalingKey, Int>()
        for (entry in levels) {
            val characterClass = entry.characterClass
            val level = Level.of((reached[characterClass.id]?.value ?: 0) + 1)
            reached[characterClass.id] = level
            val own = characterClass.levels.getValue(level)
            if (!own.isEmpty) last = own
            if (!own.isEmpty && !characterClass.pactMagic) casters[characterClass.id] = SpellSlots.Caster(own, level)
            numbers += characterClass.scalingAt(level)
        }
        classLevels = reached.toMap()
        scaling = numbers.toMap()
        spellSlots = SpellSlots.multiclass(casters.values.toList()) ?: last
        val taken = mutableMapOf<CharacterClass.Id, Int>()
        features = (species.traits + listOfNotNull(background.feat?.grant) + levels.flatMap { entry ->
            val characterClass = entry.characterClass
            val level = Level.of((taken[characterClass.id] ?: 0) + 1)
            taken[characterClass.id] = level.value
            characterClass.grantsAt(level) + entry.answers.flatMap { answer ->
                when (answer) {
                    is Answer.Feats -> answer.feats.mapNotNull { it.grant }
                    is Answer.Subclass -> answer.subclass.featuresTo(reached.getValue(characterClass.id))
                    is Answer.Lineage -> listOf(answer.lineage)
                    is Answer.Invocation -> listOf(answer.invocation.feature)
                    is Answer.Skills, is Answer.Expertise, is Answer.Abilities, is Answer.Spells,
                    is Answer.WeaponMastery, is Answer.Variant, is Answer.SpellAbility,
                    -> emptyList()
                }
            }
        }).distinctBy { it.id }
        passives = features.flatMap { it.passivesWith(pickedVariants) }
    }

    companion object {
        /** The build, or everything wrong with it: the level count, then the background's increase, then each level. */
        fun of(
            baseAbilities: AbilityScores,
            species: Species,
            background: Background,
            backgroundIncrease: Map<Ability, Int>,
            levels: List<LevelEntry>,
        ): Result {
            val findings = buildList {
                if (levels.isEmpty()) add(Finding.NoLevels)
                if (levels.size > MAX_LEVELS) add(Finding.TooManyLevels(levels.size))
                addAll(outOfRange(backgroundIncrease))
                Ability.entries.filter { it in backgroundIncrease && it !in background.abilities }
                    .forEach { add(Finding.IncreaseOutsideBackground(it)) }
                val reached = mutableMapOf<CharacterClass.Id, Int>()
                for (entry in levels.take(MAX_LEVELS)) {
                    val characterClass = entry.characterClass
                    val level = Level.of((reached[characterClass.id] ?: 0) + 1)
                    reached[characterClass.id] = level.value
                    if (level !in characterClass.levels) add(Finding.NoLevelData(characterClass.id, level))
                    addAll(increases(entry).flatMap { (increase, _) -> outOfRange(increase) })
                }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(CharacterBuild(baseAbilities, species, background, backgroundIncrease, levels))
        }
    }
}

private const val MAX_LEVELS = 20

private const val SLOWED = 10

private const val BACKGROUND_CAP = 20

private fun outOfRange(increase: Map<Ability, Int>): List<CharacterBuild.Finding> =
    Ability.entries.mapNotNull { ability ->
        increase[ability]?.takeIf { it !in 1..2 }?.let { CharacterBuild.Finding.IncreaseOutOfRange(ability, it) }
    }

/** A level's ability increases, each with its cap. */
private fun increases(entry: CharacterBuild.LevelEntry): List<Pair<Map<Ability, Int>, Int>> =
    entry.answers.mapNotNull { answer ->
        when (answer) {
            is CharacterBuild.Answer.Abilities -> answer.increases to answer.cap.score
            is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Feats,
            is CharacterBuild.Answer.Spells, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
            is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage,
            is CharacterBuild.Answer.Invocation, is CharacterBuild.Answer.SpellAbility,
            -> null
        }
    }

// The background's increase first, capped at 20, then each level's in order. A score already past a cap stays.
private fun raised(
    base: AbilityScores,
    backgroundIncrease: Map<Ability, Int>,
    levels: List<CharacterBuild.LevelEntry>,
): AbilityScores {
    val scores = Ability.entries.associateWith { base[it].value }.toMutableMap()
    for ((increase, cap) in listOf(backgroundIncrease to BACKGROUND_CAP) + levels.flatMap(::increases)) {
        for (ability in Ability.entries) {
            val score = scores.getValue(ability)
            scores[ability] = maxOf(score, minOf(cap, score + (increase[ability] ?: 0)))
        }
    }
    fun score(ability: Ability) = Ability.Score.of(scores.getValue(ability))
    return AbilityScores(
        strength = score(Ability.Strength),
        dexterity = score(Ability.Dexterity),
        constitution = score(Ability.Constitution),
        intelligence = score(Ability.Intelligence),
        wisdom = score(Ability.Wisdom),
        charisma = score(Ability.Charisma),
    )
}

/** The spells this feature keeps prepared: none for any other feature. */
private val Passive.preparedSpells: List<Spell>
    get() = when (this) {
        is Passive.PreparedSpells -> spells
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.SneakAttack, is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus,
        is Passive.SlotHealing, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining, is Passive.FreeCasts,
        -> emptyList()
    }

/** The armour this feature trains with: null for any other feature. */
private val Passive.armourTrained: Set<Armor.Type>?
    get() = when (this) {
        is Passive.ArmorTraining -> types
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.SneakAttack, is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus,
        is Passive.SlotHealing, is Passive.PreparedSpells, is Passive.FreeCasts, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> null
    }

/** The feet this feature adds to the speed: 0 for any other feature. */
private val Passive.speedBonus: Int
    get() = when (this) {
        is Passive.SpeedBonus -> feet
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.AdvantageOnChecks, is Passive.RescuedCheck, is Passive.SneakAttack,
        is Passive.BonusTactics, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> 0
    }

/** The lineage this answer picks: null for any other answer. */
private val CharacterBuild.Answer.lineage: Feature?
    get() = when (this) {
        is CharacterBuild.Answer.Lineage -> lineage
        is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
        is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Spells, is CharacterBuild.Answer.Subclass,
        is CharacterBuild.Answer.WeaponMastery, is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.SpellAbility,
        is CharacterBuild.Answer.Invocation,
        -> null
    }

/** The spells this answer learns or prepares; none for any other answer. */
private val CharacterBuild.Answer.spellsAnswered: List<ListedSpell>
    get() = when (this) {
        is CharacterBuild.Answer.Spells -> spells
        is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
        is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
        is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.Invocation,
        is CharacterBuild.Answer.SpellAbility,
        -> emptyList()
    }
