package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentEntry

/**
 * An entry of D&D content as its file holds it: what the rules play of it, with the content it names by id. Each piece
 * of it the rules do not play yet is told beside it as it is read. An entry names other entries by id, as a class its
 * features, so it is put together with them once the whole run's content is read.
 */
sealed interface DndEntry : ContentEntry {
    /** The library headings this entry describes, each `<book>/<section id>` as its file writes it, in that order. */
    val library: List<String>
}
