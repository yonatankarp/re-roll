package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

private val exhaustionLevels = JsRegex("""\bgains (\d+|one) Exhaustion levels?\b""", "i")
private val cursedTarget = JsRegex("""\b(?:the target is cursed|is cursed by|attaches (?:itself )?to the target)\b""", "i")
private val confusedRoll = JsRegex("""\brolls 1d8 to determine what it does\b""", "i")
private val noReactions = JsRegex("""\bcan[’']t take Reactions\b""")

/**
 * Effects in a failed save or a hit the general readers do not take: Exhaustion levels, a curse or a hold another
 * action looks for, and a confused target's roll for what it does.
 */
fun riderEffects(text: String): List<Value> {
    val exhaustion = exhaustionLevels.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val cursed = cursedTarget.find(text)
    val effects = mutableListOf<Value>()
    if (exhaustion != null) {
        effects += mapping("kind" to "exhaustion".text, "levels" to (if (exhaustion == "one") 1.0 else exhaustion.toDoubleOrNull() ?: Double.NaN).number)
    }
    if (cursed != null) effects += markOf(text.sliced(cursed.range.first, cursed.range.first + 120))
    if (confusedRoll.test(text)) {
        effects += mapping(
            "kind" to "modifier".text,
            "modifier" to mapping("kind" to "confused".text),
            "duration" to mapping("until" to "itsNextTurnEnd".text),
        )
        // "can't take Reactions until the start of its next turn", which the d8 roll keeps from the general reader.
        if (noReactions.test(text)) {
            effects += mapping(
                "kind" to "modifier".text,
                "modifier" to mapping("kind" to "actionLimit".text, "noReactions" to true.flag),
                "duration" to (untilIn(text) ?: mapping("minutes" to 1.number)),
            )
        }
    }
    return effects
}

private val markedAsPrey = JsRegex("""\bhas Advantage on attack rolls against the target\b[^.]*? until the (?:start|end) of [^.]+? next turn\b""")

/**
 * What happens on either result of a save: the riders above, or Advantage on attacks against the target until a turn
 * ends or starts.
 */
fun eitherEffects(text: String): List<Value> {
    if (text.isEmpty()) return emptyList()
    val prey = if (markedAsPrey.test(text)) {
        listOf(
            mapping(
                "kind" to "modifier".text,
                "modifier" to mapping("kind" to "advantage".text, "on" to "attacksAgainst".text, "casterOnly" to true.flag),
                "duration" to (untilIn(text) ?: mapping("until" to "yourNextTurnStart".text)),
            ),
        )
    } else {
        emptyList()
    }
    return riderEffects(text) + prey
}
