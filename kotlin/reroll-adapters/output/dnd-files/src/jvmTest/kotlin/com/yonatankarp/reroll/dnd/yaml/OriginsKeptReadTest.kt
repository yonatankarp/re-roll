package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feat's Ability Score Increase and what it requires, a species' creature type and a subclass's edition are kept to be
// read, and none is told, as none changes anything in play yet.
class OriginsKeptReadTest {
    private fun aFeat(keys: String) =
        readOf<FeatEntry>("feats/f.yaml", "a:feat/x", "{ id: 'a:feat/x', name: X, category: general, text: T, $keys }")

    private fun aSpecies(keys: String) =
        readOf<SpeciesEntry>("species/s.yaml", "a:species/x", "{ id: 'a:species/x', name: X, text: T, size: medium, speed: 30$keys }")

    private fun aSubclass(keys: String) = readOf<SubclassEntry>(
        "subclasses/s.yaml", "a:subclass/s",
        "{ id: 'a:subclass/s', name: S, class: 'srd52:class/barbarian', levels: [{ level: 3 }]$keys }",
    )

    // Where each refusal of the entry written as [item] in [file] is placed.
    private fun refusedAt(file: String, item: String) = toldOf(file, item).map { it.substringBefore(": ") }

    @Test
    fun `grappler keeps the abilities its increase may raise`() {
        // Given
        val expected = setOf(Ability.Strength, Ability.Dexterity)

        // When
        val actual = shipped<FeatEntry>("srd52:feat/grappler").abilityIncrease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a feat requires is kept in the order written and not told`() {
        // Given
        val expected = listOf("srd52:species/elf", "a:feat/y") to emptyList<NotPlayedYet>()

        // When
        val read = aFeat("requires: ['srd52:species/elf', 'a:feat/y']")
        val actual = read.requires.map(ContentId::toString) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a feat requires is not among the entries it names`() {
        // Given
        val expected = emptyList<ContentId>()

        // When
        val actual = aFeat("requires: ['a:feat/missing']").references

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat with none of them written keeps none`() {
        // Given
        val expected = emptySet<Ability>() to emptyList<ContentId>()

        // When
        val read = aFeat("grants: []")
        val actual = read.abilityIncrease to read.requires

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase of no ability an empty increase and an empty requirement are refused at their places`() {
        // Given
        val expected = listOf("0.abilityIncrease.0", "0.abilityIncrease", "0.requires")

        // When
        val actual = listOf("abilityIncrease: [luck]", "abilityIncrease: []", "requires: []").flatMap { refusedAt("feats/f.yaml", "{ id: 'a:feat/x', name: X, category: general, text: T, $it }") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species keeps the creature type it writes in any case`() {
        // Given
        val expected = Monster.CreatureType.Fey to emptyList<NotPlayedYet>()

        // When
        val read = aSpecies(", creatureType: fey")
        val actual = read.creatureType to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species that writes no creature type is humanoid`() {
        // Given
        val expected = Monster.CreatureType.Humanoid

        // When
        val actual = aSpecies("").creatureType

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species of no creature type the rules know is refused at its place`() {
        // Given
        val expected = listOf("0.creatureType")

        // When
        val actual = refusedAt("species/s.yaml", "{ id: 'a:species/x', name: X, text: T, size: medium, speed: 30, creatureType: spirit }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass printed for the 2014 rules is kept so and not told`() {
        // Given
        val expected = true to emptyList<NotPlayedYet>()

        // When
        val read = aSubclass(", edition: '2014'")
        val actual = read.edition2014 to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass with no edition written is of these rules`() {
        // Given
        val expected = false

        // When
        val actual = shipped<SubclassEntry>("srd52:subclass/champion").edition2014

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an edition other than 2014 is refused at its place`() {
        // Given
        val expected = listOf("0.edition")

        // When
        val actual = refusedAt(
            "subclasses/s.yaml",
            "{ id: 'a:subclass/s', name: S, class: 'srd52:class/barbarian', levels: [{ level: 3 }], edition: '2024' }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
