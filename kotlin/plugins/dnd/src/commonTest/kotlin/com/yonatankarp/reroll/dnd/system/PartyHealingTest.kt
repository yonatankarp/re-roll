package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion keeping itself up: Second Wind or a Potion of Healing, each for its Bonus Action, weighed by the hits it
// keeps it standing through, less the use or the potion spent; taken first on a fresh turn. The fighter companion on
// its 12 Hit Points at most, a goblin beside it.

/** The fighter companion at [hp] with a Potion of Healing among its gear, [secondWinds] of its Second Wind spent. */
private fun aCompanionWithAPotion(hp: Int, secondWinds: Int = 0) = aCompanion(
    hp = hp,
    carrying = thePlayer(SRD_FIGHTER).inventory.items + SrdItems.potionOfHealing,
    spent = if (secondWinds == 0) Actor.Spent.Nothing else usesSpent("second-wind" to secondWinds),
)

private fun besideAGoblin(companion: Actor) =
    theCompanionAmong(companion, aGoblin() to Square(5, 4))

private val SECOND_WIND = secondWindOption(ALLY).id

/** A wound that stops the companion regaining Hit Points. */
private val NO_HEALING = ActiveEffect(
    ActiveEffect.Source.of("test:wound"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing),
    ActiveEffect.Lasts.UntilEnded,
)

class PartyHealingTest {
    @Test
    fun `half down the companion takes its second wind before attacking`() {
        // Given
        val expected = SECOND_WIND

        // When
        val actual = besideAGoblin(aCompanion(hp = 6)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `down only 4 hit points the companion attacks, as its second wind would keep too little`() {
        // Given
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = besideAGoblin(aCompanion(hp = 8)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having attacked, the hurt companion takes its second wind`() {
        // Given
        val expected = SECOND_WIND

        // When
        val actual = besideAGoblin(aCompanion(hp = 4, budget = ACTION_SPENT)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nearly down the companion drinks its potion, which gives back more than its second wind`() {
        // Given
        val expected = DRINKING_A_POTION

        // When
        val actual = besideAGoblin(aCompanionWithAPotion(hp = 3)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half down the companion takes its second wind and keeps its potion`() {
        // Given
        val expected = SECOND_WIND

        // When
        val actual = besideAGoblin(aCompanionWithAPotion(hp = 5)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its second wind spent the hurt companion drinks its potion`() {
        // Given
        val expected = DRINKING_A_POTION

        // When
        val actual = besideAGoblin(aCompanionWithAPotion(hp = 4, secondWinds = 2)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `down only 3 hit points the companion keeps its potion and attacks`() {
        // Given
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = besideAGoblin(aCompanionWithAPotion(hp = 9, secondWinds = 2)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a fresh turn the potion, for the bonus action, comes before the attack worth more`() {
        // Given
        val expected = DRINKING_A_POTION

        // When
        val actual = besideAGoblin(aCompanionWithAPotion(hp = 6, secondWinds = 2)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while nothing can heal it the hurt companion attacks rather than take its second wind`() {
        // Given
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = besideAGoblin(aCompanion(hp = 4, effects = listOf(NO_HEALING))).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while nothing can heal it the hurt companion attacks rather than drink its potion`() {
        // Given
        val companion = aCompanionWithAPotion(hp = 4, secondWinds = 2).copy(effects = listOf(NO_HEALING))
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = besideAGoblin(companion).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric's potion costs a share of half its round with a spell slot, which is more than its weapons deal`() {
        // Given
        val cleric = aCompanion(
            pregen = SRD_CLERIC,
            hp = 4,
            carrying = thePlayer(SRD_CLERIC).inventory.items + SrdItems.potionOfHealing,
        )
        val fight = besideAGoblin(cleric)
        val drinking = TurnChoice.Drink(ALLY, SrdItems.potionOfHealing, "Potion of Healing")
        val expected = 1.4760151054687503

        // When
        val actual = fight.worthOfTheTurns(drinking)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having attacked, the level two companion surges for another action`() {
        // Given
        val surging = aCompanion(build = A_LEVEL_TWO_FIGHTER, hp = 20, budget = ACTION_SPENT)
        val expected = actionSurgeOption(ALLY).id

        // When
        val actual = besideAGoblin(surging).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having attacked, the hurt level two companion surges before the second wind worth more, as surging is free`() {
        // Given
        val surging = aCompanion(build = A_LEVEL_TWO_FIGHTER, hp = 4, budget = ACTION_SPENT)
        val expected = actionSurgeOption(ALLY).id

        // When
        val actual = besideAGoblin(surging).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue whose bare hands deal nothing still drinks its potion, as keeping any friend up is worth something`() {
        // Given
        val rogue = aCompanion(pregen = SRD_ROGUE, hp = 3, carrying = listOf(SrdItems.potionOfHealing))
        val expected = DRINKING_A_POTION

        // When
        val actual = besideAGoblin(rogue).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
