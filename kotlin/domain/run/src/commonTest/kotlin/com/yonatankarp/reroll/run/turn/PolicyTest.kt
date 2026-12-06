package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.Bout
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Fought
import com.yonatankarp.reroll.run.fixtures.MONSTER
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.Policed
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

private val THE_PLAYER_AND_THE_MONSTER = listOf(ActorId.PLAYER, MONSTER)

// A fight in the arena under the skirmish, which asks for each turn by its own rules and answers for the monster by
// its policy. The player fights from the arena's start, and the fight waits under the rest of the choice.
class PolicyTest {
    // The player's attack asks the monster how it meets the blow: its policy rolls, and the roll is recorded before
    // the question is taken off. The monster's turn comes next, asked for over the rest of the choice, and its policy
    // rolls nothing: it attacks, and the player has a blow to meet.
    @Test
    fun `a decision for an actor the player does not control is answered by the rule systems policy`() {
        // Given
        val game = anArenaFight()
        val start = game.started("t")
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(759618850, -1924695949, 937554512, -1315871173), 6 to 5),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, true))),
            popped,
            rolled(RngState(-1929258033, -151943984, -1238976498, -1315871172), 6 to 0),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = game.answering(start, "0", "act").last().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule systems policy is handed each decision with the fight as the work before left it`() {
        // Given
        val skirmish = Skirmish()
        val game = anArenaFight(skirmish)
        val start = game.started("t")
        val expected = listOf(
            Policed("turns:reaction:monster", Bout(THE_PLAYER_AND_THE_MONSTER, 0, 2, 0, 0), 6),
            Policed("turns:turn:monster:2", Bout(THE_PLAYER_AND_THE_MONSTER, 1, 2, 1, 0), null),
        )

        // When
        val actual = game.answering(start, "0", "act").let { skirmish.policed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule systems policy answers nothing for the player`() {
        // Given
        val skirmish = Skirmish()
        val game = anArenaFight(skirmish)
        val expected = emptyList<Policed>()

        // When
        val actual = game.answering(game.started("t"), "0").let { skirmish.policed }

        // Then
        assertEquals(expected, actual)
    }

    // Two blows blocked, so the monster lets its last turn pass; the rounds are over, and the rest of the choice takes
    // the party on to the arena's end.
    @Test
    fun `a fight run through to its last round goes on with the rest of the choice`() {
        // Given
        val game = anArenaFight()
        val start = game.started("mid")
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(1620644792, 1012535280, 2138088313, 1744115074), 6 to 4),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, true))),
            popped,
            rolled(RngState(1011098359, 2062925633, 1947739966, 1744115075), 6 to 2),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, false))),
            popped,
            system(Occurrence.Own(Fought.NextActor)),
            popped,
            pushed(toDo(goto("end"))),
            popped,
            pushed(enterScene("end")),
            popped,
            story(entered("end")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answering(start, "0", "act", "block", "act").last().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player who waits lets the monster take its turn by its policy`() {
        // Given
        val game = anArenaFight()
        val start = game.started("t")
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, false))),
            popped,
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = game.answering(start, "0", "wait").last().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each turn of a fight the player attacks through stops on the decision that comes next`() {
        // Given
        val game = anArenaFight()
        val start = game.started("t")
        val expected = listOf(
            "scene scene:start options 0",
            "system turns:turn:player:2 options act,wait",
            "system turns:reaction:player options block,take",
            "system turns:turn:player:1 options act,wait",
            "none",
        )

        // When
        val actual = (listOf(start) + game.answering(start, "0", "act", "block", "act")).map { it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each turn of a fight the player waits through stops on the decision that comes next`() {
        // Given
        val game = anArenaFight()
        val start = game.started("t")
        val expected = listOf(
            "scene scene:start options 0",
            "system turns:turn:player:2 options act,wait",
            "system turns:reaction:player options block,take",
            "system turns:turn:player:1 options act,wait",
            "system turns:reaction:player options block,take",
            "none",
        )

        // When
        val actual =
            (listOf(start) + game.answering(start, "0", "wait", "take", "wait", "take")).map { it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }
}
