package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.run.turn.Step

/** What came of playing a session again from its seed and inputs. */
sealed interface Replayed {
    /**
     * Played again to the end of its inputs, as [session], which is the [same] run as the one played again when its
     * save would hold the same: the same seed, inputs and what each brought about. What the last input told is not the
     * run's, so a session taken up from a save, which has told nothing yet, is the same run all the same.
     */
    class Again(val session: Session, val same: Boolean) : Replayed

    /**
     * An answer among its inputs was refused for [reason], whose words the player is told: the rules changed under
     * it, or the run was taken up from a log its seed never played to.
     */
    class Refused(val reason: Step.Refused) : Replayed
}
