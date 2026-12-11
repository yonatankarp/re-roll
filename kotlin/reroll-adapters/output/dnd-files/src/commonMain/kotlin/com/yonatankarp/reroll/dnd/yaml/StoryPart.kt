package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Reads

/** The D&D rule system's id, which names its effects and predicates in a story, as `dnd5.5e:shortRest`. */
internal const val DND = "dnd5.5e"

/**
 * A part of an adventure as [reads] reads it: what it plays, with each piece of it the rules do not play yet told
 * beside it, or each thing wrong with it. A piece left off may only take away something apart, as a lair's actions;
 * one whose absence would change a roll, a total or what is seen refuses the part, as does a part the rules cannot
 * play at all, as a check with a tool, each named by what is not played, so an adventure holding it does not open
 * until the rules play it.
 */
internal fun <T> storyPart(written: Yaml, reads: Reads<T>): Decoded<T> {
    val found = Found()
    val read = reads(written, "", found)
    return decoded(read, found)
}

/** [read] as a part of an adventure, once nothing [found] stands against it. */
internal fun <T> decoded(read: T?, found: Found): Decoded<T> = when {
    found.flaws.isNotEmpty() -> Decoded.Refused(found.flaws)
    found.refusing.isNotEmpty() -> Decoded.Refused(found.refusing.map(::refusal))
    read == null -> Decoded.Refused(found.notPlayed.map(::refusal))
    else -> Decoded.Read(read, found.notPlayed)
}

/** A part of an adventure, called [name], that the rules know of and do not play yet. */
internal fun notPlayedPart(name: String): Decoded<Nothing> = Decoded.Refused(listOf(refusal(NotPlayedYet("", name))))

// What is not played of a part the rules cannot play at all, as the flaw that keeps it from being read.
private fun refusal(piece: NotPlayedYet): Flaw = Flaw(piece.at, Problem.InvalidInput)
