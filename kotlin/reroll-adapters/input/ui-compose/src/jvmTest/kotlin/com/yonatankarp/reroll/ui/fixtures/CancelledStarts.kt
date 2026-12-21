package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlinx.coroutines.CancellationException

/**
 * Runs whose first [cancels] starts throw a cancellation of their own ([TIMED_OUT]), as a reader's timeout inside it
 * does, and whose starts after them begin on the old road.
 */
class CancelledStarts(private val cancels: Int = Int.MAX_VALUE) : StartRun {
    private var asked = 0

    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
        asked += 1
        if (asked <= cancels) throw CancellationException(TIMED_OUT)
        return Started.Playing(aWalkOnTheOldRoad())
    }
}

/** What a start cancelled inside itself says. */
const val TIMED_OUT = "the reader timed out"
