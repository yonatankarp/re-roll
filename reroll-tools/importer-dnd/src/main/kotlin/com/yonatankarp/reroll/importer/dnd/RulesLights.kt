package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The light gear of the rules a book requires: an item's name finds every item among the [ids] whose name is its slug,
 * in their order (the book's own first, the SRD last), each as [written] gives its file's entry, and of those the first
 * that writes `sheds` or `kindles`.
 */
internal class RulesLights(ids: List<ContentId>, private val written: (ContentId) -> Yaml.Mapping?) : LightRules {
    private val items = ids.filter { it.kind == ITEM }.groupBy { it.name }

    override fun light(name: String): Value.Mapping? = items[slugOf(name)].orEmpty().asSequence()
        .mapNotNull { written(it)?.let(::valueOf) }
        .firstOrNull { it["sheds"] != null || it["kindles"] != null }

    override fun nameOf(id: String): String? = ContentId.parse(id)?.let(written)?.let(::valueOf)?.textAt("name")
}

private const val ITEM = "item"
