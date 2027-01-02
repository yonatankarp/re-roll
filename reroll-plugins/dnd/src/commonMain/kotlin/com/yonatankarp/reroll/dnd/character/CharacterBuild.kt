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

    /**
     * One level taken, in a class, with the answers given at it, and the face its Hit Die showed when its Hit Points
     * were rolled: null for the class's fixed value.
     */
    class LevelEntry(val characterClass: CharacterClass, answers: List<Answer>, val hitDie: Int? = null) {
        val answers: List<Answer> = answers.toList()

        override fun equals(other: Any?): Boolean =
            other is LevelEntry && other.characterClass == characterClass && other.answers == answers && other.hitDie == hitDie

        override fun hashCode(): Int = listOf(characterClass, answers, hitDie).hashCode()

        override fun toString(): String = "LevelEntry(${characterClass.id}, $answers${hitDie?.let { ", hitDie=$it" }.orEmpty()})"
    }

    /** What a player picked at a level. The build checks the numbers in them. */
    sealed interface Answer {
        /** What it adds to what the build folds together over all its answers. */
        val summary: AnswerSummary

        /** Skills to be proficient in. */
        class Skills(values: Set<Skill>) : Answer {
            val values: Set<Skill> = values.toSet()

            override val summary: AnswerSummary get() = AnswerSummary(skills = values)

            override fun equals(other: Any?): Boolean = other is Skills && other.values == values

            override fun hashCode(): Int = values.hashCode()

            override fun toString(): String = "Skills($values)"
        }

        /** Skills to be proficient in with expertise, which doubles the proficiency bonus with them. */
        class Expertise(values: Set<Skill>) : Answer {
            val values: Set<Skill> = values.toSet()

            override val summary: AnswerSummary get() = AnswerSummary(skills = values, expertise = values)

            override fun equals(other: Any?): Boolean = other is Expertise && other.values == values

            override fun hashCode(): Int = values.hashCode()

            override fun toString(): String = "Expertise($values)"
        }

        /** Spells learned or prepared, those learned for the story among them. */
        class Spells(spells: List<ListedSpell>) : Answer {
            val spells: List<ListedSpell> = spells.toList()

            override val summary: AnswerSummary get() = AnswerSummary(spells = spells)

            override fun equals(other: Any?): Boolean = other is Spells && other.spells == spells

            override fun hashCode(): Int = spells.hashCode()

            override fun toString(): String = "Spells(${spells.map { it.id }})"
        }

        /** The subclass chosen for the class of the level it is answered at, as the Fighter's Champion. */
        data class Subclass(val subclass: com.yonatankarp.reroll.dnd.character.Subclass) : Answer {
            override val summary: AnswerSummary get() = AnswerSummary(subclass = subclass)
        }

        /** Feats taken, as a Fighting Style or the human's Versatile. */
        class Feats(feats: List<Feat>) : Answer {
            val feats: List<Feat> = feats.toList()

            override val summary: AnswerSummary get() = AnswerSummary(feats = feats)

            override fun equals(other: Any?): Boolean = other is Feats && other.feats == feats

            override fun hashCode(): Int = feats.hashCode()

            override fun toString(): String = "Feats(${feats.map { it.id }})"
        }

        /** The variant picked of a feature that has them, as Divine Order's Thaumaturge. */
        data class Variant(val variant: Feature.Variant) : Answer {
            override val summary: AnswerSummary get() = AnswerSummary(variant = variant)
        }

        /** An Eldritch Invocation taken: its feature the character then has. */
        data class Invocation(val invocation: com.yonatankarp.reroll.dnd.character.Invocation) : Answer {
            override val summary: AnswerSummary get() = AnswerSummary(invocation = invocation)
        }

        /** The lineage picked of a species that has them, as an elf's Wood Elf: a feature the character then has. */
        data class Lineage(val lineage: Feature) : Answer {
            override val summary: AnswerSummary get() = AnswerSummary(lineage = lineage)
        }

        /** The ability the spells of the species' traits are cast with, as an elf's, a gnome's or a tiefling's. */
        data class SpellAbility(val ability: Ability) : Answer {
            override val summary: AnswerSummary get() = AnswerSummary(spellAbility = ability)
        }

        /** Weapons whose mastery property the character can use, named by their content. */
        class WeaponMastery(weapons: Set<ContentId>) : Answer {
            val weapons: Set<ContentId> = weapons.toSet()

            override val summary: AnswerSummary get() = AnswerSummary(weapons = weapons)

            override fun equals(other: Any?): Boolean = other is WeaponMastery && other.weapons == weapons

            override fun hashCode(): Int = weapons.hashCode()

            override fun toString(): String = "WeaponMastery($weapons)"
        }

        /** +1 or +2 to some abilities, never past [cap]. */
        class Abilities(increases: Map<Ability, Int>, val cap: Cap) : Answer {
            val increases: Map<Ability, Int> = increases.toMap()

            override val summary: AnswerSummary get() = AnswerSummary.NOTHING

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

        /**
         * The background's increase adds up to [total], more than a background allows: +2 to one ability and +1 to
         * another, or +1 to three, each 3 in all.
         */
        data class IncreaseBeyondBackground(val total: Int) : Finding

        /** A rolled Hit Die face on the first level, which always takes the die's maximum, or one the die can't show. */
        data class HitDieFace(val index: Int, val face: Int) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val build: CharacterBuild) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    /** The scores after every increase, each never above its cap and never lowered by one. */
    val abilities: AbilityScores = raised(base, backgroundIncrease, levels)

    /**
     * The class's die maximum at character level 1, after it the face rolled or the fixed value, and the Constitution
     * modifier at each, each level at least 1, with one more at each level for a feature such as Dwarven Toughness.
     */
    val maxHp: Int
        get() = levels.indices.sumOf(::hitPointsAt) + passives.count { it == Passive.HitPointPerLevel } * level.value

    /** What the level at [index] of [levels] adds to the Hit Point maximum, Constitution counted: at least 1. */
    internal fun hitPointsAt(index: Int): Int {
        val entry = levels[index]
        val hitDie = entry.characterClass.hitDie
        val base = if (index == 0) hitDie.die.sides else entry.hitDie ?: hitDie.fixedValue
        return maxOf(1, base + abilities[Ability.Constitution].modifier)
    }

    /** The Hit Point Dice of its levels, in the order taken: resting spends them in this order. */
    val hitDice: List<CharacterClass.HitDie> = levels.map { it.characterClass.hitDie }

    /** The character's level: every class's levels counted. */
    val level: Level = Level.of(levels.size)

    /** The proficiency bonus at the character's level. */
    val proficiency: Int get() = level.proficiencyBonus

    /** The first class's saving throws: a class taken later gives none. */
    val savingThrows: Set<Ability> = levels.first().characterClass.savingThrows

    /** The background's skills and every skill answered, with expertise or not. */
    val skills: Set<Skill> = background.skills + levels.flatMap { entry -> entry.answers.flatMap { it.summary.skills } }

    /** The skills answered with expertise. */
    val expertise: Set<Skill> = levels.flatMap { entry -> entry.answers.flatMap { it.summary.expertise } }.toSet()

    /** The variants answered at any level, in the order answered. */
    internal val pickedVariants: List<Feature.Variant> =
        levels.flatMap { entry -> entry.answers.mapNotNull { it.summary.variant } }

    /** The background's feat and every feat answered, in the order taken. */
    internal val feats: List<Feat> =
        listOfNotNull(background.feat) + levels.flatMap { entry -> entry.answers.flatMap { it.summary.feats } }

    /** The ability answered for the spells of its species' traits, if any. */
    internal val originSpellAbility: Ability? =
        levels.flatMap { entry -> entry.answers.mapNotNull { it.summary.spellAbility } }.firstOrNull()

    /**
     * The spells its species' traits and its lineage keep prepared at its level, those of them it has by then
     * ([features]), which it casts with [originSpellAbility] if answered.
     */
    internal val originSpells: Set<Spell.Id>
        get() {
            val origin = (species.traits + levels.flatMap { entry -> entry.answers.mapNotNull { it.summary.lineage } }).map { it.id }
            return features.filter { it.id in origin }.flatMap { it.passives }.flatMap { it.summary.preparedSpells }.map { it.id }.toSet()
        }

    /**
     * What its class features and feats do all the time, as a form that keeps its features leaves them: [passives]
     * but those of its species' traits and its lineage.
     */
    internal val classAndFeatPassives: List<Passive>
        get() = classAndFeatFeatures.flatMap { it.passivesWith(pickedVariants, features) }

    /** Its class features and feats, as a form that keeps its features leaves them: [features] but its species' traits and its lineage. */
    internal val classAndFeatFeatures: List<Feature>
        get() {
            val origin = (species.traits + levels.flatMap { entry -> entry.answers.mapNotNull { it.summary.lineage } }).map { it.id }.toSet()
            return features.filter { it.id !in origin }
        }

    /** The weapons whose mastery property the character can use, answered at any level. */
    val masteredWeapons: Set<ContentId> = levels.flatMap { entry -> entry.answers.flatMap { it.summary.weapons } }.toSet()

    /** The levels taken in each class. */
    val classLevels: Map<CharacterClass.Id, Level>

    /**
     * Every feature the character is granted, each once however often it is granted, in the order first granted: the
     * species' traits, the background's feat's, then level by level what the class grants at it, then the feats
     * answered there, the subclass's features up to its class's level and the lineage picked. Its sheet lists them all,
     * those that start at a later character level too.
     */
    val granted: List<Feature>

    /** The features [granted] that it has at its character level: those that start at it or before ([Feature.starts]). */
    val features: List<Feature>

    /** What the features do all the time, feature by feature. */
    val passives: List<Passive>

    /** Each scaling number of the class tables, as the last level taken that gives it says. */
    val scaling: Map<ScalingKey, Int>

    /** The Dexterity modifier, and the proficiency bonus for each feature that adds it, as Alert. */
    val initiative: Int get() = abilities[Ability.Dexterity].modifier +
        passives.sumOf { if (it.summary.proficiencyToInitiative) proficiency else 0 }

    /**
     * Every spell answered, in the order answered, then those its features keep prepared, as the Life Domain's: each
     * once. A class's spellbook gives only the spells it prepares by default.
     */
    val spells: List<Spell> get() = spellsWith(null)

    /**
     * Every spell answered, in the order answered, then those its features keep prepared, each once: of a class's
     * spellbook only those [prepared] names, or with none named, those it prepares by default.
     */
    fun spellsWith(prepared: List<Spell.Id>?): List<Spell> =
        (answeredSpells(prepared) + passives.flatMap { it.summary.preparedSpells }).distinctBy { it.id }

    /**
     * Every spell answered that the rules cast and that is prepared, in the order answered: not those its features keep
     * prepared, nor those a class's spellbook holds that [prepared] does not name, or with none named, past the ones it
     * prepares by default.
     */
    private fun answeredSpells(prepared: List<Spell.Id>?): List<Spell> {
        val notPrepared = unpreparedWith(prepared)
        return learnedSpells.filter { it.id !in notPrepared }.mapNotNull { spell ->
            when (spell) {
                is Spell -> spell
                is StorySpell -> null
            }
        }
    }

    /** The spells its classes' spellbooks hold that are not prepared by default, those learned for the story too. */
    val unprepared: Set<Spell.Id> get() = unpreparedWith(null)

    /**
     * The spells its classes' spellbooks hold that [prepared] does not name, or with none named, that are not prepared
     * by default; those learned for the story too.
     */
    fun unpreparedWith(prepared: List<Spell.Id>?): Set<Spell.Id> = classes.flatMap { characterClass ->
        if (prepared == null) unpreparedOf(characterClass) else bookOf(characterClass).filter { it.id !in prepared }
    }.map { it.id }.toSet()

    /**
     * The spells its classes' spellbooks prepare: those [prepared] names, or with none named, the first so many of each
     * book its class's table prepares at the level the character has in it, in the order learned.
     */
    fun preparedWith(prepared: List<Spell.Id>?): List<Spell.Id> =
        prepared ?: classes.flatMap { characterClass -> bookOf(characterClass).take(preparedCount(characterClass)) }.map { it.id }

    /**
     * Whether its classes' spellbooks can have [prepared] ready: each a spell one of the books holds, named once, and
     * no more of them than the books' tables prepare at the levels it has.
     */
    fun prepares(prepared: List<Spell.Id>): Boolean {
        val book = classes.flatMap(::bookOf).map { it.id }.toSet()
        return prepared.size <= classes.sumOf(::preparedCount) && prepared.toSet().size == prepared.size && book.containsAll(prepared)
    }

    /** How many spells [characterClass]'s spellbook prepares at the level the character has in it: 0 with no book. */
    fun preparedCount(characterClass: CharacterClass): Int =
        characterClass.spellbook[classLevels.getValue(characterClass.id)]?.prepared ?: 0

    /**
     * The spells [characterClass]'s spellbook holds, in the order learned: at each level taken in the class, the first
     * levelled spells of its list answered there, as many as the book grows by at that level. Empty for a class that
     * keeps no spellbook.
     */
    fun bookOf(characterClass: CharacterClass): List<ListedSpell> {
        val listed = characterClass.spellList.map { it.id }.toSet()
        var taken = 0
        var size = 0
        return levels.filter { it.characterClass == characterClass }.flatMap { entry ->
            taken++
            val book = characterClass.spellbook[Level.of(taken)] ?: return@flatMap emptyList()
            val grows = maxOf(0, book.size - size)
            size = book.size
            entry.answers.flatMap { it.summary.spells }.filter { !it.level.isCantrip && it.id in listed }.take(grows)
        }
    }

    /**
     * The spells [characterClass]'s spellbook holds that are not prepared: those past the first so many the class's
     * table prepares at the level the character has in it.
     */
    private fun unpreparedOf(characterClass: CharacterClass): List<ListedSpell> {
        // shortcut: a companion prepares the book's first N in learned order; only the player chooses (PrepareChoice).
        val prepared = characterClass.spellbook[classLevels.getValue(characterClass.id)]?.prepared ?: return emptyList()
        return bookOf(characterClass).drop(prepared)
    }

    /** Every spell answered, in the order answered, those learned for the story too. */
    val learnedSpells: List<ListedSpell> = levels.flatMap { entry -> entry.answers.flatMap { it.summary.spells } }

    /** The spells answered at the levels taken in [characterClass], which are that class's spells. */
    fun spellsAnsweredAt(characterClass: CharacterClass.Id): Set<Spell.Id> = levels
        .filter { it.characterClass.id == characterClass }
        .flatMap { entry -> entry.answers.flatMap { it.summary.spells } }
        .map { it.id }.toSet()

    /**
     * The spells of [characterClass]: those answered at its levels, and those the features its levels grant keep
     * prepared, as a Draconic Sorcerer's Draconic Spells are sorcerer spells.
     */
    fun spellsOf(characterClass: CharacterClass.Id): Set<Spell.Id> = spellsAnsweredAt(characterClass) +
        features.filter { classGranting(it.id) == characterClass }
            .flatMap { it.passives }.flatMap { it.summary.preparedSpells }.map { it.id }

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
                answer.summary.subclass?.featuresTo(classLevels.getValue(characterClass.id)).orEmpty() +
                    listOfNotNull(answer.summary.invocation?.feature)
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
        get() = (
            classes.map { it.armorTraining } + passives.mapNotNull { it.summary.armorTraining }.map {
                ArmorTraining(it, shields = false)
            }
            ).reduce { all, next -> all + next }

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
        species.speed + passives.sumOf { it.summary.speed } -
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
        granted = (
            species.traits + listOfNotNull(background.feat?.grant) + levels.flatMap { entry ->
                val characterClass = entry.characterClass
                val level = Level.of((taken[characterClass.id] ?: 0) + 1)
                taken[characterClass.id] = level.value
                characterClass.grantsAt(level) + entry.answers.flatMap { answer ->
                    val summary = answer.summary
                    summary.feats.mapNotNull { it.grant } +
                        summary.subclass?.featuresTo(reached.getValue(characterClass.id)).orEmpty() +
                        listOfNotNull(summary.lineage, summary.invocation?.feature)
                }
            }
            ).distinctBy { it.id }
        features = granted.filter { it.starts.value <= level.value }
        passives = features.flatMap { it.passivesWith(pickedVariants, features) }
    }

    companion object {
        /**
         * The build, or everything wrong with it: the level count, then the background's increase (its amounts, its
         * shape once they are in range, then its abilities), then each level.
         */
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
                val outOfRange = outOfRange(backgroundIncrease)
                addAll(outOfRange)
                if (outOfRange.isEmpty()) beyondBackground(backgroundIncrease)?.let(::add)
                Ability.entries.filter { it in backgroundIncrease && it !in background.abilities }
                    .forEach { add(Finding.IncreaseOutsideBackground(it)) }
                val reached = mutableMapOf<CharacterClass.Id, Int>()
                levels.withIndex().filter { (index, entry) ->
                    entry.hitDie != null && (index == 0 || entry.hitDie !in 1..entry.characterClass.hitDie.die.sides)
                }.forEach { (index, entry) -> add(Finding.HitDieFace(index, checkNotNull(entry.hitDie))) }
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

/**
 * What is wrong with a background's increase of +1s and +2s that no printed shape allows: more than 3 in all, which
 * +2 to two abilities always is. Less is allowed, as one who takes less than the background gives.
 */
private fun beyondBackground(increase: Map<Ability, Int>): CharacterBuild.Finding? =
    increase.values.sum().takeIf { it > MOST_RAISED }?.let(CharacterBuild.Finding::IncreaseBeyondBackground)

/** What a background's increase adds up to at most: +2 and +1, or +1 to three. */
private const val MOST_RAISED = 3

/** A level's ability increases, each with its cap. */
private fun increases(entry: CharacterBuild.LevelEntry): List<Pair<Map<Ability, Int>, Int>> =
    entry.answers.filterIsInstance<CharacterBuild.Answer.Abilities>().map { it.increases to it.cap.score }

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
