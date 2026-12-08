package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.action.KnownAction

private val SENTENCE = Regex("""Multiattack(?: \([^)]*\))?\.? (.*?\.)(?: |$)""")
private val SPACES = Regex("""\s+""")
private val COUNT_WORDS = mapOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6)
private val NUMBERS = COUNT_WORDS.keys.joinToString("|")
private val ROUTINE_BREAK = Regex(""",? or (?:it makes )?(?=(?:$NUMBERS)\b)""", RegexOption.IGNORE_CASE)

private class Clause(val fixed: List<KnownAction.Id>, val free: List<KnownAction.Id>)

/**
 * The attacks each attack chosen makes, read from the stat block's printed Multiattack sentence, as "one Bite attack
 * and three Claw attacks"; null without one. An attack the sentence doesn't name is made once. Of a routine that
 * leaves room ("two attacks, using Claw or Sting"), the chosen attack and the others it names fill it in turn.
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
        val free = attacks.filter { (id, name) -> id !in fixed && named(name).containsMatchIn(clause) }.map { it.first }
        Clause(fixed, free)
    }
    val routines = attacks.associate { (id, _) ->
        id to routineOf(id, clauses.find { id in it.fixed || id in it.free }, count)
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
    val (fixed, free) = clause.fixed to clause.free
    if (id in fixed && free.isEmpty()) return fixed
    val room = count - fixed.size
    if (fixed.isEmpty() || room <= 0) return if (id in fixed) fixed else List(count) { id }
    val start = maxOf(0, free.indexOf(id))
    return fixed + List(room) { index -> free[(start + index) % free.size] }
}

private fun named(name: String, before: String = ""): Regex =
    Regex("""\b$before${Regex.escape(name)}\b""", RegexOption.IGNORE_CASE)
