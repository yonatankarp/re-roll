package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A stat block's Reactions that force a saving throw on the creature that set them off, as a chain devil's Unnerving
// Gaze on a creature starting its turn near it: taken at once, never asked, where the save may be forced on it.

/**
 * The place of the save Reaction [monster] takes when [by] sets off a Reaction its [kind] matches: the first its stat
 * block prints, set off within its feet of [by], with a use left, not barred from spells where it is one, and whose
 * save may be forced on [by] as a save action's may ([foesSaving]: a foe within its reach, not behind Total Cover, one
 * it sees where it asks, not spared by a save it made before). None for a creature with a build, nor while it is down,
 * Incapacitated or has no Reaction.
 */
private fun DndState.saveReactionOf(monster: Actor, by: Actor, kind: (Monster.SaveAction.Reaction) -> Boolean, rulebook: Rulebook): Int? {
    if (monster.build != null || monster.isDown || monster.isIncapacitated || !monster.budget.reaction) return null
    return monster.statBlock(rulebook).saveReactions.entries.firstOrNull { (place, action) ->
        val reaction = action.reaction ?: return@firstOrNull false
        val printed = KnownAction.Id.Printed(place)
        kind(reaction) && feetBetween(monster, by) <= reaction.within && monster.hasUseOf(printed, rulebook) &&
            !monster.barredFrom(printed, rulebook) && monster.foesSaving(action, place, this, rulebook).any { it.id == by.id }
    }?.key
}

/**
 * [monster]'s save Reaction printed at [place] taken on [target]: its Reaction spent on the place and a use of it where
 * its uses are limited, what its deeds end on it (a spell cast, damage dealt), its Concentration begun where a
 * condition it gives is kept with it, and its damage rolled once, part by part in the order printed; then the target's
 * save against it, as a save action's ([DndFrame.SavesAgainstAction]).
 */
private fun DndState.saveReactionTaken(monster: Actor, place: Int, target: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val printed = KnownAction.Id.Printed(place)
    val save = checkNotNull(monster.statBlock(rulebook).saveAction(place)) { "A save Reaction is printed at its place" }
    val deeds = listOfNotNull(Deed.SpellCast.takeIf { save.spell }, Deed.DamageDealt.takeIf { save.save.damage.isNotEmpty() })
    val source = ActiveEffect.Source.ofPrinted(place)
    val kept = save.save.afflicts.map { it.lasts }.filterIsInstance<Monster.Lasting.Minutes>().any { it.concentration }
    val paid = listOf(DndEvent.BudgetSpent(monster.id, Actor.Budget.Part.Reaction, place = place)) + monster.useSpentOn(printed, rulebook) +
        monster.endedByItsDeeds(*deeds.toTypedArray()) + if (kept) concentrationBegun(monster, source) else emptyList()
    val numbers = monster.numbers(rulebook)
    val rolled = save.save.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
    val saves = DndFrame.SavesAgainstAction(monster.id, place, rolled, listOf(target), released = emptyList())
    return SystemResult(events = paid.map { Occurrence.Own(it) }, next = listOf(Next.Run(saves)))
}

/**
 * The save Reactions taken as [starting]'s turn starts, by each creature in the Initiative order that prints one set
 * off by a creature starting its turn near it ([Monster.SaveAction.Reaction.TurnStart]), that [starting] sees and that
 * sees it ([saveReactionOf]), each in the state the one before left: every Reaction spent and every damage rolled
 * first, then the saves one after another. None for a creature down, nor outside a fight.
 */
internal fun DndState.turnStartReactions(starting: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val order = combat?.order ?: return SystemResult()
    val events = mutableListOf<Occurrence<DndEvent>>()
    val next = mutableListOf<Next<DndFrame, DndResume>>()
    var now = this
    for (id in order) {
        // The starting creature as the Reactions before left it.
        val creature = now.actors[starting]?.takeUnless { it.isDown } ?: break
        val monster = now.actors[id]?.takeIf {
            id != starting && now.seesCreature(creature, it, rulebook) && now.seesCreature(it, creature, rulebook)
        } ?: continue
        val place = now.saveReactionOf(monster, creature, { it is Monster.SaveAction.Reaction.TurnStart }, rulebook) ?: continue
        val taken = now.saveReactionTaken(monster, place, starting, rulebook, dice)
        events += taken.events
        next += taken.next
        now = now.afterOwn(taken.events)
    }
    return SystemResult(events = events, next = next)
}

/** Whether [this] creature's stat block prints a save Reaction set off by a creature that damages it. */
internal fun Actor.savesBackOnDamage(rulebook: Rulebook): Boolean =
    build == null && statBlock(rulebook).saveReactions.values.any { it.reaction is Monster.SaveAction.Reaction.Damaged }

/**
 * The save Reaction [bearer] takes on [source], whose damage it just took ([Monster.SaveAction.Reaction.Damaged]), as
 * [saveReactionOf] says; nothing where it takes none.
 */
internal fun DndState.savedBackOnDamage(bearer: Actor, source: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val striker = actors[source] ?: return SystemResult()
    val place = saveReactionOf(bearer, striker, { it is Monster.SaveAction.Reaction.Damaged }, rulebook) ?: return SystemResult()
    return saveReactionTaken(bearer, place, source, rulebook, dice)
}
