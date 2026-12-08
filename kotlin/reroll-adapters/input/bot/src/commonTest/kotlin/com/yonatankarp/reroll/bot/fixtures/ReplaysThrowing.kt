package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays no session again: [thrown] is thrown, as a fault in the rules would be. */
internal class ReplaysThrowing(private val thrown: RuntimeException) : ReplayRun {
    override fun invoke(session: Session): Replayed = throw thrown
}
