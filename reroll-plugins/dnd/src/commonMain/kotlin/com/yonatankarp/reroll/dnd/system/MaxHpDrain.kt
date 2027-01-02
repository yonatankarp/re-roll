package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// A Hit Point maximum lowered by a failed save until a Long Rest, as Harm and a wight's Life Drain lower it. It is kept
// as a raise below zero, which lasts past the fight.

/**
 * [target]'s Hit Point maximum lowered by [by], the damage it took of [source] as [caster] forced its save: added to
 * what that source has lowered it by already, as a source counts once however many effects it leaves, whoever left the
 * earlier one; its Hit Points fall to the new maximum where temporary ones took some of the damage. Nothing for a dead
 * creature, or one that took none.
 *
 * shortcut: the maximum falls to 1 at the least, as Harm prints, where a stat block's drain that brings it to 0 kills
 * (weaker), upgrade when a Hit Point maximum can reach 0 and its creature dies of it.
 *
 * shortcut: the drain runs down by the hours that pass, so eight Short Rests, or eight scenes entered, end it as a
 * Long Rest does (weaker), upgrade when an effect can be kept until a Long Rest.
 */
internal fun DndState.maxHpLowered(target: ActorId, by: Int, source: ActiveEffect.Source, caster: ActorId, rulebook: Rulebook): List<DndEvent> {
    val drained = actors.getValue(target)
    val most = drained.maxHp(rulebook)
    val more = minOf(by, most - LEAST_MAX_HP)
    if (drained.isDead || more <= 0) return emptyList()
    val before = drained.effects.firstOrNull { it.source == source && it.drainOfMaxHp != null }
    val lowered = ActiveEffect(
        source, caster, ActiveEffect.What.Changes(Modifier.MaxHpBonus((before?.drainOfMaxHp ?: 0) - more)),
        ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(Rest.Long.hours),
    )
    return listOfNotNull(
        before?.let { DndEvent.EffectRanOut(target, it) },
        DndEvent.EffectAdded(target, lowered),
        DndEvent.HitPointsLowered(target, most - more).takeIf { drained.hp > most - more },
    )
}

/** [this] creature as a Long Rest finds it once finished: with nothing lowering its Hit Point maximum any more. */
internal fun Actor.undrained(): Actor = copy(effects = effects.filter { it.drainOfMaxHp == null })

// What this effect changes its creature's Hit Point maximum by, where it lowers it; null for any other effect.
private val ActiveEffect.drainOfMaxHp: Int?
    get() = (modifier as? Modifier.MaxHpBonus)?.bonus?.takeIf { it < 0 }

/** The least a Hit Point maximum falls to. */
internal const val LEAST_MAX_HP = 1
