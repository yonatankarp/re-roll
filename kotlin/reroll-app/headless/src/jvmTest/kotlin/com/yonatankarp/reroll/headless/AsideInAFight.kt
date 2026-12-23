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

/** What the rules keep to themselves yet: reach, cover and the walks that give Opportunity Attacks (#284 R1). */
internal val RULES_READS = AsideInAFight(fighter = setOf("reach", "cover"), board = setOf("risky"))

/** The battle map's picture and crop, which the rules do not keep yet (#284 R2). */
internal val MAP = AsideInAFight(board = setOf("map"))

private val AWAITED = RULES_READS + MAP

/**
 * A fight [recorded] and [shown], each without what waits on something named, its shares to four places, and without
 * the Armor Class of a fighter recorded with cover, which counts the cover in and so waits on it with [RULES_READS].
 */
internal fun comparableFights(recorded: Any?, shown: Any?, onSquares: Boolean = false): Pair<Any?, Any?> {
    val covered = recorded.at("fighters").items().filter { it.at("armour").toString().contains(WITH_COVER) }.map { it.at("id") }.toSet()
    fun comparable(fight: Any?) = withoutWalksAwaited(without(withoutArmourOf(fight, covered), AWAITED), onSquares)
    return comparable(offeredOnly(sharesRounded(recorded))) to comparable(shown)
}

/**
 * Only what [aside] names of a fight [recorded] and [shown], its shares to four places, each fighter by its id, and
 * without what of walking waits on the rules, as [withoutWalksAwaited] leaves out with [onSquares].
 */
internal fun onlyAside(recorded: Any?, shown: Any?, aside: AsideInAFight, onSquares: Boolean = false): Pair<Any?, Any?> =
    withoutWalksAwaited(only(offeredOnly(sharesRounded(recorded)), aside), onSquares) to withoutWalksAwaited(only(shown, aside), onSquares)

/**
 * [fight] without what of walking and aiming waits on the rules showing it (#284 R1): the movement its turn has left,
 * the share of it a walk spends, the squares an area lands on, and, unless the decision asked is answered [onSquares]
 * (Move asking where to, an area aimed), every square that answers it, as the turn's own squares to walk to are the
 * rules' too.
 */
private fun withoutWalksAwaited(fight: Any?, onSquares: Boolean): Any? = when (fight) {
    is Map<*, *> -> fight.mapValues { (key, value) ->
        when {
            key == "turn" && value is Map<*, *> -> value.filterKeys { it != "movement" }
            key == "board" && value is Map<*, *> -> value.mapValues { (part, spots) ->
                when {
                    part != "spots" -> spots
                    !onSquares -> emptyList<Any?>()
                    else -> spots.items().map { (it as Map<*, *>).filterKeys { field -> field !in WALKS_AWAITED } }
                }
            }
            else -> value
        }
    }
    else -> fight
}

/** [fight] as recorded, without the options aimed at its fighters that the rules here do not offer ([UNOFFERED]). */
private fun offeredOnly(fight: Any?): Any? = relabelled(fight, "fighters") { fighter ->
    replaced(fighter, "aimedAt", fighter.at("aimedAt").items().filterNot { it in UNOFFERED })
}

/**
 * The options the old game offered on the hero's first turn that the rules here do not offer yet: Light, not played
 * (D32), and Help with an ally's check, offered only once it names the skill helped with (#308 R9c).
 */
private val UNOFFERED = setOf("spell:srd52:spell/light|player", "tactic:help|companion-3")

/** What of a square that answers the decision asked waits on the rules (#284 R1). */
private val WALKS_AWAITED = setOf("spends", "area")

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

/** [fight] with no Armor Class for the fighters [ids] names. */
private fun withoutArmourOf(fight: Any?, ids: Set<Any?>): Any? = relabelled(fight, "fighters") { fighter ->
    if (fighter.at("id") in ids) replaced(fighter, "armour", null) else fighter
}

/** How the old game told an Armor Class that counts a fighter's cover. */
private const val WITH_COVER = ", with "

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

/**
 * How many of bot-6's cues play as recorded: those before Tobin's first turn, the 14th cue recorded. There bot-6 leaves
 * the old recording: Lys, a wizard companion, writes six level 1 spells in her spellbook where the old game's learned
 * four, and her two more picks draw two more dice as the party is made, so the turns after Bram's are rolled otherwise
 * (#312 W1). It left it a cue later already on purpose (D30l2, Command as built): the old game's Tobin cast Command on
 * the Goblin Chief, whose save drew a die, and this one prices only the command it would pick, so Tobin casts Bless,
 * which draws none, and every later draw moves back one. The whole is awaited in RecordedFightAwaitedTest.
 */
internal const val TOBINS_TURN = 13
