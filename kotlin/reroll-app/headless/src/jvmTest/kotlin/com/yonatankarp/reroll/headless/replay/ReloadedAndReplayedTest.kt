// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless.replay

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.headless.OneSeed
import com.yonatankarp.reroll.headless.Restores
import com.yonatankarp.reroll.headless.ShownOtherwise
import com.yonatankarp.reroll.headless.theD6Packs
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

// A run the soak plays again is first saved and taken up again, and only the very run it was is played again: one taken
// up as another run, or not taken up at all, is refused in words that say which.
class ReloadedAndReplayedTest {
    private val content = theD6Packs()
    private val store = FileSaveStore(Files.createTempDirectory("saves"))

    private fun startedFrom(seed: String): Session = when (val started = StartRunService(content, OneSeed(seed), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

    private fun said(replayed: Replayed): String = when (replayed) {
        is Replayed.Again -> "played again"
        is Replayed.Refused -> replayed.reason.said
    }

    @Test
    fun `a run taken up from its save as the run it was is played again to the same run`() {
        // Given
        val run = startedFrom("bot-4")
        val expected: SavedText? = run.saved()

        // When
        val replayed = ReloadedAndReplayed(SaveRunService(store), LoadRunService(content, store), ReplayRunService)(run)
        val actual = (replayed as? Replayed.Again)?.session?.saved()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose save is taken up as another run is refused`() {
        // Given
        val another = Restores(Restored.Playing(startedFrom("bot-5")))
        val expected = "Its save was taken up as another run"

        // When
        val actual = said(ReloadedAndReplayed(SaveRunService(store), another, ReplayRunService)(startedFrom("bot-4")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose save is taken up as the same text but showing another run is refused`() {
        // Given
        val run = startedFrom("bot-4")
        val shownOtherwise = Restores(Restored.Playing(ShownOtherwise(run)))
        val expected = "Its save was taken up showing another run"

        // When
        val actual = said(ReloadedAndReplayed(SaveRunService(store), shownOtherwise, ReplayRunService)(run))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose save is not found again is refused`() {
        // Given
        val nothing = Restores(Restored.NoSuchSave)
        val expected = "Its save was not found"

        // When
        val actual = said(ReloadedAndReplayed(SaveRunService(store), nothing, ReplayRunService)(startedFrom("bot-4")))

        // Then
        assertEquals(expected, actual)
    }
}
