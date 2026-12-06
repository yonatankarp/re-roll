package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.fixtures.ACT
import com.yonatankarp.reroll.run.fixtures.Bout
import com.yonatankarp.reroll.run.fixtures.Fought
import com.yonatankarp.reroll.run.fixtures.MONSTER
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.Policed
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.aRunInTheArena
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val THE_PLAYER_AND_THE_MONSTER = listOf(ActorId.PLAYER, MONSTER)

/** The turn an answer that is taken settles to. */
private fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>
Step<S, F, R, E, V>.turn(): Turn<S, F, R, E, V> = when (this) {
    is Step.Taken -> turn
    is Step.Refused -> error("The answer was refused: $this")
}

// A fight in the arena already under way, with nothing stacked: the story is done with the choice, and the player's
// turn is due. The player attacks, and the monster's answers come from the policy with nothing under them.
class PolicyNothingStackedTest {
    @Test
    fun `a decision the rule system asks for with nothing stacked is answered by its policy with nothing taken off`() {
        // Given
        val game = anArenaFight()
        val underWay = aRunInTheArena(bout = Bout(THE_PLAYER_AND_THE_MONSTER, 0, 1, 0, 0))
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(-1404412698, 1733905483, -1400287932, 631434412), 6 to 4),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, true))),
            popped,
            rolled(RngState(1735057645, 282310500, -505665786, 631434413), 6 to 5),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = game.step(underWay, Input.Answer("turns:turn:player:1", ACT)).turn().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule systems policy is handed the fight as it stands with nothing stacked`() {
        // Given
        val skirmish = Skirmish()
        val underWay = aRunInTheArena(bout = Bout(THE_PLAYER_AND_THE_MONSTER, 0, 1, 0, 0))
        val expected = listOf(
            Policed("turns:reaction:monster", Bout(THE_PLAYER_AND_THE_MONSTER, 0, 1, 0, 0), 5),
            Policed("turns:turn:monster:1", Bout(THE_PLAYER_AND_THE_MONSTER, 1, 1, 1, 0), null),
        )

        // When
        val actual = anArenaFight(skirmish).step(underWay, Input.Answer("turns:turn:player:1", ACT)).let {
            skirmish.policed
        }

        // Then
        assertEquals(expected, actual)
    }

    // Three blows have hit before, and a fourth when the player takes the monster's: its roll of two to meet the
    // player's next attack is no higher, so it takes the blow.
    @Test
    fun `the monster takes a blow when its roll comes no higher than the blows that have hit`() {
        // Given
        val game = anArenaFight()
        val hurt = game.step(
            aRunInTheArena(bout = Bout(THE_PLAYER_AND_THE_MONSTER, 0, 2, 0, 3)),
            Input.Answer("turns:turn:player:2", ACT),
        ).turn()
        val expected = listOf(
            pushed(Stacked.System(Move.Act(ActorId.PLAYER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(-255524455, 1957414034, 931922523, 631434415), 6 to 1),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, false))),
            popped,
            rolled(RngState(1955697008, -202631885, -696605606, 631434416), 6 to 2),
            system(Occurrence.Own(Fought.Hit)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = game.answering(hurt, "take", "act").last().events

        // Then
        assertEquals(expected, actual)
    }
}
