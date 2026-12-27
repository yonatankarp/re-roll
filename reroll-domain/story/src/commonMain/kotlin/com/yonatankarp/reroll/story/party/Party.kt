package com.yonatankarp.reroll.story.party

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * Who sets out on an adventure: the player's character and enough companions to make [size], drawn from
 * [candidates]. An adventure that says nothing has a party of four from the game's own companions.
 */
class Party(private val size: Int = DEFAULT_SIZE, candidates: List<Companion> = DEFAULT_COMPANIONS) {
    private val candidates: List<Companion> = candidates.toList()

    init {
        require(size in 1..MAX_SIZE) { "A party is of 1 to $MAX_SIZE, not $size" }
        require(this.candidates.isNotEmpty()) { "A party that names its companions names at least one" }
        require(this.candidates.size >= size - 1) { "A party of $size names fewer companions than it needs" }
    }

    /** Who joins this run, each under the actor id they play by: one drawn for every place but the player's. */
    fun companions(dice: Dice): Map<ActorId, Companion> {
        val pool = candidates.toMutableList()
        return (1 until size).associate { place -> ActorId("companion-$place") to pool.removeAt(dice.below(pool.size)) }
    }

    // Named, so that Companion here is the class and not this object.
    private companion object Defaults {
        // The books' encounters are written for a party of four.
        const val DEFAULT_SIZE = 4
        const val MAX_SIZE = 8
        val DEFAULT_COMPANIONS = listOf(
            Companion("Sera", "she/her"),
            Companion("Tobin", "he/him"),
            Companion("Oren", "he/him"),
            Companion("Lys", "she/her"),
            Companion("Bram", "they/them"),
            Companion("Ivy", "she/her"),
        )
    }
}
