package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A feat as its file holds it: its [category], if the rules know it, the features it grants, by id, what it asks as it
 * is taken, each in the order written, and whether it [teachesSpells], picked between scenes, as Magic Initiate does.
 */
class FeatEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val category: Category?,
    grants: List<ContentId>,
    questions: List<OriginQuestion>,
    val teachesSpells: Boolean,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    val grants: List<ContentId> = grants.toList()

    val questions: List<OriginQuestion> = questions.toList()

    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = grants + questions.flatMap { it.references }

    /** Which feats it is among: those taken at a character's origin, a fighting style, or the rest. */
    enum class Category { Origin, General, FightingStyle, EpicBoon }
}
