package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/** What an entry gives: at whom, its effects, and each part of its text left out. */
internal class Boon(val targeting: Value, val effects: List<Value>, val left: List<String>)

private val tempHpGain = JsRegex("""\bgains (\d+(?: \(\d+d\d+(?: \+ \d+)?\))?) Temporary Hit Points\b""")
private val rolledEntry = JsRegex("Saving Throw|Attack Roll|Hit:")
private val withinFeet = JsRegex("""\bwithin (\d+) feet\b""")
private val orOneCreature = JsRegex("""\bor one creature\b""")
private val targetsItselfOr = JsRegex("""^The [^.]+ targets itself or\b""")
private val advantageOnAttacks = JsRegex("""\bhas Advantage on attack rolls\b""")
private val acIncrease = JsRegex("""\bAC increases by (\d+)\b""")
private val restorativeNap = JsRegex("""\bhas the Unconscious condition until it takes damage\b""")
private val advantageOnChecksAndSaves = JsRegex("""\bhas Advantage on ability checks and saving throws for (\d+) minutes?\b""")
private val gainSentence = JsRegex("""[^.]*\bgains \d+[^.]*\.""")
private val sharedGain = JsRegex(""",? and (?:the [^.,]+ and )?each (?:ally|creature)\b""")
private val checksSentence = JsRegex("""[^.]*\bhas Advantage on ability checks[^.]*\.""")
private val leadSentence = JsRegex("""^[^.]*\b(?:bolsters itself|restorative slumber|targets itself or one creature)[^.]*\.""")
private val onceOnly = JsRegex("""[^.]*can[’']t take this action again[^.]*\.""")

/**
 * Temporary Hit Points, for itself or for itself or one creature, with the Advantage, AC or nap that comes with them;
 * null where the entry gives none or rolls for them.
 */
internal fun boonOf(text: String): Boon? {
    val gains = tempHpGain.find(text)
    if (gains == null || gains.groupValues[1].isEmpty() || rolledEntry.test(text)) return null
    val range = withinFeet.find(text)?.groups?.get(1)
    val shared = orOneCreature.test(text) || targetsItselfOr.test(text)
    val targeting = if (shared) {
        mapping("creatures" to 1.number, "range" to (range ?: "60").toDouble().number, "side" to "ally".text)
    } else {
        SELF_TARGET
    }
    val lasting = untilIn(text) ?: mapping("minutes" to 1.number)
    val effects = mutableListOf<Value>(mapping("kind" to "tempHp".text, "amount" to amountIn(gains.groupValues[1])))
    if (advantageOnAttacks.test(text)) {
        effects += mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "advantage".text, "on" to "attacks".text), "duration" to lasting)
    }
    acIncrease.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { ac ->
        effects += mapping(
            "kind" to "modifier".text,
            "modifier" to mapping("kind" to "bonus".text, "to" to "ac".text, "amount" to flat(ac.toDouble())),
            "duration" to lasting,
        )
    }
    // "has the Unconscious condition until it takes damage or the end of its next turn"
    if (restorativeNap.test(text)) {
        effects += mapping(
            "kind" to "applyCondition".text,
            "condition" to "unconscious".text,
            "duration" to mapping("until" to "yourNextTurnEnd".text),
            "repeatSave" to false.flag,
            "endsOnDamage" to true.flag,
        )
    }
    advantageOnChecksAndSaves.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { edge ->
        for (on in listOf("checks", "saves")) {
            effects += mapping(
                "kind" to "modifier".text,
                "modifier" to mapping("kind" to "advantage".text, "on" to on.text),
                "duration" to mapping("minutes" to edge.toDouble().number),
            )
        }
    }
    // What else the sentence holds is reported, never guessed at; a gain shared with others is left out.
    val left = mutableListOf<String>()
    if (sharedGain.test(gainSentence.find(text)?.value.orEmpty())) left += "what it gives others"
    val rest = onceOnly.replace(leadSentence.replace(checksSentence.replace(gainSentence.replace(text, ""), ""), ""), "").trimmed()
    if (rest.isNotEmpty()) left += "what follows it"
    return Boon(targeting, effects, left)
}

/** An effect on the bearer, with each part of its text left out. */
internal class OwnEffect(val effect: Value.Mapping, val left: List<String>)

private val firstSentenceBreak = JsRegex("""\.\s""")
private val aimedElsewhere = JsRegex("""\b(?:target|teleports?)\b""")
private val turnsInvisible = JsRegex(
    """^(?:The )?[^.]*?\b(?:(?:has|have|gives (?:itself|herself|himself)) the Invisible condition|magically turn invisible)\b""",
)
private val rider = JsRegex("""\bone creature riding it\b""")
private val flight = JsRegex("""\bcan fly up to half\b""")
private val concentration = JsRegex("""\bConcentration\b|\bconcentration\b""")
private val endsOnAttack = JsRegex("""\b(?:makes an attack roll|attacks|deals damage)\b""")

/** The Invisible condition on itself, until its next turn, while it concentrates, or until it ends it; null where none. */
internal fun invisibleOf(text: String): OwnEffect? {
    val first = firstSentenceBreak.split(text).firstOrNull().orEmpty()
    if (aimedElsewhere.test(first) || !turnsInvisible.test(first)) return null
    val left = mutableListOf<String>()
    if (rider.test(text)) left += "its rider"
    if (flight.test(text)) left += "its flight"
    val duration = if (concentration.test(text)) {
        mapping("concentration" to true.flag, "minutes" to 10.number)
    } else {
        untilIn(text) ?: mapping("text" to "until it ends it".text)
    }
    return OwnEffect(
        mapping(
            "kind" to "applyCondition".text,
            "condition" to "invisible".text,
            "duration" to duration,
            "repeatSave" to false.flag,
            "endsOnDamage" to false.flag,
            ("endsOn" to "attack".text).takeIf { endsOnAttack.test(text) },
        ),
        left,
    )
}
