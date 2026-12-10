package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.UndoAnswer
import com.yonatankarp.reroll.application.port.input.play.Undone

/** [UndoAnswer] by the session itself, which knows its run. */
object UndoAnswerService : UndoAnswer {
    override operator fun invoke(session: Session): Undone = session.undone()
}
