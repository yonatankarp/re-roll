package com.yonatankarp.reroll.ui.sheet

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.ui.look.Glyph
import kotlin.test.Test
import kotlin.test.assertEquals

// The book's drawing of each picture a rule system puts on a tile of making a hero, the one the mocks draw for it.
class TilePictureGlyphsTest {
    @Test
    fun `each picture on a tile of making a hero is drawn by the book's drawing of the same thing`() {
        // Given
        val expected = listOf(
            Icon.Figures to Glyph.Figures,
            Icon.Quill to Glyph.Quill,
            Icon.Anvil to Glyph.Anvil,
            Icon.SwordAndShield to Glyph.SwordAndShield,
            Icon.Bullseye to Glyph.Bullseye,
            Icon.Wand to Glyph.Wand,
            Icon.Mask to Glyph.Mask,
            Icon.HeartInHand to Glyph.HeartInHand,
            Icon.Axe to Glyph.Axe,
            Icon.Lute to Glyph.Lute,
            Icon.Sun to Glyph.Sun,
            Icon.Sprout to Glyph.Sprout,
            Icon.CrossedSwords to Glyph.CrossedSwords,
            Icon.Lotus to Glyph.Lotus,
            Icon.Helm to Glyph.Helm,
            Icon.Bow to Glyph.Bow,
            Icon.Dagger to Glyph.Dagger,
            Icon.Spiral to Glyph.Spiral,
            Icon.Eye to Glyph.Eye,
            Icon.PointedHat to Glyph.PointedHat,
            Icon.Wing to Glyph.Wing,
            Icon.DragonHead to Glyph.DragonHead,
            Icon.Beard to Glyph.Beard,
            Icon.Leaf to Glyph.Leaf,
            Icon.Mushroom to Glyph.Mushroom,
            Icon.StandingStone to Glyph.StandingStone,
            Icon.Clover to Glyph.Clover,
            Icon.Laurel to Glyph.Laurel,
            Icon.Tusks to Glyph.Tusks,
            Icon.Horns to Glyph.Horns,
        )

        // When
        val actual = expected.map { (picture, _) -> picture to picture.glyph }

        // Then
        assertEquals(expected, actual)
    }
}
