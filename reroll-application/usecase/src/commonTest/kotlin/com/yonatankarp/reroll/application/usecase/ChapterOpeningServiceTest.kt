package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.ChapterArt
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.SeenChapters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChapterOpeningServiceTest {
    private val art = ChapterArt("lighthouse:start", requireNotNull(PicturePath.parse("plugins/a/assets/a.png")))
    private val kept = object : SeenChapters {
        private val shown = mutableSetOf<Pair<String, String>>()

        override fun seen(run: String) = shown.filter { it.first == run }.map { it.second }.toSet()

        override fun markSeen(run: String, chapter: String) {
            shown += run to chapter
        }
    }

    private fun opening(seed: String): Session = object : Session by aRunOf(LIGHTHOUSE, seed) {
        override val chapter = art
    }

    @Test
    fun `a title page is shown once in a run, however the run is taken up again`() {
        assertEquals(art, ChapterOpeningService(kept).unseen(opening("one")))
        ChapterOpeningService(kept).markSeen(opening("one"), art.chapter)
        assertNull(ChapterOpeningService(kept).unseen(opening("one")))
    }

    @Test
    fun `a run started again shows it again`() {
        val service = ChapterOpeningService(kept)
        service.markSeen(opening("one"), art.chapter)
        assertEquals(art, service.unseen(opening("two")))
    }
}
