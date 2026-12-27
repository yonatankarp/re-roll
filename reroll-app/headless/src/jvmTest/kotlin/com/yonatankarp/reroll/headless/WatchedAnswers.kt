package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers each decision through [answerDecision], and tells [watch] the session an answer goes on to. */
internal class WatchedAnswers(private val answerDecision: AnswerDecision, private val watch: SessionWatch) : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered =
        answerDecision(session, option).also { if (it is Answered.Next) watch.latest = it.session }
}
