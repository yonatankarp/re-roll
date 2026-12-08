package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WeaponTest {
    @Test
    fun `a weapon has a range exactly when it is fired or thrown`() {
        // Given
        val dice = Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing)
        val range = Weapon.Range(80, 320)
        val refusal = "A weapon has a range exactly when it fires ammunition or is thrown"
        val table = listOf(
            Triple(setOf(Weapon.Property.Ammunition), null, refusal),
            Triple(setOf(Weapon.Property.Thrown), null, refusal),
            Triple(setOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown), null, refusal),
            Triple(emptySet(), range, refusal),
            Triple(setOf(Weapon.Property.Reach, Weapon.Property.Versatile), range, refusal),
        )
        val expected = table.map { (_, _, message) -> message }

        // When
        val actual = table.map { (properties, given, _) ->
            assertFailsWith<IllegalArgumentException> {
                Weapon(Weapon.Category.Simple, dice, properties, given, null)
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a range shorter than five feet or a long range under the normal cannot be built`() {
        // Given
        val table = listOf(
            (0 to 60) to "A weapon reaches at least 5 feet, not 0",
            (4 to 60) to "A weapon reaches at least 5 feet, not 4",
            (-1 to 60) to "A weapon reaches at least 5 feet, not -1",
            (Int.MIN_VALUE to 60) to "A weapon reaches at least 5 feet, not -2147483648",
            (20 to 19) to "A weapon's long range is at least its normal range, not 19 under 20",
            (20 to 0) to "A weapon's long range is at least its normal range, not 0 under 20",
            (20 to Int.MIN_VALUE) to "A weapon's long range is at least its normal range, not -2147483648 under 20",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (feet, _) ->
            assertFailsWith<IllegalArgumentException> { Weapon.Range(feet.first, feet.second) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `flat damage below one cannot be built`() {
        // Given
        val table = listOf(
            0 to "Flat damage is at least 1, not 0",
            -1 to "Flat damage is at least 1, not -1",
            Int.MIN_VALUE to "Flat damage is at least 1, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (points, _) ->
            assertFailsWith<IllegalArgumentException> { Weapon.BaseDamage.Flat(points, DamageType.Piercing) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the weapon keeps the properties it was given`() {
        // Given: a dagger's properties, changed after it is made
        val properties = mutableSetOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown)
        val dagger = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
            properties,
            Weapon.Range(20, 60),
            Weapon.Mastery.Nick,
        )
        properties.clear()
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", range = 60, normalRange = 20,
        )

        // When
        val actual = dagger.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }
}
