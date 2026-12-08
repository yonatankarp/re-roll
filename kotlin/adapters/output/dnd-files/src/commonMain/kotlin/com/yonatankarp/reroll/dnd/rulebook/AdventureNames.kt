package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * Finds each piece of content [adventure] names, as often as it names it, that the rules do not play: a monster with
 * no stat block the rules play, as one an encounter fields, and an entry of a kind they do not play at all.
 */
internal fun Shelf.findUnplayedIn(adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>) {
    for (reference in adventure.references) {
        val plays = monsters[reference]?.let { it.monster != null } ?: (reference !in unplayed)
        if (!plays) notPlayed(reference, null)
    }
}
