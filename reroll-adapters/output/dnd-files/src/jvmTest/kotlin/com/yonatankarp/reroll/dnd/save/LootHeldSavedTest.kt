package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The loot held for the player's character while the party is split, as a save keeps it: its gold, items and stowed
// under "held" on the state, written only when anything is held. A save holding loot with no member of the party set
// apart, living or dead, or holding nothing, is none the game writes, and is malformed at the state.

private const val THE_STATE = "save.log.0.events.0.state.system"

private val THE_LOOT_HELD = DndState.Held(Coins.of(3000), listOf(srdItem("potion-of-healing"), srdItem("scale-mail")), listOf(srdItem("scale-mail")))

/** The dying cleric, the player's character, set apart beside the thief, with [held] held for it. */
private fun theClericApartHolding(held: DndState.Held?) =
    DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(ActorId.PLAYER), held = held)

/** The JSON of a save holding [state]. */
private fun writtenFor(state: DndState): String = dndJsonSaves.write(aSaveHolding(state = state)).text

class LootHeldSavedTest {
    @Test
    fun `a state holding nothing writes no held`() {
        // Given
        val expected = false

        // When
        val actual = "\"held\"" in writtenFor(theClericApartHolding(null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot held is written with its gold, items and stowed`() {
        // Given
        val expected = true

        // When
        val actual = "\"held\":{\"gold\":3000,\"items\":[\"srd52:item/potion-of-healing\",\"srd52:item/scale-mail\"],\"stowed\":[\"srd52:item/scale-mail\"]}" in
            writtenFor(theClericApartHolding(THE_LOOT_HELD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the loot held reads back as it was`() {
        // Given
        val save = aSaveHolding(state = theClericApartHolding(THE_LOOT_HELD))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot held with no member of the party set apart is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), held = THE_LOOT_HELD))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot held of nothing is malformed at the state`() {
        // Given
        val written = writtenFor(theClericApartHolding(THE_LOOT_HELD))
        val emptied = written.replace(
            "\"held\":{\"gold\":3000,\"items\":[\"srd52:item/potion-of-healing\",\"srd52:item/scale-mail\"],\"stowed\":[\"srd52:item/scale-mail\"]}",
            "\"held\":{\"gold\":0,\"items\":[],\"stowed\":[]}",
        )
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.held"))

        // When
        val actual = dndJsonSaves.read(SavedText(emptied))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot held while only a companion is set apart reads back as it was`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(THE_THIEF.id), held = THE_LOOT_HELD))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot held while the only one set apart is a dead companion reads back as it was`() {
        // Given
        val dead = Actor(
            THE_ROGUE, Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 3), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_WOOD_ELF_THIEF, false, null,
        )
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, dead), apart = setOf(dead.id), held = THE_LOOT_HELD))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
