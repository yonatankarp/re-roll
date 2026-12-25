package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The character level a feature starts at, as a goliath's Large Form at 5, plays where written as a level; anything
// else written there is told, and the feature starts at level 1.
class FeatureStartsReadTest {
    @Test
    fun `a feature written to start at character level 5 starts there and is told of nothing`() {
        // Given
        val expected = Level.of(5) to emptyList<NotPlayedYet>()

        // When
        val read = aFeatureWith("fromLevel: 5")
        val actual = read.starts to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature written with no level starts at level 1`() {
        // Given
        val expected = Level.of(1) to emptyList<NotPlayedYet>()

        // When
        val read = aFeatureWith("passives: []")
        val actual = read.starts to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature written to start at character level 20 starts there`() {
        // Given
        val expected = Level.of(20)

        // When
        val actual = aFeatureWith("fromLevel: 20").starts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level past 20 is told and the feature starts at level 1`() {
        // Given
        val expected = Level.of(1) to listOf(NotPlayedYet("fromLevel", "fromLevel"))

        // When
        val read = aFeatureWith("fromLevel: 21")
        val actual = read.starts to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level that is not whole is told and the feature starts at level 1`() {
        // Given
        val expected = Level.of(1) to listOf(NotPlayedYet("fromLevel", "fromLevel"))

        // When
        val read = aFeatureWith("fromLevel: 2.5")
        val actual = read.starts to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level written in words is told and the feature starts at level 1`() {
        // Given
        val expected = Level.of(1) to listOf(NotPlayedYet("fromLevel", "fromLevel"))

        // When
        val read = aFeatureWith("fromLevel: fifth")
        val actual = read.starts to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
