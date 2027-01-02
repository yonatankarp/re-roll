package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

/** The mark a creature bears from damage that stops its Regeneration until its next turn has started. */
internal val REGENERATION_STOPPED: Actor.TurnMark = Actor.TurnMark.of("regenerationStopped")

/**
 * Regeneration as [this] creature's turn starts: the Hit Points its stat block (its form's, if it has taken one) regains
 * each turn, up to its maximum, where it has at least 1 Hit Point, nothing keeps it from regaining them and the marks it
 * [bore] as the turn came to it hold no [REGENERATION_STOPPED]. Nothing for a character. It rolls no dice.
 */
internal fun Actor.regenerated(rulebook: Rulebook, bore: List<Actor.TurnMark>): List<DndEvent> {
    if (build != null || hp == 0 || cannotHeal || REGENERATION_STOPPED in bore) return emptyList()
    val regains = statBlock(rulebook).regeneration?.hp ?: return emptyList()
    val healed = minOf(regains, maxHp(rulebook) - hp)
    return if (healed > 0) listOf(DndEvent.Healed(id, healed)) else emptyList()
}

/**
 * [REGENERATION_STOPPED] on [this] creature, taking damage of [type] that stops its stat block's Regeneration (its
 * form's, if it has taken one); null for a character, for damage that doesn't stop it, and where it bears the mark
 * already, so two hits leave one.
 */
internal fun Actor.regenerationStoppedBy(type: DamageType, rulebook: Rulebook): DndEvent.OncePerTurnUsed? {
    if (build != null || REGENERATION_STOPPED in usedThisTurn) return null
    val stops = statBlock(rulebook).regeneration?.stoppedBy.orEmpty()
    return if (type in stops) DndEvent.OncePerTurnUsed(id, REGENERATION_STOPPED) else null
}
