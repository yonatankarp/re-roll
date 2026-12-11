package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.save.Saved

/** Saves every one of which throws [BROKEN], past what a save tells. */
class BrokenSaves : SaveRun {
    override fun invoke(session: Session, name: String): Saved = error(BROKEN)
}
