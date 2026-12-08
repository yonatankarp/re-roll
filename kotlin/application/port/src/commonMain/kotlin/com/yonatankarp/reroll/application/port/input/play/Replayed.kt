package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.run.turn.Step

/** What came of playing a session again from its seed and inputs. */
sealed interface Replayed {
    /** Played again to the end of its inputs, as [session]. */
    class Again(val session: Session) : Replayed

    /**
     * An answer among its inputs was refused for [reason], whose words the player is told: the rules changed under
     * it, or the run was taken up from a log its seed never played to.
     */
    class Refused(val reason: Step.Refused) : Replayed
}
