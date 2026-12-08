package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a run stands and has been, by scene. `bot-0` opens the lighthouse in fog, `bot-1` in calm.
class SessionScenesTest {
    @Test
    fun `a run that opens in fog has entered the fog bank and stands on the shore`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-0")
        val expected = sceneId("shore") to setOf(sceneId("fog-bank"), sceneId("shore"))

        // When
        val actual = session.standsIn to session.visited

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene come back to is visited once and stood in again`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-1").answering("0", "0")
        val expected = sceneId("shore") to setOf(sceneId("shore"), sceneId("stairs"))

        // When
        val actual = session.standsIn to session.visited

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that has ended stands in the scene it ended in`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-1").answering("1")
        val expected = sceneId("harbour") to setOf(sceneId("shore"), sceneId("harbour"))

        // When
        val actual = session.standsIn to session.visited

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a session names every scene of its adventure in the order the adventure lists them`() {
        // Given
        val expected = listOf(
            listOf("shore", "fog-bank", "stairs", "lamp-room", "lamp-lit", "harbour").map(::sceneId),
            listOf("road", "fight", "village", "safe-road").map(::sceneId),
        )

        // When
        val actual = listOf(aRunOf(LIGHTHOUSE, "bot-0").scenes, aRunOf(GOBLIN_AMBUSH, "bot-4").scenes)

        // Then
        assertEquals(expected, actual)
    }
}
