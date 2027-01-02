package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A change to the sheet that a save holds but the sheet never offered, asked by a stored question or pushed as a
// stored step: the sheet takes what the rules allow in its place, and the hero is made as from any other sheet.

private val NINE_STRENGTH = SheetChange.ChooseIncrease(mapOf(Strength to 9))

/** Strength +2 and Dexterity +1: an increase as the rules shape one, of abilities the sage does not raise. */
private val STRENGTH_AND_DEXTERITY = SheetChange.ChooseIncrease(mapOf(Strength to 2, Dexterity to 1))

private val SIXTEENS_ACROSS = SheetChange.ChooseScores(scoresOf("16/16/16/16/16/16"))

/** The ready wizard's sheet with the sage's other increase, Wisdom +2 and Intelligence +1, chosen. */
private fun aWizardWithWisdomRaised(): Sheet = theSheetAfter(readyHero(WIZARD), "increase:wis:2,int:1")

/** The ready wizard's sheet with the first other standard scores it offers chosen in place of the recommended. */
private fun aWizardWithOtherScores(): Sheet =
    theSheetAfter(readyHero(WIZARD), theSheetOptionsAfter(readyHero(WIZARD)).first { it.startsWith("scores:") })

/** The sheet asked once [frame] has run. */
private fun theSheetAfterRunning(frame: DndFrame): Sheet {
    val rules = THE_RULES_WITH_COMPANIONS
    val asked = rules.runFrame(frame, aNewRun(rules), noDice()).next
        .filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision.resume
    return when (asked) {
        is MakeHero -> asked.sheet
        is ChooseCharacter, is TurnOf, is MoveTo, is MissedAttack, is InitiativeSwap, is PickTargets, is AimArea, is GearChoice,
        is ShopChoice, is ShortRestChoice, is LevelChoice, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer,
        is LuckOffer, is HitOffer, is CastOn, is PrepareChoice, is HitPointsChoice,
        -> error("No sheet is asked but $asked")
    }
}

/** The character the player begins the adventure as once [sheet] is accepted. */
private fun theHeroAccepting(sheet: Sheet): DndEvent.CharacterChosen {
    val rules = THE_RULES_WITH_COMPANIONS
    return rules.runFrame(DndFrame.ChangeSheet(sheet, SheetChange.Accept), aNewRun(rules), noDice()).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
        .filterIsInstance<DndEvent.CharacterChosen>().single()
}

class SheetChangeNotOfferedTest {
    @Test
    fun `an increase the background does not offer, answered to a stored question, gives way to the recommended one`() {
        // Given
        val expected = theHeroMadeBy(readyHero(WIZARD))
        val asked = MakeHero(aWizardWithWisdomRaised(), listOf(NINE_STRENGTH))

        // When
        val actual = theHeroAccepting(theSheetAfterRunning(asked.answered(NINE_STRENGTH.option.id)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase the background does not offer, pushed as a stored step, gives way to the recommended one`() {
        // Given
        val expected = theHeroMadeBy(readyHero(WIZARD))

        // When
        val actual = theHeroAccepting(theSheetAfterRunning(DndFrame.ChangeSheet(aWizardWithWisdomRaised(), NINE_STRENGTH)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores the method does not allow, answered to a stored question, leave the sheet as it was`() {
        // Given
        val expected = aWizardWithWisdomRaised()
        val asked = MakeHero(expected, listOf(SIXTEENS_ACROSS))

        // When
        val actual = theSheetAfterRunning(asked.answered(SIXTEENS_ACROSS.option.id))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores the method does not allow, pushed as a stored step, leave the sheet as it was`() {
        // Given
        val expected = aWizardWithWisdomRaised()

        // When
        val actual = theSheetAfterRunning(DndFrame.ChangeSheet(expected, SIXTEENS_ACROSS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase of abilities the background does not raise, pushed as a stored step, gives way to the recommended one`() {
        // Given
        val expected = theHeroMadeBy(readyHero(WIZARD))

        // When
        val actual =
            theHeroAccepting(theSheetAfterRunning(DndFrame.ChangeSheet(aWizardWithWisdomRaised(), STRENGTH_AND_DEXTERITY)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores the method does not allow, pushed onto scores the player chose, keep the scores chosen`() {
        // Given
        val expected = aWizardWithOtherScores()

        // When
        val actual = theSheetAfterRunning(DndFrame.ChangeSheet(expected, SIXTEENS_ACROSS))

        // Then
        assertEquals(expected, actual)
    }
}
