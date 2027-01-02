package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that lowers the target's Hit Point maximum by the damage it took until a Long Rest, as SRD 5.2.1 prints
// the wight's Life Drain and Harm's. The ruiner's Life Drain (FailureFixture), 1d8 Necrotic, half on a success, alone at
// monster:3 and in a 10-foot Sphere at monster:4, on a companion of 30 Hit Points.

private const val LIFE_DRAIN = 3
private const val WIDE_LIFE_DRAIN = 4

private fun theDrained(tempHp: Int = 0): DndState = theRuinFacing(A_RUINER, aCompanionOf(A_SHRUB).copy(tempHp = tempHp))

private fun necrotic(amount: Int) = DndEvent.Damaged(ALLY, amount, critical = false, massive = false, type = DamageType.Necrotic)

/** The maximum lowered by [by] until a Long Rest by the drain printed at [place]. */
private fun loweredBy(by: Int, place: Int = LIFE_DRAIN) = ActiveEffect(
    ActiveEffect.Source.ofPrinted(place), THE_RUIN, ActiveEffect.What.Changes(Modifier.MaxHpBonus(-by)), ActiveEffect.Lasts.UntilEnded,
    lingers = ActiveEffect.Lingers.UntilALongRest,
)

private val SPENT = DndEvent.BudgetSpent(THE_RUIN, Actor.Budget.Part.Action)
private val FAILED = aSave(ALLY, Ability.Constitution, 13, 5, 5)

private fun DndState.companion(): Actor = actors.getValue(ALLY)

class MaxHpDrainTest {
    @Test
    fun `a failure lowers the maximum by the damage taken`() {
        // Given
        val expected = listOf(SPENT, FAILED, necrotic(6), DndEvent.EffectAdded(ALLY, loweredBy(6))) to 24

        // When
        val events = theDrained().ruinedBy(LIFE_DRAIN, ALLY, 6, 5)
        val actual = events to theDrained().afterAll(events).companion().maxHp(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success takes half the damage and keeps its maximum`() {
        // Given
        val expected = listOf(SPENT, aSave(ALLY, Ability.Constitution, 13, 13, 13), necrotic(3))

        // When
        val actual = theDrained().ruinedBy(LIFE_DRAIN, ALLY, 6, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure in the drain's area lowers the maximum too`() {
        // Given
        val expected = listOf(necrotic(6), DndEvent.EffectAdded(ALLY, loweredBy(6, WIDE_LIFE_DRAIN)))

        // When
        val actual = theDrained().ruinedBy(WIDE_LIFE_DRAIN, ALLY, 6, 5).takeLast(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage temporary hit points take lowers the maximum, and the hit points above it`() {
        // Given: 6 damage all held by temporary Hit Points leaves 30, and a maximum of 24
        val expected = listOf(DndEvent.EffectAdded(ALLY, loweredBy(6)), DndEvent.HitPointsLowered(ALLY, 24))

        // When
        val actual = theDrained(tempHp = 10).ruinedBy(LIFE_DRAIN, ALLY, 6, 5).takeLast(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second drain adds to the first`() {
        // Given
        val drained = theDrained().let { it.afterAll(it.ruinedBy(LIFE_DRAIN, ALLY, 6, 5)) }.atTurnOf(THE_RUIN, round = 2)
        val expected = listOf(DndEvent.EffectRanOut(ALLY, loweredBy(6)), DndEvent.EffectAdded(ALLY, loweredBy(10))) to 20

        // When
        val events = drained.ruinedBy(LIFE_DRAIN, ALLY, 4, 5)
        val actual = events.takeLast(2) to drained.afterAll(events).companion().maxHp(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drain by another creature of the same place adds to the first`() {
        // Given
        val drained = theDrained().afterAll(listOf(DndEvent.EffectAdded(ALLY, loweredBy(6).copy(caster = GOBLIN))))
        val expected = 20

        // When
        val actual = drained.afterAll(drained.ruinedBy(LIFE_DRAIN, ALLY, 4, 5)).companion().maxHp(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that resists the damage has its maximum lowered by the half it takes`() {
        // Given
        val resisting = theRuinFacing(A_RUINER, aCompanionOf(THE_HARDY))
        val expected = listOf(necrotic(3), DndEvent.EffectAdded(ALLY, loweredBy(3)))

        // When
        val actual = resisting.ruinedBy(LIFE_DRAIN, ALLY, 6, 5).takeLast(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legend that fails succeeds instead where a stat block's drain would lower its maximum`() {
        // Given
        val legend = theRuinFacing(A_RUINER, aCompanionOf(LEGENDARY_GOBLIN))
        val expected = 1

        // When
        val actual = legend.ruinedBy(LIFE_DRAIN, ALLY, 6, 5).count { it == aResistanceSpent(ALLY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the maximum falls no lower than 1`() {
        // Given
        val nearly = theDrained().let { it.afterAll(listOf(DndEvent.EffectAdded(ALLY, loweredBy(27)))) }
        val expected = 1

        // When
        val actual = nearly.afterAll(nearly.ruinedBy(LIFE_DRAIN, ALLY, 8, 5)).companion().maxHp(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives the maximum back and every hit point with it`() {
        // Given
        val drained = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 4, effects = listOf(loweredBy(6))) }
        val expected = 12 to 12

        // When
        val actual = drained.after(drained.running(DndFrame.FinishRest(Rest.Long, drained.restStart())).events).player
            .let { it.maxHp(SRD_RULEBOOK) to it.hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives neither the maximum nor any hit point back`() {
        // Given
        val drained = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 4, effects = listOf(loweredBy(6))) }
        val expected = 6 to 4

        // When
        val actual = drained.after(drained.running(DndFrame.FinishRest(Rest.Short, drained.restStart())).events).player
            .let { it.maxHp(SRD_RULEBOOK) to it.hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest is told with the maximum still lowered, a long rest with the whole one`() {
        // Given
        val drained = aRunAs(SRD_FIGHTER).withPlayer {
            it.copy(hp = 4, effects = listOf(loweredBy(6)))
        }
        val expected = listOf(6, 12)

        // When
        val actual = listOf(Rest.Short, Rest.Long).map { rest ->
            drained.running(DndFrame.FinishRest(rest, drained.restStart())).events.owned().filterIsInstance<DndEvent.Rested>()
                .single { it.actor == ActorId.PLAYER }.maxHp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a maximum drained while raised falls to 1 and no lower once the raise ends with the fight`() {
        // Given: 12 Hit Points raised by 5, drained of 8 and then 6, would be left 2 below zero
        val raise = ActiveEffect(ActiveEffect.Source.ofPrinted(9), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.MaxHpBonus(5)), ActiveEffect.Lasts.UntilEnded)
        val raised = anArena(theRuin(A_RUINER) to Square(5, 1), thePlayer(SRD_FIGHTER, listOf(raise)).copy(hp = 17) to Square(5, 5))
        val once = raised.afterAll(raised.ruinedBy(LIFE_DRAIN, ActorId.PLAYER, 8, 2)).atTurnOf(THE_RUIN, round = 2)
        val drained = once.afterAll(once.ruinedBy(LIFE_DRAIN, ActorId.PLAYER, 6, 2))
        val expected = listOf(3 to 3, 1 to 1)

        // When
        val actual = listOf(drained, drained.after(fled(drained, ARENA_RULEBOOK))).map { it.player.maxHp(ARENA_RULEBOOK) to it.player.hp }

        // Then
        assertEquals(expected, actual)
    }
}
