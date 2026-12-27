package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.run.fixtures.Narrator
import com.yonatankarp.reroll.run.fixtures.Tale
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.crossing
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.onTheFerry
import com.yonatankarp.reroll.run.fixtures.own
import com.yonatankarp.reroll.run.fixtures.told
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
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
        val actual = Game(system, crossing).apply(aRunOnTheFerry(), own("player", 2))
        val actualFolded = system.folded

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedFolded, actualFolded)
    }

    // The rats were beaten, the party lost or the party fled: the story keeps which.
    @Test
    fun `the story keeps how an encounter ended`() {
        // Given
        val system = WatchedSystem()
        val outcomes = Encounter.Outcome.entries
        val expected = outcomes.associateWith { aRunOnTheFerry(story = onTheFerry().apply(ended("rats", it))) }

        // When
        val actual = outcomes.associateWith { Game(system, crossing).apply(aRunOnTheFerry(), told(ended("rats", it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing else the rule system tells of changes the run`() {
        // Given
        val system = WatchedSystem()
        val tellings = listOf(
            NarrativeEvent.ActorDefeated(ActorId("rat")),
            NarrativeEvent.ActorDowned(ActorId("player")),
            NarrativeEvent.EncounterStarted(Encounter.Id("rats")),
            NarrativeEvent.GmOpportunity,
            NarrativeEvent.LevelGained(ActorId("player")),
        )
        val expected = tellings.associateWith { aRunOnTheFerry() }

        // When
        val actual = tellings.associateWith { Game(system, crossing).apply(aRunOnTheFerry(), told(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // The party is down on the ferry under the round against the rats, after losing to the rats with nothing left
    // to play, at the very start of a run with no luck, and once the adventure has already ended in defeat. Being
    // told of it changes nothing: the run's loop is what reacts to it.
    @Test
    fun `being told the party is defeated changes nothing in the run`() {
        // Given
        val system = WatchedSystem()
        val lostToTheRats = { onTheFerry().apply(ended("rats", Encounter.Outcome.Defeat)) }
        val over = { lostToTheRats().apply(StoryEvent.AdventureEnded(EndReason.Defeat)) }
        val runs = mapOf(
            "on the ferry" to { aRunOnTheFerry() },
            "after losing to the rats" to { aRunOnTheFerry(stack = emptyList(), story = lostToTheRats()) },
            "at the start" to {
                aRunOnTheFerry(stack = listOf(enterScene("ferry")), story = crossing.begin(), system = luck())
            },
            "after the adventure ended in defeat" to { aRunOnTheFerry(stack = emptyList(), story = over()) },
        )
        val expected = runs.mapValues { (_, run) -> run() }
        val expectedFolded = emptyList<Pair<D6State, LuckChanged>>()

        // When
        val actual = runs.mapValues { (_, run) ->
            Game(system, crossing).apply(run(), told(NarrativeEvent.PartyDefeated))
        }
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
        val game = Game(system, crossing)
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
    // narrator's tale is as it was. That it is never handed an event to fold, the compiler sees: it has none.
    @Test
    fun `a rule system with no events of its own only tells and the story keeps the last end`() {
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

        // When
        val actual = tellings.fold(atTheFerry) { run, event -> Game(narrator, crossing).apply(run, told(event)) }

        // Then
        assertEquals(expected, actual)
    }
}
