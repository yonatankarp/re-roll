package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers that lead to each of [next] in turn, whatever is answered; every option answered is kept, in order. */
class AnswersInTurn(private vararg val next: Session) : AnswerDecision {
    val asked = mutableListOf<Option.Id>()

    override fun invoke(session: Session, option: Option.Id): Answered {
        asked += option
        return Answered.Next(next[asked.size - 1])
    }
}
