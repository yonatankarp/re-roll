package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's equipment, read from its saved page: weapons, armour, tools, gear, treasure and its magic items.

private val spaces = JsRegex("""\s+""")
private val propertySeparator = JsRegex(""",\s*""")
private val wholeNumber = JsRegex("""^\d+$""")
private val thrownRange = JsRegex("""^Thrown \(Range (\d+)/(\d+)\)$""")

private fun parseWeapon(cells: List<String>, category: String, columns: List<String>, pluginId: String): ParsedEntry {
    val printed = cells.map(::plainText)
    val (name, damage, properties, mastery) = List(4) { printed.getOrNull(it).orEmpty() }
    val damageParts = spaces.split(damage)
    val dice = damageParts.getOrNull(0).orEmpty()
    val type = damageParts.getOrNull(1).orEmpty().lowercase()
    val slug = slugOf(name)
    val listed = if (properties == "—") emptyList() else propertySeparator.split(properties).map { it.orEmpty() }
    val thrown = listed.firstNotNullOfOrNull { thrownRange.find(it) }
    return ParsedEntry(
        slug,
        mapping(
            "id" to "$pluginId:item/$slug".text,
            "name" to name.text,
            "type" to "weapon".text,
            "category" to category.text,
            "damage" to if (wholeNumber.test(dice)) {
                mapping("flat" to jsNumber(dice).number, "type" to type.text)
            } else {
                mapping("dice" to dice.text, "type" to type.text)
            },
            // A property with a range or a die in brackets keeps only its name; the rest is noted, but for the range
            // a thrown weapon prints, which D&D's reader needs (the oracle noted it too, and the reader refused it).
            "properties" to Value.Sequence(listed.map { camelCase(it.substringBefore("(")).text }),
            "mastery" to mastery.lowercase().text,
            thrown?.let { "range" to mapping("normal" to jsNumber(it.groupValues[1]).number, "long" to jsNumber(it.groupValues[2]).number) },
        ).with(*costAndWeight(cells, columns)),
        listed.filter { "(" in it && !thrownRange.test(it) }.map { "not held: $it" },
    )
}

private val shieldBonus = JsRegex("""^\+(\d+)""")
private val maxDexterity = JsRegex("""\(max (\d+)\)""")
private val leastStrength = JsRegex("""^Str (\d+)""")
private val baseClass = JsRegex("""^\d+""")
private val disadvantage = JsRegex("^Disadvantage$", "i")

private fun parseArmor(cells: List<String>, armorType: String, columns: List<String>, pluginId: String): ParsedEntry {
    val printed = cells.map(::plainText)
    val (name, ac, strength, stealth) = List(4) { printed.getOrNull(it).orEmpty() }
    val slug = slugOf(name)
    val common = mapping("id" to "$pluginId:item/$slug".text, "name" to name.text).with(*costAndWeight(cells, columns))
    shieldBonus.find(ac)?.let { bonus ->
        return ParsedEntry(slug, common.with("type" to "shield".text, "bonus" to jsNumber(bonus.groupValues[1]).number), emptyList())
    }
    val maxDex = maxDexterity.find(ac)?.groupValues?.get(1)
    val minStrength = leastStrength.find(strength)?.groupValues?.get(1)
    return ParsedEntry(
        slug,
        common.with(
            "type" to "armor".text,
            "armorType" to armorType.text,
            // Armour printing no number, such as "Special", has no base, for a reviewer to fill in.
            baseClass.find(ac)?.let { "base" to jsNumber(it.value).number },
            "addDex" to ("Dex modifier" in ac).flag,
            maxDex?.let { "maxDex" to jsNumber(it).number },
            minStrength?.let { "strength" to jsNumber(it).number },
            if (disadvantage.test(stealth)) "stealthDisadvantage" to true.flag else null,
        ),
        // Only Disadvantage on Stealth is held; any other printed requirement is noted.
        listOf(stealth).filter { it != "—" && !disadvantage.test(it) }.map { "not held: $it" },
    )
}

private val firstWord = JsRegex("""^\w+""")

