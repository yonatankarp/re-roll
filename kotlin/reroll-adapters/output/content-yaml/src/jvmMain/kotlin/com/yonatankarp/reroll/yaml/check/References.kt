package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt

/**
 * Where the entries of a content [folder] the rule system does not read yet name other entries: the ids under the
 * keys of [path], one after another, each list along the way read item by item, as a sidekick class's
 * `levels` then `features`.
 */
class UnreadReference(val folder: String, path: List<String>) {
    val path: List<String> = path.toList()
}

/**
 * Each id that one of the [plugin]'s own entries in a folder of [references] names and its run's [content] does not
 * hold, told at the entry's file.
 */
internal fun referencesOf(
    storage: Folders,
    plugin: Catalog.Plugin,
    content: Content.Read<*, *, *, *, *>,
    references: List<UnreadReference>,
): List<PackFinding> {
    val id = plugin.manifest.id
    return references.flatMap { reference ->
        plugin.files.filter { it.substringBefore('/', "") == reference.folder && it.endsWith(".yaml") }.flatMap { file ->
            yamlAt(storage, "${plugin.root}/$file")?.sequence().orEmpty()
                .filter { it.mapping()?.get("id")?.text()?.startsWith("$id:") == true }
                .flatMap { entry -> idsAt(entry, reference.path) }
                .filter { named -> ContentId.parse(named)?.let { content.library.entry(it) } == null }
                .map { PackFinding.UnknownReference(id, "${plugin.root}/$file", it) }
        }
    }
}

// The texts under the keys of [path] in [value], each list on the way read item by item.
private fun idsAt(value: Yaml, path: List<String>): List<String> {
    val items = value.sequence() ?: listOf(value)
    if (path.isEmpty()) return items.mapNotNull { it.text() }
    return items.flatMap { item -> item.mapping()?.get(path.first())?.let { idsAt(it, path.drop(1)) }.orEmpty() }
}
