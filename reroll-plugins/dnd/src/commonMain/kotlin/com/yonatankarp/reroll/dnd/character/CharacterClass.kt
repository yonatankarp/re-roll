package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class as a build reads it: its hit die, the saving throws it makes a character proficient in when taken first,
 * the [levels] it has data for, whether its slots are Pact Magic's, the weapons and armour it trains a character
 * with, the ability it casts spells with, if it casts any, the features and scaling numbers each level gives, what
 * each level asks of a character going up to it, its [subclasses], its [spellList], the abilities it relies on most,
 * the [tools] a character of the class starts with, for a class that keeps one, as the Wizard, its [spellbook], and
 * for a casting class, the kind of Spellcasting Focus its spells may be cast with ([focus]); null for none.
 */
class CharacterClass(
    val id: Id,
    val hitDie: HitDie,
    savingThrows: Set<Ability>,
    levels: Map<Level, SpellSlots>,
    /** Its slots are Pact Magic's, which isn't Spellcasting: they stay out of the multiclass table. */
    val pactMagic: Boolean,
    val weaponTraining: WeaponTraining,
    val armorTraining: ArmorTraining,
    val spellcastingAbility: Ability?,
    grants: Map<Level, List<Feature>>,
    scaling: Map<Level, Map<ScalingKey, Int>>,
    choices: Map<Level, List<Choice>>,
    subclasses: List<Subclass>,
    spellList: List<ListedSpell>,
    primaryAbilities: List<Ability>,
    tools: List<ContentId>,
    spellbook: Map<Level, Spellbook> = emptyMap(),
    val focus: Item.Focus? = null,
) {
    val primaryAbilities: List<Ability> = primaryAbilities.toList()

    /** The tools, by their content, a character of the class starts with, as a Rogue's Thieves' Tools. */
    val tools: List<ContentId> = tools.toList()

    private val grants: Map<Level, List<Feature>> = grants.mapValues { (_, features) -> features.toList() }

    private val scaling: Map<Level, Map<ScalingKey, Int>> = scaling.mapValues { (_, numbers) -> numbers.toMap() }

    val savingThrows: Set<Ability> = savingThrows.toSet()

    private val choices: Map<Level, List<Choice>> = choices.mapValues { (_, asked) -> asked.toList() }

    /** The subclasses a character of the class may choose, in the order the content lists them. */
    val subclasses: List<Subclass> = subclasses.toList()

    /**
     * The spells a character of the class may learn or prepare, in the order the content lists them, those the rules
     * don't cast yet among them.
     */
    val spellList: List<ListedSpell> = spellList.toList()

    /**
     * The spellbook the class keeps at each of its levels that gives one, as the Wizard's: empty for a class that keeps
     * none, whose spells answered are all prepared.
     */
    val spellbook: Map<Level, Spellbook> = spellbook.toMap()

    /** Each level the class has data for, with the spell slots it gives at that level (none for most classes). */
    val levels: Map<Level, SpellSlots> = levels.toMap()

    init {
        require(levels.isNotEmpty()) { "Class $id has no levels" }
    }

    /**
     * Every ability once, in the order a character of the class wants it high: its primary abilities, the one it casts
     * with, then Constitution, Dexterity, Wisdom, Charisma, Intelligence and Strength.
     */
    val priority: List<Ability>
        get() = (primaryAbilities + listOfNotNull(spellcastingAbility) + FALLBACK_PRIORITY).distinct()

    /** The features reaching [level] of the class grants, in the order listed. */
    fun grantsAt(level: Level): List<Feature> = grants[level].orEmpty()

    /** The scaling numbers the class's table gives at [level], as secondWind: none where it gives none. */
    fun scalingAt(level: Level): Map<ScalingKey, Int> = scaling[level].orEmpty()

    /** What reaching [level] of the class asks, in the order asked: nothing where it asks nothing. */
    fun choicesAt(level: Level): List<Choice> = choices[level].orEmpty()

    /** The content names each class once, so two with the same id are the same class. */
    override fun equals(other: Any?): Boolean = other is CharacterClass && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "CharacterClass($id)"

    /** A question a level of the class asks the character going up to it, answered with [count] picks, one at a time. */
    sealed interface Choice {
        val count: Int

        /** Which of the class's subclasses to follow. */
        data object Subclass : Choice {
            override val count: Int get() = 1
        }

        /** Cantrips from the class's list. */
        data class Cantrips(override val count: Int) : Choice {
            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }
        }

        /** Spells from the class's list, of a level the class has a slot for at that level. */
        data class Spells(override val count: Int) : Choice {
            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }
        }

        /**
         * Proficiency in skills of [from] the character isn't proficient in, told apart from the level's other choices by
         * its [id], as the class writes it.
         */
        class Skills(override val count: Int, from: List<Skill>, val id: String = ID) : Choice {
            val from: List<Skill> = from.toList()

            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }

            override fun equals(other: Any?): Boolean = other is Skills && other.count == count && other.from == from && other.id == id

            override fun hashCode(): Int = listOf(count, from, id).hashCode()

            override fun toString(): String = "Skills($id, $count of $from)"

            companion object {
                /** The id of a choice of skills a class writes none other for. */
                const val ID: String = "skills"
            }
        }

        /**
         * Expertise in skills of [from] the character is proficient in and has no expertise in yet, told apart from the
         * level's other choices by its [id], as the class writes it, as the Wizard's Scholar.
         */
        class Expertise(override val count: Int, from: List<Skill>, val id: String = ID) : Choice {
            val from: List<Skill> = from.toList()

            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }

            override fun equals(other: Any?): Boolean =
                other is Expertise && other.count == count && other.from == from && other.id == id

            override fun hashCode(): Int = listOf(count, from, id).hashCode()

            override fun toString(): String = "Expertise($id, $count of $from)"

            companion object {
                /** The id of a choice of Expertise a class writes none other for. */
                const val ID: String = "expertise"
            }
        }

        /**
         * Weapons the class is proficient with whose mastery property the character hasn't taken yet; [melee] ones only,
         * those without Ammunition, where the class says so.
         */
        data class WeaponMastery(override val count: Int, val melee: Boolean = false) : Choice {
            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }
        }

        /**
         * A Fighting Style feat of [feats] the character hasn't taken yet, told apart from the level's other choices by
         * its [id]: the class's own Fighting Style's, or one a feature's variant asks for besides.
         */
        class FightingStyle(feats: List<Feat>, val id: String = ID) : Choice {
            val feats: List<Feat> = feats.toList()

            override val count: Int get() = 1

            override fun equals(other: Any?): Boolean = other is FightingStyle && other.feats == feats && other.id == id

            override fun hashCode(): Int = listOf(feats, id).hashCode()

            override fun toString(): String = "FightingStyle($id, ${feats.map { it.id }})"

            companion object {
                /** The id of the Fighting Style a class's level asks for. */
                const val ID: String = "fighting-style"
            }
        }

        /**
         * A feat of [feats], the general feats, the character may take, as the Ability Score Improvement feature's: one it hasn't taken yet,
         * or a repeatable one.
         */
        class GeneralFeat(feats: List<Feat>) : Choice {
            val feats: List<Feat> = feats.toList()

            override val count: Int get() = 1

            override fun equals(other: Any?): Boolean = other is GeneralFeat && other.feats == feats

            override fun hashCode(): Int = feats.hashCode()

            override fun toString(): String = "GeneralFeat(${feats.map { it.id }})"
        }

        /**
         * The Ability Score Increase of the [feat] taken at the level: +1 to one of its abilities below 20, as many
         * times as it raises, the same one again or another.
         */
        data class AbilityIncrease(val feat: Feat) : Choice {
            override val count: Int get() = feat.increases
        }

        /**
         * One of the [feature]'s variants the character hasn't picked, as Divine Order's Protector, and what picking
         * each [asks] besides, as Primal Order's Magician an extra cantrip.
         */
        class Variant(val feature: Feature, asks: Map<Feature.Variant, List<Choice>> = emptyMap()) : Choice {
            val asks: Map<Feature.Variant, List<Choice>> = asks.mapValues { (_, choices) -> choices.toList() }

            override val count: Int get() = 1

            override fun equals(other: Any?): Boolean = other is Variant && other.feature == feature && other.asks == asks

            override fun hashCode(): Int = listOf(feature, asks).hashCode()

            override fun toString(): String = "Variant(${feature.id})"
        }

        /** Eldritch Invocations of [from] the character hasn't taken and meets the prerequisite of. */
        class Invocations(override val count: Int, from: List<Invocation>) : Choice {
            val from: List<Invocation> = from.toList()

            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }

            override fun equals(other: Any?): Boolean = other is Invocations && other.count == count && other.from == from

            override fun hashCode(): Int = listOf(count, from).hashCode()

            override fun toString(): String = "Invocations($count of ${from.size})"
        }

        /**
         * Spells of [from] the character hasn't learned, a list a feature's pick gives, as the Magician's Druid cantrip
         * or the Book of Shadows' cantrips and rituals of any class's list; told apart from the level's other choices
         * by its [id].
         */
        class SpellsFrom(val id: String, override val count: Int, from: List<ListedSpell>) : Choice {
            val from: List<ListedSpell> = from.toList()

            init {
                require(count >= 1) { "A choice asks at least one pick, not $count" }
            }

            override fun equals(other: Any?): Boolean =
                other is SpellsFrom && other.id == id && other.count == count && other.from == from

            override fun hashCode(): Int = listOf(id, count, from).hashCode()

            override fun toString(): String = "SpellsFrom($id, $count of ${from.size})"
        }
    }

    /**
     * A spellbook at one of the class's levels: it holds [size] levelled spells, and [prepared] of them are prepared,
     * as the Wizard's 6 and 4 at level 1.
     */
    data class Spellbook(val size: Int, val prepared: Int) {
        init {
            require(size >= 0 && prepared >= 0) { "A spellbook holds no fewer than no spells, not $size with $prepared prepared" }
        }
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        /** Its name within its plugin's content, the same in every book that prints it. */
        internal val name: String get() = id.name

        override fun toString(): String = id.toString()
    }

    /** The four dice a class's Hit Points are rolled on. */
    enum class HitDie(val die: Die) {
        D6(Die.D6),
        D8(Die.D8),
        D10(Die.D10),
        D12(Die.D12),
        ;

        /** The hit points a level after the character's first gives: half the die plus one. */
        val fixedValue: Int get() = die.sides / 2 + 1
    }
}

private val FALLBACK_PRIORITY = listOf(
    Ability.Constitution,
    Ability.Dexterity,
    Ability.Wisdom,
    Ability.Charisma,
    Ability.Intelligence,
    Ability.Strength,
)
