package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// Anything underwater has Resistance to Fire damage. A goblin at its 10 Hit Points dealt 8 damage.

private fun DndState.goblinHpAfter(type: DamageType): Int? =
    after(dealt(GOBLIN, null, mapOf(type to 8), false, WATER_RULEBOOK, noDice())).actors.getValue(GOBLIN).hp

private fun theFighterAndAGoblin() = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 6))

class UnderwaterFireTest {
    @Test
    fun `underwater a goblin takes half the fire damage dealt it`() {
        // Given
        val fight = theFighterAndAGoblin().foughtUnderwater()
        val expected = 6

        // When
        val actual = fight.goblinHpAfter(DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water a goblin takes the whole of the fire damage dealt it`() {
        // Given
        val fight = theFighterAndAGoblin()
        val expected = 2

        // When
        val actual = fight.goblinHpAfter(DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin takes the whole of the cold damage dealt it`() {
        // Given
        val fight = theFighterAndAGoblin().foughtUnderwater()
        val expected = 2

        // When
        val actual = fight.goblinHpAfter(DamageType.Cold)

        // Then
        assertEquals(expected, actual)
    }
}
