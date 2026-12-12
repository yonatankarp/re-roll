package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.crossing
import com.yonatankarp.reroll.run.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals

class GameScenesTest {
    @Test
    fun `a game names the scenes of its adventure in the order the adventure lists them`() {
        // Given
        val expected = listOf(
            listOf("ferry", "shore").map(::sceneId),
            listOf("road", "fight", "village", "safe-road").map(::sceneId),
        )

        // When
        val actual = listOf(Game(WatchedSystem(), crossing).sceneIds, Game(D6System, goblinAmbush).sceneIds)

        // Then
        assertEquals(expected, actual)
    }
}
