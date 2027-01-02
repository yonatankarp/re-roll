package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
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
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** The coin in play and whose coin it is. */
internal data class Coin(val faces: List<String>, val holders: List<String> = emptyList()) : SystemState

internal object Toss : Check {
    override val references: List<ContentId> get() = emptyList()
}

/** The face a toss came down on. */
internal data class Landed(val face: String) : SystemEvent

/** The coin spun again, [turns] times over. */
internal data class Spin(val turns: Int) : SystemFrame

/** Asked whether to spin the coin again: as many turns as the answer says. */
internal data object Again : Resume<Spin> {
    override fun answered(answer: Option.Id) = Spin(answer.value.toInt())
}

private typealias Result = SystemResult<Landed, Spin, Again>

/**
 * A system that reads what a check and a run's start are handed, so a test can tell what the seam carried: a check
 * tosses the coin of the state it was given with the dice it was given, and says the face it landed on before it
 * tells of a GM opportunity, and asks for a spin of one turn, then the player whether to spin again, then a spin of
 * two. It has no encounters, effects or predicates, so those are Nothing and the compiler lets nobody hand it one.
 */
internal object CoinSystem : GameSystem<Coin, Toss, Nothing, Spin, Nothing, Nothing, Landed, Again>(
    SystemDefinition(
        PluginId.of("coin"),
        Version.of("1.0.0"),
        CaretRange.of("^1"),
        Outcomes(
            listOf(Outcomes.Key("heads"), Outcomes.Key("edge"), Outcomes.Key("tails")),
            mapOf(Outcomes.Name("either") to listOf(Outcomes.Key("heads"), Outcomes.Key("tails"))),
        ),
        contentKinds = emptyMap(),
    ),
) {
    val COIN = SystemSetting.Id("coin")
    val TWO_HEADED = Option.Id("two-headed")

    // Each companion costs one roll, in the party's order; the coin belongs to whoever plays.
    override fun createRun(setup: RunSetup): Coin {
        setup.party.filter { it.role == RunSetup.Member.Role.Companion }.forEach { _ -> setup.dice.below(10) }
        return Coin(
            faces = if (setup.settings[COIN] == TWO_HEADED) listOf("heads", "heads") else listOf("heads", "tails"),
            holders = setup.party.filter { it.role == RunSetup.Member.Role.Player }.map { it.name },
        )
    }

    override fun decideCheck(asked: Toss, state: Coin, dice: Dice): CheckResult<Landed, Spin, Again> {
        val face = state.faces[dice.below(state.faces.size)]
        return CheckResult(
            Outcomes.Key(face),
            listOf(Occurrence.Own(Landed(face)), Occurrence.Told(NarrativeEvent.GmOpportunity)),
            listOf(
                Next.Run(Spin(1)),
                Next.Ask(
                    Decision(
                        "coin:again:$face",
                        ActorId.PLAYER,
                        "Spin it again?",
                        listOf(Option(Option.Id("1"), "Once"), Option(Option.Id("2"), "Twice")),
                        Again,
                    ),
                ),
                Next.Run(Spin(2)),
            ),
        )
    }

    override fun startEncounter(
        encounter: Nothing,
        options: Encounter.Options,
        state: Coin,
        dice: Dice,
    ): Result = encounter

    // A spin lands nowhere: the kernel has no code that runs a frame.
    override fun runFrame(frame: Spin, state: Coin, dice: Dice): Result = SystemResult()

    override fun applyEffect(effect: Nothing, state: Coin, dice: Dice): Result = effect

    override fun holds(predicate: Nothing, state: Coin): Boolean = predicate

    // A toss changes no coin.
    override fun applyEvent(state: Coin, event: Landed) = state

    // Asked to spin again, the coin answers with as many turns as it has faces, whatever it was offered.
    override fun decidePolicy(decision: Decision<Spin, Again>, state: Coin, dice: Dice): Option.Id =
        Option.Id(state.faces.size.toString())
}
