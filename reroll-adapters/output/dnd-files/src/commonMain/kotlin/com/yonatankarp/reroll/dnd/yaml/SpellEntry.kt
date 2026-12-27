package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A spell as its file holds it: its [name], its [level], the classes that may learn it, by id, the [spell] the rules
 * cast in a fight, or null where what it does is not played yet, each such piece told, its rules [text], and whether it
 * [acts]: whether its activation does something, in a fight or between fights, played or not, and whether it has the
 * [ritual] tag; and its [school], [castingTime], [range] and [components], as written.
 */
class SpellEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val level: Spell.Level,
    classes: List<ContentId>,
    val spell: Spell?,
    val text: String,
    val acts: Boolean,
    val ritual: Boolean,
    val school: String,
    val castingTime: String,
    val range: String,
    val components: String = "",
) : DndEntry {
    val classes: List<ContentId> = classes.toList()

    override val references: List<ContentId> get() = classes
}
