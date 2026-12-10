package com.yonatankarp.reroll.application.port.input.play

/** The player takes back the last answer of a session: the run as it stood before it, or why it cannot be. */
interface UndoAnswer {
    operator fun invoke(session: Session): Undone
}
