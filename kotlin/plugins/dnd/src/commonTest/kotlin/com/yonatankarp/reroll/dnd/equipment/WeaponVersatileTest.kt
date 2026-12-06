package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class WeaponVersatileTest {
    @Test
    fun `a longsword in both hands rolls a d10 for its d8`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "6:d10,d10", hit = "4:d10")

        // When
        val actual = SrdEquipment.longsword.attack(strongFighter, proficient = true, twoHanded = true)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a quarterstaff in one hand rolls its own d6`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d6,d6", hit = "6:d6")

        // When
        val actual = SrdEquipment.quarterstaff.attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon of several dice rolls its own dice in one hand`() {
        // Given
        val twoDice = aWeapon("2d6", Weapon.Property.Versatile)
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "15:d6,d6,d6,d6", hit = "12:d6,d6")

        // When
        val actual = twoDice.attack(strongFighter, proficient = true, twoHanded = false).readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile weapon in both hands rolls each of its dice one size larger`() {
        // Given: a weapon of each die, and of two and three dice. The d12 has no larger die, nor the d20 and the d100.
        val table = listOf(
            "1d4" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d6,d6", hit = "6:d6"),
            "1d6" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8"),
            "1d8" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "6:d10,d10", hit = "4:d10"),
            "1d10" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d12,d12", hit = "12:d12"),
            "1d12" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d12,d12", hit = "12:d12"),
            "1d20" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d20,d20", hit = "4:d20"),
            "1d100" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "176:d100,d100", hit = "84:d100"),
            "2d6" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "23:d8,d8,d8,d8", hit = "14:d8,d8"),
            "3d10" to AttackRead(
                Ability.Strength, DamageType.Slashing,
                critical = "21:d12,d12,d12,d12,d12,d12", hit = "27:d12,d12,d12",
            ),
        )
        val expected = table.map { (_, attack) -> attack }

        // When
        val actual = table.map { (dice, _) ->
            aWeapon(dice, Weapon.Property.Versatile)
                .attack(strongFighter, proficient = true, twoHanded = true).readBy(strongFighter)
        }

        // Then
        assertEquals(expected, actual)
    }
}
