package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * The party finds [treasure]: its gold, and its gold for each living member of the party, the summoned and those set
 * apart left out, and
 * the player's character takes the items, its weapons, armour and shields into the pack until put on. Then the gear
 * step.
 */
internal fun found(
    treasure: DndEffect.Treasure,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val living = state.actors.values.count { it.side == Actor.Side.Party && it.monster == null && !it.isDead && it.id !in state.apart }
    val gold = treasure.gold + treasure.goldEach * living
    val items = treasure.items
    val event = DndEvent.TreasureFound(ActorId.PLAYER, gold, items, items.filter(rulebook::isGear))
    return SystemResult(
        events = listOf(Occurrence.Own(event)),
        next = listOf(Next.Run(DndFrame.GearStep(0, gold, items))),
    )
}
