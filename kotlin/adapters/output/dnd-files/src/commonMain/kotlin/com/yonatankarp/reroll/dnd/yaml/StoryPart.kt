package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** The D&D rule system's id, which names its effects and predicates in a story, as `dnd5.5e:shortRest`. */
internal const val DND = "dnd5.5e"

/**
 * A part of an adventure as [reads] reads it: what it plays, or each thing wrong with it. A part plays only as written,
 * so each piece of it the rules do not play yet refuses it, told at its place, and an adventure holding it does not
 * open until the rules play that piece.
 */
internal fun <T> storyPart(written: Yaml, reads: Reads<T>): Decoded<T> {
    val found = Found()
    val read = reads(written, "", found)
    return decoded(read, found)
}

/** [read] as a part of an adventure, once nothing [found] stands against it. */
internal fun <T> decoded(read: T?, found: Found): Decoded<T> {
    val refusals = found.flaws + found.notPlayed.map(::refusal)
    return if (read != null && refusals.isEmpty()) Decoded.Read(read) else Decoded.Refused(refusals)
}

/** A part of an adventure, called [name], that the rules know of and do not play yet. */
internal fun notPlayedPart(name: String): Decoded<Nothing> = Decoded.Refused(listOf(refusal(NotPlayedYet("", name))))

// A piece not played yet, as the flaw that keeps its part from being read.
private fun refusal(piece: NotPlayedYet): Flaw = Flaw(piece.at, Problem.InvalidInput)
