package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class TurnBudgetTest {
    @Test
    fun `using the action leaves the bonus action and the reaction`() {
        // Given
        val creature = hero()
        val expected = Actor.Budget(action = false, bonusAction = true, reaction = true)

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.Action)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using the bonus action leaves the action and the reaction`() {
        // Given
        val creature = hero()
        val expected = Actor.Budget(action = true, bonusAction = false, reaction = true)

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.BonusAction)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using the reaction leaves the action and the bonus action`() {
        // Given
        val creature = hero()
        val expected = Actor.Budget(action = true, bonusAction = true, reaction = false)

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.Reaction)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using a part of the turn already used changes nothing`() {
        // Given
        val creature = hero(budget = SPENT_TURN)
        val expected = SPENT_TURN

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.Action)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regaining the action gives back only the action`() {
        // Given
        val creature = hero(budget = SPENT_TURN)
        val expected = Actor.Budget(action = true, bonusAction = false, reaction = false)

        // When
        val actual = creature.after(DndEvent.ActionRegained(HERO)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regaining the reaction gives back only the reaction`() {
        // Given
        val creature = hero(budget = SPENT_TURN)
        val expected = Actor.Budget(action = false, bonusAction = false, reaction = true)

        // When
        val actual = creature.after(DndEvent.ReactionRegained(HERO)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regaining a reaction not used changes nothing`() {
        // Given
        val creature = hero()
        val expected = FULL_TURN

        // When
        val actual = creature.after(DndEvent.ReactionRegained(HERO)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using the bonus action when it is already used leaves it used`() {
        // Given
        val creature = hero(budget = Actor.Budget(action = true, bonusAction = false, reaction = false))
        val expected = Actor.Budget(action = true, bonusAction = false, reaction = false)

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.BonusAction)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using the reaction when it is already used leaves it used`() {
        // Given
        val creature = hero(budget = Actor.Budget(action = true, bonusAction = false, reaction = false))
        val expected = Actor.Budget(action = true, bonusAction = false, reaction = false)

        // When
        val actual = creature.after(DndEvent.BudgetSpent(HERO, Actor.Budget.Part.Reaction)).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regaining an action not used changes nothing`() {
        // Given
        val creature = hero()
        val expected = FULL_TURN

        // When
        val actual = creature.after(DndEvent.ActionRegained(HERO)).budget

        // Then
        assertEquals(expected, actual)
    }
}
