package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Pointing
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.Showcase
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.fixtures.theCostAsAStep
import com.yonatankarp.reroll.application.fixtures.theCostAsked
import com.yonatankarp.reroll.application.fixtures.theDuel
import com.yonatankarp.reroll.application.fixtures.theDuelAnswering
import com.yonatankarp.reroll.application.fixtures.theGoblinsPurse
import com.yonatankarp.reroll.application.fixtures.theLuckChanged
import com.yonatankarp.reroll.application.fixtures.thePedlarsStall
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4 through the showcase, which draws the goblin's cost as a step of making the hero with
// the goblin's purse above it, and every story choice as a pedlar's stall.
class SessionDrawnTest {
    private val showcase = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = Showcase)))

    @Test
    fun `the card the view shows above the goblins cost is the sessions`() {
        // Given
        val expected = theGoblinsPurse(luck = 0)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0").card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall the view draws the fight in place of its choices is the sessions with the luck left after spending it`() {
        // Given
        val expected = thePedlarsStall(luck = -1, listOf(Option(Option.Id("0"), "Drive them off")))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck").shop

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins cost is asked in the words the view draws it in`() {
        // Given
        val expected = theCostAsked(luck = 0)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0").prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of the story the view does not word is asked as the story asks it`() {
        // Given
        val run = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase)
        val expected = run.pending?.prompt

        // When
        val actual = run.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the step of making the hero the view draws the goblins cost as is the sessions`() {
        // Given
        val expected = theCostAsAStep(listOf(Option(Option.Id("spendLuck"), "Spend your luck"), Option(Option.Id("takeTime"), "Take your time")))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0").creation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight the view draws is the sessions with the luck there is`() {
        // Given
        val expected = theDuel(luck = 0)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0").combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight a view draws from the decision asked is the sessions, its square answering what is asked`() {
        // Given
        val pointing = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = Pointing)))
        val expected = theDuelAnswering(luck = 0, Option.Id("spendLuck"))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = pointing).answering("0").combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ended run shows no fight whatever the view draws`() {
        // Given
        val expected = null

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1", shelf = showcase).answering("1").combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the moment the view shows of what the last answer brought about is the sessions card where the decision has none`() {
        // Given
        val expected = theLuckChanged(by = -1)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck").card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the moment is gone once the next answer brings nothing about`() {
        // Given
        val expected = null

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = showcase).answering("0", "takeTime", "spendLuck", "0").card

        // Then
        assertEquals(expected, actual)
    }
}
