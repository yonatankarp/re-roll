package com.yonatankarp.reroll.application.play

/**
 * A session played again from its seed and inputs, to see that it comes out the same. An input that can no longer be
 * played, because the rules changed under it, throws an [IllegalArgumentException] naming why in the words a player
 * is told; nothing is refused quietly.
 */
object ReplayRun {
    operator fun invoke(session: Session): Session = session.replayed()
}
