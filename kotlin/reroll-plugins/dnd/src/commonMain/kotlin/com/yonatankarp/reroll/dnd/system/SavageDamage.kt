package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor

/** Savage Attacker: once a turn, a weapon attack's first damage is rolled twice and the higher roll kept. */
internal object SavageDamage {
    /** What marks the turn's use of it. */
    val used: Actor.TurnMark = Actor.TurnMark.of("savage-attacker")

    /** Whether [attacker]'s hit with [action] rolls its first damage twice: a weapon's, not a spell's, once a turn. */
    fun strikes(attacker: Actor, action: KnownAction.Id): Boolean =
        !action.isSpell && attacker.build?.passives.orEmpty().contains(Passive.SavageAttacker) && used !in attacker.usedThisTurn

    /** The higher of two rolls, one after the other. */
    fun exact(roll: () -> Int): Int = maxOf(roll(), roll())
}
