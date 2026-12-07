package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays no session again: an input can no longer be played, and [thrown] says why. */
internal class ReplaysThrowing(private val thrown: RuntimeException) : ReplayRun {
    override fun invoke(session: Session): Session = throw thrown
}
