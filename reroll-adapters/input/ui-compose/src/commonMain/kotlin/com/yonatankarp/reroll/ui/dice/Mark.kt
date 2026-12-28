package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Glyph

/** How a roll that had something to reach came out, by its [word], the [glyph] beside it, and whether it went the roller's way ([good]). */
internal enum class Mark(val word: String, val glyph: Glyph, val good: Boolean) {
    Success("Success", Glyph.Check, true),
    Failure("Failure", Glyph.Close, false),
    Hit("Hit", Glyph.Hit, true),
    Miss("Miss", Glyph.Miss, false),
}

/** How this roll came out, none where it had nothing to reach. */
internal val Roll.mark: Mark?
    get() = when (outcome) {
        Roll.Outcome.Success -> Mark.Success
        Roll.Outcome.Failure -> Mark.Failure
        Roll.Outcome.Hit -> Mark.Hit
        Roll.Outcome.Miss -> Mark.Miss
        Roll.Outcome.None -> null
    }

/** The roll read out as one: "Who · what · the arithmetic", then the outcome's word. */
internal val Roll.readOut: String
    get() = listOfNotNull("$actor · $label · $math", mark?.word?.lowercase()).joinToString(", ")
