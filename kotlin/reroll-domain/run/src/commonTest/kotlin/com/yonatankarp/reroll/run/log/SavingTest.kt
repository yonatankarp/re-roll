package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the casino under the croupier, saved after its first bet.
class SavingTest {
    private val game = Game(Croupier(), casino)
    private val casinoId = PluginId.of("casino")

    @Test
    fun `a run is saved under the rule system it is played under with its adventure seed and log`() {
        // Given
        val log = game.logOf("chips", "bet")
        val expected = Save(Save.Header(PluginId.of("croupier"), casinoId, Seed("chips")), log)

        // When
        val actual = game.save(casinoId, Seed("chips"), log)

        // Then
        assertEquals(expected, actual)
    }
}
