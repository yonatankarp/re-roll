package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.STEADY_AIM
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Steady Aim, from the rogue's third level: with its Bonus Action and before it has moved this turn, the rogue gives
// its next attack Advantage and can't move until its turn ends. The level 3 rogue on 5,15 with its shortbow, a goblin
// warrior on 5,4, the rogue's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val SHOOT_THE_GOBLIN = attackOption("weapon:srd52:item/shortbow", GOBLIN, "unhurt")
private val STEADY_AIM_OPTION = Option(Option.Id("feature:srd52:feature/steady-aim:0|player"), "Steady Aim")
private val AIMING = DndFrame.TakeAction(PLAYER, TurnChoice.UseFeature(PLAYER, STEADY_AIM.id, 0, "Steady Aim"))
private val AIMED_SOURCE = ActiveEffect.Source.of("feature:srd52:feature/steady-aim:0")

/** What Steady Aim leaves on the rogue until its turn ends. */
private fun aimed(modifier: Modifier) =
    ActiveEffect(AIMED_SOURCE, PLAYER, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersTurnEnds)

private val AIMED = listOf(aimed(Modifier.AdvantageOnItsNextAttack), aimed(Modifier.CannotMove))

/** A level 3 rogue with [budget] left and [effects] on it, on 5,15, and a goblin warrior on 5,4. */
private fun aGoblinFarFromTheRogue(budget: Actor.Budget = Actor.Budget.Whole, vararg effects: ActiveEffect): DndState =
    anArena(aRogue(A_LEVEL_THREE_ROGUE, effects.toList()).copy(budget = budget) to Square(5, 15), aGoblin() to Square(5, 4))

/** The same fight once the rogue has taken Steady Aim. */
private fun DndState.aimed(): DndState = after(running(AIMING).events)

class SteadyAimTest {
    @Test
    fun `a level three rogue may take steady aim after its attacks and before moving`() {
        // Given
        val expected = listOf(
            SHOOT_THE_GOBLIN, STEADY_AIM_OPTION, moveOption(30), bonusDashOption(), BONUS_DISENGAGE_OPTION, dashOption(),
            DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS,
        )

        // When
        val actual = aGoblinFarFromTheRogue().offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue that has moved this turn may not take steady aim`() {
        // Given
        val moved = aGoblinFarFromTheRogue().standing(PLAYER, Square(5, 15), moved = 5)
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(moved)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with its action spent may still take steady aim`() {
        // Given
        val expected = listOf(STEADY_AIM_OPTION.id.value)

        // When
        val actual = featuresOffered(aGoblinFarFromTheRogue(ACTION_SPENT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with its bonus action spent may not take steady aim`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aGoblinFarFromTheRogue(BONUS_ACTION_SPENT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two rogue has no steady aim`() {
        // Given
        val fight = anArena(aRogue(A_LEVEL_TWO_ROGUE) to Square(5, 15), aGoblin() to Square(5, 4))
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `steady aim spends the bonus action and leaves advantage and no moving until the turn ends`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))) +
            AIMED.map { Occurrence.Own(DndEvent.EffectAdded(PLAYER, it)) } to
            listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val actual = aGoblinFarFromTheRogue().running(AIMING).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aimed rogue may neither move nor dash`() {
        // Given
        val expected = listOf(SHOOT_THE_GOBLIN, DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS)

        // When
        val actual = aGoblinFarFromTheRogue().aimed().offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone rogue that aimed may not stand up`() {
        // Given
        val prone = aGoblinFarFromTheRogue(Actor.Budget.Whole, given(Condition.Prone, by = GOBLIN))
        val expected = listOf(SHOOT_THE_GOBLIN, DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS)

        // When
        val actual = prone.aimed().offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the aimed attack has advantage and ends both of steady aim's effects`() {
        // Given: 4 and 12 on the two d20s, 12 kept, plus 5 against the goblin's Armor Class of 15
        val expected = Attacked(
            listOf(
                reported(PLAYER, SHORTBOW, 12, 17, GOBLIN, 15, AttackOutcome.Hit(critical = false)),
                Occurrence.Own(DndEvent.EffectEnded(PLAYER, AIMED_SOURCE, null)),
            ),
            listOf(4, 12),
        )

        // When
        val actual = attacked(aGoblinFarFromTheRogue().aimed(), PLAYER, SHORTBOW, GOBLIN, 4, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the aimed attack is rolled the rogue may move again`() {
        // Given
        val aimed = aGoblinFarFromTheRogue().aimed()
        val shot = aimed.after(attacked(aimed, PLAYER, SHORTBOW, GOBLIN, 4, 12).events)
        val expected = listOf(SHOOT_THE_GOBLIN, moveOption(30), dashOption(), DODGE_OPTION, DISENGAGE_OPTION, studyOption(GOBLIN), PASS)

        // When
        val actual = shot.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `steady aim's effects end with the rogue's turn`() {
        // Given
        val aimed = aGoblinFarFromTheRogue().aimed()
        val expected = emptyList<ActiveEffect>()

        // When
        val ended = aimed.after(aimed.running(DndFrame.EndTurn).events)
        val actual = ended.actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }
}
