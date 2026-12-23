package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// What holds a creature until it breaks free with a check, as Entangle's plants do.

/** Each effect on this creature it can take its action to break free of, in the order they came. */
internal fun Actor.breakingFree(): List<TurnChoice.BreakFree> = effects.mapNotNull { effect ->
    effect.escape?.let { TurnChoice.BreakFree(effect.caster, effect.source, it.skill, it.dc) }
}

/**
 * [actor]'s check to [breakFree] of what holds it: a check with the skill against the DC, with Advantage where a Luck
 * Point was spent on it ([lucky]), a success ending every effect of that source and caster on it.
 */
internal fun DndState.brokeFree(
    actor: ActorId,
    breakFree: TurnChoice.BreakFree,
    rulebook: Rulebook,
    dice: Dice,
    lucky: Boolean = false,
): List<Occurrence<DndEvent>> {
    val rolled = checkedInAFight(actors.getValue(actor), DndCheck.OfSkill(breakFree.skill, breakFree.dc), rulebook, dice, lucky = lucky)
    val freed = Occurrence.Own(DndEvent.EffectEnded(actor, breakFree.source, breakFree.caster))
    return if (rolled.success) rolled.events + freed else rolled.events
}
