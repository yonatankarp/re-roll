package com.yonatankarp.reroll.application.port.input.play

/**
 * A session played again from its seed and inputs, to see that it comes out the same: the session it comes to, or
 * the answer among its inputs that can no longer be played, refused in the words a player is told.
 */
interface ReplayRun {
    operator fun invoke(session: Session): Replayed
}
