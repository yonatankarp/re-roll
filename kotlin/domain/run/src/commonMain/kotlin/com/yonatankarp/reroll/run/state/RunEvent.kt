package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState

/** One thing that happened to the run itself, not to its story or under its rules. */
sealed interface RunEvent<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect> {
    /** The run began, standing at [state]. */
    class RunStarted<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val state: GameState<S, F, R, E>,
    ) : RunEvent<S, F, R, E>

    /** The play dice were rolled and stopped at [dice]. */
    class DiceRolled(val dice: RngState) : RunEvent<Nothing, Nothing, Nothing, Nothing>

    /** [frame] is what the run waits on now, on top of what it waited on before. */
    class FramePushed<out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val frame: Stacked<F, R, E>,
    ) : RunEvent<Nothing, F, R, E>

    /** What the run waited on last is done with. */
    data object FramePopped : RunEvent<Nothing, Nothing, Nothing, Nothing>
}
