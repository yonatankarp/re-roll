package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private val POTIONS = listOf(SrdItems.potionOfHealing, SrdItems.potionOfHealing)

private val DRINK = Option.Id("item:${SrdItems.potionOfHealing}|player")

/** The options of the player's turn in [skirmish], by id, without its tactics, its move and the end of the turn. */
private fun actionsOffered(skirmish: DndState): List<String> =
    checkNotNull(THE_RULES.nextDecision(skirmish)).options.map { it.id.value }
        .filterNot { it.startsWith("tactic:") || it == "move" || it == "pass" }

class DrinkOfferedTest {
    @Test
    fun `a hurt fighter is offered a potion once, after its weapons and before its Second Wind and Unarmed Strike`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4) })
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin",
            "weapon:${SrdItems.shortbow}|goblin",
            "item:${SrdItems.potionOfHealing}|player",
            "feature:srd52:feature/second-wind:0|player",
            "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion is offered where it was come by among the weapons, before the spells`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_WIZARD, listOf(SrdItems.potionOfHealing, SrdItems.dagger)) { it.copy(hp = 2) })
        val expected = listOf(
            "weapon:${SrdItems.dagger}|goblin",
            "throw:${SrdItems.dagger}|goblin",
            "weapon:${SrdItems.shortbow}|goblin",
            "item:${SrdItems.potionOfHealing}|player",
            "unarmed-strike|goblin",
            "spell:srd52:spell/fire-bolt|goblin",
            "spell:srd52:spell/ray-of-frost|goblin",
            "spell:srd52:spell/magic-missile|goblin",
            "spell:srd52:spell/magic-missile|pick",
            "spell:srd52:spell/magic-missile|all",
            "spell:srd52:spell/sleep|aim",
            "spell:srd52:spell/mage-armor|player",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion is offered by name`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4) })
        val expected = Option(DRINK, "Drink Potion of Healing")

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(skirmish)).options.single { it.id == DRINK }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at full health no potion is offered`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS))
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin",
            "weapon:${SrdItems.shortbow}|goblin",
            "feature:srd52:feature/second-wind:0|player",
            "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the Bonus Action spent no potion is offered`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4, budget = BONUS_ACTION_SPENT) })
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin",
            "weapon:${SrdItems.shortbow}|goblin",
            "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent the potion is still offered, before Second Wind`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4, budget = ACTION_SPENT) })
        val expected = listOf("item:${SrdItems.potionOfHealing}|player", "feature:srd52:feature/second-wind:0|player")

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an Incapacitated character is offered no potion`() {
        // Given
        val stunned = listOf(conditioned(Condition.Stunned))
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, POTIONS) { it.copy(hp = 4, effects = stunned) })
        val expected = emptyList<String>()

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion in the pack is not at hand to drink`() {
        // Given
        val potion = listOf(SrdItems.potionOfHealing)
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, potion, stowed = potion) { it.copy(hp = 4) })
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin",
            "weapon:${SrdItems.shortbow}|goblin",
            "feature:srd52:feature/second-wind:0|player",
            "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }
}
