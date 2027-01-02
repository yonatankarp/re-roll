package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.barbarianFromTheFighter
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.feature.RECKLESS_ATTACK
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// A level 2 barbarian, the first with Reckless Attack, as the player on 5,5 beside a goblin warrior on 5,4.

/** Attacking recklessly this turn, as the barbarian decides before its first attack roll. */
val ATTACKING_RECKLESSLY = TurnChoice.UseFeature(ActorId.PLAYER, RECKLESS_ATTACK.id, 0, "Reckless Attack")

const val RECKLESS_OPTION = "feature:srd52:feature/reckless-attack:0|player"

/** The mark of having decided to attack recklessly. */
val RECKLESS = Actor.TurnMark.of("feature:srd52:feature/reckless-attack:0")

/** The mark of the barbarian's first attack roll of its turn. */
val FIRST_ATTACK_ROLLED = Actor.TurnMark.of("attack-rolled")

/** The level 2 barbarian with [marks] on its turn and [budget] of it left. */
fun aRecklessBarbarian(vararg marks: Actor.TurnMark, budget: Actor.Budget = Actor.Budget.Whole): Actor =
    aBarbarian(budget = budget).copy(build = barbarianFromTheFighter(2).built(), usedThisTurn = marks.toList())

/** [barbarian] on 5,5 and a goblin with 30 Hit Points beside it on 5,4, the barbarian's turn. */
fun aGoblinBesideTheRecklessBarbarian(barbarian: Actor = aRecklessBarbarian()): DndState =
    anArena(barbarian to Square(5, 5), aGoblin(hp = 30) to Square(5, 4))

/** The player's [mark] left on its turn, as its log tells it. */
fun marked(mark: Actor.TurnMark): Occurrence<DndEvent> = Occurrence.Own(DndEvent.OncePerTurnUsed(ActorId.PLAYER, mark))
