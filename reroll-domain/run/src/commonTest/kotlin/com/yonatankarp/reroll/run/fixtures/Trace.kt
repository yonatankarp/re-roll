package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.state.StoryEvent

// What happened in a run, one event at a time, as a trace of it lists them.

/** What the run waited on last is done with. */
internal val popped = Happened.OfRun(RunEvent.FramePopped)

/** The play dice gave [rolls], each a value below a count, and stopped at [dice]. */
internal fun rolled(dice: RngState, vararg rolls: Pair<Int, Int>) =
    Happened.OfRun(RunEvent.DiceRolled(rolls.map { (below, value) -> Dice.Roll(below, value) }, dice))

/** The run waits on [frame] now, on top of what it waited on before. */
internal fun <F : SystemFrame, R : Resume<F>, E : SystemEffect> pushed(frame: Stacked<F, R, E>) =
    Happened.OfRun(RunEvent.FramePushed(frame))

internal fun story(event: StoryEvent) = Happened.OfStory(event)

internal fun <V : SystemEvent> system(occurrence: Occurrence<V>) = Happened.OfSystem(occurrence)
