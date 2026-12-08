package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// When a Fighter's turn offers Second Wind and Action Surge, and where among its actions. The fighter stands on 0,0
// beside a goblin with nowhere to move.

private val SECOND_WIND_ID = SECOND_WIND_OPTION.id.value

private val ACTION_SURGE_ID = ACTION_SURGE_OPTION.id.value

/** The options of the player's turn in [skirmish], by id, without its tactics, its move and the end of the turn. */
private fun actionsOffered(skirmish: DndState): List<String> =
    checkNotNull(THE_RULES.nextDecision(skirmish)).options.map { it.id.value }
        .filterNot { it.startsWith("tactic:") || it == "move" || it == "pass" }

class FeatureUseOfferedTest {
    @Test
    fun `second wind is offered at full health, after the weapons and before the unarmed strike`() {
        // Given
        val skirmish = aSkirmish(aFighter())
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin", "weapon:${SrdItems.shortbow}|goblin", SECOND_WIND_ID,
            "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind comes after every item at hand, a potion and a dagger come by later among them`() {
        // Given
        val bought = listOf(SrdItems.potionOfHealing, SrdItems.dagger)
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, bought) { it.copy(hp = 3) })
        val expected = listOf(
            "weapon:${SrdItems.longsword}|goblin", "weapon:${SrdItems.shortbow}|goblin",
            "item:${SrdItems.potionOfHealing}|player", "weapon:${SrdItems.dagger}|goblin",
            "throw:${SrdItems.dagger}|goblin", SECOND_WIND_ID, "unarmed-strike|goblin",
        )

        // When
        val actual = actionsOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind is still offered with one of its two uses spent`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3, spent = usesSpent("second-wind" to 1)))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent second wind is not offered`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3, spent = usesSpent("second-wind" to 2)))
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level four fighter has a third use of second wind`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_FOUR_FIGHTER, hp = 3, spent = usesSpent("second-wind" to 2)))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the bonus action spent second wind is not offered`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3, budget = BONUS_ACTION_SPENT))
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent second wind is all a level one fighter can do but end its turn`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3, budget = ACTION_SPENT))
        val expected = "dnd5.5e:turn:player:1:b0" to listOf(SECOND_WIND_OPTION, TurnChoice.Pass.option)

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(skirmish)).let { it.id to it.options }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated fighter is offered neither second wind nor action surge`() {
        // Given
        val stunned = aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT).copy(
            effects = listOf(conditioned(Condition.Stunned)),
        )
        val expected = listOf(TurnChoice.Pass.option)

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(aSkirmish(stunned))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two fighter with its action still to take is not offered action surge`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two fighter with its action spent is offered second wind, then action surge`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT))
        val expected = listOf(SECOND_WIND_ID, ACTION_SURGE_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action and bonus action spent a level two fighter may surge or end its turn`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_AND_BONUS_ACTION_SPENT))
        val expected = "dnd5.5e:turn:player:1:0" to listOf(ACTION_SURGE_OPTION, TurnChoice.Pass.option)

        // When
        val actual = checkNotNull(THE_RULES.nextDecision(skirmish)).let { it.id to it.options }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with action surge's use spent it is not offered`() {
        // Given
        val spent = usesSpent("action-surge" to 1)
        val skirmish = aSkirmish(aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT, spent = spent))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that surged this turn is not offered action surge again`() {
        // Given
        val surged = aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT).copy(usedThisTurn = listOf(SURGED))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(aSkirmish(surged))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one fighter level among two is not enough for action surge`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_FIGHTER_WITH_A_ROGUE_LEVEL, hp = 3, budget = ACTION_SPENT))
        val expected = listOf(SECOND_WIND_ID)

        // When
        val actual = featuresOffered(skirmish)

        // Then
        assertEquals(expected, actual)
    }
}
