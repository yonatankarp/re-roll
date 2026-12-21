package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.action.KnownAction

private val SPACES = Regex("""\s+""")
private const val SOFT_HYPHEN = "\u00AD"
private val COUNT_WORDS = mapOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6)
private val NUMBERS = COUNT_WORDS.keys.joinToString("|")
private const val OWNER = "(?:its|his|her|their)"

// A sentence going on with the Multiattack: an attack it also makes, or one it can make in place of others.
private const val GOING_ON = """(?:(?:It|He|She|They|The [^ .]+) (?:also|can replace)\b|One (?:of the )?attacks? can be replaced)"""
private val SENTENCE = Regex("""Multiattack(?: \([^)]*\))?\. (.*?\.)((?: $GOING_ON[^.]*\.)*)(?: |$)""")
private val ROUTINE_BREAK =
    Regex(""",? or (?:it makes )?(?=(?:$NUMBERS)\b)|,? or (?=(?:it )?uses\b)""", RegexOption.IGNORE_CASE)
private const val NAME = """(?:(?!\battacks?\b|\band\b)[^,.])+?"""

// A count over names joined by "or", as "one Bite or Tongue attack", "two Bite, Spear, or Longbow attacks" or "one
// hoof or club".
private val ALTERNATIVES =
    Regex("""\b(?:$NUMBERS) ((?:$NAME, )*$NAME,? or $NAME)(?: attacks?\b|(?=[,.]))""", RegexOption.IGNORE_CASE)

// The older wording, its counts before the weapon it attacks with, read as the newer: "three attacks with its horns"
// as "three horns", "one with its fang and two with its talons" as "one fang and two talons", "attacks three times
// with her sabre, or twice with her axes" as "attacks three sabre, or two axes", and "two attacks, only one of
// which can be a sting attack" as "two attacks, one sting attack".
private val OLDER_WORDING = listOf(
    Regex("""\b($NUMBERS) times with $OWNER """, RegexOption.IGNORE_CASE) to "$1 ",
    Regex("""\btwice with $OWNER """, RegexOption.IGNORE_CASE) to "two ",
    Regex("""\b($NUMBERS) (?:attacks? )?with $OWNER """, RegexOption.IGNORE_CASE) to "$1 ",
    Regex("""\b(?:only )?one of which can be (?:an? |with $OWNER )?""", RegexOption.IGNORE_CASE) to "one ",
)

// How many of a routine's attacks another can replace: one ("the" one), two, or any of them.
private val REPLACED = Regex("""\breplace (one|two|any|the)\b|^(One) (?:of the )?attacks? can be replaced""")

/** The counted attacks, the others named beside them, and each alternative to a counted one with the one it takes. */
private class Clause(
    val fixed: List<KnownAction.Id>,
    val free: List<KnownAction.Id>,
    val alternatives: Map<KnownAction.Id, KnownAction.Id>,
) {
    val named: Set<KnownAction.Id> get() = fixed.toSet() + free + alternatives.keys
}

/**
 * The attacks each attack chosen makes, read from the stat block's printed Multiattack sentence, as "one Bite attack
 * and three Claw attacks"; null without one. An attack the sentence doesn't name is made once. A count is read before
 * an attack's name ("two Claw attacks", in the older wording "two with its claws") or after it ("uses Antennae
 * twice"). Of a routine that leaves room ("two attacks, using Claw or Sting"), the chosen attack and the others it
 * names fill it in turn; of one that leaves none ("two Claw attacks and uses Bite"), each other attack it names is
 * made once beside the counted ones. An attack named as the alternative to a counted one ("one Bite or Tongue attack")
 * is made in its place. A sentence after it saying what the Multiattack also makes ("It also makes two Lash attacks")
 * adds to each routine, and an attack another sentence says can replace the first routine's ("It can replace one
 * attack with a Bite attack") is made in place of as many of its last attacks, or of each where it can replace any.
 */
