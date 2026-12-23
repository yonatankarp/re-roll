package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A roll as the table sees it thrown: the player's own when the hero rolled its d20, a check, an attack, a saving throw
 * or a Death Saving Throw; anyone else's, and damage, which the one hurt never rolls, are not.
 */
internal object Thrown {
    fun of(event: DndEvent, roll: Roll): Roll = roll.copy(mine = thrower(event) == ActorId.PLAYER)

    // shortcut: no die set aside yet, since a d20 rolled with Advantage or Disadvantage keeps only the one that
    // counted; set setAside here once RollReported keeps the other (#284 R3).
    private fun thrower(event: DndEvent): ActorId? =
        (event as? DndEvent.RollReported)?.actor ?: (event as? DndEvent.DeathSaveRolled)?.actor
}
