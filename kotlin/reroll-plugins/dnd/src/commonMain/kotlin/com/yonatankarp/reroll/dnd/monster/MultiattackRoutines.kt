package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.action.KnownAction

private val SENTENCE = Regex("""Multiattack(?: \([^)]*\))?\.? (.*?\.)(?: |$)""")
private val SPACES = Regex("""\s+""")
private val COUNT_WORDS = mapOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6)
private val NUMBERS = COUNT_WORDS.keys.joinToString("|")
private val ROUTINE_BREAK = Regex(""",? or (?:it makes )?(?=(?:$NUMBERS)\b)""", RegexOption.IGNORE_CASE)
private const val NAME = """(?:(?!\battacks?\b)[^,.])+?"""

// A count over names joined by "or", as "one Bite or Tongue attack" or "two Bite, Spear, or Longbow attacks".
private val ALTERNATIVES =
    Regex("""\b(?:$NUMBERS) ((?:$NAME, )*$NAME,? or $NAME) attacks?\b""", RegexOption.IGNORE_CASE)

/** The counted attacks, the others named beside them, and each alternative to a counted one with the one it takes. */
private class Clause(
    val fixed: List<KnownAction.Id>,
    val free: List<KnownAction.Id>,
    val alternatives: Map<KnownAction.Id, KnownAction.Id>,
)

/**
 * The attacks each attack chosen makes, read from the stat block's printed Multiattack sentence, as "one Bite attack
 * and three Claw attacks"; null without one. An attack the sentence doesn't name is made once. Of a routine that
 * leaves room ("two attacks, using Claw or Sting"), the chosen attack and the others it names fill it in turn; of one
 * that leaves none ("two Claw attacks and uses Bite"), each other attack it names is made once beside the counted ones.
 * An attack named as the alternative to a counted one ("one Bite or Tongue attack") is made in its place.
 */
internal fun multiattackRoutines(
    text: String?,
    count: Int,
    attacks: List<Pair<KnownAction.Id, String>>,
): Map<KnownAction.Id, List<KnownAction.Id>>? {
    val sentence = SENTENCE.find(text?.replace(SPACES, " ") ?: return null)?.groupValues?.get(1) ?: return null
    val clauses = sentence.split(ROUTINE_BREAK).map { clause ->
        val fixed = attacks.flatMap { (id, name) ->
            val word = named(name, "($NUMBERS) ").find(clause)?.groupValues?.get(1)
            List(COUNT_WORDS[word?.lowercase()] ?: 0) { id }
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
        Clause(fixed, free, alternatives)
    }
    val routines = attacks.associate { (id, _) ->
        id to routineOf(id, clauses.find { id in it.fixed || id in it.free || id in it.alternatives }, count)
    }.toMutableMap()
    // A "Melee or Ranged" attack is printed twice, and the ranged copy repeats as the melee one does.
    for ((id, name) in attacks) {
        val melee = attacks.find { (_, other) -> "$other (ranged)" == name }?.first ?: continue
        val routine = routines.getValue(melee)
        routines[id] = routine.map { if (it == melee) id else it }
    }
    return routines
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

private fun named(name: String, before: String = ""): Regex =
    Regex("""\b$before${Regex.escape(name)}\b""", RegexOption.IGNORE_CASE)
