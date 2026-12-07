package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays a session again by the session itself. */
internal object ReplaysTheSame : ReplayRun {
    override fun invoke(session: Session): Replayed = session.replayed()
}
