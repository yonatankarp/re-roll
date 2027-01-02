package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * The vials and flasks [this] creature can throw now, as Acid: with its action left and not Incapacitated, one choice
 * for each kind it has at hand and each foe it sees within the throw's range, of a creature type the throw names
 * where it names any.
 */
// shortcut: a throw takes the whole action, never one attack of the Attack action as printed (weaker); upgrade when an
// attack of the Attack action can be something other than an attack roll.
internal fun Actor.throws(state: DndState, rulebook: Rulebook): List<TurnChoice.UseItem> {
    if (!budget.action || isIncapacitated) return emptyList()
    return atHand().distinct().flatMap { item ->
        val thrown = rulebook.item(item)?.thrown ?: return@flatMap emptyList()
        val name = rulebook.itemNamed(item).name
        // shortcut: Holy Water is thrown only at a Fiend or an Undead, the creatures it harms, never at another, which
        // it would not harm (the same); upgrade when a throw does something to any creature.
        state.inReach(this, thrown.feet, Spell.Side.Foes, rulebook)
            .filter { state.seesCreature(this, it, rulebook) }
            .filter { thrown.creatureTypes.isEmpty() || it.creatureType(rulebook) in thrown.creatureTypes }
            .map { TurnChoice.UseItem(id, item, name, TurnChoice.Cast.Aim.At(it.id, it.looks(rulebook))) }
    }
}

/** The DC [thrower]'s throw of [this] sets, worked out from the thrower. */
fun Item.Thrown.dcOf(thrower: Actor, rulebook: Rulebook): Dc = Dc.of(dc.evaluate(thrower.numbers(rulebook)))

/**
 * [use] taken: the item used up, the thrower's hiding given away, its damage rolled, then the target's save against the
 * throw's DC, a failure taking all of it and a success none, with the save to keep Concentration after.
 */
internal fun DndState.thrownAt(use: TurnChoice.UseItem, rulebook: Rulebook, dice: Dice): Stepped {
    val thrower = actors.getValue(use.user)
    val thrown = rulebook.item(use.item)?.thrown ?: throw Refusal("${use.item} is not thrown")
    val spent = (listOf(DndEvent.ItemUsed(thrower.id, use.item)) + thrower.givenAway()).map { Occurrence.Own(it) }
    val rolled = mapOf(thrown.damage.type to thrown.damage.amount.roll(thrower.numbers(rulebook), dice, 1))
    val saved = afterOwn(spent).savedAgainst(
        thrower, thrown.save, rolled, SavedDamage.None, use.aim.target, rulebook, dice, dc = thrown.dcOf(thrower, rulebook),
    )
    return SystemResult(events = spent + saved.events, next = saved.next)
}
