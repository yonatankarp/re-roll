package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.decision.Option

/** The player answers the decision a session waits on with one of its options. */
interface AnswerDecision {
    operator fun invoke(session: Session, option: Option.Id): Answered
}
