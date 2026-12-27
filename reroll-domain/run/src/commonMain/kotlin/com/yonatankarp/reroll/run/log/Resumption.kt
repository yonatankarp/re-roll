package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.GameState

/** What came of taking a saved run up again: the run, where it stood; or why the save cannot be played. */
sealed interface Resumption<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect> {
    /** The run stands at [state], as it stood when it was saved. */
    data class Resumed<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect>(
        val state: GameState<S, F, R, E>,
    ) : Resumption<S, F, R, E>

    /** The save cannot be played, for each of [findings]. Two refused for the same findings are equal. */
    @ConsistentCopyVisibility
    data class Refused private constructor(val findings: List<Finding>) :
        Resumption<Nothing, Nothing, Nothing, Nothing> {
        init {
            require(findings.isNotEmpty()) { "A save is refused for something" }
        }

        companion object {
            /** The refusal, with [findings] kept as they are now whatever becomes of the list given. */
            operator fun invoke(findings: List<Finding>): Refused = Refused(findings.toList())
        }
    }

    /** What is wrong with a save. */
    sealed interface Finding {
        /** The run was played under the rule system [saved], and the game is played under [playing]. */
        data class AnotherSystem(val saved: PluginId, val playing: PluginId) : Finding {
            init {
                require(saved != playing) { "A save of the system being played is of no other" }
            }
        }

        /** The log does not begin with the run's start, the first thing it holds. */
        data object NoRunStart : Finding

        /** The log starts its run more than once. */
        data object StartedTwice : Finding

        /** The run the log starts stands at other play dice than a run started from the seed the save names. */
        data object AnotherSeed : Finding

        /** An answer in the log names another decision than the one the run waited on when it was given. */
        data object AnsweredUnasked : Finding

        /**
         * The log holds what cannot have happened under the rules and the adventure as they are now, such as a scene
         * entered that the adventure no longer has: taking it up was refused on the way.
         */
        data object Damaged : Finding

        /**
         * The log leaves the run where it had not settled: with the rule system's own work still to do, or a
         * decision waiting for an actor the player does not control.
         */
        data object Unsettled : Finding
    }
}
