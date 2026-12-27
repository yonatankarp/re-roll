package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Aid's 5 Hit Points, and 5 more for each higher slot, to its maximum and its current Hit Points: the wizard at level 5
// (at 20 Hit Points) knowing it alone on 5,5, an ally with nothing in hand at 5 Hit Points beside it, a goblin on 5,1.

private fun anAidingWizardsFight() = anArena(
    aWizardOnlyKnowing(AID, 5, 20) to Square(5, 5), anAlly(hp = 5) to Square(6, 5), aGoblin() to Square(5, 1),
)

private fun aidedFrom(slot: Int) = DndFrame.CastAt(ActorId.PLAYER, AID.id, Spell.Level.of(slot), listOf(ALLY, ActorId.PLAYER))

private fun healedOf(events: List<Occurrence<DndEvent>>) = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Healed }

private fun aidChosen(slot: Int?) = TurnChoice.Cast(AID.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)), slot?.let(Spell.Level::of))

class AidUpcastTest {
    @Test
    fun `at level 5 it is offered from its own slot and from a level 3 slot`() {
        // Given
        val fight = anAidingWizardsFight()
        val key = "spell:srd52:spell/aid"
        val expected = listOf(castOption(key, "pick", "choose up to 3 targets"), castOption(key, "pick", "choose up to 3 targets", slot = 3))

        // When
        val actual = fight.castingOffered(key)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from its own level 2 slot each creature regains 5`() {
        // Given
        val fight = anAidingWizardsFight()
        val expected = listOf(DndEvent.Healed(ALLY, 5), DndEvent.Healed(ActorId.PLAYER, 5))

        // When
        val actual = healedOf(fight.played(aidedFrom(2)).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from a level 3 slot each creature regains 10`() {
        // Given
        val fight = anAidingWizardsFight()
        val expected = listOf(DndEvent.Healed(ALLY, 10), DndEvent.Healed(ActorId.PLAYER, 10))

        // When
        val actual = healedOf(fight.played(aidedFrom(3)).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from a level 3 slot each creature's maximum rises by 10`() {
        // Given
        val fight = anAidingWizardsFight()
        val expected = listOf(10, 10)

        // When
        val after = fight.played(aidedFrom(3)).state
        val actual = listOf(ALLY, ActorId.PLAYER).map { after.actors.getValue(it).maxHp(ARENA_RULEBOOK) - fight.actors.getValue(it).maxHp(ARENA_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chosen one by one from its own slot it is worth the points it gives, less the slot`() {
        // Given
        val fight = anAidingWizardsFight()
        val expected = -1.8327773317708331

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(aidChosen(null)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `from a level 3 slot it is worth the higher points, less that slot`() {
        // Given
        val fight = anAidingWizardsFight()
        val expected = -2.9587936018229164

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(aidChosen(3)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
