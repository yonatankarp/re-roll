package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.state.Actor.DeathSaves.Companion.MOST
import com.yonatankarp.reroll.kernel.system.ActorId

/**
 * A creature in the run, as far as its Hit Points and dying go: its side, its Hit Points (never below 0; the maximum
 * is its statistics', so every event that raises them carries an amount already kept under it), its Temporary Hit
 * Points and its Death Saving Throws.
 */
data class Actor(
    val id: ActorId,
    val side: Side,
    val hp: Int,
    val tempHp: Int,
    val deathSaves: DeathSaves,
) {
    init {
        require(hp >= 0) { "Hit Points can't be $hp" }
        require(tempHp >= 0) { "Temporary Hit Points can't be $tempHp" }
    }

    enum class Side { Party, Enemy }

    /** Successes and failures of Death Saving Throws: 0 to 3 of each. */
    data class DeathSaves(val successes: Int, val failures: Int) {
        init {
            require(successes in 0..MOST) { "Death save successes are 0 to $MOST, not $successes" }
            require(failures in 0..MOST) { "Death save failures are 0 to $MOST, not $failures" }
        }

        /** One more of each as given, three at most. */
        internal fun plus(successes: Int, failures: Int) =
            DeathSaves(minOf(MOST, this.successes + successes), minOf(MOST, this.failures + failures))

        companion object {
            /** Three of either: three successes make a dying character Stable, three failures kill it. */
            const val MOST = 3

            val None = DeathSaves(0, 0)

            /** What becoming Stable leaves: three successes and no failure. */
            val Stable = DeathSaves(MOST, 0)
        }
    }

    /** At 0 Hit Points. */
    val isDown: Boolean get() = hp == 0

    /** At 0 Hit Points and either an enemy, which dies there, or with three failed Death Saving Throws. */
    val isDead: Boolean get() = hp == 0 && (side == Side.Enemy || deathSaves.failures >= MOST)

    /** A dying party member with three successes and fewer than three failures: no more Death Saving Throws. */
    val isStable: Boolean get() =
        side == Side.Party && hp == 0 && deathSaves.successes >= MOST && deathSaves.failures < MOST
}
