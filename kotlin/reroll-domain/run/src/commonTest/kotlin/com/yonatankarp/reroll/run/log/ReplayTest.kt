package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Fought
import com.yonatankarp.reroll.run.fixtures.MONSTER
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.advance
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.beatFired
import com.yonatankarp.reroll.run.fixtures.clockAdvanced
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.played
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.sceneId
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.start.opening
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

private fun answer(decision: String, option: String) = Input.Answer(decision, Option.Id(option))

// A run played again from its seed and the inputs the player put in.
class ReplayTest {
    private val house = Game(D6System, hauntedHouse)

    // The house from hallway: the ghost's mood is set and the hallway entered; the first choice leads down to the
    // cellar door, where the footsteps' beat rolls and fires.
    @Test
    fun `a replay logs the start and each answer with what each brought about`() {
        // Given
        val inputs = listOf(NOTHING_CHOSEN, answer("scene:hallway", "0"))
        val expected = listOf(
            LogEntry(
                NOTHING_CHOSEN,
                listOf(
                    Happened.OfRun(house.opening(Seed("hallway"), emptyMap())),
                    popped,
                    story(flagSet("ghost-furious")),
                    popped,
                    story(entered("hallway")),
                    pushed(DIRECTOR),
                    popped,
                ),
            ),
            LogEntry(
                answer("scene:hallway", "0"),
                listOf(
                    pushed(resolveChoice("hallway", "0")),
                    popped,
                    pushed(toDo(advance("rising-dread", 1), goto("cellar-door"))),
                    popped,
                    story(clockAdvanced("rising-dread", 1)),
                    pushed(toDo(goto("cellar-door"))),
                    popped,
                    pushed(enterScene("cellar-door")),
                    popped,
                    story(entered("cellar-door")),
                    pushed(DIRECTOR),
                    popped,
                    rolled(RngState(1038684743, 1333790509, 119831898, 28093767), 1 to 0),
                    story(beatFired("footsteps")),
                    pushed(enterScene("footsteps-above")),
                    popped,
                    story(entered("footsteps-above")),
                    pushed(DIRECTOR),
                    popped,
                ),
            ),
        )

        // When
        val actual = house.replay(Seed("hallway"), inputs).played?.log

        // Then
        assertEquals(expected, actual)
    }

    // The fight from mid: the player's attack asks the monster how it meets the blow, and its policy rolls to block.
    @Test
    fun `a replay of a fight logs the policys rolls where the run rolled them`() {
        // Given
        val arena = anArenaFight()
        val inputs = listOf(NOTHING_CHOSEN, answer("scene:start", "0"), answer("turns:turn:player:2", "act"))
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(53585974, -1782291481, 1030437625, 1744115071), 6 to 3),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, true))),
            popped,
            rolled(RngState(-1785822762, 684004033, 1611845379, 1744115072), 6 to 4),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = arena.replay(Seed("mid"), inputs).played?.log?.last()?.events

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from three seeds; from ambush the player meets two costs, one paid each way.
    @Test
    fun `a replay of the goblins comes out as the run that was played`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val plays = mapOf(
            "road" to arrayOf("0", "0"),
            "ambush" to arrayOf("0", "takeTime", "spendLuck", "0"),
            "pines" to arrayOf("0", "0"),
        )
        val expected = plays.mapValues { (seed, options) ->
            Replayed.Played(goblins.turnsOf(seed, *options).last().state, goblins.logOf(seed, *options))
        }

        // When
        val actual = plays.mapValues { (seed, options) ->
            goblins.replay(Seed(seed), goblins.logOf(seed, *options).map { it.input })
        }

        // Then
        assertEquals(expected, actual)
    }

    // The same three plays: each ends on the safe road, on the dice its seed last rolled.
    @Test
    fun `a replay of the goblins ends on the safe road on the dice each seed last rolled`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val plays = mapOf(
            "road" to arrayOf("0", "0"),
            "ambush" to arrayOf("0", "takeTime", "spendLuck", "0"),
            "pines" to arrayOf("0", "0"),
        )
        val safeRoad = sceneId("safe-road")
        val expected = mapOf(
            "road" to Triple(RngState(-1631386025, 769762385, 1587263080, -752903481), safeRoad, EndReason.Ending),
            "ambush" to Triple(RngState(940831296, 441363984, 1513611009, -606676512), safeRoad, EndReason.Ending),
            "pines" to Triple(RngState(-1404311773, -1019168674, -829343523, 1551328808), safeRoad, EndReason.Ending),
        )

        // When
        val actual = plays.mapValues { (seed, options) ->
            val end = goblins.replay(Seed(seed), goblins.logOf(seed, *options).map { it.input }).played?.state
            Triple(end?.dice, end?.story?.scene, end?.story?.ended)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay sets the run up once`() {
        // Given
        val system = WatchedSystem()
        val inputs = house.logOf("hallway", "0", "0", "0").map { it.input }
        val expected = 1

        // When
        Game(system, hauntedHouse).replay(Seed("hallway"), inputs)
        val actual = system.setups.size

        // Then
        assertEquals(expected, actual)
    }

    // The house from hallway to its end: the rule system is asked for a decision of its own wherever the run that was
    // played asked it, once for each answer and each piece of work.
    @Test
    fun `a replay asks the rule system for decisions of its own as often as the run that was played`() {
        // Given
        val system = WatchedSystem()
        val inputs = house.logOf("hallway", "0", "0", "0").map { it.input }
        val expected = 26

        // When
        Game(system, hauntedHouse).replay(Seed("hallway"), inputs)
        val actual = system.decisionsAsked

        // Then
        assertEquals(expected, actual)
    }
}
