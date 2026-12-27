// A fake for tests, which play hand-made sessions on without the use cases.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.fixtures.play

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers by the session itself. */
object Answering : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered = session.answer(option)
}
