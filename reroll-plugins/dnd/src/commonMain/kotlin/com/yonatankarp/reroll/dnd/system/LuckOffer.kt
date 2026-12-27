package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * What a creature chose before a D20 Test: spending a Luck Point for Advantage on its own roll, or to give a foe's
 * attack roll against it Disadvantage ([Imposed]), or rolling as it is.
 */
enum class Luck { Spent, Declined, Imposed }

/**
 * Whether [bearer] spends a Luck Point on the [test] [roll] makes, with [left] points left: for Advantage on its own
 * roll, or for Disadvantage on a foe's attack roll against it. Nothing is spent until it is answered, and the roll is
 * made either way.
 */
data class LuckOffer(val bearer: ActorId, val test: Passive.Lucky.Test, val roll: DndFrame.Lucked, val left: Int) : DndResume {
    val options: List<Option> get() = if (test == Passive.Lucky.Test.Attacked) listOf(SPEND, LET_IT_ROLL) else listOf(SPEND, DECLINE)

    override fun answered(answer: Option.Id): DndFrame = when (answer) {
        SPEND.id -> roll.lucked(if (test == Passive.Lucky.Test.Attacked) Luck.Imposed else Luck.Spent)
        DECLINE.id -> roll.lucked(Luck.Declined)
        else -> throw Refusal("Not an answer to a Luck Point: $answer")
    }

    internal companion object {
        val SPEND = Option(Option.Id("luck"), "Spend a Luck Point")
        val DECLINE = Option(Option.Id("decline"), "Roll as it is")
        val LET_IT_ROLL = Option(Option.Id("decline"), "Let it roll")
    }
}
