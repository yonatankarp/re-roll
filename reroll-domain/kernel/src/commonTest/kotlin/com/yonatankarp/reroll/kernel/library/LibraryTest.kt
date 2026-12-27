package com.yonatankarp.reroll.kernel.library

import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryTest {
    // The goblin of the bestiary, the goblin figurine among its items and the expansion's own goblin share a name
    // and are three entries.
    @Test
    fun `a library holds the entries of every pack of the run each under its own id`() {
        // Given
        val goblin = entry(GOBLIN)
        val figurine = entry("bestiary:item/goblin")
        val anotherGoblin = entry("expansion:monster/goblin")
        val miller = entry(MILLER)
        val mill = anAdventure(miller, requires = listOf(EXPANSION))
        val expected = mapOf(
            MILLER to miller,
            "expansion:monster/goblin" to anotherGoblin,
            GOBLIN to goblin,
            "bestiary:item/goblin" to figurine,
        )

        // When
        val actual = libraryOf(mill, anExpansion(anotherGoblin), aBestiary(goblin, figurine))
            .playing(MILLER, "expansion:monster/goblin", GOBLIN, "bestiary:item/goblin")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library has no entry for an id nobody declared`() {
        // Given
        val expected = mapOf<String, Entry?>(GOBLIN to null)

        // When
        val actual = libraryOf(aBestiary()).playing(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    // The expansion is installed and wrong three times over: a troll under the bestiary's id, an ogre that replaces
    // and refers to nothing, and the ogre again. A run of the bestiary alone does not load it.
    @Test
    fun `a pack left out of the run is not read`() {
        // Given
        val goblin = entry(GOBLIN)
        val expansion = anExpansion(
            entry("bestiary:monster/troll"),
            entry(OGRE, replaces = "expansion:monster/nothing", refersTo = listOf("expansion:monster/nothing")),
            entry(OGRE),
        )
        val expected = mapOf(GOBLIN to goblin, "bestiary:monster/troll" to null, OGRE to null)

        // When
        val actual = libraryOf(aBestiary(goblin), expansion).playing(GOBLIN, "bestiary:monster/troll", OGRE)

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the expansion, which puts a spiked club in place of the bestiary's club. Whoever carries
    // the club carries the spiked one: the bestiary's goblin and the mill's miller.
    @Test
    fun `an adventure on expanded rules plays the expansions entries in place of the ones they replace`() {
        // Given
        val goblin = entry(GOBLIN, refersTo = listOf(CLUB))
        val wolf = entry(WOLF)
        val spikedClub = entry(SPIKED_CLUB, replaces = CLUB)
        val miller = entry(MILLER, refersTo = listOf(CLUB))
        val expected =
            mapOf(MILLER to miller, CLUB to spikedClub, GOBLIN to goblin, WOLF to wolf, SPIKED_CLUB to spikedClub)

        // When
        val actual = libraryOf(theMill(), theFord(), theBestiary(), theExpansion())
            .playing(MILLER, CLUB, GOBLIN, WOLF, SPIKED_CLUB)

        // Then
        assertEquals(expected, actual)
    }

    // The same four packs installed. The ford requires the bestiary alone, so neither the mill nor the expansion
    // loads, and the club is the plain one.
    @Test
    fun `an adventure on the base rules alone plays them as they are`() {
        // Given
        val goblin = entry(GOBLIN, refersTo = listOf(CLUB))
        val wolf = entry(WOLF)
        val club = entry(CLUB)
        val expected = mapOf(MILLER to null, CLUB to club, GOBLIN to goblin, WOLF to wolf, SPIKED_CLUB to null)

        // When
        val actual = libraryOf(theFord(), theMill(), theBestiary(), theExpansion())
            .playing(MILLER, CLUB, GOBLIN, WOLF, SPIKED_CLUB)

        // Then
        assertEquals(expected, actual)
    }
}
