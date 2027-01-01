package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed

/** The goblin ambush's battle map of the road, its pines, rocks and brambles. */
val ROAD_MAP = PicturePath.of("plugins/adventures/goblin-ambush/assets/road-map.webp")

/** The goblin warrior's token. */
val WARRIOR_TOKEN = PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-warrior.webp")

/** The goblin chief's token. */
val CHIEF_TOKEN = PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-chief.webp")

/**
 * A walk standing in the fight on the road as recorded as [recorded], or in the fight [view] recorded, or as [combat]
 * shows it where a test draws it otherwise: the wizard's turn, what it asks and its choices as the recording has them, the party as their sheets stood
 * in the fight, with the scene's words told and then the system's [told] since the last answer.
 */
fun aWalkInTheFight(
    recorded: String = "combat-first-turn",
    combat: Combat? = null,
    told: List<String> = emptyList(),
    view: RecordedView = RecordedView.of(recorded),
): Walk {
    val here = Stop(
        THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)) + told.map { Line(Line.Kind.Event, it) }, view.choices,
        picture = FIGHT_PAINTED, prompt = view.decision.prompt,
    )
    val fight = combat ?: view.combat
    return Walk(mapOf(FIGHTING to here), Seed("1"), FIGHTING, sheetsOf(fight), fight = fight)
}

/**
 * The fight on the road once the wizard has cast Light, fought on a bare grid, with a strip of dim light down the light's
 * east edge and a pool of shallow water past it, so bright light, dim light and water lie side by side on the parchment.
 * No shipped map has water or dim light yet, so these squares are added to the recorded board.
 */
fun theLightBesideDimAndWater(): Combat {
    val fight = RecordedView.of("combat-lit").combat
    val board = requireNotNull(fight.board)
    val taken = board.walls + board.ground.map { it.square }
    val dim = (0..8).flatMap { y -> (10..11).map { x -> Combat.Square(x, y) } }
    val water = (3..7).flatMap { y -> (12..13).map { x -> Combat.Square(x, y) } }
    val added = dim.filterNot(taken::contains).map { Combat.Board.Ground(it, Combat.Board.Ground.Kind.Dim) } +
        water.filterNot(taken::contains).map { Combat.Board.Ground(it, Combat.Board.Ground.Kind.Water) }
    return Combat(fight.title, fight.fighters, Combat.Board(board.columns, board.rows, null, board.walls, board.ground + added, board.risky))
}

/**
 * The party's sheets as recorded in the first fight, of those [fight] names alike: a fight recorded from another seed,
 * whose companions differ, shows only the sheets of its members that were recorded.
 */
private fun sheetsOf(fight: Combat): List<Sheet> =
    RecordedView.of("sheet-in-a-fight").party.filter { sheet -> fight.fighters.any { it.id == sheet.actor && it.name == sheet.title } }

/** The fight on the road as recorded first, fought on a bare grid: the same squares, walls and ground, with no map. */
fun theFightOnABareGrid(): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val board = requireNotNull(fight.board)
    return Combat(fight.title, fight.fighters, Combat.Board(board.columns, board.rows, null, board.walls, board.ground, board.risky))
}

/**
 * The fight on the road as recorded first, with the roadside map's gate across the gap in the pines on 11,10 and 12,10,
 * standing as [kind] says, a wall unless it stands open.
 */
fun theRoadWithTheGate(kind: Combat.Board.Ground.Kind): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val board = requireNotNull(fight.board)
    val gate = listOf(Combat.Square(11, 10), Combat.Square(12, 10))
    val walls = if (kind == Combat.Board.Ground.Kind.OpenDoor) board.walls else board.walls + gate
    val gated = Combat.Board(board.columns, board.rows, board.map, walls, board.ground + gate.map { Combat.Board.Ground(it, kind) }, board.risky, board.spots, board.fog)
    return Combat(fight.title, fight.fighters, gated, fight.picking, fight.turn, fight.endTurn)
}

/**
 * Move asking where to on the road as recorded, in a fog none of the recordings shows, since the party on the road sees
 * all of it but six corners among the trees: the party has seen the road up to [FOG_SEEN_TO] squares across, and sees
 * now only the squares within [FOG_SIGHT] of the wizard, so the rest of the road it has seen is remembered; past that it
 * has seen nothing. The goblins, both in the part never seen, are left out, as the view leaves out a foe the party does
 * not see.
 */
