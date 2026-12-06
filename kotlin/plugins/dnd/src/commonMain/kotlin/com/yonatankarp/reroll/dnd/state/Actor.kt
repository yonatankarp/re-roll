package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor.DeathSaves.Companion.MOST
import com.yonatankarp.reroll.kernel.system.ActorId
import kotlin.jvm.JvmInline

/**
 * A creature in the run: its side, its Hit Points (never below 0; the maximum is its statistics', so every event that
 * raises them carries an amount already kept under it), its Temporary Hit Points, its Death Saving Throws, the
 * effects on it in the order they came, and its levels of Exhaustion.
 */
class Actor(
    val id: ActorId,
    val side: Side,
    val hp: Int,
    val tempHp: Int,
    val deathSaves: DeathSaves,
    effects: List<ActiveEffect>,
    val exhaustion: Exhaustion,
) {
    val effects: List<ActiveEffect> = effects.toList()

    init {
        require(hp >= 0) { "Hit Points can't be $hp" }
        require(tempHp >= 0) { "Temporary Hit Points can't be $tempHp" }
    }

    internal fun copy(
        hp: Int = this.hp,
        tempHp: Int = this.tempHp,
        deathSaves: DeathSaves = this.deathSaves,
        effects: List<ActiveEffect> = this.effects,
        exhaustion: Exhaustion = this.exhaustion,
    ) = Actor(id, side, hp, tempHp, deathSaves, effects, exhaustion)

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

    /** Levels of Exhaustion: 0 to 6, and the sixth kills. */
    @JvmInline
    value class Exhaustion private constructor(val levels: Int) {
        /** [change] more levels, or fewer when below 0, kept to 0 to 6. */
        internal operator fun plus(change: Int) = Exhaustion((levels.toLong() + change).coerceIn(0L, 6L).toInt())

        val isDeadly: Boolean get() = levels == DEADLY

        companion object {
            fun parse(levels: Int): Exhaustion? = if (levels in 0..DEADLY) Exhaustion(levels) else null

            fun of(levels: Int): Exhaustion =
                requireNotNull(parse(levels)) { "Exhaustion is 0 to $DEADLY, not $levels" }

            val None = Exhaustion(0)
        }
    }

    /** At 0 Hit Points. */
    val isDown: Boolean get() = hp == 0

    /**
     * Dead: at six levels of Exhaustion whatever its Hit Points, or at 0 Hit Points and either an enemy, which dies
     * there, or with three failed Death Saving Throws.
     */
    val isDead: Boolean get() =
        exhaustion.isDeadly || (hp == 0 && (side == Side.Enemy || deathSaves.failures >= MOST))

    /** Whether an effect on it gives it [condition]. */
    fun has(condition: Condition): Boolean = conditions.any { it == condition }

    /** A condition on it leaves it Incapacitated. */
    val isIncapacitated: Boolean get() = conditions.any { it.incapacitates }

    /** A condition on it leaves it no speed. */
    val isHeldInPlace: Boolean get() = conditions.any { it.holdsInPlace }

    /** It has the Unconscious condition, or is at 0 Hit Points, which leaves it Unconscious too. */
    val isUnconscious: Boolean get() = has(Condition.Unconscious) || isDown

    /** An effect on it stops it regaining Hit Points. */
    val cannotHeal: Boolean get() = effects.any { it.what == ActiveEffect.What.Changes(Modifier.NoHealing) }

    private val conditions: List<Condition>
        get() = effects.mapNotNull { effect ->
            when (val what = effect.what) {
                is ActiveEffect.What.Has -> what.condition
                is ActiveEffect.What.Changes -> null
            }
        }

    override fun equals(other: Any?): Boolean = other is Actor && other.id == id && other.side == side &&
        other.hp == hp && other.tempHp == tempHp && other.deathSaves == deathSaves && other.effects == effects &&
        other.exhaustion == exhaustion

    override fun hashCode(): Int = listOf(id, side, hp, tempHp, deathSaves, effects, exhaustion).hashCode()

    override fun toString(): String =
        "Actor(id=$id, side=$side, hp=$hp, tempHp=$tempHp, deathSaves=$deathSaves, effects=$effects, " +
            "exhaustion=${exhaustion.levels})"

    /** A dying party member with three successes and fewer than three failures: no more Death Saving Throws. */
    val isStable: Boolean get() =
        side == Side.Party && hp == 0 && deathSaves.successes >= MOST && deathSaves.failures < MOST
}

private const val DEADLY = 6
