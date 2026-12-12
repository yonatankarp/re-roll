package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Autosaves
import com.yonatankarp.reroll.application.fixtures.FixedSeeds
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.PACE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.pace
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theShelf
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

class StartRunTest {
    private val broken = listOf(
        Issue("lighthouse", "scenes.yaml", "unknown scene \"attic\""),
        Issue("lighthouse", "variants.yaml", "weights must be whole numbers"),
        Issue("d6-base", null, "missing plugin"),
    )

    @Test
    fun `a run starts from the next seed`() {
        // Given
        val startRun = StartRunService(theShelf(), FixedSeeds("bot-0", "bot-1"), autosave = null)
        val expected = Seed("bot-0")

        // When
        val actual = startRun(LIGHTHOUSE, emptyMap()).session.seed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each run takes the seed after the one before`() {
        // Given
        val startRun = StartRunService(theShelf(), FixedSeeds("bot-0", "bot-1", "bot-2"), autosave = null)
        startRun(LIGHTHOUSE, emptyMap())
        val expected = Seed("bot-1")

        // When
        val actual = startRun(LIGHTHOUSE, emptyMap()).session.seed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starting a run opens the adventure asked for and only it`() {
        // Given
        val shelf = theShelf()
        val expected = listOf(PARLOUR)

        // When
        StartRunService(shelf, FixedSeeds("tea"), autosave = null)(PARLOUR, emptyMap())
        val actual = shelf.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of the adventure asked for is played at its own table`() {
        // Given
        val expected = "The parlour clock ticks."

        // When
        val actual = StartRunService(theShelf(), FixedSeeds("tea"), autosave = null)(PARLOUR, emptyMap()).session.scene

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened takes no seed`() {
        // Given
        val seeds = FixedSeeds("bot-0")
        val shelf = Shelf(LIGHTHOUSE to Opened.Refused(broken))
        val expected = 0

        // When
        StartRunService(shelf, seeds, autosave = null)(LIGHTHOUSE, emptyMap())
        val actual = seeds.drawn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened is refused for each of its issues in order`() {
        // Given
        val shelf = Shelf(LIGHTHOUSE to Opened.Refused(broken))
        val expected = broken

        // When
        val actual = when (val started = StartRunService(shelf, FixedSeeds("bot-0"), autosave = null)(LIGHTHOUSE, emptyMap())) {
            is Started.Refused -> started.issues
            is Started.Playing -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run is played with the option chosen for a setting`() {
        // Given
        val expected = "The parlour clock races."

        // When
        val actual = StartRunService(theShelf(), FixedSeeds("tea"), autosave = null)(PARLOUR, mapOf(PACE to pace("swift"))).session.scene

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the start is logged with the settings as chosen even an option the setting does not have`() {
        // Given
        val chosen = mapOf(PACE to pace("bogus"))
        val expected = listOf(Input.Start(chosen))

        // When
        val actual = StartRunService(theShelf(), FixedSeeds("tea"), autosave = null)(PARLOUR, chosen).session.inputs

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started is kept under its autosave where the game keeps one at the start`() {
        // Given
        val autosaves = Autosaves()
        val expected = listOf(Seed("bot-0") to listOf(Input.Start(emptyMap())))

        // When
        StartRunService(theShelf(), FixedSeeds("bot-0"), autosaves)(LIGHTHOUSE, emptyMap())
        val actual = autosaves.kept.map { it.seed to it.inputs }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened keeps nothing`() {
        // Given
        val autosaves = Autosaves()
        val expected = emptyList<Session>()

        // When
        StartRunService(Shelf(LIGHTHOUSE to Opened.Refused(broken)), FixedSeeds("bot-0"), autosaves)(LIGHTHOUSE, emptyMap())
        val actual = autosaves.kept

        // Then
        assertEquals(expected, actual)
    }
}
