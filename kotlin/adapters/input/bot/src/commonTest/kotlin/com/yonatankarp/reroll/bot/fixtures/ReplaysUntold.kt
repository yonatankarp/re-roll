package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays a session again by the session itself, which then tells nothing, as a run taken up from a save tells nothing. */
internal object ReplaysUntold : ReplayRun {
    override fun invoke(session: Session): Replayed = when (val replayed = session.replayed()) {
        is Replayed.Again -> Replayed.Again(Untold(replayed.session))
        is Replayed.Refused -> replayed
    }

    private class Untold(session: Session) : Session by session {
        override val told: List<String> = emptyList()
    }
}
