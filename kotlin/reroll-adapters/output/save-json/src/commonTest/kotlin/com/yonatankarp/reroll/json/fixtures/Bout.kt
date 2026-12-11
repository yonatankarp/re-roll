package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** How much breath the player has left in their corner. */
internal data class Corner(val breath: Int) : SystemState

/** A ring the bout is fought in. */
internal data class Ring(override val id: Encounter.Id) : Encounter {
    override val references: List<ContentId> get() = emptyList()
}

/** What the player does when the bell rings. */
internal enum class Move(val option: Option.Id, val label: String) {
    Fight(Option.Id("fight"), "Trade blows"),
    Flee(Option.Id("flee"), "Duck under the ropes"),
    Yield(Option.Id("yield"), "Throw in the towel"),
}

/** One exchange in the [encounter]'s ring, the player making [move]. */
internal data class Exchange(val encounter: Encounter.Id, val move: Move) : SystemFrame

/** The bell for the [encounter]'s bout, answered with a move. */
internal data class Bell(val encounter: Encounter.Id) : Resume<Exchange> {
    override fun answered(answer: Option.Id): Exchange =
        Exchange(encounter, Move.entries.find { it.option == answer } ?: throw Refusal("Not a move: $answer"))
}

/** The player catches [by] breath. */
internal data class Breathe(val by: Int) : SystemEffect {
    override val references: List<ContentId> get() = emptyList()
}

/** The player's breath changed [by]. */
internal data class Winded(val by: Int) : SystemEvent

/**
 * A bout in a ring, a rule system the saves of these tests are made under: a bout is won, fled or lost by the move the
 * player makes when the bell rings, and losing it defeats the party. It asks no checks and holds nothing true.
 */
internal object Bout : GameSystem<Corner, Nothing, Ring, Exchange, Breathe, Nothing, Winded, Bell>(
    SystemDefinition(
        PluginId.of("bout"), Version.of("1.0.0"), CaretRange.of("^1"), Outcomes(listOf(Outcomes.Key("won"))), emptyMap(),
    ),
) {
    override fun createRun(setup: RunSetup) = Corner(setup.dice.below(4))

    override fun decideCheck(asked: Nothing, state: Corner, dice: Dice) = asked

    override fun startEncounter(encounter: Ring, options: Encounter.Options, state: Corner, dice: Dice) =
        SystemResult<Winded, Exchange, Bell>(
            events = listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id))),
            next = listOf(
                Next.Ask(
                    Decision(
                        "bout:bell:${encounter.id}", ActorId.PLAYER, "The bell rings.",
                        Move.entries.map { Option(it.option, it.label) }, Bell(encounter.id),
                    ),
                ),
            ),
        )

    override fun runFrame(frame: Exchange, state: Corner, dice: Dice): SystemResult<Winded, Exchange, Bell> =
        SystemResult(
            when (frame.move) {
                Move.Fight -> listOf(
                    Occurrence.Own(Winded(-dice.roll(3))),
                    Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("brawler"))),
                    Occurrence.Told(NarrativeEvent.EncounterEnded(frame.encounter, Encounter.Outcome.Victory)),
                )
                Move.Flee -> listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(frame.encounter, Encounter.Outcome.Flee)))
                Move.Yield -> listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))
            },
        )

    override fun applyEffect(effect: Breathe, state: Corner, dice: Dice) =
        SystemResult<Winded, Exchange, Bell>(listOf(Occurrence.Own(Winded(effect.by))))

    override fun holds(predicate: Nothing, state: Corner) = predicate

    override fun applyEvent(state: Corner, event: Winded) = Corner(state.breath + event.by)

    override fun decidePolicy(decision: Decision<Exchange, Bell>, state: Corner, dice: Dice) = decision.options.first().id
}
