package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange

/** The coin in play, the coins the companions brought, and whose coin it is. */
internal data class Coin(val faces: List<String>, val purse: Int = 0, val holders: List<String> = emptyList()) :
    SystemState

internal object Toss : Check

internal data class Duel(override val id: Encounter.Id) : Encounter

internal object Flip : SystemFrame

internal object Windfall : SystemEffect

internal data class Landed(val face: String) : SystemEvent

internal data class Won(val coins: Int) : SystemEvent

/**
 * A system that reads everything a handler is handed, so a test can tell what the seam carried: every handler tosses
 * the coin of the state it was given with the dice it was given, or counts from that state's purse. It has no
 * predicates, so that is Nothing and the compiler lets nobody hand it one. scratchpad oracle-coin.ts is the same
 * system over the TypeScript seam and dice.
 */
internal object CoinSystem : GameSystem<Coin, Toss, Duel, Flip, Windfall, Nothing>(
    SystemDefinition(
        PluginId.of("coin"),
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

    private fun toss(state: Coin, dice: Dice) = state.faces[dice.below(state.faces.size)]

    // Each companion brings what one roll gives, in the party's order; the coin belongs to whoever plays.
    override fun createRun(setup: RunSetup) = Coin(
        faces = if (setup.settings[COIN] == TWO_HEADED) listOf("heads", "heads") else listOf("heads", "tails"),
        purse = setup.party.filter { it.role == PartyMember.Role.Companion }.sumOf { setup.dice.below(10) },
        holders = setup.party.filter { it.role == PartyMember.Role.Player }.map { it.name },
    )

    override fun decideCheck(asked: Toss, state: Coin, dice: Dice) = CheckResult(Outcomes.Key(toss(state, dice)))

    // Heads wins. Otherwise the party takes the way out when there is one, which a stand-off counts as a win, and
    // loses when there is none, the player's character falling unless the story carries on from a defeat.
    override fun startEncounter(encounter: Duel, options: Encounter.Options, state: Coin, dice: Dice): SystemResult {
        val outcome = when {
            toss(state, dice) == "heads" || options.standOffWins -> Encounter.Outcome.Victory
            options.canFlee -> Encounter.Outcome.Flee
            else -> Encounter.Outcome.Defeat
        }
        val falls = outcome == Encounter.Outcome.Defeat && !options.defeatContinues
        return SystemResult(
            listOf(NarrativeEvent.EncounterStarted(encounter.id)) +
                listOfNotNull(NarrativeEvent.ActorDefeated(ActorId.PLAYER).takeIf { falls }) +
                NarrativeEvent.EncounterEnded(encounter.id, outcome),
        )
    }

    override fun runFrame(frame: Flip, state: Coin, dice: Dice) = SystemResult(listOf(Landed(toss(state, dice))))

    override fun applyEffect(effect: Windfall, state: Coin, dice: Dice) =
        SystemResult(listOf(Won(state.purse + dice.roll(6))))

    override fun holds(predicate: Nothing, state: Coin): Boolean = predicate

    override fun applyEvent(state: Coin, event: SystemEvent) = state

    override fun decidePolicy(decision: Decision, state: Coin, dice: Dice): Option.Id =
        decision.options[(state.purse + dice.below(decision.options.size)) % decision.options.size].id
}
