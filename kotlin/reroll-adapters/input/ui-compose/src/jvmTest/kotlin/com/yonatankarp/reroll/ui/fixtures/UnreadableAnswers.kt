// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers each of which brings a run whose page cannot be read ([Unreadable]); every run asked is kept. */
class UnreadableAnswers : AnswerDecision {
    val asked = mutableListOf<Session>()

    override fun invoke(session: Session, option: Option.Id): Answered {
        asked += session
        return when (val answered = session.answer(option)) {
            is Answered.Next -> Answered.Next(Unreadable(answered.session))
            is Answered.Refused -> answered
        }
    }
}
