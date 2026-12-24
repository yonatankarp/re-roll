package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.monkPregen
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// A level 1 monk with Martial Arts (Strength 10, Dexterity 16), its Bonus Unarmed Strike as the turn offers it, and
// the monk beside a goblin carrying the SRD items a test names.

/** The monk as a pregen, starting with a dagger. */
val SRD_MONK = pregen("monk", "Human Monk", monkPregen().built(), "dagger")

/** The option of the player's Bonus Unarmed Strike at [target]. */
fun bonusStrikeAt(target: ActorId = GOBLIN) =
    "feature:${MARTIAL_ARTS.id}:0|${target.value}"

/** The monk playing the player, carrying [items] with [stowed] of them stowed, with [budget] of its turn left. */
fun theMonkCarrying(items: List<ContentId>, stowed: List<ContentId> = emptyList(), budget: Actor.Budget = Actor.Budget.Whole): Actor =
    thePlayer(SRD_MONK).copy(inventory = Actor.Inventory(items, stowed), budget = budget)

/** The player's turn with the monk carrying [items] beside a goblin, as [aSkirmish] sets it. */
fun aMonkCarrying(vararg items: String, stowed: List<String> = emptyList(), budget: Actor.Budget = Actor.Budget.Whole): DndState =
    aSkirmish(theMonkCarrying(items(*items), items(*stowed.toTypedArray()), budget))
