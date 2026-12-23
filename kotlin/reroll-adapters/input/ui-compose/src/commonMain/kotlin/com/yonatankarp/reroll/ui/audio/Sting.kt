package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.ui.dice.thrownBetween

/** A short sound for a moment of the story, the game's own sound named [sound], played at [gain]. */
enum class Sting(val sound: String, val gain: Float = MOMENT_GAIN) {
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

    /** A rest taken at the camp. */
    Rest("rest"),

    /** A merchant's stall opened. */
    Shop("shop"),

    /** A level reached: a moment to celebrate come above the choices. */
    // shortcut: plays the ending's CC0 jingle, since no level-up.ogg was fetched (a download needs the owner's yes); cut
    // one from Kenney's Music Jingles, as the other stings are, credit it in credits.json and name it here.
    LevelUp("victory"),

    /** Coins: a card of money come above the choices, such as treasure found, or a ware traded at a stall; softer than a moment. */
    Coins("coins", gain = COINS_GAIN),
    ;

    companion object {
        /**
         * The moments the run went through from [before] to [after]: its ending, or its defeat, or else the player's dice
         * thrown, or else a new scene; and beside that a rest taken, a stall opened, the fanfare of a moment to celebrate
         * come as the run went on, such as a level reached, which a run taken back to it does not reach again, and the
         * coins of a card of money come or a ware traded. A run just begun, started again or taken up from a save
         * ([begun]) has gone through none.
         */
        fun between(before: Session?, after: Session, begun: Boolean): List<Sting> {
            if (begun || before == null) return emptyList()
            val answered = after.inputs.drop(before.inputs.size).filterIsInstance<Input.Answer>().map { it.option }
            val wares = before.shop?.let { it.buy + it.sell }.orEmpty().mapNotNull { it.option }
            return listOfNotNull(
                when {
                    after.ended != before.ended && after.ended == EndReason.Ending -> Victory
                    after.ended != before.ended && after.ended == EndReason.Defeat -> Defeat
                    thrownBetween(before, after).isNotEmpty() -> Dice
                    after.scene != before.scene && after.scene != null -> Page
                    else -> null
                },
                Rest.takeIf { before.rests.any { it.option in answered } },
                Shop.takeIf { after.shop != null && before.shop == null },
                LevelUp.takeIf { after.card?.fanfare == true && after.card != before.card && after.inputs.size > before.inputs.size },
                Coins.takeIf { answered.any { it in wares } || (after.card?.icon == Card.Icon.Coin && after.card != before.card) },
            )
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

/** The level every moment's sound is played at. */
private const val MOMENT_GAIN = 0.5f

/** The coins' level, below a moment's. */
private const val COINS_GAIN = 0.315f
