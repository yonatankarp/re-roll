package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Saves every load of which throws [BROKEN], past what a load tells. */
class BrokenLoads : LoadRun {
    override fun invoke(name: SaveName): Restored = error(BROKEN)
}
