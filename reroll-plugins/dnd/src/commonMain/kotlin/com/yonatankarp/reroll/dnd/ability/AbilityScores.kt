package com.yonatankarp.reroll.dnd.ability

/** A creature's score in each of the six abilities. Two are the same when every score is. */
class AbilityScores(
    private val strength: Ability.Score,
    private val dexterity: Ability.Score,
    private val constitution: Ability.Score,
    private val intelligence: Ability.Score,
    private val wisdom: Ability.Score,
    private val charisma: Ability.Score,
) {
    operator fun get(ability: Ability): Ability.Score = when (ability) {
        Ability.Strength -> strength
        Ability.Dexterity -> dexterity
        Ability.Constitution -> constitution
        Ability.Intelligence -> intelligence
        Ability.Wisdom -> wisdom
        Ability.Charisma -> charisma
    }

    /** The highest of Intelligence, Wisdom and Charisma; of equals, the one listed first. */
    fun bestMental(): Ability = MENTAL.maxBy { this[it].value }

    override fun equals(other: Any?): Boolean = other is AbilityScores && Ability.entries.all { other[it] == this[it] }

    override fun hashCode(): Int = Ability.entries.map { this[it] }.hashCode()

    override fun toString(): String = Ability.entries.joinToString(prefix = "AbilityScores(", postfix = ")") {
        "${it.name}=${this[it].value}"
    }
}

private val MENTAL = listOf(Ability.Intelligence, Ability.Wisdom, Ability.Charisma)
