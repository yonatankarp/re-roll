package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.creature.Senses

private val SENSE = Regex("""\b(darkvision|blindsight|truesight) (\d+) ft""", RegexOption.IGNORE_CASE)

/** The senses a stat block's [text] prints, as "Darkvision 60 ft.", the farthest of each where one is printed twice. */
internal fun printedSenses(text: String?): Senses {
    val found = SENSE.findAll(text.orEmpty()).map { it.groupValues[1].lowercase() to it.groupValues[2].toInt() }.toList()
    fun farthest(sense: String) = found.filter { it.first == sense }.maxOfOrNull { it.second } ?: 0
    return Senses(farthest("darkvision"), farthest("blindsight"), farthest("truesight"))
}
