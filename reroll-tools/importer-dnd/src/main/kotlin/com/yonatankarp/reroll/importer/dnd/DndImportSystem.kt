package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.HtmlParser
import com.yonatankarp.reroll.importer.draft.ImportKind
import com.yonatankarp.reroll.importer.draft.ImportSystem
import com.yonatankarp.reroll.importer.value.Value

/**
 * D&D 5.5e to the importer, a book read beside the [knownIds] of the rules it requires, so it can name their classes,
 * spells and feats, a monster's spells read from those rules' [spells], with none of them played where there are none, and
 * the light its light gear sheds or kindles from those rules' [lights] where the page bears it out. An entry is refused where D&D's own reader does not read it as an entry of its folder
 * ([refusalsOf]). A page's magic items are read with its
 * equipment, into the same folder. Its spells are cut from a book's spell text ([SpellImportKind]).
 */
class DndImportSystem(knownIds: List<String>, spells: SpellRules?, lights: LightRules? = null) : ImportSystem {
    override val id = "dnd5.5e"

    override val parsers: Map<String, HtmlParser> = mapOf(
        "classes" to HtmlParser { html, plugin -> parseClassesFromHtml(html, plugin, knownIds) },
        "subclasses" to HtmlParser { html, plugin -> parseSubclassesFromHtml(html, plugin, knownIds) },
        "features" to HtmlParser(::parseFeaturesFromHtml),
        "species" to HtmlParser(::parseSpeciesFromHtml),
        "backgrounds" to HtmlParser { html, plugin -> parseBackgroundsFromHtml(html, plugin, knownIds) },
        "feats" to HtmlParser(::parseFeatsFromHtml),
        "equipment" to HtmlParser { html, plugin -> parseEquipmentFromHtml(html, plugin, lights) },
        "companions" to HtmlParser(::parseCompanionsFromHtml),
        "monsters" to HtmlParser { html, plugin -> parseMonstersFromHtml(html, plugin, spells?.let(::SpellBook)) },
        "tables" to HtmlParser(::parseTablesFromHtml),
        "lookups" to HtmlParser(::parseLookupsFromHtml),
        "bastions" to HtmlParser(::parseBastionsFromHtml),
        "traps" to HtmlParser(::parseTrapsFromHtml),
        "hazards" to HtmlParser(::parseHazardsFromHtml),
        "poisons" to HtmlParser(::parsePoisonsFromHtml),
        "budgets" to HtmlParser(::parseBudgetsFromHtml),
    )

    override val importKinds: Map<String, ImportKind<*>> = mapOf("spells" to SpellImportKind)

    override fun refusals(folder: String, entry: Value): List<String> = refusalsOf(folder, entry)
}
