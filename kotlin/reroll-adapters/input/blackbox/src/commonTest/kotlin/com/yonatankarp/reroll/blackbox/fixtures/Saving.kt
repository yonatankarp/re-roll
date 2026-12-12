package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveRun

/** Saves every run as [saved] says, keeping none. */
internal class Saving(private val saved: Saved) : SaveRun {
    override fun invoke(session: Session, name: String): Saved = saved
}
