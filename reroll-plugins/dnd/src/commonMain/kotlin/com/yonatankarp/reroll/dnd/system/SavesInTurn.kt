package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The saves of a spell's targets against its damage, rolled once, made one target after another, so that a target may
// strike back at the caster ([strikeBackOffer]) and keep its Concentration right after its own damage, before the next
// one saves.

/**
 * [caster]'s [spell] dealing damage already [rolled] to each of [targets] in turn on a failed save, or what a success
 * leaves of it ([savedAgainst]); what each failure leaves to happen next besides Concentration (a flight) is
 * [released] once the last has saved, after any that saved earlier. Each target saves in the state the targets before it left. A target that may
 * strike back at the caster is offered it right after its own damage: the saves then stop there and the targets left
 * save in [DndFrame.SavesAgainst] once the offer is answered. A failure that makes the target flee spends its Reaction
 * at once, so its flight, after any still [released] before it, comes before its offer, which finds the Reaction gone
 * unless there was nowhere to flee. A target whose damage calls for a save to keep
 * Concentration makes it right after its own damage and strike-back, the saves likewise going on from the next, so a
 * spell its broken Concentration ends no longer holds those after it. A target that may spend a Luck Point on its save is asked
 * before it (the first target's [luck] already chosen), the saves going on from it once answered. With neither the saves
 * are made here alone, as one step. Saves that no longer fit the fight are let pass: a caster gone or the spell not one
 * of its damaging saves makes none, and a target gone makes none of its own.
 */
internal fun DndState.savedInTurn(
    caster: ActorId,
    spell: Spell.Id,
    rolled: Map<DamageType, Int>,
    targets: List<ActorId>,
    rulebook: Rulebook,
    dice: Dice,
    released: List<DndFrame> = emptyList(),
    luck: Luck? = null,
): Stepped {
    // Saves read from a step that no longer fits the fight (its caster gone, or the spell not one it knows that deals
    // damage on a failed save) are let pass: no target saves, and what was already released still happens.
    val letPass = SystemResult<DndEvent, DndFrame, DndResume>(next = released.map { Next.Run(it) })
    val casting = actors[caster] ?: return letPass
    val known = casting.spellOf(KnownAction.Id.Cast(spell)) ?: return letPass
    val save = known.resolves as? Spell.Resolution.Save ?: return letPass
    val damages = save.onFail as? Spell.Resolution.Save.OnFail.Damages ?: return letPass
    val onSuccess = casting.savedDamageOf(known)
    val events = mutableListOf<Occurrence<DndEvent>>()
    val left = released.toMutableList()
    var now = this
    targets.forEachIndexed { index, target ->
        // A target no longer in the fight makes no save.
        val saving = now.actors[target] ?: return@forEachIndexed
        // The first target's Luck Point was chosen before these saves began; each other's is asked as its turn comes.
        val chosen = if (index == 0) luck else null
        val lucked = DndFrame.SavesAgainst(caster, spell, rolled, targets.drop(index), left, chosen)
        now.luckBeforeSaving(lucked, save.ability, target, rulebook)?.let { return SystemResult(events = events, next = listOf(it)) }
        events += saving.luckSpent(chosen, Passive.Lucky.Test.Save, rulebook)
        val struck = now.savedAgainst(
            casting, save.ability, rolled, onSuccess, target, rulebook, dice, spell, damages.rider, advantage = saving.spendsLuck(chosen, Passive.Lucky.Test.Save, rulebook),
        )
        events += struck.events
        val (kept, ridden) = struck.next.map { next ->
            when (next) {
                is Next.Run -> next.frame
                is Next.Ask -> error("A failed save against $spell asks nothing")
            }
        }.partition { it is DndFrame.ConcentrationSave }
        left += ridden
        now = now.afterOwn(struck.events)
        val offer = now.strikeBackOffer(target, caster, struck.events.takenBy(target), rulebook)
        if (offer == null && kept.isEmpty()) return@forEachIndexed
        val rest = targets.drop(index + 1)
        // A failure's own flight takes the Reaction at once, before any other use of it is offered.
        val first = if (offer != null && ridden.isNotEmpty()) kept + left + offer else listOfNotNull(offer) + kept
        if (offer != null && ridden.isNotEmpty()) left.clear()
        val after = if (rest.isEmpty()) left.map { Next.Run(it) } else listOf(Next.Run(DndFrame.SavesAgainst(caster, spell, rolled, rest, left)))
        return SystemResult(events = events, next = first.map { Next.Run(it) } + after)
    }
    return SystemResult(events = events, next = left.map { Next.Run(it) })
}
