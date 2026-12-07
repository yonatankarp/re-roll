package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A spell as its file holds it: its [name], its [level], the classes that may learn it, by id, and the [spell] the rules
 * cast in a fight, or null where what it does is not played yet, each such piece told.
 */
class SpellEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val name: String,
    val level: Spell.Level,
    classes: List<ContentId>,
    val spell: Spell?,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    val classes: List<ContentId> = classes.toList()

    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = classes
}
