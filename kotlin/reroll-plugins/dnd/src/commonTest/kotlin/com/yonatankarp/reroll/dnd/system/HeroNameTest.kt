package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.characterClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The name a class suggests for a hero nobody has named, found by the class's own name whatever plugin it comes from;
// a class the game has no name for suggests none.
class HeroNameTest {
    @Test
    fun `each class of the rules suggests its own hero's name`() {
        // Given
        val expected = mapOf(
            "barbarian" to "Grenna Stormhide",
            "bard" to "Velis Ashsong",
            "cleric" to "Aelar Dawnward",
            "druid" to "Mogra Thornroot",
            "fighter" to "Bruni Ironhold",
            "monk" to "Kesh Emberpalm",
            "paladin" to "Tamsin Hale",
            "ranger" to "Wren Ashby",
            "rogue" to "Sylas Quickstep",
            "sorcerer" to "Nym Starfire",
            "warlock" to "Kallista Vex",
            "wizard" to "Edric Quill",
        )

        // When
        val actual = expected.keys.associateWith { characterClass("srd52:class/$it").heroName }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class of another plugin suggests the name of the class it is named for`() {
        // Given
        val expected = "Sylas Quickstep"

        // When
        val actual = characterClass("homebrew:class/rogue").heroName

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class the game has no hero for suggests no name`() {
        // Given
        val expected = null

        // When
        val actual = characterClass("homebrew:class/artificer").heroName

        // Then
        assertEquals(expected, actual)
    }
}
