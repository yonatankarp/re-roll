package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.CaretRange
import com.yonatankarp.reroll.kernel.PluginId

/** The rule system a plugin is written for, which a manifest writes as `system-id@^1`. */
class SystemRequirement(val system: PluginId, val range: CaretRange) {
    companion object {
        fun parse(text: String): SystemRequirement? {
            val system = PluginId.parse(text.substringBefore('@')) ?: return null
            val range = CaretRange.parse(text.substringAfter('@')) ?: return null
            return SystemRequirement(system, range)
        }
    }
}
