package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.VICIOUS_MOCKERY
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion weighing Vicious Mockery at a goblin: the d6 it likely deals, as a share of the goblin's Hit
// Points, and the chance its Wisdom save fails times the next attack's Disadvantage, about a third of the goblin's
// round for the one round it lasts of the fight's likely rounds. The cleric knowing it and Sacred Flame on 5,5, a goblin
// warrior 20 feet north on 5,1, the fighter player far off on 20,20 (a cleric player beside a second goblin on 9,1 in
// the longer fight).

private val G1 = goblinNumbered(1)

private fun theClericBefore(hp: Int = 10, effects: List<ActiveEffect> = emptyList()): DndState =
    theCompanionAmong(aCompanion(pregen = SRD_CLERIC, build = A_MOCKING_CLERICS_BUILD), aGoblin(G1, hp = hp, effects = effects) to Square(5, 1))

private fun at(spell: Spell) =
    TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(G1, TurnChoice.Use.Looks.HitPoints(0)))

class ViciousMockeryWorthTest {
    @Test
    fun `mockery at an unhurt goblin is worth its d6 and the disadvantage it likely leaves`() {
        // Given
        val fight = theClericBefore()
        val expected = 0.985359375

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(at(VICIOUS_MOCKERY)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `mockery at a goblin nearly dead is worth more than sacred flame there`() {
        // Given
        val fight = theClericBefore(hp = 3)
        val expected = 2.1349453125 to 1.6242187500000003

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(at(VICIOUS_MOCKERY))) to checkNotNull(fight.worthOfTheTurns(at(SACRED_FLAME)))

        // Then
        assertEquals(expected.first, actual.first, 1e-9)
        assertEquals(expected.second, actual.second, 1e-9)
    }

    @Test
    fun `mockery at a goblin the cleric already mocked is worth its d6 alone`() {
        // Given
        val fight = theClericBefore(effects = listOf(mockedBy(ALLY)))
        val expected = 0.19214507812499998

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(at(VICIOUS_MOCKERY)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `mockery at a goblin another mocked is worth the disadvantage again`() {
        // Given
        val fight = theClericBefore(effects = listOf(mockedBy(ActorId.PLAYER)))
        val expected = 0.38429015624999996

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(at(VICIOUS_MOCKERY)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the disadvantage counts for the one round it lasts of a fight likely to last longer`() {
        // Given
        val fight = anArena(
            aCompanion(pregen = SRD_CLERIC, build = A_MOCKING_CLERICS_BUILD) to Square(5, 5),
            aGoblin(G1) to Square(5, 1), aGoblin(goblinNumbered(2)) to Square(9, 1), thePlayer(SRD_CLERIC) to Square(20, 20),
        )
        val expected = 1.0692134578125

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(at(VICIOUS_MOCKERY)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
