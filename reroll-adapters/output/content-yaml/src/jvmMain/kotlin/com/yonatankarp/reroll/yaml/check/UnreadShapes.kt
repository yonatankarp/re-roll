package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Told
import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.content.notOwn
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.fileText
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.text

/** One plugin's own files, as the scan lists them under its [root], each of whose entries of a kind no rule reads is held to its shape. */
internal class UnreadFiles(val plugin: PluginId, val root: String, val files: List<String>)

/**
 * What is wrong with the entries of the [plugins]' folders of the [kinds] no rule reads: a file that cannot be read or
 * is no list, an entry its kind's shape refuses, one whose id is not of its plugin and its folder's kind, and an id
 * declared twice in one plugin. An entry that plays as another of its kind is held to its shape as that entry fills
 * what it leaves out, and one that plays as none is told.
 */
internal fun unreadShapesOf(storage: Folders, plugins: List<UnreadFiles>, kinds: Map<String, UnreadKind>): List<PackFinding> {
    val written = plugins.associateWith { plugin ->
        plugin.files.filter { it.substringBefore('/', "") in kinds && it.endsWith(".yaml") }.associateWith { file ->
            documentAt(storage, "${plugin.root}/$file")
        }
    }
    val byId = written.values.flatMap { it.values }.mapNotNull { (it as? Written.Read)?.yaml as? Yaml.Sequence }
        .flatMap { it.items }.mapNotNull { item -> item.mapping()?.let { map -> map["id"]?.text()?.let { it to map } } }
        .toMap()
    return written.flatMap { (plugin, files) ->
        val declared = mutableSetOf<String>()
        files.flatMap { (file, document) ->
            val path = "${plugin.root}/$file"
            val kind = kinds.getValue(file.substringBefore('/'))
            when (document) {
                is Written.Unreadable -> listOf(Told.Unreadable(plugin.plugin, path, document.reason).issue)
                is Written.Read -> when (val list = document.yaml) {
                    is Yaml.Sequence -> list.items.flatMapIndexed { place, item -> entryIssues(plugin.plugin, path, kind, place, item, byId, declared) }
                    // An empty file declares nothing.
                    Yaml.Nothing -> emptyList()
                    is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse -> listOf(Told.NotAList(plugin.plugin, path).issue)
                }
            }
        }
    }.map(PackFinding::Misshapen)
}

// What is wrong with the [place]th entry, [item], of the [plugin]'s file at [path], of the [kind], among the entries
// of every plugin [byId], each id the plugin has [declared] so far kept.
private fun entryIssues(
    plugin: PluginId,
    path: String,
    kind: UnreadKind,
    place: Int,
    item: Yaml,
    byId: Map<String, Yaml.Mapping>,
    declared: MutableSet<String>,
): List<Issue> {
    val map = item.mapping()
    val target = map?.get("playsAs")?.text()
    val filled = when {
        map == null || target == null -> item
        else -> byId[target]?.takeIf { it["id"]?.text()?.let(ContentId::parse)?.kind == kind.idPrefix }
            ?.let { played -> Yaml.Mapping(played.entries.filter { (key, _) -> key !in OWN && map[key] == null } + map.entries) }
            ?: return listOf(Told.PlaysAsUnknown(plugin, path, map["id"]?.text().orEmpty(), target).issue)
    }
    return when (val decoded = kind.entry(filled)) {
        is Decoded.Refused -> decoded.flaws.map { Told.Malformed(plugin, path, place, it).issue }
        is Decoded.Read -> {
            val id = map?.get("id")?.text()?.let(ContentId::parse)
            when {
                id == null -> emptyList()
                id.plugin != plugin || id.kind != kind.idPrefix -> listOf(Issue(plugin.value, path, notOwn(plugin, id, ContentKind(kind.idPrefix))))
                !declared.add("$id") -> listOf(Issue(plugin.value, path, "duplicate id \"$id\""))
                else -> emptyList()
            }
        }
    }
}

// What an entry that plays as another never takes from it.
private val OWN = setOf("id", "replaces", "library", "playsAs")

// A file's YAML, or why it cannot be read.
private sealed interface Written {
    class Read(val yaml: Yaml) : Written
    class Unreadable(val reason: String) : Written
}

private fun documentAt(storage: Folders, path: String): Written = when (val read = fileText(storage, path)) {
    FileText.Missing -> Written.Unreadable("no such file")
    is FileText.Failed -> Written.Unreadable(read.reason)
    is FileText.Read -> when (val document = YamlDocument.of(read.text)) {
        is YamlDocument.Read -> Written.Read(document.yaml)
        is YamlDocument.Unreadable -> Written.Unreadable(document.reason)
    }
}

/** The ids the entries of the [plugins]' folders of the [kinds] no rule reads declare, by plugin, as written. */
internal fun unreadIdsOf(storage: Folders, plugins: List<UnreadFiles>, kinds: Map<String, UnreadKind>): Map<PluginId, Set<String>> =
    plugins.associate { plugin ->
        plugin.plugin to plugin.files.filter { it.substringBefore('/', "") in kinds && it.endsWith(".yaml") }.flatMap { file ->
            when (val document = documentAt(storage, "${plugin.root}/$file")) {
                is Written.Read -> (document.yaml as? Yaml.Sequence)?.items.orEmpty().mapNotNull { it.mapping()?.get("id")?.text() }
                is Written.Unreadable -> emptyList()
            }
        }.toSet()
    }
