package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.library.Library.Finding
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Everything that keeps a run's content from being read, as its author is told it: what reading the plugins' files
 * gave, in [told]'s order, with each entry the library would not declare told where it was read; then the rest of
 * what the library [found], in its order, each in the file of the entry it names, or in none.
 */
internal fun issuesOf(told: List<Told<ContentEntry>>, found: List<Finding>): List<Issue> {
    val handed = told.mapNotNull { each ->
        when (each) {
            is Told.Handed -> each
            is Told.Found -> null
        }
    }

    fun declarations(plugin: PluginId, id: ContentId) = handed.filter { it.plugin == plugin && it.entry.id == id }

    // An entry the library reads is the first its own plugin declares under that id.
    fun fileOf(id: ContentId): String = declarations(id.plugin, id).first().file

    // The library finds each declaration of an id it does not read in turn, so the k-th time it finds one is of the
    // k-th declaration of that id in that plugin past the [read] it does read.
    val times = mutableMapOf<Finding, Int>()
    fun declaration(finding: Finding, plugin: PluginId, id: ContentId, read: Int): Told.Handed<ContentEntry> {
        val time = times.getOrElse(finding) { 0 }
        times[finding] = time + 1
        return declarations(plugin, id)[read + time]
    }

    val atDeclaration = mutableMapOf<Told.Handed<ContentEntry>, Issue>()
    val after = mutableListOf<Issue>()
    for (finding in found) {
        when (finding) {
            is Finding.NotOwn -> declaration(finding, finding.plugin, finding.entry, read = 0).let {
                atDeclaration[it] = Issue(finding.plugin.value, it.file, notOwn(finding.plugin, finding.entry, it.kind))
            }
            is Finding.DeclaredTwice -> declaration(finding, finding.plugin, finding.entry, read = 1).let {
                atDeclaration[it] = Issue(finding.plugin.value, it.file, "duplicate id \"${finding.entry}\"")
            }
            is Finding.ReplacesUnknown -> after += Issue(
                finding.plugin.value,
                fileOf(finding.entry),
                "${finding.entry}: replaces unknown entry \"${finding.replaced}\"",
            )
            is Finding.ReplacesUnrequired -> after += Issue(
                finding.plugin.value,
                fileOf(finding.entry),
                "${finding.entry}: replaces \"${finding.replaced}\" without requiring its plugin",
            )
            is Finding.ReplacesAnotherKind -> after += Issue(
                finding.plugin.value,
                fileOf(finding.entry),
                "${finding.entry}: replaces a different kind",
            )
            is Finding.AlreadyReplaced -> after += Issue(
                finding.plugin.value,
                fileOf(finding.entry),
                "${finding.entry}: \"${finding.replaced}\" is already replaced by \"${finding.by}\"",
            )
            is Finding.ReplacementCycle -> after += Issue(
                finding.plugin.value,
                finding.from?.let(::fileOf),
                "replacement cycle through \"${finding.through}\"",
            )
            is Finding.UnknownReference -> after += Issue(
                finding.plugin.value,
                finding.from?.let(::fileOf),
                "unknown reference \"${finding.reference}\"",
            )
            is Finding.ReferenceUnrequired -> after += Issue(
                finding.plugin.value,
                finding.from?.let(::fileOf),
                "reference \"${finding.reference}\" needs its plugin in requires",
            )
        }
    }
    return told.mapNotNull { each ->
        when (each) {
            is Told.Found -> each.issue
            is Told.Handed -> atDeclaration[each]
        }
    } + after
}
