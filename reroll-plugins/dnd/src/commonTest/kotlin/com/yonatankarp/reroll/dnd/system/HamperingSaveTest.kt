package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save whose failure hampers, and one it forces with its Bonus Action: the hamperer (FailureFixture), its
// turn, facing a companion 20 feet off whose saves add nothing, against DC 13.

private const val BREATH = 0
private const val CLOUD = 1
private const val MOAN = 2

private fun theHamperer(companion: Actor = aCompanionOf(A_LARGE_CONSTRUCT)): DndState = theRuinFacing(A_HAMPERER, companion)

/** What the hamperer's action printed at [place] leaves of [modifier] until the end of the companion's next turn. */
private fun left(place: Int, modifier: Modifier, endsWith: Condition? = null) = DndEvent.EffectAdded(
    ALLY,
    ActiveEffect(
        ActiveEffect.Source.ofPrinted(place), THE_RUIN, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilEnded,
        ActiveEffect.RunsOut(ALLY, 1, atItsTurnEnd = true), endsWith = endsWith,
    ),
)

private fun List<DndEvent>.effects(): List<DndEvent> = filterIsInstance<DndEvent.EffectAdded>()

/** The hamperer's save actions offered, each as its place and its target. */
private fun DndState.saves(): List<String> =
    checkNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun DndState.chosenByTheRules(): String =
    ARENA_RULES.policy(checkNotNull(ARENA_RULES.nextDecision(this)), this, noDice()).value

/** The hamperer's turn with [budget] left, the player alone facing it 20 feet off. */
private fun theHampererWith(budget: Actor.Budget): DndState = theHampererBesideThePlayer(theRuin(A_HAMPERER).copy(budget = budget))

class HamperingSaveTest {
    @Test
    fun `a failure against the breath leaves no reactions, one action or bonus action and half the speed until its next turn ends`() {
        // Given
        val expected = listOf(
            left(BREATH, Modifier.NoReactions), left(BREATH, Modifier.OneActionOrBonusAction), left(BREATH, Modifier.HalfSpeed),
        )

        // When
        val actual = theHamperer().ruinedBy(BREATH, ALLY, 12).effects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success against the breath leaves nothing`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theHamperer().ruinedBy(BREATH, ALLY, 13).effects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `all a breath left ends once, with the companion's turn`() {
        // Given
        val breathedOn = theHamperer().let { it.afterAll(it.ruinedBy(BREATH, ALLY, 12)) }.atTurnOf(ALLY)
        val expected = listOf(DndEvent.EffectEnded(ALLY, ActiveEffect.Source.ofPrinted(BREATH), THE_RUIN))

        // When
        val actual = breathedOn.endingTheTurn().filterIsInstance<DndEvent.EffectEnded>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cloud poisons, and hampers only while it does`() {
        // Given
        val expected = listOf(Modifier.NoReactions, Modifier.OneActionOrBonusAction).map { left(CLOUD, it, endsWith = Condition.Poisoned) }

        // When
        val actual = theHamperer().ruinedBy(CLOUD, ALLY, 12).effects().drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that can't be poisoned is offered the breath but not the cloud`() {
        // Given
        val expected = listOf("monster:$BREATH|${ALLY.value}", "monster:$MOAN|${ALLY.value}")

        // When
        val actual = theHamperer(aCompanionOf(THE_UNPOISONED)).saves().filter { it.endsWith(ALLY.value) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cloud that catches a creature that can't be poisoned leaves nothing on it`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theHamperer(aCompanionOf(THE_UNPOISONED)).ruinedBy(CLOUD, ALLY, 1).effects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the moan costs the bonus action`() {
        // Given
        val expected = DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.BonusAction)

        // When
        val actual = theHamperer().ruinedBy(MOAN, ALLY, 1).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent only the moan is left to it, and with its bonus action spent all but the moan`() {
        // Given
        val expected = listOf(setOf(MOAN), setOf(BREATH, CLOUD))

        // When
        val actual = listOf(ACTION_SPENT, BONUS_ACTION_SPENT).map { budget ->
            theHampererWith(budget).saves().map { it.substringAfter(":").substringBefore("|").toInt() }.toSet()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster moans before it uses its action`() {
        // Given
        val expected = "monster:$MOAN|${ActorId.PLAYER.value}"

        // When
        val actual = theHampererBesideThePlayer().chosenByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster that can take only one of the two uses its action`() {
        // Given
        val expected = "monster:$BREATH|${ActorId.PLAYER.value}"

        // When
        val actual = theHampererBesideThePlayer(theRuin(A_HAMPERER).hampered(Modifier.OneActionOrBonusAction)).chosenByTheRules()

        // Then
        assertEquals(expected, actual)
    }
}

/** The [hamperer]'s turn, the player alone facing it 20 feet off. */
private fun theHampererBesideThePlayer(hamperer: Actor = theRuin(A_HAMPERER)): DndState =
    anArena(hamperer to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5))
