package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A bands file: a JSON list of defeat bands, each exactly an adventure, a difficulty and its low and high percent.
class BandsFileTest {
    private val ambushNormal = """{"adventure": "goblin-ambush", "difficulty": "normal", "low": 15, "high": 45}"""
    private val houseHard = """{"high": 70, "low": 35, "difficulty": "hard", "adventure": "haunted-house"}"""

    @Test
    fun `the bands are read in the order the file lists them whatever order their keys are written in`() {
        // Given
        val written = "[$ambushNormal, $houseHard]"
        val expected = listOf(
            DefeatBand(PluginId.of("goblin-ambush"), Option.Id("normal"), 15, 45),
            DefeatBand(PluginId.of("haunted-house"), Option.Id("hard"), 35, 70),
        )

        // When
        val actual = bandsOf(written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file that is not json is refused`() {
        // Given
        val written = "[$ambushNormal"
        val expected = true

        // When
        val actual = assertFailsWith<IllegalArgumentException> { bandsOf(written) }.message.orEmpty().startsWith("A bands file is JSON: ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file that lists no band or is no list is refused`() {
        // Given
        val files = listOf("[]", ambushNormal)
        val expected = List(2) { "A bands file is a list of at least one band" }

        // When
        val actual = files.map { assertFailsWith<IllegalArgumentException> { bandsOf(it) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band with a key missing or another key or no object is refused by its place in the list`() {
        // Given
        val files = listOf(
            """[{"adventure": "goblin-ambush", "difficulty": "normal", "low": 15}]""",
            """[$ambushNormal, {"adventure": "goblin-ambush", "difficulty": "normal", "low": 15, "high": 45, "runs": 200}]""",
            """[$ambushNormal, $houseHard, "goblin-ambush"]""",
        )
        val expected = listOf(1, 2, 3).map { "Band $it: a band has exactly the keys adventure, difficulty, low, high" }

        // When
        val actual = files.map { assertFailsWith<IllegalArgumentException> { bandsOf(it) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure or difficulty that is not a text that names something is refused`() {
        // Given
        val files = listOf(
            """[{"adventure": "Goblin Ambush", "difficulty": "normal", "low": 0, "high": 5}]""",
            """[{"adventure": 7, "difficulty": "normal", "low": 0, "high": 5}]""",
            """[{"adventure": "goblin-ambush", "difficulty": " ", "low": 0, "high": 5}]""",
        )
        val expected = listOf(
            "Band 1: Goblin Ambush is not an adventure's id",
            "Band 1: adventure is a text that is not blank",
            "Band 1: difficulty is a text that is not blank",
        )

        // When
        val actual = files.map { assertFailsWith<IllegalArgumentException> { bandsOf(it) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a percent that is not a whole number is refused`() {
        // Given
        val files = listOf(
            """[{"adventure": "goblin-ambush", "difficulty": "normal", "low": 1.5, "high": 5}]""",
            """[{"adventure": "goblin-ambush", "difficulty": "normal", "low": 0, "high": "5"}]""",
            """[{"adventure": "goblin-ambush", "difficulty": "normal", "low": 0, "high": null}]""",
        )
        val expected = listOf("Band 1: low is a whole number", "Band 1: high is a whole number", "Band 1: high is a whole number")

        // When
        val actual = files.map { assertFailsWith<IllegalArgumentException> { bandsOf(it) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band outside 0 to 100 percent is refused`() {
        // Given
        val written = """[$ambushNormal, {"adventure": "haunted-house", "difficulty": "hard", "low": 35, "high": 170}]"""
        val expected = "Band 2: A defeat band runs from 0 to 100 percent, not 35 to 170"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { bandsOf(written) }.message

        // Then
        assertEquals(expected, actual)
    }
}
