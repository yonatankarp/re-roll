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
 * Each id that one of the [plugin]'s own entries in a folder of [references] names and neither its run's [content]
 * nor the entries of kinds no rule reads its run's plugins declare ([unread]) hold, told at the entry's file.
 */
internal fun referencesOf(
    storage: Folders,
    plugin: Catalog.Plugin,
    content: Content.Read<*, *, *, *, *>,
    unread: Set<String>,
    references: List<UnreadReference>,
): List<PackFinding> {
    val id = plugin.manifest.id
    return references.flatMap { reference ->
        plugin.files.filter { it.substringBefore('/', "") == reference.folder && it.endsWith(".yaml") }.flatMap { file ->
            yamlAt(storage, "${plugin.root}/$file")?.sequence().orEmpty()
                .filter { it.mapping()?.get("id")?.text()?.startsWith("$id:") == true }
                .flatMap { entry -> idsAt(entry, reference.path) }
                .filter { named -> named !in unread && ContentId.parse(named)?.let { content.library.entry(it) } == null }
                .map { PackFinding.UnknownReference(id, "${plugin.root}/$file", it) }
        }
    }
}

/**
 * Of a [plugin] its manifest says ships with the game, each content id one of its own entries in a folder of [kinds]
 * names anywhere, read by the rule system or not, that its run's [content] does not hold, told at the entry's file: a
 * shipped plugin plays without the books, so it names only what its run brings.
 */
internal fun shippedReferencesOf(
    storage: Folders,
    plugin: Catalog.Plugin,
    content: Content.Read<*, *, *, *, *>,
    kinds: Set<String>,
): List<PackFinding> {
    val id = plugin.manifest.id
    if (yamlAt(storage, "${plugin.root}/plugin.yaml")?.mapping()?.get("distribution")?.text() != SHIPPED) return emptyList()
    return plugin.files.filter { it.substringBefore('/', "") in kinds && it.endsWith(".yaml") }.flatMap { file ->
        yamlAt(storage, "${plugin.root}/$file")?.sequence().orEmpty()
            .mapNotNull { item -> item.mapping()?.takeIf { it["id"]?.text()?.startsWith("$id:") == true } }
            .flatMap { entry -> entry.entries.filter { (key, _) -> key != "id" }.flatMap { (_, value) -> textsIn(value) } }
            .filter { named -> ContentId.parse(named)?.let { content.library.entry(it) == null } == true }
            .distinct()
            .map { PackFinding.UnknownReference(id, "${plugin.root}/$file", it) }
    }
}

/** What a manifest's `distribution` says of a plugin that ships with the game. */
private const val SHIPPED = "shipped"

// Every text anywhere in [value], each list and map read through.
private fun textsIn(value: Yaml): List<String> =
    value.text()?.let(::listOf)
        ?: value.sequence()?.flatMap(::textsIn)
        ?: value.mapping()?.entries?.flatMap { (_, item) -> textsIn(item) }
        ?: emptyList()

// The texts under the keys of [path] in [value], each list on the way read item by item.
private fun idsAt(value: Yaml, path: List<String>): List<String> {
    val items = value.sequence() ?: listOf(value)
    if (path.isEmpty()) return items.mapNotNull { it.text() }
    return items.flatMap { item -> item.mapping()?.get(path.first())?.let { idsAt(it, path.drop(1)) }.orEmpty() }
}
