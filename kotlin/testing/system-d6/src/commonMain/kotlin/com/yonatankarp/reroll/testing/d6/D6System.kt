package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.decision.AwaitDecision
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.Kind
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.version.CaretRange

// A deliberately un-D&D-like system: one d6, three outcomes, and no turns, HP or grid.
// If the engine starts assuming any of those, this fixture stops working.
object D6System : GameSystem<D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged>(
    SystemDefinition(
        id = PluginId.of("d6"),
        sdk = CaretRange.of("^1"),
        outcomes = Outcomes(listOf(HIT, MIXED, MISS), mapOf(Outcomes.Name("notMiss") to listOf(HIT, MIXED))),
        contentKinds = mapOf("tricks" to ContentKind("trick"), "foes" to ContentKind("foe")),
        kinds = listOf(
            Kind("d6:round", D6Frame.Round::class),
            Kind("d6:payCost", D6Frame.PayCost::class),
            Kind("d6:chooseCost", ChooseCost::class),
            Kind("d6:luckChanged", LuckChanged::class),
            Kind("d6:gainLuck", GainLuck::class),
            Kind("d6:hasLuck", HasLuck::class),
        ),
    ),
) {
    override fun createRun(setup: RunSetup) = D6State(setup.party.associate { it.id to setup.dice.below(3) })

    override fun decideCheck(asked: D6Check, state: D6State, dice: Dice): CheckResult<LuckChanged> {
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
    ) = SystemResult<LuckChanged>(
        events = listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id))),
        frames = listOf(D6Frame.Round(encounter.id, encounter.foes)),
    )

    override fun runFrame(frame: D6Frame, state: D6State, dice: Dice): SystemResult<LuckChanged> = when (frame) {
        is D6Frame.Round -> round(frame, dice)
        is D6Frame.PayCost -> payCost(frame)
    }

    private fun round(frame: D6Frame.Round, dice: Dice): SystemResult<LuckChanged> {
        val (encounter, remaining) = frame
        // Nothing here can be lost or fled: with no foe left, the party has won.
        val foe = remaining.firstOrNull() ?: return SystemResult(
            events = listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(encounter, Encounter.Outcome.Victory))),
        )
        val roll = dice.roll(6)
        return when {
            roll >= 5 -> SystemResult(listOf(defeated(foe)), listOf(D6Frame.Round(encounter, remaining.drop(1))))
            // The player picks a cost. Nothing here takes turns, and the game simply waits.
            roll >= 3 -> SystemResult(
                frames = listOf(
                    AwaitDecision(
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
            else -> SystemResult(listOf(Occurrence.Told(NarrativeEvent.GmOpportunity)), listOf(frame))
        }
    }

    private fun payCost(frame: D6Frame.PayCost): SystemResult<LuckChanged> {
        val (encounter, remaining, cost) = frame
        val foe = remaining.firstOrNull()
        if (cost == Cost.TakeTime || foe == null) {
            return SystemResult(frames = listOf(D6Frame.Round(encounter, remaining)))
        }
        return SystemResult(
            events = listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, -1)), defeated(foe)),
            frames = listOf(D6Frame.Round(encounter, remaining.drop(1))),
        )
    }

    // A foe has no state of its own here, so its content id doubles for its actor id.
    private fun defeated(foe: ContentId) = Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId(foe.toString())))

    override fun applyEffect(effect: GainLuck, state: D6State, dice: Dice) =
        SystemResult(events = listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, effect.amount))))

    override fun holds(predicate: HasLuck, state: D6State): Boolean =
        (state.luck[ActorId.PLAYER] ?: 0) >= predicate.atLeast

    override fun applyEvent(state: D6State, event: LuckChanged) =
        D6State(state.luck + (event.actor to (state.luck[event.actor] ?: 0) + event.by))

    override fun decidePolicy(decision: Decision, state: D6State, dice: Dice): Option.Id = decision.options.first().id
}

private val HIT = Outcomes.Key("hit")
private val MIXED = Outcomes.Key("mixed")
private val MISS = Outcomes.Key("miss")
