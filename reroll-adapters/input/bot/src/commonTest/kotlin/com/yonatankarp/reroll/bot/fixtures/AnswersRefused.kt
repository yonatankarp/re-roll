// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Step

/** Answers by the session itself until it has answered [taken], then refuses the next for [reason]. */
internal class AnswersRefused(private val taken: Int, private val reason: Step.Refused) : AnswerDecision {
    private var answered = 0

    override fun invoke(session: Session, option: Option.Id): Answered =
        if (answered++ < taken) session.answer(option) else Answered.Refused(reason)
}
