package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.FIGHT
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.aCostScreen
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// Runs saved under "kept", loaded again and played on: as the run that never stopped plays on.
class LoadRunPlayOnTest {
    private val keeping = Keeping()
    private val saveRun = SaveRunService(keeping.chest)
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)

    @Test
    fun `a run loaded on the stairs plays on to the lamp as the run that never stopped`() {
        // Given
        val saved = keeping.aRunOf(LIGHTHOUSE, "bot-0").answering("0")
        saveRun(saved, "kept")
        val expected = saved.answering("0", "0", "1")

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.answering("0", "0", "1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight loaded as the first goblins cost is asked plays on as the fight that never stopped`() {
        // Given
        val saved = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0")
        saveRun(saved, "kept")
        val expected = saved.answering("spendLuck", "takeTime", "0")

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.answering("spendLuck", "takeTime", "0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight loaded as the first goblins cost is asked asks the chiefs once luck is spent`() {
        // Given
        saveRun(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0"), "kept")
        val expected = aCostScreen("goblin-ambush:foe/chief")

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.answering("spendLuck").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight loaded after taking time over the first goblin plays on as the fight that never stopped`() {
        // Given
        val saved = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime")
        saveRun(saved, "kept")
        val expected = saved.answering("spendLuck", "0")

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.answering("spendLuck", "0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight loaded after taking time over the first goblin rushes the road once luck is spent`() {
        // Given
        saveRun(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime"), "kept")
        val expected = aSceneScreen("fight", FIGHT, listOf(FIGHT), choice("0", "Drive them off"))

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.answering("spendLuck").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the house loaded past the cellar door plays on as the run that never stopped`() {
        // Given
        val saved = keeping.aRunOf(HAUNTED_HOUSE, "bot-3").answering("0")
        saveRun(saved, "kept")
        val expected = saved.answering("0", "0")

        // When
        val actual = loadRun(SaveName(HAUNTED_HOUSE, "kept")).session.answering("0", "0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight loaded is played again from the seed it was started from`() {
        // Given
        val saved = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "spendLuck")
        saveRun(saved, "kept")
        val expected = ReplayRunService(saved).session

        // When
        val actual = ReplayRunService(loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run loaded keeps the seed it was started from`() {
        // Given
        saveRun(keeping.aRunOf(LIGHTHOUSE, "bot-0").answering("0"), "kept")
        val expected = Seed("bot-0")

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "kept")).session.seed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run loaded keeps all the player put in in order`() {
        // Given
        val saved = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        saveRun(saved, "kept")
        val expected = saved.inputs

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).session.inputs

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run loaded is of the adventure it was saved among`() {
        // Given
        saveRun(keeping.aRunOf(HAUNTED_HOUSE, "bot-3"), "kept")
        val expected = HAUNTED_HOUSE

        // When
        val actual = loadRun(SaveName(HAUNTED_HOUSE, "kept")).session.adventure

        // Then
        assertEquals(expected, actual)
    }
}
