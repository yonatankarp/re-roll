package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The deeds that end an effect on the one who has it, done on the paths a stat block's own actions never take: an attack
// roll at an object on the map, and a spell cast free of a slot.

// Invisible on the player until the deeds [endedBy] end it.
private fun invisibleUntil(vararg endedBy: Deed) = ActiveEffect(
    ActiveEffect.Source.of("test:veil"), ActorId.PLAYER, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded,
    endedBy = endedBy.toSet(),
)

class EndedByDeedsTest {
    @Test
    fun `an attack roll at a crate ends what an attack roll ends on the attacker`() {
        // Given
        val veiled = invisibleUntil(Deed.AttackRoll)
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(), 10)), thePlayer(SRD_FIGHTER).copy(effects = listOf(veiled)) to Square(5, 5),
            aGoblin() to Square(20, 20),
        )
        val expected = true

        // When
        val events = TACTIC_RULES.runFrame(
            DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE)), fight, ScriptedDice(listOf(2, 1, 5)),
        ).events.mapNotNull { (it as? Occurrence.Own)?.event }
        val actual = DndEvent.EffectRanOut(ActorId.PLAYER, veiled) in events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast free of a slot ends what a spell cast ends on the caster`() {
        // Given
        val veiled = invisibleUntil(Deed.SpellCast)
        val fight = theFavoredRangerBesideTheGoblins(ranger = aFavoredRanger().copy(effects = listOf(veiled)))
        val free = TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)), free = true)
        val expected = true

        // When
        val events = fight.played(DndFrame.TakeAction(ActorId.PLAYER, free), rules = FAVORED_RANGER_RULES).events
            .mapNotNull { (it as? Occurrence.Own)?.event }
        val actual = DndEvent.EffectRanOut(ActorId.PLAYER, veiled) in events

        // Then
        assertEquals(expected, actual)
    }
}
