package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Pick
import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.blackbox.Screen

/** A case played, with what each of its commands showed and the session on screen after it. */
internal class WatchedCase(val case: Case, val played: List<Pair<Played, Session?>>) {
    /** The session on screen when the command at [step] was given; none before a start. */
    fun before(step: Int): Session? = played.getOrNull(step - 1)?.second

    /** The case's step [step], by its pack, adventure and name. */
    fun named(step: Int): String = "${case.listed.pack}/${case.listed.adventure}/${case.listed.name} step $step"
}

/** The screen this shows; none for a command owed or one that stopped the case. */
internal fun Played.screenOrNull(): Screen? = when (this) {
    is Played.Shown -> screen
    is Played.Stopped -> null
}

/** Every case the corpus lists, of both packs, each played once and watched. */
internal val watchedCases: List<WatchedCase> by lazy {
    corpus.map { Case.of(it.pack, it.adventure, it.name) }.map { WatchedCase(it, it.playedWatched()) }
}

/**
 * Every D&D case the corpus lists as the earlier game recorded it, each played once and watched: its recording kept
 * under [EARLIER] where this game has recorded it afresh, its own file otherwise. The earlier game is the oracle these
 * are compared with.
 */
internal val earlierDndCases: List<WatchedCase> by lazy {
    corpus.filter { it.pack == "dnd" }
        .map { if (it.keptEarlier()) Case.of(it.pack, it.adventure, it.name, EARLIER) else Case.of(it.pack, it.adventure, it.name) }
        .map { WatchedCase(it, it.playedWatched()) }
}

/** The place this command picks a choice by, counted from 1; none for any other command. */
internal fun Command.place(): Double? = when (this) {
    is Command.Choose -> when (val pick = pick) {
        is Pick.Place -> pick.number
        is Pick.Text -> null
    }
    is Command.Start, is Command.Restart, is Command.Act, is Command.Save, is Command.Load, Command.ListSaves,
    is Command.Delete,
    -> null
}

/** What a black box picks at [place] of these, counted from 1: the one there, none past either end or between. */
internal fun <T> List<T>.at(place: Double): T? = filterIndexed { index, _ -> index + 1.0 == place }.singleOrNull()
