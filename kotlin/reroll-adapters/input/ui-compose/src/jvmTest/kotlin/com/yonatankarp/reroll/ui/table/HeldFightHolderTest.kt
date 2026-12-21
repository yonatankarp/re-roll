package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.Ears
import com.yonatankarp.reroll.ui.fixtures.FIGHTING
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_ANSWER_TAKEN
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.aWalkUpToTheFight
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road fought from u8a with the first attack each turn offers, as the old game recorded it: the
// wizard's dagger has struck the chief, and passing the turn plays the second round; in it the chief is left on 2 hit
// points, and the wizard's shortbow then fells him, ending the fight. The holder keeps the fight as it stood before
// each answer while the answer's cues play.
class HeldFightHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, ears: Ears = Ears()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start)), table, worker, accompanist = ears).also { table.advanceUntilIdle() }

    private fun PlayHolder.answerFirst() {
        choose(checkNotNull(screen.value.page).numbered.first())
        table.advanceUntilIdle()
    }

    @Test
    fun `passing the turn holds the fight as it stood before it while the round plays`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-struck", "combat-round-two"))
        val expected = RecordedView.of("combat-struck").combat

        // When
        holder.answerFirst()
        val actual = holder.screen.value.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shot that ends the fight still holds the fight it ended`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"))
        val expected = RecordedView.of("combat-round-two").combat

        // When
        holder.answerFirst()
        val actual = holder.screen.value.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight ended keeps the chiefs token to draw while its cues play`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"))
        val expected = true

        // When
        holder.answerFirst()
        val actual = CHIEF_TOKEN in holder.screen.value.pieces

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cues put away let the fight held go`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"))
        holder.answerFirst()
        val expected: Combat? = null

        // When
        holder.putAwayTheCues()
        val actual = holder.screen.value.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that brings no cues holds no fight`() {
        // Given
        val walk = aWalkFrom("combat-struck", "combat-round-two")
        val quiet = walk.stops.getValue(THE_ANSWER_TAKEN).copy(cues = emptyList())
        val holder = aRunStandingAt(walk.copy(stops = walk.stops + (THE_ANSWER_TAKEN to quiet)))
        val expected: Combat? = null

        // When
        holder.answerFirst()
        val actual = holder.screen.value.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going into the fight as it begins holds no fight before it`() {
        // Given
        val road = aWalkUpToTheFight()
        val begun = road.stops.getValue(FIGHTING).copy(cues = RecordedView.of("combat-begun").cues)
        val holder = aRunStandingAt(road.copy(stops = road.stops + (FIGHTING to begun)))
        val expected: Combat? = null

        // When
        holder.choose(checkNotNull(holder.screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
        val actual = holder.screen.value.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each cue the board plays is heard as it plays`() {
        // Given
        val ears = Ears()
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"), ears)
        holder.answerFirst()
        val expected = RecordedView.of("combat-won").cues

        // When
        holder.screen.value.cues.indices.forEach(holder::beginCue)
        val actual: List<Cue> = ears.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cue begun again by a board drawn again is not heard again`() {
        // Given
        val ears = Ears()
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"), ears)
        holder.answerFirst()
        val expected = RecordedView.of("combat-won").cues.take(2)

        // When
        holder.beginCue(0)
        holder.beginCue(1)
        holder.beginCue(1)
        holder.beginCue(0)
        val actual: List<Cue> = ears.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting the cues away leaves no cue playing`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"))
        holder.answerFirst()
        holder.beginCue(2)
        val expected: Int? = null

        // When
        holder.putAwayTheCues()
        val actual = holder.screen.value.playing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the answer back leaves no cue playing`() {
        // Given
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won").copy(forgiving = true))
        holder.answerFirst()
        holder.beginCue(2)
        val expected: Int? = null

        // When
        holder.undo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.playing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cue skipped by putting the cues away is never heard`() {
        // Given
        val ears = Ears()
        val holder = aRunStandingAt(aWalkFrom("combat-round-two", "combat-won"), ears)
        holder.answerFirst()
        holder.beginCue(0)
        val expected = RecordedView.of("combat-won").cues.take(1)

        // When
        holder.putAwayTheCues()
        holder.beginCue(1)
        val actual: List<Cue> = ears.cues

        // Then
        assertEquals(expected, actual)
    }
}
