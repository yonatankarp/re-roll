package com.yonatankarp.reroll.headless

/**
 * A row of a recorded sheet that the rules here do not play as the old game did, so it is left out of the comparison
 * on both sides: on the sheet titled [sheet], or on every sheet when null, the row [label] of [section], or its tag
 * [label] when [section] is null.
 */
internal class Unplayed(val sheet: String?, val section: String?, val label: String)

/** The party's sheets, [recorded] and [shown], each without the rows and tags [unplayed] names. */
internal fun comparable(recorded: Any?, shown: Any?, unplayed: List<Unplayed>): Pair<Any?, Any?> =
    without(recorded, unplayed) to without(shown, unplayed)

private fun without(party: Any?, unplayed: List<Unplayed>): Any? = party.items().map { sheet ->
    val title = sheet.at("title").text()
    val mine = unplayed.filter { it.sheet == null || it.sheet == title }
    replaced(replaced(sheet, "tags") { tags ->
        tags.items().filterNot { tag -> mine.any { it.section == null && it.label == tag } }
    }, "sections") { sections ->
        sections.items().map { section ->
            val heading = section.at("title").text()
            replaced(section, "rows") { rows ->
                rows.items().filterNot { row -> mine.any { it.section == heading && it.label == row.at("label").text() } }
            }
        }
    }
}

/** [map] with the value under [key] put through [change]. */
private fun replaced(map: Any?, key: String, change: (Any?) -> Any?): Any? = when (map) {
    is Map<*, *> -> map.mapValues { (name, value) -> if (name == key) change(value) else value }
    else -> map
}

/**
 * The spells on the [shown] sheets that the rules here learn for the story only, so roll nothing and say nothing of a
 * higher slot, where the old game showed them otherwise: each by its sheet, its section and its label, to leave out.
 */
internal fun storyOnly(recorded: Any?, shown: Any?): List<Unplayed> = shown.items().flatMap { sheet ->
    val title = sheet.at("title").text()
    val old = recorded.items().firstOrNull { it.at("title").text() == title }
    sheet.at("sections").items().filter { it.at("title").text() in SPELL_SECTIONS }.flatMap { section ->
        val heading = section.at("title").text()
        section.at("rows").items().filter { row ->
            val label = row.at("label").text()
            val was = old?.at("sections")?.items()?.firstOrNull { it.at("title").text() == heading }
                ?.at("rows")?.items()?.firstOrNull { it.at("label").text() == label }
            row.at("detail").rolls == false && was != null && was != row
        }.map { Unplayed(title, heading, it.at("label").text()) }
    }
}

/** Whether a row's details say what it rolls: false when they say it rolls nothing, as a spell the rules don't cast. */
private val Any?.rolls: Boolean get() = this !is String || !startsWith(NO_ROLL)

private val SPELL_SECTIONS = setOf("Cantrips", "Spells")
private const val NO_ROLL = "No roll needed."
