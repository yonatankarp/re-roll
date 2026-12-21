package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.AutosaveFailing
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import kotlin.test.Test
import kotlin.test.assertEquals

// The game keeps a run under its autosave as it is answered, in the answer use case; the black box only plays on.
class AutosavingTest {
    private val gate = theGate()

    @Test
    fun `a run the game could not keep plays on all the same`() {
        // Given
        val expected = aBlackBox(Opening(gate)).playedAfterAStart(place(1))

        // When
        val actual = aBlackBox(Opening(gate), answering = AutosaveFailing("The disk is full")).playedAfterAStart(place(1))

        // Then
        assertEquals(expected, actual)
    }
}
