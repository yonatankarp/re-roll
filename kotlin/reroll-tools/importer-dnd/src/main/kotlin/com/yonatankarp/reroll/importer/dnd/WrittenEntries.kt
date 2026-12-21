package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.scanPlugins

/**
 * Each entry of the rules [plugin] and all it requires, out of the plugins under the [roots] of [storage], as its file
 * writes it, by its id: every item D&D's reader reads, one that plays as another filled from it. The plugins are
 * chosen as the rules' read chooses them, a world plugin required left out.
 */
// shortcut: the rules' read keeps no entry as its file writes it, so the content is read a second time to keep each
// one; once it hands an entry as written, read the spells from it.
internal fun writtenEntries(storage: Folders, roots: List<String>, plugin: PluginId): Map<ContentId, Yaml.Mapping> {
    val catalog = scanPlugins(storage, roots)
    val worlds = shelf(storage, roots).filter { it.kind == WORLD }.map { it.id }.toSet()
    val installed = catalog.installed.map { manifest ->
        PluginManifest(manifest.id, manifest.version, manifest.sdk, manifest.system, manifest.requires.filter { it.plugin.value !in worlds })
    }
    val selected = Selection.of(installed, plugin, listOf(DndSystem.DEFINITION)) as? Selection.Selected ?: return emptyMap()
    val keeping = Keeping()
    val _ = readContent(storage, catalog, selected, keeping, DndFiles)
    return keeping.entries
}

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
