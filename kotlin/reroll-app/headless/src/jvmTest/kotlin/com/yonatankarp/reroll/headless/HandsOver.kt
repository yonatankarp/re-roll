package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** Starts every run as [session], a run taken up from a save, so the bot plays on from where it stood. */
internal class HandsOver(private val session: Session) : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started = Started.Playing(session)
}
