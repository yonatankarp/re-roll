package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.feature.SKILLED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A sheet made again from the parts it shows, as a save holds them: the same sheet, or none when the rules would not
// hold the parts as given.

/** The content with the four classes, the elf alone, and the acolyte's feat Skilled, as its rules make heroes. */
private val ELVES = aRulebookWithCompanions(species = listOf(ELF), backgrounds = listOf(A_SKILLED_ACOLYTE))

/** [sheet] made again by [content] (the companions') from its parts, with those the test changes. */
private fun madeAgain(
    sheet: Sheet,
    content: Rulebook = THE_RULEBOOK_WITH_COMPANIONS,
    method: ScoreMethod = sheet.method,
    picks: Map<String, List<Pick>> = sheet.picks,
    originPicks: Map<String, List<OriginPick>> = sheet.originPicks,
    base: AbilityScores = sheet.base,
) = content.sheetOf(
    sheet.at, method, sheet.characterClass, sheet.species, sheet.background, base, sheet.increase, picks, originPicks,
)

class SheetOfTest {
    @Test
    fun `a ready rogue's sheet made again from its parts is the same sheet`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE))

        // When
        val actual = madeAgain(expected)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf's sheet made again from its parts, origin picks and all, is the same sheet`() {
        // Given
        val expected = theSheetAfter(BUILD_YOURSELF, rules = DndSystem(ELVES))

        // When
        val actual = madeAgain(expected, ELVES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores bought with points are refused when the sheet sets them by the standard array`() {
        // Given
        val sheet = theSheetAfter(readyHero(CLERIC))

        // When
        val actual = madeAgain(sheet, method = ScoreMethod.Standard, base = scoresOf("15/15/15/8/8/8"))

        // Then
        assertNull(actual)
    }

    @Test
    fun `scores past what points can buy are refused when the sheet sets them by points`() {
        // Given
        val sheet = theSheetAfter(readyHero(CLERIC))

        // When
        val actual = madeAgain(sheet, method = ScoreMethod.PointBuy, base = scoresOf("15/15/15/15/15/15"))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a pick the class's choice does not offer is refused`() {
        // Given
        val sheet = theSheetAfter(readyHero(ROGUE))
        val slot = sheet.picks.keys.first()

        // When
        val actual = madeAgain(sheet, picks = sheet.picks + (slot to listOf(Pick.FightingStyle(SKILLED))))

        // Then
        assertNull(actual)
    }

    @Test
    fun `an origin pick the species does not offer is refused`() {
        // Given
        val sheet = theSheetAfter(readyHero(ROGUE), rules = DndSystem(ELVES))
        val slot = sheet.originPicks.keys.first()

        // When
        val actual = madeAgain(sheet, ELVES, originPicks = sheet.originPicks + (slot to listOf(OriginPick.Proficiency(Skill.Arcana))))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a cleric's sheet made again by points keeps setting its scores by points`() {
        // Given
        val sheet = theSheetAfter(readyHero(CLERIC))
        val expected = ScoreMethod.PointBuy

        // When
        val actual = madeAgain(sheet, method = ScoreMethod.PointBuy)?.method

        // Then
        assertEquals(expected, actual)
    }
}