fun theRoadInAFog(): Combat {
    val fight = RecordedView.of("combat-moving").combat
    val board = requireNotNull(fight.board)
    val hero = requireNotNull(fight.fighters.first { it.id == ActorId.PLAYER }.square)
    val squares = (0 until board.rows).flatMap { y -> (0 until board.columns).map { x -> Combat.Square(x, y) } }
    val revealed = squares.filter { it.x < FOG_SEEN_TO }.toSet()
    val seen = revealed.filter { (it.x - hero.x) * (it.x - hero.x) + (it.y - hero.y) * (it.y - hero.y) <= FOG_SIGHT * FOG_SIGHT }.toSet()
    val fog = Combat.Board.Fog(revealed, seen)
    val foggy = Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, board.risky, board.spots, fog)
    return Combat(fight.title, fight.fighters.filter { it.square in revealed }, foggy, fight.picking, fight.turn, fight.endTurn)
}

/** How many squares across from the road's west edge the party has seen in [theRoadInAFog]. */
const val FOG_SEEN_TO = 10

/** How many squares from the wizard the party sees now in [theRoadInAFog]. */
const val FOG_SIGHT = 3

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

/**
 * A walk in the fight on the road where Move asks where to, as recorded, or is refused in [moveRefused]'s words where
 * given, and walking to [square] from there goes back to the turn, or is refused in [refused]'s words where given; the
 * turn's choices in [endsEarly] end the adventure early. It stands at the turn, or where [askedWhereTo], already asked
 * where to.
 */
fun aWalkToASquare(
    square: String,
    refused: String? = null,
    endsEarly: Set<Option.Id> = emptySet(),
    moveRefused: String? = null,
    askedWhereTo: Boolean = false,
    fight: Combat = RecordedView.of("combat-first-turn").combat,
): Walk {
    val turn = Stop(
        THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)), RecordedView.of("combat-first-turn").choices, endsEarly,
        ways = if (moveRefused == null) mapOf(MOVE to WHERE_TO) else emptyMap(), refusals = moveRefused?.let { mapOf(MOVE to it) }.orEmpty(),
        prompt = RecordedView.of("combat-first-turn").decision.prompt,
    )
    val there = Option.Id(square)
    val asked = Stop(
        WHERE_TO_READS, listOf(Line(Line.Kind.Scene, WHERE_TO_READS)), RecordedView.of("combat-moving").choices,
        ways = if (refused == null) mapOf(there to FIGHTING) else emptyMap(), refusals = refused?.let { mapOf(there to it) }.orEmpty(),
        prompt = RecordedView.of("combat-moving").decision.prompt,
    )
    return Walk(mapOf(FIGHTING to turn, WHERE_TO to asked), Seed("1"), if (askedWhereTo) WHERE_TO else FIGHTING, RecordedView.of("sheet-in-a-fight").party, fight = fight)
}

/**
 * The fight on the road as first recorded, but for the walk to K10 ([TWO_WAYS_TO]), as u8a's run offers it now that the
 * shorter way that gives a foe an Opportunity Attack may be taken (#416, kotlin-after-359's combat-struck): 30 ft round
 * the goblin chief by default, and 25 ft on the diagonal past him, which gives him one.
 */
fun theFightWithTwoWays(): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val board = requireNotNull(fight.board)
    val safe = listOf(5 to 5, 6 to 6, 7 to 7, 8 to 8, 9 to 9, 10 to 9).map { (x, y) -> Combat.Square(x, y) }
    val shorter = Combat.Board.Spot.Way(
        listOf(MOVE, Option.Id("10,9,shorter")), "25 ft, the shorter way, gives an Opportunity Attack", "25 ft",
        listOf(6 to 5, 7 to 6, 8 to 7, 9 to 8, 10 to 9).map { (x, y) -> Combat.Square(x, y) }, spends = 0.8333f, provokes = 1,
    )
    val spots = board.spots.map {
        if (it.square != TWO_WAYS_TO) it else Combat.Board.Spot(it.square, it.answers, "30 ft, the safer way", "30 ft", safe, spends = 1f, shorter = shorter)
    }
    val twoWays = Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, board.risky - TWO_WAYS_TO, spots, board.fog)
    return Combat(fight.title, fight.fighters, twoWays, fight.picking, fight.turn, fight.endTurn)
}

