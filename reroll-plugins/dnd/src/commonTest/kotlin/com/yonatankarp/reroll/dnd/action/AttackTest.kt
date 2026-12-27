package com.yonatankarp.reroll.dnd.action

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.printed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val MELEE = Attack.Range(5, normal = null)

class AttackTest {
    @Test
    fun `a stat block's attack dealing no damage cannot be built unless its hit grapples`() {
        // Given
        val expected = listOf("An attack deals damage or grapples on a hit", "Smother")

        // When
        val actual = listOf(
            assertFailsWith<IllegalArgumentException> { Monster.Action("Smother", Attack(4, emptyList(), MELEE)) }.message,
            Monster.Action("Smother", Attack(4, emptyList(), MELEE), grapple = Monster.Action.Grapple(Dc.of(13))).name,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attack keeps the damage it was given`() {
        // Given: an Avatar of Death's two kinds of damage, a third added to the list after the attack is made
        val damage = mutableListOf(printed("1d8", 3, DamageType.Slashing), printed("1d8", null, DamageType.Necrotic))
        val attack = Attack(30, damage, MELEE)
        damage += printed("1d6", null, DamageType.Fire)
        val expected = listOf(DamageType.Slashing, DamageType.Necrotic)

        // When
        val actual = attack.damage.map { it.type }

        // Then
        assertEquals(expected, actual)
    }
}
