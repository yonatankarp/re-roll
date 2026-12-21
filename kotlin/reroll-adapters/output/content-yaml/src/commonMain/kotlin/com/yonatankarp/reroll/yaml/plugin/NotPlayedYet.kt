package com.yonatankarp.reroll.yaml.plugin

/**
 * A piece of a value the rule system reads and does not play yet, left out of what the value plays: the [piece], in
 * the content's own word for it (a key, as `weightLb`, or a value of a closed set, as a weapon's `heavy` property),
 * [at] its place in the value, as `levels.3.choices.0`, "" for all of it. Every such piece is told, never dropped
 * unseen and never a refusal, so the list of them is what is left to play. A part of a story the system cannot play at
 * all is no such piece: it is refused.
 */
data class NotPlayedYet(val at: String, val piece: String) {
    init {
        require(piece.isNotBlank()) { "A piece not played yet is named" }
    }

    /** This piece of a value that is itself [place] in what holds it: `place.at`, or either alone when one is "". */
    internal fun within(place: String): NotPlayedYet =
        NotPlayedYet(listOf(place, at).filter { it.isNotEmpty() }.joinToString("."), piece)
}
