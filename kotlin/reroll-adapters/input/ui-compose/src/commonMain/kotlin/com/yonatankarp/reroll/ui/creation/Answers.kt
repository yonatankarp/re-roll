package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Every answer this step draws for the player, and no other. While there are ways in, only they are drawn: a door that
 * answers at once, or else the picks behind its question's answers, or else its own picks. After, its steps, picks,
 * steppers, changes and the way on. A press of anything else, such as one meant for the step before, is never given.
 */
val Creation.answers: Set<Option.Id>
    get() {
        val drawn = if (doors.isNotEmpty()) {
            doors.flatMap { door ->
                val answer = door.answer
                val question = door.question
                when {
                    answer != null -> listOf(answer)
                    question != null -> question.answers.flatMap { it.choices }.map { it.option }
                    else -> door.choices.map { it.option }
                }
            }
        } else {
            (choices + groups.flatMap { it.choices }).map { it.option } + steps.map { it.answer } +
                steppers?.rows.orEmpty().flatMap { listOf(it.minus, it.plus) } + review.map { it.change } + next?.answer
        }
        return drawn.filterNotNull().toSet()
    }
