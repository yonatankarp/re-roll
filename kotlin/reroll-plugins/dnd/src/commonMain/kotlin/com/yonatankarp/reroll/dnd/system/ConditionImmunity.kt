package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * Whether [this] creature is immune to [condition], so nothing gives it the condition: a monster whose stat block prints
 * the immunity. A character is immune to none.
 */
internal fun Actor.immuneTo(condition: Condition, rulebook: Rulebook): Boolean =
    build == null && statBlock(rulebook).immuneTo(condition)

/**
 * The conditions of [afflicts] [this] creature is given, in their order: each but one it is immune to, or immune to the
 * condition that one is given with.
 */
internal fun Actor.givenOf(afflicts: Spell.Resolution.Save.OnFail.Afflicts, rulebook: Rulebook): List<Condition> =
    afflicts.conditions.filterNot { condition ->
        immuneTo(condition, rulebook) || afflicts.immuneWith[condition]?.let { immuneTo(it, rulebook) } == true
    }
