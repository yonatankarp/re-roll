package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction set off by a creature within 5 feet damaging it (the spiteful imp's Spite, once a day,
// SaveReactionFixture): a Constitution save DC 12 at the fighter, 2d6 Fire, half on a success. The fighter on 5,5, the
// imp beside it on 5,4 or 10 feet off on 5,3.

private val IMP = ActorId("imp")
private val PLAYER = ActorId.PLAYER

private fun anImp(spent: Boolean = false) = fighter(IMP, Actor.Side.Enemy, hp = 30, statBlock = A_SPITEFUL_IMP)
    .let { if (spent) it.copy(spent = it.spent.plus(Actor.Resource.of(THE_SPITE_USE.name), 1)) else it }

private fun aFight(imp: Actor = anImp(), at: Square = Square(5, 4)): DndState = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), imp to at)

/** The imp offered its Reaction to 7 damage from the fighter, on [faces]. */
private fun DndState.damaged(vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.OfferReaction(Trigger.Damaged(IMP, PLAYER, 7)), this, ScriptedDice(faces.toList()))

class DamagedReactionTest {
    @Test
    fun `the fighter damaging the imp beside it sets off its spite, its reaction and use spent and its fire rolled first`() {
        // Given: 3 and 4 on the 2d6
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(IMP, Actor.Budget.Part.Reaction, place = REACTION_PLACE)),
            Occurrence.Own(DndEvent.ResourceSpent(IMP, Actor.Resource.of(THE_SPITE_USE.name), 1)),
        ) to listOf<Next<DndFrame, DndResume>>(
            Next.Run(DndFrame.SavesAgainstAction(IMP, REACTION_PLACE, mapOf(DamageType.Fire to 7), listOf(PLAYER), released = emptyList())),
        )

        // When
        val result = aFight().damaged(3, 4)
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter saves against the imp's printed dc with its constitution after the fire is rolled`() {
        // Given: 3 and 4 on the 2d6, then 20 on the save
        val bonus = thePlayer(SRD_FIGHTER).saveBonus(Ability.Constitution, ARENA_RULEBOOK)
        val expected = true

        // When
        val events = aFight().played(DndFrame.OfferReaction(Trigger.Damaged(IMP, PLAYER, 7)), 3, 4, 20).events
        val actual = Occurrence.Own(aSave(PLAYER, Ability.Constitution, 12, 20, 20 + bonus)) in events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an imp 10 feet from the one that damaged it does not spite it`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = aFight(at = Square(5, 3)).damaged(3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an imp that spent its use today does not spite`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = aFight(anImp(spent = true)).damaged(3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword hit on the imp offers it its reaction to the damage`() {
        // Given: 5 on every die the hit rolls
        val expected = listOf(IMP to PLAYER)

        // When
        val next = ARENA_RULES.runFrame(
            DndFrame.ApplyHit(PLAYER, LONGSWORD, IMP, critical = false, edge = Edge.None), aFight(), ScriptedDice(List(8) { 5 }),
        ).next
        val actual = next.mapNotNull { ((it as? Next.Run)?.frame as? DndFrame.OfferReaction)?.trigger as? Trigger.Damaged }
            .map { it.bearer to it.source }

        // Then
        assertEquals(expected, actual)
    }
}
