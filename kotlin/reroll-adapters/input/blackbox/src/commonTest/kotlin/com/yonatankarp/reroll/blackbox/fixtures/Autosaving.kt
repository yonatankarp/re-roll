package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.Saved

/** Keeps each session it is handed in [kept], in turn, and says it was kept as [saved] says. */
internal class Autosaving(private val kept: MutableList<Session> = mutableListOf(), private val saved: Saved = Saved.Kept) : Autosave {
    override fun invoke(session: Session): Saved {
        kept += session
        return saved
    }
}
