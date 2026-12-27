package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// Legendary actions, Legendary Resistance and lair actions, read from a stat block's paragraphs as plain text.

private val sectionLine = JsRegex("""^(traits|actions|bonus actions|reactions|legendary actions|lair actions|mythic actions)$""", "i")
private val COUNT = """\d+|$NUMBER"""
private val legendaryResistance = JsRegex("""^Legendary Resistance \((\d+)/Day(?:,? or (\d+)/Day in (?:Lair|Domain))?\)""", "i")
private val legendaryUses = JsRegex("""Legendary Action Uses:?\s*(\d+)(?:\s*\((\d+) in (?:Lair|Domain)\))?""", "i")
private val olderLegendaryUses = JsRegex("""can take ($COUNT) legendary actions""", "i")
private val namedEntry = JsRegex("""^([^.:]{1,60})\.\s+(.+)$""", "s")
private val castSentence = JsRegex("""[^.]*\bcasts?\b[^.]*\.""")
private val fliesHalf = JsRegex("""\bcan fly up to half \w+ Fly Speed\b""")
private val onceOnly = JsRegex("""[^.]*can’?'?t take this action again[^.]*\.\s*""")
private val andMore = JsRegex(""", and (?!(?:it|he|she) can fly up to half)""")
private val costsActions = JsRegex("""\(Costs (\d+) Actions\)""", "i")
private val oncePerRound = JsRegex("""again until the start of \w+ next turn""", "i")
private val movesHalf = JsRegex("""\bmoves? up to half \w+ Speed\b""", "i")

/** A stat block's legendary and lair actions and Legendary Resistance as the entry's values, with notes on the rest. */
internal class Legendary(val fields: List<Pair<String, Value>>, val notes: List<String>)

private fun costOfLabel(label: String): Value = (costsActions.find(label)?.groups?.get(1)?.let(::jsNumber) ?: 1.0).number

/**
 * The legendary actions, Legendary Resistance and lair actions [lines] print, each read by the general readers, as
 * one of [actionNames] made, as a spell [cast] casts or as a one-of-a-kind legendary action.
 */
internal fun legendaryOf(lines: List<String>, actionNames: List<String>, cast: ((String) -> List<Value.Mapping>)?): Legendary {
    val fields = mutableListOf<Pair<String, Value>>()
    val notes = mutableListOf<String>()
    val legendary = mutableListOf<Value>()
    val lair = mutableListOf<Value>()
    var uses: List<Pair<String, Value>>? = null
    var section = ""
    for (raw in lines) {
        val line = raw.trimmed()
        if (sectionLine.test(line)) {
            section = line.lowercase()
            continue
        }
        val resist = legendaryResistance.find(line)
        if (resist != null) {
            fields += "legendaryResistance" to mapping(
                "perDay" to jsNumber(resist.groupValues[1]).number,
                resist.groups[2]?.takeIf { it.isNotEmpty() }?.let { "inLair" to jsNumber(it).number },
            )
            continue
        }
        if (section != "legendary actions" && section != "lair actions") continue
        val count = legendaryUses.find(line) ?: olderLegendaryUses.find(line)
        if (section == "legendary actions" && count != null) {
            uses = listOfNotNull(
                "uses" to countIn(count.groups[1] ?: "0").number,
                count.groups.getOrNull(2)?.takeIf { it.isNotEmpty() }?.let { "usesInLair" to jsNumber(it).number },
            )
            continue
        }
        val entry = namedEntry.find(line) ?: continue
        val label = entry.groupValues[1]
        val text = entry.groupValues[2]
        val name = nameOfLabel(label)
        val left = mutableListOf<String>()
        val parsed = parseSave(text, left) ?: parseAttack(text, left)
        val activation = parsed?.let { Value.Mapping(listOf("cost" to sequence()) + it.fields.entries) }
        if (section == "lair actions") {
            if (activation != null) lair += mapping("name" to name.text, "activation" to activation) else notes += "not automated: lair action $name"
            continue
        }
        val made = if (activation != null) emptyList() else actionsMade(text, actionNames, left)
        val spells = if (activation != null || made.isNotEmpty()) emptyList() else cast?.invoke(text).orEmpty()
        if (spells.isNotEmpty()) {
            val sentence = castSentence.find(text)?.value.orEmpty()
            // "it can fly up to half its Fly Speed" moves it as half its Speed does.
            val flies = fliesHalf.test(sentence)
            val rest = onceOnly.replace(text.replaceFirst(sentence, ""), "").trimmed()
            if (rest.isNotEmpty() || andMore.test(sentence)) notes += "partial: $name: left out what follows it"
            for (spell in spells) {
                legendary += mapping(
                    "name" to (if (spells.size > 1) "$name (${spell.textAt("name").orEmpty()})" else name).text,
                    "cost" to costOfLabel(label),
                    "oncePerRound" to oncePerRound.test(text).flag,
                    "moves" to flies.flag,
                    "activation" to ((spell["activation"] as? Value.Mapping) ?: mapping()).with("cost" to sequence()),
                )
            }
            continue
        }
        val move = if (activation != null || made.isNotEmpty()) null else teleportOf(text)
        if (move != null && move.rest.isNotEmpty()) left += "what follows it"
        if (move?.others == true) left += "teleporting a willing creature"
        val own = move?.let {
            mapping(
                "cost" to sequence(),
                "targeting" to mapping("self" to true.flag),
                "resolution" to mapping(
                    "kind" to "automatic".text,
                    "damage" to sequence(),
                    "effects" to sequence(mapping("kind" to "teleport".text, "feet" to it.feet.number, "movement" to it.movement.number)),
                ),
            )
        } ?: activation
        val special = if (own != null || made.isNotEmpty()) null else oneOffLegendary(text, actionNames, generalReaders)
        if (special != null) left += special.left
        if (own == null && special == null && made.isEmpty()) {
            notes += "not automated: legendary action $name"
            continue
        }
        left.distinct().forEach { notes += "partial: $name: left out $it" }
        legendary += mapping(
            "name" to name.text,
            "cost" to costOfLabel(label),
            "oncePerRound" to oncePerRound.test(text).flag,
            "moves" to movesHalf.test(text).flag,
            when {
                own != null -> "activation" to own
                special != null -> "activation" to special.activation
                else -> "makes" to Value.Sequence(made.map { it.text })
            },
        )
    }
    val counted = uses
    if (counted != null && legendary.isNotEmpty()) fields += "legendary" to Value.Mapping(counted + ("actions" to Value.Sequence(legendary)))
    if (lair.isNotEmpty()) fields += "lairActions" to Value.Sequence(lair)
    return Legendary(fields, notes)
}

