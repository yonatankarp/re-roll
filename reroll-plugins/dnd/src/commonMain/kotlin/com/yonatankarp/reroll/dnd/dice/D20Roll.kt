package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Rolls a d20 and gives the face that counts: one die, or two with Advantage (the higher) or Disadvantage (the lower). */
fun Dice.d20(edge: Edge): D20Face = d20Rolled(edge).counts

/**
 * A d20 roll: the face that [counts], and the other of its two dice under Advantage or Disadvantage, [setAside], null
 * for one die.
 */
data class D20Rolled(val counts: D20Face, val setAside: D20Face?) {
    /** The higher of its two dice, null for one die. */
    val higher: D20Face? get() = setAside?.let { maxOf(counts, it) }
}

/**
 * Rolls a d20 with [edge], keeping the higher of two dice beside the face that counts. Where it [rerollsAOne], the first
 * die to show a 1 is rolled again once all the dice are down, and its new face stands, another 1 too: one die only,
 * whether one or both show a 1.
 */
fun Dice.d20Rolled(edge: Edge, rerollsAOne: Boolean = false): D20Rolled {
    val first = rolledD20()
    if (edge == Edge.None) return D20Rolled(if (rerollsAOne) againOnAOne(first) else first, null)
    val second = rolledD20()
    return when {
        !rerollsAOne -> twoOf(edge, first, second)
        first == D20Face.ONE -> twoOf(edge, againOnAOne(first), second)
        else -> twoOf(edge, first, againOnAOne(second))
    }
}

private fun Dice.rolledD20(): D20Face = D20Face.of(roll(Die.D20.sides))

// The [shown] face, or a new one rolled in its place where it is a 1.
private fun Dice.againOnAOne(shown: D20Face): D20Face = if (shown == D20Face.ONE) rolledD20() else shown

/**
 * One die of a roll with [edge] rolled again: the lower of its two dice, beside the [kept] higher one, the two then
 * counting by the edge as usual; a roll of one die (no [kept]) rolls its one die again. Rerolling the lower die is never
 * worse than rerolling the higher, under Advantage or Disadvantage.
 */
fun Dice.d20Again(edge: Edge, kept: D20Face?): D20Rolled {
    val fresh = rolledD20()
    if (kept == null || edge == Edge.None) return D20Rolled(fresh, null)
    return twoOf(edge, fresh, kept)
}

// Two dice rolled with [edge]: the higher counts under Advantage and the lower under Disadvantage, the other set aside.
private fun twoOf(edge: Edge, first: D20Face, second: D20Face): D20Rolled {
    val higher = maxOf(first, second)
    val lower = minOf(first, second)
    return if (edge == Edge.Advantage) D20Rolled(higher, lower) else D20Rolled(lower, higher)
}
