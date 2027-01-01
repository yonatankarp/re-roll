package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The odds a fight row tells, in words: Hollis Brand's turn at the roadside, his longsword (+5) at a goblin warrior
// (Armor Class 15) hitting on 11 faces of 20, and a goblin's turn, whose odds the party is never told.

/** The odds each row of [choices] tells in [actor]'s turn at the roadside, Hollis's unless said. */
private fun bandsOf(vararg choices: TurnChoice, actor: ActorId = ActorId.PLAYER): List<ChoiceGroup.Choice.Band?> =
    drawn(*choices, actor = actor).flatMap(ChoiceGroup::choices).map { it.band }

class FightBandsTest {
    @Test
    fun `hollis's longsword at a goblin is even odds, and dodging tells none`() {
        // Given
        val expected = listOf(ChoiceGroup.Choice.Band.EvenOdds, null)

        // When
        val actual = bandsOf(
            TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN),
            TurnChoice.Dodge(TurnChoice.Spending.Action),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's scimitar at hollis tells no odds`() {
        // Given
        val expected = listOf<ChoiceGroup.Choice.Band?>(null)

        // When
        val actual = bandsOf(
            TurnChoice.Use(KnownAction.Id.Printed(0), ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(12)),
            actor = ROADSIDE_GOBLIN_1,
        )

        // Then
        assertEquals(expected, actual)
    }
}