// Single-cell rows in these tables head a group, such as Simple Melee Weapons or Light Armor.
private fun groupedRows(table: String?, read: (cells: List<String>, group: String, columns: List<String>) -> ParsedEntry): List<ParsedEntry> {
    var group = ""
    val rows = rowsOf(table.orEmpty())
    val columns = rows.firstOrNull().orEmpty().map(::plainText)
    return rows.drop(1).mapNotNull { cells ->
        if (cells.size == 1) {
            group = firstWord.find(plainText(cells[0]))?.value.orEmpty().lowercase()
            null
        } else {
            read(cells, group, columns)
        }
    }
}

private val copperPerCoin = mapOf("CP" to 1, "SP" to 10, "EP" to 50, "GP" to 100, "PP" to 1000)
private val price = JsRegex("""^([\d,]+) (CP|SP|EP|GP|PP)$""")
private val weight = JsRegex("""^([\d,]+)([¼½¾])?(?:\/(\d+))? lb\.(?: \([^)]*\))?$""")
private val fractions = mapOf("¼" to 0.25, "½" to 0.5, "¾" to 0.75)

// None for "Varies" and "—", which name no single price.
private fun priced(cost: String): Pair<String, Value>? {
    val match = price.find(cost) ?: return null
    return "costCp" to (jsNumber(match.groupValues[1].replace(",", "")) * copperPerCoin.getValue(match.groupValues[2])).number
}

// Pounds, as "3 lb.", "1/2 lb.", "1½ lb." or "5 lb. (full)"; none for "—".
private fun weighed(printed: String): Pair<String, Value>? {
    val match = weight.find(printed) ?: return null
    val pounds = jsNumber(match.groupValues[1].replace(",", "")) + (match.groups[2]?.let(fractions::getValue) ?: 0.0)
    return "weightLb" to (pounds / (match.groups[3]?.let(::jsNumber) ?: 1.0)).number
}

// The Cost and Weight columns, found by name since the tables order them differently.
private fun costAndWeight(cells: List<String>, columns: List<String>): Array<Pair<String, Value>?> {
    fun at(name: String) = plainText(cells.getOrNull(columns.indexOfFirst { it.startsWith(name) }).orEmpty())
    return arrayOf(priced(at("Cost")), weighed(at("Weight")))
}

private val gearTables = mapOf(
    "Adventuring Gear" to "adventuring",
    "Ammunition" to "ammunition",
    "Arcane Focuses" to "focus",
    "Druidic Focuses" to "focus",
    "Holy Symbols" to "focus",
    "Mounts and Other Animals" to "mount",
    "Tack, Harness, and Drawn Vehicles" to "tack",
    "Airborne and Waterborne Vehicles" to "vehicle",
    "Explosives" to "explosive",
    "Trade Bars" to "treasure",
)

private val bracketToEnd = JsRegex(""" \(.*$""")

private fun descriptionsOfGear(html: String, headings: List<BookHeading>): Map<String, String> {
    val parent = headings.firstOrNull { it.tag == 2 && it.title == "Adventuring Gear" } ?: return emptyMap()
    return headingsUnder(headings, parent).filter { it.tag == 4 }
        .associate { bracketToEnd.replace(it.title, "") to blockText(bodyOf(html, headings, it)) }
}

private fun gearEntry(name: String, slug: String, category: String, cost: String, lines: List<String>, pluginId: String, weight: String = ""): ParsedEntry {
    val text = lines.filter { it.isNotEmpty() }.joinToString("\n")
    return ParsedEntry(
        slug,
        mapping(
            "id" to "$pluginId:item/$slug".text,
            "name" to name.text,
            "type" to "gear".text,
            "category" to category.text,
            priced(cost),
            weighed(weight),
            text.takeIf { it.isNotEmpty() }?.let { "text" to it.text },
        ),
        emptyList(),
    )
}

private val costColumn = JsRegex("""^(?:Cost|Value)\b""")

