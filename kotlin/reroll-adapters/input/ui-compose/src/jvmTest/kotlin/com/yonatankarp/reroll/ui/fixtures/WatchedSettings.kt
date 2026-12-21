package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.content.SettingsFor
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Settings offered as [settings] gives them, keeping each adventure asked for with the thread it was asked on. */
class WatchedSettings(private val settings: SettingsFor = theSettings(PACE)) : SettingsFor {
    val asked = mutableListOf<Pair<PluginId, String>>()

    override fun invoke(adventure: PluginId): Offered {
        asked += adventure to Thread.currentThread().name.substringBefore(" @")
        return settings(adventure)
    }
}
