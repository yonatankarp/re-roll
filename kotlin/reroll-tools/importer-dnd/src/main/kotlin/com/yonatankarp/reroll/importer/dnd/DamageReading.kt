package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// How the general readers read damage and the limits on it out of an action's sentences.

internal val DAMAGE_TYPE_WORDS = DndWords.damageTypes.joinToString("|")

// A few printings drop the word "damage" at the end of a sentence: "Hit: 7 (1d6 + 4) Slashing."
internal val diceDamage = JsRegex(
    """(?:\d+ \((\d+d\d+)(?:\s*([+−–-])\s*(\d+))?\)|\b(\d+)) ($DAMAGE_TYPE_WORDS)(?: damage|(?=\.(?:\s|$)))""",
    "gi",
)

private val sentenceBreak = JsRegex("""(?<=\.)\s+""")

/** A text cut into its sentences, each ending at a full stop and the white space after it. */
internal fun sentencesOf(text: String): List<String> = sentenceBreak.split(text).map { it.orEmpty() }

// Every hero is Small or Medium, so a limit of Medium or smaller, or anything larger, always holds.
internal const val HERO_SIZES = """(?:(?:Medium|Large|Huge|Gargantuan) or smaller|Medium or Small|Small or Medium)\b"""
private val heroSizeIf = JsRegex("""\bif (?:the )?(?:target|it) is (?:a )?$HERO_SIZES(?!(?: creature)? and\b)(?: creature)?,?""", "gi")
private val heroSizeIs = JsRegex("""\b(?:the )?(?:target|it) is (?:a )?$HERO_SIZES(?: creature)?""", "gi")
private val heroSizeOf = JsRegex("""\b$HERO_SIZES (creatures?)\b""", "gi")

/** [text] without the limits on size every hero meets. */
internal fun withoutSizeLimits(text: String): String =
    heroSizeOf.replace(heroSizeIs.replace(heroSizeIf.replace(text, ""), ""), "$1")

private val sizedLimit = JsRegex("""\b(Medium|Large|Huge|Gargantuan) or smaller\b|\b(?:Medium or Small|Small or Medium)\b""", "i")

/**
 * The largest size a limit in [text] lets through, "Large or smaller" holding for every hero but not for a Huge beast
 * shape; null where there is no such limit.
 */
internal fun largestIn(text: String): String? {
    val sized = sizedLimit.find(text) ?: return null
    return sized.groups[1]?.lowercase() ?: "medium"
}

private val creatureIf = JsRegex("""\bif the target is a creature,""", "gi")
private val moving = JsRegex("""\bmov(?:ed|ing)\b""", "i")
private val sizeLimit = JsRegex("""\bor (?:smaller|larger)\b|\bno larger than\b""", "i")
private val hitPointThreshold = JsRegex("""\bHit Points? or (?:fewer|more)\b|\bBloodied\b""", "i")
private val nestedSaveWords = JsRegex("saving throw|must succeed", "i")
private val ongoing = JsRegex("""\b(?:start|end) of each\b""", "i")
private val otherCondition = JsRegex("""\b(?:if|unless|while|when|whenever|against|otherwise)\b""", "i")

/** Why part of an effect applies only sometimes, in the importer's own words; null where it always applies. */
internal fun limitOn(text: String): String? {
    // Every target in a fight is a creature, so this one always holds.
    val clause = withoutSizeLimits(creatureIf.replace(text, ""))
    return when {
        moving.test(clause) -> "a charge requirement"
        sizeLimit.test(clause) -> "a size limit"
        hitPointThreshold.test(clause) -> "a Hit Point threshold"
        nestedSaveWords.test(clause) -> "a nested save"
        ongoing.test(clause) -> "an ongoing effect"
        otherCondition.test(clause) -> "another condition"
        else -> null
    }
}

private val alternativeAside = JsRegex("""[—–]\s*or\b[^—–]*(?:[—–]\s*|$)""", "g")
private val alternative = JsRegex(""",? or \d""")
private val afterBreak = JsRegex(""",|\s+plus\s""")
private val turnEdge = JsRegex("""\bat the (?:start|end) of\b""", "i")
private val anotherCreature = JsRegex("""\b(?:a|an|another|any|each|one|other|different|second)\s+(?:\w+\s+)?(?:creature|target)\b""", "i")
private val withAdvantage = JsRegex("""\bif the (?:attack (?:roll )?(?:had|was made with)|\w+ had) Advantage\b""", "i")

/**
 * The damage a [sentence] deals, each limit on a part of it told in [left]; dice added only when the attack roll had
 * Advantage go to [advantage] instead.
 */
internal fun damageIn(sentence: String, left: MutableList<String>, advantage: MutableList<String> = mutableListOf()): List<Value> {
    // "…, or 7 (1d8 + 3) Piercing damage if used with two hands" is an alternative, not extra damage.
    val main = alternative.split(alternativeAside.replace(sentence, " ")).firstOrNull().orEmpty()
    val matches = diceDamage.findAll(main).toList()
    return matches.flatMapIndexed { index, match ->
        val previous = matches.getOrNull(index - 1)
        val end = match.range.last + 1
        val before = main.sliced(previous?.let { it.range.last + 1 } ?: 0, match.range.first)
        val after = afterBreak.split(main.sliced(end, matches.getOrNull(index + 1)?.range?.first ?: main.length)).firstOrNull().orEmpty()
        val around = "$before $after"
        val limit = when {
            turnEdge.test(around) -> "an ongoing effect"
            anotherCreature.test(creatureIf.replace(around, "")) -> "damage to another creature"
            else -> limitOn(around)
        }
        val dice = match.groups[1]
        val sign = match.groups[2]
        val bonus = match.groups[3]
        val flat = match.groups[4]
        val type = match.groupValues[5]
        if (limit == "another condition" && !dice.isNullOrEmpty() && bonus.isNullOrEmpty() && withAdvantage.test(around)) {
            advantage += dice
            return@flatMapIndexed emptyList()
        }
        if (limit != null) {
            left += limit
            return@flatMapIndexed emptyList()
        }
        val base = flat ?: if (sign == "+") bonus else bonus?.let { "-$it" }
        listOf(
            mapping(
                "amount" to mapping(
                    dice?.takeIf { it.isNotEmpty() }?.let { "dice" to it.text },
                    base?.takeIf { it.isNotEmpty() }?.let { "bonus" to mapping("base" to it.toDouble().number, "add" to sequence()) },
                ),
                "type" to type.lowercase().text,
            ),
        )
    }
}

/** Damage in any sentence after the first, which holds an action's main damage, told in [left] rather than added. */
internal fun noteLaterDamage(sentences: List<String>, left: MutableList<String>) {
    for (sentence in sentences.drop(1)) {
        if (diceDamage.test(sentence)) left += limitOn(sentence) ?: "extra damage"
    }
}
