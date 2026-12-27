package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.roll.saved
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The picture a line of the journal wears: a spell cast at a creature, an attack that hit or missed, a check or a
 * Death Saving Throw that succeeded or failed; none for anything else.
 */
internal object LineIcons {
    fun of(occurrence: Occurrence<DndEvent>): Icon? = when (occurrence) {
        is Occurrence.Told -> null
        is Occurrence.Own -> occurrence.event.let { event ->
            (event as? DndEvent.RollReported)?.let(::rolled) ?: (event as? DndEvent.DeathSaveRolled)?.let { if (it.saved) Icon.Success else Icon.Failure }
        }
    }

    private fun rolled(event: DndEvent.RollReported): Icon = when (val against = event.against) {
        is DndEvent.RollReported.Against.Attack -> when {
            against.action?.isSpell == true -> Icon.Spell
            else -> when (against.outcome) {
                AttackOutcome.Miss -> Icon.Miss
                is AttackOutcome.Hit -> Icon.Hit
            }
        }
        is DndEvent.RollReported.Against.Object -> when (against.outcome) {
            AttackOutcome.Miss -> Icon.Miss
            is AttackOutcome.Hit -> Icon.Hit
        }
        is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save -> if (event.success) Icon.Success else Icon.Failure
    }
}
