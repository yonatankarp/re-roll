package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.fixtures.play.Answering
import com.yonatankarp.reroll.kernel.decision.Option

/** Answers by the session itself, and tells each answer taken was not kept under its autosave, for what [said] says. */
internal class AutosaveFailing(private val said: String) : AnswerDecision {
    override fun invoke(session: Session, option: Option.Id): Answered = when (val answered = Answering(session, option)) {
        is Answered.Next -> Answered.Next(answered.session, Saved.NotKept(said))
        is Answered.Refused -> answered
    }
}
