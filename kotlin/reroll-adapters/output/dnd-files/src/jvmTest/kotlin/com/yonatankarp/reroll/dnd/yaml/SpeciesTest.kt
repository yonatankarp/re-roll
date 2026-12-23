package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.DRAGONBORN
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.INFERNAL_LEGACY
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_SPECIES
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped species is read as the rules are tested with it: its speed, its creature type, what its traits do and what
// it asks.
class SpeciesTest {
    @Test
    fun `each species walks at the speed the rules are tested with`() {
        // Given
        val expected = EVERY_SRD_SPECIES.map { it.id.toString() to it.speed }

        // When
        val actual = EVERY_SRD_SPECIES.map { it.id.toString() }.map { it to shipped<SpeciesEntry>(it).speed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each species' traits do what the rules are tested with`() {
        // Given
        val expected = EVERY_SRD_SPECIES.map(::traitPassives)

        // When
        val actual = EVERY_SRD_SPECIES.map { shippedTraitPassives(it.id.toString()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each species asks what the rules are tested with in the same order`() {
        // Given
        val expected = EVERY_SRD_SPECIES.map { species -> species.choices.map(::seen) }

        // When
        val actual = EVERY_SRD_SPECIES.map { species -> shipped<SpeciesEntry>(species.id.toString()).questions.map(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each lineage the elf dragonborn and tiefling choose among does what the rules are tested with`() {
        // Given
        val lineages = listOf(ELF, DRAGONBORN, TIEFLING).flatMap { it.choices }
            .flatMap { choice -> if (choice is OriginChoice.Lineage) choice.lineages else emptyList() }
        val expected = lineages.map { playedWithoutSpells(it.passives) }

        // When
        val actual = lineages.map { shippedPassives(it.id.toString()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the infernal legacy gives the spell the rules are tested with from the first level`() {
        // Given
        val expected = seen(INFERNAL_LEGACY.passives.first())

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/tiefling-infernal-legacy").spells.getValue(Level.of(1)).map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species' creature type and size are kept and not told`() {
        // Given
        val expected = Triple("small", CreatureType.Humanoid, emptyList<NotPlayedYet>())

        // When
        val read = shipped<SpeciesEntry>("srd52:species/gnome")
        val actual = Triple(read.size, read.creatureType, read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiny species keeps its size and is told by it, as the rules play every size as medium`() {
        // Given
        val expected = "tiny" to listOf(NotPlayedYet("size", "tiny"))

        // When
        val read = readOf<SpeciesEntry>("species/s.yaml", "a:species/x", "{ id: 'a:species/x', name: X, text: T, size: tiny, speed: 25 }")
        val actual = read.size to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each species is of the creature type the rules are tested with`() {
        // Given
        val expected = EVERY_SRD_SPECIES.map { it.id.toString() to it.creatureType }

        // When
        val actual = EVERY_SRD_SPECIES.map { it.id.toString() }.map { it to shipped<SpeciesEntry>(it).creatureType }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species is of the creature type it writes in any case and humanoid where it writes none`() {
        // Given
        val expected = listOf(CreatureType.Construct, CreatureType.Humanoid)

        // When
        val actual = listOf("creatureType: Construct, ", "").map { type ->
            readOf<SpeciesEntry>("species/s.yaml", "a:species/x", "{ id: 'a:species/x', name: X, text: T, size: medium, ${type}speed: 30 }").creatureType
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species names its traits and the options it offers`() {
        // Given
        val expected = listOf("srd52:feature/elf-traits", "srd52:feature/elf-drow-lineage", "srd52:feature/elf-high-elf-lineage", "srd52:feature/elf-wood-elf-lineage")

        // When
        val actual = shipped<SpeciesEntry>("srd52:species/elf").references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species with no size or one of no size the content knows is refused`() {
        // Given
        val expected = listOf(1, 1)

        // When
        val actual = listOf("", "size: huge, ").map { size ->
            toldOf("species/s.yaml", "{ id: 'a:species/x', name: X, text: T, ${size}speed: 25 }").count { it.startsWith("0.size: ") }
        }

        // Then
        assertEquals(expected, actual)
    }
}