private fun parseGearTable(table: String, category: String, descriptions: Map<String, String>, pluginId: String): List<ParsedEntry> {
    val rows = rowsOf(table)
    val columns = rows.firstOrNull().orEmpty().map(::plainText)
    val costAt = columns.indexOfFirst { costColumn.test(it) }
    var group = ""
    return rows.drop(1).mapNotNull { cells ->
        val printed = cells.map(::plainText)
        if (cells.size == 1) {
            group = printed[0]
            return@mapNotNull null
        }
        // A group like Saddle has no end marker, but the rows inside it link to pages named after it.
        val inGroup = group != "" && cells.firstOrNull()?.lowercase()?.contains("-${group.lowercase()}") == true
        val first = printed.firstOrNull().orEmpty()
        val name = if (inGroup) "$group, $first" else first
        val short = bracketToEnd.replace(name, "")
        val facts = columns.mapIndexedNotNull { index, column ->
            val value = printed.getOrNull(index).orEmpty()
            if (index == 0 || index == costAt || value == "" || value == "—") null else "$column: $value"
        }
        gearEntry(
            name,
            // Focus rows carry a usage note in brackets, while Spell Scroll needs its brackets to stay two entries.
            slugOf(if (category == "focus") short else name),
            if (category == "adventuring" && name.endsWith(" Pack")) "pack" else category,
            printed.getOrNull(costAt).orEmpty(),
            facts + descriptions[short].orEmpty(),
            pluginId,
            printed.getOrNull(columns.indexOf("Weight")).orEmpty(),
        )
    }
}

private val describedName = JsRegex("""^(.*?) \((.*)\)$""")

// Gemstone and art tables are priced by their caption, and a gem's bracket describes it.
private fun parseTreasureTable(table: String, cost: String, pluginId: String): List<ParsedEntry> = rowsOf(table).drop(1).map { cells ->
    val printed = plainText(cells.getOrNull(1).orEmpty())
    val described = describedName.find(printed)
    val name = described?.groupValues?.get(1) ?: printed
    gearEntry(name, slugOf(name), "treasure", cost, listOf(described?.groupValues?.get(2).orEmpty()), pluginId)
}

private val abilityLine = JsRegex("""Ability: (\w+)""")
private val weightLine = JsRegex("""Weight: (\S+ lb\.)""")

private fun parseTools(html: String, headings: List<BookHeading>, pluginId: String): List<ParsedEntry> {
    // An older book describes its tools one to a heading, under "Tool Descriptions".
    val parent = headings.firstOrNull { (it.tag == 2 && it.title == "Tools") || it.title == "Tool Descriptions" } ?: return emptyList()
    val level = if (parent.title == "Tools") 4 else parent.tag + 1
    return headingsUnder(headings, parent).filter { it.tag == level }.map { heading ->
        val priced = describedName.find(heading.title)
        val name = priced?.groupValues?.get(1) ?: heading.title
        val text = blockText(bodyOf(html, headings, heading))
        val ability = abilitiesIn(abilityLine.find(text)?.groupValues?.get(1).orEmpty()).firstOrNull()
        val slug = slugOf(name)
        ParsedEntry(
            slug,
            mapping(
                "id" to "$pluginId:item/$slug".text,
                "name" to name.text,
                "type" to "tool".text,
                ability?.let { "ability" to it.text },
                "text" to text.text,
                priced(priced?.groupValues?.get(2).orEmpty()),
                weighed(weightLine.find(text)?.groupValues?.get(1).orEmpty()),
            ),
            emptyList(),
        )
    }
}

private val treasureCaption = JsRegex("""^([\d,]+ GP) (?:Gemstones|Art Objects)$""")

/**
 * The equipment a page prints, its magic items last, each id under [pluginId], its light gear given the light the
 * [lights] of the rules it requires shed or kindle where its own text bears them out ([lit]).
 */
