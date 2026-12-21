package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A monster's spells become ordinary actions with its own numbers: the lists, the caster's numbers and a spell an
// entry casts are read here, and each spell made an action by the SpellBook.

/**
 * A caster's numbers: its spell save DC, its spell attack bonus, its spellcasting modifier and its caster level ("a
 * 9th-level spellcaster"), each where it is told.
 */
class Caster(val dc: Double?, val toHit: Double?, val mod: Double?, val level: Double? = null)

/** How a spell is cast as an action: the cost it takes (none for the spell's own), and the uses it spends. */
class SpellUse(val cost: List<Value>, val perDay: Double? = null, val resource: String? = null, val recharge: Double? = null)

private val ABILITY_WORDS = abilityByName.keys.joinToString("|")
private val spellcastingAbility = JsRegex("""\b($ABILITY_WORDS) as (?:the|its) spellcasting ability|spellcasting ability is ($ABILITY_WORDS)""", "i")
private val spellToHit = JsRegex("""([+−-]\d+) to hit with spell attacks""")
private val spellSaveDc = JsRegex("""spell save DC (\d+)""", "i")
private val casterLevel = JsRegex("""\b(\d+)(?:st|nd|rd|th)-level spellcaster\b""", "i")

/** "using Wisdom as the spellcasting ability (spell save DC 13, +5 to hit with spell attacks)", with the block's [scores]. */
fun casterIn(text: String, scores: Map<String, Double>, proficiency: Double): Caster {
    // Older books say "its spellcasting ability is Intelligence".
    val ability = spellcastingAbility.find(text)?.groups?.drop(1)?.firstOrNull { !it.isNullOrEmpty() }
    val score = ability?.let { scores[it.sliced(0, 3).lowercase()] }
    val mod = score?.let { kotlin.math.floor((it - 10) / 2) }
    val toHit = spellToHit.find(text)?.groups?.get(1)
    val dc = spellSaveDc.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    return Caster(
        // A block that prints no DC has the usual one.
        dc = dc?.toDouble() ?: mod?.let { 8 + proficiency + it },
        toHit = toHit?.replaceFirst("−", "-")?.toDouble(),
        mod = mod,
        level = casterLevel.find(text)?.groups?.get(1)?.toDouble(),
    )
}

private val finalStopAndSpace = JsRegex("""\.\s*$""")
private val spellBreak = JsRegex(""",(?![^(]*\))|(?<!\bCreate|\bAnimals)\s+or\s+(?![^(]*\))""")

// Commas inside "(level 7 version)" or "(self only)" separate no spells, nor does the "or" of Create or Destroy Water
// or Locate Animals or Plants.
private fun namesIn(list: String): List<String> =
    spellBreak.split(finalStopAndSpace.replace(list, "")).map { it.orEmpty().trimmed() }.filter { it.isNotEmpty() }

// Some books run one list into the next with no break, as in "…, Prestidigitation2/Day Each: …".
private val spellList = JsRegex("""(?:\b|(?<=[a-z)]))(At Will|Cantrips \(at will\)|(\d+)/Day(?: Each)?|(\d)(?:st|nd|rd|th)[- ]level \((\d+) slots?\))\s*:\s*""", "gi")
private val eachWord = JsRegex("each", "i")
private val labelAside = JsRegex("""\s*\(.*$""")

/** Each spell a Spellcasting entry's lists name: "At Will: …", "2/Day Each: …", or an older "1st level (4 slots): …". */
fun spellcastingItems(text: String): List<String> {
    val labels = spellList.findAll(text).toList()
    return labels.flatMapIndexed { index, label -> namesIn(text.sliced(label.range.last + 1, labels.getOrNull(index + 1)?.range?.first ?: text.length)) }
}

/**
 * A Spellcasting entry's spells as actions taking [cost], each list's uses shared as it says (an older slot by every
 * spell of its level), with [caster]'s numbers; what cannot be cast is told in [notes], a spell left out only where
 * another is cast (an entry with none is told whole by its reader).
 */
internal fun spellcastingActions(text: String, cost: List<Value>, caster: Caster, book: SpellBook, notes: MutableList<String>): List<Value.Mapping> {
    val labels = spellList.findAll(text).toList()
    val dropped = mutableListOf<String>()
    val actions = labels.flatMapIndexed { index, label ->
        val list = text.sliced(label.range.last + 1, labels.getOrNull(index + 1)?.range?.first ?: text.length)
        val perDay = label.groups[2]?.takeIf { it.isNotEmpty() }
        val slotLevel = label.groups[3]
        val slots = label.groups[4]?.takeIf { it.isNotEmpty() }
        val each = eachWord.test(label.groupValues[1])
        namesIn(list).mapNotNull { item ->
            val name = labelAside.replace(item, "")
            val use = when {
                perDay != null -> SpellUse(cost, jsNumber(perDay), "day:${if (each) slugOf(name) else "spells-$perDay"}")
                slots != null -> SpellUse(cost, jsNumber(slots), "day:level-${slotLevel.orEmpty()}-slots")
                else -> SpellUse(cost)
            }
            book.spellAction(item, use, caster, notes, dropped)
        }
    }
    return actions.also { if (it.isNotEmpty()) notes += dropped }
}

private val castList = JsRegex(
    """\b(?:casts|to cast|[A-Z]\w+ (?:[A-Z]\w+ )?cast) (.+?)(?:,? (?:using|requiring|with|on|targeting|twice|at|in response)\b|\.(?:\s|$)|$)""",
)

/** "It casts Bless, Dispel Magic, or Healing Word, using …", or "uses Spellcasting to cast Fear": each spell named. */
fun castItems(text: String): List<String> = namesIn(castList.find(text)?.groups?.get(1).orEmpty())

/**
 * Each spell [text] casts as an action of [use], the options sharing one recharge, which only the first rolls for. A
 * spell left out is told where another is cast; where none is, the entry's reader tells the entry whole.
 */
internal fun castActions(text: String, use: SpellUse, caster: Caster, book: SpellBook, notes: MutableList<String>): List<Value.Mapping> {
    var recharge = use.recharge
    val dropped = mutableListOf<String>()
    val actions = castItems(text).mapNotNull { item ->
        val action = book.spellAction(item, SpellUse(use.cost, use.perDay, use.resource, recharge), caster, notes, dropped) ?: return@mapNotNull null
        recharge = null
        action
    }
    return actions.also { if (it.isNotEmpty()) notes += dropped }
}
