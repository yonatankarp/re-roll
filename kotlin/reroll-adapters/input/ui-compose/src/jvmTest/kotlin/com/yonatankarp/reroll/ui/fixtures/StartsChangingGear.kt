package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Runs started on the old road with the party changing gear beside it, whatever adventure or settings are asked for. */
class StartsChangingGear : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started = Started.Playing(aWalkChangingGear())
}
