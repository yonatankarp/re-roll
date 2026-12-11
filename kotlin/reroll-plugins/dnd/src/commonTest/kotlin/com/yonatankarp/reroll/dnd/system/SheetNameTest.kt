package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero's name on the sheet: typed by the player as "name:" and the name, kept whatever else changes, and the hero
// made under it; until one is typed, the hero goes by the name its class suggests. A name a hero cannot have changes
// nothing, and the sheet is asked again as it stands.
class SheetNameTest {
    @Test
    fun `the sheet takes its changes typed, up to 300 characters`() {
        // Given
        val expected = TextAnswer("Change", 300)

        // When
        val actual = theSheetDecisionAfter(readyHero(ROGUE)).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name typed is kept on the sheet`() {
        // Given
        val expected = "Ash"

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "name:Ash").name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero begins the adventure under the name typed`() {
        // Given
        val expected = "Ash"

        // When
        val actual = theHeroMadeBy(readyHero(ROGUE), "name:Ash").name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero named by nobody goes by the name its class suggests`() {
        // Given
        val expected = listOf("Sylas Quickstep", "Edric Quill", "Bruni Ironhold")

        // When
        val actual = listOf(readyHero(ROGUE), readyHero(WIZARD), "build").map { theHeroMadeBy(it).name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name typed is kept through a change of class or of species`() {
        // Given
        val expected = listOf("Ash", "Ash")

        // When
        val actual = listOf("class:${WIZARD.id}", "species:${ORC.id}").map { theHeroMadeBy(readyHero(ROGUE), "name:Ash", it).name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second name typed takes the place of the first`() {
        // Given
        val expected = "Bram the Bold"

        // When
        val actual = theHeroMadeBy(readyHero(ROGUE), "name:Ash", "name:Bram the Bold").name

        // Then
        assertEquals(expected, actual)
    }

    // A name is at most 40 characters, typed trimmed, never empty.
    @Test
    fun `a name a hero cannot have leaves the hero under the name its class suggests`() {
        // Given
        val typed = listOf("a".repeat(40), "a".repeat(41), " Ash", "")
        val expected = listOf("a".repeat(40), "Sylas Quickstep", "Sylas Quickstep", "Sylas Quickstep")

        // When
        val actual = typed.map { theHeroMadeBy(readyHero(ROGUE), "name:$it").name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `typed text that names no change asks the sheet again as it stands`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE), "name:Ash")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "name:Ash", "hello there")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `typed text with a tab in it is not taken by the sheet`() {
        // Given
        val expected = false

        // When
        val actual = theSheetDecisionAfter(readyHero(ROGUE)).takes(Option.Id("name:A\tb"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name typed while looking at the name stays on that part`() {
        // Given
        val expected = Sheet.Section.Name to "Wren"

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "at:name", "name:Wren").let { it.at to it.name }

        // Then
        assertEquals(expected, actual)
    }
}
