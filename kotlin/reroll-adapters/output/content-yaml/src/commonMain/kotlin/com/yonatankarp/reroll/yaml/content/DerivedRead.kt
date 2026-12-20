package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The entries [files] makes for what the entries [told] hands over, and the [named] content of each adventure, name and
 * no plugin declares, each read once, in the order first named: read through [files] as one of the folder of its kind
 * among [kinds], in the file of the declared entry it is made from, at that entry's place ([placeOf]). An id the system
 * makes nothing of is left for the library to find unknown. The entries it is made from are those each plugin declares
 * under its own ids, the first of each, as the one replacing it plays, and ranked by [precedence], then by id.
 */
internal fun <T : ContentEntry> derivedRead(
    told: List<Told<T>>,
    named: Map<PluginId, List<ContentId>>,
    precedence: Precedence,
    kinds: Map<String, ContentKind>,
    files: SystemFiles<T>,
    placeOf: (ContentId) -> Int?,
): List<Told<T>> {
    val declared = linkedMapOf<ContentId, Told.Handed<T>>()
    for (each in told) {
        if (each is Told.Handed && each.entry.id.plugin == each.plugin) declared.putIfAbsent(each.entry.id, each)
    }
    val replacedBy = mutableMapOf<ContentId, ContentId>()
    for (entry in declared.values.map { it.entry }) {
        val replaced = entry.replaces ?: continue
        if (replaced in declared) replacedBy.putIfAbsent(replaced, entry.id)
    }

    // The entry playing under [id]: the one declared under it, or whatever replaced it, however many times over.
    fun playing(id: ContentId): Told.Handed<T>? {
        val seen = mutableSetOf<ContentId>()
        var current = id
        while (seen.add(current)) current = replacedBy[current] ?: return declared[current]
        return null
    }

    val rank = precedence.order.withIndex().associate { (place, plugin) -> plugin to place }
    val ids = declared.keys.filter { it !in replacedBy }
        .sortedWith(compareBy({ rank[it.plugin] ?: precedence.order.size }, { "$it" }))
    val written: (ContentId) -> Yaml.Mapping? = { id -> playing(id)?.written as? Yaml.Mapping }

    val references = told.flatMap { each -> if (each is Told.Handed) each.entry.references else emptyList() } +
        named.values.flatten()
    return references.distinct().filter { it !in declared }.flatMap { id ->
        val derived = files.derived(id, written, ids) ?: return@flatMap emptyList()
        val from = declared[derived.from]
        val place = placeOf(derived.from)
        val folder = kinds.entries.firstOrNull { it.value.idPrefix == id.kind }
        if (from == null || place == null || folder == null) emptyList()
        else toldOf(files, id.plugin, from.file, folder.key, folder.value, place, derived.written)
    }
}
