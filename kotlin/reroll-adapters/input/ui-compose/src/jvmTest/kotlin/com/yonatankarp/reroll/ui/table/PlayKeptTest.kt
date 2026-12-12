package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_LOADED
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.NOON
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TornSaves
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedRestarts
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the old road kept in its saves: kept after each answer, saved by the player, taken up again from a save,
// and started again.
class PlayKeptTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val beforeTheHill = SaveName(PluginId.of(THE_OLD_ROAD), "before the hill")

    private fun aRunOnTheOldRoad(chest: Chest = Chest(), restarts: WatchedRestarts = WatchedRestarts(), opening: Opening = Opening.New(emptyMap())) =
        playHolder(cardOf(THE_OLD_ROAD), opening, theRuns(chest = chest, restarts = restarts), table, worker, StoppedClock(NOON))
            .also { table.advanceUntilIdle() }

    private fun aRunLoadedAs(restored: Restored) = playHolder(
        cardOf(THE_OLD_ROAD), Opening.Load(beforeTheHill), theRuns().let { RunCases(it.startRun, TornSaves(restored), it.answerDecision, it.autosave, it.saveRun, it.restartRun, it.readPicture, it.readSound, it.undoAnswer) },
        table, worker,
    ).also { table.advanceUntilIdle() }

    private fun PlayHolder.chooseOption(option: Option.Id) {
        choose(screen.value.page!!.numbered.first { it.option == option })
        table.advanceUntilIdle()
    }

    @Test
    fun `a new run is not kept until it is answered`() {
        // Given
        val expected = false

        // When
        val actual = aRunOnTheOldRoad().screen.value.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each answer is kept under the adventures autosave as the run it leads to`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest)
        val expected = listOf<Session>(aWalkIntoTheFight(), aWalkIntoTheFight().walkedTo("safe-road"))

        // When
        holder.chooseOption(UP_THE_HILL)
        holder.chooseOption(LOOSE_AN_ARROW)
        val actual = chest.autosaved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose answer is autosaved is kept`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = true

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.screen.value.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose autosave is refused is not kept`() {
        // Given
        val holder = aRunOnTheOldRoad(Chest(refusal = "the disk is full"))
        val expected = false

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.screen.value.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the player saves is saved under the time the clock says`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest)
        val expected = listOf("2026-12-08T12:00:00Z")

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the player saves is kept and says it is saved`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = true to PlayScreen.Note.Saved

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = holder.screen.value.let { it.kept to it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves cannot keep says why and is not kept`() {
        // Given
        val holder = aRunOnTheOldRoad(Chest(refusal = "the disk is full"))
        val expected = false to PlayScreen.Note.NotSaved("the disk is full")

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = holder.screen.value.let { it.kept to it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what came of a save is put away with the next answer`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.save()
        table.advanceUntilIdle()
        val expected: PlayScreen.Note? = null

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is saved while a question is put over the page`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest).apply { restart() }
        val expected = emptyList<String>()

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is saved once the story has ended`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest).apply {
            chooseOption(UP_THE_HILL)
            chooseOption(LOOSE_AN_ARROW)
        }
        val expected = emptyList<String>()

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run is saved while the journal is open over the page, which stays open`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest).apply { toggleJournal() }
        val expected = listOf("2026-12-08T12:00:00Z") to PlayScreen.Open.Journal

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList() to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restarting asks first`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = PlayScreen.Open.Restarting

        // When
        holder.restart()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restarting an ended story asks nothing`() {
        // Given
        val holder = aRunOnTheOldRoad().apply {
            chooseOption(UP_THE_HILL)
            chooseOption(LOOSE_AN_ARROW)
        }
        val expected: PlayScreen.Open? = null

        // When
        holder.restart()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starting again as asked starts the run again and shows the new runs first page not yet kept`() {
        // Given
        val restarts = WatchedRestarts()
        val holder = aRunOnTheOldRoad(restarts = restarts).apply { chooseOption(UP_THE_HILL) }
        holder.restart()
        val expected = Triple(listOf<Session>(aWalkIntoTheFight()), Page.of(aWalkOnTheOldRoad(seed = "again 1")), false)

        // When
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = Triple(restarts.asked.toList(), holder.screen.value.page, holder.screen.value.kept)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping on playing when asked to restart starts nothing again`() {
        // Given
        val restarts = WatchedRestarts()
        val holder = aRunOnTheOldRoad(restarts = restarts)
        holder.restart()
        val expected = emptyList<Session>()

        // When
        holder.close()
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = restarts.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up from its save shows the page it was saved at and is kept`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(at = "fight"), beforeTheHill.name) }
        val expected = Page.of(aWalkOnTheOldRoad(at = "fight")) to true

        // When
        val actual = aRunOnTheOldRoad(chest, opening = Opening.Load(beforeTheHill)).screen.value.let { it.page to it.kept }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that is no longer there says so`() {
        // Given
        val expected = PlayScreen.Run.Refused(Notice("This save is no longer there."), retries = false)

        // When
        val actual = aRunOnTheOldRoad(opening = Opening.Load(beforeTheHill)).screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be read says so with what the saves said in its details`() {
        // Given
        val expected = PlayScreen.Run.Refused(Notice(CANNOT_BE_LOADED, listOf("Permission denied")))

        // When
        val actual = aRunLoadedAs(Restored.NotRead("Permission denied")).screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose adventure cannot be opened says so with what is wrong in its files in its details`() {
        // Given
        val expected = PlayScreen.Run.Refused(Notice(CANNOT_BE_PLAYED, listOf("[$THE_OLD_ROAD] scenes.yaml: unknown scene")))

        // When
        val actual = aRunLoadedAs(Restored.Unplayable(listOf(Issue(THE_OLD_ROAD, "scenes.yaml", "unknown scene")))).screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save its adventure refuses says so with each thing found wrong in its details, offering no try again`() {
        // Given
        val expected = PlayScreen.Run.Refused(Notice(CANNOT_BE_LOADED, listOf("The save file isn't a save", "This save is of the adventure \"$THE_LIGHTHOUSE\", not \"$THE_OLD_ROAD\"")), retries = false)

        // When
        val actual = aRunLoadedAs(Restored.Refused(listOf(Loaded.Finding.Unreadable(SaveFlaw.Garbled), Loaded.Finding.AnotherAdventure(PluginId.of(THE_LIGHTHOUSE), PluginId.of(THE_OLD_ROAD))))).screen.value.run

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be read offers try again, as reading it again may work`() {
        // Given
        val expected = true

        // When
        val actual = (aRunLoadedAs(Restored.NotRead("Permission denied")).screen.value.run as? PlayScreen.Run.Refused)?.retries

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save taken up under plugins changed since tells each of them`() {
        // Given
        val changed = listOf(Loaded.Changed(PluginId.of(THE_OLD_ROAD)), Loaded.Changed(PluginId.of("lanterns")))
        val expected = PlayScreen.Note.Changed(changed.map(Loaded.Changed::said))

        // When
        val actual = aRunLoadedAs(Restored.Playing(aWalkOnTheOldRoad(), changed)).screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save taken up under plugins as they were tells nothing`() {
        // Given
        val expected: PlayScreen.Note? = null

        // When
        val actual = aRunLoadedAs(Restored.Playing(aWalkOnTheOldRoad())).screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the plugins changed since a save are told once, gone with the next answer`() {
        // Given
        val holder = aRunLoadedAs(Restored.Playing(aWalkOnTheOldRoad(), listOf(Loaded.Changed(PluginId.of(THE_OLD_ROAD)))))
        val expected: PlayScreen.Note? = null

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }
}
