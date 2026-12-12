package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.AnswersInTurn
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.moment.ShopTab
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The game screen's holder at Tam's stall and at a level's choice: what is given as the answer, which tab of the
// stall is shown, and a pick chosen from its details.
class PlayMomentsHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, answers: AnswersInTurn = AnswersInTurn(), chest: Chest = Chest()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), answers, chest), table, worker).also { table.advanceUntilIdle() }

    // A ware or a pick pressed is the page's choice that gives its option; one the page does not give is pressed as a
    // choice of its own, as a press meant for another page would be.
    private fun PlayHolder.giving(option: String) {
        choose(page().choiceOf(Option.Id(option)) ?: ChoiceGroup.Choice(Option.Id(option), option, null))
        table.advanceUntilIdle()
    }

    private fun PlayHolder.page(): Page = requireNotNull(screen.value.page)

    private fun PlayHolder.pick(label: String): Creation.Choice = requireNotNull(page().levelUp).choices.first { it.label == label }

    @Test
    fun `a ware's option pressed is given as the answer`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying"))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers)
        val expected = listOf(Option.Id("buy:srd52:item/dagger"))

        // When
        holder.giving("buy:srd52:item/dagger")
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware traded is told at the stall in the words the trade was told in`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying", told = listOf(BOUGHT_A_DAGGER)))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers)
        val expected = PlayScreen.Note.Traded(BOUGHT_A_DAGGER)

        // When
        holder.giving("buy:srd52:item/dagger")
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware traded whose autosave fails tells the failure, not the trade`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying", told = listOf(BOUGHT_A_DAGGER)))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers, Chest(refusal = DISK_FULL))
        val expected = PlayScreen.Note.AutosaveFailed(DISK_FULL)

        // When
        holder.giving("buy:srd52:item/dagger")
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving the stall is told as no trade`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying", told = listOf(BOUGHT_A_DAGGER)))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers)
        val expected = null

        // When
        holder.giving(requireNotNull(holder.page().shop).leave.value)
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion the purse is short for is never given though asked for`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying"))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.giving("buy:srd52:item/potion-of-healing")
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is chosen while starting again is asked about`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall())
        val holder = aRunStandingAt(aWalkAtTheCamp(), answers)
        holder.restart()
        val expected = emptyList<Option.Id>()

        // When
        holder.choose(holder.page().numbered.first { it.label == "Trade with Tam the peddler" })
        table.advanceUntilIdle()
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall's sell tab is shown when asked for`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTamsStall())
        val expected = ShopTab.Sell

        // When
        holder.showWares(ShopTab.Sell)
        val actual = holder.screen.value.wares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no tab of a stall is taken where no stall is shown`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheCamp())
        val expected = ShopTab.Buy

        // When
        holder.showWares(ShopTab.Sell)
        val actual = holder.screen.value.wares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall a trade leads to keeps the tab shown`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTamsStall("shop-after-buying"), AnswersInTurn(aWalkAtTamsStall()))
        holder.showWares(ShopTab.Sell)
        val expected = ShopTab.Sell

        // When
        holder.giving("sell:srd52:item/dagger")
        val actual = holder.screen.value.wares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stall opened again after leaving it shows what is for sale`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTamsStall(), AnswersInTurn(aWalkAtTheCamp(), aWalkAtTamsStall()))
        holder.showWares(ShopTab.Sell)
        holder.giving("leave")
        val expected = ShopTab.Buy

        // When
        holder.choose(holder.page().numbered.first { it.label == "Trade with Tam the peddler" })
        table.advanceUntilIdle()
        val actual = holder.screen.value.wares

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's pick pressed is given as the answer though no number picks it`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTheCamp())
        val holder = aRunStandingAt(aWalkAtTheLevel(), answers)
        val expected = listOf(Option.Id("history"))

        // When
        holder.giving("history")
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick chosen from its details is given and puts them away before the answer comes`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTheCamp())
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"), answers)
        val burningHands = holder.pick("Burning Hands")
        holder.showDetails(burningHands)
        val expected: Pair<PlayScreen.Open?, List<Option.Id>> = null to listOf(burningHands.option)

        // When
        holder.choose(requireNotNull(holder.page().choiceOf(burningHands.option)))
        val open = holder.screen.value.open
        table.advanceUntilIdle()
        val actual = open to answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another pick is not given while one pick's details are open`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTheCamp())
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"), answers)
        holder.showDetails(holder.pick("Burning Hands"))
        val expected = emptyList<Option.Id>()

        // When
        holder.giving(holder.pick("Charm Person").option.value)
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val BOUGHT_A_DAGGER = "Corin Vale buys Dagger for 2 gp."
        const val DISK_FULL = "the disk is full"
    }
}
