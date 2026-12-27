package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor

// Fights for the off-hand attack: the rogue (or fighter) on 5,5 carrying the weapons a test names, its action spent
// unless the test says otherwise, with what it did this turn marked, and a goblin warrior beside it on 5,4.

/** The mark of an attack with a shortsword this turn. */
val SHORTSWORD_SWUNG = Actor.TurnMark.LightAttack(KnownAction.Id.Wielded(srdItem("shortsword")))

/** The mark of an attack with a dagger in hand this turn. */
val DAGGER_SWUNG = Actor.TurnMark.LightAttack(KnownAction.Id.Wielded(srdItem("dagger")))

/** The mark of the off-hand attack made this turn. */
val OFF_HAND_USED = Actor.TurnMark.of("offhand")

/** The mark of Nick's free use this turn. */
val NICK_USED = Actor.TurnMark.of("mastery:nick")

/** [player] on 5,5 carrying [carrying], with [budget] left and [marks] on its turn, and a goblin warrior on [goblinAt]. */
fun aPlayerAfterItsAttack(
    player: Actor,
    carrying: List<String>,
    vararg marks: Actor.TurnMark,
    budget: Actor.Budget = ACTION_SPENT,
    goblinAt: Square = Square(5, 4),
) = anArena(
    player.copy(
        inventory = Actor.Inventory(carrying.map(::srdItem), emptyList()), budget = budget, usedThisTurn = marks.toList(),
    ) to Square(5, 5),
    aGoblin() to goblinAt,
)

/** The rogue carrying [carrying] after its attack, as [aPlayerAfterItsAttack] sets it. */
fun theRogueAfter(carrying: List<String>, vararg marks: Actor.TurnMark, budget: Actor.Budget = ACTION_SPENT) =
    aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), carrying, *marks, budget = budget)

/** The fighter carrying [carrying] after its attack, as [aPlayerAfterItsAttack] sets it. */
fun theFighterAfter(carrying: List<String>, vararg marks: Actor.TurnMark, budget: Actor.Budget = ACTION_SPENT) =
    aPlayerAfterItsAttack(thePlayer(SRD_FIGHTER), carrying, *marks, budget = budget)
