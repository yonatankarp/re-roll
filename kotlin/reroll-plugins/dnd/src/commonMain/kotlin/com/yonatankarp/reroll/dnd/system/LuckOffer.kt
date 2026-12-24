package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/** What a creature chose before a D20 Test: spending a Luck Point for Advantage, or rolling as it is. */
enum class Luck { Spent, Declined }

/**
 * Whether [bearer] spends a Luck Point for Advantage on the [test] [roll] makes, with [left] points left; nothing is
 * spent until it is answered, and the roll is made either way.
 */
data class LuckOffer(val bearer: ActorId, val test: Passive.Lucky.Test, val roll: DndFrame.Lucked, val left: Int) : DndResume {
    val options: List<Option> get() = listOf(SPEND, DECLINE)

    override fun answered(answer: Option.Id): DndFrame = when (answer) {
        SPEND.id -> roll.lucked(Luck.Spent)
        DECLINE.id -> roll.lucked(Luck.Declined)
        else -> throw Refusal("Not an answer to a Luck Point: $answer")
    }

    internal companion object {
        val SPEND = Option(Option.Id("luck"), "Spend a Luck Point")
        val DECLINE = Option(Option.Id("decline"), "Roll as it is")
    }
}
