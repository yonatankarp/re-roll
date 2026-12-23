package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What an encounter's monsters were as the party ran from its fight, kept until a Long Rest or until that fight ends
 * another way: each still [standing], by its id, and each still to arrive ([toArrive]), which arrives fresh. Any other
 * monster the encounter fields is gone, dead or having left the fight, and is not fielded again.
 */
class Retreat(standing: Map<ActorId, Foe>, toArrive: Set<ActorId>) {
    val standing: Map<ActorId, Foe> = standing.toMap()

    val toArrive: Set<ActorId> = toArrive.toSet()

    init {
        require(this.standing.keys.none(this.toArrive::contains)) { "A monster still standing has arrived already" }
    }

    /**
     * A monster as the party left it: its Hit Points, above 0, its Temporary Hit Points, what it has spent, the
     * [effects] on it that outlast the fight and its Exhaustion, short of the deadly level.
     */
    class Foe(val hp: Int, val tempHp: Int, val spent: Actor.Spent, effects: List<ActiveEffect>, val exhaustion: Actor.Exhaustion) {
        val effects: List<ActiveEffect> = effects.toList()

        init {
            require(hp >= 1) { "A monster still standing has Hit Points, not $hp" }
            require(tempHp >= 0) { "Temporary Hit Points can't be $tempHp" }
            require(!exhaustion.isDeadly) { "A monster still standing is not exhausted to death" }
        }

        /** The same monster with [effects] in place of its own. */
        internal fun with(effects: List<ActiveEffect>) = Foe(hp, tempHp, spent, effects, exhaustion)

        override fun equals(other: Any?): Boolean = other is Foe && other.hp == hp && other.tempHp == tempHp &&
            other.spent == spent && other.effects == effects && other.exhaustion == exhaustion

        override fun hashCode(): Int = listOf(hp, tempHp, spent, effects, exhaustion).hashCode()

        override fun toString(): String =
            "Foe(hp=$hp, tempHp=$tempHp, spent=$spent, effects=$effects, exhaustion=${exhaustion.levels})"
    }

    /** The same retreat with each standing monster's effects changed by [change]. */
    internal fun withEffects(change: (List<ActiveEffect>) -> List<ActiveEffect>) =
        Retreat(standing.mapValues { (_, foe) -> foe.with(change(foe.effects)) }, toArrive)

    override fun equals(other: Any?): Boolean = other is Retreat && other.standing == standing && other.toArrive == toArrive

    override fun hashCode(): Int = listOf(standing, toArrive).hashCode()

    override fun toString(): String = "Retreat(standing=$standing, toArrive=$toArrive)"
}

/** [this] monster as fielded fresh, but as [foe] left it: its Hit Points, what it spent, its lasting effects and Exhaustion. */
internal fun Actor.asLeft(foe: Retreat.Foe): Actor =
    copy(hp = foe.hp, tempHp = foe.tempHp, spent = foe.spent, effects = foe.effects, exhaustion = foe.exhaustion)
