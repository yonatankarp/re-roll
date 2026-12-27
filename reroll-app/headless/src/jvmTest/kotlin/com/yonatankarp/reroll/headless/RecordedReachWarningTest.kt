package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's fight played from seed u8a: on the hero's first turn the walk to L10 runs past the goblin chief
// and leaves his reach, so its square warns, naming him, that he may strike.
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
}
