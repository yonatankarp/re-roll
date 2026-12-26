package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.text
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Fights to move in: the roadside fight with the fighter, and a field of open ground with creatures set by hand.

/** The roadside fight on seed start-0, the fighter's turn first, on the party's first start at 2,4. */
fun aRoadsideFight(): DndState = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")

/** [actor] standing on [square] instead, having moved [moved] feet this turn. */
fun DndState.standing(actor: ActorId, square: Square, moved: Int = 0): DndState {
    val combat = checkNotNull(combat)
    return DndState(actors.values.toList(), gold, difficulty, combat.movedTo(actor, square, moved))
}

/** The player having taken the Disengage this turn, so no route it walks provokes an Opportunity Attack. */
fun DndState.disengaged(): DndState =
    withPlayer { it.copy(effects = it.effects + tookThe(Tactic.Disengage, by = ActorId.PLAYER)) }

/** Fear of [caster] on a creature. */
fun fearOf(caster: ActorId) =
    ActiveEffect(
        ActiveEffect.Source.of("test:fear"),
        caster,
        ActiveEffect.What.Has(Condition.Frightened),
        ActiveEffect.Lasts.UntilEnded,
    )

/**
 * The fighter's turn on open ground of 10 by 9: the fighter on 4,7, a goblin in each far corner (0,0 and 9,0), and
 * [others] where given, the party holding [ARENA_PURSE].
 */
fun aField(vararg others: Pair<Actor, Square>): DndState {
    val fighter = aRunAs(SRD_FIGHTER).player
    val goblins = listOf(goblin(ROADSIDE_GOBLIN_1) to Square(0, 0), goblin(ROADSIDE_GOBLIN_2) to Square(9, 0))
    val standing = listOf(fighter to Square(4, 7)) + goblins + others
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1,
        placed(10, 9, *standing.map { (actor, square) -> actor.id to square }.toTypedArray()), openGround(10, 9),
        NO_WAY_OUT, null, 0, emptyMap(), null,
        emptyList(),
    )
    return DndState(standing.map { it.first }, ARENA_PURSE, combat = combat)
}

/** Where [actor] can move in [state], each square written as "x,y/feet/path". */
fun DndState.reachesOf(actor: ActorId = ActorId.PLAYER): List<String> =
    actors.getValue(actor).squaresToMove(this, SRD_RULEBOOK).map { it.reach.text() }

/**
 * The squares of a move written as "x,y" between spaces, in the order gone through: "5,5 4,6 5,7" is 5,5, then 4,6,
 * then 5,7.
 */
fun through(squares: String): List<Square> =
    squares.split(" ").map { square -> square.split(",").let { (x, y) -> Square(x.toInt(), y.toInt()) } }
