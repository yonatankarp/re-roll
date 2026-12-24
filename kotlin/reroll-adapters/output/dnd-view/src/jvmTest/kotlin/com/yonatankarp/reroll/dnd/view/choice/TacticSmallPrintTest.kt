package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What each of the actions anyone can take does, under its option in Hollis Brand's turn at the roadside.

class TacticSmallPrintTest {
    @Test
    fun `hiding is a stealth check against dc 15`() {
        // Given
        val choice = TurnChoice.Hide(TurnChoice.Spending.Action)
        val expected =
            "A Stealth check against DC 15. On a success you're Invisible until you attack, cast a spell or a foe finds you."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a search is a perception check against each hidden foe`() {
        // Given
        val expected = "A Perception check. Each hidden foe whose Stealth total it matches is found."

        // When
        val actual = smallPrintOf(TurnChoice.Search)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light lit burns in hand until it is put out or the fight ends, and put out it goes out`() {
        // Given
        val choices = listOf(TurnChoice.LightUp(srdItem("torch"), "Torch", Glow.Shining(20, 20)), TurnChoice.Douse)
        val expected = listOf(
            "It burns in your hand, shedding its light round you, until you put it out or the fight ends.",
            "The light you hold goes out.",
        )

        // When
        val actual = choices.map(::smallPrintOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tactic taken with the bonus action says nothing more`() {
        // Given
        val choice = TurnChoice.Dodge(TurnChoice.Spending.BonusAction)

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertNull(actual)
    }

    @Test
    fun `stabilizing an ally is a dc 10 medicine check`() {
        // Given
        val choice = TurnChoice.Stabilise(ActorId("ally"))
        val expected = "On a dying ally beside you, a DC 10 Wisdom (Medicine) check makes them Stable."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helping against a foe gives an ally's next attack at it advantage`() {
        // Given
        val choice = TurnChoice.HelpAttack(ROADSIDE_GOBLIN_1)
        val expected = "On a foe beside you, the next attack an ally makes against it before your next turn has Advantage."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helping with a check says nothing until it names a skill`() {
        // Given
        val choice = TurnChoice.HelpCheck(ActorId("ally"))

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertNull(actual)
    }

    @Test
    fun `shaking an ally out of it says nothing more`() {
        // Given
        val choice = TurnChoice.Shake(ActorId("ally"))

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a grapple is an unarmed strike that leaves the target grappled`() {
        // Given
        val choice = TurnChoice.Grapple(ROADSIDE_GOBLIN_1, Dc.of(12))
        val expected = "An Unarmed Strike. The target makes a Strength or Dexterity saving throw, and on a failure it's " +
            "Grappled, with Speed 0, until it escapes."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `standing up costs half the speed`() {
        // Given
        val expected = "Standing up from Prone costs half your Speed."

        // When
        val actual = smallPrintOf(TurnChoice.StandUp(15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off hand attack is told as the extra attack of a light weapon`() {
        // Given
        val choice = TurnChoice.OffHand(KnownAction.Id.Wielded(srdItem("dagger")), ROADSIDE_GOBLIN_1, UNHURT_GOBLIN, nick = false)
        val expected = "The extra attack of a second Light weapon, as a Bonus Action. It doesn't add your ability modifier " +
            "to the damage."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving says nothing more`() {
        // When
        val actual = smallPrintOf(TurnChoice.Move(30))

        // Then
        assertNull(actual)
    }
}
