package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A member of the party the story sets apart from the rest, as a trap that shuts one in, and brings back. The scenes
// still go on as written, so a player's character set apart still makes the scene's choices and checks.

/** The party's member [who] set apart from the rest: nothing for one already apart, or for no member of the party. */
internal fun DndState.setApart(who: ActorId): List<Occurrence<DndEvent>> =
    if (actors[who]?.side == Actor.Side.Party && who !in apart) listOf(Occurrence.Own(DndEvent.ApartChanged(who, apart = true))) else emptyList()

/**
 * The party's member [who] back with the rest: nothing for one not apart. Once no living member is left apart, the
 * player's character takes up the loot held for it, and chooses what to put on of it.
 */
internal fun DndState.rejoined(who: ActorId): SystemResult<DndEvent, DndFrame, DndResume> {
    if (who !in apart) return SystemResult()
    val rejoins = DndEvent.ApartChanged(who, apart = false)
    val taken = held?.takeIf { apply(rejoins).held == null }
    return SystemResult(
        events = listOf(Occurrence.Own(rejoins)),
        next = listOfNotNull(taken?.let { Next.Run(DndFrame.GearStep(0, it.gold, it.items)) }),
    )
}

/**
 * Those set apart who are away from the party: every one set apart, unless every living member is, in which case they
 * are the party and none is away from it, as a party with no one in it would fight, rest and find treasure as no one.
 */
internal val DndState.away: Set<ActorId>
    get() {
        val living = actors.values.filter { it.side == Actor.Side.Party && !it.isDead }
        return if (living.all { it.id in apart }) emptySet() else apart
    }

/**
 * The living members of the party who take their places in its next fight, in the order they joined it: those not
 * [away] from it, or for a fight of those set [apart] those set apart alone, none when no living member is.
 */
internal fun DndState.fielded(apart: Boolean): List<Actor> =
    actors.values.filter { it.side == Actor.Side.Party && !it.isDead && if (apart) it.id in this.apart else it.id !in away }
