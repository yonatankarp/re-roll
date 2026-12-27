package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's encounter XP budgets per character.

private val xpBudget = JsRegex("XP Budget per Character", "i")
private val levelHeading = JsRegex("Level", "i")
private val lowHeading = JsRegex("low", "i")

/** The page's Encounter XP Budget per Character tables: low, moderate and high XP for each character level, ids under [pluginId]. */
fun parseBudgetsFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val title = bookTitle(html)
    val slug = uniqueSlugs()
    return tablesIn(html).mapNotNull { table ->
        val name = captionOf(table)
        if (!xpBudget.test(name)) return@mapNotNull null
        val rows = cellsOf(table)
        val at = rows.indexOfFirst { it.size == 4 && levelHeading.test(it[0]) && lowHeading.test(it[1]) }
        if (at < 0) return@mapNotNull null
        val data = rows.drop(at + 1).mapNotNull { row ->
            val numbers = row.map { jsNumber(commas.replace(it, "")) }
            if (row.size != 4 || !numbers.all { it.isFinite() && it == Math.floor(it) }) return@mapNotNull null
            mapping("level" to numbers[0].number, "low" to numbers[1].number, "moderate" to numbers[2].number, "high" to numbers[3].number)
        }
        val id = slug(name)
        parsed(
            id,
            mapping(
                "id" to "$pluginId:budget/$id".text,
                "name" to name.text,
                "source" to title.text,
                "rows" to Value.Sequence(data),
            ),
        )
    }
}
