package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.run.fixtures.HouseRules
import com.yonatankarp.reroll.run.fixtures.MIRA_NELL_AND_PIM
import com.yonatankarp.reroll.run.fixtures.YOU
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.companion
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.party.Party
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningPartyTest {
    // The caravan says nothing of its party, so three of the game's own six companions join the player.
    @Test
    fun `the rule system is told of the player first and then each companion in the order they were drawn`() {
        // Given
        val game = Game(HouseRules(), caravan())
        val expected = mapOf(
            "gate" to listOf(YOU, companion(1, "Sera"), companion(2, "Bram"), companion(3, "Lys")),
            "oasis" to listOf(YOU, companion(1, "Tobin"), companion(2, "Ivy"), companion(3, "Oren")),
            "mirage" to listOf(YOU, companion(1, "Oren"), companion(2, "Lys"), companion(3, "Ivy")),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.system.party }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of one is the player alone`() {
        // Given
        val game = Game(HouseRules(), caravan(party = Party(1)))
        val expected = listOf(YOU)

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state.system.party

        // Then
        assertEquals(expected, actual)
    }

    // The caravan names Mira, Nell and Pim as who may travel with it, in a party of two.
    @Test
    fun `a party of two draws its one companion from those the adventure names`() {
        // Given
        val game = Game(HouseRules(), caravan(party = Party(2, MIRA_NELL_AND_PIM)))
        val expected = mapOf(
            "gate" to listOf(YOU, companion(1, "Mira")),
            "oasis" to listOf(YOU, companion(1, "Nell")),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.system.party }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of three draws two of the three the adventure names`() {
        // Given
        val game = Game(HouseRules(), caravan(party = Party(3, MIRA_NELL_AND_PIM)))
        val expected = listOf(YOU, companion(1, "Nell"), companion(2, "Pim"))

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state.system.party

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule system is set up once a run`() {
        // Given
        val system = HouseRules()
        val expected = 1

        // When
        Game(system, caravan()).opening(Seed("oasis"), emptyMap())
        val actual = system.setups

        // Then
        assertEquals(expected, actual)
    }
}
