package com.yonatankarp.reroll.dnd.view.ending

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling

// The road's fight: the hero and a companion of the party against two goblins.

val COMPANION = ActorId("companion-1")
val GOBLIN_1 = ActorId("roadside:goblin-warrior-1")
val GOBLIN_2 = ActorId("roadside:goblin-warrior-2")

/** A creature [id] on [side], standing at 10 Hit Points with its whole turn ahead of it, carrying nothing. */
fun aCreature(id: ActorId, side: Actor.Side): Actor = Actor(
    id, side, 10, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(),
    Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, null,
)

/** The road as its fight stands: the hero and the companion against the two goblins. */
val THE_ROAD = DndState(
    listOf(
        aCreature(ActorId.PLAYER, Actor.Side.Party), aCreature(COMPANION, Actor.Side.Party),
        aCreature(GOBLIN_1, Actor.Side.Enemy), aCreature(GOBLIN_2, Actor.Side.Enemy),
    ),
)

/** What the rules said of [events] in turn, each on the road as its fight stands. */
fun saidOnTheRoad(vararg events: NarrativeEvent): List<Telling.Said<DndState, DndEvent>> =
    events.map { Telling.Said(Occurrence.Told(it), THE_ROAD) }
