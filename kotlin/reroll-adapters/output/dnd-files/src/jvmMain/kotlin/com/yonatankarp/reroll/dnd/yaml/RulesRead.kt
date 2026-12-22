package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SDK_VERSION
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import com.yonatankarp.reroll.yaml.run.issues
import java.util.IdentityHashMap

/**
 * What D&D reads of a rules plugin and every plugin it requires, as a run of them would with no adventure played: the
 * content they hold, or why it cannot be read. A tool that writes content reads through it the ids there are to name
 * and each entry as the rules read it, what its file leaves out filled as they fill it.
 */
sealed interface RulesRead {
    /**
     * The [ids] of every entry that plays under its own id, ranked as D&D ranks its plugins and then by id, and each
     * [entry] found by its id, an id another entry replaces giving the one that replaces it, and that entry as its
     * file writes it, [written].
     */
    class Read internal constructor(
        ids: List<ContentId>,
        private val library: Library<DndEntry>,
        private val writings: Map<DndEntry, Yaml.Mapping>,
    ) : RulesRead {
        val ids: List<ContentId> = ids.toList()

        /** The entry [id] names, as the rules read it, or null when the plugins read hold none. */
        fun entry(id: ContentId): DndEntry? = library.entry(id)

        /**
         * The entry [id] names, the one [entry] gives, as its file writes it, nothing filled; an entry that plays as
         * another is written filled from that entry, and a version of an item as the rules make it. Null when the
         * plugins read hold none.
         */
        fun written(id: ContentId): Yaml.Mapping? = entry(id)?.let(writings::get)
    }

    /**
     * The plugins to read cannot be chosen, for each of the [findings], never empty; [issues] are everything the game
     * reports for that choice, as it words them, what the scan found wrong with the plugins that load among them.
     */
    class Unchosen internal constructor(findings: List<Selection.Finding>, issues: List<Issue>) : RulesRead {
        val findings: List<Selection.Finding> = findings.toList()
        val issues: List<Issue> = issues.toList()
    }

    /** The plugins chosen cannot be read, for each of the [issues], never empty, each in the order it was found. */
    class Refused internal constructor(issues: List<Issue>) : RulesRead {
        val issues: List<Issue> = issues.toList()
    }

    companion object {
        /**
         * What D&D reads of the rules [plugin] and all it requires, out of the plugins under the [roots] of [storage]:
         * the plugins chosen as a run of [plugin] chooses them, then what the scan found wrong with their folders,
         * then what reading their content finds. An entry of a folder of [UNPLAYED_FOLDERS], which a run refuses, is
         * read here by its id, as one of a kind not played. A world plugin required is left out, its lore unread.
         */
        fun of(storage: Folders, roots: List<String>, plugin: PluginId): RulesRead {
            val catalog = scanPlugins(storage, roots)
            // World plugins' lore is read by no rule system, so a plugin is read as if it did not require one.
            val worlds = shelf(storage, roots).filter { it.kind == WORLD }.map { it.id }.toSet()
            val installed = catalog.installed.map { manifest ->
                PluginManifest(manifest.id, manifest.version, manifest.sdk, manifest.system, manifest.requires.filter { it.plugin.value !in worlds }, manifest.distribution)
            }
            val selected = when (val selection = Selection.of(installed, plugin, listOf(READ))) {
                is Selection.Refused -> return Unchosen(selection.findings, selection.issues(catalog))
                is Selection.Selected -> selection
            }
            val chosen = selected.order.map { it.id.value }.toSet()
            val scanned = catalog.findings.filter { it.plugin in chosen }.map { it.issue }
            val files = Writing()
            return when (val content = readContent(storage, catalog, selected, files, DndFiles)) {
                is Content.Refused -> Refused(scanned + content.issues)
                is Content.Read ->
                    if (scanned.isNotEmpty()) Refused(scanned)
                    else Read(content.entries.map { it.id }, content.library, files.writings)
            }
        }
    }
}

/** The kind a world plugin's manifest names. */
private const val WORLD = "world"

// D&D's definition, its folders of kinds not played declared too, so their entries are kept by id. The SDK a
// definition plays is not one of its properties, so it is the SDK's own major version, as D&D's is.
private val READ = DndSystem.DEFINITION.let { dnd ->
    SystemDefinition(
        dnd.id, dnd.version, CaretRange.of("^${SDK_VERSION.major}"), dnd.outcomes,
        dnd.contentKinds + UNPLAYED_KINDS.mapValues { (_, kind) -> ContentKind(kind) },
    )
}

// D&D's files, keeping each entry they read with the map it was read from; a twin's reaches them already filled.
private class Writing : SystemFiles<DndEntry> by DndFiles {
    // By identity: the library hands back the very entries read, and two may be equal.
    val writings = IdentityHashMap<DndEntry, Yaml.Mapping>()

    override fun entry(folder: String, item: Yaml): Decoded<DndEntry> = DndFiles.entry(folder, item).also { read ->
        val written = item as? Yaml.Mapping
        if (read is Decoded.Read && written != null) writings[read.value] = written
    }
}
