package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.issues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val START = "title: T\nstartScene: start\n"

// The adventure a's scenes: the gate, from which the hall is come to.
private const val SCENES = "- { id: start, text: S, choices: [{ label: In, effects: [{ kind: goto, scene: hall }] }] }\n" +
    "- { id: hall, text: H }\n"

private fun scene(text: String) = Scene.Id(requireNotNull(Slug.parse(text)))

/** The adventure a, its `adventure.yaml` drawing [map], with a chart among its assets. */
private fun aChartedAdventure(map: String) = anAdventure(mapOf("adventure.yaml" to "${START}map: $map\n", "scenes.yaml" to SCENES)) {
    file("$A/assets/chart.webp")
}

// An adventure's map: a picture of its own and the scenes pinned on it, ids and places only.
class AdventureMapTest {
    @Test
    fun `a map pins its scenes where it writes them, in the order written`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [{ scene: hall, x: 100, y: 0 }, { scene: start, x: 0, y: 100 }] }")
        val expected = listOf(Adventure.Pin(scene("hall"), 100, 0), Adventure.Pin(scene("start"), 0, 100))

        // When
        val actual = when (val read = storage.read()) {
            is Content.Read -> read.adventures.getValue(PluginId.of("a")).pins
            is Content.Refused -> read.issues
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map's picture is shown from under its plugin's folder`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [{ scene: hall, x: 5, y: 5 }] }")
        val expected = PicturePath.of("$A/assets/chart.webp")

        // When
        val actual = when (val read = storage.read()) {
            is Content.Read -> read.presentations.getValue(PluginId.of("a")).map
            is Content.Refused -> read.issues
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that draws no map shows none`() {
        // Given
        val storage = anAdventure(mapOf("scenes.yaml" to SCENES))

        // When
        val actual = when (val read = storage.read()) {
            is Content.Read -> read.presentations.getValue(PluginId.of("a")).map
            is Content.Refused -> read.issues
        }

        // Then
        assertNull(actual)
    }

    @Test
    fun `a pin naming a scene the adventure does not have is told as an unknown scene on the map`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [{ scene: hall, x: 1, y: 1 }, { scene: tower, x: 2, y: 2 }] }")
        val expected = inAdventure("adventure.yaml", "map: unknown scene \"tower\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map whose picture the plugin does not hold is told it is missing`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/gone.webp, pins: [{ scene: hall, x: 1, y: 1 }] }")
        val expected = inAdventure("adventure.yaml", "map: missing asset \"assets/gone.webp\"")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each flaw of a map is told in the order its keys are read`() {
        // Given
        val storage = aChartedAdventure(
            "{ picture: ../chart.webp, pins: [{ scene: Hall, x: -1, y: 101 }, { scene: hall, x: 1.5 }, { x: 1, y: 1, z: 1 }] }",
        )
        val expected = inAdventure(
            "adventure.yaml",
            "map.picture: must be a relative path inside assets/",
            "map.picture: must not contain . or .. segments",
            "map.pins.0.scene: must be lowercase words with dashes",
            "map.pins.0.x: must be at least 0",
            "map.pins.0.y: must be at most 100",
            "map.pins.1.x: must be a whole number",
            "map.pins.1.y: missing, expected a number",
            "map.pins.2.scene: missing, expected text",
            "map.pins.2: unknown key \"z\"",
        )

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map pins at least one scene`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [] }")
        val expected = inAdventure("adventure.yaml", "map.pins: must list at least 1 item")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin past the map's right edge is told`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [{ scene: hall, x: 101, y: 1 }] }")
        val expected = inAdventure("adventure.yaml", "map.pins.0.x: must be at most 100")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin above the map's top edge is told`() {
        // Given
        val storage = aChartedAdventure("{ picture: assets/chart.webp, pins: [{ scene: hall, x: 1, y: -1 }] }")
        val expected = inAdventure("adventure.yaml", "map.pins.0.y: must be at least 0")

        // When
        val actual = storage.read().issues()

        // Then
        assertEquals(expected, actual)
    }
}
