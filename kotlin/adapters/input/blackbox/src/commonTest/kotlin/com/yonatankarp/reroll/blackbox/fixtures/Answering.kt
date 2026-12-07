package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers by the session itself. */
internal object Answering : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered = session.answer(option)
}
