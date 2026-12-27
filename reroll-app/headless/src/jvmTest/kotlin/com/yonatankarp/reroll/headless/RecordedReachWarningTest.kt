package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's fight played from seed u8a: on the hero's first turn the walk to L10 runs past the goblin chief
// and leaves his reach, so its square warns, naming him, that he may strike; the safe way to K10 goes round him, so its
// square warns of nothing, though its shorter way would leave his reach.
class RecordedReachWarningTest {
    @Test
    fun `on the hero's first turn the walk past the goblin chief warns that he may strike`() {
        // Given
        val pastTheChief = Combat.Square(11, 9)
        val expected = "Leaving the reach of Goblin Chief: it may strike you"

        // When
        val actual = u8a.waitingOn("dnd5.5e:turn:player").combat?.board?.spots?.first { it.square == pastTheChief }?.warning

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the hero's first turn the safe way round the goblin chief warns of nothing, though its shorter way passes him`() {
        // Given
        val roundTheChief = Combat.Square(10, 9)
        val expected = true to null

        // When
        val spot = u8a.waitingOn("dnd5.5e:turn:player").combat?.board?.spots?.first { it.square == roundTheChief }
        val actual = (spot?.shorter != null) to spot?.warning

        // Then
        assertEquals(expected, actual)
    }
}
