package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option

// The rules' policy asked about fights set up by hand, on ground of 30 by 30 drawn for each, with dice that fail the
// test if the policy draws one.

/** What the policy answers on the turn this fight is on. */
fun DndState.policyAnswer(): Option.Id =
    TACTIC_RULES.decidePolicy(requireNotNull(TACTIC_RULES.nextDecision(this)), this, noDice())

/** Where the policy moves the creature whose turn it is, once it has chosen to move. */
fun DndState.policyMove(): Option.Id {
    val turn = requireNotNull(TACTIC_RULES.nextDecision(this))
    val moving = TACTIC_RULES.runFrame(turn.answered(MOVE_ANSWER), this, noDice())
    val asked = when (val next = moving.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Moving ran ${next.frame}")
    }
    return TACTIC_RULES.decidePolicy(asked, after(moving.events), noDice())
}

/** The same fight with the creature whose turn it is having moved [feet] this turn where it stands. */
fun DndState.havingMoved(feet: Int): DndState {
    val combat = checkNotNull(combat)
    return apply(DndEvent.Moved(combat.current, checkNotNull(combat.placement.positions[combat.current]), feet))
}

/** Ground of 30 by 30 with [walls], [difficult] terrain, and squares giving [half] or [threeQuarters] cover. */
fun groundWith(
    walls: Set<Square> = emptySet(),
    difficult: Set<Square> = emptySet(),
    half: Set<Square> = emptySet(),
    threeQuarters: Set<Square> = emptySet(),
) = Terrain(GridSize(30, 30), Walls(walls, emptySet()), difficult, half, threeQuarters)

/** The squares of row [y] from column [from] to column [to]. */
fun squaresOfRow(y: Int, from: Int, to: Int): Set<Square> = (from..to).map { Square(it, y) }.toSet()

/** The answer naming [square] to move to. */
fun squareAnswer(square: Square) = Option.Id("${square.x},${square.y}")

/** The answer that stays put rather than move. */
val STAY_ANSWER = Option.Id("stay")

/** The answer that chooses to move. */
val MOVE_ANSWER = Option.Id("move")

/** The answer that ends the turn. */
val PASS_ANSWER = TurnChoice.Pass.option.id
