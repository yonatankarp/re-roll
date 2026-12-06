package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MonsterRefusalTest {
    private fun aStatBlock(hp: Int = 7, multiattack: Int = 1) =
        Monster(12, hp, abilityScores(), 2, multiattack, emptyList(), null)

    @Test
    fun `a monster with no hit points cannot be built`() {
        // Given
        val table = listOf(
            0 to "A monster has at least 1 Hit Point, not 0",
            -1 to "A monster has at least 1 Hit Point, not -1",
            Int.MIN_VALUE to "A monster has at least 1 Hit Point, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (hp, _) -> assertFailsWith<IllegalArgumentException> { aStatBlock(hp = hp) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack making no attack cannot be built`() {
        // Given
        val table = listOf(
            0 to "A Multiattack makes at least 1 attack, not 0",
            -1 to "A Multiattack makes at least 1 attack, not -1",
            Int.MIN_VALUE to "A Multiattack makes at least 1 attack, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (count, _) ->
            assertFailsWith<IllegalArgumentException> { aStatBlock(multiattack = count) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no hit points and no attack the hit points are reported`() {
        // Given
        val expected = "A monster has at least 1 Hit Point, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aStatBlock(hp = 0, multiattack = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action without a name cannot be built`() {
        // Given
        val table = listOf("", " ", "\n\t")
        val expected = table.map { "An action has a name" }

        // When
        val actual = table.map { name ->
            assertFailsWith<IllegalArgumentException> {
                action(name, 2, printed("1d4", null, DamageType.Bludgeoning))
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
