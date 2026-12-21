package com.yonatankarp.reroll.dnd.damage

import kotlin.math.floor

/**
 * How a creature takes damage: flat [adjustments] to any of it, and the types it resists, is vulnerable to, is immune
 * to or absorbs. Each counts once, however many sources grant it.
 */
class DamageResponse(
    adjustments: List<Int>,
    resistances: Set<DamageType>,
    vulnerabilities: Set<DamageType>,
    immunities: Set<DamageType>,
    absorbs: Set<DamageType>,
) {
    private val adjustments = adjustments.toList()
    private val resistances = resistances.toSet()
    private val vulnerabilities = vulnerabilities.toSet()
    private val immunities = immunities.toSet()
    private val absorbs = absorbs.toSet()

    /** These defences with Resistance to every type of damage besides, as a Petrified creature has. */
    fun resistingAll(): DamageResponse = resisting(DamageType.entries.toSet())

    /** These defences with Resistance to [types] besides, as a dwarf's to Poison. */
    fun resisting(types: Set<DamageType>): DamageResponse =
        DamageResponse(
            adjustments = adjustments,
            resistances = resistances + types,
            vulnerabilities = vulnerabilities,
            immunities = immunities,
            absorbs = absorbs,
        )

    /** Whether it has Resistance or Immunity to damage of [type]. */
    fun resistsOrIsImmuneTo(type: DamageType): Boolean = type in resistances || type in immunities

    /**
     * Of [types], the one it takes the most from: one it is vulnerable to, then one it has no defence against, then one
     * it both resists and is vulnerable to (halved rounded down, then doubled), then one it only resists, and last one
     * it is immune to or absorbs; the first written of equals. Null for no types.
     */
    fun mostTakenOf(types: List<DamageType>): DamageType? = types.maxByOrNull(::rank)

    // How much a type hurts it, as [mostTakenOf] ranks them.
    private fun rank(type: DamageType): Int = when {
        type in immunities || type in absorbs -> 0
        type in resistances && type in vulnerabilities -> 2
        type in resistances -> 1
        type in vulnerabilities -> 4
        else -> 3
    }

    /**
     * What [amount] damage of [type] comes to. Absorbing heals by the whole amount and Immunity takes none; otherwise
     * the adjustments come first and can't take it below 0, then Resistance halves it rounded down, then
     * Vulnerability doubles it.
     */
    fun taken(amount: Int, type: DamageType): DamageTaken {
        if (type in absorbs) return DamageTaken.Healed(maxOf(0, amount))
        if (type in immunities) return DamageTaken.Hurt(0)
        var total = maxOf(0, amount + adjustments.sum())
        if (type in resistances) total = halved(total)
        if (type in vulnerabilities) total *= 2
        return DamageTaken.Hurt(total)
    }

    /**
     * What [amount] damage of [type], an average and so maybe a fraction, comes to, as [taken] works it out: Resistance
     * halves it rounded down, and what it absorbs counts as that much less than none.
     */
    internal fun takenOnAverage(amount: Double, type: DamageType): Double {
        if (type in absorbs) return -maxOf(0.0, amount)
        if (type in immunities) return 0.0
        var total = maxOf(0.0, adjustments.fold(amount) { sum, adjustment -> sum + adjustment })
        if (type in resistances) total = floor(total / 2)
        if (type in vulnerabilities) total *= 2
        return total
    }

    companion object {
        /** No defences at all. */
        val None = DamageResponse(emptyList(), emptySet(), emptySet(), emptySet(), emptySet())
    }
}
