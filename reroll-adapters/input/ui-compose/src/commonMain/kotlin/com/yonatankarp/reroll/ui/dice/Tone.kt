package com.yonatankarp.reroll.ui.dice

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Dice
import com.yonatankarp.reroll.ui.look.Dice.gained
import com.yonatankarp.reroll.ui.look.Dice.harm
import com.yonatankarp.reroll.ui.look.Dice.lost
import com.yonatankarp.reroll.ui.look.Dice.perfect
import com.yonatankarp.reroll.ui.look.Dice.told
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Scheme

/** The colours of the pill under a die, in [scheme], for a roll that came out so for the party. */
internal fun Roll.Verdict.pill(scheme: Scheme): Dice.Pill = when (this) {
    Roll.Verdict.Gained -> scheme.gained
    Roll.Verdict.Perfect -> scheme.perfect
    Roll.Verdict.Lost -> scheme.lost
    Roll.Verdict.Harm -> scheme.harm
    Roll.Verdict.Told -> scheme.told
}

/** The mark beside the pill's words, so the colour is never the only cue, none for a roll with nothing to reach. */
internal val Roll.Verdict.glyph: Glyph?
    get() = when (this) {
        Roll.Verdict.Gained -> Glyph.Check
        Roll.Verdict.Perfect -> Glyph.Star
        Roll.Verdict.Lost -> Glyph.Minus
        Roll.Verdict.Harm -> Glyph.Dying
        Roll.Verdict.Told -> null
    }
