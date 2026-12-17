package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkToASquare
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The game screen's holder with the phone's Map in the fight on the road as the old game recorded it: the board shown
// alone, and what brings the page back.
class PlayMapHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, answers: WatchedAnswers = WatchedAnswers()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), answers), table, worker)
            .also { table.advanceUntilIdle() }

    @Test
    fun `the map shows the fights board alone`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        val expected = true

        // When
        holder.showMap()
        val actual = holder.screen.value.mapped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fight going on there is no board to show alone`() {
        // Given
        val holder = aRunStandingAt(aWalkAtTheCamp())
        val expected = false

        // When
        holder.showMap()
        val actual = holder.screen.value.mapped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the map puts the partys drawer away`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        holder.toggleParty()
        val expected: PlayScreen.Open? = null

        // When
        holder.showMap()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief picked on the board alone brings the page back with the chief picked`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        holder.showMap()
        val expected = false to THE_CHIEF

        // When
        holder.pickFighter(THE_CHIEF)
        val actual = holder.screen.value.let { it.mapped to it.picked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story tab puts the board shown alone away`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        holder.showMap()
        val expected = false

        // When
        holder.close()
        val actual = holder.screen.value.mapped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the token dropped on a square on the board alone walks there and keeps the board alone`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0"), answers)
        holder.showMap()
        val expected = true to 2

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = holder.screen.value.mapped to answers.asked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight won puts the board shown alone away`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-first-turn", "combat-won"))
        holder.showMap()
        val first = requireNotNull(holder.screen.value.page).choices.first().choices.first()
        val expected = false

        // When
        holder.choose(first)
        table.advanceUntilIdle()
        val actual = holder.screen.value.mapped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the question of starting again open the map shows nothing over it`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        holder.restart()
        val expected = false to PlayScreen.Open.Restarting

        // When
        holder.showMap()
        val actual = holder.screen.value.let { it.mapped to it.open }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
    }
}
