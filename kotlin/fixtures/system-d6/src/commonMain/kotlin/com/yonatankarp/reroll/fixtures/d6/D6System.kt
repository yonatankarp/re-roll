package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private typealias Result = SystemResult<LuckChanged, D6Frame, ChooseCost>

// A deliberately un-D&D-like system: one d6, three outcomes, and no turns, HP or grid.
// If the engine starts assuming any of those, this fixture stops working.
object D6System : GameSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost>(
    SystemDefinition(
        id = PluginId.of("d6"),
        version = Version.of("1.0.0"),
        sdk = CaretRange.of("^1"),
        outcomes = Outcomes(listOf(HIT, MIXED, MISS), mapOf(Outcomes.Name("notMiss") to listOf(HIT, MIXED))),
        contentKinds = mapOf("tricks" to ContentKind("trick"), "foes" to ContentKind("foe")),
    ),
) {
    override fun createRun(setup: RunSetup) = D6State(setup.party.associate { it.id to setup.dice.below(3).toLong() })

    override fun decideCheck(
        asked: D6Check,
        state: D6State,
        dice: Dice,
    ): CheckResult<LuckChanged, D6Frame, ChooseCost> {
        val roll = dice.roll(6) - if (asked.risk == Risk.High) 1 else 0
        return when {
            roll >= 5 -> CheckResult(HIT)
            roll >= 3 -> CheckResult(MIXED)
            else -> CheckResult(MISS, events = listOf(Occurrence.Told(NarrativeEvent.GmOpportunity)))
        }
    }

    // Nothing here can be lost or fled, so what the adventure has planned for those ends is not read.
    override fun startEncounter(
        encounter: D6Encounter,
        options: Encounter.Options,
        state: D6State,
        dice: Dice,
    ): Result = SystemResult(
        events = listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id))),
        next = listOf(Next.Run(D6Frame.Round(encounter.id, encounter.foes))),
    )

    override fun runFrame(frame: D6Frame, state: D6State, dice: Dice): Result = when (frame) {
        is D6Frame.Round -> round(frame, dice)
        is D6Frame.PayCost -> payCost(frame)
    }

    private fun round(frame: D6Frame.Round, dice: Dice): Result {
        val (encounter, remaining) = frame
        // Nothing here can be lost or fled: with no foe left, the party has won.
        val foe = remaining.firstOrNull() ?: return SystemResult(
            events = listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(encounter, Encounter.Outcome.Victory))),
        )
        val roll = dice.roll(6)
        return when {
            roll >= 5 ->
                SystemResult(listOf(defeated(foe)), listOf(Next.Run(D6Frame.Round(encounter, remaining.drop(1)))))
            // The player picks a cost. Nothing here takes turns, and the game simply waits.
            roll >= 3 -> SystemResult(
                next = listOf(
                    Next.Ask(
                        Decision(
                            id = "d6:cost:$encounter:$foe",
                            actor = ActorId.PLAYER,
                            prompt = "You win through, but at what cost?",
                            options = listOf(
                                Option(Cost.SpendLuck.option, "Spend your luck"),
                                Option(Cost.TakeTime.option, "Take your time"),
                            ),
                            resume = ChooseCost(encounter, remaining),
                        ),
                    ),
                ),
            )
            else -> SystemResult(listOf(Occurrence.Told(NarrativeEvent.GmOpportunity)), listOf(Next.Run(frame)))
        }
    }

    private fun payCost(frame: D6Frame.PayCost): Result {
        val (encounter, remaining, cost) = frame
        val foe = remaining.firstOrNull()
        if (cost == Cost.TakeTime || foe == null) {
            return SystemResult(next = listOf(Next.Run(D6Frame.Round(encounter, remaining))))
        }
        return SystemResult(
            events = listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, -1)), defeated(foe)),
            next = listOf(Next.Run(D6Frame.Round(encounter, remaining.drop(1)))),
        )
    }

    // A foe has no state of its own here, so its content id doubles for its actor id.
    private fun defeated(foe: ContentId) = Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId(foe.toString())))

    override fun applyEffect(effect: GainLuck, state: D6State, dice: Dice): Result =
        SystemResult(events = listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, effect.amount))))

    override fun holds(predicate: HasLuck, state: D6State): Boolean =
        (state.luck[ActorId.PLAYER] ?: 0L) >= predicate.atLeast

    override fun applyEvent(state: D6State, event: LuckChanged) =
        D6State(state.luck + (event.actor to (state.luck[event.actor] ?: 0L) + event.by))

    override fun decidePolicy(decision: Decision<D6Frame, ChooseCost>, state: D6State, dice: Dice): Option.Id =
        decision.options.first().id
}

private val HIT = Outcomes.Key("hit")
private val MIXED = Outcomes.Key("mixed")
private val MISS = Outcomes.Key("miss")
