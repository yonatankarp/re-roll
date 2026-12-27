package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.plugin.Distribution
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.plugin.SystemRequirement
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

internal fun id(text: String) = PluginId.of(text)

internal fun range(text: String) = CaretRange.of(text)

internal fun version(text: String) = Version.of(text)

/** A plugin's manifest: version 1.0.0, written for SDK ^1 and the rule system coins@^1, unless said. */
internal fun plugin(
    id: String,
    version: String = "1.0.0",
    sdk: String = "^1",
    system: String = "coins@^1",
    requires: List<Pair<String, String>> = emptyList(),
) = PluginManifest(
    id(id),
    version(version),
    range(sdk),
    requireNotNull(SystemRequirement.parse(system)) { "Not a system requirement: $system" },
    requires.map { (plugin, range) -> PluginManifest.Requirement(id(plugin), range(range)) },
    distribution = Distribution.Shipped,
)

/** A world plugin's manifest, which names no rule system: version 1.0.0, written for SDK ^1, unless said. */
internal fun world(
    id: String,
    version: String = "1.0.0",
    sdk: String = "^1",
    requires: List<Pair<String, String>> = emptyList(),
) = PluginManifest(
    id(id),
    version(version),
    range(sdk),
    null,
    requires.map { (plugin, range) -> PluginManifest.Requirement(id(plugin), range(range)) },
    distribution = Distribution.Private,
)

/** A rule system of which only the id and the version matter here. */
internal fun system(id: String, version: String) =
    SystemDefinition(id(id), version(version), range("^1"), Outcomes(listOf(Outcomes.Key("hit"))), emptyMap())

/** Requirements of version 1 of each of [ids], as most manifests write them. */
internal fun version1Of(vararg ids: String) = ids.map { it to "^1" }

/** The run of [requested] out of the plugins [installed], with the rule system coins 1.0.0 installed unless said. */
internal fun runOf(
    requested: String,
    installed: List<PluginManifest>,
    systems: List<SystemDefinition> = listOf(system("coins", "1.0.0")),
) = Selection.of(installed, id(requested), systems)

/** The ids of the plugins of a run that was chosen, in the order they load. */
internal fun Selection.loaded(): List<String> = when (this) {
    is Selection.Selected -> order.map { it.id.value }
    is Selection.Refused -> error("No run: $findings")
}

/** The rule system of a run that was chosen, as its id and version. */
internal fun Selection.ruleSystem(): String = when (this) {
    is Selection.Selected -> "${system.id} ${system.version}"
    is Selection.Refused -> error("No run: $findings")
}

/** What kept the run from being chosen, or nothing when it was. */
internal fun Selection.findings(): List<Selection.Finding> = when (this) {
    is Selection.Selected -> emptyList()
    is Selection.Refused -> findings
}
