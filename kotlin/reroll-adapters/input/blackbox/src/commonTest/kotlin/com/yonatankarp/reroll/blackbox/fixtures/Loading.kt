package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Loads every save as [restored] says. */
internal class Loading(private val restored: Restored) : LoadRun {
    override fun invoke(name: SaveName): Restored = restored
}
