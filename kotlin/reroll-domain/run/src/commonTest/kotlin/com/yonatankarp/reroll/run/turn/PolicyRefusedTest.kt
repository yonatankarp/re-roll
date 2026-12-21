package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.started
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The arena under a skirmish whose monster cheats: whatever it is asked, its policy answers with a flight none of
// its decisions offers. The run cannot carry on from an answer that is no option.
class PolicyRefusedTest {
    private val game = anArenaFight(Skirmish(cheats = true))

    @Test
    fun `an answer the policy gives to the monsters reaction that is none of its options stops the run`() {
        // Given
        val turn = game.answering(game.started("t"), "0").last()
        val expected = "Policy chose unknown option \"flee\" for turns:reaction:monster"

        // When
        val actual = assertFailsWith<IllegalStateException> { game.answering(turn, "act") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer the policy gives on the monsters turn that is none of its options stops the run`() {
        // Given
        val turn = game.answering(game.started("t"), "0").last()
        val expected = "Policy chose unknown option \"flee\" for turns:turn:monster:2"

        // When
        val actual = assertFailsWith<IllegalStateException> { game.answering(turn, "wait") }.message

        // Then
        assertEquals(expected, actual)
    }
}
