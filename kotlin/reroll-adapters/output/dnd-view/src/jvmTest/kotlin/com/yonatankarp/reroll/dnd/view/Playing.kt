package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.run.turn.Pending

// A run played step by step from [state] on [dice], stopping at each decision so the view can be asked about it.

/** A D&D run played by hand by [rules] and shown by [view]: what happens is folded in, and each decision waits. */
class Playing(
    state: DndState,
    private val dice: Dice = seeded("x"),
    private val rules: DndSystem = THE_RULES,
    private val view: DndView = THE_VIEW,
) {
    var state: DndState = state
        private set

    private val waiting = ArrayDeque<Next<DndFrame, DndResume>>()

    /** The story's [effect] applied to the run. */
    fun apply(effect: DndEffect): Playing = also { take(rules.applyEffect(effect, state, dice)) }

    /** [encounter] begun as the goblin-ambush fights are, the rest of the fight played on the dice. */
    fun fight(encounter: DndEncounter): Playing =
        also { take(rules.startEncounter(encounter, NO_WAY_OUT, state, seeded("start-0"))) }

    /** Plays on until a decision waits, and gives it; none when nothing is left to do. */
    fun next(): Decision<DndFrame, DndResume>? {
        repeat(MOST_STEPS) {
            when (val step = waiting.removeFirstOrNull()) {
                null -> return rules.nextDecision(state)
                is Next.Ask -> return step.decision
                is Next.Run -> take(rules.runFrame(step.frame, state, dice))
            }
        }
        error("The run did not come to a decision")
    }

    /** [decision] answered with [option], played no further. */
    fun answer(decision: Decision<DndFrame, DndResume>, option: String): Playing = also {
        require(decision.options.any { it.id.value == option }) { "$option is not offered by ${decision.id}" }
        waiting.addFirst(Next.Run(decision.answered(Option.Id(option))))
    }

    /** Plays on, answering by [script] (the fights' script unless said), until a decision [stop] holds for, and gives it unanswered. */
    fun until(
        script: (Decision<DndFrame, DndResume>) -> String = { state.scripted(it).value },
        stop: (Decision<DndFrame, DndResume>) -> Boolean,
    ): Decision<DndFrame, DndResume> {
        repeat(MOST_STEPS) {
            val decision = requireNotNull(next()) { "The run ended before the decision" }
            if (stop(decision)) return decision
            answer(decision, script(decision))
        }
        error("The decision never came")
    }

    /** The choices the view draws of [decision] now. */
    fun shown(decision: Decision<DndFrame, DndResume>): List<ChoiceGroup> =
        view.choices(Pending.OfSystem(decision), state)

    private fun take(result: SystemResult<DndEvent, DndFrame, DndResume>) {
        state = state.after(result.events)
        waiting.addAll(0, result.next)
    }

    private companion object {
        const val MOST_STEPS = 400
    }
}
