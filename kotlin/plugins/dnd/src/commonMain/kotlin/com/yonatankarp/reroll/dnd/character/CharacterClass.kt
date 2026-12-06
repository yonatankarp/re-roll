package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class as a build reads it: its hit die, the saving throws it makes a character proficient in when taken first,
 * the [levels] it has data for, whether its slots are Pact Magic's, the weapons and armour it trains a character
 * with, and the ability it casts spells with, if it casts any.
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
) {
    val savingThrows: Set<Ability> = savingThrows.toSet()

    /** Each level the class has data for, with the spell slots it gives at that level (none for most classes). */
    val levels: Map<Level, SpellSlots> = levels.toMap()

    init {
        require(levels.isNotEmpty()) { "Class $id has no levels" }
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
