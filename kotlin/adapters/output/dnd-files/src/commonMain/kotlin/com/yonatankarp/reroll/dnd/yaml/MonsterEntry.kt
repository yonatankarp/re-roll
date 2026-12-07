package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A stat block as its file holds it: the [monster] the rules play of it, which names no other content, or null where
 * it cannot play as written at all: where an action left out stands before one that plays, since each action is known
 * by its printed place, or where an attack costing the action is left out while another action plays, since its
 * Multiattack would make other attacks.
 */
class MonsterEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val monster: Monster?,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = emptyList()
}
