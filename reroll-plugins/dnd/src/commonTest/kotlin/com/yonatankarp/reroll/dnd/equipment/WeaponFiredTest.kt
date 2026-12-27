package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class WeaponFiredTest {
    @Test
    fun `a bow is fired with dexterity however strong its archer`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "14:d8,d8", hit = "6:d8", range = 600, normalRange = 150,
        )

        // When
        val actual = SrdEquipment.longbow.attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow reaches its long range with disadvantage past its normal range`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", range = 320, normalRange = 80,
        )

        // When
        val actual = SrdEquipment.shortbow.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow fired without proficiency is the same attack marked as such`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", proficient = false, range = 320, normalRange = 80,
        )

        // When
        val actual = SrdEquipment.shortbow.attack(nimbleRogue, proficient = false, twoHanded = false)
            .readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blowgun deals 1 and its archers dexterity modifier with no die rolled`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "4:", hit = "4:", range = 100, normalRange = 25,
        )

        // When
        val actual = SrdEquipment.blowgun.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weak archers penalty comes off the 1 a blowgun deals`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "0:", hit = "0:", range = 100, normalRange = 25,
        )

        // When
        val actual = SrdEquipment.blowgun.attack(frailWizard, proficient = true, twoHanded = false).readBy(frailWizard)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow whose long range is its normal range has no disadvantage`() {
        // Given
        val bow = aBow(80, 80)
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", range = 80,
        )

        // When
        val actual = bow.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow can reach as little as 5 feet`() {
        // Given
        val bow = aBow(5, 5)
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "8:d6,d6", hit = "6:d6")

        // When
        val actual = bow.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow has disadvantage past a normal range of 5 feet`() {
        // Given
        val bow = aBow(5, 20)
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", range = 20, normalRange = 5,
        )

        // When
        val actual = bow.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }
}
