package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.dnd.yaml.UNPLAYED_FOLDERS
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.scanPlugins

/** The entries of a rules plugin as their files write them, or why they cannot be read. */
internal sealed interface Written {
    /** Each entry by its id, as its file writes it. */
    class Read(val entries: Map<ContentId, Yaml.Mapping>) : Written

    /** Why the entries cannot be read, never empty. */
    class Refused(val issues: List<Issue>) : Written
}

/**
 * Each entry of the rules [plugin] and all it requires, out of the plugins under the [roots] of [storage], as its file
 * writes it, by its id: every item D&D's reader reads, one that plays as another filled from it. The plugins are
 * chosen as the rules' read chooses them, a world plugin required left out. Refused where the plugins cannot be
 * chosen or read, or where a spell of the rules' [ids] has no entry as written, so no spell is lost unseen.
 */
// shortcut: the rules' read keeps no entry as its file writes it, so the content is read a second time to keep each
// one; once it hands an entry as written, read the spells from it.
internal fun writtenEntries(storage: Folders, roots: List<String>, plugin: PluginId, ids: List<ContentId>): Written {
    val catalog = scanPlugins(storage, roots)
    val worlds = shelf(storage, roots).filter { it.kind == WORLD }.map { it.id }.toSet()
    val installed = catalog.installed.map { manifest ->
        PluginManifest(manifest.id, manifest.version, manifest.sdk, manifest.system, manifest.requires.filter { it.plugin.value !in worlds }, manifest.distribution)
    }
    val selected = when (val selection = Selection.of(installed, plugin, listOf(DndSystem.DEFINITION))) {
        is Selection.Refused -> return Written.Refused(selection.findings.map { Issue(plugin.value, null, "$it") })
        is Selection.Selected -> selection
    }
    val keeping = Keeping()
    // The rules' read declares D&D's folders of kinds not played, which D&D's definition does not, and its definition
    // is private to dnd-files: those folders are the only refusals this read expects.
    val issues = (readContent(storage, catalog, selected, keeping, DndFiles) as? Content.Refused)?.issues.orEmpty()
        .filterNot { it.message in UNPLAYED }
    val unwritten = ids.filter { it.kind == SPELL && it !in keeping.entries }.map { Issue(it.plugin.value, null, "no entry as its file writes it for $it") }
    return if (issues.isEmpty() && unwritten.isEmpty()) Written.Read(keeping.entries) else Written.Refused(issues + unwritten)
}

// What the content reader says of a folder of a kind not played.
private val UNPLAYED = UNPLAYED_FOLDERS.map { "unknown content folder \"$it\" for system ${DndSystem.DEFINITION.id}" }.toSet()

private const val SPELL = "spell"

// D&D's reader, keeping each entry it reads as written.
private class Keeping : SystemFiles<DndEntry> by DndFiles {
    val entries = mutableMapOf<ContentId, Yaml.Mapping>()

    override fun entry(folder: String, item: Yaml): Decoded<DndEntry> {
        val written = item as? Yaml.Mapping
        val id = (written?.get("id") as? Yaml.Text)?.text?.let(ContentId::parse)
        if (id != null) entries[id] = written
        return DndFiles.entry(folder, item)
    }
}

private const val WORLD = "world"