/** The square on the road the wizard's first turn offers two ways to, in [theFightWithTwoWays]. */
val TWO_WAYS_TO = Combat.Square(10, 9)

/** The square by the pines on the road, as the wizard's first turn offers walking there. */
fun theSquareByThePines(): Combat.Board.Spot = requireNotNull(RecordedView.of("combat-first-turn").combat.board).spots.first { it.square == Combat.Square(4, 0) }

/** What the scene says while Move asks where to. */
const val WHERE_TO_READS = "Where to?"

/** The turn's option that asks where to walk. */
val MOVE = Option.Id("move")

private const val WHERE_TO = "where to"

/** Where a walk in the fight stands at the wizard's turn. */
const val FIGHTING = "fighting"

/** The fight on the road as recorded first, with the goblin chief come down to [square], as it would stand otherwise. */
fun theFightWithTheChiefAt(square: Combat.Square): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val fighters = fight.fighters.map { fighter ->
        if (fighter.name != "Goblin Chief") {
            fighter
        } else {
            with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot) }
        }
    }
    return Combat(fight.title, fighters, fight.board)
}

/** The fight on the road as recorded first, with the party's [name] come to stand on the goblin chief's square, before it. */
fun theFightWithOnTheChiefsSquare(name: String): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val chief = requireNotNull(fight.fighters.first { it.name == "Goblin Chief" }.square)
    val fighters = fight.fighters.map { fighter ->
        if (fighter.name != name) fighter else with(fighter) { Combat.Fighter(id, name, side, acting, details, chief, picture, aimedAt, reach, cover, whyNot) }
    }
    return Combat(fight.title, fighters, fight.board)
}

/** Every dart of Magic Missile aimed as recorded, with the goblin chief chosen [times] times in place of three. */
fun theDartsAtTheChief(times: Int): Combat {
    val fight = RecordedView.of("combat-picked").combat
    val fighters = fight.fighters.map { fighter ->
        if (fighter.name != "Goblin Chief") {
            fighter
        } else {
            with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot, times) }
        }
    }
    return Combat(fight.title, fighters, fight.board, fight.picking)
}

/** Sleep aimed as recorded, with the goblin chief come down to [square], as it would stand otherwise. */
fun theSleepAimedWithTheChiefAt(square: Combat.Square): Combat {
    val fight = RecordedView.of("combat-aiming").combat
    val fighters = fight.fighters.map { fighter ->
        if (fighter.name != "Goblin Chief") {
            fighter
        } else {
            with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot) }
        }
    }
    return Combat(fight.title, fighters, fight.board, fight.picking)
}

/** The page the turn's first action comes to in [aWalkThroughTheCues]: the turn again, with what the action brought about. */
const val THE_CUES_PLAYED = "played"

/**
 * A walk standing at the wizard's turn in the fight on the road recorded as [recorded], where the turn's first action
 * comes to the turn again, playing the cues recorded with it.
 */
fun aWalkThroughTheCues(recorded: String = "combat-gained"): Walk {
    val fight = aWalkInTheFight(recorded)
    val turn = fight.stops.values.single()
    val first = turn.choices.first().choices.first().option
    return fight.copy(stops = mapOf(fight.at to turn.copy(ways = mapOf(first to THE_CUES_PLAYED)), THE_CUES_PLAYED to turn.copy(cues = RecordedView.of(recorded).cues)))
}

/**
 * A walk on the old road whose hill path leads into the fight on the road as first recorded, the goblins seen there
 * first, with the party as their sheets were recorded in that fight.
 */
fun aWalkUpToTheFight(): Walk {
    val fight = aWalkInTheFight()
    val road = aWalkOnTheOldRoad(party = fight.sheets)
    val path = road.stops.getValue(road.at).copy(ways = mapOf(UP_THE_HILL to FIGHTING))
    return road.copy(stops = mapOf(road.at to path, FIGHTING to fight.stops.values.single().copy(combat = RecordedView.of("combat-first-turn").combat)))
}

/** The page the turn's first action comes to in [aWalkFrom]. */
const val THE_ANSWER_TAKEN = "taken"

/** What the page says once the fight on the road is over. */
const val THE_FIGHT_IS_WON = "The last goblin falls, and the road is quiet."

