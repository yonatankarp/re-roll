package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.RunSetup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CreateRunTest {
    @Test
    fun `a run starts with the player who has no character yet at the normal difficulty`() {
        // Given
        val expected = DndState(listOf(aPlayerWithNoCharacter()), difficulty = Difficulty.Normal)

        // When
        val actual = THE_RULES.createRun(setup())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run keeps the story difficulty when the player chooses it`() {
        // Given
        val chosen = setup(settings = mapOf(DIFFICULTY to Option.Id("story")))
        val expected = Difficulty.Story

        // When
        val actual = THE_RULES.createRun(chosen).difficulty

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run keeps the hard difficulty when the player chooses it`() {
        // Given
        val chosen = setup(settings = mapOf(DIFFICULTY to Option.Id("hard")))
        val expected = Difficulty.Hard

        // When
        val actual = THE_RULES.createRun(chosen).difficulty

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a difficulty that is no option plays as normal`() {
        // Given
        val chosen = setup(settings = mapOf(DIFFICULTY to Option.Id("bogus")))
        val expected = Difficulty.Normal

        // When
        val actual = THE_RULES.createRun(chosen).difficulty

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member who plays is kept under the id the run gives`() {
        // Given
        val someone = RunSetup.Member(ActorId("hero"), "Sam", RunSetup.Member.Role.Player)
        val expected = DndState(listOf(aPlayerWithNoCharacter(ActorId("hero"))))

        // When
        val actual = THE_RULES.createRun(setup(party = listOf(someone)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party with a companion is refused until companions can be built`() {
        // Given
        val companion = RunSetup.Member(ActorId("companion"), "Kim", RunSetup.Member.Role.Companion)
        val expected = "These rules can't build a companion yet"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            THE_RULES.createRun(setup(party = listOf(THE_PLAYER, companion)))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
