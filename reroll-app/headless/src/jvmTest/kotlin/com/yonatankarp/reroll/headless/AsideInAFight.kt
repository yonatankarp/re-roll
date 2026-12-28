package com.yonatankarp.reroll.headless

/**
 * Fields of a recorded fight the live board leaves empty until what turns them on lands, so they are left out of the
 * comparison on both sides: those named of the fight itself ([fight]), of each fighter ([fighter]), of the board
 * ([board]) and of its fog ([fog]).
 */
internal class AsideInAFight(
    val fight: Set<String> = emptySet(),
    val fighter: Set<String> = emptySet(),
    val board: Set<String> = emptySet(),
    val fog: Set<String> = emptySet(),
) {
    operator fun plus(other: AsideInAFight) =
        AsideInAFight(fight + other.fight, fighter + other.fighter, board + other.board, fog + other.fog)
}

/** What answers the decision waited on, which the view of a fight is given since #284 S0 and answers since S3. */
internal val DECIDING = AsideInAFight(
    fight = setOf("picking", "turn", "endTurn"), fighter = setOf("aimedAt", "whyNot", "chosen"), board = setOf("spots"),
)

/** The tokens' pictures and the kinds of foe, read from the content's art index since #284 S5. */
internal val TOKENS = AsideInAFight(fighter = setOf("picture", "kind"))

/** Reach, cover and the walks that give Opportunity Attacks, read from the rules since #284 S6a (R1). */
internal val RULES_READS = AsideInAFight(fighter = setOf("reach", "cover", "armour"), board = setOf("risky"))

/** The battle map's picture and crop, kept by the rules since #284 R2 and drawn since S6a. */
internal val MAP = AsideInAFight(board = setOf("map"))

/**
 * A fight [recorded] and [shown], each with its shares to four places, the recorded one without what is not offered
 * here, and each without the hero's reach, its walk to K10 nor the gate's squares.
 */
internal fun comparableFights(recorded: Any?, shown: Any?): Pair<Any?, Any?> =
    withoutTheGate(withoutTheWalkToK10(withoutHerosReach(withHalfSquareSpheres(withSpends(offeredOnly(sharesRounded(recorded))))))) to
        withoutTheGate(withoutTheWalkToK10(withoutHerosReach(shown)))

/**
 * [fight] without the gate's two squares, L11 and M11 (11,10 and 12,10), as a wall, a door, a risky square or a square
 * to walk to: the rearguard's map has had a shut gate there since #416 slice 19, where the recording, older than it,
 * had an open gap the hero could walk into.
 */
private fun withoutTheGate(fight: Any?): Any? = relabelled(fight, "board") { board ->
    if (board !is Map<*, *>) {
        board
    } else {
        val gate = { square: Any? -> square is Map<*, *> && (square["x"] to square["y"]) in GATE }
        board.mapValues { (part, value) ->
            when (part) {
                "walls", "risky" -> (value as? List<*>)?.filterNot(gate) ?: value
                "ground", "spots" -> (value as? List<*>)?.filterNot { gate((it as? Map<*, *>)?.get("square")) } ?: value
                else -> value
            }
        }
    }
}

/** The gate's squares on the road map, shut in the rearguard fight. */
private val GATE = setOf(11 to 10, 12 to 10)

/**
 * [fight] with each aim's area as a sphere lands here since #285 (a square is in an area when at least half of it is):
 * Sleep's 5-foot sphere is the 2 by 2 squares round the corner south-east of the square aimed at, where the recording
 * drew the 3 by 3 round it. Those four squares are among the recorded nine, so the recorded area keeps only them.
 */
internal fun withHalfSquareSpheres(fight: Any?): Any? = relabelled(fight, "board") { board ->
    relabelled(board, "spots") { spot ->
        if (spot is Map<*, *> && spot["square"] is Map<*, *> && spot["area"] is List<*>) replaced(spot, "area", sphereOf(spot["square"], spot["area"])) else spot
    }
}

/** Of a recorded [area] round [square], the squares a sphere of half squares aimed there covers: it and those south-east. */
internal fun sphereOf(square: Any?, area: Any?): List<Any?> {
    val x = square.at("x").toString().toInt()
    val y = square.at("y").toString().toInt()
    return area.items().filter { it.at("x").toString().toInt() - x in 0..1 && it.at("y").toString().toInt() - y in 0..1 }
}

/**
 * [fight] without the hero's walk to K10 (10,9) nor its mark as risky, which differ from the recording's on purpose
 * (#416): the recording walked the cheapest way, 25 feet through the goblin chief's reach, giving an Opportunity Attack;
 * the rules here walk the way that gives the fewest, 30 feet round it, giving none.
 */
private fun withoutTheWalkToK10(fight: Any?): Any? = relabelled(fight, "board") { board ->
    if (board !is Map<*, *>) {
        board
    } else {
        val k10 = { square: Any? -> square is Map<*, *> && square["x"] == K10.first && square["y"] == K10.second }
        board.mapValues { (part, value) ->
            when (part) {
                "risky" -> (value as? List<*>)?.filterNot(k10) ?: value
                // Only the walk there, which has a cost: an aim at K10 (Sleep's) is still compared.
                "spots" -> (value as? List<*>)?.filterNot { (it as? Map<*, *>)?.let { spot -> k10(spot["square"]) && spot["cost"] != null } == true } ?: value
                else -> value
            }
        }
    }
}

