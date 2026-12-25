package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import kotlin.test.Test
import kotlin.test.assertEquals

// What a level's choice offers from the whole of the class's lists: spells the rules don't cast yet among the rest, and
// a melee choice's weapons.
class StoryOffersTest {
    private val storyteller = characterClass("test:class/storyteller", spellList = listOf(THAUMATURGY, MAGE_HAND, RAY_OF_FROST))

    private val weapons = mapOf(
        srdItem("dagger") to SrdEquipment.dagger,
        srdItem("light-crossbow") to SrdEquipment.lightCrossbow,
        srdItem("handaxe") to SrdEquipment.handaxe,
    )

    @Test
    fun `a cantrip choice offers those that act first, cast by the rules or not, then those that only tell`() {
        // Given
        val build = buildOf(levels = listOf(level(storyteller))).built()
        val expected = listOf(THAUMATURGY, RAY_OF_FROST, MAGE_HAND).map(Pick::LearnedSpell)

        // When
        val actual = build.offered(CharacterClass.Choice.Cantrips(1), storyteller, Level.of(1), emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip learned for the story is not offered again`() {
        // Given
        val build = buildOf(levels = listOf(level(storyteller, spells(MAGE_HAND)))).built()
        val expected = listOf(THAUMATURGY, RAY_OF_FROST).map(Pick::LearnedSpell)

        // When
        val actual = build.offered(CharacterClass.Choice.Cantrips(1), storyteller, Level.of(1), emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell learned for the story is never among those the character casts`() {
        // Given
        val build = buildOf(levels = listOf(level(storyteller, spells(THAUMATURGY, RAY_OF_FROST)))).built()
        val expected = listOf(RAY_OF_FROST)

        // When
        val actual = build.spells

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of melee masteries leaves out the weapons that fire ammunition`() {
        // Given
        val build = buildOf(levels = listOf(level(storyteller))).built()
        val expected = listOf(srdItem("dagger"), srdItem("handaxe")).map(Pick::Mastery)

        // When
        val actual = build.offered(CharacterClass.Choice.WeaponMastery(1, melee = true), storyteller, Level.of(1), weapons)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of any masteries offers the weapons that fire ammunition too`() {
        // Given
        val build = buildOf(levels = listOf(level(storyteller))).built()
        val expected = listOf(srdItem("dagger"), srdItem("light-crossbow"), srdItem("handaxe")).map(Pick::Mastery)

        // When
        val actual = build.offered(CharacterClass.Choice.WeaponMastery(1), storyteller, Level.of(1), weapons)

        // Then
        assertEquals(expected, actual)
    }
}
