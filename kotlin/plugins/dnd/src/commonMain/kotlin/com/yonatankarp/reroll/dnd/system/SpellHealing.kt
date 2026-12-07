package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * [target] healed by [caster]'s spell cast [levelsAbove] its own level with the [slot] spent, as its [healing] says: the
 * dice, the caster's spellcasting ability modifier, and what its features add to healing cast with a slot, at most the
 * Hit Points it has room for (a dying one's from 0), and reported even when there is no room. Nothing, and no dice, for
 * a creature that can't regain Hit Points.
 */
internal fun DndState.healedBy(
    caster: Actor,
    healing: Spell.Resolution.Automatic.Healing,
    levelsAbove: Int,
    slot: Spell.Level?,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<DndEvent> {
    val healed = actors.getValue(target)
    if (healed.cannotHeal) return emptyList()
    val room = maxOf(0, healed.maxHp(rulebook) - maxOf(healed.hp, 0))
    val rolled = healing.diceAbove(levelsAbove).roll(dice, times = 1) + caster.spellModifier(rulebook) +
        caster.slotHealing(slot, rulebook)
    return listOf(DndEvent.Healed(target, minOf(maxOf(0, rolled), room)))
}

/** What [this] caster's features add to healing cast with [slot], as Disciple of Life's 2 and the slot's level. */
private fun Actor.slotHealing(slot: Spell.Level?, rulebook: Rulebook): Int {
    if (slot == null) return 0
    return build?.passives.orEmpty().filterIsInstance<Passive.SlotHealing>()
        .sumOf { it.bonus.evaluate(numbers(rulebook)) + slot.value }
}
