package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Cunning Action, from the rogue's second level: Dash, Disengage or Hide as a Bonus Action, offered before the action's
// tactics, and its turn kept open while its Bonus Action is left. The rogue on 5,15 with its shortbow, a goblin warrior
// on 5,4, the rogue's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val SHOOT_THE_GOBLIN = attackOption("weapon:srd52:item/shortbow", GOBLIN, "unhurt")

/** [rogue] on 5,15 and a goblin warrior, with [goblinEffects] on it, on 5,4. */
private fun aGoblinFar(rogue: Actor, vararg goblinEffects: ActiveEffect): DndState =
    anArena(rogue to Square(5, 15), aGoblin(effects = goblinEffects.toList()) to Square(5, 4))

private fun aLevelTwoRogue(budget: Actor.Budget = Actor.Budget.Whole, vararg effects: ActiveEffect) =
    aRogue(A_LEVEL_TWO_ROGUE, effects.toList()).copy(budget = budget)

class CunningActionTest {
    @Test
    fun `a level one rogue has no bonus action tactics`() {
        // Given
        val expected = listOf(SHOOT_THE_GOBLIN, moveOption(30), dashOption(), DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS)

        // When
        val actual = aGoblinFar(aRogue()).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two rogue may dash or disengage with its bonus action before the action's tactics`() {
        // Given
        val expected = listOf(
            SHOOT_THE_GOBLIN, moveOption(30), bonusDashOption(), BONUS_DISENGAGE_OPTION, dashOption(), DODGE_OPTION,
            DISENGAGE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFar(aLevelTwoRogue()).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two rogue unseen by a blinded goblin may hide with its bonus action too`() {
        // Given
        val blinded = given(Condition.Blinded, by = PLAYER)
        val expected = listOf(
            SHOOT_THE_GOBLIN, moveOption(30), bonusDashOption(), BONUS_DISENGAGE_OPTION, BONUS_HIDE_OPTION, dashOption(),
            DODGE_OPTION, DISENGAGE_OPTION, HIDE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFar(aLevelTwoRogue(), blinded).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with its bonus action spent has no cunning action`() {
        // Given
        val expected = listOf(SHOOT_THE_GOBLIN, moveOption(30), dashOption(), DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS)

        // When
        val actual = aGoblinFar(aLevelTwoRogue(BONUS_ACTION_SPENT)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with its action spent may still dash or disengage with its bonus action`() {
        // Given
        val expected = listOf(moveOption(30), bonusDashOption(), BONUS_DISENGAGE_OPTION, PASS)

        // When
        val actual = aGoblinFar(aLevelTwoRogue(ACTION_SPENT)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled rogue may disengage with its bonus action but not dash`() {
        // Given
        val grappled = aLevelTwoRogue(Actor.Budget.Whole, given(Condition.Grappled, by = GOBLIN))
        val expected = listOf(
            SHOOT_THE_GOBLIN, BONUS_DISENGAGE_OPTION, DODGE_OPTION, escapeOption(GOBLIN, 9), DISENGAGE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFar(grappled).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue that disengaged this turn may not disengage again with its bonus action`() {
        // Given
        val disengaged = aLevelTwoRogue(Actor.Budget.Whole, tookThe(Tactic.Disengage, by = PLAYER))
        val expected = listOf(
            SHOOT_THE_GOBLIN, moveOption(30), bonusDashOption(), dashOption(), DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFar(disengaged).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned rogue may only end its turn`() {
        // Given
        val stunned = aLevelTwoRogue(Actor.Budget.Whole, given(Condition.Stunned, by = GOBLIN))
        val expected = listOf(PASS)

        // When
        val actual = aGoblinFar(stunned).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with two rogue levels has cunning action after second wind`() {
        // Given
        val fighter = aRogue(fighterPregenWith(CHAMPION, fighterLevels = 1, rogueLevels = 2).built())
        val expected = listOf(
            SHOOT_THE_GOBLIN, SECOND_WIND_OPTION, moveOption(30), bonusDashOption(), BONUS_DISENGAGE_OPTION,
            dashOption(), DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFar(fighter).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue dashing with its bonus action spends that and is marked under the bonus option's name`() {
        // Given
        val dashed = ActiveEffect(
            ActiveEffect.Source.of("tactic:bonus-dash"), PLAYER, ActiveEffect.What.Took(Tactic.Dash),
            ActiveEffect.Lasts.UntilCastersNextTurn,
        )
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, dashed)),
        )

        // When
        val actual = aGoblinFar(aLevelTwoRogue()).taking(PLAYER, TurnChoice.Dash(30, TurnChoice.Spending.BonusAction)).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two rogue's turn goes on with its bonus action left and nowhere to move`() {
        // Given
        val skirmish = aSkirmish(aLevelTwoRogue(ACTION_SPENT))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = skirmish.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level one rogue's turn ends with its bonus action left and nowhere to move`() {
        // Given
        val skirmish = aSkirmish(aRogue().copy(budget = ACTION_SPENT))
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = skirmish.running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }
}
