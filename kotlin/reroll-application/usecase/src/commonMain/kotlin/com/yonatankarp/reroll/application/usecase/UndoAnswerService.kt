package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.UndoAnswer
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.save.Autosave

/**
 * [UndoAnswer] by the session itself, which knows its run, the run as it stood before kept by [autosave] where the game
 * keeps one, as after an answer; an answer that stands keeps nothing.
 */
class UndoAnswerService(private val autosave: Autosave? = null) : UndoAnswer {
    override operator fun invoke(session: Session): Undone = when (val undone = session.undone()) {
        is Undone.Back -> Undone.Back(undone.session, autosave?.invoke(undone.session))
        is Undone.Refused -> undone
    }
}
