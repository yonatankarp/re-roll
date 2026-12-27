package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// The core books' entries the SRD's copy of each comes from.
class SrdOriginalsTest {
    private val owners = srdOwners(
        classes = listOf(
            Granting("srd52:class/barbarian", levels = listOf(listOf("srd52:feature/rage", "srd52:feature/extra-attack"), emptyList())),
            Granting("srd52:class/fighter", levels = listOf(listOf("srd52:feature/extra-attack"))),
        ),
        subclasses = listOf(
            Granting("srd52:subclass/berserker", "srd52:class/barbarian", listOf(listOf("srd52:feature/frenzy"))),
            Granting("srd52:subclass/loose"),
        ),
    )

    // A class's feature and subclass carry the class's name, a subclass's feature the class's and the subclass's; a
    // feature two classes grant carries both; a subclass with no class is passed over.
    @Test
    fun `each feature and subclass is owned by the classes and subclasses that grant it`() {
        // Given
        val expected = listOf(
            "srd52:feature/rage" to listOf("barbarian"),
            "srd52:feature/extra-attack" to listOf("barbarian", "fighter"),
            "srd52:subclass/berserker" to listOf("barbarian"),
            "srd52:feature/frenzy" to listOf("barbarian-berserker"),
        )

        // When
        val actual = owners.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an srd entry's originals are the core books' entries of its tail behind its owners' names`() {
        // Given
        val known = listOf(
            "phb:feature/barbarian-rage", "phb:feature/fighter-extra-attack", "phb:feature/barbarian-extra-attack",
            "monster-manual:monster/goblin", "phb:subclass/barbarian-berserker", "phb:feature/barbarian-berserker-frenzy", "dmg:item/rope",
        )
        val asked = listOf(
            "srd52:feature/rage", "srd52:feature/extra-attack", "srd52:monster/goblin", "srd52:subclass/berserker", "srd52:feature/frenzy",
            "srd52:item/rope", "phb:feature/barbarian-rage", "srd52:spell/none",
        )
        val expected = listOf(
            listOf("phb:feature/barbarian-rage"),
            listOf("phb:feature/barbarian-extra-attack", "phb:feature/fighter-extra-attack"),
            listOf("monster-manual:monster/goblin"),
            listOf("phb:subclass/barbarian-berserker"),
            listOf("phb:feature/barbarian-berserker-frenzy"),
            listOf("dmg:item/rope"),
            emptyList(),
            emptyList(),
        )

        // When
        val originals = srdOriginals(known, owners)
        val actual = asked.map(originals)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry two core books print has the originals of both in the order they are known`() {
        // Given
        val known = listOf("srd52:monster/wolf", "phb:monster/wolf", "monster-manual:monster/wolf", "phb:species/halfling")
        val expected = listOf(listOf("phb:monster/wolf", "monster-manual:monster/wolf"), listOf("phb:species/halfling"))

        // When
        val originals = srdOriginals(known, owners)
        val actual = listOf("srd52:monster/wolf", "srd52:species/halfling").map(originals)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature named for its class's subclass carries the class's name before its own`() {
        // Given
        val withSubclassFeature = srdOwners(
            classes = listOf(Granting("srd52:class/barbarian", levels = listOf(listOf("srd52:feature/barbarian-subclass")))),
            subclasses = emptyList(),
        )
        val known = listOf("phb:feature/barbarian-barbarian-subclass")
        val expected = listOf("phb:feature/barbarian-barbarian-subclass")

        // When
        val actual = srdOriginals(known, withSubclassFeature)("srd52:feature/barbarian-subclass")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's feature has no originals where no class is known to grant it`() {
        // Given
        val known = listOf("phb:feature/barbarian-rage", "xanathars-guide:monster/axe-beak")
        val expected = listOf(emptyList<String>(), emptyList())

        // When
        val originals = srdOriginals(known)
        val actual = listOf("srd52:feature/rage", "xanathars-guide:monster/axe-beak").map(originals)

        // Then
        assertEquals(expected, actual)
    }
}
