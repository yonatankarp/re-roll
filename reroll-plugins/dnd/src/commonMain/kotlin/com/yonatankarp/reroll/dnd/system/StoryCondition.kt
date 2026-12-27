package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// shortcut: a pending story condition can't be cured before its fight, since its bearer doesn't have it yet; let a cure
// clear it when a book needs that.

/**
 * The party's living members [effect] reaches, in the order they joined, each left with its condition for the next
 * fight: each immune to it is passed over, and each other makes the save, if there is one, and is left with it on a
 * failure. A condition the rules do not play from a story leaves nothing.
 */
internal fun DndState.leftWith(effect: DndEffect.StoryCondition, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    if (!effect.plays) return emptyList()
    return actors.values
        .filter { it.side == Actor.Side.Party && it.monster == null && !it.isDead }
        .filter { effect.who.reaches(it.id) && !it.immuneTo(effect.condition, rulebook) }
        .flatMap { member ->
            val save = effect.save?.let { member.rollSave(it.ability, it.dc, this, rulebook, dice) }
            val rolled = listOfNotNull(save?.rolled).map { Occurrence.Own(it) }
            if (save?.saved == true) return@flatMap rolled
            val pending = PendingCondition(member.id, effect.condition, effect.of, effect.rounds, effect.repeats)
            rolled + Occurrence.Own(DndEvent.ConditionPending(pending))
        }
}

// shortcut: a story condition whose source is not in the fight as it starts, arriving later or not at all, is dropped,
// so a fear never counts without what it fears; bind it on arrival when a book has one.

/**
 * The conditions the story left in [state] as they take hold when a fight starts with [monsters] there: each on its
 * bearer still in the fight, given by the first creature of its source's stat block there, or by the bearer when it has
 * no source, until the fight ends, or until its bearer's turn in the round after its rounds; one whose source is not
 * there is dropped, as is one on a bearer dead.
 */
internal fun takingHold(state: DndState, party: List<Actor>, monsters: List<Actor>): List<Occurrence<DndEvent>> =
    state.pending.mapNotNull { pending ->
        val bearer = party.firstOrNull { it.id == pending.actor } ?: return@mapNotNull null
        val caster = pending.of?.let { of -> monsters.firstOrNull { it.monster == of }?.id ?: return@mapNotNull null } ?: bearer.id
        Occurrence.Own(DndEvent.EffectAdded(bearer.id, pending.effect(caster)))
    }

/** Whether the story left [actor] a condition that incapacitates it in its next fight. */
internal fun DndState.incapacitatedByStory(actor: ActorId): Boolean =
    pending.any { it.actor == actor && it.condition.incapacitates }

private fun PendingCondition.effect(caster: ActorId) = ActiveEffect(
    ActiveEffect.Source.ofStory(condition), caster, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded,
    runsOut = rounds?.let { ActiveEffect.RunsOut(actor, 1 + it) },
    repeats = repeats,
)
