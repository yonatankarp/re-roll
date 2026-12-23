package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MonsterRefusalTest {
    private fun aStatBlock(hp: Int = 7, multiattack: Int = 1) =
        Monster(
            12, hp, abilityScores(), 2, multiattack, emptyList(), null, initiative = 0, speed = 30,
            damageResponse = DamageResponse.None, advantageDamage = null,
            bonusTactics = emptySet(),
            creatureType = CreatureType.Humanoid,
        )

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
        val expected = "An action has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            action("", 2, 5, printed("1d4", null, DamageType.Bludgeoning))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action named only by a space is built and keeps its name`() {
        // Given
        val expected = " "

        // When
        val actual = action(" ", 2, 5, printed("1d4", null, DamageType.Bludgeoning)).name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action throwing no projectile cannot be built, even as a spell`() {
        // Given
        val attack = Attack(7, listOf(printed("2d6", null, DamageType.Fire)), Attack.Range(120, normal = null))
        val table = listOf(
            0 to "An attack throws at least one projectile, not 0",
            -1 to "An attack throws at least one projectile, not -1",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (count, _) ->
            assertFailsWith<IllegalArgumentException> {
                Monster.Action("Scorching Ray", attack, spell = true, projectiles = count)
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a spell attack throws several projectiles`() {
        // Given
        val attack = Attack(7, listOf(printed("2d6", null, DamageType.Fire)), Attack.Range(120, normal = null))
        val expected = listOf("Only a spell attack throws several projectiles", null)

        // When
        val actual = listOf(
            runCatching { Monster.Action("Ray", attack, spell = false, projectiles = 3) }.exceptionOrNull()?.message,
            runCatching { Monster.Action("Ray", attack, spell = true, projectiles = 3) }.exceptionOrNull()?.message,
        )

        // Then
        assertEquals(expected, actual)
    }
}
