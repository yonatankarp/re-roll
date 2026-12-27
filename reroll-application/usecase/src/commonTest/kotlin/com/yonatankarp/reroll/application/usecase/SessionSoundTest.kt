package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Chronicle
import com.yonatankarp.reroll.application.fixtures.D6Saves
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.THE_ROAD_RECORDED
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.sceneId
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.fixtures.adventure.DARK_CELLAR
import com.yonatankarp.reroll.fixtures.adventure.quietHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's wind blows on its road and in its fight, and only the road's reading was recorded. The quiet
// house's cellar sounds like a cave, and has no text once waited in; the dark cellar's reading alone was recorded.
class SessionSoundTest {
    private val cellarWaitedIn = PluginId.of("quiet-house").let { house ->
        val shown = Presentation(
            emptyMap(), emptyMap(), mapOf(sceneId("cellar") to mapOf(DARK_CELLAR to Ambience.Cave, "" to Ambience.Cave)),
            mapOf(DARK_CELLAR to THE_ROAD_RECORDED),
        )
        val table = BoundTable(house, Game(D6System, quietHouse), D6Saves(), Chronicle, shown)
        aRunOf(house, "e1", shelf = Shelf(house to Opened.Ready(table))).answering("1", "0")
    }

    @Test
    fun `the road is heard as its scene sounds`() {
        // Given
        val expected = Ambience.Wind

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").ambience

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the village the adventure gives no sound is quiet`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("1").ambience

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that gives no sounds is quiet`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-2").ambience

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road is read from its recording`() {
        // Given
        val expected = THE_ROAD_RECORDED

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").reading

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight with no recording has no reading`() {
        // Given
        val expected: SoundPath? = null

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "1").answering("0").reading

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that reads as nothing is still heard as its place sounds`() {
        // Given
        val expected = Ambience.Cave

        // When
        val actual = cellarWaitedIn.ambience

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that reads as nothing has no reading`() {
        // Given
        val expected: SoundPath? = null

        // When
        val actual = cellarWaitedIn.reading

        // Then
        assertEquals(expected, actual)
    }
}
