package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The words the readers of one-of-a-kind entries share: a damage type, a condition or a count as a stat block prints
// it, and an amount of dice.

/** The damage type [word] names, in any case; null where it names none. */
internal fun damageTypeOf(word: String?): String? = DndWords.damageTypes.firstOrNull { it == word?.lowercase() }

private val typeWords = DndWords.damageTypes.associateWith { JsRegex("""\b$it\b""", "i") }

/** The damage types [text] names anywhere, in the order the content lists them. */
internal fun damageTypesNamedIn(text: String): List<String> = DndWords.damageTypes.filter { typeWords.getValue(it).test(text) }

/** The condition [word] names, in any case; null where it names none. */
internal fun conditionOf(word: String?): String? = DndWords.conditions.firstOrNull { it == word?.lowercase() }

/** A flat amount of [value]. */
internal fun flat(value: Double): Value.Mapping = mapping("bonus" to mapping("base" to value.number, "add" to sequence()))

private val printedDice = JsRegex("""\((\d+d\d+)(?:\s*([+−-])\s*(\d+))?\)""")
private val firstNumber = JsRegex("""\d+""")

/** "16 (2d10 + 5)" as its dice and bonus, or a bare number as a flat amount. */
internal fun amountIn(printed: String): Value.Mapping {
    val match = printedDice.find(printed) ?: return flat(firstNumber.find(printed)?.value?.toDouble() ?: 0.0)
    val plus = match.groups[3]
    return mapping(
        "dice" to match.groupValues[1].text,
        plus?.takeIf { it.isNotEmpty() }?.let {
            "bonus" to mapping("base" to (it.toDouble() * if (match.groups[2] == "+") 1 else -1).number, "add" to sequence())
        },
    )
}

private val COUNTS = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")
private val digits = JsRegex("""^\d+$""")

/** The count [word] names, as a word up to ten or in digits; null where it names none. */
internal fun countOf(word: String?): Double? = when {
    word == null -> null
    word.lowercase() in COUNTS -> (COUNTS.indexOf(word.lowercase()) + 1).toDouble()
    digits.test(word) -> word.toDouble()
    else -> null
}

/** Targeting the bearer itself, one value however often an entry places it. */
internal val SELF_TARGET: Value.Mapping = mapping("self" to true.flag)

/** A resolution that lands without a roll. */
internal fun automaticOf(effects: List<Value>, damage: List<Value> = emptyList()): Value.Mapping =
    mapping("kind" to "automatic".text, "damage" to Value.Sequence(damage), "effects" to Value.Sequence(effects))

private val untilTurn = JsRegex("""\buntil the (start|end) of ([^.;]*?)\s*next turn\b""", "i")
private val theirTurn = JsRegex("""^(?:its|the target[’']s|their)$""", "i")

/** "until the start of the giant's next turn" or "of its next turn", from the bearer's side; null where none is told. */
internal fun untilIn(text: String): Value.Mapping? {
    val match = untilTurn.find(text) ?: return null
    val edge = match.groupValues[1]
    if (edge.isEmpty()) return null
    val theirs = theirTurn.test(match.groupValues[2].trimmed())
    val start = edge.lowercase() == "start"
    val until = when {
        theirs && start -> "itsNextTurnStart"
        theirs -> "itsNextTurnEnd"
        start -> "yourNextTurnStart"
        else -> "yourNextTurnEnd"
    }
    return mapping("until" to until.text)
}

/** A mark another action looks for, lasting as [text] tells. */
internal fun markOf(text: String): Value.Mapping = mapping(
    "kind" to "modifier".text,
    "modifier" to mapping("kind" to "mark".text),
    "duration" to (untilIn(text) ?: mapping("text" to "until it ends".text)),
)
