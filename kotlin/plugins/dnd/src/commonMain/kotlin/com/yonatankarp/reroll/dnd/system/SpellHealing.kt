package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * [target] healed by [caster]'s spell cast [levelsAbove] its own level, as its [healing] says: the dice and the caster's
 * spellcasting ability modifier, at most the Hit Points it has room for (a dying one's from 0), and reported even when
 * there is no room. Nothing, and no dice, for a creature that can't regain Hit Points.
 */
internal fun DndState.healedBy(
    caster: Actor,
    healing: Spell.Resolution.Automatic.Healing,
    levelsAbove: Int,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<DndEvent> {
    val healed = actors.getValue(target)
    if (healed.cannotHeal) return emptyList()
    val room = maxOf(0, healed.maxHp(rulebook) - maxOf(healed.hp, 0))
    val rolled = healing.diceAbove(levelsAbove).roll(dice, times = 1) + caster.spellModifier(rulebook)
    return listOf(DndEvent.Healed(target, minOf(maxOf(0, rolled), room)))
}
