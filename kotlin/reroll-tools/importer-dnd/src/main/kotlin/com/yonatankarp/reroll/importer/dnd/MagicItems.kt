package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsMatch
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's magic items, each found by the line under its name that gives its category and rarity.

// Subtypes can hold commas, so the line anchors on the subtype's closing bracket.
private val typeLine = JsRegex(
    """^(Wondrous Item|Potion|Ring|Rod|Scroll|Staff|Wand|Armor|Weapon)(?: \([^)]*\))?, ((?:Very Rare|Uncommon|Common|Rare|Legendary|Artifact|Rarity Varies|Varies|Rarity by \w+)\b.*)$""",
    "i",
)

// Some books print a rarity in lowercase.
private const val RARITY_WORDS = "(Very Rare|Uncommon|Common|Rare|Legendary|Artifact)"
private val rarityWord = JsRegex(RARITY_WORDS, "i")

// An older book can put the item's picture between its heading and its type line.
private val firstParagraph = JsRegex("""^\s*(?:<figure\b[\s\S]*?<\/figure>\s*)*<p\b[^>]*>([\s\S]*?)<\/p>""")

private fun typeLineAfter(html: String, end: Int): JsMatch? =
    firstParagraph.find(html.substring(end))?.let { typeLine.find(plainText(it.groupValues[1])) }

// A bonus an item gives: what it adds to and by how much.
private fun bonus(to: String, amount: Double): Value = mapping("to" to to.text, "amount" to amount.number)

// Numbers are read only from these unconditional wordings, and only if the wording appears once.
private val FIXED_BONUSES = listOf(
    JsRegex("""\+(\d) bonus to attack rolls and damage rolls made with (?:this (?:magic )?weapon|it)\b""") to listOf("attack", "damage"),
    JsRegex("""\+(\d) bonus to Armor Class and saving throws\b""") to listOf("ac", "savingThrows"),
    JsRegex("""\+(\d) bonus to Armor Class\b(?! and saving throws)""") to listOf("ac"),
    JsRegex("""\+(\d) bonus to saving throws\b""") to listOf("savingThrows"),
    JsRegex("""\+(\d) bonus to spell attack rolls\b""") to listOf("spellAttack"),
)

// "and gain" marks a worked example of moving a bonus, and "allies" an effect that needs an action first.
private val conditional = JsRegex("""\b(?:if|when|against|unless|until|allies|and gain)\b""", "i")
private val sentenceEnd = JsRegex("""(?<=[.!?])\s+""")

private fun fixedBonuses(text: String): List<Value> {
    val sentences = sentenceEnd.split(text).map { it.orEmpty() }
    return FIXED_BONUSES.flatMap { (pattern, targets) ->
        val hits = sentences.filter { pattern.test(it) }
        val hit = hits.singleOrNull()
        if (hit == null || conditional.test(hit)) return@flatMap emptyList()
        val amount = jsNumber(pattern.find(hit)?.groupValues?.get(1).orEmpty())
        targets.map { bonus(it, amount) }
    }
}

private val armorClassBonus = JsRegex("""bonus to (?:your )?Armor Class""")

// What a "Rare (+2)" bonus applies to, which only the item's text says.
private fun targetsOfRarityBonus(text: String): List<String> = when {
    "bonus to attack rolls and damage rolls" in text -> listOf("attack", "damage")
    armorClassBonus.test(text) -> listOf("ac")
    "bonus to spell attack rolls" in text -> listOf("spellAttack")
    else -> emptyList()
}

private val rarityWithBonus = JsRegex("""$RARITY_WORDS(?:\s*\(\+(\d)\))?""", "gi")

// Each rarity the line lists, with the bonus a "(+N)" after it gives where the text says what it applies to.
private fun rarityVariants(rest: String, text: String): List<Value.Mapping> {
    val targets = targetsOfRarityBonus(text)
    return rarityWithBonus.findAll(rest).map { match ->
        val amount = match.groups[2]
        mapping(
            "rarity" to camelCase(match.groupValues[1]).text,
            if (amount != null && targets.isNotEmpty()) {
                "bonuses" to Value.Sequence(targets.map { bonus(it, jsNumber(amount)) })
            } else {
                null
            },
        )
    }.toList()
}

private val healingDice = JsRegex("""^(\d+d\d+)(?: ?\+ ?(\d+))?$""")

// A potion's dice come from its table, never from the prose around it.
private fun healingVariants(body: String): List<Value.Mapping> {
    val table = tablesIn(body).firstOrNull { plainText(rowsOf(it).firstOrNull()?.getOrNull(1).orEmpty()) == "HP Regained" }
    return rowsOf(table.orEmpty()).drop(1).mapNotNull { cells ->
        val printed = cells.map(::plainText)
        val (name, regained, rarity) = List(3) { printed.getOrNull(it).orEmpty() }
        val dice = healingDice.find(regained)
        if (dice == null || !rarityWord.test(rarity)) return@mapNotNull null
        mapping(
            "name" to name.text,
            "rarity" to camelCase(rarity).text,
            "healing" to mapping(
                "dice" to dice.groupValues[1].text,
                dice.groups[2]?.let { "bonus" to mapping("base" to jsNumber(it).number) },
            ),
        )
    }
}

private val attunementWords = JsRegex("""\(Requires Attunement(?: by ([^)]*))?\)""", "i")
private val asides = JsRegex("""\((?!\+\d\))[^)]*\)""", "g")
private val noSingleRarity = JsRegex("""^(?:Rarity Varies|Varies|Rarity by)\b""", "i")

/** The magic items a page prints, each id under [pluginId]. */
fun parseMagicItemsFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val headings = headingsIn(html)
    val items = headings.mapNotNull { heading -> typeLineAfter(html, heading.end)?.let { heading to it } }
    val starts = items.map { it.first.start }.toSet()
    return items.map { (heading, line) ->
        // A nested item, such as a crystal ball's versions, is its own entry and not part of its parent's text.
        val body = bodyOf(html, headings, heading) { next -> next.tag <= heading.tag || next.start in starts }
        val text = blockText(body)
        val slug = slugOf(heading.title)
        val printed = line.groupValues[2]
        val attunement = attunementWords.find(printed)
        val rest = asides.replace(printed, "")
        val healing = healingVariants(body)
        // An older book also prints "varies" alone, or "rarity by figurine".
        val listed = if (noSingleRarity.test(rest.trimmed())) emptyList() else rarityVariants(rest, text)
        val variants = healing.ifEmpty { listed }
        val single = variants.singleOrNull()?.textAt("rarity")
        // An entry covering several versions can't say which version a number in its text belongs to.
        val bonuses = if (single != null) fixedBonuses(text) else emptyList()
        ParsedEntry(
            slug,
            mapping(
                "id" to "$pluginId:item/$slug".text,
                "name" to heading.title.text,
                "type" to "magicItem".text,
                "category" to camelCase(line.groupValues[1]).text,
                "rarity" to (single ?: "varies").text,
                "attunement" to (attunement != null).flag,
                attunement?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { "attunementBy" to it.text },
                "text" to text.text,
                // The bonuses and healing read here apply in play, but the rest of the text doesn't.
                "automation" to (if (bonuses.isNotEmpty() || variants.any { it["bonuses"] != null || it["healing"] != null }) "partial" else "text").text,
                bonuses.takeIf { it.isNotEmpty() }?.let { "bonuses" to Value.Sequence(it) },
                if (single == null && variants.isNotEmpty()) "variants" to Value.Sequence(variants) else null,
            ),
            emptyList(),
        )
    }
}
