package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.THE_ROAD_RECORDED
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's wind blows on its road and in its fight, and only the road's reading was recorded.
class SessionSoundTest {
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
}
