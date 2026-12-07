package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * [target]'s saving throw of [ability] against [caster]'s [spell], which deals damage on a failure: the damage of the
 * caster's tier is rolled first, whether or not it lands; then the target saves against the caster's spell save DC,
 * a Dexterity save with what its cover from the caster adds; a failure takes the damage, a success none of it.
 */
internal fun DndState.savedAgainst(
    caster: Actor,
    spell: Spell,
    ability: Ability,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val numbers = caster.numbers(rulebook)
    val damage = spell.damageAt(CantripTier.at(checkNotNull(caster.build) { "${caster.id.value} casts no spell" }.level))
    val rolled = damage.amount.roll(numbers, dice, times = 1)
    val saving = actors.getValue(target)
    val thrown = saving.rollSave(ability, Dc.of(numbers.spellSaveDc), rulebook, dice, coverAgainst(caster, saving))
    val reported = listOfNotNull(thrown.rolled).map { Occurrence.Own(it) }
    return if (thrown.saved) reported else reported + dealt(target, mapOf(damage.type to rolled), critical = false, rulebook)
}
