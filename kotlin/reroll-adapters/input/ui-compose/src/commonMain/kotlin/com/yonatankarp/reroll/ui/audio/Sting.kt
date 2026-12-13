package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Cue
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

    /** The player's own dice thrown on the table, or another fighter's die rolled on the board. */
    Dice("dice"),

    /** A blow landing. */
    Hit("hit"),

    /** A critical hit's ring over its blow. */
    Critical("critical"),

    /** A fighter falling down. */
    Down("down"),

    /** A fighter's step. */
    Step("step"),

    /** The turn passing. */
    Turn("turn"),

    /** A condition taking hold, or a save resisted. */
    Status("status"),

    /** Legendary Resistance turning a save aside. */
    Resist("resist"),

    /** A legendary action's bell. */
    Legendary("legendary"),

    /** The lair's rumble. */
    Lair("lair"),

    /** A fight beginning. */
    FightBegun("fight-start"),

    /** A fight over. */
    FightOver("fight-won"),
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

        /**
         * The sounds [cue] makes as the board plays it, together: none for the player's own roll, whose dice clatter as
         * they are thrown, nor for a spell cast or a heal, which have no sound of their own; a critical hit rings over its blow.
         */
        fun of(cue: Cue): List<Sting> = when (cue) {
            is Cue.Rolled -> if (cue.roll.mine) emptyList() else listOf(Dice)
            is Cue.Hurt -> if (cue.critical) listOf(Hit, Critical) else listOf(Hit)
            is Cue.Gained, is Cue.Resisted -> listOf(Status)
            is Cue.Healed, is Cue.Cast -> emptyList()
            is Cue.Down -> listOf(Down)
            is Cue.Began -> listOf(FightBegun)
            is Cue.Ended -> listOf(FightOver)
            is Cue.Turned -> listOf(Turn)
            is Cue.Moved -> listOf(Step)
            is Cue.Legendary -> listOf(Legendary)
            is Cue.LegendaryResistance -> listOf(Resist)
            is Cue.Lair -> listOf(Lair)
        }
    }
}
