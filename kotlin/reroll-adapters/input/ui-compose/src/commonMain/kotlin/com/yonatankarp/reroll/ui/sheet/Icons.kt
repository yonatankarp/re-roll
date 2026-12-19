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
        Icon.Figures -> Glyph.Figures
        Icon.Quill -> Glyph.Quill
        Icon.Anvil -> Glyph.Anvil
        Icon.SwordAndShield -> Glyph.SwordAndShield
        Icon.Bullseye -> Glyph.Bullseye
        Icon.Wand -> Glyph.Wand
        Icon.Mask -> Glyph.Mask
        Icon.HeartInHand -> Glyph.HeartInHand
        Icon.Axe -> Glyph.Axe
        Icon.Lute -> Glyph.Lute
        Icon.Sun -> Glyph.Sun
        Icon.Sprout -> Glyph.Sprout
        Icon.CrossedSwords -> Glyph.CrossedSwords
        Icon.Lotus -> Glyph.Lotus
        Icon.Helm -> Glyph.Helm
        Icon.Bow -> Glyph.Bow
        Icon.Dagger -> Glyph.Dagger
        Icon.Spiral -> Glyph.Spiral
        Icon.Eye -> Glyph.Eye
        Icon.PointedHat -> Glyph.PointedHat
        Icon.Wing -> Glyph.Wing
        Icon.DragonHead -> Glyph.DragonHead
        Icon.Beard -> Glyph.Beard
        Icon.Leaf -> Glyph.Leaf
        Icon.Mushroom -> Glyph.Mushroom
        Icon.StandingStone -> Glyph.StandingStone
        Icon.Clover -> Glyph.Clover
        Icon.Laurel -> Glyph.Laurel
        Icon.Tusks -> Glyph.Tusks
        Icon.Horns -> Glyph.Horns
    }
