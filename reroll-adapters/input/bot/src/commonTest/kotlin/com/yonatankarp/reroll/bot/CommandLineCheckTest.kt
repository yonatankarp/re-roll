package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.OpensTrail
import com.yonatankarp.reroll.bot.fixtures.Place
import com.yonatankarp.reroll.bot.fixtures.Ran
import com.yonatankarp.reroll.bot.fixtures.SeedsNoted
import com.yonatankarp.reroll.bot.fixtures.Suggesting
import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.TriesEndings
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aDeadEnd
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// `--check`: every defeat band played at its difficulty with the tactics, each told as passed or failed, and the exit
// code 1 when any failed.
class CommandLineCheckTest {
    private val ambush = PluginId.of("goblin-ambush")
    private val house = PluginId.of("haunted-house")
    private val difficulty = SystemSetting.Id("difficulty")

    private fun aBand(adventure: PluginId, at: String, low: Int, high: Int) = DefeatBand(adventure, Option.Id(at), low, high)

    /** A camp where fighting falls to defeat in `fall` and fleeing comes `home` to an ending. */
    private fun aCamp(): Trail = Trail(
        listOf(
            "camp" to Place.Fork(listOf("fight" to "fall", "flee" to "home")),
            "fall" to Place.End(EndReason.Defeat),
            "home" to Place.End(EndReason.Ending),
        ),
    )

    /** A camp where fighting falls to defeat in `fall` and `end`ing the adventure comes `home`. */
    private fun aCampToEnd(): Trail = Trail(
        listOf(
            "camp" to Place.Fork(listOf("end" to "home", "fight" to "fall")),
            "fall" to Place.End(EndReason.Defeat),
            "home" to Place.End(EndReason.Ending),
        ),
    )

