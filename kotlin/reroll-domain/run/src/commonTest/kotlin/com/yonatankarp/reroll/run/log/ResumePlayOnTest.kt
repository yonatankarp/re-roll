package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Fought
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.answerTo
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.playedOn
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.sceneId
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.pending
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

private val THE_SKIRMISH = PluginId.of("turns")

// A run saved part way, taken up again, and played on: it goes as the run that never stopped goes.
class ResumePlayOnTest {
    private val arena = anArenaFight()

    // The fight from mid: the player attacks, the monster blocks and attacks back, and the save is made while the
    // player has its blow to meet.
    private val midAttack = aSaveOf(arena.logOf("mid", "0", "act"), system = THE_SKIRMISH, seed = Seed("mid"))

    @Test
    fun `a fight saved in the middle of an attack waits on the same blow when taken up`() {
        // Given
        val expected = Pending.OfSystem(reactionOf(ActorId.PLAYER))

        // When
        val actual = arena.resume(midAttack).taken?.let { arena.pending(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight saved in the middle of an attack blocks the blow as the run that never stopped does`() {
        // Given
        val resumed = checkNotNull(arena.resume(midAttack).taken)
        val expected = listOf(
            popped,
            pushed(Stacked.System(Move.Reacted(ActorId.PLAYER, true))),
            popped,
            rolled(RngState(684814408, 1621706523, 112503920, 1744115073), 6 to 3),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
        )

        // When
        val actual = arena.playedOn(resumed, listOf(Input.Answer("turns:reaction:player", Option.Id("block"))))
            .single().first

        // Then
        assertEquals(expected, actual)
    }

    // Saved after the start, after the fight is chosen, mid attack, and on the last round.
    @Test
    fun `a fight saved after any entry plays on to the same end as the run that never stopped`() {
        // Given
        val options = arrayOf("0", "act", "block", "act")
        val turns = arena.turnsOf("mid", *options)
        val log = arena.logOf("mid", *options)
        val answers = options.indices.map { answerTo(turns[it], options[it]) }
        val expected = (1..log.size).map { saved -> turns.drop(saved).map { it.events to it.state } }

        // When
        val actual = (1..log.size).map { saved ->
            val resumed = checkNotNull(arena.resume(aSaveOf(log.take(saved), system = THE_SKIRMISH, seed = Seed("mid"))).taken)
            arena.playedOn(resumed, answers.drop(saved - 1))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The same saves played on: each ends at the arena's end, on the dice the fight from mid last rolled.
    @Test
    fun `a fight saved after any entry and played on ends at the end scene on the dice it last rolled`() {
        // Given
        val options = arrayOf("0", "act", "block", "act")
        val turns = arena.turnsOf("mid", *options)
        val log = arena.logOf("mid", *options)
        val answers = options.indices.map { answerTo(turns[it], options[it]) }
        val theEnd = Triple(RngState(1011098359, 2062925633, 1947739966, 1744115075), sceneId("end"), EndReason.Ending)
        val expected = List(log.size) { theEnd }

        // When
        val actual = (1..log.size).map { saved ->
            val resumed = checkNotNull(arena.resume(aSaveOf(log.take(saved), system = THE_SKIRMISH, seed = Seed("mid"))).taken)
            val end = arena.playedOn(resumed, answers.drop(saved - 1)).lastOrNull()?.second ?: resumed
            Triple(end.dice, end.story.scene, end.story.ended)
        }

        // Then
        assertEquals(expected, actual)
    }

    // The goblins from ambush, saved before and after each of the two costs.
    @Test
    fun `a run of the goblins saved after any entry plays on to the same end as the run that never stopped`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val options = arrayOf("0", "takeTime", "spendLuck", "0")
        val turns = goblins.turnsOf("ambush", *options)
        val log = goblins.logOf("ambush", *options)
        val answers = options.indices.map { answerTo(turns[it], options[it]) }
        val expected = (1..log.size).map { saved -> turns.drop(saved).map { it.events to it.state } }

        // When
        val actual = (1..log.size).map { saved ->
            goblins.playedOn(checkNotNull(goblins.resume(aSaveOf(log.take(saved), seed = Seed("ambush"))).taken), answers.drop(saved - 1))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The same saves played on: each ends on the safe road, on the dice the goblins from ambush last rolled.
    @Test
    fun `the goblins saved after any entry and played on end on the safe road on the dice they last rolled`() {
        // Given
        val goblins = Game(D6System, goblinAmbush)
        val options = arrayOf("0", "takeTime", "spendLuck", "0")
        val turns = goblins.turnsOf("ambush", *options)
        val log = goblins.logOf("ambush", *options)
        val answers = options.indices.map { answerTo(turns[it], options[it]) }
        val theEnd =
            Triple(RngState(940831296, 441363984, 1513611009, -606676512), sceneId("safe-road"), EndReason.Ending)
        val expected = List(log.size) { theEnd }

        // When
        val actual = (1..log.size).map { saved ->
            val resumed = checkNotNull(goblins.resume(aSaveOf(log.take(saved), seed = Seed("ambush"))).taken)
            val end = goblins.playedOn(resumed, answers.drop(saved - 1)).lastOrNull()?.second ?: resumed
            Triple(end.dice, end.story.scene, end.story.ended)
        }

        // Then
        assertEquals(expected, actual)
    }
}
