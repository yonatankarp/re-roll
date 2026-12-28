package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.built
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// The adventure's map pins its scenes: each pin names a scene the adventure has, and lies on the map.
class AdventureMapTest {
    @Test
    fun `an adventure keeps the pins of its map in the order given`() {
        // Given
        val expected = listOf(Adventure.Pin(sceneId("attic"), 0, 100), Adventure.Pin(sceneId("hall"), 100, 0))

        // When
        val actual = built(adventure(pins = expected)).pins

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin of a scene the adventure has is no finding`() {
        // Given
        val pins = listOf(Adventure.Pin(sceneId("cellar"), 50, 50))

        // When
        val actual = findings(adventure(pins = pins))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a pin naming a scene the adventure does not have is an unknown scene on the map`() {
        // Given
        val pins = listOf(Adventure.Pin(sceneId("hall"), 10, 10), Adventure.Pin(sceneId("tower"), 20, 20))
        val expected = listOf<Finding>(aScene("tower") from ReferenceOrigin.OnMap)

        // When
        val actual = findings(adventure(pins = pins))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin off the map either way cannot be made`() {
        // Given
        val places = listOf(-1 to 0, 0 to -1, 101 to 0, 0 to 101)
        val expected = places.map { (x, y) -> "Pin of hall at ($x, $y) is off the map" }

        // When
        val actual = places.map { (x, y) -> assertFailsWith<IllegalArgumentException> { Adventure.Pin(sceneId("hall"), x, y) }.message }

        // Then
        assertEquals(expected, actual)
    }
}
