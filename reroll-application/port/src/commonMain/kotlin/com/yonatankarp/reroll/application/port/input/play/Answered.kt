package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.run.turn.Step

/** What came of answering a session's decision. */
sealed interface Answered {
    /**
     * The answer was taken, and the run carried on to [session]; what came of keeping it under its autosave after,
     * or none where the game keeps no autosave of it.
     */
    class Next(val session: Session, val autosaved: Saved? = null) : Answered

    /** The answer was refused for [reason], whose words the player is told, and nothing happened. */
    class Refused(val reason: Step.Refused) : Answered
}
