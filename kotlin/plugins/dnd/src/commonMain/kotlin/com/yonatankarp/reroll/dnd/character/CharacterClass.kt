package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class as a build reads it: its hit die, the saving throws it makes a character proficient in when taken first,
 * and the levels it has data for, each with the spell slots the class gives at that level (none for most).
 */
class CharacterClass(
    val id: Id,
    val hitDie: HitDie,
    savingThrows: Set<Ability>,
    slots: Map<Level, SpellSlots>,
) {
    val savingThrows: Set<Ability> = savingThrows.toSet()
    val slots: Map<Level, SpellSlots> = slots.toMap()

    init {
        require(slots.isNotEmpty()) { "Class $id has no levels" }
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }

    enum class HitDie(val sides: Int) {
        D6(6),
        D8(8),
        D10(10),
        D12(12),
        ;

        /** The hit points a level after the character's first gives: half the die plus one. */
        val fixedValue: Int get() = sides / 2 + 1
    }
}
