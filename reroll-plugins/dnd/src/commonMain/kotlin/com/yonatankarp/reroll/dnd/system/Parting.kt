package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// A member of the party the story sets apart from the rest, as a trap that shuts one in, and brings back. The scenes
// still go on as written, so a player's character set apart still makes the scene's choices and checks.

/** The party's member [who] set apart from the rest: nothing for one already apart, or for no member of the party. */
internal fun DndState.setApart(who: ActorId): List<Occurrence<DndEvent>> =
    if (actors[who]?.side == Actor.Side.Party && who !in apart) listOf(Occurrence.Own(DndEvent.ApartChanged(who, apart = true))) else emptyList()

/** The party's member [who] back with the rest: nothing for one not apart. */
internal fun DndState.rejoined(who: ActorId): List<Occurrence<DndEvent>> =
    if (who in apart) listOf(Occurrence.Own(DndEvent.ApartChanged(who, apart = false))) else emptyList()

/**
 * The living members of the party who take their places in its next fight, in the order they joined it: those not set
 * apart, or every living member when each is apart, as a fight with no one of the party in it would be lost unfought.
 */
internal fun DndState.fielded(): List<Actor> {
    val living = actors.values.filter { it.side == Actor.Side.Party && !it.isDead }
    return living.filter { it.id !in apart }.ifEmpty { living }
}
