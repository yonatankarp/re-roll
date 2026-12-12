package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.run.fixtures.HouseRules
import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.omens
import com.yonatankarp.reroll.run.fixtures.pace
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// The house rules have two settings: the pace (steady unless chosen) and the omens (none unless chosen).
class StartTest {
    @Test
    fun `a run is started with the settings chosen for it`() {
        // Given
        val start = Input.Start(mapOf(pace("swift")))
        val expected = mapOf(pace("swift"), omens("none"))

        // When
        val actual = Game(HouseRules(), caravan()).start(Seed("oasis"), start).state.system.settings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starting a run sets it up with the rule system once`() {
        // Given
        val system = WatchedSystem()
        val expected = 1

        // When
        val actual = Game(system, goblinAmbush).start(Seed("road"), Input.Start(emptyMap())).let { system.setups.size }

        // Then
        assertEquals(expected, actual)
    }
}
