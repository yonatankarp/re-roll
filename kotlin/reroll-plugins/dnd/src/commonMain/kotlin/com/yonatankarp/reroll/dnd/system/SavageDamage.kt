package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * Savage Attacker: once a turn, a weapon attack's first damage is rolled twice and the higher roll kept, as dealt
 * ([exact]) and on average ([estimate]).
 */
internal object SavageDamage {
    /** What marks the turn's use of it. */
    val used: Actor.TurnMark = Actor.TurnMark.of("savage-attacker")

    /**
     * Whether [attacker]'s hit with [action] rolls its first damage twice: a weapon's, not a spell's or an Unarmed
     * Strike's (no weapon), once a turn.
     */
    fun strikes(attacker: Actor, action: KnownAction.Id): Boolean =
        !action.isSpell && action != KnownAction.Id.UnarmedStrike && attacker.build?.passives.orEmpty().contains(Passive.SavageAttacker) && used !in attacker.usedThisTurn

    /** The higher of two rolls, one after the other. */
    fun exact(roll: () -> Int): Int = maxOf(roll(), roll())

    /**
     * What the higher of two rolls of [amount] by a creature with [numbers], its dice rolled [times] over, comes to on
     * average.
     */
    fun estimate(amount: Amount, numbers: Numbers, times: Int): Double =
        amount.bonusFor(numbers) +
            (amount.diceFor(numbers)?.let { DiceExpression(it.count * times, it.die).higherOfTwoAverage } ?: 0.0)
}
