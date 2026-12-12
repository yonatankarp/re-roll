package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Takes up every save as [restored], whatever was kept under its name. */
internal class Restores(private val restored: Restored) : LoadRun {
    override fun invoke(name: SaveName): Restored = restored
}
