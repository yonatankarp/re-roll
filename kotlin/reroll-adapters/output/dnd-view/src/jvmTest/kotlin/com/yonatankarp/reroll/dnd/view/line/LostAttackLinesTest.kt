package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack lost, told with whose attack it was, what it was made with and why it was lost, at the start of the roadside
// fight: Hollis Brand against Goblin Warrior 1 and Goblin Warrior 2.

private val LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** A goblin warrior's Scimitar, the first of its stat block's actions. */
private val SCIMITAR = KnownAction.Id.Printed(0)

class LostAttackLinesTest {
    @Test
    fun `an attack at a creature down is told lost with it down`() {
        // Given
        val expected = "Hollis Brand's attack with Longsword is lost: Goblin Warrior 2 is down."

        // When
        val actual = told(DndEvent.AttackLost(ActorId.PLAYER, LONGSWORD, ROADSIDE_GOBLIN_2, DndEvent.AttackLost.Why.Down))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a creature out of reach is told lost with it out of reach`() {
        // Given
        val expected = "Hollis Brand's attack with Longsword is lost: Goblin Warrior 1 is out of reach."

        // When
        val actual = told(DndEvent.AttackLost(ActorId.PLAYER, LONGSWORD, ROADSIDE_GOBLIN_1, DndEvent.AttackLost.Why.OutOfReach))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack at a creature moved is told lost with it moved out of reach`() {
        // Given
        val expected = "Goblin Warrior 1's attack with Scimitar is lost: Hollis Brand was moved out of reach."

        // When
        val actual = told(DndEvent.AttackLost(ROADSIDE_GOBLIN_1, SCIMITAR, ActorId.PLAYER, DndEvent.AttackLost.Why.Moved))

        // Then
        assertEquals(expected, actual)
    }
}
