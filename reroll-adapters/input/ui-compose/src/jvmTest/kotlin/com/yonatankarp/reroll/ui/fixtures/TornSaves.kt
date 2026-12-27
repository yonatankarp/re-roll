package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Saves every one of which loads as [restored], as a save that cannot be taken up again does. */
class TornSaves(private val restored: Restored) : LoadRun {
    override fun invoke(name: SaveName): Restored = restored
}
