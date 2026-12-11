package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers every one of which throws [BROKEN], past what an answer tells. */
class BrokenAnswers : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered = error(BROKEN)
}
