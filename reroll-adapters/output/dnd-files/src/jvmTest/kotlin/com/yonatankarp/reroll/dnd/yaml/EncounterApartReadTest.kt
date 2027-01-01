package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "{ monster: 'srd52:monster/goblin-warrior' }"

// An encounter marked `apart: true` is for those the story set apart from the party alone, and reads with its mark.
// One not marked, or marked false, is the fight of those not apart, and reads as it always did.
class EncounterApartReadTest {
    @Test
    fun `an encounter for those set apart is read with its mark`() {
        // Given
        val expected = listOf(Pair(Encounter.Id("e"), true))

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], apart: true }").parts().encounters.map { Pair(it.id, it.apart) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter with no mark is read as not for those set apart`() {
        // Given
        val expected = listOf(Pair(Encounter.Id("e"), false))

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR] }").parts().encounters.map { Pair(it.id, it.apart) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter marked as not for those set apart is read as one with no mark`() {
        // Given
        val goblinWarrior = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
        val expected = listOf(Pair(Encounter.Id("e"), listOf(DndEncounter.Fielded(goblinWarrior, 1))))

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], apart: false }").parts().encounters.map { Pair(it.id, it.fielded) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark that is neither true nor false is refused as written wrong`() {
        // Given
        val expected = listOf("0.apart: expected true or false, found text")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], apart: companion-1 }").told()

        // Then
        assertEquals(expected, actual)
    }
}
