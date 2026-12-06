package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.extensionOf
import com.yonatankarp.reroll.yaml.plugin.fileText
import java.nio.file.Path

private const val YAML = ".yaml"

// An adventure's pictures, and the clips that read its scenes aloud, are not content.
private val NOT_CONTENT_OF_AN_ADVENTURE = setOf("assets", "narration")

/**
 * The content of the run [selected], chosen from [catalog]'s plugins: the entries in the files of each plugin's
 * content folders in [storage], read through [files] and put together by the library. Plugins are read in the order
 * they load, each one's files in the order the scan listed them, and each file's items in the order written. A file
 * in a plugin's own folder is no content: its manifest, or an adventure's story.
 */
fun <T : ContentEntry> readContent(
    storage: Path,
    catalog: Catalog,
    selected: Selection.Selected,
    files: SystemFiles<T>,
): Content<T> {
    val told = selected.order.flatMap { manifest ->
        val plugin = requireNotNull(catalog.plugin(manifest.id)) { "The plugin ${manifest.id} is not in the catalog" }
        told(storage, plugin, selected.system, files)
    }
    val declared = told.mapNotNull { each ->
        when (each) {
            is Told.Handed -> each
            is Told.Found -> null
        }
    }.groupBy({ it.plugin }, { it.entry })
    return when (val library = Library.of(selected, declared, emptyMap())) {
        is Library.Result.Built -> {
            val issues = issuesOf(told, emptyList())
            if (issues.isEmpty()) Content.Read(library.library) else Content.Refused(issues)
        }
        is Library.Result.Refused -> Content.Refused(issuesOf(told, library.findings))
    }
}

// What the files of [plugin]'s content folders give, file by file and item by item.
private fun <T : ContentEntry> told(
    storage: Path,
    plugin: Catalog.Plugin,
    system: SystemDefinition,
    files: SystemFiles<T>,
): List<Told<T>> = plugin.files.flatMap { file ->
    val folder = file.substringBefore('/', missingDelimiterValue = "")
    val path = "${plugin.root}/$file"
    val kind = system.contentKinds[folder]
    when {
        folder.isEmpty() -> emptyList()
        plugin.folder == KindFolder.Adventures && folder in NOT_CONTENT_OF_AN_ADVENTURE -> emptyList()
        kind == null -> listOf(Told.UnknownFolder(plugin.manifest.id, path, folder, system.id))
        extensionOf(file) != YAML -> listOf(Told.NotYaml(plugin.manifest.id, path))
        else -> items(storage, plugin, path, folder, kind, files)
    }
}

// The entries of one content file, or why it has none.
private fun <T : ContentEntry> items(
    storage: Path,
    plugin: Catalog.Plugin,
    path: String,
    folder: String,
    kind: ContentKind,
    files: SystemFiles<T>,
): List<Told<T>> {
    val id = plugin.manifest.id
    val text = when (val read = fileText(storage, path)) {
        // A symlink that leads nowhere: the scan has told it.
        FileText.Missing -> return emptyList()
        is FileText.Failed -> return listOf(Told.Unreadable(id, path, read.reason))
        is FileText.Read -> read.text
    }
    val yaml = when (val document = YamlDocument.of(text)) {
        is YamlDocument.Read -> document.yaml
        is YamlDocument.Unreadable -> return listOf(Told.Unreadable(id, path, document.reason))
    }
    val items = when (yaml) {
        is Yaml.Sequence -> yaml.items
        is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            return listOf(Told.NotAList(id, path))
    }
    return items.flatMapIndexed { place, item ->
        when (val decoded = files.entry(folder, item)) {
            is SystemFiles.Decoded.Refused -> decoded.flaws.map { Told.Malformed(id, path, place, it) }
            is SystemFiles.Decoded.Entry -> listOf(
                if (decoded.entry.id.kind != kind.idPrefix) Told.KindNotFolder(id, path, decoded.entry.id, kind)
                else Told.Handed(id, decoded.entry, path, kind),
            )
        }
    }
}
