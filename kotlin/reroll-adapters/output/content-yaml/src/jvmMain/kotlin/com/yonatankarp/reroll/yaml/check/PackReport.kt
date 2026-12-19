package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.library.CoverageReport
import com.yonatankarp.reroll.yaml.library.ManifestReport

/**
 * What checking the plugins under the roots of a storage found: the plugins [checked], by id, those of them whose
 * content was not read since they need a world plugin ([unread]), in the same order, the [findings], the books'
 * library [coverage], and their [manifests] read, or null when there is no library.
 */
class PackReport(
    checked: List<PluginId>,
    unread: List<PluginId>,
    findings: List<PackFinding>,
    val coverage: CoverageReport,
    val manifests: ManifestReport?,
) {
    val checked: List<PluginId> = checked.toList()
    val unread: List<PluginId> = unread.toList()
    val findings: List<PackFinding> = findings.toList()
}
