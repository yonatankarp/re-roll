package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The numbers of an attack's row, worked out for the one making it, and what sits behind the tap: Hollis Brand's
// and Corin Vale's at the roadside.

class AttackSmallPrintTest {
    @Test
    fun `a weapon attacks columns give its name reach bonus to hit and damage dice bonus and type`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Longsword", "5 ft", Odds.Bonus(5), "1d8+3 slashing")

        // When
        val actual = figuresOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon with rules text of its own shows only that behind the tap`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val text = "A blade that sings."
        val view = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, mapOf("srd52:item/longsword" to text)))
        val expected = text

        // When
        val actual = smallPrintOf(choice, view = view)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike deals only its bonus`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.UnarmedStrike, ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Unarmed Strike", "5 ft", Odds.Bonus(5), "4 bludgeoning")

        // When
        val actual = figuresOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards unarmed strike deals 0`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.UnarmedStrike, ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Unarmed Strike", "5 ft", Odds.Bonus(1), "0 bludgeoning")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger hits with the wizards dexterity out to its short and long range`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Thrown(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Throw Dagger", "20/60 ft", Odds.Bonus(4), "1d4+2 piercing")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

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
