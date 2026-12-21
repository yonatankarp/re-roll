package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Icon
import kotlin.test.Test
import kotlin.test.assertEquals

// The picture on each class's and each species' tile as making a hero draws it, by its name, the books' as well as the
// shipped rules'; one with none drawn has none.
class PicturesTest {
    @Test
    fun `each class is pictured by what it fights or casts with`() {
        // Given
        val expected = listOf(
            "barbarian" to Icon.Axe,
            "bard" to Icon.Lute,
            "cleric" to Icon.Sun,
            "druid" to Icon.Sprout,
            "fighter" to Icon.CrossedSwords,
            "monk" to Icon.Lotus,
            "paladin" to Icon.Helm,
            "ranger" to Icon.Bow,
            "rogue" to Icon.Dagger,
            "sorcerer" to Icon.Spiral,
            "warlock" to Icon.Eye,
            "wizard" to Icon.PointedHat,
            "artificer" to null,
        )

        // When
        val actual = expected.map { (name, _) -> name to classPicture(name) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each species is pictured by what it is known by`() {
        // Given
        val expected = listOf(
            "aasimar" to Icon.Wing,
            "dragonborn" to Icon.DragonHead,
            "dwarf" to Icon.Beard,
            "elf" to Icon.Leaf,
            "gnome" to Icon.Mushroom,
            "goliath" to Icon.StandingStone,
            "halfling" to Icon.Clover,
            "human" to Icon.Laurel,
            "orc" to Icon.Tusks,
            "tiefling" to Icon.Horns,
            "kenku" to null,
        )

        // When
        val actual = expected.map { (name, _) -> name to speciesPicture(name) }

        // Then
        assertEquals(expected, actual)
    }
}
