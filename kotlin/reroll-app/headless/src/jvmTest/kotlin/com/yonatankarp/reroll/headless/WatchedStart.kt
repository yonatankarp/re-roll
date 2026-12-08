package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** Starts each run through [startRun], and tells [watch] the session a run it started opens with. */
internal class WatchedStart(private val startRun: StartRun, private val watch: SessionWatch) : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
        startRun(adventure, settings).also { if (it is Started.Playing) watch.latest = it.session }
}
