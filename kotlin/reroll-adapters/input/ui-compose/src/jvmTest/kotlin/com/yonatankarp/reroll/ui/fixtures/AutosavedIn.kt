package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers through [answers], each run an answer carries on to kept by [autosave] and what came of it told, as the game's are. */
class AutosavedIn(private val answers: AnswerDecision, private val autosave: Autosave) : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered = when (val answered = answers(session, option)) {
        is Answered.Next -> Answered.Next(answered.session, autosave(answered.session))
        is Answered.Refused -> answered
    }
}
