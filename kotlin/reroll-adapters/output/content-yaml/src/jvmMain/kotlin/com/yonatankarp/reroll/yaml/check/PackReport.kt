package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * What checking the plugins under the roots of a storage found: the plugins [checked], by id, those of them whose
 * content was not read since they need a world plugin ([unread]), in the same order, and the [findings].
 */
class PackReport(checked: List<PluginId>, unread: List<PluginId>, findings: List<PackFinding>) {
    val checked: List<PluginId> = checked.toList()
    val unread: List<PluginId> = unread.toList()
    val findings: List<PackFinding> = findings.toList()
}
