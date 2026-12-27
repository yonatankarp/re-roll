package com.yonatankarp.reroll.headless

// A caster here sets out with the Spellcasting Focus its class casts with, after its gear and before its tools, as its
// class's starting equipment holds one, the Material components of its spells' (#238): the wizard pregen an Arcane
// Focus, a ready hero the first focus of its class's kind srd52 lists. The recorded runs' casters carried none, so the
// recorded views are compared with it added where the rules here put it.

/** The focus a caster of each class sets out with, as its sheet's Equipment row, and its weight in pounds. */
private val FOCI = mapOf(
    "Wizard" to arcaneFocus(), "Sorcerer" to arcaneFocus(), "Warlock" to arcaneFocus(),
    "Cleric" to holySymbol(), "Paladin" to holySymbol(),
    "Druid" to druidicFocus(), "Ranger" to druidicFocus(),
    "Bard" to musicalInstrument(),
)

private fun arcaneFocus() = focusRow(
    "Arcane Focus",
    "An Arcane Focus takes one of the forms in the Arcane Focuses table and is bejeweled or carved to channel arcane " +
        "magic. A Sorcerer, Warlock, or Wizard can use such an item as a Spellcasting Focus.",
) to 2.0

private fun holySymbol() = focusRow(
    "Holy Symbol",
    "A Holy Symbol takes one of the forms in the Holy Symbol table and is bejeweled or painted to channel divine magic. " +
        "A Cleric or Paladin can use a Holy Symbol as a Spellcasting Focus. The table indicates whether a Holy Symbol " +
        "needs to be held, worn, or borne on fabric (such as a tabard or banner) or a Shield.",
) to 1.0

private fun druidicFocus() = focusRow(
    "Druidic Focus",
    "A Druidic Focus takes one of the forms in the Druidic Focuses table and is carved, tied with ribbon, or painted to " +
        "channel primal magic. A Druid or Ranger can use such an object as a Spellcasting Focus.",
) to 0.0

private fun musicalInstrument() = focusRow(
    "Musical Instrument",
    "Ability: Charisma Weight: Varies Utilize: Play a known tune (DC 10), or improvise a song (DC 15) Variants: " +
        "Bagpipes (30 GP, 6 lb.), drum (6 GP, 3 lb.), dulcimer (25 GP, 10 lb.), flute (2 GP, 1 lb.), horn (3 GP, 2 lb.), " +
        "lute (35 GP, 2 lb.), lyre (30 GP, 2 lb.), pan flute (12 GP, 2 lb.), shawm (2 GP, 1 lb.), viol (30 GP, 1 lb.)",
) to 0.0

private fun focusRow(label: String, detail: String?) =
    mapOf("label" to label, "value" to "", "detail" to detail, "note" to null, "marked" to false, "answer" to null)

/** The first row of the recorded runs' Equipment that came after a caster's gear: a tool, or what was found. */
private val AFTER_THE_GEAR = setOf("Gaming Set", "Thieves' Tools", "Spell Scroll (Magic Missile)")

private const val EQUIPMENT = "Equipment"
private const val CARRYING = "Carrying"

/**
 * The recorded [party]'s sheets with each caster's focus in its Equipment, before the first row [AFTER_THE_GEAR] names,
 * and its weight added to what it carries; a sheet of a class that casts with none as recorded.
 */
internal fun withTheStartingFocus(party: Any?): Any? = party.items().map { sheet ->
    val (focus, weight) = FOCI[classOf(sheet.at("subtitle").text())] ?: return@map sheet
    relabelled(sheet, "sections") { section ->
        if (section.at("title").text() != EQUIPMENT) {
            section
        } else {
            val rows = section.at("rows").items()
            val at = rows.indexOfFirst { it.at("label").text() in AFTER_THE_GEAR }
            check(at >= 0) { "No row after ${sheet.at("title").text()}'s gear" }
            replaced(section, "rows", (rows.take(at) + focus + rows.drop(at)).map { row -> heavier(row, weight) })
        }
    }
}

/** A sheet's class, from its subtitle: "Gnome Paladin 1 · Soldier · …" is a Paladin's. */
private fun classOf(subtitle: String): String = subtitle.substringBefore(" · ").split(" ").dropLast(1).last()

/** The [row] of what is carried with [pounds] more carried, any other row as it is. */
private fun heavier(row: Any?, pounds: Double): Any? = if (row.at("label").text() != CARRYING || pounds == 0.0) {
    row
} else {
    relabelled(row, "value") { value ->
        val carried = value.text().substringBefore(" of ").toDouble() + pounds
        "${if (carried % 1.0 == 0.0) carried.toInt().toString() else carried.toString()} of ${value.text().substringAfter(" of ")}"
    }
}

/** The ways in as recorded, with the wizard pregen's gear ending in its Arcane Focus. */
internal fun withTheWizardsArcaneFocus(creation: Any?): Any? = relabelled(creation, "doors") { door ->
    relabelled(door, "choices") { choice ->
        if (choice.at("option").text() != "srd52:pregen/wizard") choice else relabelled(choice, "detail") { "${it.text()}, Arcane Focus" }
    }
}

/** Tam's stall as recorded, with the hero's Arcane Focus offered for sale after its Shortbow, at half its price. */
internal fun withTheArcaneFocusForSale(shop: Any?): Any? {
    val sell = shop.at("sell").items()
    val at = sell.indexOfFirst { it.at("name").text() == "Shortbow" } + 1
    check(at > 0) { "No Shortbow for sale" }
    val focus = mapOf(
        "name" to "Arcane Focus", "summary" to "", "price" to "2 gp, 5 sp", "note" to null, "option" to "sell:srd52:item/arcane-focus",
    )
    return replaced(shop, "sell", sell.take(at) + focus + sell.drop(at))
}
