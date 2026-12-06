package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Taking a tactic: the part of the turn it costs is spent and the tactic marks the creature until its next turn, under
// the option's name. Dash and Disengage are for moving, so the turn simply goes on; a Dodge with the action is done
// with it, as an attack is. The fighter on 5,5 and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER
private val ACTION = TurnChoice.Spending.Action
private val BONUS_ACTION = TurnChoice.Spending.BonusAction
private val NOTHING_NEXT = emptyList<Next<DndFrame, DndResume>>()

private fun theFighterBesideAGoblin() = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))

private fun aGoblinBesideTheFighter() = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

private fun aSwiftGoblinBesideTheFighter() =
    anArena(aSwiftGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

/** What [actor] taking [tactic] with [part] under the option named [source] gives. */
private fun tookIt(actor: ActorId, tactic: Tactic, part: Actor.Budget.Part, source: String) = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(actor, part)),
    Occurrence.Own(
        DndEvent.EffectAdded(
            actor,
            ActiveEffect(
                ActiveEffect.Source.of(source),
                actor,
                ActiveEffect.What.Took(tactic),
                ActiveEffect.Lasts.UntilCastersNextTurn,
            ),
        ),
    ),
)

class TacticTakenTest {
    @Test
    fun `the fighter dashing spends its action and is marked until its next turn, and its turn goes on`() {
        // Given
        val expected = tookIt(PLAYER, Tactic.Dash, Actor.Budget.Part.Action, "tactic:dash") to NOTHING_NEXT

        // When
        val actual = theFighterBesideAGoblin().taking(PLAYER, TurnChoice.Dash(30, ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter disengaging spends its action and is marked until its next turn, and its turn goes on`() {
        // Given
        val expected = tookIt(PLAYER, Tactic.Disengage, Actor.Budget.Part.Action, "tactic:disengage") to NOTHING_NEXT

        // When
        val actual = theFighterBesideAGoblin().taking(PLAYER, TurnChoice.Disengage(ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter dodging spends its action, then asks whether the fight is over and what follows the action`() {
        // Given
        val expected = tookIt(PLAYER, Tactic.Dodge, Actor.Budget.Part.Action, "tactic:dodge") to
            listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val actual = theFighterBesideAGoblin().taking(PLAYER, TurnChoice.Dodge(ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin disengaging with its bonus action spends that and is marked under the bonus option's name`() {
        // Given
        val expected =
            tookIt(GOBLIN, Tactic.Disengage, Actor.Budget.Part.BonusAction, "tactic:bonus-disengage") to NOTHING_NEXT

        // When
        val actual = aGoblinBesideTheFighter().taking(GOBLIN, TurnChoice.Disengage(BONUS_ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dashing with its bonus action spends that`() {
        // Given
        val expected = tookIt(GOBLIN, Tactic.Dash, Actor.Budget.Part.BonusAction, "tactic:bonus-dash") to NOTHING_NEXT

        // When
        val actual = aSwiftGoblinBesideTheFighter().taking(GOBLIN, TurnChoice.Dash(30, BONUS_ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dodging with its bonus action spends that and its turn simply goes on`() {
        // Given
        val expected = tookIt(GOBLIN, Tactic.Dodge, Actor.Budget.Part.BonusAction, "tactic:bonus-dodge") to NOTHING_NEXT

        // When
        val actual = aSwiftGoblinBesideTheFighter().taking(GOBLIN, TurnChoice.Dodge(BONUS_ACTION))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after dashing the fighter may move 60 feet`() {
        // Given
        val fight = theFighterBesideAGoblin()
        val dashed = fight.after(fight.taking(PLAYER, TurnChoice.Dash(30, ACTION)).first)
        val expected = listOf(moveOption(60), TurnChoice.Pass.option)

        // When
        val actual = dashed.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after dashing the fighter may walk to 322 squares`() {
        // Given
        val fight = theFighterBesideAGoblin()
        val dashed = fight.after(fight.taking(PLAYER, TurnChoice.Dash(30, ACTION)).first)
        val expected = 322

        // When
        val actual = when (val asked = dashed.taking(PLAYER, TurnChoice.Move(60)).second.single()) {
            is Next.Ask -> asked.decision.options.size - 1
            is Next.Run -> 0
        }

        // Then
        assertEquals(expected, actual)
    }
}
