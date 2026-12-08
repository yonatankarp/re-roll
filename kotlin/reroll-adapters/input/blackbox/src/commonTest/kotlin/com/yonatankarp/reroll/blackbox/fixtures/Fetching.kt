package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Takes up the session kept in [kept] under the name, as it was kept. */
internal class Fetching(private val kept: Map<SaveName, Session>) : LoadRun {
    override fun invoke(name: SaveName): Restored = kept[name]?.let(Restored::Playing) ?: Restored.NoSuchSave
}
