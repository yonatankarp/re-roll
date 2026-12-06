package com.yonatankarp.reroll.application.port.input.play

/**
 * A session played again from its seed and inputs, to see that it comes out the same. An input that can no longer be
 * played, because the rules changed under it, throws an [IllegalArgumentException] naming why in the words a player
 * is told; nothing is refused quietly.
 */
interface ReplayRun {
    operator fun invoke(session: Session): Session
}
