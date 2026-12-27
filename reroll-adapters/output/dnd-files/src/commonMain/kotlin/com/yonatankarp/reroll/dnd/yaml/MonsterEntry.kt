package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A stat block as its file holds it: its [name] and the [monster] the rules play of it, which names no other content:
 * the actions it can take, each at its printed place, with those left out told, and none where none of its printed
 * actions plays. The places of its save and sure actions that play with no `spell` key written are [unmarked], so one
 * named as a spell is left out where they are put together.
 */
class MonsterEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val monster: Monster,
    unmarked: Set<Int> = emptySet(),
) : DndEntry {
    val unmarked: Set<Int> = unmarked.toSet()

    override val references: List<ContentId> get() = emptyList()
}
