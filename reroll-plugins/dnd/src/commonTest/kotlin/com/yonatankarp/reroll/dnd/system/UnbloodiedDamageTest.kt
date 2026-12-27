package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A swarm of rats bites for 2d4 Piercing while it has more than half its 14 Hit Points, and for 1d4 once it is Bloodied,
// at 7 or fewer. The swarm on 5,4, its turn, beside the fighter (Armor Class 19) on 5,5; its threat weighed from the
// fighter's side. An effect raising its Hit Point maximum raises the half it is Bloodied at.

private val SWARM = ActorId("swarm")
private val PLAYER = ActorId.PLAYER
private val BITES = KnownAction.Id.Printed(0)

private fun theSwarmAt(hp: Int, swarmFirst: Boolean = true, raisedBy: Int? = null): DndState {
    val raised = raisedBy?.let {
        ActiveEffect(ActiveEffect.Source.of("test:raised"), SWARM, ActiveEffect.What.Changes(Modifier.MaxHpBonus(it)), ActiveEffect.Lasts.UntilEnded)
    }
    val swarm = fighter(SWARM, Actor.Side.Enemy, hp = hp, statBlock = A_SWARM).copy(effects = listOfNotNull(raised))
    val standing = listOf(swarm to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
    return anArena(*(if (swarmFirst) standing else standing.reversed()).toTypedArray())
}

private fun bitten(amount: Int): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(SWARM, Actor.Budget.Part.Action)),
    reported(SWARM, BITES, 18, 20, PLAYER, 19, A_HIT),
    Occurrence.Own(DndEvent.Damaged(PLAYER, amount, false, false, DamageType.Piercing)),
)

private fun DndState.bites(vararg faces: Int) =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:0|player")), *faces)

class UnbloodiedDamageTest {
    @Test
    fun `an unhurt swarm bites for its full dice`() {
        // Given
        val expected = bitten(7)

        // When
        val actual = theSwarmAt(14).bites(18, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swarm one hit point above half still bites for its full dice`() {
        // Given
        val expected = bitten(7)

        // When
        val actual = theSwarmAt(8).bites(18, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swarm above half its printed hit points but at half its raised maximum is bloodied and bites for one die`() {
        // Given
        val expected = bitten(3)

        // When
        val actual = theSwarmAt(10, raisedBy = 6).bites(18, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied swarm at half its hit points bites for one die`() {
        // Given
        val expected = bitten(3)

        // When
        val actual = theSwarmAt(7).bites(18, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unhurt swarm threatens with its full dice`() {
        // Given
        val expected = 1.05

        // When
        val actual = theSwarmAt(14, swarmFirst = false).threatOf(SWARM)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied swarm threatens with one die`() {
        // Given
        val expected = 0.525

        // When
        val actual = theSwarmAt(7, swarmFirst = false).threatOf(SWARM)

        // Then
        assertEquals(expected, actual)
    }
}
