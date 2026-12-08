package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// A fight on two squares, the player beside a goblin with nowhere to move, so a turn goes on only for what it can do.

/** [pregen] as chosen, then carrying [found] too, the [stowed] ones in its pack, changed as [change] says. */
fun aHero(
    pregen: Pregen,
    found: List<ContentId> = emptyList(),
    stowed: List<ContentId> = emptyList(),
    change: (Actor) -> Actor = { it },
): Actor = change(aRunAs(pregen).withFound(found, stowed).player)

/** The player's turn, [hero] on 0,0 beside a goblin on 1,0. */
fun aSkirmish(hero: Actor): DndState {
    val combat = Combat(
        A_FIGHT, listOf(hero.id, GOBLIN), 0, 1,
        placed(2, 1, hero.id to Square(0, 0), GOBLIN to Square(1, 0)), openGround(2, 1), NO_WAY_OUT, null, 0,
        emptyMap(), null, emptyList(),
    )
    return DndState(listOf(hero, goblin()), combat = combat)
}

/** The choice of drinking a Potion of Healing, as the player is offered it. */
val DRINK_A_POTION = TurnChoice.Drink(ActorId.PLAYER, SrdItems.potionOfHealing, "Potion of Healing")
