package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

internal val PACE = SystemSetting.Id("pace")

internal fun pace(option: String) = Option.Id(option)

/** The pace the house plays at: slow, steady or swift, steady unless chosen. */
private val THE_PACE = SystemSetting(
    PACE, "Pace",
    listOf(Option(pace("slow"), "Slow"), Option(pace("steady"), "Steady"), Option(pace("swift"), "Swift")),
    pace("steady"),
)

/** The pace the house was set up to play at. */
internal data class Paced(val pace: Option.Id) : SystemState

/** Whether the house plays at [pace]. */
internal data class PaceIs(val pace: Option.Id) : SystemPredicate

/** A rule system with nothing of its own to play but its pace, which a story can ask after. It rolls nothing. */
internal object HouseRules : GameSystem<Paced, Nothing, Nothing, Nothing, Nothing, PaceIs, Nothing, Nothing>(
    SystemDefinition(
        PluginId.of("house"), Version.of("1.0.0"), CaretRange.of("^1"),
        // A system has to say how its checks come out, though the house asks for none.
        Outcomes(listOf(Outcomes.Key("agreed")), emptyMap()), emptyMap(), listOf(THE_PACE),
    ),
) {
    override fun createRun(setup: RunSetup) = Paced(setup.settings.getValue(PACE))

    override fun holds(predicate: PaceIs, state: Paced) = state.pace == predicate.pace

    // Nothing reaches any of these: none of what each is handed can be made.
    override fun applyEvent(state: Paced, event: Nothing): Paced = event

    override fun decideCheck(asked: Nothing, state: Paced, dice: Dice) = asked

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: Paced, dice: Dice) = encounter

    override fun runFrame(frame: Nothing, state: Paced, dice: Dice) = frame

    override fun applyEffect(effect: Nothing, state: Paced, dice: Dice) = effect

    override fun decidePolicy(decision: Decision<Nothing, Nothing>, state: Paced, dice: Dice) = decision.resume
}
