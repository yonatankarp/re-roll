package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class as a build reads it: its hit die, the saving throws it makes a character proficient in when taken first,
 * the [levels] it has data for, whether its slots are Pact Magic's, the weapons and armour it trains a character
 * with, the ability it casts spells with, if it casts any, the features and scaling numbers each level gives, what
 * each level asks of a character going up to it, its [subclasses] and its [spellList].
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
    spellList: List<Spell>,
) {
    private val grants: Map<Level, List<Feature>> = grants.mapValues { (_, features) -> features.toList() }

    private val scaling: Map<Level, Map<ScalingKey, Int>> = scaling.mapValues { (_, numbers) -> numbers.toMap() }

    val savingThrows: Set<Ability> = savingThrows.toSet()

    private val choices: Map<Level, List<Choice>> = choices.mapValues { (_, asked) -> asked.toList() }

    /** The subclasses a character of the class may choose, in the order the content lists them. */
    val subclasses: List<Subclass> = subclasses.toList()

    /** The spells a character of the class may learn or prepare, in the order the content lists them. */
    val spellList: List<Spell> = spellList.toList()

    /** Each level the class has data for, with the spell slots it gives at that level (none for most classes). */
    val levels: Map<Level, SpellSlots> = levels.toMap()

    init {
        require(levels.isNotEmpty()) { "Class $id has no levels" }
    }

    /** The features reaching [level] of the class grants, in the order listed. */
    fun grantsAt(level: Level): List<Feature> = grants[level].orEmpty()

    /** The scaling numbers the class's table gives at [level], as secondWind: none where it gives none. */
    fun scalingAt(level: Level): Map<ScalingKey, Int> = scaling[level].orEmpty()

    /** What reaching [level] of the class asks, in the order asked: nothing where it asks nothing. */
    fun choicesAt(level: Level): List<Choice> = choices[level].orEmpty()

    /** A question a level of the class asks the character going up to it, answered with one pick. */
    sealed interface Choice {
        /** Which of the class's subclasses to follow. */
        data object Subclass : Choice

        /** One more spell from the class's list, of a level the class has a slot for at that level. */
        data object Spells : Choice

        /** Expertise in one skill of [from] the character is proficient in and not yet expert in. */
        class Expertise(from: List<Skill>) : Choice {
            val from: List<Skill> = from.toList()

            override fun equals(other: Any?): Boolean = other is Expertise && other.from == from

            override fun hashCode(): Int = from.hashCode()

            override fun toString(): String = "Expertise($from)"
        }
    }

    @JvmInline
    value class Id(private val id: ContentId) {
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
