package com.yonatankarp.reroll.dnd.yaml

/**
 * A piece of an entry the rules do not play yet, left out of what the entry plays: the [piece], in the content's own
 * word for it (a key, as `weightLb`, or a kind of a list's item, as a weapon's `heavy` property), [at] its place in the
 * entry, as `levels.3.choices.0`, "" for all of it. Every such piece is told, so none is dropped unseen, and the list of them is what is
 * left to play.
 */
data class NotPlayedYet(val at: String, val piece: String) {
    init {
        require(piece.isNotBlank()) { "A piece not played yet is named" }
    }
}
