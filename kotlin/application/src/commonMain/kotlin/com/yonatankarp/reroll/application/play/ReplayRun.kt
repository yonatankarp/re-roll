package com.yonatankarp.reroll.application.play

/**
 * A session played again from its seed and inputs, to see that it comes out the same. Inputs that can no longer be
 * played, because the rules changed under them, are refused in the words a player is told.
 */
object ReplayRun {
    operator fun invoke(session: Session): Session = session.replayed()
}
