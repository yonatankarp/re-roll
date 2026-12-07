package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** [AnswerDecision] by the session itself, which knows its run. */
object AnswerDecisionService : AnswerDecision {
    override operator fun invoke(session: Session, option: Option.Id): Answered = session.answer(option)
}
