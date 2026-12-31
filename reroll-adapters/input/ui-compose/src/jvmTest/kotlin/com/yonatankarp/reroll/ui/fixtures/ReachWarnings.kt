package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Combat

/** What D&D warns of a walk on the road out of the goblin chief's reach. */
const val THE_CHIEF_MAY_STRIKE = "Leaving the reach of Goblin Chief: it may strike you"

/** The square past the goblin chief on the road whose walk gives him an Opportunity Attack, L10. */
val PAST_THE_CHIEF = Combat.Square(11, 9)

/**
 * The fight on the road as first recorded, the walk past the goblin chief ([PAST_THE_CHIEF]) giving the [warning], by
 * default the one the live run gives since the recording was made ([THE_CHIEF_MAY_STRIKE]).
 */
fun theFightWithReachWarnings(warning: String = THE_CHIEF_MAY_STRIKE): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val board = requireNotNull(fight.board)
    val spots = board.spots.map {
        if (it.square != PAST_THE_CHIEF) it else Combat.Board.Spot(it.square, it.answers, it.said, it.cost, it.route, it.area, it.spends, it.shorter, warning)
    }
    val warned = Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, board.risky, spots, board.fog)
    return Combat(fight.title, fight.fighters, warned, fight.picking, fight.turn, fight.endTurn)
}
