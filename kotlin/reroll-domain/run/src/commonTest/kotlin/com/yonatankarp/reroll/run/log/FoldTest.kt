package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.Archivist
import com.yonatankarp.reroll.run.fixtures.Bout
import com.yonatankarp.reroll.run.fixtures.Cue
import com.yonatankarp.reroll.run.fixtures.MONSTER
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.sceneId
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val THE_PLAYER_AND_THE_MONSTER = listOf(ActorId.PLAYER, MONSTER)

// A log folded up to each of its entries, from the run's start: where the run stood after each.
class FoldTest {
    private val house = Game(D6System, hauntedHouse)

    // The house from hallway: down to the cellar door, up to the footsteps, back down, and out.
    @Test
    fun `a log folded up to each entry stands where the run stood after it`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val expected = house.turnsOf("hallway", "0", "0", "0").map { it.state }

        // When
        val actual = (1..log.size).map { house.fold(log.take(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // The footsteps' beat rolls on entering the cellar door, and the door's check rolls on the way out.
    @Test
    fun `a log folded up to each entry leaves the play dice and the scene where the run left them`() {
        // Given
        val log = house.logOf("hallway", "0", "0", "0")
        val expected = listOf(
            RngState(-423470608, 1039657395, -329019643, 28093766) to sceneId("hallway"),
            RngState(1038684743, 1333790509, 119831898, 28093767) to sceneId("footsteps-above"),
            RngState(1038684743, 1333790509, 119831898, 28093767) to sceneId("cellar-door"),
            RngState(1336395566, 1078487082, 978758474, 28093768) to sceneId("escape"),
        )

        // When
        val actual = (1..log.size).map { entries -> house.fold(log.take(entries))?.let { it.dice to it.story.scene } }

        // Then
        assertEquals(expected, actual)
    }

    // The player fights from mid, acts, blocks the monster's blow and acts again: the fight waits under the rest of
    // the choice, with the player's blow to meet on top after the monster's turn.
    @Test
    fun `a fight folded up to each entry stands at the same blow with the same stack`() {
        // Given
        val arena = anArenaFight()
        val log = arena.logOf("mid", "0", "act", "block", "act")
        val theRestOfTheChoice = afterEncounter("fight", goto("end"))
        val nothingStacked = emptyList<Stacked<Move, Cue, GainLuck>>()
        val expected = listOf(
            nothingStacked to Bout(emptyList(), 0, 0, 0, 0),
            listOf(theRestOfTheChoice) to Bout(THE_PLAYER_AND_THE_MONSTER, 0, 2, 0, 0),
            listOf(theRestOfTheChoice, Stacked.Waiting(reactionOf(ActorId.PLAYER))) to
                Bout(THE_PLAYER_AND_THE_MONSTER, 1, 2, 1, 0),
            listOf(theRestOfTheChoice) to Bout(THE_PLAYER_AND_THE_MONSTER, 0, 1, 2, 0),
            nothingStacked to Bout(THE_PLAYER_AND_THE_MONSTER, 0, 0, 3, 0),
        )

        // When
        val actual = (1..log.size).map { entries -> arena.fold(log.take(entries))?.let { it.stack to it.system } }

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from crows: the party fights, and the player's luck rises once the goblins are driven off.
    @Test
    fun `a log folded up to each entry keeps the rule systems own state as its events left it`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val log = goblins.logOf("crows", "0", "0")
        val expected = listOf(
            luck("player" to 2, "companion-1" to 1, "companion-2" to 1, "companion-3" to 2),
            luck("player" to 2, "companion-1" to 1, "companion-2" to 1, "companion-3" to 2),
            luck("player" to 3, "companion-1" to 1, "companion-2" to 1, "companion-3" to 2),
        )

        // When
        val actual = (1..log.size).map { goblins.fold(log.take(it))?.system }

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from ambush: the player takes time at the first cost, losing a point of luck, then spends luck at
    // the second, and wins one back once the goblins are driven off. Folding is the only thing the system is asked.
    @Test
    fun `a log is folded asking the rule system only to fold its own events each once in order`() {
        // Given
        val log = Game(D6System, goblinAmbush).logOf("ambush", "0", "takeTime", "spendLuck", "0")
        val archivist = Archivist()
        val expected = listOf(
            luck("player" to 1, "companion-1" to 2, "companion-2" to 2, "companion-3" to 2) to luckChanged("player", -1),
            luck("player" to 0, "companion-1" to 2, "companion-2" to 2, "companion-3" to 2) to luckChanged("player", 1),
        )

        // When
        Game(archivist, goblinAmbush).fold(log)
        val actual = archivist.folded

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log that holds nothing folds to no run`() {
        // Given
        val expected = null

        // When
        val actual = house.fold(emptyList())

        // Then
        assertEquals(expected, actual)
    }

    // The house's start, with a flag set before the run's own start.
    @Test
    fun `a log whose first event is not the runs start folds to no run`() {
        // Given
        val start = house.logOf("hallway").single()
        val log = listOf(LogEntry(start.input, listOf(story(flagSet("f"))) + start.events))
        val expected = null

        // When
        val actual = house.fold(log)

        // Then
        assertEquals(expected, actual)
    }

    // The start's entry holds nothing, and the first answer's holds the run's start before its own events.
    @Test
    fun `a log whose start is held by a later entry folds from there`() {
        // Given
        val (start, answer) = house.logOf("hallway", "0")
        val log = listOf(LogEntry(start.input, emptyList()), LogEntry(answer.input, start.events + answer.events))
        val expected = house.turnsOf("hallway", "0").last().state

        // When
        val actual = house.fold(log)

        // Then
        assertEquals(expected, actual)
    }

    // The house played from hallway to its end, then started again from letter in one more entry.
    @Test
    fun `a log that starts its run again folds from the later start`() {
        // Given
        val again = house.logOf("letter").single()
        val log = house.logOf("hallway", "0", "0", "0") + again
        val expected = house.turnsOf("letter").single().state

        // When
        val actual = house.fold(log)

        // Then
        assertEquals(expected, actual)
    }
}
