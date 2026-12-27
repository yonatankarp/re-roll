package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's companions, read from its saved page: the creatures whose numbers come from whoever brings them.

private val sizeWord = JsRegex("""^(Tiny|Small|Medium|Large|Huge|Gargantuan)\b""")

// An older block names each score in a div styled as its heading, then gives it in the next styled as its score.
private val olderScore = JsRegex("""ability-scores-heading"[^>]*>([^<]+)<[\s\S]*?ability-scores-score"[^>]*>\s*(\d+)""", "g")
private val abilityColumn = JsRegex("""^(?:str|dex|con|int|wis|cha)$""", "i")
private val score = JsRegex("""^\d+$""")

// An older block names itself in a paragraph styled as its title rather than in a heading.
private val blockTitle = JsRegex("""<p class="[^"]*Stat-Block-Title[^"]*"[^>]*>([\s\S]*?)<\/p>""")
private val paragraph = JsRegex("""<p\b[^>]*>([\s\S]*?)<\/p>""", "g")
private val armorClass = JsRegex("""^(?:AC|Armor Class)\s+""")
private val hitPoints = JsRegex("""^(?:HP|Hit Points)\s+""")
private val speedLine = JsRegex("""^Speed\s+""")

// The scores an older block's divs give, or else those its tables give, a row's first cell naming the ability.
private fun abilitiesOf(block: String): Value.Mapping {
    val older = olderScore.findAll(block).map { it.groupValues[1].trimmed().lowercase() to it.groupValues[2].toDouble().number }.toList()
    if (older.isNotEmpty()) return Value.Mapping(older)
    return Value.Mapping(
        tablesIn(block).flatMap(::rowsOf).mapNotNull { row ->
            val name = row.getOrNull(0)?.let(::plainText).orEmpty()
            val printed = row.getOrNull(1)?.let(::plainText).orEmpty()
            if (abilityColumn.test(name) && score.test(printed)) name.lowercase() to printed.toDouble().number else null
        },
    )
}

/**
 * The page's companions, each id under [pluginId]: every stat block with hit points whose armour class, hit points or
 * attack is worded after whoever brings the creature, such as a summoned spirit, its numbers kept as printed.
 */
fun parseCompanionsFromHtml(html: String, pluginId: String): List<ParsedEntry> = statBlocksIn(html).mapNotNull { block ->
    val titled = blockTitle.find(block)
    val title = headingsIn(block).firstOrNull()?.title ?: plainText(titled?.groupValues?.get(1).orEmpty())
    val lines = paragraph.findAll(block.replaceFirst(titled?.value.orEmpty(), "")).map { plainText(it.groupValues[1]) }.toList()
    fun line(label: JsRegex) = lines.firstOrNull { label.test(it) }?.let { label.replace(it, "") }.orEmpty()
    val hp = line(hitPoints)
    if (title.isEmpty() || hp.isEmpty() || !dependsOnCaster(lines)) return@mapNotNull null
    val slug = slugOf(title)
    ParsedEntry(
        slug,
        mapping(
            "id" to "$pluginId:companion/$slug".text,
            "name" to title.text,
            sizeWord.find(lines.firstOrNull().orEmpty())?.let { "size" to it.groupValues[1].lowercase().text },
            "ac" to line(armorClass).text,
            "hp" to hp.text,
            "speed" to line(speedLine).text,
            "abilities" to abilitiesOf(block),
            "text" to blockText(block).text,
        ),
        emptyList(),
    )
}
