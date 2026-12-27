package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** Runs that start standing at [session], whatever adventure and settings are asked for. */
class StartsAt(private val session: Session) : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started = Started.Playing(session)
}
