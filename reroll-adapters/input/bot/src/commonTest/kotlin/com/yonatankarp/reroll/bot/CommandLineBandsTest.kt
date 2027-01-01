package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.Ran
import com.yonatankarp.reroll.bot.fixtures.Suggesting
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// `--check` with `--rests`, which rests wherever a scene allows, and with `--bands=<file>`, whose bands are played in
// place of those set, so an adventure's bands can be kept beside it rather than in the code.
class CommandLineBandsTest {
    private val house = PluginId.of("haunted-house")
    private val tactics = Suggesting(mapOf("scene:camp" to "fight"))

    /** A camp where the tactics fight and fall to defeat in `fall`, and a long rest comes `home` to an ending. */
    private fun aCampWithARest(): Trail = Trail(
        listOf(
            "camp" to Place.Fork(listOf("fight" to "fall", "rest:long" to "home"), rests = setOf("rest:long")),
            "fall" to Place.End(EndReason.Defeat),
            "home" to Place.End(EndReason.Ending),
        ),
    )

    private val camps = mapOf("haunted-house" to aCampWithARest())
    private val houseNormal = listOf(DefeatBand(house, Option.Id("normal"), 0, 0))

    /** A bands file holding the haunted house at [difficulty] from [low] to [high] percent. */
    private fun aBandsFile(difficulty: String, low: Int, high: Int) =
        """[{"adventure": "haunted-house", "difficulty": "$difficulty", "low": $low, "high": $high}]"""

    @Test
    fun `under rests every band is played resting wherever a scene allows`() {
        // Given
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "ok   haunted-house normal: 0.0% defeats (band 0-0%), 0 failures"), emptyList(), 0)

        // When
        val actual = ranWith("4", "--check", "--rests", trails = camps, tactics = tactics, bands = houseNormal)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without rests no band is played resting`() {
        // Given
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "FAIL haunted-house normal: 100.0% defeats (band 0-0%), 0 failures"), emptyList(), 1)

        // When
        val actual = ranWith("4", "--check", trails = camps, tactics = tactics, bands = houseNormal)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bands of the file named are played in place of those set`() {
        // Given
        val files = mapOf("books/bands.json" to aBandsFile("hard", 100, 100))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "ok   haunted-house hard: 100.0% defeats (band 100-100%), 0 failures"), emptyList(), 0)

        // When
        val actual = ranWith("2", "--check", "--bands=books/bands.json", trails = camps, tactics = tactics, bands = houseNormal, bandsFiles = files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands file lets check play where no bands are set`() {
        // Given
        val files = mapOf("bands.json" to aBandsFile("story", 0, 5))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "ok   haunted-house story: 0.0% defeats (band 0-5%), 0 failures"), emptyList(), 0)

        // When
        val actual = ranWith("2", "--check", "--bands=bands.json", trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)), bandsFiles = files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands file that cannot be read is refused and nothing is played`() {
        // Given
        val expected = Ran(emptyList(), listOf("No bands file can be read at missing.json"), 2)

        // When
        val actual = ranWith("2", "--check", "--bands=missing.json", trails = camps, bands = houseNormal, bandsFiles = emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands file refused is told with its path and nothing is played`() {
        // Given
        val files = mapOf("bands.json" to aBandsFile("normal", 50, 10))
        val expected = Ran(emptyList(), listOf("bands.json: Band 1: A defeat band runs from 0 to 100 percent, not 50 to 10"), 2)

        // When
        val actual = ranWith("2", "--check", "--bands=bands.json", trails = camps, bands = houseNormal, bandsFiles = files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands file named without check is refused and nothing is played`() {
        // Given
        val files = mapOf("bands.json" to aBandsFile("normal", 0, 5))
        val expected = Ran(emptyList(), listOf("--bands= names the bands --check plays, so it is read only under --check"), 2)

        // When
        val actual = ranWith("2", "--bands=bands.json", trails = camps, bandsFiles = files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bands file is an unknown option where none can be read`() {
        // Given
        val expected = Ran(emptyList(), listOf("Unknown option --bands=bands.json"), 2)

        // When
        val actual = ranWith("2", "--check", "--bands=bands.json", trails = camps, bands = houseNormal)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band whose difficulty its rule system does not offer is refused by its place and nothing is played`() {
        // Given
        val bands = houseNormal + DefeatBand(house, Option.Id("bogus"), 0, 5)
        val expected = Ran(emptyList(), listOf("Band 2: bogus is not a difficulty of haunted-house; the difficulties are story, normal, hard"), 2)

        // When
        val actual = ranWith("2", "--check", trails = camps, tactics = tactics, bands = bands, difficulties = listOf("story", "normal", "hard"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band of a bands file whose adventure is not listed is refused with its path and place and nothing is played`() {
        // Given
        val files = mapOf("bands.json" to """[{"adventure": "goblin-ambush", "difficulty": "normal", "low": 0, "high": 5}]""")
        val expected = Ran(emptyList(), listOf("bands.json: Band 1: goblin-ambush is not listed"), 2)

        // When
        val actual = ranWith("2", "--check", "--bands=bands.json", trails = camps, tactics = tactics, bandsFiles = files)

        // Then
        assertEquals(expected, actual)
    }
}
