package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stat block's Rampage makes an attack it prints and plays every turn: one of limited use, or a place where none is
// printed or one is left out, is refused; in a shape that doesn't print its attack, it makes none.

private val ONCE_A_DAY = Monster.Action.Uses.PerDay(Pool.of("day:rampage"), 1)

private fun aGnollRampagingWith(attack: Int, vararg printed: Monster.Printed) = Monster(
    15, 27, abilityScores(14, 12, 11, 6, 10, 7), 2, 1, printed.toList(), null,
    initiative = 1, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Fiend, rampage = Rampage(ONCE_A_DAY, attack),
)

private val REND = action("Rend", 4, 5, printed("1d6", 2, DamageType.Piercing))

/** The gnoll with shapes "true" and "hybrid", its Rampage making its Rend, printed in its hybrid shape only. */
private val A_SHAPED_GNOLL = Monster(
    15, 27, abilityScores(14, 12, 11, 6, 10, 7), 2, 1, listOf(REND, action("Claw", 4, 5, printed("1d4", 2, DamageType.Slashing))), null,
    initiative = 1, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Fiend, rampage = Rampage(ONCE_A_DAY, 0),
    shapes = listOf(Monster.Shape("true"), Monster.Shape("hybrid")), printedFor = mapOf(0 to listOf("hybrid")),
)

class RampageMadeTest {
    @Test
    fun `a Rampage is made only in a shape that prints its attack`() {
        // Given
        val expected = listOf(null, Rampage(ONCE_A_DAY, 0))

        // When
        val actual = listOf("true", "hybrid").map { A_SHAPED_GNOLL.inShape(it)?.rampage }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Rampage making an attack of limited use is refused`() {
        // Given
        val limited = Monster.Action("Rend", Attack(4, listOf(printed("1d6", 2, DamageType.Piercing)), Attack.Range(5, null)), ONCE_A_DAY)

        // When / Then
        assertFailsWith<IllegalArgumentException> { aGnollRampagingWith(0, limited) }
    }

    @Test
    fun `a Rampage making an action left out is refused`() {
        // When / Then
        assertFailsWith<IllegalArgumentException> { aGnollRampagingWith(1, REND, Monster.Told("Rampage", attackWithTheAction = false)) }
    }

    @Test
    fun `a Rampage making an attack past the last printed is refused`() {
        // When / Then
        assertFailsWith<IllegalArgumentException> { aGnollRampagingWith(2, REND) }
    }
}
