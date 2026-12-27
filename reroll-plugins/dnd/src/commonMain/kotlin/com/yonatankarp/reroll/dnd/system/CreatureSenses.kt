package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * How far it sees without light: its stat block's printed senses, or the farthest Darkvision its features give, as its
 * species' or a drow's lineage's.
 */
internal fun Actor.senses(rulebook: Rulebook): Senses {
    val build = build ?: return statBlock(rulebook).senses()
    val darkvision = build.passives.mapNotNull { it.summary.darkvision }
    return Senses(darkvision.maxOrNull() ?: 0, 0, 0)
}
