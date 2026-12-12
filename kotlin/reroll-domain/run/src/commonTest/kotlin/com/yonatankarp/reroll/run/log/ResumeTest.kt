package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Archivist
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.D6
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.pending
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

    // The same saves: the decision each waits on, the scene's choices the run had come to.
    @Test
    fun `a save of the house taken up again waits on the choices of the scene the run had come to`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val expected = listOf(
            "scene scene:hallway options 0,1",
            "scene scene:footsteps-above options 0",
            "scene scene:cellar-door options 0",
            "none",
        )

        // When
        val actual = (1..log.size).map { saved ->
            house.pending(checkNotNull(house.resume(aSaveOf(log.take(saved))).taken)).shown()
        }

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

    // The goblins from ambush to their end, with a cost paid each way: nothing is played again, and the system is
    // asked to fold its two events, each once, beside what the run waited on before each answer.
    @Test
    fun `taking up a save of an ended run plays nothing and asks the rule system to fold its own events each once in order`() {
        // Given
        val save = aSaveOf(Game(D6System, goblinAmbush).logOf("ambush", "0", "takeTime", "spendLuck", "0"), seed = Seed("ambush"))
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

    // The croupier asks the player to cash in from the start, before the casino's floor is entered.
    @Test
    fun `a save of a run the rule system stopped before its first scene is taken up where it stood`() {
        // Given
        val game = Game(Croupier(asksFrom = 0), casino)
        val log = game.logOf("chips")
        val expected = Resumption.Resumed(game.turnsOf("chips").single().state)

        // When
        val actual = game.resume(aSaveOf(log, system = PluginId.of("croupier"), seed = Seed("chips")))

        // Then
        assertEquals(expected, actual)
    }
}
