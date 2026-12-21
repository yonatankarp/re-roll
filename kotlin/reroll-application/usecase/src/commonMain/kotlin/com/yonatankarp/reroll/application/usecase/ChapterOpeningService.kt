package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.ChapterArt
import com.yonatankarp.reroll.application.port.input.play.ChapterOpenings
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.SeenChapters

/** The title pages still to show, those shown kept in [chapters]. A run is its adventure and the seed it began with. */
class ChapterOpeningService(private val chapters: SeenChapters) : ChapterOpenings {
    override fun unseen(session: Session): ChapterArt? = session.chapter?.takeUnless { it.chapter in chapters.seen(run(session)) }

    override fun markSeen(session: Session, chapter: String) = chapters.markSeen(run(session), chapter)

    private fun run(session: Session) = "${session.adventure}:${session.seed}"
}
