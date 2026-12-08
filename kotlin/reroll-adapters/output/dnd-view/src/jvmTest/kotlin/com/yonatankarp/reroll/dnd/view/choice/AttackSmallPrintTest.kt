package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_HEROES
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The numbers under an attack, worked out for the one making it: Hollis Brand's and Corin Vale's at the roadside.

class AttackSmallPrintTest {
    @Test
    fun `a weapon attack gives its bonus to hit and its damage dice bonus and type`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = "+5 to hit, 1d8+3 slashing damage on a hit."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon with rules text of its own shows it under its numbers`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val text = "A blade that sings."
        val view = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, SHIPPED_HEROES, mapOf("srd52:item/longsword" to text)))
        val expected = "+5 to hit, 1d8+3 slashing damage on a hit.\n\n$text"

        // When
        val actual = smallPrintOf(choice, view = view)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike deals only its bonus`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.UnarmedStrike, ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = "+5 to hit, 4 bludgeoning damage on a hit."

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards unarmed strike deals 0`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.UnarmedStrike, ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = "+1 to hit, 0 bludgeoning damage on a hit."

        // When
        val actual = smallPrintOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger hits with the wizards dexterity`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Thrown(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = "+4 to hit, 1d4+2 piercing damage on a hit."

        // When
        val actual = smallPrintOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion is drunk with no roll and told by its own text`() {
        // Given
        val potion = srdItem("potion-of-healing")
        val choice = TurnChoice.Drink(ActorId.PLAYER, potion, "Potion of Healing")
        val expected = "No roll needed.\n\n${textOf("srd52:item/potion-of-healing")}"

        // When
        val actual = smallPrintOf(choice)

        // Then
        assertEquals(expected, actual)
    }
}
