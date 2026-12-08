package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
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

// Rage ends early when the barbarian is Incapacitated or down, as the fight is looked at; nothing else it is under ends
// with it. The barbarian beside a goblin (a cleric beside it when it is down, so the fight goes on), in the third round.

private val PLAYER = ActorId.PLAYER

private val RAGE_ENDED = Occurrence.Own(DndEvent.EffectEnded(PLAYER, RAGE_SOURCE, PLAYER))

private fun having(condition: Condition) =
    ActiveEffect(ActiveEffect.Source.of("spell:hold"), GOBLIN, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded)

private fun looked(barbarian: Actor): List<Occurrence<DndEvent>> =
    aGoblinBesideTheBarbarian(barbarian).inRound(3).running(DndFrame.CheckCombatEnd).events

private fun DndState.lookedAt() = running(DndFrame.CheckCombatEnd).events

class RageIncapacitatedTest {
    @Test
    fun `a stunned barbarian's rage ends`() {
        // Given
        val expected = listOf(RAGE_ENDED)

        // When
        val actual = looked(aBarbarian(*(raged(103) + having(Condition.Stunned)).toTypedArray()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian stunned before it raged loses its rage`() {
        // Given
        val expected = listOf(RAGE_ENDED)

        // When
        val actual = looked(aBarbarian(*(listOf(having(Condition.Stunned)) + raged(103)).toTypedArray()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated barbarian blessed and dodging loses only its rage`() {
        // Given
        val dodging = ActiveEffect(ActiveEffect.Source.of("tactic:dodge"), PLAYER, ActiveEffect.What.Took(Tactic.Dodge), ActiveEffect.Lasts.UntilCastersNextTurn)
        val effects = listOf(BLESSED_BY_A_CLERIC) + raged(103) + having(Condition.Incapacitated) + dodging
        val expected = listOf(RAGE_ENDED)

        // When
        val actual = looked(aBarbarian(*effects.toTypedArray()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a downed barbarian's rage ends`() {
        // Given
        val downed = aBarbarian(*raged(103).toTypedArray()).copy(hp = 0)
        val fight = anArena(downed to Square(5, 5), aGoblin() to Square(5, 4), aCompanion(ActorId("c1"), SRD_CLERIC) to Square(6, 6))
        val expected = listOf(RAGE_ENDED)

        // When
        val actual = fight.inRound(3).lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone barbarian keeps its rage`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = looked(aBarbarian(*(raged(103) + having(Condition.Prone)).toTypedArray()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rage ended once is not ended again`() {
        // Given
        val stunned = aGoblinBesideTheBarbarian(aBarbarian(*(raged(103) + having(Condition.Stunned)).toTypedArray())).inRound(3)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = stunned.after(stunned.lookedAt()).lookedAt()

        // Then
        assertEquals(expected, actual)
    }
}
