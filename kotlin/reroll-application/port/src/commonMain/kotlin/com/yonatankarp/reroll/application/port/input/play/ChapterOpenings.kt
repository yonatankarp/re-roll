package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.application.port.input.picture.PicturePath

/** The title page of the chapter a scene opens: the chapter's key, `<adventure>:<scene>`, and its picture. */
data class ChapterArt(val chapter: String, val picture: PicturePath)

/** The chapters' title pages a run has still to show, each once, however the run is undone or taken up again. */
interface ChapterOpenings {
    /** The title page of the chapter [session] stands at the opening of, unless its run has shown it. */
    fun unseen(session: Session): ChapterArt?

    /** Keeps that the run of [session] has shown [chapter]'s title page. */
    fun markSeen(session: Session, chapter: String)
}
