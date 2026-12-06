package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.run.fixtures.Narrator
import com.yonatankarp.reroll.run.fixtures.Tale
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.onTheFerry
import com.yonatankarp.reroll.run.fixtures.own
import com.yonatankarp.reroll.run.fixtures.told
import kotlin.test.Test
import kotlin.test.assertEquals

class GameSystemEventsTest {
    // The player had one luck and gains two.
    @Test
    fun `the rule systems own event is folded by the rule system into its own state`() {
        // Given
        val system = WatchedSystem()
        val expected = aRunOnTheFerry(system = luck("player" to 3))
        val expectedFolded = listOf(luck("player" to 1) to luckChanged("player", 2))

        // When
        val actual = Game(system).apply(aRunOnTheFerry(), own("player", 2))
        val actualFolded = system.folded

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolded, actualFolded)
    }

    // The rats were beaten, the party lost or the party fled: the story keeps which, and the rule system is not
    // handed the end it told of.
    @Test
    fun `the story keeps how an encounter ended`() {
        // Given
        val system = WatchedSystem()
        val outcomes = Encounter.Outcome.entries
        val expected = outcomes.associateWith { aRunOnTheFerry(story = onTheFerry().apply(ended("rats", it))) }
        val expectedFolded = emptyList<Any>()

        // When
        val actual = outcomes.associateWith { Game(system).apply(aRunOnTheFerry(), told(ended("rats", it))) }
        val actualFolded = system.folded

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolded, actualFolded)
    }

    @Test
    fun `nothing else the rule system tells of changes the run`() {
        // Given
        val system = WatchedSystem()
        val tellings = listOf(
            NarrativeEvent.ActorDefeated(ActorId("rat")),
            NarrativeEvent.EncounterStarted(Encounter.Id("rats")),
            NarrativeEvent.GmOpportunity,
        )
        val expected = tellings.associateWith { aRunOnTheFerry() }
        val expectedFolded = emptyList<Any>()

        // When
        val actual = tellings.associateWith { Game(system).apply(aRunOnTheFerry(), told(it)) }
        val actualFolded = system.folded

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolded, actualFolded)
    }

    // What one handler said, in the order it happened: the player gains two luck, the rats are beaten, a companion
    // loses one, the game master may act, the party flees the wolves, the player gains one more, a wolf is defeated.
    // Each of the rule system's own events reaches it with the state the one before it left, and the story keeps
    // the flight, which came last.
    @Test
    fun `what the rule system tells of and its own events are each folded where they come`() {
        // Given
        val system = WatchedSystem()
        val game = Game(system)
        val result = listOf(
            own("player", 2),
            told(ended("rats", Encounter.Outcome.Victory)),
            own("ash", -1),
            told(NarrativeEvent.GmOpportunity),
            told(ended("wolves", Encounter.Outcome.Flee)),
            own("player", 1),
            told(NarrativeEvent.ActorDefeated(ActorId("wolf"))),
        )
        val expected = aRunOnTheFerry(
            story = onTheFerry().apply(ended("wolves", Encounter.Outcome.Flee)),
            system = luck("player" to 4, "ash" to -1),
        )
        val expectedFolded = listOf(
            luck("player" to 1) to luckChanged("player", 2),
            luck("player" to 3) to luckChanged("ash", -1),
            luck("player" to 3, "ash" to -1) to luckChanged("player", 1),
        )

        // When
        val actual = result.fold(aRunOnTheFerry(), game::apply)
        val actualFolded = system.folded

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolded, actualFolded)
    }

    // A system with no events of its own only ever tells: the story keeps the last end, the defeat, and the
    // narrator is never asked to fold anything.
    @Test
    fun `a rule system with no events of its own is never handed one to fold`() {
        // Given
        val narrator = Narrator()
        val tale = Tale("The ferryman's tale")
        val atTheFerry: GameState<Tale, Nothing, Nothing, Nothing> =
            GameState(aRunOnTheFerry().dice, emptyList(), onTheFerry(), tale)
        val tellings = listOf(
            NarrativeEvent.EncounterStarted(Encounter.Id("rats")),
            ended("rats", Encounter.Outcome.Flee),
            NarrativeEvent.GmOpportunity,
            ended("wolves", Encounter.Outcome.Defeat),
            NarrativeEvent.ActorDefeated(ActorId("wolf")),
        )
        val expected: GameState<Tale, Nothing, Nothing, Nothing> = GameState(
            aRunOnTheFerry().dice, emptyList(), onTheFerry().apply(ended("wolves", Encounter.Outcome.Defeat)), tale,
        )
        val expectedFolds = 0

        // When
        val actual = tellings.fold(atTheFerry) { run, event -> Game(narrator).apply(run, told(event)) }
        val actualFolds = narrator.folds

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolds, actualFolds)
    }
}
