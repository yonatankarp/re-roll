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
    fun `a weapon without finesse is thrown with strength however nimble its thrower`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Slashing,
            critical = "5:d6,d6", hit = "3:d6", range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.handaxe.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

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
    fun `a finesse weapon is thrown with strength by a thrower as strong as nimble`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "7:d4,d4", hit = "3:d4", range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.dagger.thrown(evenRanger, proficient = true)?.readBy(evenRanger)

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
    fun `a weak throwers penalty comes off the damage`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "4:d6,d6", hit = "2:d6", range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.spear.thrown(frailWizard, proficient = true)?.readBy(frailWizard)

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
    fun `a nimble thrower without proficiency still throws a finesse weapon with dexterity`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", proficient = false, range = 60, normalRange = 20,
        )

        // When
        val actual = SrdEquipment.dagger.thrown(nimbleRogue, proficient = false)?.readBy(nimbleRogue)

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
    fun `a thrown weapon whose long range is its normal range has no disadvantage`() {
        // Given
        val knife = aThrowingKnife(60, 60)
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", range = 60,
        )

        // When
        val actual = knife.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon can be thrown as little as 5 feet`() {
        // Given
        val knife = aThrowingKnife(5, 5)
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "8:d4,d4", hit = "4:d4")

        // When
        val actual = knife.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown weapon has disadvantage past a normal range of 5 feet`() {
        // Given
        val knife = aThrowingKnife(5, 20)
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d4,d4", hit = "4:d4", range = 20, normalRange = 5,
        )

        // When
        val actual = knife.thrown(nimbleRogue, proficient = true)?.readBy(nimbleRogue)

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
