package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that deals more damage at the end of the target's next turn, as SRD 5.2.1 prints Vitriolic Sphere's,
// which the black dragons cast. The ruiner's Acid Ball (FailureFixture, monster:2): 1d4, half on a success, 2d4 later.

private const val ACID_BALL = 2

private fun theAcidThrown(): DndState = theRuinFacing(A_RUINER, aCompanionOf(A_SHRUB))

private fun acid(amount: Int) = DndEvent.Damaged(ALLY, amount, critical = false, massive = false, type = DamageType.Acid)

private val SPENT = DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.Action)

private val THE_ACID = ActiveEffect(
    ActiveEffect.Source.ofPrinted(ACID_BALL), THE_RUIN,
    ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(DiceExpression.of("2d4"), DamageType.Acid)),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ALLY, 1, atItsTurnEnd = true),
)

/** The companion on its turn, the later damage waiting for its end, concentrating on Bless with [hp] Hit Points. */
private fun theCompanionBurningAsItConcentrates(hp: Int = 30): DndState =
    theRuinFacing(A_RUINER, aCompanionOf(A_SHRUB).copy(hp = hp, effects = listOf(THE_ACID), concentratingOn = BLESSING)).atTurnOf(ALLY)

class FailedSaveLaterDamageTest {
    @Test
    fun `a failure takes the damage and is left the later damage`() {
        // Given
        val expected = listOf(SPENT, aSave(ALLY, Ability.Dexterity, 13, 5, 5), acid(3), DndEvent.EffectAdded(ALLY, THE_ACID))

        // When
        val actual = theAcidThrown().ruinedBy(ACID_BALL, ALLY, 3, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success takes half the damage and nothing later`() {
        // Given
        val expected = listOf(SPENT, aSave(ALLY, Ability.Dexterity, 13, 15, 15), acid(1))

        // When
        val actual = theAcidThrown().ruinedBy(ACID_BALL, ALLY, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the later damage is rolled as the targets turn ends, once`() {
        // Given: the 2d4 show 2 and 4
        val burning = theAcidThrown().let { it.afterAll(it.ruinedBy(ACID_BALL, ALLY, 3, 5)) }.atTurnOf(ALLY)
        val expected = listOf(6, 0)

        // When
        val first = burning.endingTheTurn(2, 4)
        val second = burning.afterAll(first).atTurnOf(ALLY, round = 2).endingTheTurn()
        val actual = listOf(first, second).map { events -> events.filterIsInstance<DndEvent.Damaged>().sumOf { it.amount } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the later damage dealt ends nothing another creature's action printed at the same place left`() {
        // Given
        val poisoned = ActiveEffect(ActiveEffect.Source.ofPrinted(ACID_BALL), GOBLIN, ActiveEffect.What.Has(Condition.Poisoned), ActiveEffect.Lasts.UntilEnded)
        val burning = theAcidThrown().let { it.afterAll(it.ruinedBy(ACID_BALL, ALLY, 3, 5) + DndEvent.EffectAdded(ALLY, poisoned)) }.atTurnOf(ALLY)
        val expected = listOf(poisoned)

        // When
        val actual = burning.afterAll(burning.endingTheTurn(2, 4)).actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature concentrating saves to keep its spell through the later damage`() {
        // Given: the 2d4 show 2 and 4, then the save a 9, one short of DC 10
        val burning = theCompanionBurningAsItConcentrates()
        val expected = listOf(
            acid(6), DndEvent.EffectRanOut(ALLY, THE_ACID), aSave(ALLY, Ability.Constitution, 10, 9, 9),
            DndEvent.ConcentrationEnded(ALLY), DndEvent.TurnAdvanced,
        )

        // When
        val actual = burning.endingTheTurn(2, 4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature the later damage drops stops concentrating, no save made`() {
        // Given
        val burning = theCompanionBurningAsItConcentrates(hp = 6)
        val expected = true to null

        // When
        val actual = burning.afterAll(burning.endingTheTurn(2, 4)).actors.getValue(ALLY).let { it.isDown to it.concentratingOn }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save to keep concentration comes before the look at the fight`() {
        // Given: the 2d4 show 2 and 4
        val burning = theCompanionBurningAsItConcentrates()
        val expected = listOf(DndFrame.ConcentrationSave(ALLY, Dc.of(10)), DndFrame.CheckCombatEnd)

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TurnEndDamage(ALLY, THE_ACID.source), burning, ScriptedDice(listOf(2, 4))).next.map {
            when (it) {
                is Next.Run -> it.frame
                is Next.Ask -> error("Later damage asks nothing")
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
