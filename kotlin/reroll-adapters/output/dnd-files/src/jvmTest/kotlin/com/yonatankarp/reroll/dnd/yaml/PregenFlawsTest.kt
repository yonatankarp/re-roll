package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A pregen the rules cannot hold is refused, each thing wrong with it told at its place.
class PregenFlawsTest {
    @Test
    fun `a build with no levels is refused`() {
        // Given
        val expected = listOf("0.build.levels: Too small: expected array to have >=1 items")

        // When
        val actual = toldOfAPregen(
            aPregen().replace("levels: [{ classId: 'srd52:class/fighter', hitPointGain: 10, answers: [] }]", "levels: []"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background increase of 3 is refused`() {
        // Given
        val expected = listOf("0.build.backgroundIncrease.str: Too big: expected number to be <=2")

        // When
        val actual = toldOfAPregen(aPregen().replace("str: 2, con: 1", "str: 3"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level gaining no hit points is refused`() {
        // Given
        val expected = listOf("0.build.levels.0.hitPointGain: Too small: expected number to be >=1")

        // When
        val actual = toldOfAPregen(aPregen(hitPointGain = "0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base score of 0 is refused`() {
        // Given
        val expected = listOf("0.build.baseAbilities.int: Too small: expected number to be >=1")

        // When
        val actual = toldOfAPregen(aPregen().replace("int: 8", "int: 0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key no build knows is refused`() {
        // Given
        val expected = listOf("0.build: Unrecognized key: \"alignment\"")

        // When
        val actual = toldOfAPregen(aPregen(build = "alignment: good"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen with no equipment is refused`() {
        // Given
        val expected = listOf("0.equipment: Invalid input: expected array, received undefined")

        // When
        val actual = toldOfAPregen(aPregen().replace(", equipment: ['srd52:item/longsword']", ""))

        // Then
        assertEquals(expected, actual)
    }
}
