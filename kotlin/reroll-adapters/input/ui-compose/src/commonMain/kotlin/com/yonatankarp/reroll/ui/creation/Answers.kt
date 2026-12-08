package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Every answer this step shows the player, wherever it is drawn: its steps, picks, doors and the picks behind them,
 * steppers, changes and the way on. A press of anything else, such as one meant for the step before, is never given.
 */
val Creation.answers: Set<Option.Id>
    get() {
        val picks = choices + groups.flatMap { it.choices } +
            doors.flatMap { door -> door.choices + door.question?.answers.orEmpty().flatMap { it.choices } }
        val others = steps.map { it.answer } + doors.map { it.answer } +
            steppers?.rows.orEmpty().flatMap { listOf(it.minus, it.plus) } + review.map { it.change } + next?.answer
        return (picks.map { it.option } + others.filterNotNull()).toSet()
    }
