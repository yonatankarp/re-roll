package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

private val FINISH = Option(Option.Id("finish"), "Finish resting")

private val CHANGE_GEAR = Option(Option.Id("gear"), "Change gear")

private fun spend(die: String) = Option(Option.Id("spend"), "Spend a Hit Die ($die)")

private fun question(prompt: String, vararg options: Option, left: Int = 1) =
    Question("dnd5.5e:shortRest:$left", PLAYER, prompt, options.toList())

class ShortRestStepTest {
    @Test
    fun `a hurt fighter may spend its d10 hit die or finish resting`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = question("You rest with 5 of 12 HP and 1 Hit Dice left.", spend("d10"), FINISH)

        // When
        val actual = run.shortRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class spends its own hit die`() {
        // Given
        val expected = listOf(
            question("You rest with 2 of 8 HP and 1 Hit Dice left.", spend("d6"), FINISH),
            question("You rest with 1 of 10 HP and 1 Hit Dice left.", spend("d8"), FINISH),
            question("You rest with 3 of 10 HP and 1 Hit Dice left.", spend("d8"), FINISH),
        )

        // When
        val actual = listOf(SRD_WIZARD to 2, SRD_ROGUE to 1, SRD_CLERIC to 3)
            .map { (pregen, hp) -> aRunAs(pregen).withPlayerAt(hp).shortRestAsked().question() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiclass character spends its hit dice in the order its levels were taken`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(1), A_FIGHTER_TURNED_ROGUE)
        val expected = question("You rest with 5 of 26 HP and 2 Hit Dice left.", spend("d8"), FINISH, left = 2)

        // When
        val actual = run.shortRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying character, which a rest needs 1 hit point to start, is asked nothing and the others spend theirs`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(1, 1)) }
        val expected = listOf(Next.Run(DndFrame.CompanionsSpend(run.restStart())))

        // When
        val actual = run.running(DndFrame.ShortRestStep(run.restStart())).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at full health with nothing to put on the others spend their hit dice`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.CompanionsSpend(run.restStart()))

        // When
        val actual = run.running(DndFrame.ShortRestStep(run.restStart())).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no hit die left the others spend theirs`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(1))
        val expected = listOf(DndFrame.CompanionsSpend(run.restStart()))

        // When
        val actual = run.running(DndFrame.ShortRestStep(run.restStart())).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear in the pack to put on is offered last`() {
        // Given
        val scaleMail = listOf(SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(scaleMail, stowed = scaleMail).withPlayerAt(5)
        val expected = question("You rest with 5 of 12 HP and 1 Hit Dice left.", spend("d10"), FINISH, CHANGE_GEAR)

        // When
        val actual = run.shortRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at full health with gear to put on the rest still asks`() {
        // Given
        val scaleMail = listOf(SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(scaleMail, stowed = scaleMail)
        val expected = question("You rest with 12 of 12 HP and 1 Hit Dice left.", FINISH, CHANGE_GEAR)

        // When
        val actual = run.shortRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear that could only be stowed is not worth asking about`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withFound(listOf(SrdItems.dagger))
        val expected = listOf(DndFrame.CompanionsSpend(run.restStart()))

        // When
        val actual = run.running(DndFrame.ShortRestStep(run.restStart())).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `finishing lets the others spend theirs`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5)
        val expected = DndFrame.CompanionsSpend(run.restStart())

        // When
        val actual = run.shortRestAsked().answered(FINISH.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear goes to the gear step, then back to resting`() {
        // Given
        val scaleMail = listOf(SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(scaleMail, stowed = scaleMail).withPlayerAt(5)
        val expected = listOf(DndFrame.GearAtRest(0), DndFrame.ShortRestStep(run.restStart()))

        // When
        val actual = run.running(run.shortRestAsked().answered(CHANGE_GEAR.id)).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest begins with the player's choice`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.ShortRestStep(run.restStart()))

        // When
        val actual = run.applying(DndEffect.ShortRest).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest ends at once`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.FinishRest(Rest.Long, run.restStart()))

        // When
        val actual = run.applying(DndEffect.LongRest).framesRun()

        // Then
        assertEquals(expected, actual)
    }
}
