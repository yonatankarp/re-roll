package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A roll as the table sees it thrown: the player's own when the hero rolled its d20, a check, an attack, a saving throw
 * or a Death Saving Throw, or its Hit Die; anyone else's, and damage, which the one hurt never rolls, are not. A d20 rolled with
 * Advantage or Disadvantage, a Death Saving Throw's too, lies with the other die set aside beside the one that counted.
 */
internal object Thrown {
    fun of(event: DndEvent, roll: Roll): Roll = roll.copy(mine = thrower(event) == ActorId.PLAYER, setAside = setAside(event))

    private fun thrower(event: DndEvent): ActorId? =
        (event as? DndEvent.RollReported)?.actor ?: (event as? DndEvent.DeathSaveRolled)?.actor ?: (event as? DndEvent.DieRolled)?.actor

    private fun setAside(event: DndEvent): Roll.Kept? =
        ((event as? DndEvent.RollReported)?.setAside ?: (event as? DndEvent.DeathSaveRolled)?.setAside)
            ?.let { Roll.Kept(Die.D20.sides, it.value) }
}
