package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.run.start.Seed

/** The goblin ambush's battle map of the road, its pines, rocks and brambles. */
val ROAD_MAP = PicturePath.of("plugins/adventures/goblin-ambush/assets/road-map.webp")

/** The goblin warrior's token. */
val WARRIOR_TOKEN = PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-warrior.webp")

/** The goblin chief's token. */
val CHIEF_TOKEN = PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-chief.webp")

/**
 * A walk standing in the fight on the road as recorded as [recorded], or as [combat] shows it where a test draws it
 * otherwise: the wizard's turn, the decision's choices as the recording grouped them, the party as their sheets stood
 * in the fight.
 */
fun aWalkInTheFight(recorded: String = "combat-first-turn", combat: Combat = RecordedView.of(recorded).combat): Walk {
    val here = Stop(THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)), RecordedView.of(recorded).choices, picture = FIGHT_PAINTED)
    return Walk(mapOf(FIGHTING to here), Seed("1"), FIGHTING, RecordedView.of("sheet-in-a-fight").party, combat = combat)
}

/** The fight on the road as recorded first, fought on a bare grid: the same squares, walls and ground, with no map. */
fun theFightOnABareGrid(): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val board = requireNotNull(fight.board)
    return Combat(fight.title, fight.fighters, Combat.Board(board.columns, board.rows, null, board.walls, board.ground, board.risky))
}

/**
 * The fight on the road as recorded first, with [more] goblin warriors come out of the pines, each like the first and
 * standing along the road, so the turn order runs longer than a page is wide.
 */
fun theFightWithAWarband(more: Int = 8): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val warrior = fight.fighters.first { it.name == "Goblin Warrior" }
    val warband = (1..more).map { n ->
        Combat.Fighter(ActorId("warband:goblin-warrior-$n"), "Goblin Warrior $n", warrior.side, acting = false, listOf("Unhurt"), Combat.Square(2 + n, 3), warrior.picture)
    }
    return Combat(fight.title, fight.fighters + warband, fight.board)
}

private const val FIGHTING = "fighting"
