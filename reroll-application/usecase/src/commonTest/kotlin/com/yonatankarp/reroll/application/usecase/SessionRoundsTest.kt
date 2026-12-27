package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Rounds
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.said
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.output.Opened
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4 shown through a view that counts a fight's rounds by the hero's luck: spending the luck
// there is (none) is told and rolled in round 1, read before it was spent, and gaining it back from below none is told
// in no round at all.
class SessionRoundsTest {
    private val shelf = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = Rounds)))

    @Test
    fun `spending luck is rolled in the round read before it was spent`() {
        // Given
        val expected = listOf(Roll("player", "Luck", "0 to -1", Roll.Outcome.Failure, round = 1))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).answering("0", "takeTime", "spendLuck").rolls.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the line of luck spent wears its picture and its round`() {
        // Given
        val expected = said("Luck goes from 0 to -1").copy(icon = Icon.Failure, round = 1)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).answering("0", "takeTime", "spendLuck").lines
            .first { it.text.startsWith("Luck") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck gained while unlucky is rolled in no round`() {
        // Given
        val expected = listOf(Roll("player", "Luck", "-1 to 0", Roll.Outcome.Success))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).answering("0", "takeTime", "spendLuck", "0").rolls.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene entered wears no picture and stands in no round`() {
        // Given
        val expected = listOf<Pair<Icon?, Int?>>(null to null)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = shelf).lines.filter { it.kind == Line.Kind.Scene }.map { it.icon to it.round }

        // Then
        assertEquals(expected, actual)
    }
}
