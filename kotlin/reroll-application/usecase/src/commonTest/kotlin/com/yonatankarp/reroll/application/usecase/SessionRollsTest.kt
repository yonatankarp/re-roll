package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.shown.Roll
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4, its rolls listed through the chronicle: the hero checks the treeline, takes time over
// the first goblin's cost, spends luck there is none of over the second's, beating the goblin and its chief, and gains
// luck back driving the goblins off.
class SessionRollsTest {
    private val luckSpent = Roll("player", "Luck", "0 to -1", Roll.Outcome.Failure)
    private val goblinBeaten = Roll("d6-base:foe/goblin", "Beaten", "5 or more", Roll.Outcome.Success)
    private val chiefBeaten = Roll("goblin-ambush:foe/chief", "Beaten", "5 or more", Roll.Outcome.Success)
    private val luckGained = Roll("player", "Luck", "-1 to 0", Roll.Outcome.Success)
    private val spent = listOf(luckSpent, goblinBeaten, chiefBeaten)

    @Test
    fun `a run started has a list for its start with no roll in it`() {
        // Given
        val expected = listOf(emptyList<Roll>())

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending luck lists its roll at its own answer read against the luck there was and then each foe beaten`() {
        // Given
        val expected = listOf(emptyList(), emptyList(), emptyList(), spent)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck").rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `driving the goblins off lists the luck gained after the luck spent`() {
        // Given
        val expected = listOf(emptyList(), emptyList(), emptyList(), spent, listOf(luckGained))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save lists every roll again`() {
        // Given
        val keeping = Keeping()
        SaveRunService(keeping.chest)(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0"), "kept")
        val expected = listOf(emptyList(), emptyList(), emptyList(), spent, listOf(luckGained))

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(GOBLIN_AMBUSH, "kept")).session.rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run played again lists the rolls it played`() {
        // Given
        val played = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0")
        val expected = played.rolls

        // When
        val actual = ReplayRunService(played).session.rolls

        // Then
        assertEquals(expected, actual)
    }
}
