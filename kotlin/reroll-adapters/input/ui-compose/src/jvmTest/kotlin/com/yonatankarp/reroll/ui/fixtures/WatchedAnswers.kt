// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers given by the session itself, keeping each option answered, in order, with the thread it was answered on. */
class WatchedAnswers : AnswerDecision {
    val asked = mutableListOf<Pair<Option.Id, String>>()

    override fun invoke(session: Session, option: Option.Id): Answered {
        asked += option to Thread.currentThread().name.substringBefore(" @")
        return session.answer(option)
    }
}
