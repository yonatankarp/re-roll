package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals

private val DIFFICULTY = SystemSetting.Id("difficulty")
private val HARD = Option.Id("hard")
private val YOU = RunSetup.Member(ActorId("player"), "You", RunSetup.Member.Role.Player)
private val ANA = RunSetup.Member(ActorId("ana"), "Ana", RunSetup.Member.Role.Companion)

class RunSetupTest {
    // A companion's name is `z.string().min(1)` in engine/story/adventure.ts, which refuses only the empty name,
    // and startRun in engine/run/turn.ts names the player's character "You".
    @Test
    fun `a member needs a name of at least one character`() {
        // Given
        val expected = mapOf("" to "A party member needs a name", " " to null, "\t\n" to null, "A" to null)

        // When
        val actual = expected.keys.associateWith { name ->
            try {
                RunSetup.Member(ActorId("ana"), name, RunSetup.Member.Role.Companion)
                null
            } catch (refused: IllegalArgumentException) {
                refused.message
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its settings and party when the callers collections change`() {
        // Given
        val settings = mutableMapOf(DIFFICULTY to HARD)
        val party = mutableListOf(YOU, ANA)
        val setup = RunSetup(settings, party, SeededDice(RngState.fromSeed("setup")))
        val expectedSettings = mapOf(DIFFICULTY to HARD)
        val expectedParty = listOf(YOU, ANA)

        // When
        settings.clear()
        settings[SystemSetting.Id("other")] = HARD
        party.clear()
        party += ANA
        val actualSettings = setup.settings
        val actualParty = setup.party

        // Then
        assertEquals(expectedSettings, actualSettings)
        assertEquals(expectedParty, actualParty)
    }
}
