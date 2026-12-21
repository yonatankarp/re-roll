package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation

/**
 * Which of the ways in to making a character the player is looking at: only where they look, since nothing is
 * answered until they pick. A step with no ways in is drawn whole whatever this says.
 */
sealed interface Making {
    /** Every way in, side by side. */
    data object AllWaysIn : Making

    /** The way in [door], opened: its picks, or the question it asks first. */
    data class Through(val door: Creation.Door) : Making

    /** The question of [door] answered with [answer]: the picks that answer leads to. */
    data class ByAnswer(val door: Creation.Door, val answer: Creation.Question.Answer) : Making
}
