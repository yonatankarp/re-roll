package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed

/**
 * Starts every run through [lands] from the seed it is opened with, and keeps each start asked for: the seed, the
 * adventure and the settings.
 */
internal class Opening(private val lands: Lands) {
    val asked = mutableListOf<Triple<Seed, PluginId, Map<SystemSetting.Id, Option.Id>>>()

    /** The start of a run from [seed]. */
    fun from(seed: Seed): StartRun = object : StartRun {
        override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
            asked += Triple(seed, adventure, settings)
            return Started.Playing(lands.visitFrom(seed))
        }
    }
}
