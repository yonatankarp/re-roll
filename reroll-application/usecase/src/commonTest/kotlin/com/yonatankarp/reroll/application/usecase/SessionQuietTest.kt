package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Chronicle
import com.yonatankarp.reroll.application.fixtures.D6Saves
import com.yonatankarp.reroll.application.fixtures.NOTHING_SHOWN
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.anEndScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.scene
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.adventure.CREAKING_PORCH
import com.yonatankarp.reroll.fixtures.adventure.DARK_CELLAR
import com.yonatankarp.reroll.fixtures.adventure.quietHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The quiet house, whose porch has no text at first, whose cellar has none once waited in, and whose garden, where the
// story ends, has neither text nor choices.
class SessionQuietTest {
    private val adventure = PluginId.of("quiet-house")
    private val shelf = Shelf(adventure to Opened.Ready(BoundTable(adventure, Game(D6System, quietHouse), D6Saves(), Chronicle, NOTHING_SHOWN)))

    private fun aRun(vararg answers: String) = aRunOf(adventure, "e1", shelf = shelf).answering(*answers)

    @Test
    fun `a scene with no text shows its choices and tells nothing`() {
        // Given
        val expected = aSceneScreen("porch", "", emptyList(), choice("0", "Wait"), choice("1", "Go in"))

        // When
        val actual = aRun().screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no text is still shown by its title`() {
        // Given
        val expected = "Porch"

        // When
        val actual = aRun().sceneTitle

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene whose other text is empty shows its choices and tells nothing`() {
        // Given
        val expected = aSceneScreen("cellar", "", emptyList(), choice("0", "Wait"), choice("1", "Leave"))

        // When
        val actual = aRun("1", "0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending with neither text nor choices ends the story there`() {
        // Given
        val expected = anEndScreen("", EndReason.Ending, told = emptyList())

        // When
        val actual = aRun("1", "1").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending with neither text nor choices is shown by its title`() {
        // Given
        val expected = "Garden"

        // When
        val actual = aRun("1", "1").ending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story told since the run began holds no line for a scene that read as nothing`() {
        // Given
        val expected = listOf(scene(CREAKING_PORCH), scene(DARK_CELLAR))

        // When
        val actual = aRun("0", "1", "0", "1").story

        // Then
        assertEquals(expected, actual)
    }
}
