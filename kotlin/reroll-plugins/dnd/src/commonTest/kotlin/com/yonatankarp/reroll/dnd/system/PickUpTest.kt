package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Picking up what was thrown: once a turn, for free, any weapon lying within 5 feet, offered after the attacks and
// before moving. The wizard on 5,5, its action spent on throwing its dagger, and a goblin warrior on 5,9.

private val PLAYER = ActorId.PLAYER
private val THE_DAGGER = srdItem("dagger")
private val THE_SHORTBOW = srdItem("shortbow")

/** The fight once the wizard has thrown its dagger, and [lying] are on the ground in turn. */
private fun theWizardWith(vararg lying: Pair<ContentId, Square>): DndState {
    val fight = anArena(thePlayer(SRD_WIZARD).copy(budget = ACTION_SPENT) to Square(5, 5), aGoblin() to Square(5, 9))
    return fight.after(lying.map { (item, at) -> Occurrence.Own(DndEvent.WeaponThrown(PLAYER, item, at)) })
}

class PickUpTest {
    @Test
    fun `a dagger lying 10 feet off is out of reach to pick up`() {
        // Given
        val expected = listOf(moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = theWizardWith(THE_DAGGER to Square(5, 7)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger lying beside the wizard may be picked up before moving`() {
        // Given
        val expected = listOf(pickUpOption(0, "srd52:item/dagger"), moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = theWizardWith(THE_DAGGER to Square(5, 6)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger lying on the wizard's own square may be picked up`() {
        // Given
        val expected = listOf(pickUpOption(0, "srd52:item/dagger"), moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = theWizardWith(THE_DAGGER to Square(5, 5)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking up the dagger is all it takes, and the turn goes on`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.ItemPickedUp(PLAYER, 0))) to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = theWizardWith(THE_DAGGER to Square(5, 6)).taking(PLAYER, TurnChoice.PickUp(0, THE_DAGGER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having picked up once this turn the wizard may not pick up again`() {
        // Given
        val fight = theWizardWith(THE_DAGGER to Square(5, 6), THE_DAGGER to Square(4, 6))
        val picked = fight.after(fight.taking(PLAYER, TurnChoice.PickUp(0, THE_DAGGER)).first)
        val expected = listOf(moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = picked.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two things lying about only the one beside the wizard is offered, by its place`() {
        // Given
        val fight = theWizardWith(THE_DAGGER to Square(9, 9), THE_SHORTBOW to Square(5, 6))
        val expected = listOf(pickUpOption(1, "srd52:item/shortbow"), moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the wizard's dagger may pick it up too`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_WIZARD).copy(budget = ACTION_SPENT) to Square(5, 5), aGoblin() to Square(5, 7),
        ).after(listOf(Occurrence.Own(DndEvent.WeaponThrown(PLAYER, THE_DAGGER, Square(5, 6))))).onTurn(1)
        val expected = listOf(attackOption("monster:1", PLAYER, "8 HP"), pickUpOption(0, "srd52:item/dagger"), moveOption(30)) +
            A_GOBLINS_TACTICS + TurnChoice.Pass.option

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three things lying about only the middle one, beside the wizard, is offered`() {
        // Given
        val fight = theWizardWith(THE_SHORTBOW to Square(20, 20), THE_DAGGER to Square(5, 6), THE_SHORTBOW to Square(20, 20))
        val expected = listOf(pickUpOption(1, "srd52:item/dagger"), moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three things lying about only the last one, beside the wizard, is offered`() {
        // Given
        val fight = theWizardWith(THE_SHORTBOW to Square(20, 20), THE_SHORTBOW to Square(20, 20), THE_DAGGER to Square(5, 6))
        val expected = listOf(pickUpOption(2, "srd52:item/dagger"), moveOption(30), TurnChoice.Pass.option)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
