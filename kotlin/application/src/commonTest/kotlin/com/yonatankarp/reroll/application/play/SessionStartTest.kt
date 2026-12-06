package com.yonatankarp.reroll.application.play

import com.yonatankarp.reroll.application.fixtures.AT_THE_SHORE
import com.yonatankarp.reroll.application.fixtures.FOG
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.ROAD
import com.yonatankarp.reroll.application.fixtures.SHORE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionStartTest {
    @Test
    fun `a run that opens in fog tells of the fog as it first reads and then of the shore`() {
        // Given
        val expected = aSceneScreen("shore", SHORE, listOf(FOG, SHORE), *AT_THE_SHORE)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that opens in calm tells of the shore alone`() {
        // Given
        val expected = aSceneScreen("shore", SHORE, listOf(SHORE), *AT_THE_SHORE)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of the ambush opens on the road with its two choices`() {
        // Given
        val expected = aSceneScreen(
            "road", ROAD, listOf(ROAD),
            choice("0", "Check the treeline"), choice("1", "Turn back and warn the village"),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run just started has been put nothing but its start with nothing chosen`() {
        // Given
        val expected = listOf(Input.Start(emptyMap()))

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-0").inputs

        // Then
        assertEquals(expected, actual)
    }
}
