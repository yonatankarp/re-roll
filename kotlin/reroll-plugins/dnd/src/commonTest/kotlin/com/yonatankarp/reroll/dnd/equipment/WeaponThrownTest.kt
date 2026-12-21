package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class WeaponThrownTest {
    @Test
    fun `a javelin is thrown out to its long range with disadvantage past its normal range`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", range = 120, normalRange = 30,
        )

        // When
        val actual = SrdEquipment.javelin.thrown(strongFighter, proficient = true)?.readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finesse weapon is thrown with dexterity by a thrower more nimble than strong`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.dagger.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon is thrown in one hand with its own die`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "16:d8,d8", hit = "8:d8", range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.trident.thrown(strongFighter, proficient = true)?.readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon thrown without proficiency is the same attack marked as such`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", proficient = false, range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.dagger.thrown(strongFighter, proficient = false)?.readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every srd thrown weapon is thrown its own distance for its own damage`() {
        // Given: each thrown by a fighter with Strength 16 and Dexterity 12
        val table = listOf(
            "dagger" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "8:d4,d4", hit = "4:d4", range = 60, normalRange = 20,
            ),
            "dart" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "8:d4,d4", hit = "4:d4", range = 60, normalRange = 20,
            ),
            "handaxe" to AttackRead(
                Ability.Strength, DamageType.Slashing,
                critical = "8:d6,d6", hit = "6:d6", range = 60, normalRange = 20,
            ),
            "javelin" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "8:d6,d6", hit = "6:d6", range = 120, normalRange = 30,
            ),
            "light-hammer" to AttackRead(
                Ability.Strength, DamageType.Bludgeoning,
                critical = "8:d4,d4", hit = "4:d4", range = 60, normalRange = 20,
            ),
            "spear" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "8:d6,d6", hit = "6:d6", range = 60, normalRange = 20,
            ),
            "trident" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "16:d8,d8", hit = "8:d8", range = 60, normalRange = 20,
            ),
        )
        val expected = table.toMap<String, AttackRead?>()

        // When
        val actual = SrdEquipment.weapons.filterKeys { it in expected }
            .mapValues { (_, weapon) -> weapon.thrown(strongFighter, proficient = true)?.readBy(strongFighter) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that is not thrown cannot be thrown`() {
        // Given: every SRD weapon without the Thrown property
        val weapons = SrdEquipment.weapons.filterValues { Weapon.Property.Thrown !in it.properties }
        val expected = weapons.keys.associateWith<String, Weapon.Attack?> { null }

        // When
        val actual = weapons.mapValues { (_, weapon) -> weapon.thrown(strongFighter, proficient = true) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon swung in the hand reaches 5 feet whatever its range`() {
        // Given
        val knife = aThrowingKnife(5, 20)
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "8:d4,d4", hit = "4:d4")

        // When
        val actual = knife.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }
}
