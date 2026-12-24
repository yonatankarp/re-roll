package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex

// A book's poisons: a heading with a price whose first line names how the poison is delivered.

private val pricedName = JsRegex("""^(.+?)\s*\(([\d,]+)\s*GP\)$""")
private val delivery = JsRegex("^(Contact|Ingested|Inhaled|Injury) Poison$", "i")

/** The page's poisons, each a heading with its price whose first line names how it is delivered, ids under [pluginId]. */
fun parsePoisonsFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val headings = headingsIn(html)
    val slug = uniqueSlugs()
    return headings.mapNotNull { heading ->
        val named = pricedName.find(heading.title) ?: return@mapNotNull null
        val all = blockText(bodyOf(html, headings, heading)).split("\n")
        val delivered = delivery.find(all[0]) ?: return@mapNotNull null
        val lines = all.drop(1)
        if (lines.isEmpty()) return@mapNotNull null
        val id = slug(named.groupValues[1])
        parsed(
            id,
            mapping(
                "id" to "$pluginId:poison/$id".text,
                "name" to named.groupValues[1].text,
                "costGp" to jsNumber(commas.replace(named.groupValues[2], "")).number,
                "delivery" to delivered.groupValues[1].lowercase().text,
                dcsIn(lines).firstOrNull()?.let { "dc" to it.number },
                "text" to lines.joinToString("\n").text,
            ),
        )
    }
}
