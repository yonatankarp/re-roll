package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** Plays every session again to a run that is not the same, as hidden chance in the rules would. */
internal object ReplaysDiverged : ReplayRun {
    override fun invoke(session: Session): Replayed = Replayed.Again(session, same = false)
}
