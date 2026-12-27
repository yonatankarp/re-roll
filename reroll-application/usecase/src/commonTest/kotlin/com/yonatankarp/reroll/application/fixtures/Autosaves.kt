package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave

/** An autosave that keeps each session it is handed in [kept], in turn, and tells it was kept as [saved] says. */
internal class Autosaves(private val saved: Saved = Saved.Kept) : Autosave {
    val kept = mutableListOf<Session>()

    override fun invoke(session: Session): Saved = saved.also { kept += session }
}
