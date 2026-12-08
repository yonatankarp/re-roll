package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// A save of the house taken up at the goblins' table, as if the adventure had changed since it was saved: the
// goblins have no hallway, so what the log says happened cannot have.
class ResumeDamagedTest {
    private val house = Game(D6System, hauntedHouse)
    private val goblins = Game(D6System, goblinAmbush)

    @Test
    fun `a save that enters a scene the adventure does not have is refused as damaged`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0"))
        val expected = Resumption.Refused(listOf(Resumption.Finding.Damaged))

        // When
        val actual = goblins.resume(save)

        // Then
        assertEquals(expected, actual)
    }
}
