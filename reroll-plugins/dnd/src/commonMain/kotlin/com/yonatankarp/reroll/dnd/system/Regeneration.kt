package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

/**
 * Regeneration as [this] creature's turn starts: the Hit Points its stat block (its form's, if it has taken one) regains
 * each turn, up to its maximum, where it has at least 1 Hit Point and nothing keeps it from regaining them. Nothing for
 * a character. It rolls no dice.
 */
internal fun Actor.regenerated(rulebook: Rulebook): List<DndEvent> {
    if (build != null || hp == 0 || cannotHeal) return emptyList()
    val regains = statBlock(rulebook).regeneration ?: return emptyList()
    val healed = minOf(regains, maxHp(rulebook) - hp)
    return if (healed > 0) listOf(DndEvent.Healed(id, healed)) else emptyList()
}
