package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * What the player is asked before a run of an [adventure][invoke] starts: its rule system's settings, read from the
 * adventure as it opens, so a run started next plays at the table they were read from.
 */
interface SettingsFor {
    operator fun invoke(adventure: PluginId): Offered
}
