package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.anArenaFightWithACompanion
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

private val THE_SKIRMISH = PluginId.of("turns")
private val UNSETTLED = Resumption.Refused(listOf(Resumption.Finding.Unsettled))

// Fights in the arena saved from logs cut short in the middle of an answer's work: a run is saved where it settled,
// and one taken up anywhere else would hand the player work the rules had still to do.
class ResumeUnsettledTest {
    private val arena = anArenaFight()

    // From mid: the player attacks, and the log stops once the player's blow is put on.
    @Test
    fun `a save that stops with the rule systems own work on top is refused as unsettled`() {
        // Given
        val log = arena.logOf("mid", "0", "act")
        val cut = log.dropLast(1) + LogEntry(log.last().input, log.last().events.take(1))
        val expected = UNSETTLED

        // When
        val actual = arena.resume(aSaveOf(cut, system = THE_SKIRMISH, seed = Seed("mid")))

        // Then
        assertEquals(expected, actual)
    }

    // From mid: the log stops once the monster's reaction to the player's blow waits on top.
    @Test
    fun `a save that stops with a decision for the monster waiting on top is refused as unsettled`() {
        // Given
        val log = arena.logOf("mid", "0", "act")
        val cut = log.dropLast(1) + LogEntry(log.last().input, log.last().events.take(3))
        val expected = UNSETTLED

        // When
        val actual = arena.resume(aSaveOf(cut, system = THE_SKIRMISH, seed = Seed("mid")))

        // Then
        assertEquals(expected, actual)
    }

    // From t, a companion beside the player: the log stops once the monster has blocked and the turn passed to the
    // companion, whose turn the rules ask for by their own.
    @Test
    fun `a save that stops where the rule system asks for a companions turn is refused as unsettled`() {
        // Given
        val fight = anArenaFightWithACompanion()
        val log = fight.logOf("t", "0", "act")
        val cut = log.dropLast(1) + LogEntry(log.last().input, log.last().events.take(10))
        val expected = UNSETTLED

        // When
        val actual = fight.resume(aSaveOf(cut, system = THE_SKIRMISH, seed = Seed("t")))

        // Then
        assertEquals(expected, actual)
    }

    // The house from hallway after its first answer: the run waits on the scene's choice. The rule system is asked
    // whether it wanted a decision of its own first once before the answer, to see it answered what was asked, and
    // once where the run stands.
    @Test
    fun `taking up a save asks the rule system what the run waited on before each answer and where it stands`() {
        // Given
        val system = WatchedSystem()
        val save = aSaveOf(Game(D6System, hauntedHouse).logOf("hallway", "0"))
        val expected = 2

        // When
        Game(system, hauntedHouse).resume(save)
        val actual = system.decisionsAsked

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from road, the start cut once the opening's frame is taken off and before the road is entered.
    @Test
    fun `a save cut before its first scene is entered is refused as unsettled`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val start = goblins.logOf("road").single()
        val cut = listOf(LogEntry(start.input, start.events.take(2)))
        val expected = UNSETTLED

        // When
        val actual = goblins.resume(aSaveOf(cut, seed = Seed("road")))

        // Then
        assertEquals(expected, actual)
    }

    // From mid under a monster that answers with no option of its own: the log stops once its reaction waits on top.
    @Test
    fun `a save waiting on a decision for a monster that would cheat is refused as unsettled without asking it`() {
        // Given
        val cheat = anArenaFight(Skirmish(cheats = true))
        val log = arena.logOf("mid", "0", "act")
        val cut = log.dropLast(1) + LogEntry(log.last().input, log.last().events.take(3))
        val expected = UNSETTLED

        // When
        val actual = cheat.resume(aSaveOf(cut, system = THE_SKIRMISH, seed = Seed("mid")))

        // Then
        assertEquals(expected, actual)
    }
}
