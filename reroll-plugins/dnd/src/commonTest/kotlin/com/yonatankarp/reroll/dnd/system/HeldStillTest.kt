package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that holds its target still while it has a condition, as SRD 5.2.1 prints Hypnotic Pattern, which the
// incubus casts: Charmed for 1 minute while the caster concentrates, and Incapacitated with a Speed of 0 while Charmed.
// The ruiner's Pattern (FailureFixture, monster:5) on a companion.

private const val PATTERN = 5
private const val ACID_BALL = 2

private val THE_PATTERNS = ActiveEffect.Source.ofPrinted(PATTERN)

private fun patterned(what: ActiveEffect.What, endsWith: Condition? = null) = DndEvent.EffectAdded(
    ALLY,
    ActiveEffect(
        THE_PATTERNS, THE_RUIN, what, ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_RUIN, 11),
        endsOnDamage = true, shaken = true, endsWith = endsWith,
    ),
)

private fun thePatternSeen(): DndState = theRuinFacing(A_RUINER, aCompanionOf(A_SHRUB))

private fun theEntranced(): DndState = thePatternSeen().let { it.afterAll(it.ruinedBy(PATTERN, ALLY, 5)) }

private fun DndState.speedOfTheCompanion(): Int = actors.getValue(ALLY).walkSpeed(ARENA_RULEBOOK)

class HeldStillTest {
    @Test
    fun `a failure against the pattern charms, incapacitates and stops its target while the caster concentrates`() {
        // Given
        val expected = listOf(
            DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.Action), DndEvent.ConcentrationStarted(THE_RUIN, THE_PATTERNS),
            aSave(ALLY, Ability.Wisdom, 13, 5, 5),
            patterned(ActiveEffect.What.Has(Condition.Charmed)),
            patterned(ActiveEffect.What.Has(Condition.Incapacitated), endsWith = Condition.Charmed),
            patterned(ActiveEffect.What.Changes(Modifier.CannotMove), endsWith = Condition.Charmed),
        )

        // When
        val actual = thePatternSeen().ruinedBy(PATTERN, ALLY, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its speed is 0 while charmed, and its own again once damage has ended the charm`() {
        // Given
        val entranced = theEntranced().atTurnOf(THE_RUIN, round = 2)
        val expected = listOf(0, 30)

        // When
        val hurt = entranced.afterAll(entranced.ruinedBy(ACID_BALL, ALLY, 1, 5))
        val actual = listOf(entranced, hurt).map { it.speedOfTheCompanion() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to the charm that an area's pattern catches is left nothing, its speed its own`() {
        // Given
        val caught = theRuinFacing(A_RUINER, aCompanionOf(THE_UNCHARMED))
        val ruiner = caught.actors.getValue(THE_RUIN)
        val save = checkNotNull(ruiner.saveActionOf(KnownAction.Id.Printed(PATTERN), ARENA_RULEBOOK)).save
        val expected = emptyList<DndEvent>()

        // When
        val actual = caught.leftBy(ruiner, PATTERN, save, ALLY, ARENA_RULEBOOK).first.values.flatten()

        // Then
        assertEquals(expected, actual)
    }
}
