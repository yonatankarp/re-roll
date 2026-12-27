package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What runs out as the turn passes from this state's fight to [turn]. An effect lasting until its caster's next turn
 * ends as that turn starts, one lasting until the end of its caster's turn as that turn ends, and either, or one lasting
 * until the end of its caster's next turn, when the caster's turn was passed over or, as a round begins, when the caster
 * has no place in the order. One that runs out as its turn starts ends as that turn starts or as any later round does;
 * one that runs out at its turn's end is not ended here. Each ends once on each bearer ([DndEvent.EffectRanOut]), bearer
 * by bearer; then each still there lasting until the end of its caster's next turn, as that turn starts, lasts until
 * the end of this one ([DndEvent.EffectNarrowed]).
 */
internal fun DndState.runningOutAsTheTurnPasses(turn: Combat): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val count = combat.order.size
    val steps = (turn.round - combat.round) * count + turn.index - combat.index
    val passed = List(minOf(maxOf(steps - 1, 0), count)) { combat.order[(combat.index + 1 + it) % count] }.toSet()
    val missed = { caster: ActorId -> caster in passed || (turn.round > combat.round && caster !in combat.order) }
    val ending = combat.current
    val runOut = { effect: ActiveEffect ->
        effect.runsOut?.takeUnless { it.atItsTurnEnd }?.let { (actor, last) ->
            (actor == turn.current && turn.round >= last) || turn.round > last
        } ?: false
    }
    val ends = { effect: ActiveEffect ->
        runOut(effect) || when (effect.lasts) {
            ActiveEffect.Lasts.UntilCastersNextTurn -> effect.caster == turn.current || missed(effect.caster)
            ActiveEffect.Lasts.UntilCastersTurnEnds -> effect.caster == ending || missed(effect.caster)
            ActiveEffect.Lasts.UntilCastersNextTurnEnds -> missed(effect.caster)
            ActiveEffect.Lasts.UntilEnded, ActiveEffect.Lasts.WhileConcentrating -> false
        }
    }
    val narrows = { effect: ActiveEffect ->
        effect.lasts == ActiveEffect.Lasts.UntilCastersNextTurnEnds && effect.caster == turn.current
    }
    return actors.values.flatMap { actor ->
        val (ended, kept) = actor.effects.partition(ends)
        ended.distinct().map { DndEvent.EffectRanOut(actor.id, it) } +
            kept.filter(narrows).distinct().map { DndEvent.EffectNarrowed(actor.id, it) }
    }
}

/**
 * What lasts until the end of its caster's turn, where that caster is whoever's turn just ended in this state's fight,
 * running out as that turn is over, before anything is taken between it and the next turn: each ends once on each
 * bearer ([DndEvent.EffectRanOut]), bearer by bearer, as [runningOutAsTheTurnPasses] would end it as the turn passes.
 */
internal fun DndState.endingAsItsCastersTurnEnds(): List<DndEvent> {
    val combat = combat ?: return emptyList()
    return actors.values.flatMap { actor ->
        actor.effects.filter { it.lasts == ActiveEffect.Lasts.UntilCastersTurnEnds && it.caster == combat.current }
            .distinct().map { DndEvent.EffectRanOut(actor.id, it) }
    }
}
