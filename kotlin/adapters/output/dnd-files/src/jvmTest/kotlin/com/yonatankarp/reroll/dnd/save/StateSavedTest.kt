package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.system.Playing
import com.yonatankarp.reroll.dnd.system.REARGUARD_ON_HARD
import com.yonatankarp.reroll.dnd.system.ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.aFightBegun
import com.yonatankarp.reroll.dnd.system.replayedRun
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
