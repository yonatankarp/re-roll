package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight going on: the [encounter] it is, the Initiative [order], whose turn it is ([index] in the order), the
 * [round], 1 and up, where everyone stands ([placement]), the ground it is fought on, what the adventure planned for
 * how it may end, the [loot] the party finds if it wins, the rounds begun since anyone last took damage
 * ([calmRounds]), the feet each creature has moved this turn of its own, the share of damage the party takes in
 * this fight, weighed as it began ([partyShare]; null for the difficulty's own), the weapons thrown and lying where
 * they landed ([dropped]), in the order they landed, and the [picture] its map is cropped from, which hides from the
 * party what it has not seen (null: nothing is hidden), what the encounter said of how it goes on ([plan]), the
 * [objects] on its map that can be broken, each with the Hit Points it has left, the round each member of the party
 * who died in it died in ([died]), and whether it is fought wholly [underwater].
 */
class Combat(
    val encounter: Encounter.Id,
    order: List<ActorId>,
    val index: Int,
    val round: Int,
    val placement: Placement,
    val terrain: Terrain,
    val options: Encounter.Options,
    val loot: DndEncounter.Loot?,
    val calmRounds: Int,
    moved: Map<ActorId, Int>,
    val partyShare: PartyShare?,
    dropped: List<Dropped>,
    val picture: Picture? = null,
    val plan: FightPlan = FightPlan.NONE,
    objects: List<Thing> = emptyList(),
    died: Map<ActorId, Int> = emptyMap(),
    val underwater: Boolean = false,
    /** The monster whose lair the fight is fought in, which plays its in-lair counts there; null outside any lair. */
    val lair: ActorId? = null,
) {
    /** The round each member of the party who died in this fight, and is dead still, died in. */
    val died: Map<ActorId, Int> = died.toMap()

    val order: List<ActorId> = order.toList()

    val objects: List<Thing> = objects.toList()

    /** An object [of] the map, as it stands now, with the [hp] it has left: destroyed at 0. */
    data class Thing(val of: MapObject, val hp: Int) {
        init {
            require(hp in 0..of.maxHp) { "${of.id} has 0 to ${of.maxHp} Hit Points, not $hp" }
        }

        /** How it stands as a door now; null for an object that is no door. */
        val door: MapObject.Door? get() = of.door

        val destroyed: Boolean get() = hp == 0
    }

    val dropped: List<Dropped> = dropped.toList()

    /** A weapon [by] threw, lying on [at] until someone picks it up or the fight ends. */
    data class Dropped(val item: ContentId, val at: Square, val by: ActorId)

    /** Feet moved this turn of its own, by creature: one not listed has moved none. */
    val moved: Map<ActorId, Int> = moved.filterValues { it != 0 }

    init {
        require(index in this.order.indices) { "Turn $index is not one of the ${this.order.size} in the order" }
        require(round >= 1) { "A fight's rounds count from 1, not $round" }
        require(calmRounds >= 0) { "Calm rounds can't be $calmRounds" }
        require(this.moved.values.all { it > 0 }) { "A creature can't have moved less than no feet" }
        require(this.died.values.all { it in 1..round }) { "A creature dies in one of the fight's rounds so far" }
        require(this.objects.map { it.of.id }.distinct().size == this.objects.size) { "Two objects share an id" }
        require(this.objects.all { thing -> thing.of.at.all { it in placement.grid } }) { "An object stands off the grid" }
        require(
            plan.breaks.values.flatMap { listOfNotNull(it.flees, it.surrenders) }.filterIsInstance<Break.Destroyed>()
                .all { destroyed -> destroyed.objects.all { id -> this.objects.any { it.of.id == id } } },
        ) { "A break waits on an object the fight's map does not have" }
    }

    /** The object [id] on the map, or null when there is none. */
    fun thing(id: MapObject.Id): Thing? = objects.find { it.of.id == id }

    /** The same fight with the object [id] dealt [amount] damage, down to 0 Hit Points at least. */
    internal fun damaged(id: MapObject.Id, amount: Int) =
        copy(objects = objects.map { if (it.of.id == id) it.copy(hp = maxOf(0, it.hp - amount)) else it })

    /** The same fight with the object [id] destroyed and the squares it [opened] open ground. */
    internal fun destroyed(id: MapObject.Id, opened: Set<Square>) = copy(
        objects = objects.map { if (it.of.id == id) it.copy(hp = 0) else it },
        terrain = terrain.cleared(opened),
    )

    /** The same fight with the door [id] standing [to]: its squares open ground when open, walls when shut. */
    internal fun doorChanged(id: MapObject.Id, to: MapObject.Door): Combat {
        val at = checkNotNull(thing(id)).of.at
        return copy(
            objects = objects.map { if (it.of.id == id) it.copy(of = it.of.standing(to)) else it },
            terrain = if (to == MapObject.Door.Open) terrain.cleared(at) else terrain.walled(at),
        )
    }

    /** The feet [actor] has moved this turn of its own. */
    fun moved(actor: ActorId): Int = moved[actor] ?: 0

    /** Whose turn it is. */
    val current: ActorId get() = order[index]

    /**
     * The turn at [index] of [round], every round begun since this one a calm one so far, and the one whose turn it
     * now is yet to move.
     */
    internal fun at(index: Int, round: Int) = copy(
        index = index,
        round = round,
        calmRounds = calmRounds + round - this.round,
        moved = moved - order[index],
    )

    /** The same fight with its calm broken. */
    internal fun hurt() = copy(calmRounds = 0)

    /** The same fight with [actor] on [square], having moved [feet] more this turn. */
    internal fun movedTo(actor: ActorId, square: Square, feet: Int) = copy(
        placement = Placement(placement.grid, placement.positions + (actor to square)),
        moved = moved + (actor to moved(actor) + feet),
    )

    /**
     * The same fight with [arriving] come into it, each on its square of [at], kept for later no more: in the order just
     * ahead of [aheadOf], or last when null. The turn stays with whoever has it.
     */
    internal fun joinedBy(arriving: List<ActorId>, at: Map<ActorId, Square>, aheadOf: ActorId?): Combat {
        val place = aheadOf?.let(order::indexOf) ?: order.size
        return copy(
            order = order.take(place) + arriving + order.drop(place),
            index = if (place <= index) index + arriving.size else index,
            placement = Placement(placement.grid, placement.positions + at),
            plan = FightPlan(plan.arrivals.filter { it.actor !in arriving }, plan.breaks, plan.endings),
        )
    }

    /**
     * The same fight with [actor] gone from it: out of the order and off the map, giving up no more, and its lair, if
     * the fight is fought in it, no longer anyone's. The turn stays with
     * whoever has it; when it was [actor]'s, which happens only as the fight is won, it is the next one's, or the first's.
     */
    internal fun without(actor: ActorId): Combat {
        val place = order.indexOf(actor)
        val rest = order - actor
        val turn = when {
            place in 0 until index -> index - 1
            index >= rest.size -> 0
            else -> index
        }
        return copy(
            order = rest,
            index = turn,
            placement = Placement(placement.grid, placement.positions - actor),
            moved = moved - actor,
            plan = FightPlan(plan.arrivals, plan.breaks - actor, plan.endings),
            lair = lair.takeUnless { it == actor },
        )
    }

    /** The same fight with [actor] dead since this round, or, when [dead] is false, alive again. */
    internal fun deathOf(actor: ActorId, dead: Boolean) = copy(died = if (dead) died + (actor to round) else died - actor)

    /** The same fight with the party taking [share] of the damage it is dealt (null: the difficulty's own). */
    internal fun sharing(share: PartyShare?) = copy(partyShare = share)

    /** The same fight with [item] lying on [at], thrown by [by]. */
    internal fun landed(item: ContentId, at: Square, by: ActorId) = copy(dropped = dropped + Dropped(item, at, by))

    /** The same fight with the weapon at [place] among the dropped picked up. */
    internal fun pickedUp(place: Int) = copy(dropped = dropped.filterIndexed { at, _ -> at != place })

    /**
     * The same fight with [one] and [other] trading places in the order; the turn stays at its place in the order, so
     * it is the other's turn now when it was one's. A monster arriving at a count ahead of one arrives ahead of the
     * other instead.
     */
    internal fun swapped(one: ActorId, other: ActorId) = copy(
        order = order.map {
            when (it) {
                one -> other
                other -> one
                else -> it
            }
        },
        plan = FightPlan(plan.arrivals.map { it.swapped(one, other) }, plan.breaks, plan.endings),
    )

    private fun copy(
        order: List<ActorId> = this.order,
        index: Int = this.index,
        round: Int = this.round,
        placement: Placement = this.placement,
        calmRounds: Int = this.calmRounds,
        moved: Map<ActorId, Int> = this.moved,
        partyShare: PartyShare? = this.partyShare,
        dropped: List<Dropped> = this.dropped,
        plan: FightPlan = this.plan,
        died: Map<ActorId, Int> = this.died,
        objects: List<Thing> = this.objects,
        terrain: Terrain = this.terrain,
        lair: ActorId? = this.lair,
    ) = Combat(
        encounter = encounter,
        order = order,
        index = index,
        round = round,
        placement = placement,
        terrain = terrain,
        options = options,
        loot = loot,
        calmRounds = calmRounds,
        moved = moved,
        partyShare = partyShare,
        dropped = dropped,
        picture = picture,
        plan = plan,
        objects = objects,
        died = died,
        underwater = underwater,
        lair = lair,
    )

    override fun equals(other: Any?): Boolean = other is Combat && other.encounter == encounter &&
        other.order == order && other.index == index && other.round == round &&
        other.placement.grid == placement.grid && other.placement.positions == placement.positions &&
        other.terrain == terrain && other.options == options && other.loot == loot &&
        other.calmRounds == calmRounds && other.moved == moved && other.partyShare == partyShare &&
        other.dropped == dropped && other.picture == picture && other.plan == plan && other.objects == objects &&
        other.died == died && other.underwater == underwater && other.lair == lair

    override fun hashCode(): Int = listOf(
        encounter, order, index, round, placement.grid, placement.positions, terrain, options, loot, calmRounds, moved,
        partyShare, dropped, picture, plan, objects, died, underwater, lair,
    ).hashCode()

    override fun toString(): String =
        "Combat(encounter=$encounter, order=$order, index=$index, round=$round, grid=${placement.grid}, " +
            "positions=${placement.positions}, terrain=$terrain, options=$options, loot=$loot, " +
            "calmRounds=$calmRounds, moved=$moved, partyShare=$partyShare, dropped=$dropped, picture=$picture, plan=$plan, " +
            "objects=$objects, died=$died, underwater=$underwater, lair=$lair)"
}
