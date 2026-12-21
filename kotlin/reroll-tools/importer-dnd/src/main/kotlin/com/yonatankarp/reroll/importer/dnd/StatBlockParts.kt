package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The parts of a stat block the monster parser reads before its entries: counts, rows of abilities, an entry's
// label and text, and the options folded under an entry.

internal val NUMBER_WORDS = listOf("one", "two", "three", "four", "five", "six")
internal val NUMBER = NUMBER_WORDS.joinToString("|")

/** The number [word] names, a word up to six or digits as a page's number reads; NaN where it names none. */
internal fun countIn(word: String): Double =
    NUMBER_WORDS.indexOf(word.lowercase()).takeIf { it >= 0 }?.let { it + 1.0 } ?: jsNumber(word)

private val numeral = JsRegex("""^[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?$""")
private val infinity = JsRegex("^[+-]?Infinity$")
private val radixNumeral = JsRegex("^0([xXbBoO])([0-9a-fA-F]+)$")

/**
 * [text] read as a number the way a page's script reads one: empty as 0, a decimal, `Infinity` with its sign, or an
 * unsigned hexadecimal (`0x`), binary (`0b`) or octal (`0o`) integer; anything else as NaN.
 */
internal fun jsNumber(text: String): Double {
    val trimmed = text.trimmed()
    val radix = radixNumeral.find(trimmed)
    return when {
        trimmed.isEmpty() -> 0.0
        numeral.test(trimmed) -> trimmed.toDouble()
        infinity.test(trimmed) -> if (trimmed.startsWith("-")) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        radix != null -> {
            val base = when (radix.groupValues[1].lowercase()) {
                "x" -> 16
                "b" -> 2
                else -> 8
            }
            radix.groupValues[2].toBigIntegerOrNull(base)?.toDouble() ?: Double.NaN
        }
        else -> Double.NaN
    }
}

/** The Proficiency Bonus a challenge rating gives: +2 up to CR 4, one more for every 4 after. */
fun proficiencyFor(challenge: String?): Double {
    val parts = (challenge ?: "0").split("/")
    val rating = jsNumber(parts.getOrElse(0) { "0" }) / jsNumber(parts.getOrElse(1) { "1" })
    return if (rating < 1) 2.0 else kotlin.math.floor((rating - 1) / 4) + 2
}

private val alsoMakes = JsRegex("""\balso makes\b""", "i")
private val limitedOf = JsRegex(""",?\s+(?:only\s+)?(?:one|two) of which\b[^.;]*""", "gi")
private val otherRoutine = JsRegex(""",?\s+or\s+(?:it\s+)?(?:(?:makes\s+)?(?=(?:$NUMBER|twice)\b)|uses\b)""")
private val countedAttacks = JsRegex("""\b($NUMBER)\b(?:(?!\b(?:$NUMBER)\b)[^.;])*?\b(?:attacks?|times)\b""", "gi")
private val twiceWord = JsRegex("""\btwice\b""", "gi")
private val attackWord = JsRegex("""\battacks?\b""", "i")

/** How many attacks a Multiattack makes; null where the count depends on something else, such as a spell's level. */
internal fun multiattackCount(text: String): Double? {
    // "It uses Blinding Rot, if available. It also makes two Whip attacks." counts the second sentence too.
    val sentences = sentencesOf(text)
    val first = limitedOf.replace((listOf(sentences.firstOrNull().orEmpty()) + sentences.drop(1).filter { alsoMakes.test(it) }).joinToString(" "), "")
    // "…, or it makes three Y attacks" and "…, or it uses Eye Ray three times" are other routines, not more attacks.
    val routine = otherRoutine.split(first).firstOrNull().orEmpty()
    val counts = countedAttacks.findAll(routine).map { (NUMBER_WORDS.indexOf(it.groupValues[1].lowercase()) + 1).toDouble() }.toList()
    // "uses Eye Rays twice" counts as "three times" does.
    val twice = twiceWord.findAll(routine).map { 2.0 }.toList()
    if (counts.isEmpty() && twice.isEmpty()) return if (attackWord.test(routine)) null else 1.0
    return (counts + twice).sum()
}

private val breathOption = JsRegex("""(?:^|\s)((?:[A-Z][\w’'-]* )+Breath)\.\s+(?=(?:${abilityByName.keys.joinToString("|")}) Saving Throw:)""")

