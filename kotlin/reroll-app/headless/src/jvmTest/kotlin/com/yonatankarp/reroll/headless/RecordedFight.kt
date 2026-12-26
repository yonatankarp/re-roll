package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Roll
import kotlin.math.roundToLong

// A fight as the recorded views lay it out: each field under its recorded name, a closed set by its name, an answer by
// its option's id, a set of squares in reading order, a share of hit points or movement to four places, as the old game
// kept more of a third than a Float does. So a recorded fight and a live session's compare field by field.

internal fun Combat?.recorded(): Any? = this?.let { combat ->
    mapOf(
        "title" to combat.title,
        "picking" to combat.picking?.let { mapOf("said" to it.said, "cast" to it.cast?.value, "back" to it.back.value) },
        "turn" to combat.turn?.let { turn ->
            mapOf(
                "marks" to turn.marks.map { mapOf("said" to it.said, "spent" to it.spent) },
                "movement" to turn.movement?.let { mapOf("share" to share(it.share), "said" to it.said) },
            )
        },
        "endTurn" to combat.endTurn?.value,
        "fighters" to combat.fighters.map { it.recorded() },
        "board" to combat.board?.recorded(),
    )
}

private fun Combat.Fighter.recorded() = mapOf(
    "id" to id.value, "name" to name, "side" to side.name, "acting" to acting, "details" to details,
    "square" to square?.recorded(), "picture" to picture?.value, "aimedAt" to aimedAt.map { it.value }, "reach" to reach,
    "whyNot" to whyNot, "chosen" to chosen, "health" to health?.let(::share),
    "conditions" to conditions.map { mapOf("mark" to it.mark, "said" to it.said) }, "armour" to armour,
    "kind" to kind?.let { mapOf("name" to it.name, "picture" to it.picture.value) },
    "cover" to cover?.let { mapOf("mark" to it.mark, "said" to it.said) }, "dying" to dying,
)

private fun Combat.Board.recorded() = mapOf(
    "fog" to fog?.let { mapOf("revealed" to it.revealed.recorded(), "seen" to it.seen.recorded()) },
    "columns" to columns, "rows" to rows,
    "map" to map?.let { mapOf("picture" to it.picture.value, "crop" to it.crop.let { crop -> mapOf("x" to crop.x, "y" to crop.y, "width" to crop.width, "height" to crop.height) }) },
    "walls" to walls.recorded(),
    "ground" to ground.map { mapOf("square" to it.square.recorded(), "kind" to it.kind.name) },
    "risky" to risky.recorded(),
    "spots" to spots.map { spot ->
        mapOf(
            "square" to spot.square.recorded(), "answers" to spot.answers.map { it.value }, "said" to spot.said,
            "cost" to spot.cost, "spends" to spot.spends?.let(::share), "route" to spot.route.map { it.recorded() },
            "area" to spot.area.recorded(),
        ) + spot.shorter?.let { way ->
            // Only where there is one, as the old game had none.
            mapOf(
                "shorter" to mapOf(
                    "answers" to way.answers.map { it.value }, "said" to way.said, "cost" to way.cost,
                    "spends" to way.spends?.let(::share), "route" to way.route.map { it.recorded() }, "provokes" to way.provokes,
                ),
            )
        }.orEmpty()
    },
)

private fun Combat.Square.recorded() = mapOf("x" to x, "y" to y)

private fun Set<Combat.Square>.recorded() = sortedWith(compareBy({ it.y }, { it.x })).map { it.recorded() }

/** A share from 0 to 1 to four places. */
private fun share(value: Float): Double = (value * PLACES).roundToLong() / PLACES

/** [recorded], a fight as the old game kept it, with each share of hit points or movement to four places. */
internal fun sharesRounded(recorded: Any?): Any? = when (recorded) {
    is Map<*, *> -> recorded.entries.associate { (key, value) ->
        key to if (key in SHARES && value is Number) (value.toDouble() * PLACES).roundToLong() / PLACES else sharesRounded(value)
    }
    is List<*> -> recorded.map(::sharesRounded)
    else -> recorded
}

/** The cues of a fight as the recorded views lay them out: each by its kind, then its fields under their recorded names. */
internal fun List<Cue>.recorded(): List<Map<String, Any?>> = map { cue -> mapOf("kind" to cue::class.simpleName) + cue.fields() }

private fun Cue.fields(): Map<String, Any?> = when (this) {
    is Cue.Rolled -> mapOf(
        "by" to by.value, "at" to at?.value, "attack" to attack?.let { mapOf("with" to it.name, "style" to it.style.name) },
        "roll" to roll.let {
            mapOf(
                "actor" to it.actor, "label" to it.label, "math" to it.math, "outcome" to it.outcome.name,
                "kept" to it.kept?.let { kept -> mapOf("sides" to kept.sides, "face" to kept.face) }, "foe" to it.foe, "mine" to it.mine,
            )
        },
    )
    is Cue.Hurt -> mapOf(
        "fighter" to fighter.value, "amount" to amount, "said" to said, "dice" to dice, "critical" to critical,
        "health" to health?.let(::share),
    )
    is Cue.Gained -> mapOf("fighter" to fighter.value, "condition" to condition, "said" to said)
    is Cue.Healed -> mapOf("fighter" to fighter.value, "amount" to amount, "said" to said, "health" to health?.let(::share))
    is Cue.Rose -> mapOf("fighter" to fighter.value, "said" to said, "health" to health?.let(::share))
    is Cue.Lost -> mapOf("fighter" to fighter.value, "said" to said)
    is Cue.Down -> mapOf("fighter" to fighter.value, "said" to said)
    is Cue.Began -> mapOf("surprised" to surprised?.name)
    is Cue.Ended -> mapOf("outcome" to outcome.name)
    is Cue.Cast -> mapOf("fighter" to fighter.value, "said" to said)
    is Cue.Turned -> mapOf("fighter" to fighter.value)
    is Cue.Moved -> mapOf("fighter" to fighter.value, "to" to to.recorded(), "route" to route.map { it.recorded() })
    is Cue.Resisted -> mapOf("fighter" to fighter.value, "what" to what, "said" to said)
    is Cue.Legendary -> mapOf("fighter" to fighter.value, "action" to action, "said" to said)
    is Cue.LegendaryResistance -> mapOf("fighter" to fighter.value, "left" to left, "said" to said)
    is Cue.Lair -> mapOf("action" to action, "said" to said)
}

/** Whether each roll of the run was the player's own to throw, by the answer it came in, in the order rolled. */
internal fun List<List<Roll>>.recordedMine(): List<List<Boolean>> = map { rolls -> rolls.map { it.mine } }

private const val PLACES = 10_000.0

private val SHARES = setOf("health", "share", "spends")
