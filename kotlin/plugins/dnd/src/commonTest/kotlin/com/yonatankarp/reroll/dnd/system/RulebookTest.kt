package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun findingsOf(vararg pregens: Pregen): List<Rulebook.Finding> =
    when (val result = Rulebook.of(pregens.toList(), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = emptyMap())) {
        is Rulebook.Result.Built -> emptyList()
        is Rulebook.Result.Refused -> result.findings
    }

/** The fighter's build under the rogue's id, as content that gives one id twice would. */
private val ANOTHER_ROGUE = pregen("rogue", "Another Rogue", SRD_FIGHTER.build)

class RulebookTest {
    @Test
    fun `a rulebook keeps its pregens in the order given`() {
        // Given
        val expected = listOf(SRD_WIZARD, SRD_ROGUE, SRD_CLERIC)

        // When
        val actual = rulebookOf(SRD_WIZARD, SRD_ROGUE, SRD_CLERIC).pregens

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rulebook keeps its own copy of the pregens`() {
        // Given
        val given = mutableListOf(SRD_FIGHTER)
        val rulebook = when (val result = Rulebook.of(given, SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = emptyMap())) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = listOf(SRD_FIGHTER)

        // When
        given += SRD_ROGUE
        val actual = rulebook.pregens

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no pregen is refused`() {
        // Given
        val expected = listOf(Rulebook.Finding.NoPregen)

        // When
        val actual = findingsOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two pregens under one id are refused once for that id`() {
        // Given
        val expected = listOf(Rulebook.Finding.PregenTwice(pregenId("rogue")))

        // When
        val actual = findingsOf(SRD_ROGUE, SRD_FIGHTER, ANOTHER_ROGUE, SRD_ROGUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each id given twice is refused, in the order first given`() {
        // Given
        val anotherFighter = pregen("fighter", "Another Fighter", SRD_ROGUE.build)
        val expected =
            listOf(Rulebook.Finding.PregenTwice(pregenId("fighter")), Rulebook.Finding.PregenTwice(pregenId("rogue")))

        // When
        val actual = findingsOf(SRD_FIGHTER, SRD_ROGUE, anotherFighter, ANOTHER_ROGUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pregens all under their own ids make a rulebook`() {
        // Given
        val expected = emptyList<Rulebook.Finding>()

        // When
        val actual = findingsOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rulebook knows an item of armour by its id`() {
        // Given
        val expected = SrdEquipment.scaleMail

        // When
        val actual = SRD_RULEBOOK.armor(srdItem("scale-mail"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is no armour is none to the rulebook`() {
        // Given
        val shield = srdItem("shield")

        // When
        val actual = SRD_RULEBOOK.armor(shield)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a rulebook keeps its own copy of the armour`() {
        // Given
        val given = mutableMapOf(srdItem("leather-armor") to SrdEquipment.leatherArmor)
        val rulebook = when (val result = Rulebook.of(listOf(SRD_FIGHTER), given, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, items = emptyMap())) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = SrdEquipment.leatherArmor

        // When
        given.clear()
        val actual = rulebook.armor(srdItem("leather-armor"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour, weapons and shields are gear, anything else is not`() {
        // Given
        val items = listOf("scale-mail", "longsword", "shield", "potion-of-healing").map(::srdItem)
        val expected = listOf(true, true, true, false)

        // When
        val actual = items.map(SRD_RULEBOOK::isGear)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rulebook looks up a weapon by its item`() {
        // Given
        val expected = SrdEquipment.longsword

        // When
        val actual = SRD_RULEBOOK.weapon(srdItem("longsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is no weapon is no weapon of the rulebook's`() {
        // Given
        val shield = srdItem("shield")

        // When
        val actual = SRD_RULEBOOK.weapon(shield)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a rulebook looks up a shield by its item`() {
        // Given
        val expected = SrdEquipment.shield

        // When
        val actual = SRD_RULEBOOK.shield(srdItem("shield"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that is no shield is no shield of the rulebook's`() {
        // Given
        val longsword = srdItem("longsword")

        // When
        val actual = SRD_RULEBOOK.shield(longsword)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a rulebook keeps its own copy of the weapons and shields`() {
        // Given
        val weapons = mutableMapOf(srdItem("mace") to SrdEquipment.mace)
        val shields = mutableMapOf(srdItem("shield") to SrdEquipment.shield)
        val built = Rulebook.of(listOf(SRD_FIGHTER), SRD_ARMOUR, weapons, shields, SRD_MONSTERS, items = emptyMap())
        val rulebook = when (val result = built) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = SrdEquipment.mace to SrdEquipment.shield

        // When
        weapons.clear()
        shields.clear()
        val actual = rulebook.weapon(srdItem("mace")) to rulebook.shield(srdItem("shield"))

        // Then
        assertEquals(expected, actual)
    }
}
