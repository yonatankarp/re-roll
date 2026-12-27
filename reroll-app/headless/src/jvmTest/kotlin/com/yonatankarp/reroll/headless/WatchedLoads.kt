package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Loads each save through [loadRun], and tells [watch] the session a save loaded takes up. */
internal class WatchedLoads(private val loadRun: LoadRun, private val watch: SessionWatch) : LoadRun {
    override fun invoke(name: SaveName): Restored =
        loadRun(name).also { if (it is Restored.Playing) watch.latest = it.session }
}
