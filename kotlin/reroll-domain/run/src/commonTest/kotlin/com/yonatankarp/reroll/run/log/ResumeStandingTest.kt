package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.CroupierFrame
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.taken
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// The croupier marks each of the two bets on the floor and deals once for each, so its first deal is stacked with one
// mark made and its second with two. Taken up by a croupier who deals only from so many marks, each deal is held to
// the marks made just before it was stacked.

/** Each bet marked, then dealt on. */
private val MARK_THEN_DEAL = Call(listOf(Occurrence.Own(Marked)), listOf(Next.Run(CroupierFrame.Deal(Call()))))

private val THE_CROUPIER = PluginId.of("croupier")

private val CHIPS = Seed("chips")

/** The two bets placed, under a croupier who marks each and then deals on it. */
private fun theBetsPlaced() =
    aSaveOf(Game(Croupier(onEffect = MARK_THEN_DEAL), casino).logOf("chips", "bet"), system = THE_CROUPIER, seed = CHIPS)

/** A croupier who marks each bet and deals on it, and deals only once it has marked [dealsFrom] times. */
private fun aCroupierDealingFrom(dealsFrom: Int) = Game(Croupier(onEffect = MARK_THEN_DEAL, dealsFrom = dealsFrom), casino)

class ResumeStandingTest {
    @Test
    fun `a save whose every frame stands where it was stacked is taken up where its log leaves it`() {
        // Given
        val save = theBetsPlaced()
        val taking = aCroupierDealingFrom(1)
        val expected = taking.fold(save.log)

        // When
        val actual = taking.resume(save).taken

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with a frame stacked where the rules say it cannot stand is refused as damaged`() {
        // Given
        val save = theBetsPlaced()
        val expected = Resumption.Refused(listOf(Resumption.Finding.Damaged))

        // When
        val actual = aCroupierDealingFrom(2).resume(save)

        // Then
        assertEquals(expected, actual)
    }
}