/** "Breath Weapons (Recharge 5–6). … Fire Breath. Dexterity Saving Throw: … Cold Breath. …" as several actions. */
internal fun optionsIn(label: String, text: String): List<EntryOption> {
    val parts = breathOption.split(text).drop(1).map { it.orEmpty() }
    if (parts.isEmpty()) return listOf(EntryOption(label, text))
    return parts.indices.filter { it % 2 == 0 }.map { EntryOption(parts[it], parts.getOrElse(it + 1) { "" }) }
}

private val abilityRow = JsRegex("""<tr[^>]*>\s*<t[hd][^>]*>(?:<strong>)?([^<]+)(?:</strong>)?</t[hd]>((?:\s*<td[^>]*>[^<]*</td>){3})""", "g")
private val abilityCell = JsRegex("""<td[^>]*>([^<]*)</td>""", "g")
private val minusSigns = JsRegex("[−–]", "g")
private val olderScore = JsRegex("""ability-scores-heading"[^>]*>([^<]+)<[\s\S]*?ability-scores-score"[^>]*>\s*(\d+)""", "g")

/** Each ability's row of a stat block by its name in lower case: its score, its modifier and its save where printed. */
internal fun abilityRows(block: String): Map<String, List<Double>> {
    val rows = linkedMapOf<String, List<Double>>()
    // Some books put the ability name in a heading cell, and others in a plain one, which may be bold.
    for (row in abilityRow.findAll(block)) {
        // A minus is printed as "−" or as an en dash "–".
        val cells = abilityCell.findAll(row.groupValues[2]).map { jsNumber(minusSigns.replace(it.groupValues[1], "-")) }.toList()
        rows[row.groupValues[1].trimmed().lowercase()] = cells
    }
    // Older books have no save column, so their saves come from a line of their own.
    for (stat in olderScore.findAll(block)) rows[stat.groupValues[1].trimmed().lowercase()] = listOf(jsNumber(stat.groupValues[2]))
    return rows
}

/** An entry of a stat block: its label and its text. */
internal class StatEntry(val label: String, val text: String)

private val strongEm = JsRegex("""^\s*<strong><em>([\s\S]*?)</em>([^<]*)</strong>([\s\S]*)$""")
private val emStrong = JsRegex("""^\s*<em><strong>([\s\S]*?)</strong>()([\s\S]*)$""")
private val finalStop = JsRegex("""\.$""")
private val leadingStops = JsRegex("""^[.\s]+""")
private val openAside = JsRegex("""\([^)]*$""")
private val spilledRecharge = JsRegex("""^(\d(?:[–-]\d)?\))\.?\s*""")

/**
 * The label and text of a paragraph's entry, as books close a label in several ways ("<em>Gore.</em>", "<em>Gore</em>.",
 * "<em>Gaze (Recharge</em> 5–6)."); null where the paragraph is no entry.
 */
internal fun entryOf(inner: String): StatEntry? {
    val match = strongEm.find(inner) ?: emStrong.find(inner) ?: return null
    val label = finalStop.replace(plainText(match.groupValues[1] + match.groupValues[2]), "")
    val text = leadingStops.replace(plainText(match.groupValues[3]), "")
    val spilled = if (openAside.test(label)) spilledRecharge.find(text) else null
    return if (spilled != null) StatEntry("$label ${spilled.groupValues[1]}", text.sliced(spilled.value.length)) else StatEntry(label, text)
}

private val typeChoice = JsRegex("""\) ($DAMAGE_TYPE_WORDS)(?:(?:,| or)+ (?:$DAMAGE_TYPE_WORDS))+ damage""", "gi")
private val typeChosenAfter = JsRegex("""\) damage [^.:]*: ($DAMAGE_TYPE_WORDS)\b[^.]*""", "gi")

/**
 * "(1d8 + 3) Necrotic or Radiant damage", or "(6d6 + 4) damage of a type chosen by it: Acid, Cold or Fire": a
 * resolution holds one type, so the first printed stands in for the choice, told in [left].
 */
internal fun withFirstChosenType(text: String, left: MutableList<String>): String {
    val chosen = typeChosenAfter.replace(typeChoice.replace(text, ") $1 damage"), ") $1 damage")
    if (chosen != text) left += "a choice of damage type"
    return chosen
}

private val rechargeLabel = JsRegex("""\(Recharge (\d)""")

/** "(Recharge 5–6)" as the lowest roll that brings it back; null where the label gives none. */
internal fun rechargeOf(label: String): Double? = rechargeLabel.find(label)?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.toDouble()

private val foldedList = JsRegex("""</p>\s*<(ol|ul)\b[^>]*>([\s\S]*?)</\1>""", "g")
private val listItem = JsRegex("""<li\b[^>]*>([\s\S]*?)</li>""", "g")

