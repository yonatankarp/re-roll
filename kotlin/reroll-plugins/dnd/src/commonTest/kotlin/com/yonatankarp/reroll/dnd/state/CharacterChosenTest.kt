package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

// Choosing a character, and Heroic Inspiration, folded into the creature that chose.

private val ROGUE_BUILD = roguePregen(1).built()
private val ROGUE_GEAR = listOf("shortsword", "shortbow", "leather-armor", "thieves-tools").map(::srdItem)

private val THE_ROGUE_PREGEN = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/rogue")))

private fun chosen(gear: List<ContentId> = ROGUE_GEAR, hp: Int = 10, pregen: Pregen.Id? = null) =
    DndEvent.CharacterChosen(HERO, ROGUE_BUILD, gear, hp, pregen)

class CharacterChosenTest {
    @Test
    fun `a creature that chooses a pregen plays the pregen it was chosen as`() {
        // Given
        val expected = THE_ROGUE_PREGEN

        // When
        val actual = hero(hp = 1).after(chosen(pregen = THE_ROGUE_PREGEN)).pregen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero built on the sheet after a pregen was chosen plays no pregen`() {
        // Given
        val playingThePregen = hero(hp = 1).after(chosen(pregen = THE_ROGUE_PREGEN))

        // When
        val actual = playingThePregen.after(chosen(pregen = null)).pregen

        // Then
        assertNull(actual)
    }

    @Test
    fun `a creature that chooses a character plays its build at its hit points with its gear`() {
        // Given
        val player = hero(hp = 1)
        val expected = hero(hp = 10, inventory = Actor.Inventory(ROGUE_GEAR, emptyList())).copy(build = ROGUE_BUILD)

        // When
        val actual = player.after(chosen())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing a character replaces what was carried and keeps what was stowed`() {
        // Given
        val rope = srdItem("rope")
        val player = hero(hp = 1, inventory = Actor.Inventory(listOf(rope), listOf(rope)))
        val expected = Actor.Inventory(ROGUE_GEAR, listOf(rope))

        // When
        val actual = player.after(chosen()).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing a character keeps heroic inspiration`() {
        // Given
        val inspired = hero(hp = 1).copy(heroicInspiration = true)
        val expected = true

        // When
        val actual = inspired.after(chosen()).heroicInspiration

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character can't be chosen at no hit points`() {
        // Given
        val expected = "A character starts with 1 or more Hit Points, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { chosen(hp = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice keeps its own copy of the gear`() {
        // Given
        val gear = ROGUE_GEAR.toMutableList()
        val event = chosen(gear)
        val expected = ROGUE_GEAR

        // When
        gear.clear()
        val actual = event.inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choices of the same gear in another order are not the same`() {
        // Given
        val expected = chosen()

        // When
        val actual = chosen(ROGUE_GEAR.reversed())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `choices of different builds are not the same`() {
        // Given
        val expected = chosen()

        // When
        val actual = DndEvent.CharacterChosen(HERO, fighterPregen(1).built(), ROGUE_GEAR, 10)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `choices at different hit points are not the same`() {
        // Given
        val expected = chosen()

        // When
        val actual = chosen(hp = 11)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the same choice twice is the same`() {
        // Given
        val expected = chosen()

        // When
        val actual = chosen(ROGUE_GEAR.toList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `granting inspiration gives the creature heroic inspiration`() {
        // Given
        val expected = true

        // When
        val actual = hero().after(DndEvent.InspirationGranted(HERO)).heroicInspiration

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `granting inspiration to a creature that has it leaves it as it was`() {
        // Given
        val expected = hero().copy(heroicInspiration = true)

        // When
        val actual = expected.after(DndEvent.InspirationGranted(HERO))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `granting inspiration to one creature leaves another without it`() {
        // Given
        val state = DndState(listOf(hero(), foe()))
        val expected = false

        // When
        val actual = state.after(DndEvent.InspirationGranted(HERO)).actors.getValue(FOE).heroicInspiration

        // Then
        assertEquals(expected, actual)
    }
}
