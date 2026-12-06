package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** What the table agreed on as the run was set up: the option of each setting, and who plays, in order. */
internal data class Agreed(val settings: Map<SystemSetting.Id, Option.Id>, val party: List<RunSetup.Member>) :
    SystemState

internal fun pace(option: String) = PACE to Option.Id(option)

internal fun omens(option: String) = OMENS to Option.Id(option)

internal val PACE = SystemSetting.Id("pace")
internal val OMENS = SystemSetting.Id("omens")

private fun option(id: String) = Option(Option.Id(id), id.replaceFirstChar { it.uppercase() })

/** How fast the game goes: slow, steady or swift, steady unless chosen. */
internal val THE_PACE =
    SystemSetting(PACE, "Pace", listOf(option("slow"), option("steady"), option("swift")), Option.Id("steady"))

/** Whether the game shows omens: none or some, none unless chosen. */
internal val THE_OMENS = SystemSetting(OMENS, "Omens", listOf(option("none"), option("some")), Option.Id("none"))

/**
 * A rule system with nothing of its own to play but its [settings], the pace and the omens unless it is given others.
 * Its state is what it was handed to set the run up with, and it remembers each time it was set up. It rolls nothing.
 */
internal class HouseRules(settings: List<SystemSetting> = listOf(THE_PACE, THE_OMENS)) :
    GameSystem<Agreed, Nothing, Nothing, Nothing, Nothing, Nothing, Nothing, Nothing>(
        SystemDefinition(
            PluginId.of("house-rules"), Version.of("1.0.0"), CaretRange.of("^1"),
            // A system has to say how its checks come out, though these rules ask for none.
            Outcomes(listOf(Outcomes.Key("agreed")), emptyMap()), emptyMap(), settings,
        ),
    ) {
    var setups = 0
        private set

    override fun createRun(setup: RunSetup): Agreed {
        setups += 1
        return Agreed(setup.settings, setup.party)
    }

    // Nothing reaches any of these: none of what each is handed can be made.
    override fun applyEvent(state: Agreed, event: Nothing): Agreed = event

    override fun decideCheck(asked: Nothing, state: Agreed, dice: Dice) = asked

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: Agreed, dice: Dice) = encounter

    override fun runFrame(frame: Nothing, state: Agreed, dice: Dice) = frame

    override fun applyEffect(effect: Nothing, state: Agreed, dice: Dice) = effect

    override fun holds(predicate: Nothing, state: Agreed) = predicate

    override fun decidePolicy(decision: Decision<Nothing, Nothing>, state: Agreed, dice: Dice) = decision.resume
}
