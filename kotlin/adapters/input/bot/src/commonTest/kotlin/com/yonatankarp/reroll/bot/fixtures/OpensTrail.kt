package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** Starts every run of any adventure along [trail], from the next of [seeds], and keeps the settings each asked for. */
internal class OpensTrail(private val trail: Trail, private val seeds: SeedSource) : StartRun {
    val asked = mutableListOf<Pair<PluginId, Map<SystemSetting.Id, Option.Id>>>()

    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
        asked += adventure to settings
        return Started.Playing(trail.walkedFrom(seeds.next().toString()))
    }
}
