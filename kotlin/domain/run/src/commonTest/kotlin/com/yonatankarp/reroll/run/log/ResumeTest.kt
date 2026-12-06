package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Archivist
import com.yonatankarp.reroll.run.fixtures.D6
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.testing.d6.D6System
import kotlin.test.Test
import kotlin.test.assertEquals

private val ANOTHER_SYSTEM = PluginId.of("other")

// A saved run of the house, or of the goblins, taken up again under the d6 system.
class ResumeTest {
    private val house = Game(D6System, hauntedHouse)

    // The house from hallway, saved after its start and after each answer in turn.
    @Test
    fun `a save taken up again stands where the run stood when it was saved`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val expected = house.turnsOf("hallway", "0", "0", "0").map { Resumption.Resumed(it.state) }

        // When
        val actual = (1..log.size).map { house.resume(aSaveOf(log.take(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save made under another rule system is refused naming that system and the one played`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0"), system = ANOTHER_SYSTEM)
        val expected = Resumption.Refused(listOf(Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, D6)))

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from ambush to their end, with a cost paid each way: the run has ended, so seeing it settled asks
    // nothing, and the system is asked to fold its two events and nothing else.
    @Test
    fun `taking up a save of an ended run asks the rule system only to fold its own events each once in order`() {
        // Given
        val save = aSaveOf(Game(D6System, goblinAmbush).logOf("ambush", "0", "takeTime", "spendLuck", "0"))
        val archivist = Archivist()
        val expected = listOf(
            luck("player" to 1, "companion-1" to 2, "companion-2" to 2, "companion-3" to 2) to luckChanged("player", -1),
            luck("player" to 0, "companion-1" to 2, "companion-2" to 2, "companion-3" to 2) to luckChanged("player", 1),
        )

        // When
        Game(archivist, goblinAmbush).resume(save)
        val actual = archivist.folded

        // Then
        assertEquals(expected, actual)
    }

    // Which adventure a run is of, and its seed, are for whoever opens the adventure and plays on: the run stands
    // where its log left it.
    @Test
    fun `a save is taken up whatever adventure and seed it names`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0"), adventure = "goblin-ambush", seed = "cellar")
        val expected = Resumption.Resumed(house.turnsOf("hallway", "0").last().state)

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The log holds only the answers: it was made under another system and has no start either.
    @Test
    fun `a save under another rule system with no run start is refused for both`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0", "0").drop(1), system = ANOTHER_SYSTEM)
        val expected = Resumption.Refused(
            listOf(Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, D6), Resumption.Finding.NoRunStart),
        )

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The answers come first, and the start, with the run's start in it, comes after them.
    @Test
    fun `a save that begins with an answer and starts its run later is refused for both`() {
        // Given
        val (start, answer) = house.logOf("hallway", "0")
        val save = aSaveOf(listOf(answer, LogEntry(NOTHING_CHOSEN, start.events)))
        val expected = Resumption.Refused(listOf(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice))

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }
}
