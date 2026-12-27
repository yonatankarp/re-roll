package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// The general reader of an attack and the save its hit sets off.
class AttackReaderTest {
    private val entries = ReaderEntries("attacks")

    @Test
    fun `an attack's reach range bonus and kind are read`() {
        // Given
        val names = listOf(
            "a melee hit",
            "a ranged hit with a long range",
            "a thrown weapon",
            "a thrown weapon with one range",
            "an older spell attack",
            "a minus bonus",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's damage leaves out alternatives and keeps dice with advantage apart`() {
        // Given
        val names = listOf(
            "damage with no word for it",
            "a two-handed alternative",
            "an aside alternative",
            "dice with advantage",
            "a charge requirement",
            "extra damage in a later sentence",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's conditions and riders are its effects`() {
        // Given
        val names = listOf(
            "a grapple on a hit",
            "a hit that only grapples",
            "riders on a hit",
            "a critical hit rider",
            "an older condition",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text with no hit or no attack reads nothing`() {
        // Given
        val names = listOf("a hit with no effect", "a condition with damage only sometimes", "no hit", "no attack")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save a hit sets off is read for a gate every hero meets or a creature type`() {
        // Given
        val names = listOf(
            "a nested save every hero meets",
            "a nested save for a type",
            "a nested save for the living",
            "a nested save not for the undead",
            "a nested save with an odd gate",
            "a save on a hit or miss",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older save on a hit is read behind a gate it can read`() {
        // Given
        val names = listOf(
            "an older save on a hit",
            "an older save behind a size gate",
            "an older save behind a charge",
            "an older save held by a grapple",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readAll(names, ::parseAttack)

        // Then
        assertEquals(expected, actual)
    }
}
