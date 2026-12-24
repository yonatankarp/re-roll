package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.selection.Selection.Finding
import com.yonatankarp.reroll.kernel.system.SDK_VERSION
import com.yonatankarp.reroll.yaml.plugin.Catalog

/**
 * Everything the game reports for a refused choice.
 *
 * What a refused choice of [catalog]'s plugins tells its author: what following the requirements met, then what the
 * scan found wrong with the plugins that load, then what the SDK and the rule system refuse. A plugin installed
 * twice is told by the scan, which knows where its first copy is.
 */
fun Selection.Refused.issues(catalog: Catalog): List<Issue> = issues(catalog, findings)

/** As above, telling only those of its [findings] given, in the same order. */
internal fun Selection.Refused.issues(catalog: Catalog, findings: List<Finding>): List<Issue> {
    val (followed, rest) = findings.partition { it.isMetFollowingRequirements }
    val loaded = order.map { it.id }
    return followed.flatMap { it.issues(catalog) } + catalog.issuesOf(loaded) + rest.flatMap { it.issues(catalog) }
}

/**
 * What the scan found wrong with the folders named for [plugins], in the order the scan met it: a later copy, or one
 * that could not be read, of a plugin that loads is told too.
 */
internal fun Catalog.issuesOf(plugins: List<PluginId>): List<Issue> {
    val named = plugins.map { it.value }.toSet()
    return findings.filter { it.plugin in named }.map { it.issue }
}

private val Finding.isMetFollowingRequirements: Boolean
    get() = when (this) {
        is Finding.Missing, is Finding.Cycle, is Finding.RequirementNotMet, is Finding.WorldNeedsSystemPlugin -> true
        is Finding.InstalledTwice, is Finding.SdkNotMet, is Finding.NoSystem, is Finding.SeveralSystems,
        is Finding.UnknownSystem, is Finding.SystemNotMet,
        -> false
    }

// A plugin the scan could not read is not missing: what the scan found wrong with its folder says why, each time it
// is required. A plugin installed twice tells nothing here, the scan telling it.
private fun Finding.issues(catalog: Catalog): List<Issue> = when (this) {
    is Finding.Missing -> catalog.issuesOf(listOf(missing))
        .ifEmpty { listOf(Issue(plugin.value, null, "missing plugin \"$missing\"")) }
    is Finding.Cycle -> listOf(Issue(plugin.value, null, "dependency cycle through \"$through\""))
    is Finding.RequirementNotMet -> listOf(Issue(plugin.value, null, "needs \"$required\" $range, found $found"))
    is Finding.WorldNeedsSystemPlugin ->
        listOf(Issue(plugin.value, null, "a world plugin can require only world plugins, not \"$required\""))
    is Finding.InstalledTwice -> emptyList()
    is Finding.SdkNotMet -> listOf(Issue(plugin.value, null, "needs SDK $range, found $SDK_VERSION"))
    is Finding.NoSystem -> listOf(Issue(plugin.value, null, "a run of world plugins only names no system"))
    is Finding.SeveralSystems ->
        listOf(Issue(plugin.value, null, "a run uses one system, found: ${systems.joinToString(", ")}"))
    is Finding.UnknownSystem -> listOf(Issue(plugin.value, null, "unknown system \"$system\""))
    is Finding.SystemNotMet -> listOf(Issue(plugin.value, null, "needs system $system $range, found $found"))
}
