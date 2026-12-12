package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.DUCK_INTO_THE_DITCH
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.HELD_FAST
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_COVER
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTED
import com.yonatankarp.reroll.ui.fixtures.RUN_FOR_IT
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TURN_HOME
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedRestarts
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val swift = mapOf(PACE.id to Option.Id("swift"))

    private fun aRunOnTheOldRoad(
        starts: WatchedStarts = WatchedStarts(),
        answers: WatchedAnswers = WatchedAnswers(),
        gallery: Gallery = Gallery(),
        settings: Map<SystemSetting.Id, Option.Id> = swift,
        restarts: WatchedRestarts = WatchedRestarts(),
    ) = playHolder(cardOf(THE_OLD_ROAD), Opening.New(settings), theRuns(starts, answers, restarts = restarts, pictures = theGallery(gallery)), table, worker)

    private fun PlayHolder.page(): Page = when (val run = screen.value.run) {
        PlayScreen.Run.Opening, is PlayScreen.Run.Refused -> error("No page is shown")
        is PlayScreen.Run.Playing -> run.page
    }

    private fun PlayHolder.chooseOption(option: Option.Id) {
        choose(page().numbered.first { it.option == option })
        table.advanceUntilIdle()
    }

    @Test
    fun `the run is opening until the game has started it`() {
        // Given
        val expected = PlayScreen.Run.Opening

        // When
        val actual = aRunOnTheOldRoad().screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the run starts with the adventure and the settings chosen`() {
        // Given
        val starts = WatchedStarts()
        aRunOnTheOldRoad(starts)
        val expected = listOf(PluginId.of(THE_OLD_ROAD) to swift)

        // When
        table.advanceUntilIdle()
        val actual = starts.asked.map { (adventure, settings, _) -> adventure to settings }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the run is started off the thread that draws`() {
        // Given
        val starts = WatchedStarts()
        val expected = "a worker"

        // When
        Executors.newSingleThreadExecutor { Thread(it, expected) }.asCoroutineDispatcher().use { pool ->
            runBlocking { playHolder(cardOf(THE_OLD_ROAD), Opening.New(swift), theRuns(starts, WatchedAnswers()), this, pool) }
        }
        val actual = starts.asked.single().third

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a started run shows the page its first session gives`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = Page.of(aWalkOnTheOldRoad())

        // When
        table.advanceUntilIdle()
        val actual = holder.page()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played is refused with what is wrong in its files in its details`() {
        // Given
        val holder = aRunOnTheOldRoad(WatchedStarts(opens = false))
        val expected = PlayScreen.Run.Refused(Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played shows its cover`() {
        // Given
        val gallery = Gallery()
        val holder = aRunOnTheOldRoad(WatchedStarts(opens = false), gallery = gallery)
        val expected = listOf(OLD_ROAD_COVER) to true

        // When
        table.advanceUntilIdle()
        val actual = gallery.asked.map { it.first } to (holder.screen.value.picture != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice that carries the story on is answered and its page shown`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        val expected = Page.of(aWalkIntoTheFight())

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.page()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice is answered off the thread that draws`() {
        // Given
        val answers = WatchedAnswers()
        val expected = "a worker"

        // When
        Executors.newSingleThreadExecutor { Thread(it, expected) }.asCoroutineDispatcher().use { pool ->
            runBlocking {
                val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(swift), theRuns(WatchedStarts(), answers), this, pool)
                holder.screen.first { it.run is PlayScreen.Run.Playing }
                holder.choose(holder.page().numbered.first { it.option == UP_THE_HILL })
            }
        }
        val actual = answers.asked.single().second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice pressed twice before the game answers is answered once`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers)
        table.advanceUntilIdle()
        val hillPath = holder.page().numbered.first { it.option == UP_THE_HILL }
        val expected = listOf(UP_THE_HILL)

        // When
        holder.choose(hillPath)
        holder.choose(hillPath)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused answer is told in the words the game gives and the page stays`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        holder.chooseOption(UP_THE_HILL)
        val expected = HELD_FAST to Page.of(aWalkIntoTheFight())

        // When
        holder.chooseOption(RUN_FOR_IT)
        val actual = holder.screen.value.refusal to holder.page()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the refusal is put away once an answer is taken`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        holder.chooseOption(UP_THE_HILL)
        holder.chooseOption(RUN_FOR_IT)

        // When
        holder.chooseOption(DUCK_INTO_THE_DITCH)
        val actual = holder.screen.value.refusal

        // Then
        assertNull(actual)
    }

    @Test
    fun `a choice that ends the adventure early is put to the player before it is answered`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers)
        table.advanceUntilIdle()
        val turnHome = holder.page().numbered.first { it.option == TURN_HOME }
        val expected = PlayScreen.Open.EndingEarly(turnHome) to emptyList<Option.Id>()

        // When
        holder.choose(turnHome)
        table.advanceUntilIdle()
        val actual = holder.screen.value.open to answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending the adventure there answers the choice asked about`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        holder.chooseOption(TURN_HOME)
        val expected = null to Page.of(aWalkOnTheOldRoad().walkedTo("home"))

        // When
        holder.endHere()
        table.advanceUntilIdle()
        val actual = holder.screen.value.open to holder.page()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping on playing puts the choice away and answers nothing`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers)
        table.advanceUntilIdle()
        holder.chooseOption(TURN_HOME)
        val expected = null to emptyList<Option.Id>()

        // When
        holder.close()
        table.advanceUntilIdle()
        val actual = holder.screen.value.open to answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other choice is taken while one is being asked about`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers)
        table.advanceUntilIdle()
        holder.chooseOption(TURN_HOME)
        val expected = emptyList<Option.Id>()

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice that ends the adventure early is not put to the player while the game works on another`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        val hillPath = holder.page().numbered.first { it.option == UP_THE_HILL }
        val turnHome = holder.page().numbered.first { it.option == TURN_HOME }

        // When
        holder.choose(hillPath)
        holder.choose(turnHome)
        val actual = holder.screen.value.open

        // Then
        assertNull(actual)
    }

    @Test
    fun `a choice pressed on the page before is not taken on the page after`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers)
        table.advanceUntilIdle()
        val turnHome = holder.page().numbered.first { it.option == TURN_HOME }
        holder.chooseOption(UP_THE_HILL)
        val expected = listOf(UP_THE_HILL) to null

        // When
        holder.choose(turnHome)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first } to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new page puts away the choice being asked about`() {
        // Given
        val holder = aRunOnTheOldRoad()
        table.advanceUntilIdle()
        holder.chooseOption(TURN_HOME)

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.open

        // Then
        assertNull(actual)
    }

    @Test
    fun `playing again starts the ended run again and shows the new runs first page`() {
        // Given
        val restarts = WatchedRestarts()
        val holder = aRunOnTheOldRoad(restarts = restarts)
        table.advanceUntilIdle()
        holder.chooseOption(UP_THE_HILL)
        holder.chooseOption(LOOSE_AN_ARROW)
        val expected = listOf<Session>(aWalkIntoTheFight().walkedTo("safe-road")) to Page.of(aWalkOnTheOldRoad(seed = "again 1"))

        // When
        holder.playAgain()
        table.advanceUntilIdle()
        val actual = restarts.asked to holder.page()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scene's own painting is shown`() {
        // Given
        val gallery = Gallery()
        val holder = aRunOnTheOldRoad(gallery = gallery)
        val expected = listOf(ROAD_PAINTED) to true

        // When
        table.advanceUntilIdle()
        val actual = gallery.asked.map { it.first } to (holder.screen.value.picture != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no painting of its own shows the adventure's cover`() {
        // Given
        val gallery = Gallery()
        val holder = aRunOnTheOldRoad(gallery = gallery)
        table.advanceUntilIdle()
        val expected = listOf(ROAD_PAINTED, OLD_ROAD_COVER) to true

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = gallery.asked.map { it.first } to (holder.screen.value.picture != null)

        // Then
        assertEquals(expected, actual)
    }

    // The fight and the hollow beyond it show the cover, which the gallery has nothing at, so the cache keeps nothing.
    @Test
    fun `a painting that could not be read is not asked for again while the scenes keep it`() {
        // Given
        val gallery = Gallery(lost = setOf(OLD_ROAD_COVER))
        val holder = aRunOnTheOldRoad(gallery = gallery)
        table.advanceUntilIdle()
        holder.chooseOption(UP_THE_HILL)
        val expected = listOf(ROAD_PAINTED, OLD_ROAD_COVER)

        // When
        holder.chooseOption(DUCK_INTO_THE_DITCH)
        val actual = gallery.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    // The fight and the hollow beyond it have no painting of their own, so both show the adventure's cover.
    @Test
    fun `a painting already shown is not read again`() {
        // Given
        val gallery = Gallery()
        val holder = aRunOnTheOldRoad(gallery = gallery)
        table.advanceUntilIdle()
        holder.chooseOption(UP_THE_HILL)
        val expected = listOf(ROAD_PAINTED, OLD_ROAD_COVER)

        // When
        holder.chooseOption(DUCK_INTO_THE_DITCH)
        val actual = gallery.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice the page does not offer while no run is under way is not answered`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(WatchedStarts(opens = false), answers)
        table.advanceUntilIdle()
        val expected = emptyList<Option.Id>()

        // When
        holder.choose(ChoiceGroup.Choice(UP_THE_HILL, "Take the hill path", null))
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }
}
