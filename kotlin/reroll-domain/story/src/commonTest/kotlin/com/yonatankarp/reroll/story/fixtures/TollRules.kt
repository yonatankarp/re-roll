package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules

internal data class Toll(val coins: Int) : SystemEffect {
    override val references: List<ContentId> get() = emptyList()
}

internal data class TollPaid(val coins: Int) : SystemEvent

internal enum class Gate : SystemFrame { Raise, Lower }

/** Asked which way to work the winch of a gate that sticks: the gate goes the way the answer says. */
internal data object Winch : Resume<Gate> {
    override fun answered(answer: Option.Id): Gate =
        Gate.entries.find { it.name.lowercase() == answer.value } ?: throw Refusal("Not a way to work the winch: $answer")
}

/**
 * A rule system whose effect asks for frames and a decision of its own and lists two events, which the d6 fixture's
 * never does: paying the toll is an event of its own and then a GM opportunity, and has the gate raised, the player
 * asked which way to work the winch, and the gate lowered. It answers no predicate, having none, and refuses the
 * checks and encounters of the adventures it is tried on, which hand it neither.
 */
internal object TollRules : Rules<Toll, Nothing, D6Check, D6Encounter, SystemResult<TollPaid, Gate, Winch>> {
    override fun holds(predicate: Nothing): Boolean = predicate

    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<SystemResult<TollPaid, Gate, Winch>> =
        error("The toll resolves no check")

    override fun start(encounter: D6Encounter, options: Encounter.Options): SystemResult<TollPaid, Gate, Winch> =
        error("The toll starts no encounter")

    override fun apply(effect: Toll): SystemResult<TollPaid, Gate, Winch> = SystemResult(
        listOf(Occurrence.Own(TollPaid(effect.coins)), GM_OPPORTUNITY),
        listOf(
            Next.Run(Gate.Raise),
            Next.Ask(
                Decision(
                    "toll:winch",
                    ActorId.PLAYER,
                    "The gate sticks. Which way?",
                    listOf(Option(Option.Id("raise"), "Up"), Option(Option.Id("lower"), "Down")),
                    Winch,
                ),
            ),
            Next.Run(Gate.Lower),
        ),
    )
}
