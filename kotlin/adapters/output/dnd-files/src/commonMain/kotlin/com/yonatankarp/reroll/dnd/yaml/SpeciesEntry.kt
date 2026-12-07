package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A species as its file holds it: its [name], which a book of higher precedence may print again, the [speed] it walks
 * at, in feet, its traits, by id, and what it asks as a character of it is made, each in the order written.
 */
class SpeciesEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val name: String,
    val speed: Int,
    traits: List<ContentId>,
    questions: List<OriginQuestion>,
) : DndEntry {
    val traits: List<ContentId> = traits.toList()

    val questions: List<OriginQuestion> = questions.toList()

    override val references: List<ContentId> get() = traits + questions.flatMap { it.references }
}
