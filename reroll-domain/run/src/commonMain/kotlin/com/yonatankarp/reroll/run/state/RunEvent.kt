package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState

/** One thing that happened to the run itself, not to its story or under its rules. Two that say the same are equal. */
sealed interface RunEvent<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect> {
    /** The run began, standing at [state]. */
    data class RunStarted<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val state: GameState<S, F, R, E>,
    ) : RunEvent<S, F, R, E>

    /** The play dice gave [rolls], in the order rolled, and stopped at [dice]. Dice not rolled tell of nothing. */
    @ConsistentCopyVisibility
    data class DiceRolled private constructor(val rolls: List<Dice.Roll>, val dice: RngState) :
        RunEvent<Nothing, Nothing, Nothing, Nothing> {
        init {
            require(rolls.isNotEmpty()) { "Dice that rolled nothing did not roll" }
        }

        companion object {
            /** The roll, with [rolls] kept as they are now whatever becomes of the list given. */
            operator fun invoke(rolls: List<Dice.Roll>, dice: RngState): DiceRolled = DiceRolled(rolls.toList(), dice)
        }
    }

    /** [frame] is what the run waits on now, on top of what it waited on before. */
    data class FramePushed<out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val frame: Stacked<F, R, E>,
    ) : RunEvent<Nothing, F, R, E>

    /** What the run waited on last is done with. */
    data object FramePopped : RunEvent<Nothing, Nothing, Nothing, Nothing>
}
