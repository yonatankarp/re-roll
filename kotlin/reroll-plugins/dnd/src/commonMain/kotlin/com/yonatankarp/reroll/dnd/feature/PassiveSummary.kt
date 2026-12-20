package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.spellcasting.Spell

/**
 * What one passive adds to the numbers a character's passives fold together: each a plain value, nothing by default.
 * A passive that runs a rule of its own, as Sneak Attack, is picked out by its kind instead.
 */
data class PassiveSummary(
    /** Armor Class added while armour is worn, as Defense's 1. */
    val armorClassInArmor: Int = 0,
    /** Whether the proficiency bonus is added to Initiative, as Alert's. */
    val proficiencyToInitiative: Boolean = false,
    /** Feet of speed added, as a wood elf's 5. */
    val speed: Int = 0,
    /** How far Darkvision reaches, in feet. */
    val darkvision: Int? = null,
    /** The damage type resisted. */
    val resists: DamageType? = null,
    /** The lowest d20 that lands a Critical Hit. */
    val criticalFrom: D20Face? = null,
    /** The spells always prepared. */
    val preparedSpells: List<Spell> = emptyList(),
    /** The armour types trained with; null, not empty, for a passive that trains with none. */
    val armorTraining: Set<Armor.Type>? = null,
    /** The tactics taken with the Bonus Action. */
    val bonusTactics: Set<Tactic> = emptySet(),
) {
    companion object {
        /** What a passive that adds to none of these numbers adds. */
        val NOTHING = PassiveSummary()
    }
}
