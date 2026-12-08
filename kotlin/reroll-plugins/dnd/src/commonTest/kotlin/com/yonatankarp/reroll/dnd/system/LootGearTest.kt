package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

class LootGearTest {
    @Test
    fun `a won fight's loot is followed by the choice of what of it to put on`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(hp = 0), loot = REARGUARD_LOOT)
        val expected = listOf(DndFrame.GearStep(0, REARGUARD_LOOT.gold, REARGUARD_LOOT.items))

        // When
        val actual = fight.running(DndFrame.CheckCombatEnd).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won with no loot asks nothing after`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(hp = 0))
        val expected = emptyList<DndFrame>()

        // When
        val actual = fight.running(DndFrame.CheckCombatEnd).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight not yet over finds no loot to put on`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), loot = REARGUARD_LOOT)
        val expected = emptyList<DndFrame>()

        // When
        val actual = fight.running(DndFrame.CheckCombatEnd).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight lost with the player dead finds no loot to put on`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, failures = 3), goblin(hp = 0), loot = REARGUARD_LOOT)
        val expected = emptyList<DndFrame>()

        // When
        val actual = fight.running(DndFrame.CheckCombatEnd).framesRun()

        // Then
        assertEquals(expected, actual)
    }
}
