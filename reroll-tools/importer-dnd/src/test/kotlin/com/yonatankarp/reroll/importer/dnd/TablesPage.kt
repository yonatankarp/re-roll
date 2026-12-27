package com.yonatankarp.reroll.importer.dnd

// The invented almanac (`testing/importer/pages/ember-tables.html`: tables rolled on, looked up, budgets) and warrens
// (`ember-dangers.html`: Bastions, traps, hazards, poisons), beside what each table parser reads from them.
object TablesPage : RecordedPages(
    "tables",
    mapOf(
        "tables" to ::parseTablesFromHtml,
        "lookups" to ::parseLookupsFromHtml,
        "bastions" to ::parseBastionsFromHtml,
        "traps" to ::parseTrapsFromHtml,
        "hazards" to ::parseHazardsFromHtml,
        "poisons" to ::parsePoisonsFromHtml,
        "budgets" to ::parseBudgetsFromHtml,
    ),
)
