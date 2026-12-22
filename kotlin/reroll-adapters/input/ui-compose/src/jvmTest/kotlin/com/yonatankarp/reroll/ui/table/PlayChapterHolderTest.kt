package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.ChapterArt
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.SeenChapters
import com.yonatankarp.reroll.application.usecase.ChapterOpeningService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The title page as the holder puts it up: once in a run.
class PlayChapterHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val art = ChapterArt("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")))
    private val kept = object : SeenChapters {
        private val shown = mutableSetOf<Pair<String, String>>()

        override fun seen(run: String) = shown.filter { it.first == run }.map { it.second }.toSet()

        override fun markSeen(run: String, chapter: String) {
            shown += run to chapter
        }
    }

    // Every run started stands at the opening of the chapter.
    private val starts = object : StartRun {
        override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
            // A fresh start each time deals the same seed, so each is the same run.
            val started = WatchedStarts()(adventure, settings) as Started.Playing
            return Started.Playing(object : Session by started.session {
                override val chapter = art
            })
        }
    }

    private fun aRun(): PlayHolder {
        val cases = theRuns(starts = starts).let {
            RunCases(
                it.startRun, it.loadRun, it.answerDecision, it.saveRun, it.restartRun, it.readPicture, it.readSound, it.undoAnswer,
                ChapterOpeningService(kept),
            )
        }
        return playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), cases, table, worker).also { table.advanceUntilIdle() }
    }

    @Test
    fun `a chapter's title page goes up with its titles and is kept as shown`() {
        val first = aRun().screen.value.chapter
        assertEquals(art.chapter to cardOf(THE_OLD_ROAD).title, first?.chapter to first?.adventureTitle)
        // The same run taken up again shows it no more.
        assertNull(aRun().screen.value.chapter)
    }

    @Test
    fun `it closes when put away`() {
        val holder = aRun()
        holder.putAwayTheChapter()
        assertNull(holder.screen.value.chapter)
    }
}
