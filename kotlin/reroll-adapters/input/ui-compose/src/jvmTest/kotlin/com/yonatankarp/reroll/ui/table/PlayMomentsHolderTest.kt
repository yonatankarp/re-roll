package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.AnswersInTurn
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.moment.ShopTab
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The game screen's holder at Tam's stall and at a level's choice: what is given as the answer, which tab of the
// stall is shown, and a pick's details opened and put away.
class PlayMomentsHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, answers: AnswersInTurn = AnswersInTurn()) =
        PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), answers), table, worker).also { table.advanceUntilIdle() }

    private fun PlayHolder.giving(option: String) {
        give(Option.Id(option))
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
    fun `nothing is given at the stall while the party's drawer is open`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTamsStall("shop-after-buying"))
        val holder = aRunStandingAt(aWalkAtTamsStall(), answers)
        holder.toggleParty()
        val expected = emptyList<Option.Id>()

        // When
        holder.giving("leave")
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
    fun `a pick's details open over the page`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"))
        val burningHands = holder.pick("Burning Hands")
        val expected = PlayScreen.Open.Details(burningHands)

        // When
        holder.openDetails(burningHands)
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the details of a pick the page does not offer are not opened`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-skill"))
        val burningHands = requireNotNull(aWalkAtTheLevel("level-up-spell").creation).choices.first()
        val expected: PlayScreen.Open? = null

        // When
        holder.openDetails(burningHands)
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick chosen from its details is given and its details are put away`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTheCamp())
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"), answers)
        val burningHands = holder.pick("Burning Hands")
        holder.openDetails(burningHands)
        val expected: Pair<List<Option.Id>, PlayScreen.Open?> = listOf(burningHands.option) to null

        // When
        holder.giving(burningHands.option.value)
        val actual = answers.asked to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another pick is not given while one pick's details are open`() {
        // Given
        val answers = AnswersInTurn(aWalkAtTheCamp())
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"), answers)
        holder.openDetails(holder.pick("Burning Hands"))
        val expected = emptyList<Option.Id>()

        // When
        holder.giving(holder.pick("Charm Person").option.value)
        val actual = answers.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer opens in place of a pick's details`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"))
        holder.openDetails(holder.pick("Burning Hands"))
        val expected = PlayScreen.Open.Party

        // When
        holder.toggleParty()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opens in place of a pick's details`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"))
        holder.openDetails(holder.pick("Burning Hands"))
        val expected = PlayScreen.Open.Journal

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details open in place of the party's drawer but never over a question`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheLevel("level-up-spell"))
        holder.toggleParty()
        holder.openDetails(holder.pick("Burning Hands"))
        holder.restart()
        val expected = PlayScreen.Open.Restarting

        // When
        holder.openDetails(holder.pick("Charm Person"))
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }
}
