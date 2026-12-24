package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// The effects weapon mastery leaves, as a hit leaves them.

/** Sap's effect, left by [by]'s hit: Disadvantage on the next attack of the creature it is on, until [by]'s next turn. */
fun sappedBy(by: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("mastery:sap"), by, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

/**
 * Vex's effect, left on the creature [by] hit: Advantage on [by]'s next attack against it, until the end of [by]'s next
 * turn.
 */
fun vexing(by: ActorId, lasts: ActiveEffect.Lasts = ActiveEffect.Lasts.UntilCastersNextTurnEnds) = ActiveEffect(
    ActiveEffect.Source.of("mastery:vex"), by, ActiveEffect.What.Changes(Modifier.Vexed), lasts,
)
