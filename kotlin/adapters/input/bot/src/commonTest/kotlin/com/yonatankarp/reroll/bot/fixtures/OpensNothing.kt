package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** Starts no run: every adventure is refused for [issues]. */
internal class OpensNothing(private val issues: List<Issue>) : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started = Started.Refused(issues)
}
