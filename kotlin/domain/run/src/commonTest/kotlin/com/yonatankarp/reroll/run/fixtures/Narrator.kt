package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** The narrator's state: the tale it has to tell, which nothing that happens changes. */
internal data class Tale(val title: String) : SystemState

/**
 * A rule system with nothing of its own: no checks, encounters, frames, effects, predicates, events or decisions.
 * It can only tell what every system tells. It remembers each time it was handed an event to fold, which it never
 * can be.
 */
internal class Narrator :
    GameSystem<Tale, Nothing, Nothing, Nothing, Nothing, Nothing, Nothing, Nothing>(
        SystemDefinition(
            PluginId.of("narrator"), Version.of("1.0.0"), CaretRange.of("^1"),
            // A system has to say how its checks come out, though the narrator asks for none.
            Outcomes(listOf(Outcomes.Key("told")), emptyMap()), emptyMap(),
        ),
    ) {
    var folds = 0
        private set

    override fun applyEvent(state: Tale, event: Nothing): Tale {
        folds += 1
        return state
    }

    override fun createRun(setup: RunSetup) = Tale("A tale untold")

    // Nothing reaches any of these: none of what each is handed can be made.
    override fun decideCheck(asked: Nothing, state: Tale, dice: Dice) = asked

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: Tale, dice: Dice) = encounter

    override fun runFrame(frame: Nothing, state: Tale, dice: Dice) = frame

    override fun applyEffect(effect: Nothing, state: Tale, dice: Dice) = effect

    override fun holds(predicate: Nothing, state: Tale) = predicate

    override fun decidePolicy(decision: Decision<Nothing, Nothing>, state: Tale, dice: Dice) = decision.resume
}
