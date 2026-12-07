package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.AT_THE_SHORE
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.LIT
import com.yonatankarp.reroll.application.fixtures.LOCKED
import com.yonatankarp.reroll.application.fixtures.ON_THE_STAIRS
import com.yonatankarp.reroll.application.fixtures.PACE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.RACING_CLOCK
import com.yonatankarp.reroll.application.fixtures.SAFE_ROAD
import com.yonatankarp.reroll.application.fixtures.SHORE
import com.yonatankarp.reroll.application.fixtures.STAIRS
import com.yonatankarp.reroll.application.fixtures.aCostScreen
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.anEndScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.pace
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Runs saved under "kept" and loaded again: what the player sees, which tells nothing new, and what loading asks.
class LoadRunTest {
    private val keeping = Keeping()
    private val saveRun = SaveRunService(keeping.chest)
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)

    @Test
    fun `a run saved as it starts is loaded on the shore telling nothing`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0"), "kept")
        val expected = aSceneScreen("shore", SHORE, emptyList(), *AT_THE_SHORE)

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run saved on the stairs is loaded on the stairs telling nothing`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0").answering("0"), "kept")
        val expected = aSceneScreen("stairs", STAIRS, emptyList(), *ON_THE_STAIRS)

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight saved as the first goblins cost is asked is loaded asking it`() {
        // Given
        saveRun(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0"), "kept")
        val expected = aCostScreen("d6-base:foe/goblin")

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run saved once the lamp is lit is loaded ended at the lamp`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0").answering("0", "0", "0", "1"), "kept")
        val expected = anEndScreen(LIT, EndReason.Ending, told = emptyList())

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run saved at the locked door is loaded at its dead end`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-2").answering("0", "1"), "kept")
        val expected = anEndScreen(LOCKED, EndReason.DeadEnd, told = emptyList())

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight saved once won is loaded ended on the safe road`() {
        // Given
        saveRun(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck", "takeTime", "0"), "kept")
        val expected = anEndScreen(SAFE_ROAD, EndReason.Ending, told = emptyList())

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of the parlour saved at a swift pace is loaded with its clock racing`() {
        // Given
        saveRun(keeping.aRunOf(PARLOUR, "tea", mapOf(PACE to pace("swift"))), "kept")
        val expected = aSceneScreen("parlour", RACING_CLOCK, emptyList(), choice("0", "Leave"))

        // When
        val actual = loadRun(SaveName(PARLOUR, "kept")).session.screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loading reads the store once`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0"), "kept")
        val expected = 1

        // When
        loadRun(SaveName(LIGHTHOUSE, "kept"))
        val actual = keeping.chest.read

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loading opens the adventure the save is of and only it once`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0"), "kept")
        keeping.shelf.opened.clear()
        val expected = listOf(LIGHTHOUSE)

        // When
        loadRun(SaveName(LIGHTHOUSE, "kept"))
        val actual = keeping.shelf.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loading reads the save in its format once`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0"), "kept")
        val expected = 1

        // When
        loadRun(SaveName(LIGHTHOUSE, "kept"))
        val actual = keeping.saves.read

        // Then
        assertEquals(expected, actual)
    }
}
