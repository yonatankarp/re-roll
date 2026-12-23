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
// strike back at the caster right after its own damage ([strikeBackOffer]) before the next one saves.

/**
 * [caster]'s [spell] dealing damage already [rolled] to each of [targets] in turn on a failed save, or what a success
 * leaves of it ([savedAgainst]); what each failure leaves to happen next (a flight) is [released] once the last has
 * saved, after any that saved earlier. Each target saves in the state the targets before it left. A target that may
 * strike back at the caster is offered it right after its own damage: the saves then stop there and the targets left
 * save in [DndFrame.SavesAgainst] once the offer is answered. A target that may spend a Luck Point on its save is asked
 * before it (the first target's [luck] already chosen), the saves going on from it once answered. With neither the saves
 * are made here alone, as one step.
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
    val casting = actors.getValue(caster)
    val known = checkNotNull(casting.spellOf(KnownAction.Id.Cast(spell))) { "${caster.value} knows no spell $spell" }
    val save = checkNotNull(known.resolves as? Spell.Resolution.Save) { "$spell is no save" }
    val damages = checkNotNull(save.onFail as? Spell.Resolution.Save.OnFail.Damages) { "$spell deals no damage on a failed save" }
    val onSuccess = casting.savedDamageOf(known)
    val events = mutableListOf<Occurrence<DndEvent>>()
    val left = released.toMutableList()
    var now = this
    targets.forEachIndexed { index, target ->
        val saving = now.actors.getValue(target)
        // The first target's Luck Point was chosen before these saves began; each other's is asked as its turn comes.
        val chosen = if (index == 0) luck else null
        val lucked = DndFrame.SavesAgainst(caster, spell, rolled, targets.drop(index), left, chosen)
        val matters = !saving.isIncapacitated && !saving.failsUnrolled(save.ability) && !saving.savesWithAdvantage(save.ability, rulebook)
        saving.beforeTheRoll(lucked, Passive.Lucky.Test.Save, matters, rulebook)?.let { return SystemResult(events = events, next = listOf(it)) }
        events += saving.luckSpent(chosen, Passive.Lucky.Test.Save, rulebook)
        val struck = now.savedAgainst(
            casting, save.ability, rolled, onSuccess, target, rulebook, dice, spell, damages.rider, advantage = chosen == Luck.Spent,
        )
        events += struck.events
        left += struck.next.map { next ->
            when (next) {
                is Next.Run -> next.frame
                is Next.Ask -> error("A failed save against $spell asks nothing")
            }
        }
        now = now.afterOwn(struck.events)
        val offer = now.strikeBackOffer(target, caster, struck.events.damageTo(target), rulebook) ?: return@forEachIndexed
        val rest = targets.drop(index + 1)
        val after = if (rest.isEmpty()) left.map { Next.Run(it) } else listOf(Next.Run(DndFrame.SavesAgainst(caster, spell, rolled, rest, left)))
        return SystemResult(events = events, next = listOf(Next.Run(offer)) + after)
    }
    return SystemResult(events = events, next = left.map { Next.Run(it) })
}
