package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/**
 * Runs whose first [breaks] starts throw [BROKEN], as a reader that fails past what it tells does, and whose starts
 * after them begin on the old road.
 */
class BrokenStarts(private val breaks: Int = Int.MAX_VALUE) : StartRun {
    private var asked = 0

    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
        asked += 1
        check(asked > breaks) { BROKEN }
        return Started.Playing(aWalkOnTheOldRoad())
    }
}

/** What a broken use case throws. */
const val BROKEN = "the disk could not be read"