fun parseEquipmentFromHtml(html: String, pluginId: String, lights: LightRules? = null): List<ParsedEntry> {
    val tables = tablesIn(html)
    val headings = headingsIn(html)
    val descriptions = descriptionsOfGear(html, headings)
    val entries = groupedRows(tables.firstOrNull { captionOf(it) == "Weapons" && "Mastery" in it }) { cells, group, columns ->
        parseWeapon(cells, group, columns, pluginId)
    } +
        groupedRows(tables.firstOrNull { captionOf(it) == "Armor" && "Armor Class" in it }) { cells, group, columns ->
            parseArmor(cells, group, columns, pluginId)
        } +
        parseTools(html, headings, pluginId) +
        tables.flatMap { table ->
            val caption = captionOf(table)
            val category = gearTables[caption]
            if (category != null) return@flatMap parseGearTable(table, category, descriptions, pluginId)
            val value = treasureCaption.find(caption)?.groupValues?.get(1)
            if (value != null) parseTreasureTable(table, value, pluginId) else emptyList()
        } +
        parseMagicItemsFromHtml(html, pluginId)
    return lights?.let { lit(entries, it) } ?: entries
}

private val brightLight = JsRegex("""Bright\s+Light\s+in\s+a\s+(\d+)-?\s*foot\s+(radius|cone)""", "i")
private val dimLight = JsRegex("""Dim\s+Light\s+for\s+an\s+additional\s+(\d+)\s+feet""", "i")
private val hoursPrinted = JsRegex("""\b(\d+)\s+hours?\b""", "i")
private val lightsWithBonusAction = JsRegex("""\blight\b[^.]*\bBonus\s+Action\b""", "i")
private val SHED_KEYS = setOf("bright", "dim", "hours", "cone", "fuel")

/**
 * Gear named as an item of the required rules that sheds light (`sheds`) or kindles it (`kindles`) is given those keys
 * where the page bears each out, and otherwise nothing: `sheds` where its text prints the Bright Light's feet and
 * shape (a radius, or a cone where `cone: true`) and the Dim Light's further feet, and the hours it burns, its own or,
 * for a light burning a `fuel`, those printed by the page's item of the fuel's name, which its text names; `kindles`
 * where its text says lighting takes a Bonus Action. The fuel stays the rules' id, which the game knows by name.
 */
private fun lit(entries: List<ParsedEntry>, lights: LightRules): List<ParsedEntry> {
    val texts = entries.mapNotNull { it.entry as? Value.Mapping }.associate { it.textAt("name") to it.textAt("text").orEmpty() }
    return entries.map { parsed ->
        val entry = parsed.entry as? Value.Mapping ?: return@map parsed
        val name = entry.textAt("name")?.takeIf { entry.textAt("type") == "gear" } ?: return@map parsed
        val lent = lights.light(name) ?: return@map parsed
        val text = entry.textAt("text").orEmpty()
        // The fuel's own entry on the page, by the rules' name for it, and only where this item's text names it.
        val fuelText = { fuel: String -> lights.nameOf(fuel)?.takeIf { " ${words(text)} ".contains(" ${words(it)} ") }?.let(texts::get) }
        val sheds = (lent["sheds"] as? Value.Mapping)?.takeIf { shedsBorneOut(it, text, fuelText) }
        val kindles = lent["kindles"] == Value.Flag(true) && lightsWithBonusAction.test(text)
        if (sheds == null && !kindles) return@map parsed
        ParsedEntry(parsed.slug, entry.with(sheds?.let { "sheds" to it }, if (kindles) "kindles" to true.flag else null), parsed.notes)
    }
}

// Whether [text] prints each of [sheds]' numbers, the hours from the text [fuelText] gives for its fuel where it burns one.
private fun shedsBorneOut(sheds: Value.Mapping, text: String, fuelText: (String) -> String?): Boolean {
    fun whole(key: String) = (sheds[key] as? Value.Number)?.number
    val bright = brightLight.find(text) ?: return false
    val dim = dimLight.find(text) ?: return false
    val burning = if (sheds["fuel"] == null) text else (sheds["fuel"] as? Value.Text)?.text?.let(fuelText) ?: return false
    return sheds.entries.all { it.first in SHED_KEYS } && whole("hours") != null &&
        whole("bright") == jsNumber(bright.groupValues[1]) &&
        bright.groupValues[2].equals("cone", ignoreCase = true) == (sheds["cone"] == Value.Flag(true)) &&
        whole("dim") == jsNumber(dim.groupValues[1]) &&
        hoursPrinted.findAll(burning).map { jsNumber(it.groupValues[1]) }.toSet() == setOfNotNull(whole("hours"))
}
