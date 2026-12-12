// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.ReplayRunService

/** The face a die fell on, one digit, where a save writes a die rolled: below how many faces it fell, then on which. */
private val FACE = Regex("(?<=\"below\":\\d{1,9},\"value\":)\\d")

/**
 * Plays a run again from its seed and answers, but for its first die, which falls one face on, as hidden chance in
 * the rules would make it: what the run played again would save is as long as the run's own and differs by one digit.
 */
internal object RollsOneFaceOtherwise : ReplayRun {
    override fun invoke(session: Session): Replayed = when (val replayed = ReplayRunService(session)) {
        is Replayed.Again -> OneFaceOn(replayed.session).let { again -> Replayed.Again(again, again.saved() == session.saved()) }
        is Replayed.Refused -> replayed
    }

    private class OneFaceOn(private val session: Session) : Session by session {
        override fun saved(): SavedText {
            val text = session.saved().text
            val face = requireNotNull(FACE.find(text)) { "The run rolled no die" }
            return SavedText(text.replaceRange(face.range, "${(face.value.toInt() + 1) % 10}"))
        }
    }
}
