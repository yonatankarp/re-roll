package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.importer.draft.HtmlParser
import com.yonatankarp.reroll.importer.draft.ImportSystem
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.yamlText
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.readYaml

/**
 * D&D 5.5e to the importer, a book read beside the [knownIds] of the rules it requires, so it can name their classes,
 * spells and feats, and a monster's spells read from those rules' [spells], with none of them played where there are none. An entry is accepted where D&D's own reader reads it as an entry of its folder: it is printed as
 * its file prints it and read back, so the check is of the text as written. Its page parsers come with the slices that
 * port them; a page's magic items are read with its equipment, into the same folder.
 */
class DndImportSystem(knownIds: List<String>, spells: SpellRules?) : ImportSystem {
    override val id = "dnd5.5e"

    override val parsers: Map<String, HtmlParser> = mapOf(
        "classes" to HtmlParser { html, plugin -> parseClassesFromHtml(html, plugin, knownIds) },
        "subclasses" to HtmlParser { html, plugin -> parseSubclassesFromHtml(html, plugin, knownIds) },
        "features" to HtmlParser(::parseFeaturesFromHtml),
        "species" to HtmlParser(::parseSpeciesFromHtml),
        "backgrounds" to HtmlParser { html, plugin -> parseBackgroundsFromHtml(html, plugin, knownIds) },
        "feats" to HtmlParser(::parseFeatsFromHtml),
        "equipment" to HtmlParser(::parseEquipmentFromHtml),
        "companions" to HtmlParser(::parseCompanionsFromHtml),
        "monsters" to HtmlParser { html, plugin -> parseMonstersFromHtml(html, plugin, spells?.let(::SpellBook)) },
    )

    override fun accepts(folder: String, entry: Value): Boolean {
        val read = readYaml(yamlText(entry)) ?: return false
        return when (DndFiles.entry(folder, read)) {
            is Decoded.Read -> true
            is Decoded.Refused -> false
        }
    }
}
