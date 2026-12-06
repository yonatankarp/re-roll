package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.selection.id
import com.yonatankarp.reroll.kernel.selection.plugin
import com.yonatankarp.reroll.kernel.selection.system

/** An installed plugin as the oracle's `p` and `adventure` write one: its manifest, its entries, what else it names. */
internal class Pack(val manifest: PluginManifest, val entries: List<Card>, val named: List<ContentId>)

internal fun pack(
    id: String,
    vararg entries: Card,
    requires: List<String> = emptyList(),
    named: List<String> = emptyList(),
) = Pack(plugin(id, requires = requires.map { it to "^1" }), entries.toList(), named.map(::content))

/** A library as a test can compare it: the name of the entry that plays for each id asked about, or the findings. */
internal data class Seen(val plays: Map<String, String?>, val findings: List<Library.Finding>)

internal fun built(vararg plays: Pair<String, String?>) = Seen(plays.toMap(), emptyList())

internal fun refused(vararg findings: Library.Finding) = Seen(emptyMap(), findings.toList())

/** One row of the oracle: the plugins installed, the plugin asked for, and what TypeScript made of its content. */
internal class Case(val name: String, val installed: List<Pack>, val requested: String, val expected: Seen)

/** The run of [requested] out of [installed], which every row of the oracle can choose. */
internal fun selected(installed: List<Pack>, requested: String): Selection.Selected =
    when (val selection = Selection.of(installed.map { it.manifest }, id(requested), listOf(system("coins", "1.0.0")))) {
        is Selection.Selected -> selection
        is Selection.Refused -> error("No run of $requested: ${selection.findings}")
    }

/**
 * The library of [installed] for a run of [requested], with the entries and what is named as the packs have them.
 * A pack that declares nothing, or names nothing, is not listed, as a plugin with no such file has none to read.
 */
internal fun library(installed: List<Pack>, requested: String) = Library.of(
    selected(installed, requested),
    installed.filter { it.entries.isNotEmpty() }.associate { it.manifest.id to it.entries },
    installed.filter { it.named.isNotEmpty() }.associate { it.manifest.id to it.named },
)

/** What the library comes to for each of [cases], by its name, asked about the ids its row expects an answer for. */
internal fun made(cases: List<Case>) = cases.associate { case ->
    case.name to when (val result = library(case.installed, case.requested)) {
        is Library.Result.Built ->
            Seen(case.expected.plays.keys.associateWith { result.library.entry(content(it))?.name }, emptyList())
        is Library.Result.Refused -> Seen(emptyMap(), result.findings)
    }
}

internal fun expected(cases: List<Case>) = cases.associate { it.name to it.expected }
