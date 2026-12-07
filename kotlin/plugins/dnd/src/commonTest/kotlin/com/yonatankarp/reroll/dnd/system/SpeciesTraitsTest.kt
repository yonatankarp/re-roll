package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

// What a companion's species and the lineage it picked give it as it sets out: how far it sees in the dark, how fast it
// walks, the Hit Points it has and the damage it resists.
class SpeciesTraitsTest {
    private val rulebook = THE_RULEBOOK_WITH_EVERY_SPECIES

    private fun madeOn(seed: String) = theAllyMadeOn(seed, THE_RULES_WITH_EVERY_SPECIES)

    @Test
    fun `a drow elf sees 120 feet in the dark, its lineage's, beyond the 60 of an elf`() {
        // Given
        val drow = madeOn("comp-40")
        val expected = 120

        // When
        val actual = drow.senses(rulebook).darkvision

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an orc sees 120 feet in the dark`() {
        // Given
        val orc = madeOn("comp-36")
        val expected = 120

        // When
        val actual = orc.senses(rulebook).darkvision

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wood elf walks 35 feet in its chain mail, its lineage's 5 more than an elf`() {
        // Given
        val woodElf = madeOn("comp-21")
        val expected = 35

        // When
        val actual = woodElf.walkingSpeed(rulebook)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dwarf wizard sets out with a hit point more than its die and Constitution give`() {
        // Given
        val expected = 9

        // When
        val actual = madeOn("comp-28").hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dwarf takes half of Poison damage`() {
        // Given
        val dwarf = madeOn("comp-28")
        val expected = DamageTaken.Hurt(3)

        // When
        val actual = dwarf.damageResponse(rulebook).taken(7, DamageType.Poison)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a red dragonborn takes half of Fire damage, its ancestry's`() {
        // Given
        val redDragonborn = madeOn("comp-12")
        val expected = DamageTaken.Hurt(3)

        // When
        val actual = redDragonborn.damageResponse(rulebook).taken(7, DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an infernal tiefling takes half of Fire damage, its legacy's`() {
        // Given
        val infernal = madeOn("comp-53")
        val expected = DamageTaken.Hurt(3)

        // When
        val actual = infernal.damageResponse(rulebook).taken(7, DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an orc resists no damage`() {
        // Given
        val orc = madeOn("comp-36")
        val expected = DamageTaken.Hurt(7)

        // When
        val actual = orc.damageResponse(rulebook).taken(7, DamageType.Poison)

        // Then
        assertEquals(expected, actual)
    }
}
