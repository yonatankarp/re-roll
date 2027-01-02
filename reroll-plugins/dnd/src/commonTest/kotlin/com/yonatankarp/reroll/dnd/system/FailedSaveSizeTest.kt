package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that gives its condition only to a creature of a size or smaller, as SRD 5.2.1 prints the gladiator's
// Shield Bash and the giant ape's Boulder Toss. The Bash (FailureFixture, monster:3) and the Trip (monster:5) on
// a companion.

private const val BASH = 3
private const val TRIP = 5

private fun bashed(statBlock: ContentId): List<DndEvent> =
    theRuinFacing(A_BREATHER_OF_STONE, aCompanionOf(statBlock)).ruinedBy(BASH, ALLY, 3, 5)

// The Bash's d4 showing 3, then the save failed on a 5.
private val BASHED = listOf(
    DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.Action), aSave(ALLY, Ability.Strength, 13, 5, 5),
    DndEvent.Damaged(ALLY, 3, critical = false, massive = false, type = DamageType.Bludgeoning),
)

class FailedSaveSizeTest {
    @Test
    fun `a medium creature failing against the bash is hurt and knocked prone`() {
        // Given
        val prone = ActiveEffect(
            ActiveEffect.Source.ofPrinted(BASH), THE_RUIN, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded,
            ActiveEffect.RunsOut(THE_RUIN, 11),
        )
        val expected = BASHED + DndEvent.EffectAdded(ALLY, prone)

        // When
        val actual = bashed(A_SHRUB)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a large creature failing against the bash is hurt and keeps its feet`() {
        // Given
        val expected = BASHED

        // When
        val actual = bashed(A_LARGE_CONSTRUCT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that could only trip a creature is not forced on one too large to trip`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(A_SHRUB, A_LARGE_CONSTRUCT).map { statBlock ->
            val fight = theRuinFacing(A_BREATHER_OF_STONE, aCompanionOf(statBlock))
            fight.actors.getValue(THE_RUIN).saveActions(fight, ARENA_RULEBOOK).any { it.action == KnownAction.Id.Printed(TRIP) && it.target == ALLY }
        }

        // Then
        assertEquals(expected, actual)
    }
}