internal fun multiattackRoutines(
    text: String?,
    count: Int,
    attacks: List<Pair<KnownAction.Id, String>>,
): Map<KnownAction.Id, List<KnownAction.Id>>? {
    val found = SENTENCE.find(text?.replace(SPACES, " ")?.replace(SOFT_HYPHEN, "") ?: return null) ?: return null
    val goingOn = found.groupValues[2].split(". ").map { it.trim().removeSuffix(".") }.filter { it.isNotEmpty() }
    val also = goingOn.filter { REPLACED.find(it) == null }.joinToString("") { " $it" }
    val sentence = OLDER_WORDING.fold(found.groupValues[1]) { read, (older, newer) -> older.replace(read, newer) }
    val clauses = sentence.split(ROUTINE_BREAK).map { clauseOf(it + also, attacks) }
    val routines = attacks.associate { (id, _) ->
        id to routineOf(id, clauses.find { id in it.named }, count)
    }.toMutableMap()
    routines += replacements(goingOn, clauses, count, attacks)
    // A "Melee or Ranged" attack is printed twice, and the ranged copy repeats as the melee one does.
    for ((id, name) in attacks) {
        val melee = attacks.find { (_, other) -> "$other (ranged)" == name }?.first ?: continue
        val routine = routines.getValue(melee)
        routines[id] = routine.map { if (it == melee) id else it }
    }
    return routines
}

private fun clauseOf(clause: String, attacks: List<Pair<KnownAction.Id, String>>): Clause {
    val fixed = attacks.flatMap { (id, name) ->
        val before = named(name, before = "($NUMBERS) ").find(clause)?.groupValues?.get(1)
        val after = named(name, after = """ (?:($NUMBERS) times|(twice))\b""").find(clause)?.groupValues
        val times = COUNT_WORDS[before?.lowercase()] ?: COUNT_WORDS[after?.get(1)?.lowercase()]
            ?: if (after?.get(2).isNullOrEmpty()) 0 else 2
        List(times) { id }
    }
    val alternatives = ALTERNATIVES.findAll(clause).flatMap { match ->
        val run = match.groupValues[1]
        val inRun = attacks.filter { (_, name) -> named(name).containsMatchIn(run) }
        val counted = inRun.find { (_, name) -> named(name).find(run)?.range?.first == 0 }?.first
            ?: return@flatMap emptyList()
        inRun.map { it.first }.filter { it != counted }.map { it to counted }
    }.toMap()
    val free = attacks.filter { (id, name) ->
        id !in fixed && id !in alternatives && named(name).containsMatchIn(clause)
    }.map { it.first }
    return Clause(fixed, free, alternatives)
}

// The routine of each attack that a sentence going on with the Multiattack says can replace the first routine's, and
// that no routine names already: that routine with as many of its last attacks replaced, or all where it replaces any.
private fun replacements(
    goingOn: List<String>,
    clauses: List<Clause>,
    count: Int,
    attacks: List<Pair<KnownAction.Id, String>>,
): Map<KnownAction.Id, List<KnownAction.Id>> {
    val first = clauses.first()
    val base = (first.fixed + first.free).firstOrNull()?.let { routineOf(it, first, count) } ?: return emptyMap()
    val named = clauses.flatMap { it.named }.toSet()
    return goingOn.flatMap { sentence ->
        val quantity = REPLACED.find(sentence)?.groupValues?.drop(1)?.first { it.isNotEmpty() }?.lowercase()
            ?: return@flatMap emptyList()
        val replaced = if (quantity == "the") 1 else COUNT_WORDS[quantity] ?: base.size
        // An attack it names as the one replaced is one the routine names already.
        attacks.filter { (id, name) -> id !in named && named(name).containsMatchIn(sentence) }
            .map { (id, _) -> id to base.dropLast(replaced) + List(minOf(replaced, base.size)) { id } }
    }.toMap()
}

private fun routineOf(id: KnownAction.Id, clause: Clause?, count: Int): List<KnownAction.Id> {
    if (clause == null) return listOf(id)
    val replaced = clause.alternatives[id]
    val fixed = clause.fixed.map { if (it == replaced) id else it }
    val free = clause.free
    if (fixed.isEmpty()) return List(count) { id }
    val room = count - fixed.size
    if (room <= 0 || free.isEmpty()) return fixed + free
    val start = maxOf(0, free.indexOf(id))
    return fixed + List(room) { index -> free[(start + index) % free.size] }
}

// A name read as a whole word, in the singular or the plural, with what is read [before] and [after] it.
private fun named(name: String, before: String = "", after: String = ""): Regex =
    Regex("""(?<!\w)$before${Regex.escape(name)}(?:e?s)?\b$after""", RegexOption.IGNORE_CASE)