/** A list printed under an entry joined to that entry's text as "• Name. text" items. */
internal fun listsFolded(block: String): String = foldedList.replace(block) { match -> "${listItem.replace(match.groupValues[2], " • $1")}</p>" }

/** A paragraph of a stat block: its attributes and what it holds. */
internal class Paragraph(val attributes: String, var inner: String)

private val NOT_AN_OPTION = JsRegex("""^(?:Multiattack|(?:Innate )?Spellcasting|Magic Resistance|Legendary Resistance)\b""")
internal val sectionHeading = JsRegex("monster-header|Stat-Block-Heading")
private val numberedLine = JsRegex("""^\d+: [A-Z]""")
private val onlyLabel = JsRegex("""\((?:\w+ )?Only\)$""")
private val orderLabel = JsRegex("""^(?:First|Second|Third|Fourth|Fifth)\b""")
private val anyLabel = JsRegex(".")
private val ownAction = JsRegex("""Attack(?: Roll)?:|Saving Throw:|\bcasts\b""")
private val limitedLabel = JsRegex("""\((?:Recharge|\d+/Day)""")
private val endsInColon = JsRegex(""":\s*$""")
private val optionsFollow = JsRegex("""\bone of the following effects\b|\bas detailed below\b|\bsubjected to [^.:]+ effect:\s*$""", "i")

/**
 * The paragraphs with entries printed after one that ends in "the following effects:" folded into it as its options
 * ("• Name. text"), until the section ends or the options' kind of label does; "1: Insect Hive. …" printed as a
 * paragraph of its own joins it too.
 */
internal fun foldedOptions(found: List<Paragraph>): List<Paragraph> {
    val out = mutableListOf<Paragraph>()
    var parent: Paragraph? = null
    var kind: JsRegex? = null
    for (source in found) {
        // Each is a paragraph of its own, so folding an option into it leaves the paragraphs as printed alone.
        val item = Paragraph(source.attributes, source.inner)
        val header = sectionHeading.test(item.attributes)
        val entry = if (header) null else entryOf(item.inner)
        val open = parent
        if (open != null && !header && entry == null && numberedLine.test(plainText(item.inner))) {
            open.inner = "${open.inner} ${item.inner}"
            continue
        }
        if (open != null && entry != null && !NOT_AN_OPTION.test(entry.label)) {
            val options = kind ?: when {
                onlyLabel.test(entry.label) -> onlyLabel
                orderLabel.test(entry.label) -> orderLabel
                else -> anyLabel
            }
            kind = options
            // An attack, a save, a spell or a limited use of its own is the next action, not an option.
            val own = options === anyLabel && (ownAction.test(entry.text) || limitedLabel.test(entry.label))
            if (!own && options.test(entry.label)) {
                open.inner = "${open.inner} • ${item.inner}"
                continue
            }
        }
        parent = null
        kind = null
        out += item
        if (entry != null && !NOT_AN_OPTION.test(entry.label) && endsInColon.test(entry.text) && optionsFollow.test(entry.text)) parent = item
    }
    return out
}

private val variantOptions = JsRegex("""^(.*?)(?:\s*[^.:]*\b[Oo]ne of the following effects(?: occurs)?:)\s*(•.*)$""", "s")
private val variantLabels = JsRegex("""\((?:\w+ )?Only\)\.""")
private val playedOption = JsRegex("""•\s*[^.•]*\($VARIANT Only\)\.\s*([^•]*)""")

/** "• Captivated (Forager Only). … • Fearful (Hunter Only). …": the played variant's option stands in for the list. */
internal fun playedVariant(label: String, text: String, notes: MutableList<String>): String {
    val options = variantOptions.find(text)
    if (options == null || !variantLabels.test(options.groupValues[2])) return text
    val chosen = playedOption.find(options.groupValues[2])?.groups?.get(1)
    notes += "partial: ${nameOfLabel(label)}: left out the other variants' effects"
    return if (!chosen.isNullOrEmpty()) "${options.groupValues[1]} ${chosen.trimmed()}" else options.groupValues[1]
}

private val ownSize = JsRegex("""\bis (?:the [^,.]*?[’']s|its) size or smaller\b""", "gi")

/** [text] with "the monster's size or smaller" read as Medium or smaller, which every hero is, where it is Medium or larger. */
internal fun withOwnSize(text: String, size: String?): String =
    if (DndWords.sizes.indexOf(size.orEmpty()) >= DndWords.sizes.indexOf("medium")) ownSize.replace(text, "is Medium or smaller") else text

/** An activation's cost for an entry of [section]. */
internal fun costOf(section: String): Value.Text = (if (section == "bonus actions") "bonusAction" else "action").text
