package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.Version

/**
 * A plugin a run is played with, as a save records it: its id, its [version], and the [fingerprint] of its content, which
 * changes when what the content says changes and stays when only how its files are written does.
 */
data class PluginStamp(val plugin: PluginId, val version: Version, val fingerprint: String) {
    init {
        require(fingerprint.isNotBlank()) { "A plugin's fingerprint is never blank" }
    }
}
