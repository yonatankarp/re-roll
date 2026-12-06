package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.story.state.StoryState

/**
 * Where a run stands: where the play [dice] stopped, what it waits on (the [stack], its top last), where the
 * [story] stands, and the rule [system]'s own state. Two runs that stand in the same place are equal.
 */
@ConsistentCopyVisibility
data class GameState<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>
private constructor(
    val dice: RngState,
    val stack: List<Stacked<F, R, E>>,
    val story: StoryState,
    val system: S,
) {
    companion object {
        /** The run, with [stack] kept as it is now whatever becomes of the list given. */
        operator fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect> invoke(
            dice: RngState,
            stack: List<Stacked<F, R, E>>,
            story: StoryState,
            system: S,
        ): GameState<S, F, R, E> = GameState(dice, stack.toList(), story, system)
    }
}