/**
 * A walk standing at the wizard's turn in the fight on the road recorded as [before], where the turn's first action
 * comes to the moment recorded as [after]: its fight, or none where the fight is over, its choices, and the cues
 * recorded with it.
 */
fun aWalkFrom(before: String, after: String): Walk {
    val fight = aWalkInTheFight(before)
    val turn = fight.stops.values.single()
    val first = turn.choices.first().choices.first().option
    val then = RecordedView.of(after)
    val over = "combat" !in then.holds
    val words = if (over) THE_FIGHT_IS_WON else THE_FIGHT_READS
    val next = Stop(
        words, listOf(Line(Line.Kind.Scene, words)), then.choices, picture = FIGHT_PAINTED,
        combat = if (over) null else then.combat, cues = then.cues, prompt = then.decision.prompt.takeUnless { over },
    )
    return fight.copy(fight = null, stops = mapOf(fight.at to turn.copy(combat = fight.fight, ways = mapOf(first to THE_ANSWER_TAKEN)), THE_ANSWER_TAKEN to next))
}

/** What a lost attack in the fight on the road is told as, in the system's words, once the goblin it was aimed at is down. */
const val THE_ATTACK_IS_LOST = "Corin Vale's attack with Fire Bolt is lost: Goblin Warrior is down."

/** How a fighter down is told first among its details. */
private const val DOWN = "Down"

/** What the wizard is asked once the goblin a ray was aimed at is down. */
const val WHERE_THE_ATTACK_GOES = "Where does the attack go now?"

/**
 * A walk in the fight on the road as recorded first, with a second goblin warrior come out of the pines, where the
 * wizard's ray, its goblin warrior down, is asked where it goes now: each foe left standing, the new warrior and the
 * chief, answered on the square it stands on, which the attack lands on, and listed as a choice too.
 */
fun aRetargetOnTheRoad(): Walk {
    val fight = theFightWithAWarband(more = 1)
    val board = requireNotNull(fight.board)
    val foes = fight.fighters.filter { it.side == Combat.Side.Enemy && DOWN !in it.details }
    val choices = foes.map { ChoiceGroup.Choice(Option.Id(it.id.value), "Scorching Ray: ${it.name} (unhurt)", null) }
    val spots = foes.zip(choices).map { (foe, choice) ->
        val square = requireNotNull(foe.square)
        Combat.Board.Spot(square, listOf(choice.option), choice.label, null, emptyList(), setOf(square))
    }
    val fighters = fight.fighters.map { fighter ->
        val aimed = choices.filter { it.option.value == fighter.id.value }.map { it.option }
        with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, aimed, reach, cover, whyNot, chosen, health, conditions, kind, armour, dying) }
    }
    val asking = Combat(fight.title, fighters, Combat.Board(board.columns, board.rows, board.map, board.walls, board.ground, board.risky, spots))
    val here = Stop(
        THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)), listOf(ChoiceGroup(null, choices)), picture = FIGHT_PAINTED,
        prompt = WHERE_THE_ATTACK_GOES,
    )
    return Walk(mapOf(FIGHTING to here), Seed("1"), FIGHTING, RecordedView.of("sheet-in-a-fight").party, fight = asking)
}

/**
 * A walk standing where the run [view] recorded stands, all of it the recording's own: its scene, the scene's title,
 * the lines told since the last answer, the story before them, the choices and what they ask, the party, the rolls and
 * the fight, the credits its content asks for and whether it takes answers back, drawn without a painting where the scene has none ([view] records none).
 */
fun aWalkAsRecorded(view: RecordedView, seed: String): Walk {
    val lines = view.lines
    val story = view.story
    require(story.takeLast(lines.size) == lines) { "The recorded story ends with the lines told last" }
    val here = Stop(view.scene, lines, view.choices, title = view.sceneTitle, prompt = view.decision.prompt)
    return Walk(
        mapOf(FIGHTING to here), Seed(seed), FIGHTING, view.party, past = story.dropLast(lines.size), rolls = view.rolls, fight = view.combat, credits = view.credits,
        unforgiving = view.unforgiving,
    )
}

/** The words a choice's row is found by on screen: its figures' name and aim where it has figures, else its label. */
val ChoiceGroup.Choice.shownAs: String get() = figures?.let { listOfNotNull(it.name, it.aim).joinToString(" ") } ?: label
