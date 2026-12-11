package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/**
 * Runs started on the old road, each from the next seed, "1" first, taking a choice back where [forgiving], or, when
 * [opens] is false, refused for a scene the adventure's files name and do not hold. Every start asked for is kept, in order, with the settings chosen and the
 * thread it was asked on.
 */
class WatchedStarts(private val opens: Boolean = true, private val forgiving: Boolean = false) : StartRun {
    val asked = mutableListOf<Triple<PluginId, Map<SystemSetting.Id, Option.Id>, String>>()

    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
        asked += Triple(adventure, settings, Thread.currentThread().name.substringBefore(" @"))
        return if (opens) {
            Started.Playing(aWalkOnTheOldRoad(seed = asked.size.toString(), forgiving = forgiving))
        } else {
            Started.Refused(listOf(Issue(adventure.value, "scenes.yaml", "unknown scene \"attic\"")))
        }
    }
}
