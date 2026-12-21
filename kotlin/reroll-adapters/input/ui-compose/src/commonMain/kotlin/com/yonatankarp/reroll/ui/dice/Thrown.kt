package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Roll

/**
 * The dice thrown on the table as the run went from [before] to [after] by its answers: each roll of the player's own
 * hero made since, in the order made, whose die that counted is a d20. None where there was no run before.
 */
fun thrownBetween(before: Session?, after: Session): List<Roll> =
    if (before == null) emptyList() else after.rolls.drop(before.rolls.size).flatten().filter { it.mine && it.kept?.sides == D20_SIDES }

/** The sides of the die thrown on the table. */
private const val D20_SIDES = 20
