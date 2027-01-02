package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Dissonant Whispers at a goblin: what it spends, the 3d6 rolled first, then the goblin's Wisdom save against
// DC 13, all of it and a flight on a failure, half on a success. The wizard stands on 5,10 and the goblin on 5,8.

class DissonantWhispersCastTest {
    private val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 8), aSturdyGoblin(GOBLIN_2) to Square(9, 1))

    @Test
    fun `it spends the action and a level 1 slot, then the goblin saves and takes the damage`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSavingAgainstWhispers(2, 1) + theGoblinTakingPsychic(12) + theGoblinFleeingTo(Square(5, 2), path = through("5,8 4,7 3,6 2,5 3,4 4,3 5,2"))

        // When
        val actual = fight.played(whispersAtTheGoblin(), 3, 4, 5, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly takes half and stays`() {
        // Given
        val expected = listOf(theGoblinSavingAgainstWhispers(14, 13), theGoblinTakingPsychic(6))

        // When
        val actual = fight.whispering(3, 4, 5, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half of an odd roll is rounded down`() {
        // Given
        val expected = listOf(theGoblinSavingAgainstWhispers(20, 19), theGoblinTakingPsychic(1))

        // When
        val actual = fight.whispering(1, 1, 1, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the damage drops does not flee`() {
        // Given
        val dropping = theWhisperingWizardOn(Square(5, 10), aGoblin() to Square(5, 8))
        val expected = listOf(theGoblinSavingAgainstWhispers(2, 1), theGoblinTakingPsychic(12))

        // When
        val actual = dropping.whispering(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its reaction spent does not flee`() {
        // Given
        val spent = aSturdyGoblin().copy(budget = Actor.Budget(action = true, bonusAction = true, reaction = false))
        val withNoReaction = theWhisperingWizardOn(Square(5, 10), spent to Square(5, 8))
        val expected = listOf(theGoblinSavingAgainstWhispers(2, 1), theGoblinTakingPsychic(12))

        // When
        val actual = withNoReaction.whispering(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept from taking reactions does not flee`() {
        // Given
        val barred = aSturdyGoblin().takingNoReactions()
        val unmoving = theWhisperingWizardOn(Square(5, 10), barred to Square(5, 8))
        val expected = listOf(theGoblinSavingAgainstWhispers(2, 1), theGoblinTakingPsychic(12))

        // When
        val actual = unmoving.whispering(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 slot adds 1d6`() {
        // Given
        val levelThree = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 8), wizard = aWhisperingWizard(3))
        val expected = listOf(theGoblinSavingAgainstWhispers(2, 1), theGoblinTakingPsychic(18)) + theGoblinFleeingTo(Square(5, 2), path = through("5,8 4,7 3,6 2,5 3,4 4,3 5,2"))

        // When
        val actual = levelThree.whispering(3, 4, 5, 6, 2, slot = 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered at each goblin within 60 feet, and with a level 2 slot at level 3`() {
        // Given
        val offeredAtLevelThree = theWhisperingWizardOn(
            Square(5, 5), aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1), wizard = aWhisperingWizard(3),
        )
        val expected = listOf(
            castingOption(DISSONANT_WHISPERS_KEY, GOBLIN), castingOption(DISSONANT_WHISPERS_KEY, GOBLIN_2),
            castingOption(DISSONANT_WHISPERS_KEY, GOBLIN, 2), castingOption(DISSONANT_WHISPERS_KEY, GOBLIN_2, 2),
        )

        // When
        val actual = offeredAtLevelThree.castingOffered(DISSONANT_WHISPERS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is not offered at a goblin 65 feet off`() {
        // Given
        val farOff = theWhisperingWizardOn(Square(5, 15), aGoblin() to Square(5, 2))
        val expected = emptyList<Option>()

        // When
        val actual = farOff.castingOffered(DISSONANT_WHISPERS_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
