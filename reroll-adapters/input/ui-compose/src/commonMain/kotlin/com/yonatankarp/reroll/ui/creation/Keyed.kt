package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option

/** What a number key does on a step of making or growing a character, as the seal on the tile it picks shows. */
internal sealed interface Keyed {
    /** Gives [option], the tile's answer. */
    data class Gives(val option: Option.Id) : Keyed

    /** Looks at the ways in as [making] says, answering nothing. */
    data class Looks(val making: Making) : Keyed

    /** Nothing now: the tile is a chip the character has already, which is not given again. */
    data class Holds(val option: Option.Id) : Keyed
}

/**
 * What each number key does on this step, as [making] says the ways in are looked at: the first key the first tile's,
 * in the order the tiles are drawn. The tiles are numbered grid by grid, a grid only while every tile so far is within
 * the twelve keys, so a long grid and every grid after it carry no seals: the ways in, or the answers to a way in's
 * question and the heroes the answer chosen leads to, or a way in's own picks; else the step's own picks, then each
 * group of picks unfolded and not drawn as one control. A step with a name to type has none, as the keys type it.
 */
internal fun Creation.keyed(making: Making): List<Keyed> {
    if (name != null) return emptyList()
    val grids = if (doors.isNotEmpty()) {
        when (making) {
            Making.AllWaysIn -> listOf(doors.map { door -> door.answer?.let(Keyed::Gives) ?: Keyed.Looks(Making.Through(door)) })
            is Making.Through -> listOf(making.door.question?.answersOf(making.door) ?: making.door.choices.map { Keyed.Gives(it.option) })
            is Making.ByAnswer -> listOf(making.door.question?.answersOf(making.door).orEmpty(), making.answer.choices.map { Keyed.Gives(it.option) })
        }
    } else {
        listOf(choices.map { Keyed.Gives(it.option) }) + groups.filter { !it.folded && it.layout != Creation.Group.Layout.Segmented }.map { group ->
            group.choices.map { choice ->
                if (group.layout == Creation.Group.Layout.Chips && choice.selected) Keyed.Holds(choice.option) else Keyed.Gives(choice.option)
            }
        }
    }
    return grids.runningFold(emptyList<Keyed>()) { sealed, grid -> sealed + grid }.drop(1).lastOrNull { it.size <= KEYS }.orEmpty()
}

/** The number on the seal of the tile giving or holding [option], if it has one. */
internal fun List<Keyed>.numberOf(option: Option.Id): Int? = indexOfFirst {
    when (it) {
        is Keyed.Gives -> it.option == option
        is Keyed.Holds -> it.option == option
        is Keyed.Looks -> false
    }
}.takeIf { it >= 0 }?.plus(1)

/** The number on the seal of the tile that looks at the ways in as [making] says, if it has one. */
internal fun List<Keyed>.numberOf(making: Making): Int? = indexOfFirst { it is Keyed.Looks && it.making == making }.takeIf { it >= 0 }?.plus(1)

/** Each answer to the question asked behind [door], looking at the heroes it leads to. */
private fun Creation.Question.answersOf(door: Creation.Door): List<Keyed> = answers.map { Keyed.Looks(Making.ByAnswer(door, it)) }

/** How many tiles the number keys reach: 1 to 9, then 0, − and =. */
private const val KEYS = 12
