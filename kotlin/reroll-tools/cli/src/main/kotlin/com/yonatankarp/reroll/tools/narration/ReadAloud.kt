package com.yonatankarp.reroll.tools.narration

import kotlin.math.abs
import kotlin.math.roundToInt

// How a scene is read aloud, as the TypeScript narrator read it (engine/shell/read-aloud.ts, tag ts-last): game terms
// said as words, short sentences read together so the voice keeps its tone, and each piece trimmed of the voice's own
// uneven silence and given an even pause before it.

private const val SENTENCE_PAUSE = 0.35 // seconds before each piece after a paragraph's first
private const val PARAGRAPH_PAUSE = 0.7
private const val SHORT = 60 // characters: a sentence this short is read with its neighbour
private const val LONGEST = 220 // characters a joined piece stays under, well inside Kokoro's 510 tokens
private const val FIRST = 100 // characters the scene's first piece stays under
private const val QUIET = 0.004f // below this, a sample at a piece's edge counts as silence
private const val TAIL = 0.06 // seconds kept after the last sound, so endings like "s" aren't cut
private const val FADE = 0.005 // seconds faded in and out at the cut, so it doesn't click

private val COINS = mapOf("cp" to "copper pieces", "sp" to "silver pieces", "ep" to "electrum pieces", "gp" to "gold pieces", "pp" to "platinum pieces")
private val DICE = Regex("\\b(\\d+)?d(\\d+)(?:\\s*([+−-])\\s*(\\d+))?\\b")

/** Game shorthand as it would be said at the table. The text itself is unchanged; this is only what is read. */
fun spokenText(text: String): String = text
    .replace(DICE) { dice ->
        val (count, sides, sign, bonus) = dice.destructured
        val bonusSaid = if (sign.isNotEmpty() && bonus.isNotEmpty()) " ${if (sign == "+") "plus" else "minus"} $bonus" else ""
        "${if (count.isNotEmpty()) "$count " else ""}D $sides$bonusSaid"
    }
    .replace(Regex("(^|[\\s(])\\+(\\d+)"), "$1plus $2")
    .replace(Regex("\\b(\\d+)\\s*(cp|sp|ep|gp|pp)\\b")) { coin ->
        val (count, kind) = coin.destructured
        val name = COINS.getValue(kind)
        "$count ${if (count == "1") name.removeSuffix("s") else name}"
    }
    .replace(Regex("\\b(\\d+)\\s*ft\\.?(?=\\W|$)"), "$1 feet")
    .replace(Regex("\\b(\\d+)\\s*lb\\.?(?=\\W|$)"), "$1 pounds")
    .replace(Regex("\\bDC\\b"), "D C")
    .replace(Regex("\\bAC\\b"), "A C")
    .replace(Regex("\\bHP\\b"), "hit points")
    .replace(Regex("\\bXP\\b"), "X P")

/** The text's paragraphs, each on one line. */
fun paragraphs(text: String): List<String> =
    text.split(Regex("\n$SPACE*\n")).map { it.replace(Regex("$SPACE+"), " ").trim() }.filter { it.isNotEmpty() }

/** Sentences joined where one of a pair is short, the first piece held under [first] characters. */
fun groupSentences(sentences: List<String>, first: Int = LONGEST): List<String> {
    val groups = mutableListOf<String>()
    for (sentence in sentences) {
        val last = groups.lastOrNull()
        val room = if (groups.size == 1) first else LONGEST
        if (last != null && (last.length < SHORT || sentence.length < SHORT) && last.length + sentence.length < room) {
            groups[groups.lastIndex] = "$last $sentence"
        } else {
            groups += sentence
        }
    }
    return groups
}

/** A piece without its own leading and trailing silence, faded at the cuts, after [pause] seconds of quiet. */
fun evenOut(samples: FloatArray, rate: Int, pause: Double): FloatArray {
    var start = 0
    while (start < samples.size && abs(samples[start]) < QUIET) start++
    var end = samples.size
    while (end > start && abs(samples[end - 1]) < QUIET) end--
    end = minOf(samples.size, end + (TAIL * rate).roundToInt())
    val lead = (pause * rate).roundToInt()
    val out = FloatArray(lead + end - start)
    samples.copyInto(out, lead, start, end)
    val fade = minOf((FADE * rate).roundToInt(), (end - start) / 2)
    for (i in 0 until fade) {
        val gain = i.toFloat() / fade
        out[lead + i] *= gain
        out[out.size - 1 - i] *= gain
    }
    return out
}

/** A piece of a text to read, after [pause] seconds of quiet. */
data class Piece(val text: String, val pause: Double)

/** The pieces [text] is read in: its spoken words, a paragraph at a time, a sentence or a few short ones at a time. */
fun piecesOf(text: String): List<Piece> = paragraphs(spokenText(text)).flatMapIndexed { p, paragraph ->
    groupSentences(sentences(paragraph), if (p == 0) FIRST else LONGEST).mapIndexed { g, piece ->
        Piece(piece, if (g > 0) SENTENCE_PAUSE else if (p > 0) PARAGRAPH_PAUSE else 0.0)
    }
}

/** [text] read aloud by [voice]'s [synth], a piece at a time, as one clip at [SAMPLE_RATE]. */
fun readAloud(text: String, voice: String, synth: SpeechSynthesizer): FloatArray {
    val pieces = piecesOf(text).map { evenOut(synth.read(it.text, voice), SAMPLE_RATE, it.pause) }
    val all = FloatArray(pieces.sumOf { it.size })
    var at = 0
    for (piece in pieces) {
        piece.copyInto(all, at)
        at += piece.size
    }
    return all
}
