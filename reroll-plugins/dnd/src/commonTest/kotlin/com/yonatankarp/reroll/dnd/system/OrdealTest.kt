package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Coming back from the dead is an ordeal (SRD 5.2.1 Raise Dead): a penalty to every D20 Test, 1 less each time the
// creature finishes a Long Rest, until none is left. A goblin warrior's save and attack, and a fighter's rests.

private val SCIMITAR_ATTACK = Attack(4, listOf(printed("1d6", 2, DamageType.Slashing)), Attack.Range(5, normal = null))

/** The fighter with an ordeal of [ordeal], resting. */
private fun aFighterUnderAnOrdealOf(ordeal: Int): DndState = aRunAs(SRD_FIGHTER).withPlayer { it.copy(ordeal = ordeal) }

class OrdealTest {
    @Test
    fun `an ordeal of 4 takes 4 off a save`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 10, 11, 7), listOf(11))

        // When
        val actual = saving(aGoblin().copy(ordeal = 4), Ability.Constitution, 10, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ordeal takes its penalty off an attack roll on top of Exhaustion's`() {
        // Given
        val goblin = aGoblin(exhaustion = 1).copy(ordeal = 4)
        val expected = 4 - 2 - 4

        // When
        val actual = goblin.attackBonus(SCIMITAR_ATTACK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest finished takes 1 off the ordeal`() {
        // Given
        val party = aFighterUnderAnOrdealOf(4)
        val expected = Occurrence.Own(DndEvent.OrdealChanged(ActorId.PLAYER, 3)) to 3

        // When
        val events = party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events
        val actual = events.single { (it as? Occurrence.Own)?.event is DndEvent.OrdealChanged } to party.after(events).player.ordeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ordeal ends at none and a long rest without one changes nothing`() {
        // Given
        val expected = listOf(0, 0)

        // When
        val actual = listOf(1, 0).map { ordeal ->
            val party = aFighterUnderAnOrdealOf(ordeal)
            party.after(party.running(DndFrame.FinishRest(Rest.Long, party.restStart())).events).player.ordeal
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest leaves the ordeal as it was`() {
        // Given
        val party = aFighterUnderAnOrdealOf(4)
        val expected = 4

        // When
        val actual = party.after(party.running(DndFrame.FinishRest(Rest.Short, party.restStart())).events).player.ordeal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ordeal takes its penalty off Initiative on top of Exhaustion's`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER, exhaustion = 1).copy(ordeal = 4)
        val build = checkNotNull(fighter.build)
        val expected = build.initiative - 2 - 4

        // When
        val actual = fighter.initiativeBonus(build, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
