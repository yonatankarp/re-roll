package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.Saved

/** Autosaves every one of which throws [BROKEN], past what an autosave tells. */
class BrokenAutosaves : Autosave {
    override fun invoke(session: Session): Saved = error(BROKEN)
}
