package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.run.turn.Step

/** Plays no session again: an answer among its inputs can no longer be played, for [reason]. */
internal class ReplaysRefused(private val reason: Step.Refused) : ReplayRun {
    override fun invoke(session: Session): Replayed = Replayed.Refused(reason)
}
