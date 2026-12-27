package com.yonatankarp.reroll.yaml.library

import kotlin.test.Test
import kotlin.test.assertEquals

// A heading names an entity by its words: as printed, without its labels, then by looser keys, in its own edition.
class MatcherTest {
    private val index = EntityIndex(HANDBOOK)

    @Test
    fun `a heading is tried as printed before its labels are stripped`() {
        // Given
        val headings = listOf("Acid (25 GP)", "Level 3: Rage", "Feature: Moss Haven")
        val expected = listOf(listOf("acid-25-gp", "acid"), listOf("level-3-rage", "rage"), listOf("feature-moss-haven", "moss-haven"))

        // When
        val actual = headings.map { Variants.of(it).named }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wrapper label and a plural give looser keys`() {
        // Given
        val expected = listOf(listOf("goliath-trait", "goliath"), listOf("high-elf"), listOf("glimmerfly"))

        // When
        val actual = listOf("Goliath Traits", "High Elves", "Glimmerflies").map { Variants.of(it).loose }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading as printed matches the entity of that whole name before a shorter one`() {
        // Given
        val expected = "mm:monster/ash-kin-stalker-type-1"

        // When
        val actual = index.match("Ash-kin Stalker (Type 1)", aScope("mm"))?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `wrapper labels prices and level labels are stripped and a plural matches its singular`() {
        // Given
        val headings = listOf(
            "Goliath Traits" to null, "Bard Spell List" to null, "Barbarian Class Features" to null,
            "Level 3: Rage" to null, "Acid (25 GP)" to null, "High Elves" to listOf("species"),
        )
        val expected = listOf("hb:species/goliath", "hb:class/bard", null, "hb:feature/barbarian-rage", "hb:item/acid", "hb:species/elf-high-elf-lineage")

        // When
        val actual = headings.map { (heading, kinds) -> index.match(heading, aScope("hb", kinds))?.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading matches within its own edition only`() {
        // Given
        val expected = listOf("old:spell/rage", "hb:feature/barbarian-rage")

        // When
        val actual = listOf(index.match("Rage", aScope("old", edition = OLD))?.id, index.match("Rage", aScope("other"))?.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loose keys reach another book only where a rule asks`() {
        // Given
        val expected = listOf(null, "hb:spell/gloom")

        // When
        val actual = listOf(index.match("Gloom Traits", aScope("other"))?.id, index.match("Gloom Traits", aScope("other", asked = true))?.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lore links by name in its own book or where a rule asks for its kind`() {
        // Given
        val expected = listOf("hb:deity/glimmer", null, "hb:deity/glimmer")

        // When
        val actual = listOf(
            index.match("Glimmer", aScope("hb"))?.id,
            index.match("Glimmer", aScope("other"))?.id,
            index.match("Glimmer", aScope("other", listOf("deity")))?.id,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a system's lore links only where a rule asks for its kind`() {
        // Given
        val expected = listOf(null, "hb:condition/dizzy")

        // When
        val actual = listOf(index.match("Dizzy", aScope("hb"))?.id, index.match("Dizzy [Condition]", aScope("hb", listOf("condition")))?.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's heading links only to its own book or its adventure kinds`() {
        // Given
        val expected = listOf(null, "mm:monster/glimmerwing")

        // When
        val actual = listOf("Treasure", "Glimmerwing").map { index.match(it, aScope("adv", adventure = listOf("monster")))?.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a leading the and every trailing group are stripped`() {
        // Given
        val expected = listOf(listOf("the-gilded-hand", "gilded-hand"), listOf("acid-25-gp-rare", "acid"))

        // When
        val actual = listOf("The Gilded Hand", "Acid (25 GP) [Rare]").map { Variants.of(it).named }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name of three letters or fewer is not matched by an id's last words`() {
        // Given
        val focus = EntityIndex(listOf(anEntity("hb:feature/monk-ki", "Monks Focus")))
        val expected = null

        // When
        val actual = focus.match("Ki", aScope("hb", listOf("feature")))?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id's last words match only when one entity of the book ends with them`() {
        // Given
        val breathers = EntityIndex(listOf(anEntity("hb:feature/fighter-second-wind", "Breather A"), anEntity("hb:feature/monk-second-wind", "Breather B")))
        val expected = null

        // When
        val actual = breathers.match("Second Wind", aScope("hb", listOf("feature")))?.id

        // Then
        assertEquals(expected, actual)
    }
}
