package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.plugin.SystemRequirement
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

internal fun id(text: String) = PluginId.of(text)

internal fun range(text: String) = CaretRange.of(text)

internal fun version(text: String) = requireNotNull(Version.parse(text)) { "Not a version: $text" }

/** A plugin's manifest as the oracle's `p` writes one: version 1.0.0 for SDK ^1 and the system coins@^1 unless said. */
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
)

/** A rule system of which only the id and the version matter here. */
internal fun system(id: String, version: String) =
    SystemDefinition(id(id), version(version), range("^1"), Outcomes(listOf(Outcomes.Key("hit"))), emptyMap())

/** A selection as a test can compare it: the plugins in the order they load and the system, or the findings. */
internal data class Seen(val order: List<String>, val system: String?, val findings: List<Selection.Finding>)

internal fun selected(order: List<String>, system: String) = Seen(order, system, emptyList())

internal fun refused(vararg findings: Selection.Finding) = Seen(emptyList(), null, findings.toList())

internal fun seen(selection: Selection) = when (selection) {
    is Selection.Selected -> Seen(
        selection.order.map { it.id.value },
        "${selection.system.id} ${selection.system.version}",
        emptyList(),
    )
    is Selection.Refused -> Seen(emptyList(), null, selection.findings)
}

/** One row of the oracle: the plugins and systems installed, the plugin asked for, and what TypeScript made of it. */
internal class Case(
    val name: String,
    val installed: List<PluginManifest>,
    val requested: String,
    val systems: List<SystemDefinition>,
    val expected: Seen,
)

/** What choosing comes to for each of [cases], by its name. */
internal fun chosen(cases: List<Case>) = cases.associate { case ->
    case.name to seen(Selection.of(case.installed, id(case.requested), case.systems))
}

internal fun expected(cases: List<Case>) = cases.associate { it.name to it.expected }
