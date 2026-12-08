package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Hideous Laughter at a goblin: what it spends, its Concentration, and the goblin's Wisdom save against DC 13.

class HideousLaughterCastTest {
    @Test
    fun `a goblin failing its save falls prone and incapacitated`() {
        // Given
        val fight = theWizardFacingAGoblin()
        val expected = LAUGHTER_PAID + CONCENTRATING_ON_LAUGHTER + theGoblinSavingAgainstLaughter(3, 2) + FALLING_INTO_A_FIT

        // When
        val actual = fight.played(LAUGHTER_AT_THE_GOBLIN, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving keeps its feet and the wizard concentrates all the same`() {
        // Given
        val fight = theWizardFacingAGoblin()
        val expected = LAUGHTER_PAID + CONCENTRATING_ON_LAUGHTER + theGoblinSavingAgainstLaughter(15, 14)

        // When
        val actual = fight.played(LAUGHTER_AT_THE_GOBLIN, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly saves`() {
        // Given
        val fight = theWizardFacingAGoblin()
        val expected = LAUGHTER_PAID + CONCENTRATING_ON_LAUGHTER + theGoblinSavingAgainstLaughter(14, 13)

        // When
        val actual = fight.played(LAUGHTER_AT_THE_GOBLIN, 14).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the dc falls into a fit`() {
        // Given
        val fight = theWizardFacingAGoblin()
        val expected = LAUGHTER_PAID + CONCENTRATING_ON_LAUGHTER + theGoblinSavingAgainstLaughter(13, 12) + FALLING_INTO_A_FIT

        // When
        val actual = fight.played(LAUGHTER_AT_THE_GOBLIN, 13).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard already concentrating on sleep ends that first`() {
        // Given
        val fight = theWizardFacingAGoblin(wizard = aLaughingWizard().copy(concentratingOn = SLEEPING))
        val expected = LAUGHTER_PAID + Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER)) + CONCENTRATING_ON_LAUGHTER +
            theGoblinSavingAgainstLaughter(15, 14)

        // When
        val actual = fight.played(LAUGHTER_AT_THE_GOBLIN, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered at each goblin in reach`() {
        // Given
        val fight = theWizardFacingAGoblin()
        val expected = listOf(castingOption(HIDEOUS_LAUGHTER_KEY, GOBLIN), castingOption(HIDEOUS_LAUGHTER_KEY, GOBLIN_2))

        // When
        val actual = fight.castingOffered(HIDEOUS_LAUGHTER_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
