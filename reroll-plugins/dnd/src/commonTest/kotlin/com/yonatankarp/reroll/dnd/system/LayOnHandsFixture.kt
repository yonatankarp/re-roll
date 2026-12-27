package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.paladinPregen
import com.yonatankarp.reroll.dnd.feature.LAY_ON_HANDS
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// A paladin using Lay On Hands in a fight: the paladin as the player on 5,5, an ally beside it on 6,5, and a goblin
// three squares off on 5,2, so nothing else is in its touch.

/** The paladin as the player: of [level] Paladin levels (a pool of five times that), at [hp] or its full Hit Points, having spent [spent] of its pool, with [budget] of its turn left. */
fun thePaladin(level: Int = 3, hp: Int? = null, spent: Int = 0, budget: Actor.Budget = Actor.Budget.Whole): Actor {
    val build = paladinPregen(level).built()
    val used = if (spent > 0) usesSpent("lay-on-hands" to spent) else Actor.Spent.Nothing
    return thePlayer(SRD_FIGHTER).copy(build = build, hp = hp ?: build.maxHp, spent = used, budget = budget)
}

/** The fight with [paladin] beside [ally] and a goblin out of reach. */
fun thePaladinBeside(ally: Actor = anAlly(), paladin: Actor = thePaladin()): DndState =
    anArena(paladin to Square(5, 5), ally to Square(6, 5), aGoblin() to Square(5, 2))

/** The options of the player's turn in [fight] that lay on hands, by id. */
fun layingOnHandsOffered(fight: DndState): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it.startsWith("feature:${LAY_ON_HANDS.id}") }

/** The id of the option to lay on hands in its way [activation] on [target]. */
fun layingOnHands(activation: Int, target: ActorId) = "feature:${LAY_ON_HANDS.id}:$activation|${target.value}"

/** The paladin taking Lay On Hands in its way [activation] on [target]. */
fun usingLayOnHands(activation: Int, target: ActorId = ALLY) = DndFrame.TakeAction(
    ActorId.PLAYER,
    TurnChoice.UseFeature(
        ActorId.PLAYER, LAY_ON_HANDS.id, activation, "Lay On Hands",
        TurnChoice.UseFeature.Aim.At(target, TurnChoice.Use.Looks.HitPoints(1)),
    ),
)
