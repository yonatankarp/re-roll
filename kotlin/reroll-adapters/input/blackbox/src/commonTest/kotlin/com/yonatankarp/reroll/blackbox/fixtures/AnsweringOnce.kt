// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Step

/** Answers by the session itself once, and refuses every answer after it as though nothing waited. */
internal class AnsweringOnce : AnswerDecision {
    private var answered = 0

    override fun invoke(session: Session, option: Option.Id): Answered =
        if (answered++ == 0) session.answer(option) else Answered.Refused(Step.Refused.NothingWaiting)
}
