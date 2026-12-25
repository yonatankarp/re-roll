package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A unit's length in minutes, a round being six seconds.
private val MINUTES = mapOf("round" to 0.1, "minute" to 1.0, "hour" to 60.0, "day" to 1440.0)

private val spelledOne = JsRegex("""\bone (?=(?:round|minute|hour|day)\b)""")
private val toNextTurnEnd = JsRegex("""\buntil the end of your next turn\b""", "i")
private val toNextTurnStart = JsRegex("""\buntil the start of your next turn\b""", "i")
private val lasting = JsRegex("""^(concentration,? up to |up to )?(\d+) (round|minute|hour|day)s?$""")

/**
 * A spell's Duration line as an entry writes its duration: `instantaneous`, one round as lasting to the caster's next
 * turn's start, or to its end where the spell's [description] says it lasts until the end of the caster's next turn
 * and not also until its start, the line saying either in so many words, a number of minutes (with concentration
 * where the line asks for it), or the line's own words where it is special, lasts until dispelled or sends the reader
 * below; null where it is none of these.
 */
fun parseDuration(text: String, description: String): Value? {
    // Some books spell the number out, as "up to one minute".
    val clean = spelledOne.replace(text.trimmed().lowercase(), "1 ")
    if (clean == "instantaneous") return Value.Text("instantaneous")
    // One round lasts to the start of the caster's next turn, unless the spell keeps what it makes to that turn's end.
    // A description saying both keeps the start, the weaker of the two.
    if (clean == "until the end of your next turn" || (clean == "1 round" && toNextTurnEnd.test(description) && !toNextTurnStart.test(description))) {
        return Value.Mapping(listOf("until" to Value.Text("yourNextTurnEnd")))
    }
    if (clean == "1 round" || clean == "until the start of your next turn") {
        return Value.Mapping(listOf("until" to Value.Text("yourNextTurnStart")))
    }
    if (clean == "special" || clean.startsWith("until dispelled") || clean.endsWith("(see below)")) {
        return Value.Mapping(listOf("text" to Value.Text(text.trimmed())))
    }
    val (prefix, amount, unit) = lasting.find(clean)?.groupValues?.drop(1) ?: return null
    val minutes = Value.Number(amount.toDouble() * checkNotNull(MINUTES[unit]))
    return if (prefix.startsWith("concentration")) {
        Value.Mapping(listOf("concentration" to Value.Flag(true), "minutes" to minutes))
    } else {
        Value.Mapping(listOf("minutes" to minutes))
    }
}
