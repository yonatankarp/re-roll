package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/**
 * Starts every run of an adventure along its trail among [trails], by the adventure's id, from the next of [seeds], with
 * the settings it asks for.
 */
internal class OpensTrails(private val trails: Map<String, Trail>, private val seeds: SeedSource) : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
        Started.Playing(trails.getValue(adventure.value).walkedFrom(seeds.next().toString(), settings))
}
