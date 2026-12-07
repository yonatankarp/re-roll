package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentEntry

/**
 * An entry of D&D content as its file holds it: what the rules play of it, with the content it names by id, and each
 * piece of it the rules do not play yet ([notPlayed]), in the order written. An entry names other entries by id, as a
 * class its features, so it is put together with them once the whole run's content is read.
 */
sealed interface DndEntry : ContentEntry {
    val notPlayed: List<NotPlayedYet>
}