    @Test
    fun `every band of an adventure is played at its difficulty in the order the bands are set`() {
        // Given
        val opens = OpensTrail(aCrossroadsTo(EndReason.Ending), SeedsAfter("bot"))
        val bands = listOf("story", "normal", "hard").map { aBand(house, it, 0, 5) }
        val expected = listOf("story", "normal", "hard").map { house to mapOf(difficulty to Option.Id(it)) }

        // When
        ranWith("1", "--check", trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)), opens = { opens }, bands = bands)
        val actual = opens.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats within every band pass and exit with 0`() {
        // Given
        val bands = listOf(aBand(house, "story", 0, 5), aBand(house, "hard", 0, 5))
        val expected = Ran(
            listOf(
                "Seeds after bot, endings not avoided",
                "ok   haunted-house story: 0.0% defeats (band 0-5%), 0 failures",
                "ok   haunted-house hard: 0.0% defeats (band 0-5%), 0 failures",
            ),
            emptyList(),
            0,
        )

        // When
        val actual = ranWith("4", "--check", trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats past a band fail it and exit with 1`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 0, 15))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "FAIL goblin-ambush normal: 100.0% defeats (band 0-15%), 0 failures"), emptyList(), 1)

        // When
        val actual = ranWith("4", "--check", trails = mapOf("goblin-ambush" to aCrossroadsTo(EndReason.Defeat)), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats below a band fail it`() {
        // Given
        val bands = listOf(aBand(ambush, "hard", 10, 25))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "FAIL goblin-ambush hard: 0.0% defeats (band 10-25%), 0 failures"), emptyList(), 1)

        // When
        val actual = ranWith("4", "--check", trails = mapOf("goblin-ambush" to aCrossroadsTo(EndReason.Ending)), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that fails fails the band though its defeats fall within it`() {
        // Given
        val bands = listOf(aBand(ambush, "story", 0, 100))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "FAIL goblin-ambush story: 0.0% defeats (band 0-100%), 2 failures"), emptyList(), 1)

        // When
        val actual = ranWith("2", "--check", trails = mapOf("goblin-ambush" to aDeadEnd()), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the runs are played with the tactics`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 0, 0))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "ok   goblin-ambush normal: 0.0% defeats (band 0-0%), 0 failures"), emptyList(), 0)

        // When
        val actual = ranWith(
            "20",
            "--check",
            trails = mapOf("goblin-ambush" to aCamp()),
            tactics = Suggesting(mapOf("scene:camp" to "flee")),
            bands = bands,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the runs start from seeds after bot when no prefix is written`() {
        // Given
        val prefixes = mutableListOf<String>()
        val seeds = SeedsNoted("bot")
        val bands = listOf(aBand(house, "normal", 0, 5))
        val expected = listOf("bot") to listOf("bot-0", "bot-1")

        // When
        ranWith(
            "2",
            "--check",
            trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)),
            opens = {
                prefixes += it
                OpensTrail(aCrossroadsTo(EndReason.Ending), seeds)
            },
            bands = bands,
        )
        val actual = prefixes.toList() to seeds.given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the runs start from seeds after the prefix written and the report names it`() {
        // Given
        val prefixes = mutableListOf<String>()
        val seeds = SeedsNoted("night")
        val bands = listOf(aBand(house, "normal", 0, 5))
        val expected = Triple(
            listOf("night"),
            listOf("night-0", "night-1"),
            listOf("Seeds after night, endings not avoided", "ok   haunted-house normal: 0.0% defeats (band 0-5%), 0 failures"),
        )

        // When
        val ran = ranWith(
            "2",
            "--check",
            "--seed-prefix=night",
            trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)),
            opens = {
                prefixes += it
                OpensTrail(aCrossroadsTo(EndReason.Ending), seeds)
            },
            bands = bands,
        )
        val actual = Triple(prefixes.toList(), seeds.given.toList(), ran.out)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under avoid endings every run keeps clear of an ending while another choice goes on and the report says so`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 100, 100))
        val expected = Ran(
            listOf("Seeds after bot, endings avoided", "ok   goblin-ambush normal: 100.0% defeats (band 100-100%), 0 failures"),
            emptyList(),
            0,
        )

        // When
        val actual = ranWith("20", "--check", "--avoid-endings", trails = mapOf("goblin-ambush" to aCampToEnd()), tryChoice = TriesEndings(), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without avoid endings no choice is tried`() {
        // Given
        val tries = TriesEndings()
        val bands = listOf(aBand(ambush, "normal", 0, 100))
        val expected = 0

        // When
        ranWith("20", "--check", trails = mapOf("goblin-ambush" to aCampToEnd()), tryChoice = tries, bands = bands)
        val actual = tries.tried

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a difficulty written under check is refused and nothing is played`() {
        // Given
        val bands = listOf(aBand(house, "normal", 0, 5))
        val expected = Ran(emptyList(), listOf("--difficulty= is refused under --check, which plays each band at the difficulty it names"), 2)

        // When
        val actual = ranWith("1", "--check", "--difficulty=hard", trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)), bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the bands of the adventure named are played`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 0, 15), aBand(house, "normal", 0, 5))
        val trails = mapOf("goblin-ambush" to aCrossroadsTo(EndReason.Ending), "haunted-house" to aCrossroadsTo(EndReason.Ending))
        val expected = Ran(listOf("Seeds after bot, endings not avoided", "ok   haunted-house normal: 0.0% defeats (band 0-5%), 0 failures"), emptyList(), 0)

        // When
        val actual = ranWith("1", "haunted-house", "--check", trails = trails, bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure named that has no band is refused and nothing is played`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 0, 15))
        val trails = mapOf("goblin-ambush" to aCrossroadsTo(EndReason.Ending), "crossroads" to aCrossroadsTo(EndReason.Ending))
        val expected = Ran(emptyList(), listOf("No defeat bands are set for crossroads"), 2)

        // When
        val actual = ranWith("1", "crossroads", "--check", trails = trails, bands = bands)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band whose adventure is not listed is told and fails while the rest are played`() {
        // Given
        val bands = listOf(aBand(ambush, "normal", 0, 15), aBand(house, "normal", 0, 5))
        val expected = Ran(
            listOf("Seeds after bot, endings not avoided", "ok   haunted-house normal: 0.0% defeats (band 0-5%), 0 failures"),
            listOf("goblin-ambush is not listed, so its defeat band is not checked"),
            1,
        )

        // When
        val actual = ranWith("1", "--check", trails = mapOf("haunted-house" to aCrossroadsTo(EndReason.Ending)), bands = bands)

        // Then
        assertEquals(expected, actual)
    }
}
