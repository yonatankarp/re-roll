package com.yonatankarp.reroll.application.play

import com.yonatankarp.reroll.kernel.decision.Option

/** The player answers the decision a session waits on with one of its options. */
object AnswerDecision {
    operator fun invoke(session: Session, option: Option.Id): Answered = session.answer(option)
}
