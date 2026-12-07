package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A species as its file holds it: the [speed] it walks at, in feet, its traits, by id, and what it asks as a character
 * of it is made, each in the order written.
 */
class SpeciesEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val speed: Int,
    traits: List<ContentId>,
    questions: List<OriginQuestion>,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    val traits: List<ContentId> = traits.toList()

    val questions: List<OriginQuestion> = questions.toList()

    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = traits + questions.flatMap { it.references }
}
