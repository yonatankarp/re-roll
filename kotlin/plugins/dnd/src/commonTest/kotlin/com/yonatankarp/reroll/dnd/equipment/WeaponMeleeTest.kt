package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class WeaponMeleeTest {
    @Test
    fun `a longsword is swung with strength at a creature within 5 feet`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8")

        // When
        val actual = SrdEquipment.longsword.attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon without finesse is swung with strength however nimble its wielder`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "13:d8,d8", hit = "5:d8")

        // When
        val actual = SrdEquipment.longsword.attack(nimbleRogue, proficient = true, twoHanded = false)
            .readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finesse weapon is swung with dexterity by a wielder more nimble than strong`() {
        // Given
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8")

        // When
        val actual = SrdEquipment.rapier.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finesse weapon is swung with strength by a wielder more strong than nimble`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8")

        // When
        val actual = SrdEquipment.rapier.attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finesse weapon is swung with strength by a wielder as strong as nimble`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Piercing, critical = "15:d8,d8", hit = "7:d8")

        // When
        val actual = SrdEquipment.rapier.attack(evenRanger, proficient = true, twoHanded = false).readBy(evenRanger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weak wielders penalty comes off the damage`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "4:d6,d6", hit = "2:d6")

        // When
        val actual = SrdEquipment.mace.attack(frailWizard, proficient = true, twoHanded = false).readBy(frailWizard)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a glaive in both hands reaches 10 feet`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Slashing,
            critical = "6:d10,d10", hit = "4:d10", range = 10,
        )

        // When
        val actual = SrdEquipment.glaive.attack(strongFighter, proficient = true, twoHanded = true)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whip reaches 10 feet and is swung with dexterity by the nimble`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Slashing,
            critical = "8:d4,d4", hit = "4:d4", range = 10,
        )

        // When
        val actual = SrdEquipment.whip.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack made without proficiency is the same attack marked as such`() {
        // Given
        val expected = AttackRead(
            Ability.Strength, DamageType.Slashing,
            critical = "16:d8,d8", hit = "8:d8", proficient = false,
        )

        // When
        val actual = SrdEquipment.longsword.attack(strongFighter, proficient = false, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that is not versatile rolls the same die in both hands`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d6,d6", hit = "6:d6")

        // When
        val actual = SrdEquipment.mace.attack(strongFighter, proficient = true, twoHanded = true).readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }
}
