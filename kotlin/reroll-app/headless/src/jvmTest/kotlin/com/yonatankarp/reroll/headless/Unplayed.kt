package com.yonatankarp.reroll.headless

/**
 * A row of a recorded sheet that the rules here do not play as the old game did, so it is left out of the comparison
 * on both sides: on the sheet titled [sheet], or on every sheet when null, the row [label] of [section], or its tag
 * [label] when [section] is null, and on the sheet shown the row [shown] in its place where the rules here give another.
 * It names [rows] recorded rows, more than one only where the old sheet repeats a row word for word.
 */
internal class Unplayed(
    val sheet: String?,
    val section: String?,
    val label: String,
    val rows: Int = 1,
    val shown: String = label,
) {
    override fun toString(): String = "${sheet ?: "every sheet"}: ${section ?: "tag"}: $label"
}

/**
 * The party's sheets, [recorded] and [shown], each without the rows and tags [unplayed] names, once each of them is
 * checked to name exactly its own rows or tag of the recorded sheets, so none hides more, and each row it names shown in
 * its place to be on the sheets shown, so none hides a row that is not there.
 */
internal fun comparable(recorded: Any?, shown: Any?, unplayed: List<Unplayed>): Pair<Any?, Any?> {
    val named = unplayed.associateWith { entry -> rowsOf(recorded).count { (title, heading, label) -> entry.names(title, heading, label) } }
    val wrong = named.filter { (entry, count) -> count != entry.rows }
    check(wrong.isEmpty()) { "Each set-aside row must name its own recorded rows: $wrong" }
    val inItsPlace = unplayed.filter { it.shown != it.label }.map { Unplayed(it.sheet, it.section, it.shown, it.rows) }
    val missing = inItsPlace.filter { entry -> rowsOf(shown).none { (title, heading, label) -> entry.names(title, heading, label) } }
    check(missing.isEmpty()) { "Each row shown in a set-aside row's place must be on the sheets shown: $missing" }
    return without(recorded, unplayed) to without(shown, unplayed.map { Unplayed(it.sheet, it.section, it.shown, it.rows) })
}

/**
 * The [shown] sheets without the "Spellbook" section, the spells a wizard's book holds unprepared, which the old game
 * never showed (#312 W2), once [recorded] is checked to show none, so it hides nothing the old game showed.
 */
// shortcut: the old game's recording, which this game cannot re-record, never showed a spellbook, so its sheets are
// compared without the section; this game's own recording after the reroll (kotlin-after-359) holds it.
internal fun withoutTheSpellbook(recorded: Any?, shown: Any?): Any? {
    check(recorded.items().none { sheet -> sheet.at("sections").items().any { it.at("title").text() == SPELLBOOK } }) {
        "The recorded sheets show a spellbook"
    }
    return shown.items().map { sheet ->
        replaced(sheet, "sections") { sections -> sections.items().filterNot { it.at("title").text() == SPELLBOOK } }
    }
}

private const val SPELLBOOK = "Spellbook"

/**
 * The [shown] sheets with each row of [sheet]'s [section] labelled [label] labelled [recordedAs] instead, once the
 * [recorded] sheets are checked to show no row so labelled, so a row the old game named otherwise is compared whole.
 */
internal fun namedAsRecorded(recorded: Any?, shown: Any?, sheet: String, section: String, label: String, recordedAs: String): Any? {
    check(rowsOf(recorded).none { (title, heading, row) -> title == sheet && heading == section && row == label }) {
        "The recorded sheets show $sheet's $label"
    }
    return shown.items().map { shownSheet ->
        if (shownSheet.at("title").text() != sheet) {
            shownSheet
        } else {
            replaced(shownSheet, "sections") { sections ->
                sections.items().map { shownSection ->
                    if (shownSection.at("title").text() != section) {
                        shownSection
                    } else {
                        relabelled(shownSection, "rows") { row -> if (row.at("label").text() == label) replaced(row, "label", recordedAs) else row }
                    }
                }
            }
        }
    }
}

/** Whether this entry names the row or tag [label] of the section [heading], a tag when null, on the sheet [title]. */
private fun Unplayed.names(title: String, heading: String?, label: String): Boolean =
    (sheet == null || sheet == title) && section == heading && this.label == label

/** Every row and tag of the [party]'s sheets: its sheet's title, its section's, null for a tag, and its label. */
private fun rowsOf(party: Any?): List<Triple<String, String?, String>> = party.items().flatMap { sheet ->
    val title = sheet.at("title").text()
    sheet.at("tags").items().map { Triple(title, null, it.text()) } + sheet.at("sections").items().flatMap { section ->
        section.at("rows").items().map { Triple(title, section.at("title").text(), it.at("label").text()) }
    }
}

private fun without(party: Any?, unplayed: List<Unplayed>): Any? = party.items().map { sheet ->
    val title = sheet.at("title").text()
    replaced(
        replaced(sheet, "tags") { tags ->
            tags.items().filterNot { tag -> unplayed.any { it.names(title, null, tag.text()) } }
        },
        "sections",
    ) { sections ->
        sections.items().map { section ->
            val heading = section.at("title").text()
            replaced(section, "rows") { rows ->
                rows.items().filterNot { row -> unplayed.any { it.names(title, heading, row.at("label").text()) } }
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
