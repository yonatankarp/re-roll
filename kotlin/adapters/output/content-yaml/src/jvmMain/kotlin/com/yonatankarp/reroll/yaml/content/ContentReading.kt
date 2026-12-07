package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFile
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.adventure.StoryRead
import com.yonatankarp.reroll.yaml.adventure.readAdventure
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.extensionOf
import com.yonatankarp.reroll.yaml.plugin.fileText
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import java.nio.file.Path

private const val YAML = ".yaml"
private const val MANIFEST = "plugin.yaml"

// An adventure's pictures, and the clips that read its scenes aloud, are not content.
private val NOT_CONTENT_OF_AN_ADVENTURE = setOf("assets", "narration")

/**
 * The content of the run [selected], chosen from [catalog]'s plugins, in [storage]: the entries in the files of each
 * plugin's content folders, read through [files] and put together by the library, and each adventure plugin's
 * adventure, from the story files in its own folder, its rule system's parts read through [story]. Plugins are read
 * in the order they load, each one's files in the order the scan listed them, and each file's items in the order
 * written; an adventure is put together once its plugin's files are read, and the content it names is held to what
 * its plugin may name. An item that plays as another entry is read last, once every plugin is, as a [Twin].
 */
fun <T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> readContent(
    storage: Path,
    catalog: Catalog,
    selected: Selection.Selected,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
): Content<T, E, P, C, N> {
    val told = mutableListOf<Told<T>>()
    val twins = mutableListOf<Twin>()
    val named = linkedMapOf<PluginId, List<ContentId>>()
    val adventures = linkedMapOf<PluginId, Adventure<E, P, C, N>>()
    for (manifest in selected.order) {
        val plugin = requireNotNull(catalog.plugin(manifest.id)) { "The plugin ${manifest.id} is not in the catalog" }
        val documents = linkedMapOf<StoryFile, Yaml?>()
        for (file in plugin.files) told += told(storage, plugin, file, selected.system, files, documents, twins)
        if (plugin.folder != KindFolder.Adventures) continue
        val read = readAdventure(documents, plugin.files.toSet(), selected.system, story)
        named[manifest.id] = read.references
        when (read) {
            is StoryRead.Built -> adventures[manifest.id] = read.adventure
            is StoryRead.Refused ->
                told += read.findings.map { Told.InStory(manifest.id, "${plugin.root}/${it.file.fileName}", it) }
        }
    }
    told += twinsRead(twins, told, selected, files)
    val declared = told.mapNotNull { each ->
        when (each) {
            is Told.Handed -> each
            is Told.Found -> null
        }
    }.groupBy({ it.plugin }, { it.entry })
    return when (val library = Library.of(selected, declared, named)) {
        is Library.Result.Built -> {
            val issues = issuesOf(told, emptyList())
            if (issues.isEmpty()) Content.Read(library.library, adventures) else Content.Refused(issues)
        }
        is Library.Result.Refused -> Content.Refused(issuesOf(told, library.findings))
    }
}

// What one file of [plugin] gives: its entries, or what is wrong with it. A story file of an adventure is read into
// [documents], null where it cannot be read, and an item that plays as another entry into [twins].
private fun <T : ContentEntry> told(
    storage: Path,
    plugin: Catalog.Plugin,
    file: String,
    system: SystemDefinition,
    files: SystemFiles<T>,
    documents: MutableMap<StoryFile, Yaml?>,
    twins: MutableList<Twin>,
): List<Told<T>> {
    val folder = file.substringBefore('/', missingDelimiterValue = "")
    val path = "${plugin.root}/$file"
    val id = plugin.manifest.id
    val kind = system.contentKinds[folder]
    val adventure = plugin.folder == KindFolder.Adventures
    return when {
        folder.isEmpty() -> {
            if (file == MANIFEST || extensionOf(file) != YAML) return emptyList()
            val story = StoryFile.named(file)?.takeIf { adventure } ?: return listOf(Told.UnknownFile(id, path))
            val found = mutableListOf<Told.Found>()
            documents[story] = yamlOf(storage, path, id, found)
            found
        }
        adventure && folder in NOT_CONTENT_OF_AN_ADVENTURE -> emptyList()
        kind == null -> listOf(Told.UnknownFolder(id, path, folder, system.id))
        extensionOf(file) != YAML -> listOf(Told.NotYaml(id, path))
        else -> items(storage, plugin, path, folder, kind, files, twins)
    }
}

// The YAML of the file at [path], or null when there is none: a symlink that leads nowhere, which the scan has told,
// or a file that cannot be read, which is [found].
private fun yamlOf(storage: Path, path: String, plugin: PluginId, found: MutableList<Told.Found>): Yaml? {
    val text = when (val read = fileText(storage, path)) {
        FileText.Missing -> return null
        is FileText.Failed -> return null.also { found += Told.Unreadable(plugin, path, read.reason) }
        is FileText.Read -> read.text
    }
    return when (val document = YamlDocument.of(text)) {
        is YamlDocument.Read -> document.yaml
        is YamlDocument.Unreadable -> null.also { found += Told.Unreadable(plugin, path, document.reason) }
    }
}

// The entries of one content file, or why it has none; an item that plays as another, written as text, is put in
// [twins] to be read last.
private fun <T : ContentEntry> items(
    storage: Path,
    plugin: Catalog.Plugin,
    path: String,
    folder: String,
    kind: ContentKind,
    files: SystemFiles<T>,
    twins: MutableList<Twin>,
): List<Told<T>> {
    val id = plugin.manifest.id
    val found = mutableListOf<Told.Found>()
    val yaml = yamlOf(storage, path, id, found) ?: return found
    val items = yaml.sequence() ?: return listOf(Told.NotAList(id, path))
    return items.flatMapIndexed { place, item ->
        val written = item.mapping()
        val playsAs = written?.get("playsAs")?.text()
        if (written != null && playsAs != null) {
            twins += Twin(id, path, folder, kind, place, written, playsAs)
            emptyList()
        } else {
            toldOf(files, id, path, folder, kind, place, item)
        }
    }
}
