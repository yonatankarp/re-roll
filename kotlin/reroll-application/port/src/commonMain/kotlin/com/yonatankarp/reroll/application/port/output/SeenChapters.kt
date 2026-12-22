package com.yonatankarp.reroll.application.port.output

/** The chapters each run has shown the title pages of, kept apart from its saves. */
interface SeenChapters {
    /** The chapters [run] has shown. */
    fun seen(run: String): Set<String>

    /** Keeps that [run] has shown [chapter]. */
    fun markSeen(run: String, chapter: String)
}
