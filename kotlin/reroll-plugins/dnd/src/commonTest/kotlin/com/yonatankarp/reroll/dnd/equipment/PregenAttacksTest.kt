package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

// The four pregens attack with what their classes train them in: in both hands unless a shield is held.
private val fighter = abilityScores(strength = 17, dexterity = 13)
private val rogue = abilityScores(strength = 8, dexterity = 17)
private val cleric = abilityScores(strength = 13, dexterity = 10)
private val wizard = abilityScores(strength = 8, dexterity = 14)

class PregenAttacksTest {
    @Test
    fun `the fighter behind a shield swings the longsword in one hand`() {
        // Given
        val longsword = SrdEquipment.longsword
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8")

        // When
        val actual = longsword.attack(fighter, SrdTraining.fighterWeapons.covers(longsword), twoHanded = false)
            .readBy(fighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter without a shield swings the longsword in both hands for a d10`() {
        // Given
        val longsword = SrdEquipment.longsword
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "6:d10,d10", hit = "4:d10")

        // When
        val actual = longsword.attack(fighter, SrdTraining.fighterWeapons.covers(longsword), twoHanded = true)
            .readBy(fighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter fires the shortbow the same with a shield and without`() {
        // Given
        val attack = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "6:d6,d6", hit = "4:d6", range = 320, normalRange = 80,
        )
        val shortbow = SrdEquipment.shortbow
        val expected = listOf(attack, attack)

        // When
        val actual = listOf(true, false).map { shield ->
            shortbow.attack(fighter, SrdTraining.fighterWeapons.covers(shortbow), twoHanded = !shield).readBy(fighter)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue swings the shortsword with dexterity`() {
        // Given
        val shortsword = SrdEquipment.shortsword
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "8:d6,d6", hit = "6:d6")

        // When
        val actual = shortsword.attack(rogue, SrdTraining.rogueWeapons.covers(shortsword), twoHanded = true)
            .readBy(rogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue fires the shortbow`() {
        // Given
        val shortbow = SrdEquipment.shortbow
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "8:d6,d6", hit = "6:d6", range = 320, normalRange = 80,
        )

        // When
        val actual = shortbow.attack(rogue, SrdTraining.rogueWeapons.covers(shortbow), twoHanded = true).readBy(rogue)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric swings the mace the same with a shield and without`() {
        // Given
        val attack = AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "6:d6,d6", hit = "4:d6")
        val mace = SrdEquipment.mace
        val expected = listOf(attack, attack)

        // When
        val actual = listOf(true, false).map { shield ->
            mace.attack(cleric, SrdTraining.clericWeapons.covers(mace), twoHanded = !shield).readBy(cleric)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric fires the shortbow the same with a shield and without`() {
        // Given
        val attack = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "5:d6,d6", hit = "3:d6", range = 320, normalRange = 80,
        )
        val shortbow = SrdEquipment.shortbow
        val expected = listOf(attack, attack)

        // When
        val actual = listOf(true, false).map { shield ->
            shortbow.attack(cleric, SrdTraining.clericWeapons.covers(shortbow), twoHanded = !shield).readBy(cleric)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard swings the dagger with dexterity`() {
        // Given
        val dagger = SrdEquipment.dagger
        val expected = AttackRead(Ability.Dexterity, DamageType.Piercing, critical = "7:d4,d4", hit = "3:d4")

        // When
        val actual = dagger.attack(wizard, SrdTraining.wizardWeapons.covers(dagger), twoHanded = true).readBy(wizard)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard throws the dagger with dexterity`() {
        // Given
        val dagger = SrdEquipment.dagger
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "7:d4,d4", hit = "3:d4", range = 60, normalRange = 20,
        )

        // When
        val actual = dagger.thrown(wizard, SrdTraining.wizardWeapons.covers(dagger))?.readBy(wizard)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard fires the shortbow`() {
        // Given
        val shortbow = SrdEquipment.shortbow
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing,
            critical = "7:d6,d6", hit = "5:d6", range = 320, normalRange = 80,
        )

        // When
        val actual = shortbow.attack(wizard, SrdTraining.wizardWeapons.covers(shortbow), twoHanded = true)
            .readBy(wizard)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen strikes unarmed with strength`() {
        // Given
        val table = listOf(
            fighter to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "4:", hit = "4:"),
            rogue to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "0:", hit = "0:"),
            cleric to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "2:", hit = "2:"),
            wizard to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "0:", hit = "0:"),
        )
        val expected = table.map { (_, attack) -> attack }

        // When
        val actual = table.map { (pregen, _) -> Weapon.unarmedStrike(pregen).readBy(pregen) }

        // Then
        assertEquals(expected, actual)
    }
}
