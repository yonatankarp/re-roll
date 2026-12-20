package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * Whether [this] creature is immune to [condition], so nothing gives it the condition: a monster whose stat block prints
 * the immunity. A character is immune to none.
 */
internal fun Actor.immuneTo(condition: Condition, rulebook: Rulebook): Boolean =
    build == null && statBlock(rulebook).immuneTo(condition)