/**
 * [fight] with no route to any square on its board: asked where to move, the recording drew none, and the board here
 * draws each square's safe way as on the turn (#416 b).
 */
internal fun withoutRoutes(fight: Any?): Any? = relabelled(fight, "board") { board ->
    if (board !is Map<*, *>) board else board.mapValues { (part, spots) -> if (part == "spots") spots.items().map { replaced(it, "route", null) } else spots }
}

/** The square K10, where the hero's walk on the first turn differs from the recording's. */
private val K10 = 10 to 9

/** [fight] as recorded, a square aimed at recorded with no share of movement it spends holding none, as it spends none. */
private fun withSpends(fight: Any?): Any? = when (fight) {
    is Map<*, *> -> fight.mapValues { (key, board) ->
        if (key != "board" || board !is Map<*, *>) board
        else board.mapValues { (part, spots) -> if (part == "spots") spots.items().map { mapOf("spends" to null) + (it as Map<*, *>) } else spots }
    }
    else -> fight
}

/**
 * [fight] with no reach for the hero, which differs from the recording's on purpose: the recording read a melee weapon
 * that can be thrown, as Corin Vale's dagger, by its range thrown, so it gave Corin no melee reach; the rules here reach
 * 5 feet with it, as the dagger strikes in melee.
 */
private fun withoutHerosReach(fight: Any?): Any? = relabelled(fight, "fighters") { fighter ->
    if (fighter.at("id") == HERO) replaced(fighter, "reach", null) else fighter
}

/** The hero, Corin Vale. */
private const val HERO = "player"

/** Only what [aside] names of a fight [recorded] and [shown] as [comparableFights] compares them, each fighter by its id. */
internal fun onlyAside(recorded: Any?, shown: Any?, aside: AsideInAFight): Pair<Any?, Any?> =
    comparableFights(recorded, shown).let { (expected, actual) -> only(expected, aside) to only(actual, aside) }

/** [fight] as recorded, without the options aimed at its fighters that the rules here do not offer ([UNOFFERED]). */
private fun offeredOnly(fight: Any?): Any? = relabelled(fight, "fighters") { fighter ->
    replaced(fighter, "aimedAt", fighter.at("aimedAt").items().filterNot { it in UNOFFERED })
}

/**
 * The options recorded on the hero's first turn that the rules here do not offer yet: Help with an ally's
 * check, offered only once it names the skill helped with (#308 R9c).
 */
private val UNOFFERED = setOf("tactic:help|companion-3")

/** [fight] with [keys] left out of each of its fighters. */
internal fun withoutFighters(fight: Any?, keys: Set<String>): Any? = without(fight, AsideInAFight(fighter = keys))

private fun without(fight: Any?, aside: AsideInAFight): Any? = picked(fight, aside) { key, keys -> key !in keys }

private fun only(fight: Any?, aside: AsideInAFight): Any? =
    picked(fight, AsideInAFight(aside.fight, aside.fighter + "id", aside.board, aside.fog)) { key, keys -> key in keys }

/**
 * [fight] with the entries of it, of its fighters, of its board and of its fog that [keep] holds for, by key and the
 * keys [aside] names there; the entries that hold the fighters, the board and the fog are kept whatever.
 */
private fun picked(fight: Any?, aside: AsideInAFight, keep: (Any?, Set<String>) -> Boolean): Any? =
    entries(fight, aside.fight, keep)?.mapValues { (key, value) ->
        when (key) {
            "fighters" -> value.items().map { entries(it, aside.fighter, keep) }
            "board" -> entries(value, aside.board, keep)?.mapValues { (part, fog) -> if (part == "fog") entries(fog, aside.fog, keep) else fog }
            else -> value
        }
    }

private fun entries(map: Any?, keys: Set<String>, keep: (Any?, Set<String>) -> Boolean): Map<Any?, Any?>? = when (map) {
    is Map<*, *> -> map.filterKeys { it in PARTS || it == "fog" || keep(it, keys) }
    else -> null
}

/** What holds a fight's parts, kept whatever is left out of them. */
private val PARTS = setOf("fighters", "board")

/** A blow's dice, which no event of the rules carries (#284): left out of each cue, recorded and shown. */
private val CUES_AWAITED = setOf("dice")

/** The fields of a cue recorded only from U9d-2 and U9d-3 on: an older recording has none, so the shown cue keeps none. */
private val CUES_RECORDED_LATER = setOf("attack", "critical", "health", "said")

/**
 * The kinds of cue the first recordings kept, at U9d, before the heals, the falls, the start and end, the spells, the
 * turns, the steps and the saves resisted were recorded.
 */
internal val FIRST_CUES = setOf("Rolled", "Hurt", "Gained")

/**
 * The cues [recorded] and [shown], of the [kinds] recorded when given, each without what waits on something named and
 * the shown one without the fields recorded only later where its recorded one has none, the shares to four places.
 */
internal fun comparableCues(recorded: Any?, shown: List<Map<String, Any?>>, kinds: Set<String>? = null): Pair<Any?, Any?> {
    val expected = sharesRounded(recorded).items().map { (it as Map<*, *>).filterKeys { key -> key !in CUES_AWAITED } }
    val actual = shown.filter { kinds == null || it["kind"] in kinds }.mapIndexed { place, cue ->
        val old = expected.getOrNull(place).orEmpty()
        cue.filterKeys { it !in CUES_AWAITED && (it in old || it !in CUES_RECORDED_LATER) }
    }
    return expected to actual
}
