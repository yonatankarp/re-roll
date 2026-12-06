package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private val CARRY_ON = Option.Id("done")

private fun equip(item: ContentId) = Option.Id("equip:$item")

/** What the policy answers when [pregen] has just found [items]. */
private fun chosenAfterFinding(pregen: Pregen, vararg items: ContentId): Option.Id {
    val found = items.toList()
    val run = aRunAsHavingFound(pregen, found, THE_RULES_WITH_MORE_GEAR)
    return THE_RULES_WITH_MORE_GEAR.decidePolicy(run.foundStep(found, rules = THE_RULES_WITH_MORE_GEAR), run, noDice())
}

class GearPolicyTest {
    @Test
    fun `armour that raises the Armor Class is put on`() {
        // Given
        val expected = equip(SrdItems.plateArmor)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.plateArmor)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `light armour that raises the rogue's Armor Class is put on`() {
        // Given
        val expected = equip(SrdItems.studdedLeatherArmor)

        // When
        val actual = chosenAfterFinding(SRD_ROGUE, SrdItems.studdedLeatherArmor)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour that lowers the Armor Class is left in the pack`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual = chosenAfterFinding(SRD_CLERIC, SrdItems.leatherArmor)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that hits harder than the best at hand is put on`() {
        // Given
        val expected = equip(SrdItems.longsword)

        // When
        val actual = chosenAfterFinding(SRD_CLERIC, SrdItems.longsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon no better than the best at hand is left in the pack`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual = chosenAfterFinding(SRD_WIZARD, SrdItems.shortsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `none of several weapons better than the shortbow at hand is put on`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual = chosenAfterFinding(SRD_WIZARD, SrdItems.longsword, SrdItems.mace, SrdItems.shortsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a better ranged weapon is put on`() {
        // Given
        val expected = equip(SrdItems.lightCrossbow)

        // When
        val actual = chosenAfterFinding(SRD_WIZARD, SrdItems.lightCrossbow)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the better weapon is found first among the lesser ones`() {
        // Given
        val expected = equip(SrdItems.greatsword)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.greatsword, SrdItems.dagger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the better weapon is found between the lesser ones`() {
        // Given
        val expected = equip(SrdItems.greatsword)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.dagger, SrdItems.greatsword, SrdItems.mace)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the better weapon is found after the lesser ones`() {
        // Given
        val expected = equip(SrdItems.greatsword)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.dagger, SrdItems.mace, SrdItems.greatsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a better weapon and better armour the weapon offered first is put on`() {
        // Given
        val expected = equip(SrdItems.greatsword)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.greatsword, SrdItems.plateArmor)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of better armour and a better weapon the armour offered first is put on`() {
        // Given
        val expected = equip(SrdItems.plateArmor)

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.plateArmor, SrdItems.greatsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue puts on studded leather offered before a greatsword`() {
        // Given
        val expected = equip(SrdItems.studdedLeatherArmor)

        // When
        val actual = chosenAfterFinding(SRD_ROGUE, SrdItems.studdedLeatherArmor, SrdItems.greatsword)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scale mail, a longsword, a shield and a potion are no better than the fighter's own gear`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual =
            with(SrdItems) { chosenAfterFinding(SRD_FIGHTER, scaleMail, longsword, shield, potionOfHealing) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leather armour and a dagger are no better than the fighter's own gear`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual = chosenAfterFinding(SRD_FIGHTER, SrdItems.leatherArmor, SrdItems.dagger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger is no better than the rogue's shortsword`() {
        // Given
        val expected = CARRY_ON

        // When
        val actual = chosenAfterFinding(SRD_ROGUE, SrdItems.dagger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two dice that average more beat one larger die that averages less`() {
        // Given
        val rules = THE_RULES_WITH_MORE_GEAR
        val run = aRunAs(SRD_FIGHTER, rules).withFound(
            listOf(SrdItems.greataxe, SrdItems.greatsword),
            stowed = listOf(SrdItems.greatsword),
        )
        val expected = equip(SrdItems.greatsword)

        // When
        val actual = rules.decidePolicy(run.foundStep(listOf(SrdItems.greatsword), rules = rules), run, noDice())

        // Then
        assertEquals(expected, actual)
    }
}
