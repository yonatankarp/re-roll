package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.monkPregen
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS_DIE
import com.yonatankarp.reroll.dnd.feature.MONKS_FOCUS
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Monk's Focus spent on tactics: Patient Defense Disengages and Dodges, Step of the Wind Disengages and Dashes, each
// with the Bonus Action and one Focus Point, offered while the monk has one and a tactic left to take. The monk, with
// two Focus Points, as the player beside a goblin.

private val PLAYER = ActorId.PLAYER

private val A_FOCUSED_MONK = monkPregen(
    characterClass = characterClass(
        "srd52:class/monk",
        grants = mapOf(Level.of(1) to listOf(MARTIAL_ARTS, MONKS_FOCUS)),
        scaling = mapOf(Level.of(1) to mapOf(MARTIAL_ARTS_DIE to 6)),
    ),
).built()

private fun theFocusedMonk(spent: Int = 0, effects: List<ActiveEffect> = emptyList()): DndState = aSkirmish(
    thePlayer(SRD_MONK, effects = effects).copy(
        build = A_FOCUSED_MONK,
        spent = if (spent > 0) usesSpent("focus-points" to spent) else Actor.Spent.Nothing,
    ),
)

private fun focusOptions(fight: DndState): List<String> =
    checkNotNull(THE_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it.startsWith("feature:${MONKS_FOCUS.id}") }

private fun focusOption(activation: Int) = "feature:${MONKS_FOCUS.id}:$activation|${PLAYER.value}"

private fun using(activation: Int, label: String) = DndFrame.TakeAction(
    PLAYER, TurnChoice.UseFeature(PLAYER, MONKS_FOCUS.id, activation, "Monk's Focus ($label)"),
)

private val BONUS_ACTION_USED = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

private val A_POINT_SPENT = Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("focus-points"), 1))

/** The mark [tactic] taken with the Bonus Action leaves on the monk until its next turn. */
private fun takenWithTheBonusAction(tactic: Tactic) = ActiveEffect(
    ActiveEffect.Source.ofTactic(TurnChoice.Spending.BonusAction.word(tactic)), PLAYER, ActiveEffect.What.Took(tactic),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

private fun tookWithTheBonusAction(tactic: Tactic) = Occurrence.Own(DndEvent.EffectAdded(PLAYER, takenWithTheBonusAction(tactic)))

class MonksFocusTest {
    @Test
    fun `patient defense with a focus point disengages and dodges`() {
        // Given
        val fight = theFocusedMonk()
        val expected = listOf(BONUS_ACTION_USED, A_POINT_SPENT, tookWithTheBonusAction(Tactic.Disengage), tookWithTheBonusAction(Tactic.Dodge))

        // When
        val actual = fight.running(using(0, "Patient Defense")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `step of the wind with a focus point dashes and disengages`() {
        // Given
        val fight = theFocusedMonk()
        val expected = listOf(BONUS_ACTION_USED, A_POINT_SPENT, tookWithTheBonusAction(Tactic.Dash), tookWithTheBonusAction(Tactic.Disengage))

        // When
        val actual = fight.running(using(1, "Step of the Wind")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `both are offered while a focus point is left`() {
        // Given
        val fight = theFocusedMonk(spent = 1)
        val expected = listOf(focusOption(0), focusOption(1))

        // When
        val actual = focusOptions(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `neither is offered with no focus point left`() {
        // Given
        val fight = theFocusedMonk(spent = 2)
        val expected = emptyList<String>()

        // When
        val actual = focusOptions(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `patient defense is not offered once the monk has disengaged and dodged, while a dash still is`() {
        // Given
        val taken = listOf(takenWithTheBonusAction(Tactic.Disengage), takenWithTheBonusAction(Tactic.Dodge))
        val fight = theFocusedMonk(effects = taken)
        val expected = listOf(focusOption(1))

        // When
        val actual = focusOptions(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `patient defense is still offered once the monk has only disengaged`() {
        // Given
        val taken = listOf(takenWithTheBonusAction(Tactic.Disengage))
        val fight = theFocusedMonk(effects = taken)
        val expected = listOf(focusOption(0), focusOption(1))

        // When
        val actual = focusOptions(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion weighs spending a focus point on tactics at nothing`() {
        // Given
        val fight = theFocusedMonk()
        val monk = fight.actors.getValue(PLAYER)
        val expected = listOf(0.0, 0.0)

        // When
        val actual = listOf(0, 1).map { Judge(fight, monk, SRD_RULEBOOK).worth(monk, using(it, "").choice) }

        // Then
        assertEquals(expected, actual)
    }
}
