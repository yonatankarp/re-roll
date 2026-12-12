package com.yonatankarp.reroll.ui.sheet

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.ui.look.Glyph

/** The book's picture for each of the pictures a rule system puts beside what it shows. */
internal val Icon.glyph: Glyph
    get() = when (this) {
        Icon.Hit -> Glyph.Hit
        Icon.Miss -> Glyph.Miss
        Icon.Spell -> Glyph.Spell
        Icon.Success -> Glyph.Check
        Icon.Failure -> Glyph.Close
        Icon.ShortRest -> Glyph.ShortRest
        Icon.LongRest -> Glyph.LongRest
        Icon.Weapon -> Glyph.Weapon
        Icon.Armor -> Glyph.Armor
        Icon.Potion -> Glyph.Potion
        Icon.Gear -> Glyph.Gear
    }
