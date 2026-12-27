package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * Finds each piece of content [adventure] names, as often as it names it, that the rules do not play: an entry of a kind
 * they do not play at all. Every stat block read plays, at least in part.
 */
internal fun Shelf.findUnplayedIn(adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>) {
    for (reference in adventure.references) {
        if (reference in unplayed) notPlayed(reference, null)
    }
}