private val choiceBreak = JsRegex(""",\s+(?:or\s+)?|\s+or\s+""")
private val attacksMade = JsRegex("""\b($COUNT|a|an) ((?:[^.,;]+?, )+or [^.,;]+?|[^.,;]+?) attacks?\b""", "gi")
private val regexSpecials = JsRegex("""[.*+?^${'$'}{}()|\[\]\\]""", "g")

/**
 * The monster's own actions a legendary action takes, by name: "makes two Bite attacks", "makes one Rotting Fist or
 * Channel Negative Energy attack", "uses Dreadful Glare". Of a choice, the first printed is taken, told in [left].
 */
private fun actionsMade(text: String, names: List<String>, left: MutableList<String>): List<String> {
    fun named(phrase: String) = names.firstOrNull { it.lowercase() == phrase.trimmed().lowercase() }
    val made = mutableListOf<String>()
    for (match in attacksMade.findAll(text)) {
        // "one Claw, Mace, or Tail attack" is a choice of three.
        val choices = choiceBreak.split(match.groupValues[2]).map { it.orEmpty() }
        val name = choices.firstNotNullOfOrNull(::named) ?: continue
        if (choices.size > 1) left += "a choice of attack"
        val word = match.groupValues[1].lowercase()
        repeat(if (word == "a" || word == "an") 1 else countIn(word).toInt()) { made += name }
    }
    for (name in names) {
        if (JsRegex("""\buses (?:its )?${regexSpecials.replace(name, "\\$&")}\b""", "i").test(text)) made += name
    }
    return made
}

/** A move a teleport or a jump makes: how far, the movement it spends, what follows it, and whether it takes others. */
internal class Move(val feet: Double, val movement: Double, val rest: String, val others: Boolean = false)

private val teleports = JsRegex(
    """^(?:The )?[^.]*? (?:magically )?teleports(?:, along with any equipment (?:it|he|she|they) (?:is|are) wearing (?:or|and) carrying,)?( itself or a willing (?:creature|demon|devil|ally) [^.]*?|, along with a willing creature [^,]+,)? up to (\d+) feet to an unoccupied space (?:that )?(?:it|he|she|they|the [^.]+?) can see(?:[.,]| and)\s*(.*)$""",
    "s",
)
private val teleportsNear = JsRegex(
    """^(?:The )?[^.]*? (?:magically )?teleports to an unoccupied space (?:it|he|she|they) can see within (\d+) feet(?: of (?:itself|himself|herself|themselves))?(?:[.,]| and)\s*(.*)$""",
    "s",
)
private val jumps = JsRegex("""^The [^.]*? jumps up to (\d+) feet by spending (\d+) feet of movement\.\s*(.*)$""", "s")
private val mistyStep = JsRegex("""\bcasts (?:the )?Misty Step\b""")

/**
 * A teleport, "teleports up to 30 feet to an unoccupied space it can see", a jump that spends movement, or "casts
 * Misty Step" while no book gives that spell a play; null where the text is none of these.
 */
internal fun teleportOf(text: String): Move? {
    val trimmed = text.trimmed()
    teleports.find(trimmed)?.let { return Move(jsNumber(it.groupValues[2]), 0.0, it.groupValues[3], !it.groups[1].isNullOrEmpty()) }
    teleportsNear.find(trimmed)?.let { return Move(jsNumber(it.groupValues[1]), 0.0, it.groupValues[2]) }
    jumps.find(trimmed)?.let { return Move(jsNumber(it.groupValues[1]), jsNumber(it.groupValues[2]), it.groupValues[3]) }
    return if (mistyStep.test(text)) Move(30.0, 0.0, "") else null
}

/** The general readers of a save and an attack, as the readers of one-of-a-kind entries take them. */
internal val generalReaders = Readers(::parseSave, ::parseAttack)
