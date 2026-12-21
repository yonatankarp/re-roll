package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.ACT
import com.yonatankarp.reroll.run.fixtures.Bout
import com.yonatankarp.reroll.run.fixtures.Fought
import com.yonatankarp.reroll.run.fixtures.MONSTER
import com.yonatankarp.reroll.run.fixtures.Move
import com.yonatankarp.reroll.run.fixtures.Policed
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.aRunInTheArena
import com.yonatankarp.reroll.run.fixtures.anArenaFightWithACompanion
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.reactionOf
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

private val COMPANION = ActorId("companion-1")
private val THE_FIGHTERS = listOf(ActorId.PLAYER, COMPANION, MONSTER)
private val THE_COMPANION = listOf(COMPANION)

// A fight in the arena under the skirmish, with one companion beside the player: the companion's turn comes between
// the player's and the monster's, and the skirmish's policy answers it, rolling a d6. Each answer the policy gives in
// a turn comes after work that rolled and changed the fight.
class PolicyCompanionTest {
    // From t: the player attacks and the monster blocks; the companion's turn is asked for over the rest of the choice
    // and its policy rolls to attack; the companion's blow waits on top for the monster's reaction, answered after
    // the rolls before it; the monster waits on its turn, having blocked twice.
    @Test
    fun `a companions turn is answered by the rule systems policy with the dice the work before left`() {
        // Given
        val game = anArenaFightWithACompanion()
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
            rolled(RngState(-158663662, 1734113406, 928746418, -1315871171), 6 to 5),
            pushed(Stacked.System(Move.Act(COMPANION, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(MONSTER))),
            rolled(RngState(1735382594, -231216830, -2051029442, -1315871170), 6 to 3),
            popped,
            pushed(Stacked.System(Move.Reacted(MONSTER, true))),
            popped,
            rolled(RngState(-229707082, -1279395794, -754328134, -1315871169), 6 to 2),
            system(Occurrence.Own(Fought.Blocked)),
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, false))),
            popped,
            system(Occurrence.Own(Fought.NextActor)),
        )

        // When
        val actual = game.answering(start, "0", "act").last().events

        // Then
        assertEquals(expected, actual)
    }

    // The same fight from t: the monster's reaction to the companion's blow is handed the fight after the first blow
    // was blocked and the turn passed on.
    @Test
    fun `the rule systems policy is handed each decision with the fight as the work before it left it`() {
        // Given
        val skirmish = Skirmish()
        val game = anArenaFightWithACompanion(skirmish)
        val start = game.started("t")
        val expected = listOf(
            Policed("turns:reaction:monster", Bout(THE_FIGHTERS, 0, 2, 0, 0, THE_COMPANION), 6),
            Policed("turns:turn:companion-1:2", Bout(THE_FIGHTERS, 1, 2, 1, 0, THE_COMPANION), 6),
            Policed("turns:reaction:monster", Bout(THE_FIGHTERS, 1, 2, 1, 0, THE_COMPANION), 4),
            Policed("turns:turn:monster:2", Bout(THE_FIGHTERS, 2, 2, 2, 0, THE_COMPANION), null),
        )

        // When
        game.answering(start, "0", "act")
        val actual = skirmish.policed

        // Then
        assertEquals(expected, actual)
    }

    // A fight under way with nothing stacked, the player's turn due: after the monster blocks the player's blow, the
    // companion's turn is asked for with nothing stacked, and its policy rolls on where the blow's rolls left the dice.
    @Test
    fun `a companions turn asked for with nothing stacked is answered with the dice the work before left`() {
        // Given
        val game = anArenaFightWithACompanion()
        val underWay = aRunInTheArena(bout = Bout(THE_FIGHTERS, 0, 1, 0, 0, THE_COMPANION))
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
            rolled(RngState(282844863, -256024778, 2126364802, 631434414), 6 to 0),
            pushed(Stacked.System(Move.Act(COMPANION, false))),
            popped,
            system(Occurrence.Own(Fought.NextActor)),
            pushed(Stacked.System(Move.Act(MONSTER, true))),
            popped,
            pushed(Stacked.Waiting(reactionOf(ActorId.PLAYER))),
        )

        // When
        val actual = when (val step = game.step(underWay, Input.Answer("turns:turn:player:1", ACT))) {
            is Step.Taken -> step.turn.events
            is Step.Refused -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }
}
