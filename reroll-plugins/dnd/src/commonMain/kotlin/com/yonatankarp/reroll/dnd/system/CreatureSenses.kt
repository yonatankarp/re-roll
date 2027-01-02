package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * How far it sees without light: its stat block's printed senses (a character's form's, with the farther Darkvision
 * its class features and feats give where the form keeps them), or the farthest Darkvision its features give, as its
 * species' or a drow's lineage's.
 */
internal fun Actor.senses(rulebook: Rulebook): Senses {
    val darkvision = passives.mapNotNull { it.summary.darkvision }.maxOrNull() ?: 0
    if (playsItsCharacter) return Senses(darkvision, 0, 0)
    val printed = statBlock(rulebook).senses()
    return printed.copy(darkvision = maxOf(printed.darkvision, darkvision))
}
