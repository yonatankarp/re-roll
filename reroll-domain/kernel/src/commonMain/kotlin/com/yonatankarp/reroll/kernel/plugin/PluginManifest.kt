package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/**
 * What a plugin says of itself: which version it is, whether it may be passed on, the SDK and the rule system it
 * was written for, and the plugins that must load before it, as written. A world plugin, whose lore no rule system
 * reads, names no [system]. One may be named twice, and nothing here stops a plugin naming
 * itself: choosing a run's plugins is what finds that.
 */
class PluginManifest(
    val id: PluginId,
    val version: Version,
    val sdk: CaretRange,
    val system: SystemRequirement?,
    requires: List<Requirement>,
    val distribution: Distribution,
) {
    val requires: List<Requirement> = requires.toList()

    /** Another plugin this one needs, in a version [range] accepts. */
    class Requirement(val plugin: PluginId, val range: CaretRange)
}
