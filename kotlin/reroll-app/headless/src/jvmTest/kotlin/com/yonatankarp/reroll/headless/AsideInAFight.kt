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
 * here, and each without the hero's reach.
 */
internal fun comparableFights(recorded: Any?, shown: Any?): Pair<Any?, Any?> =
    withoutHerosReach(withSpends(offeredOnly(sharesRounded(recorded)))) to withoutHerosReach(shown)

/** [fight] as recorded, a square aimed at recorded with no share of movement it spends holding none, as it spends none. */
private fun withSpends(fight: Any?): Any? = when (fight) {
    is Map<*, *> -> fight.mapValues { (key, board) ->
        if (key != "board" || board !is Map<*, *>) board
        else board.mapValues { (part, spots) -> if (part == "spots") spots.items().map { mapOf("spends" to null) + (it as Map<*, *>) } else spots }
    }
    else -> fight
}

/**
 * [fight] with no reach for the hero, which differs from the old game's on purpose: the old game read a melee weapon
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
 * The options the old game offered on the hero's first turn that the rules here do not offer yet: Light, not played
 * (D32), and Help with an ally's check, offered only once it names the skill helped with (#308 R9c).
 */
private val UNOFFERED = setOf("spell:srd52:spell/light|player", "tactic:help|companion-3")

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

/**
 * A step's route, which waits on the rules keeping a walk's path on Moved (#284 R4), and a blow's dice, which no event
 * of the rules carries (#284): left out of each cue, recorded and shown.
 */
private val CUES_AWAITED = setOf("route", "dice")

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
