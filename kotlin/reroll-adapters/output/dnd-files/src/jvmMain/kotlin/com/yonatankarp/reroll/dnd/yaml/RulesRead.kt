package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins

/**
 * What D&D reads of a rules plugin and every plugin it requires, as a run of them would with no adventure played: the
 * content they hold, or why it cannot be read. A tool that writes content reads through it the ids there are to name
 * and each entry as the rules read it, what its file leaves out filled as they fill it.
 */
sealed interface RulesRead {
    /**
     * The [ids] of every entry that plays under its own id, ranked as D&D ranks its plugins and then by id, and each
     * [entry] found by its id, an id another entry replaces giving the one that replaces it.
     */
    class Read internal constructor(ids: List<ContentId>, private val library: Library<DndEntry>) : RulesRead {
        val ids: List<ContentId> = ids.toList()

        /** The entry [id] names, as the rules read it, or null when the plugins read hold none. */
        fun entry(id: ContentId): DndEntry? = library.entry(id)
    }

    /** The plugins to read cannot be chosen, for each of the [findings], never empty. */
    class Unchosen internal constructor(findings: List<Selection.Finding>) : RulesRead {
        val findings: List<Selection.Finding> = findings.toList()
    }

    /** The plugins chosen cannot be read, for each of the [issues], never empty, each in the order it was found. */
    class Refused internal constructor(issues: List<Issue>) : RulesRead {
        val issues: List<Issue> = issues.toList()
    }

    companion object {
        /**
         * What D&D reads of the rules [plugin] and all it requires, out of the plugins under the [roots] of [storage]:
         * the plugins chosen as a run of [plugin] chooses them, then what the scan found wrong with their folders,
         * then what reading their content finds.
         */
        fun of(storage: Folders, roots: List<String>, plugin: PluginId): RulesRead {
            val catalog = scanPlugins(storage, roots)
            val selected = when (val selection = Selection.of(catalog.installed, plugin, listOf(DndSystem.DEFINITION))) {
                is Selection.Refused -> return Unchosen(selection.findings)
                is Selection.Selected -> selection
            }
            val chosen = selected.order.map { it.id.value }.toSet()
            val scanned = catalog.findings.filter { it.plugin in chosen }.map { it.issue }
            return when (val content = readContent(storage, catalog, selected, DndFiles, DndFiles)) {
                is Content.Refused -> Refused(scanned + content.issues)
                is Content.Read ->
                    if (scanned.isNotEmpty()) Refused(scanned) else Read(content.entries.map { it.id }, content.library)
            }
        }
    }
}
