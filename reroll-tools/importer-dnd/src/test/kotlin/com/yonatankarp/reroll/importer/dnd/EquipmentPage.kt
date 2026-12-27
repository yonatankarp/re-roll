package com.yonatankarp.reroll.importer.dnd

// The invented equipment and magic items of `testing/importer/pages/ember-armoury.html`, `ember-workshop.html` and
// `ember-hoard.html`, beside what reading them gives.
object EquipmentPage : RecordedPages(
    "equipment",
    mapOf("equipment" to { html, plugin -> parseEquipmentFromHtml(html, plugin) }, "magic-items" to ::parseMagicItemsFromHtml),
) {
    /** Each page with the parser it is read with, a recorded file for each. */
    val READS = listOf("ember-armoury" to "equipment", "ember-workshop" to "equipment", "ember-hoard" to "magic-items")
}
