package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Playing
import com.yonatankarp.reroll.dnd.system.REARGUARD_ON_HARD
import com.yonatankarp.reroll.dnd.system.ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.aFightBegun
import com.yonatankarp.reroll.dnd.system.replayedRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The D&D state stored in a save and read back as it was.
class StateSavedTest {
    @Test
    fun `a run in the roadside fight as it begins reads back as it was`() {
        // Given
        val save = aSaveHolding(state = aFightBegun(ROADSIDE_ON_NORMAL))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run once the rearguard fight on hard is played out reads back as it was`() {
        // Given
        val save = aSaveHolding(state = replayedRun(REARGUARD_ON_HARD, Playing.EveryoneByPolicy).second)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with a hero attuned to a ring reads back as it was`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(theDyingCleric(pregen = null, attuned = A_RING))))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with a hero attuned to a ring does not read back as the run with the hero attuned to nothing`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(state = DndState(listOf(theDyingCleric(pregen = null)))))

        // When
        val actual = storedAndRead(aSaveHolding(state = DndState(listOf(theDyingCleric(pregen = null, attuned = A_RING)))))

        // Then
        assertNotEquals<SaveFormat.Read<*, *, *, *, *>>(expected, actual)
    }

    private companion object {
        val A_RING = listOf(srdItem("ring-of-protection"))
    }
}
