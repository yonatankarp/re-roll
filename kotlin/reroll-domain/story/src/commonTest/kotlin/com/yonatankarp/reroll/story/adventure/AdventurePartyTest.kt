package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.story.fixtures.caravan
import com.yonatankarp.reroll.story.fixtures.worldDice
import com.yonatankarp.reroll.story.party.Companion
import com.yonatankarp.reroll.story.party.Party
import kotlin.test.Test
import kotlin.test.assertEquals

class AdventurePartyTest {
    // A caravan for two that names Mira as the only one who may come: she does, and the game's own companions,
    // who travel with an adventure that says nothing, stay behind.
    @Test
    fun `an adventure sets out with the party it was given`() {
        // Given
        val mira = Companion("Mira", "she/her")
        val caravan = caravan(party = Party(2, listOf(mira)))
        val dice = worldDice("oasis")
        val expected = mapOf(ActorId("companion-1") to mira)
        val expectedRolls = listOf(Dice.Roll(1, 0))

        // When
        val actual = caravan.party.companions(dice)
        val actualRolls = dice.rolls

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRolls, actualRolls)
    }
}
