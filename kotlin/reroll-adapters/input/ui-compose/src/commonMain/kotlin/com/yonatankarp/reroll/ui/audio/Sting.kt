package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.ui.dice.thrownBetween

/** A short sound for a moment of the story, the game's own sound named [sound]. */
enum class Sting(val sound: String) {
    /** A page turned to a new scene. */
    Page("page"),

    /** The story come to its ending. */
    Victory("victory"),

    /** The party defeated. */
    Defeat("defeat"),

    /** The player's own dice thrown on the table. */
    Dice("dice"),
    ;

    companion object {
        /**
         * The moment, if any, the run went through from [before] to [after]: its ending, or its defeat, or else the
         * player's dice thrown, or else a new scene. A run just begun, started again or taken up from a save ([begun])
         * has gone through none.
         */
        fun between(before: Session?, after: Session, begun: Boolean): Sting? = when {
            begun || before == null -> null
            after.ended != before.ended && after.ended == EndReason.Ending -> Victory
            after.ended != before.ended && after.ended == EndReason.Defeat -> Defeat
            thrownBetween(before, after).isNotEmpty() -> Dice
            after.scene != before.scene && after.scene != null -> Page
            else -> null
        }
    }
}
