package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays every session again to [elsewhere], as hidden chance in the rules would. */
internal class ReplaysElsewhere(private val elsewhere: Session) : ReplayRun {
    override fun invoke(session: Session): Replayed = Replayed.Again(elsewhere)
}
