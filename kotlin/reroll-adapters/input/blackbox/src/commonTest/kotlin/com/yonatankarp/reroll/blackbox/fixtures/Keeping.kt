package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun

/** Keeps each session in [kept] under its adventure and the name it is saved under. */
internal class Keeping(private val kept: MutableMap<SaveName, Session>) : SaveRun {
    override fun invoke(session: Session, name: String): Saved {
        kept[SaveName(session.adventure, name)] = session
        return Saved.Kept
    }
}
